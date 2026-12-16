package com.jdene.tinyking

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.webkit.WebViewAssetLoader

/**
 * 왕놀이 (Tiny King) — 전체 화면 WebView 한 장.
 *
 * 체험의 본체는 `assets/www/index.html` (Three.js 왕놀이 3D 샌드박스) 이고,
 * 이 액티비티는 그것을 화면 가득 띄우고 뒤로가기·몰입형 전체화면·저장 호출만 맡습니다.
 *
 * 0.1.0 — god-watch 0.1.8 에서 검증된 크래시 대응을 그대로 가져왔습니다:
 *  - 창에 뷰를 붙인(setContentView) 뒤에 전체화면 처리를 합니다(뷰가 붙기 전 insets 접근 금지).
 *  - 전체화면·WebView 준비·pause/resume/destroy 를 모두 try/catch 로 감싸,
 *    어느 한 단계가 실패해도 앱이 죽지 않고 화면에 안내 문구를 남깁니다.
 */
class MainActivity : Activity() {

    private var webView: WebView? = null
    private var rootContainer: FrameLayout? = null
    private var pageReady = false

    /** assets/ 를 https 출처로 제공합니다. file:// 보다 localStorage 저장이 확실합니다. */
    private val assetLoader: WebViewAssetLoader by lazy {
        WebViewAssetLoader.Builder()
            .setDomain(DOMAIN)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 창 설정 실패가 앱 종료로 이어지지 않게 한 겹 감쌉니다.
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } catch (t: Throwable) {
            Log.w(TAG, "FLAG_KEEP_SCREEN_ON 설정 실패", t)
        }

        // 1) 먼저 화면(루트 뷰)을 붙입니다. 이후에 전체화면·WebView 를 다룹니다.
        val container = FrameLayout(this).apply {
            setBackgroundColor(BG_COLOR)
        }
        setContentView(container)
        rootContainer = container

        // 0) 지난 실행이 try/catch 로도 못 잡는 지점(WebView 내부 스레드 등)에서 죽었다면,
        //    또 조용히 꺼지는 대신 원인을 화면에 보여 줍니다. (사용자가 캡처해서 보낼 수 있음)
        val lastCrash = readLastCrash()
        if (lastCrash != null) {
            showCrashReport(lastCrash)
            return
        }
        installCrashHandler()

        if (BuildConfig.DEBUG) {
            // 디버그 빌드에서만 원격 디버깅을 켭니다. 실패해도 무시합니다.
            try {
                @Suppress("DEPRECATION")
                WebView.setWebContentsDebuggingEnabled(true)
            } catch (t: Throwable) {
                Log.w(TAG, "WebView 디버깅 활성화 실패", t)
            }
        }

        // 2) WebView 준비 — 어떤 예외가 나도 앱을 죽이지 않고 안내 문구로 대체합니다.
        try {
            val created = createWebView()
            container.addView(
                created,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            webView = created
            // 3) 뷰가 창에 붙은 다음 프레임에서 전체화면으로 전환합니다.
            created.post { hideSystemBars() }
        } catch (t: Throwable) {
            Log.e(TAG, "WebView 초기화 실패", t)
            showFallback("화면을 준비하지 못했습니다.\n" + describe(t))
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        val view = WebView(this)
        view.setBackgroundColor(BG_COLOR)
        view.overScrollMode = View.OVER_SCROLL_NEVER
        view.isVerticalScrollBarEnabled = false
        view.isHorizontalScrollBarEnabled = false

        view.settings.apply {
            javaScriptEnabled = true
            // 통치 상태 자동 저장(localStorage)을 위해 반드시 필요합니다.
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = false
            textZoom = 100
            builtInZoomControls = false
            displayZoomControls = false
            setSupportZoom(false)
        }

        // 웹 쪽 console.log 를 logcat 으로 넘겨 디버깅을 돕습니다.
        view.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(
                consoleMessage: android.webkit.ConsoleMessage
            ): Boolean {
                Log.d(
                    TAG,
                    "${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                )
                return true
            }
        }

        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

            override fun onPageFinished(view: WebView?, url: String?) {
                pageReady = true
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: android.webkit.WebResourceError?
            ) {
                // 메인 문서가 실패하면 화면이 캄캄해지므로 원인을 남깁니다.
                if (request?.isForMainFrame == true) {
                    Log.e(TAG, "페이지 로드 실패: ${error?.errorCode} ${error?.description}")
                }
            }
        }

        view.loadUrl(PAGE_URL)
        return view
    }

    /** WebView 를 못 띄웠을 때 보여 줄 안내 화면. 누르면 앱을 다시 시작합니다. */
    private fun showFallback(message: String) {
        showFullScreenMessage(message, onTap = { recreate() })
    }

    /** 지난 실행의 크래시 기록을 보여 줍니다. 누르면 기록을 지우고 다시 시작합니다. */
    private fun showCrashReport(text: String) {
        showFullScreenMessage(
            "지난 실행이 오류로 종료되었습니다.\n아래 내용을 캡처해서 보내 주시면 원인을 찾을 수 있습니다.\n\n" +
                text.take(1200) +
                "\n\n(화면을 누르면 기록을 지우고 다시 시작합니다)",
            onTap = {
                try {
                    java.io.File(filesDir, CRASH_FILE).delete()
                } catch (_: Throwable) {
                }
                recreate()
            }
        )
    }

    private fun showFullScreenMessage(message: String, onTap: () -> Unit) {
        val container = rootContainer ?: return
        val text = TextView(this).apply {
            text = message
            setTextColor(Color.parseColor("#E8EEFC"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(BG_COLOR)
            isClickable = true
            setOnClickListener { onTap() }
        }
        container.removeAllViews()
        container.addView(
            text,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    /**
     * 다음 실행에서 원인을 볼 수 있도록 잡지 못한 예외를 파일로 남깁니다.
     * (try/catch 는 이 스레드의 동기 예외만 잡습니다. WebView 내부 스레드처럼
     *  비동기로 터지는 예외는 여기서 기록해야 다음 실행에서 볼 수 있습니다)
     */
    private fun installCrashHandler() {
        try {
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    val text = buildString {
                        append("시각: ").append(java.text.SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss", java.util.Locale.KOREA
                        ).format(java.util.Date())).append('\n')
                        append("기기: ").append(Build.MANUFACTURER).append(' ')
                            .append(Build.MODEL).append(" / Android ").append(Build.VERSION.RELEASE)
                            .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                        append("스레드: ").append(thread.name).append('\n')
                        append("버전: ").append(BuildConfig.VERSION_NAME).append('\n')
                        append("오류: ").append(error.javaClass.name).append(": ")
                            .append(error.message ?: "").append('\n')
                        append("\n")
                        append(error.stackTrace.take(12).joinToString("\n") { "  at $it" })
                    }
                    java.io.File(filesDir, CRASH_FILE).writeText(text)
                    Log.e(TAG, "크래시 기록 저장", error)
                } catch (_: Throwable) {
                    // 기록에 실패해도 원래 동작(종료)은 그대로입니다.
                }
                previous?.uncaughtException(thread, error)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "크래시 기록기 설치 실패", t)
        }
    }

    private fun readLastCrash(): String? = try {
        val file = java.io.File(filesDir, CRASH_FILE)
        if (file.exists()) file.readText().trim().ifEmpty { null } else null
    } catch (t: Throwable) {
        null
    }

    private fun describe(t: Throwable): String {
        val name = t.javaClass.simpleName
        val msg = t.message?.take(160).orEmpty()
        return if (msg.isEmpty()) "($name)" else "($name: $msg)"
    }

    /** 상태 표시줄·내비게이션 바를 숨겨 게임 화면을 가득 채웁니다. */
    private fun hideSystemBars() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.let { controller ->
                    controller.hide(WindowInsets.Type.systemBars())
                    controller.systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    )
            }
        } catch (t: Throwable) {
            // 기기·OS 별로 insets 제어가 예외를 던질 수 있습니다. 전체화면만 포기하고 계속 갑니다.
            Log.w(TAG, "전체화면 전환 실패", t)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    /**
     * 뒤로가기: 웹 쪽이 먼저 처리할 수 있으면(팝업 닫기 등) 그대로 두고,
     * 처리하지 못했을 때만 앱을 나갑니다.
     */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val view = webView
        if (view == null || !pageReady) {
            finish()
            return
        }
        try {
            view.evaluateJavascript(
                "(window.tinykingBack && window.tinykingBack()) ? 'handled' : 'pass'"
            ) { result ->
                if (result?.contains("handled") != true) finish()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "뒤로가기 처리 실패", t)
            finish()
        }
    }

    override fun onPause() {
        // 백그라운드로 갈 때 통치 상태를 한 번 저장합니다.
        webView?.let { view ->
            try {
                if (pageReady) {
                    view.evaluateJavascript(
                        "window.tinykingSave && window.tinykingSave()", null
                    )
                }
                view.onPause()
            } catch (t: Throwable) {
                Log.w(TAG, "onPause 처리 실패", t)
            }
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        try {
            webView?.onResume()
        } catch (t: Throwable) {
            Log.w(TAG, "onResume 처리 실패", t)
        }
        hideSystemBars()
    }

    override fun onDestroy() {
        webView?.let { view ->
            try {
                view.stopLoading()
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
            } catch (t: Throwable) {
                Log.w(TAG, "WebView 정리 실패", t)
            }
        }
        webView = null
        pageReady = false
        super.onDestroy()
    }

    private companion object {
        const val TAG = "TinyKing"
        const val DOMAIN = "appassets.androidplatform.net"
        const val PAGE_URL = "https://$DOMAIN/assets/www/index.html"
        const val CRASH_FILE = "last_crash.txt"
        val BG_COLOR: Int = Color.parseColor("#070B14")
    }
}
