package com.glassworld.gwhome

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch
import java.net.URLEncoder

class MainActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var loginPanel: LinearLayout
    private lateinit var credentialManager: CredentialManager

    private val homeUrl by lazy { getString(R.string.home_url) }
    private val googleServerClientId by lazy { getString(R.string.google_server_client_id) }
    private val ssoPostUrl by lazy { getString(R.string.sso_post_url) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        credentialManager = CredentialManager.create(this)

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            addJavascriptInterface(AndroidBridge(), "GlassWorldAndroid")
            webViewClient = GlassWorldWebViewClient()
        }

        enableWebAuthenticationIfSupported()

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        loginPanel = createLoginPanel()

        val root = FrameLayout(this).apply {
            addView(webView)
            addView(progressBar)
            addView(loginPanel)
        }
        setContentView(root)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        webView.loadUrl(homeUrl)
    }

    private fun createLoginPanel(): LinearLayout {
        val title = TextView(this).apply {
            text = getString(R.string.login_title)
            textSize = 20f
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply {
            text = getString(R.string.google_login_button)
            setOnClickListener { signInWithGoogle() }
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFFFFFFFF.toInt())
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            addView(title, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 32
            })
        }
    }

    private fun enableWebAuthenticationIfSupported() {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION)) {
            WebSettingsCompat.setWebAuthenticationSupport(
                webView.settings,
                WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_APP
            )
        }
    }

    private fun signInWithGoogle() {
        if (googleServerClientId.contains("YOUR_WEB_CLIENT_ID")) {
            Toast.makeText(this, R.string.google_client_id_missing, Toast.LENGTH_LONG).show()
            loginPanel.visibility = View.VISIBLE
            return
        }

        lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE
            runCatching {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(googleServerClientId)
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(
                    request = request,
                    context = this@MainActivity
                )

                val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
                postGoogleTokenToWeb(credential.idToken)
                loginPanel.visibility = View.GONE
            }.onFailure { throwable ->
                loginPanel.visibility = View.VISIBLE
                val message = when (throwable) {
                    is GetCredentialException -> getString(R.string.google_login_failed)
                    is GoogleIdTokenParsingException -> getString(R.string.google_token_parse_failed)
                    else -> throwable.localizedMessage ?: getString(R.string.google_login_failed)
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
            }
            progressBar.visibility = View.GONE
        }
    }

    private fun postGoogleTokenToWeb(idToken: String) {
        val body = buildString {
            append("id_token=")
            append(URLEncoder.encode(idToken, Charsets.UTF_8.name()))
            append("&provider=google")
            append("&source=android_webview")
        }
        webView.postUrl(ssoPostUrl, body.toByteArray(Charsets.UTF_8))
    }

    private fun isGoogleAuthUrl(url: String): Boolean {
        val host = Uri.parse(url).host.orEmpty()
        return host == "accounts.google.com" || host.endsWith(".accounts.google.com")
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun requestGoogleLogin() {
            runOnUiThread { signInWithGoogle() }
        }
    }

    inner class GlassWorldWebViewClient : WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            progressBar.visibility = View.VISIBLE
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            progressBar.visibility = View.GONE
        }

        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val url = request?.url?.toString().orEmpty()
            if (isGoogleAuthUrl(url)) {
                signInWithGoogle()
                return true
            }
            return false
        }
    }
}
