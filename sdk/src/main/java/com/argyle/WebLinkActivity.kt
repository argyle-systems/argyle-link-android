package com.argyle

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject
import java.io.File
import java.net.URI

internal class WebLinkActivity : ComponentActivity() {

    private var webView: WebView? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var cameraImageUri: Uri? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val picked = if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { arrayOf(it) } ?: cameraImageUri?.let { arrayOf(it) }
        } else {
            null
        }
        filePathCallback?.onReceiveValue(picked)
        filePathCallback = null
        cameraImageUri = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_CREATED, true)
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val config = ArgyleLink.config
        if (savedInstanceState?.getBoolean(KEY_CREATED) == true) {
            config?.onClose?.invoke()
            finish()
            return
        }
        if (config == null) {
            finish()
            return
        }

        WindowCompat.enableEdgeToEdge(window)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        val webView = createWebView(config)
        this.webView = webView
        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
            addView(webView)
        }
        setContentView(container)
        ViewCompat.setOnApplyWindowInsetsListener(container) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        onBackPressedDispatcher.addCallback(this) { closeFromBack() }
        ArgyleLink.activity = this
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(config: LinkConfig): WebView {
        val scriptUrl = config.internalConfig?.webLinkScriptUrl ?: DEFAULT_SCRIPT_URL
        val callbacksBridge = WebCallbacksBridge.build(
            bridgeName = BRIDGE_NAME,
            config = config,
            evalJavascript = ::evaluateJavascript
        )
        val html = assets.open(HTML_ASSET).bufferedReader().use { it.readText() }
            .replace("__WEB_LINK_URL__", scriptUrl)
            .replace(
                "// ARGYLE_INIT_PARAMS",
                (listOf(WebLinkInitParams.build(config)) + callbacksBridge.jsDefinitions).joinToString("\n")
            )

        return WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowContentAccess = true
            addJavascriptInterface(WebLinkBridge(this@WebLinkActivity, callbacksBridge), BRIDGE_NAME)
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    callback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    launchFileChooser(callback, fileChooserParams)
                    return true
                }
            }
            loadDataWithBaseURL(baseUrlOf(scriptUrl), html, "text/html", "UTF-8", null)
        }
    }

    fun evaluateJavascript(script: String) {
        runOnUiThread { webView?.evaluateJavascript(script, null) }
    }

    fun closeLink() {
        evaluateJavascript("window.argyle ? window.argyle.close() : argyleCloseNatively();")
    }

    private fun closeFromBack() {
        val webView = webView ?: return finishWithOnClose()
        webView.evaluateJavascript(
            "(function() { if (window.argyle) { window.argyle.close(); return true; } if (typeof argyleCloseNatively === 'function') { argyleCloseNatively(); return true; } return false; })();"
        ) { result ->
            if (result != "true") finishWithOnClose()
        }
    }

    private fun finishWithOnClose() {
        if (isFinishing) return
        ArgyleLink.config?.onClose?.invoke()
        finish()
    }

    fun onAppAvailabilityCheck(data: String) {
        val packageName = packageNameFrom(data) ?: return
        val canOpen = packageManager.getLaunchIntentForPackage(packageName) != null
        evaluateJavascript(
            "window.dispatchEvent(new CustomEvent('ArgyleSupportedNativeAppCheck', { detail: { canOpen: $canOpen } }));"
        )
    }

    fun onOpenApp(data: String) {
        val packageName = packageNameFrom(data) ?: return
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
    }

    private fun launchFileChooser(
        callback: ValueCallback<Array<Uri>>?,
        fileChooserParams: WebChromeClient.FileChooserParams?
    ) {
        filePathCallback?.onReceiveValue(null)
        filePathCallback = callback

        val cameraUri = createCameraPhotoUri()
        cameraImageUri = cameraUri
        val imageCaptureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            .putExtra(MediaStore.EXTRA_OUTPUT, cameraUri)

        val fileSelectionIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.let { types ->
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    types.map { if (it == ".pdf") "application/pdf" else it }.toTypedArray()
                )
            }
        }

        fileChooserLauncher.launch(
            Intent(Intent.ACTION_CHOOSER)
                .putExtra(Intent.EXTRA_INTENT, fileSelectionIntent)
                .putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(imageCaptureIntent))
        )
    }

    private fun createCameraPhotoUri(): Uri {
        cacheDir.listFiles()?.filter { it.name.startsWith(PHOTO_NAME_PREFIX) }?.forEach { it.delete() }
        val file = File.createTempFile(PHOTO_NAME_PREFIX, ".jpeg", cacheDir)
        return FileProvider.getUriForFile(this, "$packageName.argyle.provider", file)
    }

    override fun onDestroy() {
        if (ArgyleLink.activity === this) {
            ArgyleLink.activity = null
        }
        if (isFinishing) {
            ArgyleLink.onFinished()
        }
        webView?.let {
            it.removeJavascriptInterface(BRIDGE_NAME)
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    companion object {
        internal const val DEFAULT_SCRIPT_URL = "https://plugin.argyle.com/argyle.web.v5.js"
        private const val BRIDGE_NAME = "ArgyleAndroidNativeSdkBridge"
        private const val HTML_ASSET = "arg_web_link.html"
        private const val KEY_CREATED = "argyle_created"
        private const val PHOTO_NAME_PREFIX = "CameraPhoto "

        internal fun newIntent(context: Context) =
            Intent(context, WebLinkActivity::class.java).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

        internal fun baseUrlOf(scriptUrl: String): String {
            val uri = URI(scriptUrl)
            return "${uri.scheme}://${uri.rawAuthority}/"
        }

        private fun packageNameFrom(data: String): String? =
            runCatching { JSONObject(data).optString("id") }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
}

internal class WebLinkBridge(
    private val activity: WebLinkActivity,
    private val callbacksBridge: WebCallbacksBridge
) {
    private val handler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onActionCloseSdk() {
        handler.post { activity.finish() }
    }

    @JavascriptInterface
    fun onCallbackHandle(name: String, data: String) {
        handler.post { callbacksBridge.handle(name = name, encodedData = data) }
    }

    @JavascriptInterface
    fun onAppAvailabilityCheck(data: String) {
        handler.post { activity.onAppAvailabilityCheck(data) }
    }

    @JavascriptInterface
    fun onOpenApp(data: String) {
        handler.post { activity.onOpenApp(data) }
    }
}
