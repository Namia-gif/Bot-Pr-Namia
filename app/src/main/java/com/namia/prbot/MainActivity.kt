package com.namia.prbot

import android.Manifest
import android.net.Uri
import java.security.MessageDigest
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var dashboard: View
    private lateinit var webView: WebView
    private lateinit var statusText: TextView
    private lateinit var countersText: TextView
    private lateinit var durationText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var progressText: TextView
    private lateinit var consoleText: TextView
    private lateinit var consoleScroll: ScrollView
    private lateinit var btnStart: Button
    private lateinit var btnPause: Button
    private lateinit var btnStop: Button
    private lateinit var splash: View
    private lateinit var splashBar: ProgressBar
    private lateinit var btnScripts: Button
    private lateinit var scriptsPanel: View
    private lateinit var btnSpeedPrudent: Button
    private lateinit var btnSpeedAuto: Button
    private lateinit var speedInfo: TextView
    private var vitesse = "Prudente"
    private lateinit var connexionText: TextView
    private lateinit var historiqueText: TextView
    private val historique = mutableListOf<String>()
    private lateinit var pageAccueil: View
    private lateinit var pageScripts: View
    private lateinit var pageMessages: View
    private lateinit var pageHistorique: View
    private lateinit var pageConsole: View
    private lateinit var btnNavAccueil: Button
    private lateinit var btnNavScripts: Button
    private lateinit var btnNavMessages: Button
    private lateinit var btnNavHistorique: Button
    private lateinit var btnNavConsole: Button
    private lateinit var messagesText: TextView
    private val messages = mutableListOf<String>()
    private lateinit var activation: View
    private lateinit var codeInput: EditText
    private lateinit var erreurText: TextView
    private lateinit var btnActiver: Button
    private var essaisRates = 0
    private lateinit var majText: TextView
    private lateinit var versionText: TextView
    private lateinit var btnVerifierMaj: Button
    private lateinit var btnTelecharger: Button
    private var lienMaj: String? = null

    private var running = false
    private var paused = false
    private var validees = 0
    private var gainTotal = 0.0
    private var debut = 0L
    private var dernierRetour = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (running && !paused) majDuree()
            majConnexion()
            handler.postDelayed(this, 1000)
        }
    }

    private val demandePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        lierVues()
        configurerWebView()
        demarrerSplash()

        btnStart.setOnClickListener { demarrer() }
        btnPause.setOnClickListener { basculerPause() }
        btnStop.setOnClickListener { arreter() }
        btnScripts.setOnClickListener { basculerScripts() }
        btnSpeedPrudent.setOnClickListener { choisirVitesse("Prudente") }
        btnSpeedAuto.setOnClickListener { choisirVitesse("Auto") }
        btnNavAccueil.setOnClickListener { afficherPage(pageAccueil, btnNavAccueil) }
        btnNavScripts.setOnClickListener { afficherPage(pageScripts, btnNavScripts) }
        btnNavMessages.setOnClickListener { afficherPage(pageMessages, btnNavMessages) }
        btnNavHistorique.setOnClickListener { afficherPage(pageHistorique, btnNavHistorique) }
        btnNavConsole.setOnClickListener { afficherPage(pageConsole, btnNavConsole) }
        btnActiver.setOnClickListener { verifierCode() }
        versionText.text = "Version $VERSION_ACTUELLE · build $BUILD_ACTUEL"
        btnVerifierMaj.setOnClickListener { verifierMiseAJour() }
        btnTelecharger.setOnClickListener {
            lienMaj?.let { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
        }
        findViewById<Button>(R.id.btnRefresh).setOnClickListener {
            if (webView.visibility == View.VISIBLE) webView.reload()
            else log("Ouvre PR.SOCIAL ou Instagram pour actualiser la page")
        }
        findViewById<Button>(R.id.btnQuit).setOnClickListener {
            arreter()
            finishAffinity()
        }
        findViewById<Button>(R.id.tabPR).setOnClickListener { afficherWeb(PR_URL) }
        findViewById<Button>(R.id.tabIG).setOnClickListener { afficherWeb(IG_URL) }

        majAffichage()
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun lierVues() {
        dashboard = findViewById(R.id.dashboard)
        webView = findViewById(R.id.webview)
        statusText = findViewById(R.id.statusText)
        countersText = findViewById(R.id.countersText)
        durationText = findViewById(R.id.durationText)
        progressBar = findViewById(R.id.progressBar)
        progressText = findViewById(R.id.progressText)
        consoleText = findViewById(R.id.consoleText)
        consoleScroll = findViewById(R.id.consoleScroll)
        btnStart = findViewById(R.id.btnStart)
        btnPause = findViewById(R.id.btnPause)
        btnStop = findViewById(R.id.btnStop)
        progressBar.max = OBJECTIF
        splash = findViewById(R.id.splash)
        splashBar = findViewById(R.id.splashBar)
        btnScripts = findViewById(R.id.btnScripts)
        scriptsPanel = findViewById(R.id.scriptsPanel)
        btnSpeedPrudent = findViewById(R.id.btnSpeedPrudent)
        btnSpeedAuto = findViewById(R.id.btnSpeedAuto)
        speedInfo = findViewById(R.id.speedInfo)
        connexionText = findViewById(R.id.connexionText)
        historiqueText = findViewById(R.id.historiqueText)
        pageAccueil = findViewById(R.id.pageAccueil)
        pageScripts = findViewById(R.id.pageScripts)
        pageMessages = findViewById(R.id.pageMessages)
        pageHistorique = findViewById(R.id.pageHistorique)
        pageConsole = findViewById(R.id.pageConsole)
        btnNavAccueil = findViewById(R.id.btnNavAccueil)
        btnNavScripts = findViewById(R.id.btnNavScripts)
        btnNavMessages = findViewById(R.id.btnNavMessages)
        btnNavHistorique = findViewById(R.id.btnNavHistorique)
        btnNavConsole = findViewById(R.id.btnNavConsole)
        messagesText = findViewById(R.id.messagesText)
        activation = findViewById(R.id.activation)
        codeInput = findViewById(R.id.codeInput)
        erreurText = findViewById(R.id.erreurText)
        btnActiver = findViewById(R.id.btnActiver)
        majText = findViewById(R.id.majText)
        versionText = findViewById(R.id.versionText)
        btnVerifierMaj = findViewById(R.id.btnVerifierMaj)
        btnTelecharger = findViewById(R.id.btnTelecharger)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configurerWebView() {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = true
        webView.settings.userAgentString = USER_AGENT
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                // Le script est réinjecté à chaque page tant que le bot tourne
                if (running && !paused) view?.evaluateJavascript(SCRIPT_BOT, null)
            }
        }
        webView.addJavascriptInterface(Pont(), "Android")
    }

    private fun afficherWeb(url: String) {
        dashboard.visibility = View.GONE
        webView.visibility = View.VISIBLE
        val hote = url.substringAfter("//").substringBefore("/")
        if (!(webView.url ?: "").contains(hote)) webView.loadUrl(url)
    }

    private fun demarrer() {
        if (running) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            demandePermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        running = true
        paused = false
        debut = System.currentTimeMillis()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        BotService.mettreAJour(this, "Bot en marche")
        if (webView.url == null) webView.loadUrl(PR_URL)
        else webView.evaluateJavascript(SCRIPT_BOT, null)
        log("Bot démarré")
        ajouterMessage("info", "Bot démarré")
        majAffichage()
    }

    private fun basculerPause() {
        if (!running) return
        paused = !paused
        webView.evaluateJavascript("window.__namiaPause = $paused;", null)
        val texte = if (paused) "Bot en pause" else "Bot en marche"
        BotService.mettreAJour(this, texte)
        log(texte)
        ajouterMessage("info", texte)
        majAffichage()
    }

    private fun arreter() {
        if (!running) return
        running = false
        paused = false
        webView.evaluateJavascript("window.__namiaStop = true;", null)
        stopService(Intent(this, BotService::class.java))
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        log("Bot arrêté")
        ajouterMessage("info", "Bot arrêté")
        majAffichage()
    }

    // Écran d'accueil : une barre qui se remplit en 3 secondes, puis fondu vers le tableau de bord
    private fun demarrerSplash() {
        val anim = ValueAnimator.ofInt(0, 100)
        anim.duration = 3000L
        anim.addUpdateListener { splashBar.progress = it.animatedValue as Int }
        anim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                splash.animate().alpha(0f).setDuration(300).withEndAction {
                    splash.visibility = View.GONE
                    verifierActivation()
                }.start()
            }
        })
        anim.start()
    }

    // Carte Scripts : affiche ou masque la liste des scripts
    private fun basculerScripts() {
        val visible = scriptsPanel.visibility == View.VISIBLE
        scriptsPanel.visibility = if (visible) View.GONE else View.VISIBLE
        btnScripts.text = if (visible) "Afficher" else "Masquer"
    }

    // Carte Vitesse : change la vitesse affichée (Haute vitesse reste désactivée)
    private fun choisirVitesse(nom: String) {
        vitesse = nom
        speedInfo.text = if (nom == "Prudente") {
            "Prudente · délais longs, protège le compte"
        } else {
            "Auto · délais moyens, équilibré"
        }
        btnSpeedPrudent.setBackgroundResource(if (nom == "Prudente") R.drawable.tab_selected else R.drawable.btn_bg)
        btnSpeedAuto.setBackgroundResource(if (nom == "Auto") R.drawable.tab_selected else R.drawable.btn_bg)
        log("Vitesse : $nom")
    }

    // Carte Connexion : Wi-Fi, données mobiles ou hors ligne
    private fun majConnexion() {
        val cm = getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        connexionText.text = when {
            caps == null -> "Hors ligne"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Connecté · Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Connecté · 4G / données mobiles"
            else -> "Connecté"
        }
    }

    // Carte Historique : les 10 dernières tâches validées
    private fun ajouterHistorique(gain: Double) {
        val heure = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date())
        historique.add(0, "$heure · PR.SOCIAL · +\$" + String.format(Locale.US, "%.4f", gain))
        if (historique.size > 10) historique.removeAt(historique.size - 1)
        historiqueText.text = historique.joinToString("\n")
    }

    // Barre du bas : affiche une page et met en évidence son bouton
    private fun afficherPage(page: View, bouton: Button) {
        listOf(pageAccueil, pageScripts, pageMessages, pageHistorique, pageConsole)
            .forEach { it.visibility = View.GONE }
        page.visibility = View.VISIBLE
        listOf(btnNavAccueil, btnNavScripts, btnNavMessages, btnNavHistorique, btnNavConsole)
            .forEach { it.setBackgroundResource(R.drawable.btn_bg) }
        bouton.setBackgroundResource(R.drawable.tab_selected)
    }

    // Page Messages : événements du bot (info, validée, erreur)
    private fun ajouterMessage(type: String, texte: String) {
        val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        val repere = when (type) {
            "erreur" -> "[ERREUR]"
            "validee" -> "[OK]"
            else -> "[INFO]"
        }
        messages.add(0, "$heure $repere $texte")
        if (messages.size > 30) messages.removeAt(messages.size - 1)
        messagesText.text = messages.joinToString("\n")
    }

    // Affiche l'écran d'activation si l'application n'a pas encore été activée
    private fun verifierActivation() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        if (!prefs.getBoolean("active", false)) activation.visibility = View.VISIBLE
    }

    private fun empreinte(code: String): String =
        MessageDigest.getInstance("SHA-256").digest(code.toByteArray())
            .joinToString("") { "%02x".format(it) }

    // Vérifie le code saisi : aucun code en clair n'est stocké dans l'application
    private fun verifierCode() {
        if (essaisRates >= MAX_ESSAIS) {
            erreurText.text = "Trop d'essais. Attends une minute."
            return
        }
        val code = codeInput.text.toString().trim().uppercase(Locale.ROOT)
        if (code.isEmpty()) return
        if (EMPREINTES.contains(empreinte(code))) {
            getSharedPreferences(PREF, MODE_PRIVATE).edit().putBoolean("active", true).apply()
            activation.visibility = View.GONE
            erreurText.text = ""
            ajouterMessage("info", "Application activée")
        } else {
            essaisRates++
            erreurText.text = "Code incorrect"
            if (essaisRates >= MAX_ESSAIS) {
                handler.postDelayed({
                    essaisRates = 0
                    erreurText.text = ""
                }, DELAI_BLOCAGE)
            }
        }
    }

    // Lit version.json sur GitHub, en arrière-plan, et compare les numéros de build
    private fun verifierMiseAJour() {
        majText.text = "Vérification..."
        lienMaj = null
        btnTelecharger.visibility = View.GONE
        Thread {
            try {
                val connexion = java.net.URL(URL_VERSION).openConnection() as java.net.HttpURLConnection
                connexion.connectTimeout = 8000
                connexion.readTimeout = 8000
                val json = org.json.JSONObject(connexion.inputStream.bufferedReader().use { it.readText() })
                connexion.disconnect()
                val buildDistant = json.getInt("build")
                val nomDistant = json.optString("version", "")
                val lien = json.optString("url", "")
                runOnUiThread {
                    if (buildDistant > BUILD_ACTUEL) {
                        majText.text = "Nouvelle version disponible : $nomDistant (build $buildDistant)"
                        ajouterMessage("info", "Nouvelle version disponible : $nomDistant")
                        if (lien.isNotEmpty()) {
                            lienMaj = lien
                            btnTelecharger.visibility = View.VISIBLE
                        }
                    } else {
                        majText.text = "Application à jour (build $BUILD_ACTUEL)"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { majText.text = "Vérification impossible (vérifie la connexion)" }
            }
        }.start()
    }

    private fun majAffichage() {
        statusText.text = when {
            !running -> "Bot : Arrêté"
            paused -> "Bot : En pause"
            else -> "Bot : En cours"
        }
        countersText.text = "Tâches validées : $validees · Gain estimé : $" +
            String.format(Locale.US, "%.4f", gainTotal)
        progressBar.progress = minOf(validees, OBJECTIF)
        progressText.text = "$validees / $OBJECTIF"
        btnPause.text = if (paused) "Reprendre" else "Pause"
        btnStart.isEnabled = !running
        btnPause.isEnabled = running
        btnStop.isEnabled = running
    }

    private fun majDuree() {
        val secondes = (System.currentTimeMillis() - debut) / 1000
        durationText.text = String.format(Locale.US, "Durée : %02d:%02d", secondes / 60, secondes % 60)
    }

    private fun log(message: String) {
        val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        consoleText.append("[$heure] $message\n")
        if (consoleText.length() > 20000) {
            consoleText.text = consoleText.text.toString().takeLast(10000)
        }
        consoleScroll.post { consoleScroll.fullScroll(View.FOCUS_DOWN) }
    }

    // Double appui sur Retour : revient au tableau de bord (la page reste chargée)
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.visibility != View.VISIBLE) {
            super.onBackPressed()
            return
        }
        val maintenant = System.currentTimeMillis()
        if (maintenant - dernierRetour < 1500) {
            webView.visibility = View.GONE
            dashboard.visibility = View.VISIBLE
            dernierRetour = 0L
        } else {
            dernierRetour = maintenant
            Toast.makeText(this, "Appuie encore pour revenir au tableau de bord", Toast.LENGTH_SHORT).show()
        }
    }

    // Reçoit les messages du script injecté dans la page
    inner class Pont {
        @JavascriptInterface
        fun onLog(message: String) {
            runOnUiThread { log(message) }
        }

        @JavascriptInterface
        fun onTache(gain: Double) {
            runOnUiThread {
                validees++
                gainTotal += gain
                ajouterHistorique(gain)
                ajouterMessage("validee", "Tâche validée · +\$" + String.format(Locale.US, "%.4f", gain))
                majAffichage()
                if (running) BotService.mettreAJour(this@MainActivity, "Tâches validées : $validees")
            }
        }
    }

    companion object {
        private const val PR_URL = "https://pr.social/tasks"
        private const val IG_URL = "https://www.instagram.com/"
        private const val OBJECTIF = 50
        // À augmenter à chaque nouvelle version, et à reporter dans version.json
        private const val BUILD_ACTUEL = 1
        private const val VERSION_ACTUELLE = "1.0"
        private const val URL_VERSION =
            "https://raw.githubusercontent.com/Namia-gif/Bot-Pr-Namia/main/version.json"
        private const val PREF = "namia_prefs"
        private const val MAX_ESSAIS = 5
        private const val DELAI_BLOCAGE = 60000L

        // Empreintes SHA-256 des codes d'activation (une par ligne, sans les codes en clair)
        private val EMPREINTES = setOf<String>(
            "cc095e4bc6ff9eed295743cc130f262d25ef829e4e5e0e871262aeeed0122256",
            "46fbab9fbd7547c2fee2d327c96754b19256d1eae720b8fbd5d119a5d4961118",
            "c26e996248dbce8a839861853b5eed07322bf7c27d13443db070ade32b7afb40",
            "ccd534102d99d9bfdf1d16e6b3a83fd69531ec84f03abe397e1c1ff3665dbe04",
            "1f6ae9b694a1e870826ed45e048f5a2068827c1378ca46221040ab2965515128",
        )
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

        // Script injecté dans la page. Pour l'instant : boucle de contrôle (arrêt, pause).
        // La logique réelle du bot (tâches, abonnement, validation) sera ajoutée à l'étape suivante.
        private const val SCRIPT_BOT = """
(function () {
  if (window.__namiaRunning) { window.__namiaStop = false; return; }
  window.__namiaRunning = true;
  window.__namiaStop = false;
  if (window.__namiaPause === undefined) window.__namiaPause = false;
  function attendre(ms) { return new Promise(function (r) { setTimeout(r, ms); }); }
  async function boucle() {
    Android.onLog('Bot connecté à ' + location.hostname);
    while (!window.__namiaStop) {
      if (window.__namiaPause) { await attendre(500); continue; }
      await attendre(3000);
    }
    window.__namiaRunning = false;
    Android.onLog('Bot arrêté');
  }
  boucle();
})();
"""
    }
}
