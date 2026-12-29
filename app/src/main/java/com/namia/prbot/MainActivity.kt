package com.namia.prbot

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var tvStatus: TextView
    private lateinit var tvCount: TextView
    private var botRunning = false
    private var botPaused = false
    private var tasksDone = 0

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webview)
        tvStatus = findViewById(R.id.tvStatus)
        tvCount = findViewById(R.id.tvCount)

        val tabPR = findViewById<Button>(R.id.tabPR)
        val tabIG = findViewById<Button>(R.id.tabIG)
        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnPause = findViewById<Button>(R.id.btnPause)
        val btnStop = findViewById<Button>(R.id.btnStop)
        val navHome = findViewById<Button>(R.id.navHome)
        val navWeb = findViewById<Button>(R.id.navWeb)
        val navScripts = findViewById<Button>(R.id.navScripts)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(WebAppInterface(), "Android")

        // Onglets
        tabPR.setOnClickListener {
            webView.loadUrl("https://pr.social/tasks")
            showWebView()
        }

        tabIG.setOnClickListener {
            webView.loadUrl("https://www.instagram.com/")
            showWebView()
        }

        // Contrôles
        btnStart.setOnClickListener {
            botRunning = true
            botPaused = false
            tvStatus.text = "Statut : En cours"
            Toast.makeText(this, "Bot démarré", Toast.LENGTH_SHORT).show()
            lancerBot()
        }

        btnPause.setOnClickListener {
            botPaused = !botPaused
            tvStatus.text = if (botPaused) "Statut : En pause" else "Statut : En cours"
        }

        btnStop.setOnClickListener {
            botRunning = false
            botPaused = false
            tvStatus.text = "Statut : Arrêté"
            Toast.makeText(this, "Bot arrêté", Toast.LENGTH_SHORT).show()
        }

        // Navigation
        navHome.setOnClickListener {
            webView.visibility = android.view.View.GONE
            tvStatus.visibility = android.view.View.VISIBLE
            tvCount.visibility = android.view.View.VISIBLE
        }

        navWeb.setOnClickListener {
            showWebView()
        }

        navScripts.setOnClickListener {
            Toast.makeText(this, "Bientôt", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showWebView() {
        webView.visibility = android.view.View.VISIBLE
        tvStatus.visibility = android.view.View.GONE
        tvCount.visibility = android.view.View.GONE
    }

    private fun lancerBot() {
        if (!botRunning) return

        val script = """
            (function() {
                if (window.__namiaBotLoaded) return;
                window.__namiaBotLoaded = true;
                function log(m) {
                    if (window.Android && window.Android.log) window.Android.log(m);
                }
                log('Bot injecte sur ' + location.hostname);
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
                            log('Recherche de tâche...');
                            const tache = [...document.querySelectorAll('div, li, a, button, section, article')]
                                .find(el => /Instagram/i.test(el.innerText || '') && /places/i.test(el.innerText || ''));
                            if (tache) {
                                log('Tâche trouvée');
                                tache.click();
                                await sleep(2000);
                                clickByText('Commencer');
                                await sleep(2000);
                                const url = await findLink();
                                if (url) {
                                    log('Lien trouvé, ouverture Instagram...');
                                    location.href = url;
                                } else {
                                    log('Pas de lien, tâche suivante');
                                    clickByText('Tâche suivante');
                                }
                            }
                        } else if (location.hostname.includes('instagram.com')) {
                            await sleep(4000);
                            log('Sur Instagram, recherche bouton Suivre...');
                            const boutons = document.querySelectorAll('button');
                            for (const b of boutons) {
                                const t = (b.innerText || '').trim();
                                if (/^(Suivre|S'abonner|Follow)$/i.test(t)) {
                                    log('Abonnement...');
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
                tvStatus.text = message
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
