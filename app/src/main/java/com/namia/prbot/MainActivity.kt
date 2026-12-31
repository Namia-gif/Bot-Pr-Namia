package com.namia.prbot

import android.Manifest
import android.graphics.drawable.GradientDrawable
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.graphics.Typeface
import android.widget.Switch
import android.content.res.ColorStateList
import android.graphics.Color
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.TextWatcher
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var dashboard: View
    private lateinit var webView: WebView
    private lateinit var statusText: TextView
    private lateinit var tachesText: TextView
    private lateinit var valideText: TextView
    private lateinit var refuseText: TextView
    private lateinit var priseText: TextView
    private lateinit var gainText: TextView
    private lateinit var durationText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var progressText: TextView
    private lateinit var btnLancer: Button
    private lateinit var tabPR: Button
    private lateinit var tabIG: Button
    private lateinit var btnScripts: Button
    private lateinit var scriptsPanel: View
    private lateinit var btnSpeedPrudent: Button
    private lateinit var btnSpeedNormal: Button
    private lateinit var speedInfo: TextView
    private lateinit var connexionText: TextView
    private lateinit var btnApropos: Button
    private lateinit var switchBulleDash: Switch
    private lateinit var bulleText: TextView
    private lateinit var pageAccueil: View
    private lateinit var pageScripts: View
    private lateinit var pageMessages: View
    private lateinit var pageConsole: View
    private lateinit var btnNavAccueil: Button
    private lateinit var btnNavScripts: Button
    private lateinit var btnNavMessages: Button
    private lateinit var btnNavConsole: Button
    private lateinit var messagesText: TextView
    private lateinit var consoleText: TextView
    private lateinit var consoleScroll: ScrollView
    private lateinit var splash: View
    private lateinit var splashLettres: LinearLayout
    private lateinit var splashAnneau: ImageView
    private lateinit var activation: View
    private lateinit var codeInput: EditText
    private lateinit var erreurText: TextView
    private lateinit var pseudoInput: EditText
    private lateinit var contactText: TextView
    private var dernierEssai = ""
    private lateinit var majText: TextView
    private lateinit var btnVerifierMaj: Button
    private lateinit var btnTelecharger: Button
    private lateinit var barreConnexion: View
    private lateinit var btnValiderConnexion: Button
    private lateinit var onboarding: View
    private lateinit var onboardCompteur: TextView
    private lateinit var badgePret: TextView
    private lateinit var onboardProgress: ProgressBar
    private lateinit var statutPR: TextView
    private lateinit var statutIG: TextView
    private lateinit var btnConnPR: Button
    private lateinit var btnConnIG: Button
    private lateinit var creerPR: TextView
    private lateinit var creerIG: TextView
    private lateinit var btnOuvrirTableau: Button
    private lateinit var bulleOnbStatut: TextView
    private var modeConnexion = ""
    private lateinit var switchBulle: Switch
    private lateinit var badgeAccueil: TextView
    private lateinit var avertissementOnb: TextView

    private var running = false
    private var paused = false
    private var validees = 0
    private var refusees = 0
    private var prises = 0
    private var gainTotal = 0.0
    private var debut = 0L
    private var dernierRetour = 0L
    private var vitesse = "Prudente"
    private var modeAction = "abo_jaime"
    private lateinit var btnActionJaime: Button
    private lateinit var btnActionAbo: Button
    private lateinit var btnActionAboJaime: Button
    private lateinit var actionInfo: TextView
    private lateinit var btnMenu: TextView
    private lateinit var carteConnexion: LinearLayout
    private lateinit var headerN: TextView
    private var debitKoS = -1.0
    private var typeReseau = "Connecté"
    private lateinit var bulleMenu: TextView
    private var essaisRates = 0
    private var lienMaj: String? = null
    private val messages = mutableListOf<String>()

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
        ecouter()
        choisirVitesse("Prudente")
        modeAction = getSharedPreferences(PREF, MODE_PRIVATE).getString("mode_action", "abo_jaime") ?: "abo_jaime"
        afficherAction()
        majAffichage()
        majConnexion()
        majBulle()
        majMenu()
        demarrerSplash()
        handler.post(tick)
        handler.post(mesureRunnable)
        if (intent?.action == OverlayService.ACTION_BASCULER) {
            handler.postDelayed({ basculerDepuisBulle() }, 1200)
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent?.action == OverlayService.ACTION_BASCULER) basculerDepuisBulle()
    }

    // Lance ou arrête le bot depuis la bulle, puis revient à l'application précédente
    private fun basculerDepuisBulle() {
        val actif = getSharedPreferences(PREF, MODE_PRIVATE).getBoolean("active", false)
        if (!actif) return
        if (running) arreter() else demarrer()
        moveTaskToBack(true)
    }

    private fun appliquerBulle(on: Boolean) {
        getSharedPreferences(PREF, MODE_PRIVATE).edit().putBoolean("bulle_on", on).apply()
        val intention = Intent(this, OverlayService::class.java)
        if (on) startService(intention) else stopService(intention)
    }

    override fun onResume() {
        super.onResume()
        majBulle()
        if (::onboarding.isInitialized) majOnboarding()
        majMenu()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun lierVues() {
        dashboard = findViewById(R.id.dashboard)
        webView = findViewById(R.id.webview)
        statusText = findViewById(R.id.statusText)
        tachesText = findViewById(R.id.tachesText)
        valideText = findViewById(R.id.valideText)
        refuseText = findViewById(R.id.refuseText)
        priseText = findViewById(R.id.priseText)
        gainText = findViewById(R.id.gainText)
        durationText = findViewById(R.id.durationText)
        progressBar = findViewById(R.id.progressBar)
        progressText = findViewById(R.id.progressText)
        btnLancer = findViewById(R.id.btnLancer)
        btnActionJaime = findViewById(R.id.btnActionJaime)
        btnActionAbo = findViewById(R.id.btnActionAbo)
        btnActionAboJaime = findViewById(R.id.btnActionAboJaime)
        actionInfo = findViewById(R.id.actionInfo)
        btnMenu = findViewById(R.id.btnMenu)
        carteConnexion = findViewById(R.id.carteConnexion)
        headerN = findViewById(R.id.headerN)
        bulleMenu = findViewById(R.id.bulleMenu)
        tabPR = findViewById(R.id.tabPR)
        tabIG = findViewById(R.id.tabIG)
        btnScripts = findViewById(R.id.btnScripts)
        scriptsPanel = findViewById(R.id.scriptsPanel)
        btnSpeedPrudent = findViewById(R.id.btnSpeedPrudent)
        btnSpeedNormal = findViewById(R.id.btnSpeedNormal)
        speedInfo = findViewById(R.id.speedInfo)
        connexionText = findViewById(R.id.connexionText)
        btnApropos = findViewById(R.id.btnApropos)
        switchBulleDash = findViewById(R.id.switchBulleDash)
        bulleText = findViewById(R.id.bulleText)
        pageAccueil = findViewById(R.id.pageAccueil)
        pageScripts = findViewById(R.id.pageScripts)
        pageMessages = findViewById(R.id.pageMessages)
        pageConsole = findViewById(R.id.pageConsole)
        btnNavAccueil = findViewById(R.id.btnNavAccueil)
        btnNavScripts = findViewById(R.id.btnNavScripts)
        btnNavMessages = findViewById(R.id.btnNavMessages)
        btnNavConsole = findViewById(R.id.btnNavConsole)
        messagesText = findViewById(R.id.messagesText)
        consoleText = findViewById(R.id.consoleText)
        consoleScroll = findViewById(R.id.consoleScroll)
        splash = findViewById(R.id.splash)
        splashLettres = findViewById(R.id.splashLettres)
        splashAnneau = findViewById(R.id.splashAnneau)
        activation = findViewById(R.id.activation)
        codeInput = findViewById(R.id.codeInput)
        erreurText = findViewById(R.id.erreurText)
        pseudoInput = findViewById(R.id.pseudoInput)
        contactText = findViewById(R.id.contactText)
        barreConnexion = findViewById(R.id.barreConnexion)
        btnValiderConnexion = findViewById(R.id.btnValiderConnexion)
        onboarding = findViewById(R.id.onboarding)
        onboardCompteur = findViewById(R.id.onboardCompteur)
        badgePret = findViewById(R.id.badgePret)
        onboardProgress = findViewById(R.id.onboardProgress)
        statutPR = findViewById(R.id.statutPR)
        statutIG = findViewById(R.id.statutIG)
        btnConnPR = findViewById(R.id.btnConnPR)
        btnConnIG = findViewById(R.id.btnConnIG)
        creerPR = findViewById(R.id.creerPR)
        creerIG = findViewById(R.id.creerIG)
        btnOuvrirTableau = findViewById(R.id.btnOuvrirTableau)
        bulleOnbStatut = findViewById(R.id.bulleOnbStatut)
        switchBulle = findViewById(R.id.switchBulle)
        badgeAccueil = findViewById(R.id.badgeAccueil)
        avertissementOnb = findViewById(R.id.avertissementOnb)
        progressBar.max = OBJECTIF
    }

    private fun ecouter() {
        btnLancer.setOnClickListener { if (running) arreter() else demarrer() }
        btnActionJaime.setOnClickListener { choisirAction("jaime") }
        btnActionAbo.setOnClickListener { choisirAction("abo") }
        btnActionAboJaime.setOnClickListener { choisirAction("abo_jaime") }
        tabPR.setOnClickListener { afficherWeb(PR_URL) }
        tabIG.setOnClickListener { afficherWeb(IG_URL) }
        btnScripts.setOnClickListener { basculerScripts() }
        btnSpeedPrudent.setOnClickListener { choisirVitesse("Prudente") }
        btnSpeedNormal.setOnClickListener { choisirVitesse("Normal") }
        btnApropos.setOnClickListener { afficherApropos() }
        switchBulleDash.setOnCheckedChangeListener { _, coche ->
            if (coche && !Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                switchBulleDash.isChecked = false
            }
            appliquerBulle(coche && Settings.canDrawOverlays(this))
        }
        btnNavAccueil.setOnClickListener { afficherPage(pageAccueil, btnNavAccueil) }
        btnNavScripts.setOnClickListener { afficherPage(pageScripts, btnNavScripts) }
        btnNavMessages.setOnClickListener { afficherPage(pageMessages, btnNavMessages) }
        btnNavConsole.setOnClickListener { afficherPage(pageConsole, btnNavConsole) }
        codeInput.addTextChangedListener(surveillerSaisie())
        pseudoInput.addTextChangedListener(surveillerSaisie())
        setupContact()
        btnConnPR.setOnClickListener { gererCompte("pr") }
        creerPR.setOnClickListener { ouvrirInscription("pr") }
        creerIG.setOnClickListener { ouvrirInscription("ig") }
        btnMenu.setOnClickListener { afficherMenuSites() }
        btnConnIG.setOnClickListener { gererCompte("ig") }
        btnValiderConnexion.setOnClickListener { validerConnexion() }
        btnOuvrirTableau.setOnClickListener { onboarding.visibility = View.GONE }
        switchBulle.setOnCheckedChangeListener { _, coche ->
            if (coche && !Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                switchBulle.isChecked = false
            }
            appliquerBulle(coche && Settings.canDrawOverlays(this))
        }
    }

    // Bouton du compte : Déconnecter si connecté, sinon Connecter
    private fun gererCompte(site: String) {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        if (prefs.getBoolean("ok_$site", false)) {
            prefs.edit().putBoolean("ok_$site", false).apply()
            ajouterMessage("info", if (site == "pr") "PR.SOCIAL déconnecté" else "Instagram déconnecté")
            majOnboarding()
        } else {
            ouvrirConnexion(site)
        }
    }

    // Lien « Créer un compte » : ouvre la page d'inscription du site dans la fenêtre intégrée
    private fun ouvrirInscription(site: String) {
        modeConnexion = site
        onboarding.visibility = View.GONE
        dashboard.visibility = View.GONE
        webView.visibility = View.VISIBLE
        barreConnexion.visibility = View.VISIBLE
        webView.loadUrl(if (site == "pr") PR_REGISTER else IG_REGISTER)
    }

    // Ouvre la page de connexion du site dans la fenêtre intégrée ; l'utilisateur saisit ses identifiants lui-même
    private fun ouvrirConnexion(site: String) {
        modeConnexion = site
        onboarding.visibility = View.GONE
        dashboard.visibility = View.GONE
        webView.visibility = View.VISIBLE
        barreConnexion.visibility = View.VISIBLE
        webView.loadUrl(if (site == "pr") PR_LOGIN else IG_LOGIN)
    }

    // Bouton Valider : mémorise que le compte est connecté, puis revient à l'écran de connexion
    private fun validerConnexion() {
        if (modeConnexion.isEmpty()) return
        getSharedPreferences(PREF, MODE_PRIVATE).edit().putBoolean("ok_$modeConnexion", true).apply()
        val nom = if (modeConnexion == "pr") "PR.SOCIAL" else "Instagram"
        ajouterMessage("info", "Compte $nom connecté")
        modeConnexion = ""
        barreConnexion.visibility = View.GONE
        webView.visibility = View.GONE
        dashboard.visibility = View.VISIBLE
        afficherOnboarding()
    }

    private fun afficherOnboarding() {
        majOnboarding()
        onboarding.visibility = View.VISIBLE
    }

    // Couleurs : vert = connecté / prêt, ambre = en attente, gris = pas encore actif
    private fun majOnboarding() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        val pr = prefs.getBoolean("ok_pr", false)
        val ig = prefs.getBoolean("ok_ig", false)
        val nombre = (if (pr) 1 else 0) + (if (ig) 1 else 0)
        val pret = nombre == 2

        onboardProgress.progress = nombre
        onboardProgress.progressTintList = ColorStateList.valueOf(if (pret) VERT else AMBRE)
        onboardCompteur.text = "$nombre / 2 comptes prêts"
        badgePret.text = if (pret) "● PRÊT" else "● EN ATTENTE"
        badgePret.setTextColor(if (pret) VERT else AMBRE)
        badgeAccueil.text = if (pret) "● PRÊT" else "● EN ATTENTE"
        badgeAccueil.setTextColor(if (pret) VERT else AMBRE)

        statutPR.text = if (pr) "✓ Connecté" else "En attente de connexion"
        statutPR.setTextColor(if (pr) VERT else AMBRE)
        btnConnPR.text = if (pr) "Déconnecter" else "Connecter"
        btnConnPR.setBackgroundResource(if (pr) R.drawable.btn_stop else R.drawable.btn_vert)
        btnConnPR.setTextColor(if (pr) 0xFFFFFFFF.toInt() else FOND)
        creerPR.visibility = if (pr) View.GONE else View.VISIBLE
        statutIG.text = if (ig) "✓ Connecté" else "En attente de connexion"
        statutIG.setTextColor(if (ig) VERT else AMBRE)
        btnConnIG.text = if (ig) "Déconnecter" else "Connecter"
        btnConnIG.setBackgroundResource(if (ig) R.drawable.btn_stop else R.drawable.btn_vert)
        btnConnIG.setTextColor(if (ig) 0xFFFFFFFF.toInt() else FOND)
        creerIG.visibility = if (ig) View.GONE else View.VISIBLE

        val bulleActive = Settings.canDrawOverlays(this)
        switchBulle.isChecked = bulleActive
        bulleOnbStatut.text = if (bulleActive) "Activée" else "Désactivée"
        bulleOnbStatut.setTextColor(if (bulleActive) VERT else GRIS)

        // Le tableau de bord reste accessible même sans compte connecté
        btnOuvrirTableau.isEnabled = pret
        btnOuvrirTableau.setBackgroundResource(if (pret) R.drawable.btn_vert else R.drawable.btn_bg)
        btnOuvrirTableau.setTextColor(if (pret) FOND else GRIS)
        avertissementOnb.text = "Connectez vos deux comptes pour continuer."
        avertissementOnb.visibility = if (pret) View.GONE else View.VISIBLE
    }

    // Retour : double appui pour revenir au tableau de bord depuis un site
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.visibility != View.VISIBLE) {
            super.onBackPressed()
            return
        }
        val maintenant = System.currentTimeMillis()
        if (maintenant - dernierRetour < 1500) {
            webView.visibility = View.GONE
            barreConnexion.visibility = View.GONE
            dashboard.visibility = View.VISIBLE
            dernierRetour = 0L
        } else {
            dernierRetour = maintenant
            Toast.makeText(this, "Appuie encore pour revenir au tableau de bord", Toast.LENGTH_SHORT).show()
        }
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
        if (running) {
            log("Le bot est déjà en marche")
            return
        }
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

    private fun arreter() {
        if (!running) {
            log("Le bot est déjà arrêté")
            return
        }
        running = false
        paused = false
        webView.evaluateJavascript("window.__namiaStop = true;", null)
        stopService(Intent(this, BotService::class.java))
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        log("Bot arrêté")
        ajouterMessage("info", "Bot arrêté")
        btnLancer.text = "■ Arrêt…"
        btnLancer.setBackgroundResource(R.drawable.btn_rouge_clair)
        btnLancer.setTextColor(FOND)
        handler.postDelayed({ majAffichage() }, 700L)
    }

    private fun majAffichage() {
        statusText.text = when {
            !running -> "Bot : Arrêté"
            paused -> "Bot : En pause"
            else -> "Bot : En cours"
        }
        btnActionJaime.isEnabled = !running
        btnActionAbo.isEnabled = !running
        btnActionAboJaime.isEnabled = !running
        val couleurN = if (running) VERT else GRIS
        headerN.setTextColor(couleurN)
        val fondN = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF14201A.toInt(), 0xFF050805.toInt()))
        fondN.shape = GradientDrawable.OVAL
        fondN.setStroke((2 * resources.displayMetrics.density).toInt(), couleurN)
        headerN.background = fondN
        EtatBot.enMarche = running
        EtatBot.enPause = paused
        EtatBot.validees = validees
        EtatBot.gain = gainTotal
        tachesText.text = (validees + refusees + prises).toString()
        valideText.text = validees.toString()
        refuseText.text = refusees.toString()
        priseText.text = prises.toString()
        gainText.text = "\$" + String.format(Locale.US, "%.4f", gainTotal)
        progressBar.progress = minOf(validees, OBJECTIF)
        progressText.text = "$validees / $OBJECTIF"
        if (running) {
            btnLancer.text = "■ Arrêter"
            btnLancer.setBackgroundResource(R.drawable.btn_vert)
        } else {
            btnLancer.text = "▶ Lancer"
            btnLancer.setBackgroundResource(R.drawable.btn_vert)
        }
        btnLancer.setTextColor(FOND)
    }

    private fun majDuree() {
        val secondes = (System.currentTimeMillis() - debut) / 1000
        durationText.text = String.format(Locale.US, "⏱ Durée : %02d:%02d", secondes / 60, secondes % 60)
    }

    private fun log(message: String) {
        val heure = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        consoleText.append("[$heure] $message\n")
        if (consoleText.length() > 20000) {
            consoleText.text = consoleText.text.toString().takeLast(10000)
        }
        consoleScroll.post { consoleScroll.fullScroll(View.FOCUS_DOWN) }
    }

    // Page Messages : tout l'historique (validées, refusées, déjà prises, infos)
    private fun ajouterMessage(type: String, texte: String) {
        val heure = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date())
        val emoji = when (type) {
            "validee" -> "✅"
            "refusee" -> "❌"
            "prise" -> "⏭"
            "erreur" -> "⚠️"
            else -> "ℹ️"
        }
        messages.add(0, "$heure $emoji $texte")
        if (messages.size > 50) messages.removeAt(messages.size - 1)
        messagesText.text = messages.joinToString("\n")
    }

    private fun basculerScripts() {
        val visible = scriptsPanel.visibility == View.VISIBLE
        scriptsPanel.visibility = if (visible) View.GONE else View.VISIBLE
        btnScripts.text = if (visible) "Afficher" else "Masquer"
    }

    // Type d'action : J'aime, Abonnement ou Abo + J'aime (verrouillé pendant que le bot tourne)
    private fun choisirAction(mode: String) {
        if (running) {
            log("Arrêtez le bot pour changer le type d'action")
            return
        }
        modeAction = mode
        getSharedPreferences(PREF, MODE_PRIVATE).edit().putString("mode_action", mode).apply()
        afficherAction()
        val libelle = when (mode) {
            "jaime" -> "J'aime"
            "abo" -> "Abonnement"
            else -> "Abo + J'aime"
        }
        log("Type d'action : $libelle")
    }

    private fun afficherAction() {
        val boutons = mapOf(
            "jaime" to btnActionJaime,
            "abo" to btnActionAbo,
            "abo_jaime" to btnActionAboJaime
        )
        boutons.forEach { (mode, bouton) ->
            val choisi = mode == modeAction
            bouton.setBackgroundResource(if (choisi) R.drawable.btn_vert else R.drawable.btn_bg)
            bouton.setTextColor(if (choisi) FOND else 0xFFE5F0FF.toInt())
        }
        actionInfo.text = when (modeAction) {
            "jaime" -> "J'aime : le bot ne fait que des likes."
            "abo" -> "Abonnement : le bot ne fait que des abonnements."
            else -> "Abo + J'aime : le bot fait les abonnements et les likes."
        }
    }

    // Vitesse : Prudente (bleu) ou Normal (vert). Haute vitesse reste désactivée (rouge).
    private fun choisirVitesse(nom: String) {
        vitesse = nom
        speedInfo.text = if (nom == "Prudente") {
            "🐢 Une tâche à la fois · environ 3 min par tâche"
        } else {
            "⚖️ Rythme équilibré · environ 2 min par tâche"
        }
        btnSpeedPrudent.setBackgroundResource(if (nom == "Prudente") R.drawable.btn_bleu_clair else R.drawable.btn_bg)
        btnSpeedPrudent.setTextColor(if (nom == "Prudente") FOND else 0xFFE5F0FF.toInt())
        btnSpeedNormal.setBackgroundResource(if (nom == "Normal") R.drawable.btn_vert else R.drawable.btn_bg)
        btnSpeedNormal.setTextColor(if (nom == "Normal") FOND else 0xFFE5F0FF.toInt())
        log("Vitesse : $nom")
    }

    // Connexion : Wi-Fi ou 4G, avec le débit estimé par le système
    // Type de réseau (Wi-Fi, 4G) : la mesure du débit est faite à part
    private fun majConnexion() {
        val cm = getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        typeReseau = when {
            caps == null -> "Hors ligne"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "4G"
            else -> "Connecté"
        }
        majConnexionCouleur()
    }

    // Mesure réelle : télécharge un petit fichier et calcule le débit en Ko/s
    private val mesureRunnable = object : Runnable {
        override fun run() {
            mesurerDebit()
            handler.postDelayed(this, 30000L)
        }
    }

    private fun mesurerDebit() {
        Thread {
            try {
                val debut = System.nanoTime()
                val connexion = java.net.URL("https://speed.cloudflare.com/__down?bytes=200000").openConnection() as java.net.HttpURLConnection
                connexion.connectTimeout = 8000
                connexion.readTimeout = 8000
                val flux = connexion.inputStream
                val tampon = ByteArray(8192)
                var total = 0L
                var lu = flux.read(tampon)
                while (lu > 0) {
                    total += lu
                    lu = flux.read(tampon)
                }
                flux.close()
                connexion.disconnect()
                val secondes = (System.nanoTime() - debut) / 1_000_000_000.0
                val kos = if (secondes > 0) total / 1024.0 / secondes else 0.0
                runOnUiThread {
                    debitKoS = kos
                    majConnexion()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    debitKoS = -1.0
                    majConnexion()
                }
            }
        }.start()
    }

    // Couleur de la carte : vert ≥ 100 Ko/s, ambre ≥ 50, rouge clair ≥ 25, gris sinon ou hors ligne
    private fun majConnexionCouleur() {
        val hors = typeReseau == "Hors ligne" || debitKoS < 0
        val couleur = when {
            hors -> GRIS
            debitKoS >= 100 -> VERT
            debitKoS >= 50 -> AMBRE
            debitKoS >= 25 -> 0xFFF87171.toInt()
            else -> GRIS
        }
        connexionText.text = if (hors) {
            "❌ Hors ligne"
        } else {
            "📶 $typeReseau · ${debitKoS.toInt()} Ko/s"
        }
        connexionText.setTextColor(couleur)
        val haut = (couleur and 0x00FFFFFF) or 0x44000000
        val bas = (couleur and 0x00FFFFFF) or 0x0D000000
        val fond = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(haut, bas))
        fond.cornerRadius = 18f * resources.displayMetrics.density
        fond.setStroke((1 * resources.displayMetrics.density).toInt(), couleur)
        carteConnexion.background = fond
        carteConnexion.elevation = 6f * resources.displayMetrics.density
    }

    // Bulle flottante : autorisation seulement pour l'instant
    private fun majBulle() {
        val active = Settings.canDrawOverlays(this)
        switchBulleDash.isChecked = active
        if (active && getSharedPreferences(PREF, MODE_PRIVATE).getBoolean("bulle_on", false)) {
            startService(Intent(this, OverlayService::class.java))
        }
        bulleText.text = if (active) {
            "Activée · visible dans l'app et hors de l'app"
        } else {
            "Désactivée · autorisation requise pour afficher hors de l'app"
        }
    }

    private fun autoriserBulle() {
        if (Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Bulle déjà autorisée", Toast.LENGTH_SHORT).show()
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    // Fenêtre « À propos » : infos, version et mise à jour
    private fun afficherApropos() {
        val contenu = LinearLayout(this)
        contenu.orientation = LinearLayout.VERTICAL
        contenu.setPadding(48, 32, 48, 16)

        fun texte(t: String): TextView {
            val tv = TextView(this)
            tv.text = t
            tv.textSize = 14f
            tv.typeface = Typeface.SERIF
            tv.setPadding(0, 8, 0, 8)
            return tv
        }

        contenu.addView(texte("Namia PR Bot"))
        contenu.addView(texte("Développé par Namia"))
        contenu.addView(texte("Version $VERSION_ACTUELLE · build $BUILD_ACTUEL"))
        contenu.addView(texte("Sites : PR.SOCIAL (actif) · Instagram et Turbo Abonnés (bientôt)"))
        majText = texte("Mise à jour : non vérifiée")
        contenu.addView(majText)

        btnVerifierMaj = Button(this)
        btnVerifierMaj.typeface = Typeface.SERIF
        btnVerifierMaj.text = "🔄 Vérifier la mise à jour"
        btnVerifierMaj.setOnClickListener { verifierMiseAJour() }
        contenu.addView(btnVerifierMaj)

        btnTelecharger = Button(this)
        btnTelecharger.typeface = Typeface.SERIF
        btnTelecharger.text = "⬇️ Télécharger la nouvelle version"
        btnTelecharger.visibility = View.GONE
        btnTelecharger.setOnClickListener {
            lienMaj?.let { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
        }
        contenu.addView(btnTelecharger)

        AlertDialog.Builder(this)
            .setTitle("ℹ️ À propos")
            .setView(contenu)
            .setPositiveButton("Fermer", null)
            .show()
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

    // Message vers ••• et point vert : visibles seulement si un compte est connecté, jusqu'au premier appui
    private fun majMenu() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        val nombre = (if (prefs.getBoolean("ok_pr", false)) 1 else 0) + (if (prefs.getBoolean("ok_ig", false)) 1 else 0)
        val vu = prefs.getBoolean("menu_vu", false)
        bulleMenu.text = "▲\nTouchez ••• pour déconnecter ou ouvrir votre compte PR.SOCIAL ou Instagram."
        bulleMenu.visibility = if (nombre >= 1 && !vu) View.VISIBLE else View.GONE
        btnMenu.setBackgroundResource(if (vu) R.drawable.btn_bg else R.drawable.btn_menu_point)
    }

    // Menu •••: pour chaque site, ouvrir le site, connecter ou déconnecter
    private fun afficherMenuSites() {
        var dialogue: AlertDialog? = null
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        prefs.edit().putBoolean("menu_vu", true).apply()
        majMenu()
        val contenu = LinearLayout(this)
        contenu.orientation = LinearLayout.VERTICAL
        contenu.setPadding(48, 32, 48, 16)

        val sites = listOf("pr" to "PR.SOCIAL", "ig" to "Instagram")
        for ((code, nom) in sites) {
            val connecte = prefs.getBoolean("ok_$code", false)

            val titre = TextView(this)
            titre.text = nom
            titre.textSize = 17f
            titre.typeface = Typeface.SERIF
            titre.setTextColor(0xFFE5F0FF.toInt())
            titre.setPadding(0, 24, 0, 4)
            contenu.addView(titre)

            val etat = TextView(this)
            etat.text = if (connecte) "● Connecté" else "● En attente de connexion"
            etat.textSize = 13f
            etat.setTextColor(if (connecte) VERT else AMBRE)
            contenu.addView(etat)

            val ligne = LinearLayout(this)
            ligne.orientation = LinearLayout.HORIZONTAL
            ligne.setPadding(0, 8, 0, 8)

            val ouvrir = Button(this)
            ouvrir.text = "Ouvrir le site"
            ouvrir.typeface = Typeface.SERIF
            ouvrir.setBackgroundResource(R.drawable.btn_bg)
            ouvrir.setTextColor(0xFFE5F0FF.toInt())
            ouvrir.setOnClickListener {
                dialogue?.dismiss()
                afficherWeb(if (code == "pr") PR_URL else IG_URL)
            }
            ligne.addView(ouvrir, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            val action = Button(this)
            action.typeface = Typeface.SERIF
            if (connecte) {
                action.text = "Déconnecter"
                action.setBackgroundResource(R.drawable.btn_stop)
                action.setTextColor(0xFFFFFFFF.toInt())
                action.setOnClickListener {
                    prefs.edit().putBoolean("ok_$code", false).apply()
                    ajouterMessage("info", "$nom déconnecté")
                    majOnboarding()
                    dialogue?.dismiss()
                }
            } else {
                action.text = "Connecter"
                action.setBackgroundResource(R.drawable.btn_vert)
                action.setTextColor(FOND)
                action.setOnClickListener {
                    dialogue?.dismiss()
                    ouvrirConnexion(code)
                }
            }
            ligne.addView(action, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            contenu.addView(ligne)
        }

        dialogue = AlertDialog.Builder(this)
            .setTitle("Mes comptes")
            .setView(contenu)
            .setNegativeButton("Fermer", null)
            .create()
        dialogue.show()
    }

    // Barre du bas : affiche une page et met en évidence son bouton
    private fun afficherPage(page: View, bouton: Button) {
        listOf(pageAccueil, pageScripts, pageMessages, pageConsole).forEach { it.visibility = View.GONE }
        page.visibility = View.VISIBLE
        listOf(btnNavAccueil, btnNavScripts, btnNavMessages, btnNavConsole)
            .forEach { it.setBackgroundResource(R.drawable.btn_bg) }
        bouton.setBackgroundResource(R.drawable.tab_selected)
    }

    // Écran d'accueil : « Namia Bot » apparaît lettre par lettre, l'anneau tourne une fois, puis fondu
    private fun demarrerSplash() {
        val texte = "Namia Bot"
        splashLettres.removeAllViews()
        texte.forEachIndexed { i, caractere ->
            val lettre = TextView(this)
            lettre.text = caractere.toString()
            lettre.textSize = 30f
            lettre.typeface = Typeface.SERIF
            lettre.setTextColor(if (i >= 6) VERT else 0xFFF1F5F9.toInt())
            lettre.alpha = 0f
            splashLettres.addView(lettre)
            lettre.animate().alpha(1f).setStartDelay(i * 80L).setDuration(80L).start()
        }
        val tour = ObjectAnimator.ofFloat(splashAnneau, View.ROTATION, 0f, 360f)
        tour.duration = 700L
        tour.start()
        handler.postDelayed({
            splash.animate().alpha(0f).setDuration(200).withEndAction {
                splash.visibility = View.GONE
                verifierActivation()
            }.start()
        }, 900L)
    }

    // Affiche l'écran d'activation si l'application n'a pas encore été activée
    private fun verifierActivation() {
        val prefs = getSharedPreferences(PREF, MODE_PRIVATE)
        if (!prefs.getBoolean("active", false)) activation.visibility = View.VISIBLE
        else afficherOnboarding()
    }

    private fun empreinte(code: String): String =
        MessageDigest.getInstance("SHA-256").digest(code.toByteArray())
            .joinToString("") { "%02x".format(it) }

    // Vérifie le code saisi : aucun code en clair n'est stocké dans l'application
    private fun surveillerSaisie(): TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            val pseudo = pseudoInput.text.toString().trim()
            val code = codeInput.text.toString().trim()
            if (pseudo.length >= 3 && code.length == 8 && "$pseudo|$code" != dernierEssai) {
                verifierCode()
            }
        }
    }

    // Lien Facebook cliquable dans le message « Contactez-moi »
    private fun setupContact() {
        val texte = "Vous n'avez pas encore de code ? Contactez-moi sur Facebook"
        val span = SpannableString(texte)
        val debutLien = texte.indexOf("Facebook")
        span.setSpan(object : ClickableSpan() {
            override fun onClick(vue: View) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FACEBOOK_URL)))
            }
            override fun updateDrawState(ds: TextPaint) {
                ds.isUnderlineText = true
                ds.color = 0xFF93C5FD.toInt()
            }
        }, debutLien, debutLien + "Facebook".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        contactText.text = span
        contactText.movementMethod = LinkMovementMethod.getInstance()
        contactText.highlightColor = Color.TRANSPARENT
    }

    private fun verifierCode() {
        if (essaisRates >= MAX_ESSAIS) {
            erreurText.text = "Trop d'essais. Attends une minute."
            return
        }
        val pseudo = pseudoInput.text.toString().trim()
        val code = codeInput.text.toString().trim().uppercase(Locale.ROOT)
        if (pseudo.length < 3 || code.length != 8) return
        dernierEssai = "$pseudo|$code"
        if (EMPREINTES.contains(empreinte(code))) {
            getSharedPreferences(PREF, MODE_PRIVATE).edit()
                .putBoolean("active", true)
                .putString("nom_utilisateur", pseudo)
                .apply()
            activation.visibility = View.GONE
            erreurText.text = ""
            ajouterMessage("info", "Application activée")
            afficherOnboarding()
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
                ajouterMessage("validee", "Tâche validée · +\$" + String.format(Locale.US, "%.4f", gain))
                majAffichage()
                if (running) BotService.mettreAJour(this@MainActivity, "Tâche validée · +\$" + String.format(Locale.US, "%.4f", gain))
            }
        }

        @JavascriptInterface
        fun onRefus() {
            runOnUiThread {
                refusees++
                ajouterMessage("refusee", "Tâche refusée")
                if (running) BotService.mettreAJour(this@MainActivity, "Tâche refusée")
                majAffichage()
            }
        }

        @JavascriptInterface
        fun onPrise() {
            runOnUiThread {
                prises++
                ajouterMessage("prise", "Tâche déjà prise ou TP")
                if (running) BotService.mettreAJour(this@MainActivity, "Tâche déjà prise")
                majAffichage()
            }
        }
    }

    companion object {
        private const val PR_URL = "https://pr.social/tasks"
        private const val PR_LOGIN = "https://pr.social/login"
        private const val PR_REGISTER = "https://pr.social/register"
        private const val IG_REGISTER = "https://www.instagram.com/accounts/emailsignup/"
        private val VERT = 0xFF12E89B.toInt()
        private val AMBRE = 0xFFFBBF24.toInt()
        private val GRIS = 0xFF64748B.toInt()
        private val FOND = 0xFF0B1220.toInt()
        private const val FACEBOOK_URL = "https://www.facebook.com/profile.php?id=61595705709592"
        private const val IG_LOGIN = "https://www.instagram.com/accounts/login/"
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
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

        // Empreintes SHA-256 des codes d'activation (une par ligne, sans les codes en clair)
        private val EMPREINTES = setOf<String>(
            "cc095e4bc6ff9eed295743cc130f262d25ef829e4e5e0e871262aeeed0122256",
            "46fbab9fbd7547c2fee2d327c96754b19256d1eae720b8fbd5d119a5d4961118",
            "c26e996248dbce8a839861853b5eed07322bf7c27d13443db070ade32b7afb40",
            "ccd534102d99d9bfdf1d16e6b3a83fd69531ec84f03abe397e1c1ff3665dbe04",
            "1f6ae9b694a1e870826ed45e048f5a2068827c1378ca46221040ab2965515128",
        )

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
