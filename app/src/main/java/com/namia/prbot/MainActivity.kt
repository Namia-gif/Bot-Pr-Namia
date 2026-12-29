package com.namia.prbot

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.JavascriptInterface
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var botRunning = false
    private var currentUrl = "https://pr.social/tasks"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webview)
        val btnPR = findViewById<Button>(R.id.btnPR)
        val btnInsta = findViewById<Button>(R.id.btnInsta)
        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnStop = findViewById<Button>(R.id.btnStop)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.databaseEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.loadWithOverviewMode = true
        webView.settings.useWideViewPort = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()

        webView.addJavascriptInterface(WebAppInterface(), "Android")

        webView.loadUrl(currentUrl)

        btnPR.setOnClickListener {
            currentUrl = "https://pr.social/tasks"
            webView.loadUrl(currentUrl)
        }

        btnInsta.setOnClickListener {
            currentUrl = "https://www.instagram.com/"
            webView.loadUrl(currentUrl)
        }

        btnStart.setOnClickListener {
            botRunning = true
            Toast.makeText(this, "Bot démarré", Toast.LENGTH_SHORT).show()
            lancerBot()
        }

        btnStop.setOnClickListener {
            botRunning = false
            Toast.makeText(this, "Bot arrêté", Toast.LENGTH_SHORT).show()
        }
    }

    private fun lancerBot() {
        if (!botRunning) return

        val script = """
            (function() {
                if (window.__namiaBotLoaded) return;
                window.__namiaBotLoaded = true;
                console.log('Bot injecte sur ' + location.hostname);
                function sleep(ms) { return new Promise(r => setTimeout(r, ms)); }
                async function clickByText(text) {
                    const els = document.querySelectorAll('button, a, [role="button"], div');
                    for (const el of els) {
                        const t = (el.innerText || '').trim();
                        if (t.length > 0 && t.length < 70 && t.includes(text)) {
                            el.click();
                            return true;
                        }
                    }
                    return false;
                }
                async function findLink() {
                    const a = document.querySelector('a[href*="instagram.com"]');
                    return a ? a.href : null;
                }
                async function loop() {
                    while (true) {
                        if (location.hostname.includes('pr.social')) {
                            await sleep(3000);
                            const tache = [...document.querySelectorAll('div, li, a, button, section, article')]
                                .find(el => /Instagram/i.test(el.innerText || '') && /places/i.test(el.innerText || ''));
                            if (tache) {
                                tache.click();
                                await sleep(2000);
                                clickByText('Commencer');
                                await sleep(2000);
                                const url = await findLink();
                                if (url) {
                                    location.href = url;
                                } else {
                                    clickByText('Tâche suivante');
                                }
                            }
                        } else if (location.hostname.includes('instagram.com')) {
                            await sleep(4000);
                            const boutons = document.querySelectorAll('button');
                            for (const b of boutons) {
                                const t = (b.innerText || '').trim();
                                if (/^(Suivre|S'abonner|Follow)$/i.test(t)) {
                                    b.click();
                                    await sleep(2000);
                                    break;
                                }
                            }
                            await sleep(1000);
                            history.back();
                        }
                        await sleep(2000);
                    }
                }
                loop();
            })();
        """.trimIndent()

        webView.evaluateJavascript(script, null)
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun log(message: String) {
            runOnUiThread {
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
