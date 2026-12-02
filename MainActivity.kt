package ba.bihamk.dispecerskicentar

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.*

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var uploadCallback: ValueCallback<Array<Uri>>? = null
    private val prefs by lazy { getSharedPreferences("dc_mobile", MODE_PRIVATE) }
    private val defaultAddress = "http://192.168.1.94:5000"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.settings.loadsImagesAutomatically = true
        web.settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url ?: return false
                return if (url.scheme == "http" || url.scheme == "https") false else try {
                    startActivity(Intent(Intent.ACTION_VIEW, url)); true
                } catch (_: Exception) { true }
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
                uploadCallback?.onReceiveValue(null)
                uploadCallback = callback
                val intent = params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*"; addCategory(Intent.CATEGORY_OPENABLE) }
                return try { startActivityForResult(intent, 401); true } catch (_: Exception) { uploadCallback = null; false }
            }
        }
        web.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this, "Preuzimanje nije moguće otvoriti na ovom uređaju.", Toast.LENGTH_LONG).show()
            }
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 4, 8, 4)
        }
        val serverButton = Button(this).apply {
            text = "Server"
            setOnClickListener { askForServerAddress(prefs.getString("server_url", defaultAddress) ?: defaultAddress) }
        }
        val refreshButton = Button(this).apply {
            text = "Osvježi"
            setOnClickListener { web.reload() }
        }
        toolbar.addView(serverButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        toolbar.addView(refreshButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(toolbar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(web, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        val address = prefs.getString("server_url", null)
        if (address.isNullOrBlank()) askForServerAddress(defaultAddress) else loadServer(address)
    }

    private fun normalize(value: String): String {
        var s = value.trim().trimEnd('/')
        if (s.isNotEmpty() && !s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
        return s
    }

    private fun loadServer(value: String) {
        val address = normalize(value)
        if (address.isBlank()) { askForServerAddress(defaultAddress); return }
        prefs.edit().putString("server_url", address).apply()
        web.loadUrl(address)
    }

    private fun askForServerAddress(initial: String) {
        val input = EditText(this).apply {
            setSingleLine(true)
            hint = "http://192.168.1.94:5000"
            setText(initial)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        AlertDialog.Builder(this)
            .setTitle("Adresa Dispečerskog centra")
            .setMessage("Unesi IP adresu računara na kojem je pokrenut Dispečerski centar. Telefon i računar moraju biti na istoj Wi‑Fi mreži.")
            .setView(input)
            .setPositiveButton("Sačuvaj i poveži se") { _, _ -> loadServer(input.text.toString()) }
            .setNegativeButton("Odustani") { _, _ -> Toast.makeText(this, "Unesi adresu servera da bi aplikacija radila.", Toast.LENGTH_LONG).show() }
            .setNeutralButton("Promijeni adresu kasnije", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menu.add("Promijeni adresu servera").setOnMenuItemClickListener { askForServerAddress(prefs.getString("server_url", defaultAddress) ?: defaultAddress); true }
        menu.add("Osvježi").setOnMenuItemClickListener { web.reload(); true }
        return true
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 401) {
            val result = if (resultCode == RESULT_OK && data != null) WebChromeClient.FileChooserParams.parseResult(resultCode, data) else null
            uploadCallback?.onReceiveValue(result)
            uploadCallback = null
        }
    }
}
