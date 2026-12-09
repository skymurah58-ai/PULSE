package com.pulse.browser

import android.app.DownloadManager
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.app.Activity

class MainActivity : Activity() {
    private data class BrowserTab(val web: WebView, var title: String = "Tab")
    private val tabs = mutableListOf<BrowserTab>()
    private var active = 0
    private lateinit var pageHost: FrameLayout
    private lateinit var address: EditText
    private lateinit var tabCount: TextView
    private lateinit var progress: TextView
    private val prefs by lazy { getSharedPreferences("pulse_data", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(247, 248, 250)
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        buildShell()
        addTab("pulse://home")

    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(text: String, size: Float = 17f): TextView = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(Color.rgb(38, 43, 49)); gravity = Gravity.CENTER
        setPadding(dp(10), dp(8), dp(10), dp(8))
    }

    private fun buildShell() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(10), dp(14), dp(8)); setBackgroundColor(Color.rgb(247,248,250)) }
        val brand = TextView(this).apply { text = "PULSE"; textSize = 19f; letterSpacing = .16f; setTextColor(Color.rgb(25,30,36)); setTypeface(null, android.graphics.Typeface.BOLD); setPadding(0,0,dp(10),0) }
        address = EditText(this).apply {
            hint = "Search or enter website"; textSize = 14f; setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(14), 0, dp(12), 0)
            setTextColor(Color.rgb(30,35,40)); setHintTextColor(Color.GRAY)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(22).toFloat(); setStroke(dp(1), Color.rgb(231,234,238)) }
            setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_GO || action == EditorInfo.IME_ACTION_DONE) { navigate(text.toString()); true } else false }
        }
        tabCount = label("1", 14f).apply { setOnClickListener { showTabsMenu() } }
        top.addView(brand); top.addView(address, LinearLayout.LayoutParams(0, dp(44), 1f)); top.addView(tabCount)
        progress = TextView(this).apply { setBackgroundColor(Color.rgb(247,248,250)); text = ""; height = dp(2) }
        pageHost = FrameLayout(this).apply { setBackgroundColor(Color.WHITE) }
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dp(8), dp(5), dp(8), dp(8)); setBackgroundColor(Color.WHITE) }
        fun action(t: String, click: () -> Unit) = label(t, 19f).apply { setOnClickListener { click() }; layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f) }
        bottom.addView(action("‹") { currentWeb()?.let { if (it.canGoBack()) it.goBack() } })
        bottom.addView(action("›") { currentWeb()?.let { if (it.canGoForward()) it.goForward() } })
        bottom.addView(action("⌂") { showHome() })
        bottom.addView(action("↻") { currentWeb()?.reload() })
        bottom.addView(action("☆") { saveBookmark() })
        root.addView(top); root.addView(progress); root.addView(pageHost, LinearLayout.LayoutParams(-1, 0, 1f)); root.addView(bottom)
        setContentView(root)
    }

    private fun currentWeb() = tabs.getOrNull(active)?.web

    private fun configureWebView(web: WebView) {
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.loadsImagesAutomatically = true
        web.settings.javaScriptCanOpenWindowsAutomatically = false
        web.settings.setSupportMultipleWindows(false)
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        if (android.os.Build.VERSION.SDK_INT >= 26) web.settings.safeBrowsingEnabled = true
        CookieManager.getInstance().setAcceptCookie(true)
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) { progress.text = if (newProgress in 1..99) "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" else "" }
            override fun onReceivedTitle(view: WebView?, title: String?) { tabs.getOrNull(active)?.title = title ?: "Tab" }
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView?, url: String?) {
                if (view == currentWeb()) address.setText(url?.takeUnless { it.startsWith("pulse://") } ?: "")
                if (!url.isNullOrBlank() && url.startsWith("http")) saveHistory(url)
            }
        }
        web.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            try {
                val request = DownloadManager.Request(Uri.parse(url))
                    .setMimeType(mimeType)
                    .addRequestHeader("User-Agent", userAgent)
                    .setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                    .setDescription("Downloading with PULSE")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, contentDisposition, mimeType))
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(this, "Unable to download this file", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun addTab(url: String) {
        val web = WebView(this)
        configureWebView(web)
        tabs.add(BrowserTab(web)); active = tabs.lastIndex
        pageHost.removeAllViews(); pageHost.addView(web, FrameLayout.LayoutParams(-1, -1))
        tabCount.text = tabs.size.toString()
        if (url == "pulse://home") showHome() else web.loadUrl(url)
    }

    private fun switchTab(index: Int) {
        if (index !in tabs.indices) return
        active = index; pageHost.removeAllViews(); pageHost.addView(tabs[index].web, FrameLayout.LayoutParams(-1, -1))
        tabCount.text = tabs.size.toString()
        address.setText(tabs[index].web.url?.takeUnless { it.startsWith("pulse://") } ?: "")
    }

    private fun closeCurrentTab() {
        if (tabs.isEmpty()) return
        tabs.removeAt(active).web.destroy()
        if (tabs.isEmpty()) addTab("pulse://home") else switchTab((active - 1).coerceAtLeast(0))
        tabCount.text = tabs.size.toString()
    }

    private fun showTabsMenu() {
        val names = tabs.mapIndexed { i, t -> "${i + 1}. ${t.title.take(28)}" }.toMutableList()
        names.add("+ New tab")
        names.add("Close current tab")
        android.app.AlertDialog.Builder(this).setTitle("Your tabs (${tabs.size})").setItems(names.toTypedArray()) { _, which ->
            when {
                which < tabs.size -> switchTab(which)
                which == tabs.size -> addTab("pulse://home")
                else -> closeCurrentTab()
            }
        }.show()
    }

    private fun navigate(raw: String) {
        val value = raw.trim(); if (value.isEmpty()) return
        val url = when {
            value.startsWith("https://") || value.startsWith("http://") -> value
            value.contains(".") && !value.contains(" ") -> "https://$value"
            else -> "https://www.google.com/search?q=" + Uri.encode(value)
        }
        currentWeb()?.loadUrl(url)
    }

    private fun showHome() {
        val bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toList().orEmpty()
        val tiles = (listOf("https://www.google.com" to "Google", "https://www.youtube.com" to "YouTube", "https://www.wikipedia.org" to "Wikipedia", "https://www.instagram.com" to "Instagram") + bookmarks.map { it to Uri.parse(it).host.orEmpty() }).distinctBy { it.first }
        val html = """<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'><style>
        *{box-sizing:border-box}body{margin:0;background:#f7f8fa;color:#20252b;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;padding:13vh 22px 32px}.brand{font-size:34px;font-weight:750;letter-spacing:5px;text-align:center;margin-bottom:8px}.tag{text-align:center;color:#8b929b;font-size:13px;margin-bottom:34px}.search{display:flex;background:white;border:1px solid #e7eaee;border-radius:18px;padding:15px 17px;box-shadow:0 8px 28px #17202a0a}.search input{border:0;outline:0;width:100%;font-size:15px;color:#20252b}.title{font-size:12px;color:#8b929b;letter-spacing:1.3px;margin:34px 0 15px}.grid{display:grid;grid-template-columns:repeat(4,1fr);gap:12px}.tile{background:white;border:1px solid #edf0f3;border-radius:16px;padding:15px 4px;text-align:center;color:#424951;text-decoration:none;font-size:11px;overflow:hidden}.dot{width:35px;height:35px;border-radius:12px;background:#f0f2f5;margin:0 auto 9px;display:grid;place-items:center;font-size:16px;font-weight:650;color:#333}.foot{text-align:center;color:#b0b5bc;font-size:11px;margin-top:45px}
        </style></head><body><div class='brand'>PULSE</div><div class='tag'>A calmer way to explore the web.</div><form class='search' onsubmit='location.href="https://www.google.com/search?q="+encodeURIComponent(q.value);return false'><input id='q' placeholder='Search or enter website' autocomplete='off'></form><div class='title'>FAVORITES</div><div class='grid'>""" + tiles.joinToString("") { (u, n) -> "<a class='tile' href='$u'><div class='dot'>${n.take(1).uppercase()}</div>${n}</a>" } + "</div><div class='foot'>Simple by design · PULSE Browser</div></body></html>"
        currentWeb()?.loadDataWithBaseURL("https://pulse.local/", html, "text/html", "UTF-8", null)
        address.setText("")
    }

    private fun saveBookmark() {
        val url = currentWeb()?.url ?: return
        if (!url.startsWith("http")) { Toast.makeText(this, "Open a website first", Toast.LENGTH_SHORT).show(); return }
        val set = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (set.add(url)) { prefs.edit().putStringSet("bookmarks", set).apply(); Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show() }
        else Toast.makeText(this, "Already bookmarked", Toast.LENGTH_SHORT).show()
    }

    private fun saveHistory(url: String) {
        val old = prefs.getStringSet("history", emptySet())?.toMutableSet() ?: mutableSetOf()
        old.add(url); prefs.edit().putStringSet("history", old.toList().takeLast(100).toSet()).apply()
    }


    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val w = currentWeb()
        if (w?.canGoBack() == true) w.goBack() else if (tabs.size > 1) closeCurrentTab() else showHome()
    }

    override fun onDestroy() {
        tabs.forEach { it.web.stopLoading(); it.web.destroy() }; tabs.clear()
        super.onDestroy()
    }
}
