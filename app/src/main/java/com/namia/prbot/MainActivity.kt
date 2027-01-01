package com.namia.prbot
import android.text.TextWatcher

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
import android.provider.Settings
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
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
    private lateinit var webContainer: View
    private lateinit var btnSessionValidee: Button

    private var prSessionValidee = false
    private var instagramSessionValidee = false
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
    private lateinit var btnImporterScript: Button
    private lateinit var listeScripts: LinearLayout
    private lateinit var texteAucunScript: TextView
    private lateinit var btnSpeedPrudent: Button
    private lateinit var btnSpeedAuto: Button
    private lateinit var speedInfo: TextView
    private var vitesse = "Prudente"
    private lateinit var connexionText: TextView
    private lateinit var historiqueText: TextView
    private val historique = mutableListOf<String>()
    private lateinit var homeScreen: View
    private lateinit var dashboardRoot: View
    private lateinit var homeBtnPR: Button
    private lateinit var homeBtnIG: Button
    private lateinit var homeBtnDashboard: Button
    private lateinit var homePRStatus: TextView
    private lateinit var homeIGStatus: TextView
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
    private lateinit var compteEssaiText: TextView
    private lateinit var codeInput: EditText
    private lateinit var usernameInput: EditText
    private lateinit var erreurText: TextView
    private var essaisRates = 0
    private var debutEssai = 0L
    private val dureeEssai = 24 * 60 * 60 * 1000L
    private lateinit var majText: TextView
    private lateinit var versionText: TextView
    private lateinit var btnVerifierMaj: Button
    private lateinit var btnTelecharger: Button
    private var lienMaj: String? = null

    private var running = false
    private var paused = false
    private var totalTaches = 0
    private var validees = 0
    private var refusees = 0
    private var gainTotal = 0.0
    private var debut = 0L
    private var dernierRetour = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            verifierExpirationEssai()
            majCompteEssai()
            if (running && !paused) majDuree()
            majConnexion()
            handler.postDelayed(this, 1000)
        }
    }

    private val demandePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val selectionScript =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }

                val prefs = getSharedPreferences("scripts_importes", MODE_PRIVATE)
                val scripts = prefs.getStringSet("uris", emptySet())?.toMutableSet()
                    ?: mutableSetOf()

                scripts.add(uri.toString())
                prefs.edit().putStringSet("uris", scripts).apply()

                afficherScriptsImportes()

                Toast.makeText(
                    this,
                    "Script ajouté à la bibliothèque",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        lierVues()

        val content = findViewById<android.widget.FrameLayout>(android.R.id.content)
        dashboardRoot = content.getChildAt(0)
        homeScreen = layoutInflater.inflate(R.layout.screen_home, content, false)
        content.addView(homeScreen)
        homeScreen.visibility = View.GONE

        homeBtnPR = homeScreen.findViewById(R.id.homeBtnPR)
        homeBtnIG = homeScreen.findViewById(R.id.homeBtnIG)
        homeBtnDashboard = homeScreen.findViewById(R.id.homeBtnDashboard)
        homePRStatus = homeScreen.findViewById(R.id.homePRStatus)
        homeIGStatus = homeScreen.findViewById(R.id.homeIGStatus)

        homeBtnPR.setOnClickListener {
            findViewById<View>(R.id.cartePR).performClick()
        }
        homeBtnIG.setOnClickListener {
            findViewById<View>(R.id.carteIG).performClick()
        }
        homeBtnDashboard.setOnClickListener {
            if (prSessionValidee && instagramSessionValidee) {
                homeScreen.visibility = View.GONE
                dashboardRoot.visibility = View.VISIBLE
                afficherPage(pageAccueil, btnNavAccueil)
            }
        }

        val sessions = getSharedPreferences("sessions_comptes", MODE_PRIVATE)
        prSessionValidee = sessions.getBoolean("pr_validee", false)
        instagramSessionValidee = sessions.getBoolean("instagram_validee", false)

        btnSessionValidee.visibility =
            if (prSessionValidee && instagramSessionValidee) View.GONE else View.VISIBLE

        configurerWebView()
        demarrerSplash()

        btnStart.setOnClickListener { demarrer() }
        btnPause.setOnClickListener { basculerPause() }
        btnStop.setOnClickListener { arreter() }
        btnImporterScript.setOnClickListener {
            selectionScript.launch(arrayOf("*/*"))
        }
        afficherScriptsImportes()
        btnSpeedPrudent.setOnClickListener { choisirVitesse("Prudente") }
        btnSpeedAuto.setOnClickListener { choisirVitesse("Auto") }
        btnNavAccueil.setOnClickListener { afficherPage(pageAccueil, btnNavAccueil) }
        btnNavScripts.setOnClickListener { demanderAccesAdmin() }
        btnNavMessages.setOnClickListener { afficherPage(pageMessages, btnNavMessages) }
        btnNavHistorique.setOnClickListener { afficherPage(pageHistorique, btnNavHistorique) }
        btnNavConsole.setOnClickListener { afficherPage(pageConsole, btnNavConsole) }
        codeInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                if (s?.length == 8) verifierCode()
            }
        })

        findViewById<TextView>(R.id.btnFacebook).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/profile.php?id=61595705709592")))
        }

        findViewById<TextView>(R.id.btnTelegram).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/malamavone1200")))
        }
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
        findViewById<View>(R.id.cartePR).setOnClickListener {
    afficherWeb(PR_URL)
}

findViewById<View>(R.id.carteIG).setOnClickListener {
    afficherWeb(IG_URL)
}
        btnSessionValidee.setOnClickListener {
            val url = webView.url ?: ""

            if (url.contains("pr.social", ignoreCase = true)) {
                prSessionValidee = true
                getSharedPreferences("sessions_comptes", MODE_PRIVATE)
                    .edit().putBoolean("pr_validee", true).apply()
                Toast.makeText(this, "PR.SOCIAL confirmé. Connexion Instagram.", Toast.LENGTH_SHORT).show()
                afficherWeb(IG_URL)

            } else if (url.contains("instagram.com", ignoreCase = true)) {
                if (!prSessionValidee) {
                    Toast.makeText(this, "Valide d'abord PR.SOCIAL.", Toast.LENGTH_SHORT).show()
                    afficherWeb(PR_URL)
                } else {
                    instagramSessionValidee = true
                    getSharedPreferences("sessions_comptes", MODE_PRIVATE)
                        .edit().putBoolean("instagram_validee", true).apply()
                    btnSessionValidee.visibility = View.GONE
                    Toast.makeText(this, "Les deux sessions ont été confirmées !", Toast.LENGTH_LONG).show()
                }
            }
        }

        majAffichage()
        handler.post(tick)

        if (intent?.action == OverlayService.ACTION_ARRETER) {
            arreter()
            Toast.makeText(this, "Namia Bot arrêté", Toast.LENGTH_SHORT).show()
        }
    }

    private var demandeOverlayEffectuee = false

    override fun onResume() {
        super.onResume()
        if (::homeBtnDashboard.isInitialized) {
            actualiserAccueilComptes()
        }

        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, OverlayService::class.java))
        } else if (!demandeOverlayEffectuee) {
            demandeOverlayEffectuee = true
            val intention = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intention)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        if (intent.action == OverlayService.ACTION_ARRETER) {
            arreter()
            Toast.makeText(this, "Namia Bot arrêté", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun lierVues() {
        dashboard = findViewById(R.id.dashboard)
        webView = findViewById(R.id.webview)
        webContainer = findViewById(R.id.webContainer)
        btnSessionValidee = findViewById(R.id.btnSessionValidee)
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
        btnImporterScript = findViewById(R.id.btnImporterScript)
        listeScripts = findViewById(R.id.listeScripts)
        texteAucunScript = findViewById(R.id.texteAucunScript)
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
        compteEssaiText = findViewById(R.id.compteEssaiText)
        codeInput = findViewById(R.id.codeInput)
        usernameInput = findViewById(R.id.usernameInput)
        erreurText = findViewById(R.id.erreurText)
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
        webContainer.visibility = View.VISIBLE

        btnSessionValidee.visibility = if (
            url.contains("pr.social", ignoreCase = true) && !prSessionValidee ||
            url.contains("instagram.com", ignoreCase = true) && !instagramSessionValidee
        ) View.VISIBLE else View.GONE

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
        anim.duration = 1500L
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



    // Affiche les scripts importés sous forme de cartes
    private fun afficherScriptsImportes() {
        val prefs = getSharedPreferences("scripts_importes", MODE_PRIVATE)
        val scripts = prefs.getStringSet("uris", emptySet())?.toList() ?: emptyList()
        val actifs = prefs.getStringSet("actifs", emptySet())?.toMutableSet()
            ?: mutableSetOf()

        listeScripts.removeAllViews()

        if (scripts.isEmpty()) {
            texteAucunScript.visibility = View.VISIBLE
            listeScripts.addView(texteAucunScript)
            return
        }

        texteAucunScript.visibility = View.GONE

        scripts.forEach { uriString ->
            val uri = Uri.parse(uriString)
            val nom = uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.substringAfterLast(':')
                ?: "Script sans nom"

            val carte = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14, 14, 14, 14)
                setBackgroundResource(R.drawable.card_bg)

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 12
                }
            }

            val nomScript = TextView(this).apply {
                text = nom
                textSize = 16f
                setTextColor(android.graphics.Color.WHITE)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val statut = TextView(this).apply {
                text = if (uriString in actifs) {
                    "ACTIF · non exécuté"
                } else {
                    "DÉSACTIVÉ"
                }
                textSize = 12f
                setTextColor(
                    android.graphics.Color.parseColor(
                        if (uriString in actifs) "#20C982" else "#AAB8AE"
                    )
                )
                setPadding(0, 8, 0, 10)
            }

            val commandes = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.END
            }

            val boutonEtat = Button(this).apply {
                text = if (uriString in actifs) "Désactiver" else "Activer"
                setTextColor(android.graphics.Color.WHITE)
                setBackgroundResource(R.drawable.btn_bg)

                setOnClickListener {
                    if (uriString in actifs) actifs.remove(uriString)
                    else actifs.add(uriString)

                    prefs.edit().putStringSet("actifs", actifs).apply()
                    afficherScriptsImportes()
                }
            }

            val retirer = Button(this).apply {
                text = "Retirer"
                setTextColor(android.graphics.Color.WHITE)
                setBackgroundResource(R.drawable.btn_stop)

                setOnClickListener {
                    val actuels = prefs.getStringSet("uris", emptySet())
                        ?.toMutableSet() ?: mutableSetOf()
                    actuels.remove(uriString)

                    val etats = prefs.getStringSet("actifs", emptySet())
                        ?.toMutableSet() ?: mutableSetOf()
                    etats.remove(uriString)

                    prefs.edit()
                        .putStringSet("uris", actuels)
                        .putStringSet("actifs", etats)
                        .apply()

                    afficherScriptsImportes()

                    Toast.makeText(
                        this@MainActivity,
                        "Script retiré de la bibliothèque",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            commandes.addView(boutonEtat)
            commandes.addView(retirer)

            carte.addView(nomScript)
            carte.addView(statut)
            carte.addView(commandes)

            listeScripts.addView(carte)
        }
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
    // L'activation est obligatoire, même pour un essai gratuit.

    private fun actualiserAccueilComptes() {
        val sessions = getSharedPreferences("sessions_comptes", MODE_PRIVATE)
        prSessionValidee = sessions.getBoolean("pr_validee", false)
        instagramSessionValidee = sessions.getBoolean("instagram_validee", false)

        homePRStatus.text = if (prSessionValidee)
            "Compte connecté et validé" else "Compte non connecté"

        homeIGStatus.text = if (instagramSessionValidee)
            "Compte connecté et validé" else "Compte non connecté"

        val valide = prSessionValidee && instagramSessionValidee
        homeBtnDashboard.isEnabled = valide
        homeBtnDashboard.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor(
                    if (valide) "#087A45" else "#343B36"
                )
            )
        )
        homeBtnDashboard.setTextColor(
            android.graphics.Color.parseColor(
                if (valide) "#FFFFFF" else "#AAB8AE"
            )
        )
    }


    private fun afficherAccueil() {
        actualiserAccueilComptes()
        homePRStatus.text =
            if (prSessionValidee) "Compte connecté et validé" else "Compte non connecté"
        homeIGStatus.text =
            if (instagramSessionValidee) "Compte connecté et validé" else "Compte non connecté"

        val valide = prSessionValidee && instagramSessionValidee
        homeBtnDashboard.isEnabled = valide
        homeBtnDashboard.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor(
                    if (valide) "#087A45" else "#343B36"
                )
            )
        )
        homeBtnDashboard.setTextColor(
            android.graphics.Color.parseColor(
                if (valide) "#FFFFFF" else "#AAB8AE"
            )
        )

        dashboardRoot.visibility = View.GONE
        homeScreen.visibility = View.VISIBLE
    }

    private fun verifierActivation() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        val active = prefs.getBoolean("active", false)
        val dateActivation = prefs.getLong("activation_date", 0L)
        val maintenant = System.currentTimeMillis()

        if (active && dateActivation > 0L &&
            maintenant - dateActivation < dureeEssai
        ) {
            activation.visibility = View.GONE
            afficherAccueil()
            return
        }

        if (active) {
            prefs.edit().putBoolean("active", false).apply()
        }

        activation.visibility = View.VISIBLE
        compteEssaiText.visibility = View.GONE
        erreurText.text = "Entrez votre nom d'utilisateur et votre code d'activation à 8 chiffres."
    }

    // Affiche la durée restante depuis la première activation du code.
    private fun majCompteEssai() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)

        if (!prefs.getBoolean("active", false)) {
            compteEssaiText.visibility = View.GONE
            return
        }

        val dateActivation = prefs.getLong("activation_date", 0L)
        if (dateActivation <= 0L) {
            compteEssaiText.visibility = View.GONE
            return
        }

        val restant = (dureeEssai -
            (System.currentTimeMillis() - dateActivation)).coerceAtLeast(0L)

        val heures = restant / 3600000
        val minutes = (restant % 3600000) / 60000
        val secondes = (restant % 60000) / 1000

        compteEssaiText.text = String.format(
            Locale.FRANCE,
            "Validité restante : %02d:%02d:%02d",
            heures, minutes, secondes
        )
        compteEssaiText.visibility = View.VISIBLE
    }

    // Bloque automatiquement l'application après 24 heures.
    private fun verifierExpirationEssai() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)

        if (!prefs.getBoolean("active", false)) return

        val dateActivation = prefs.getLong("activation_date", 0L)

        // Une date absente ne signifie pas que l'essai est terminé.
        if (dateActivation <= 0L) {
            compteEssaiText.visibility = View.GONE
            return
        }

        val expire =
            System.currentTimeMillis() - dateActivation >= dureeEssai

        if (expire) {
            prefs.edit().putBoolean("active", false).apply()
            arreter()
            activation.visibility = View.VISIBLE
            compteEssaiText.visibility = View.GONE
            erreurText.text =
                "Votre code a expiré après 24 heures. Entrez un nouveau code."
        }
    }

    private fun empreinte(code: String): String =
        MessageDigest.getInstance("SHA-256").digest(code.toByteArray())
            .joinToString("") { "%02x".format(it) }

    // Vérifie le code saisi : aucun code en clair n'est stocké dans l'application
    private var essaisAdminRates = 0
    private var adminBloqueJusqua = 0L

    private fun demanderAccesAdmin() {
        if (System.currentTimeMillis() < adminBloqueJusqua) {
            Toast.makeText(this, "Accès bloqué temporairement.", Toast.LENGTH_LONG).show()
            return
        }

        val champ = EditText(this).apply {
            hint = "Code administrateur"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        }

        val boutonVoir = Button(this).apply {
            text = "👁 Afficher"
        }

        val contenu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 10, 40, 0)
            addView(champ)
            addView(boutonVoir)
        }

        var visible = false
        boutonVoir.setOnClickListener {
            val position = champ.selectionStart.coerceAtLeast(0)
            visible = !visible

            champ.inputType = if (visible) {
                android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            }

            champ.setSelection(position.coerceAtMost(champ.text.length))
            boutonVoir.text = if (visible) "🙈 Masquer" else "👁 Afficher"
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("Accès administrateur")
            .setMessage("Entre ton code secret pour accéder aux Scripts.")
            .setView(contenu)
            .setPositiveButton("Déverrouiller") { _, _ ->
                val code = champ.text.toString().trim().uppercase(Locale.ROOT)

                if (empreinte(code) == EMPREINTE_ADMIN) {
                    essaisAdminRates = 0
                    afficherPage(pageScripts, btnNavScripts)
                } else {
                    essaisAdminRates++
                    if (essaisAdminRates >= 5) {
                        adminBloqueJusqua = System.currentTimeMillis() + DELAI_BLOCAGE
                        essaisAdminRates = 0
                        Toast.makeText(this, "5 erreurs. Attends une minute.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Code incorrect.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun verifierCode() {
        if (essaisRates >= MAX_ESSAIS) {
            erreurText.text = "Trop d'essais. Attends une minute."
            return
        }

        val username = usernameInput.text.toString().trim()
        val code = codeInput.text.toString().trim().uppercase(Locale.ROOT)

        if (username.isEmpty()) {
            erreurText.text = "Entre ton nom d'utilisateur avant le code."
            codeInput.text.clear()
            return
        }

        if (code.length != 8) return

        if (EMPREINTES.contains(empreinte(code))) {
            getSharedPreferences(PREF, MODE_PRIVATE).edit()
                .putBoolean("active", true)
                .putLong("activation_date", System.currentTimeMillis())
                .putString("activation_username", username)
                .apply()

            activation.visibility = View.GONE
            erreurText.text = ""
            codeInput.text.clear()
            ajouterMessage("info", "Application activée")
            Toast.makeText(this, "Namia Bot activé !", Toast.LENGTH_SHORT).show()
            afficherAccueil()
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
        countersText.text = "Tâches : $totalTaches\n" +
            "Validés : $validees\n" +
            "Refusés : $refusees\n" +
            "Gain estimé : $" + String.format(Locale.US, "%.4f", gainTotal)
        progressBar.progress = minOf(validees, OBJECTIF)
        progressText.text = "$validees / $OBJECTIF"
        btnPause.text = if (paused) "Reprendre" else "Pause"
        btnStart.isEnabled = !running
        btnPause.isEnabled = running
        btnStop.isEnabled = running

        EtatBot.enMarche = running
        EtatBot.enPause = paused
        EtatBot.totalTaches = totalTaches
        EtatBot.validees = validees
        EtatBot.refusees = refusees
        EtatBot.gain = gainTotal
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
        fun onErreur(message: String) {
            runOnUiThread {
                EtatBot.derniereErreur = message
                ajouterMessage("erreur", message)
                log("ERREUR : $message")
            }
        }

        @JavascriptInterface
        fun onTache(gain: Double) {
            runOnUiThread {
                totalTaches++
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
        private const val EMPREINTE_ADMIN = "7ae705ff5c390549ddfb82a2e24ac8b5894646e02c305a39d96f90a053a39465"

        // Empreintes SHA-256 des codes d'activation (une par ligne, sans les codes en clair)
        private val EMPREINTES = setOf<String>(
            "cc095e4bc6ff9eed295743cc130f262d25ef829e4e5e0e871262aeeed0122256",
            "46fbab9fbd7547c2fee2d327c96754b19256d1eae720b8fbd5d119a5d4961118",
            "c26e996248dbce8a839861853b5eed07322bf7c27d13443db070ade32b7afb40",
            "ccd534102d99d9bfdf1d16e6b3a83fd69531ec84f03abe397e1c1ff3665dbe04",
            "1f6ae9b694a1e870826ed45e048f5a2068827c1378ca46221040ab2965515128",
            "abc8727107f8775859a638d736c4f3c0e1acd40ae76768503b2605dbb82cb5c9",
            "cee3eee2a3e063522c3373ac7e3a272cbd5f0577ba297d110280b4d9a223c037",
            "e386ebcc2cac91b240cdf4cca9f9e64d2c3792d4b25255740396a943db95a189",
            "e50df9c4434414a551ab8d4c3485b63ff4ddfc2ed1116ec277b1dfaabb60e2c4",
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
