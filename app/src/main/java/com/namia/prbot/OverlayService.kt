package com.namia.prbot

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var gestionnaire: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var racine: LinearLayout
    private lateinit var panneau: LinearLayout

    private lateinit var statistiques: TextView
    private lateinit var erreur: TextView
    private lateinit var entete: TextView

    private var ouvert = false

    private val handler = Handler(Looper.getMainLooper())

    private val rafraichir = object : Runnable {
        override fun run() {
            majAffichage()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        gestionnaire = getSystemService(WINDOW_SERVICE) as WindowManager

        if (Settings.canDrawOverlays(this)) {
            creerTableau()
            handler.post(rafraichir)
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)

        if (::racine.isInitialized) {
            try {
                gestionnaire.removeView(racine)
            } catch (_: Exception) {
            }
        }

        super.onDestroy()
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun fond(couleur: Int, rayon: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(couleur)
            cornerRadius = dp(rayon).toFloat()
        }
    }

    private fun texte(contenu: String, taille: Float, couleur: Int): TextView {
        return TextView(this).apply {
            text = contenu
            textSize = taille
            setTextColor(couleur)
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun creerTableau() {

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            dp(60),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(220)
        }

        racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = fond(0xFF101A16.toInt(), 18)
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

        entete = texte("N     NAMIA BOT     ▼", 16f, 0xFFE5C477.toInt()).apply {
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = fond(0xFF1B2A22.toInt(), 15)
            setPadding(dp(12), dp(15), dp(12), dp(15))
        }

        panneau = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(10), dp(10), dp(10), dp(8))
        }

        val titre = texte("MINI TABLEAU DE BORD", 14f, 0xFFE5C477.toInt())
        titre.typeface = Typeface.DEFAULT_BOLD
        panneau.addView(titre)

        statistiques = texte("", 14f, 0xFFE5F0FF.toInt()).apply {
            setPadding(0, dp(12), 0, dp(12))
            setLineSpacing(dp(5).toFloat(), 1f)
        }
        panneau.addView(statistiques)

        erreur = texte("", 12f, 0xFFFF7777.toInt()).apply {
            visibility = View.GONE
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = fond(0xFF351B1B.toInt(), 8)
        }
        panneau.addView(erreur)

        val boutons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val arreter = Button(this).apply {
            text = "ARRÊTER"
            textSize = 10f
            setTextColor(0xFFFFFFFF.toInt())
            background = fond(0xFF8E3030.toInt(), 10)
            setOnClickListener {
                val intention = Intent(this@OverlayService, MainActivity::class.java)
                intention.action = ACTION_ARRETER
                intention.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                startActivity(intention)
            }
        }

        val ouvrir = Button(this).apply {
            text = "OUVRIR NAMIA BOT"
            textSize = 9f
            setTextColor(0xFF07150F.toInt())
            background = fond(0xFF12E89B.toInt(), 10)
            setOnClickListener {
                val intention = Intent(this@OverlayService, MainActivity::class.java)
                intention.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                startActivity(intention)
            }
        }

        boutons.addView(arreter, LinearLayout.LayoutParams(0, dp(48), 1f))
        boutons.addView(ouvrir, LinearLayout.LayoutParams(0, dp(48), 1f))

        panneau.addView(boutons)

        racine.addView(entete)
        racine.addView(panneau)

        var departX = 0
        var departY = 0
        var toucheX = 0f
        var toucheY = 0f
        var glisse = false

        entete.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    departX = params.x
                    departY = params.y
                    toucheX = e.rawX
                    toucheY = e.rawY
                    glisse = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - toucheX
                    val dy = e.rawY - toucheY

                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                        glisse = true
                    }

                    if (glisse) {
                        params.x = departX + dx.toInt()
                        params.y = departY + dy.toInt()
                        gestionnaire.updateViewLayout(racine, params)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!glisse) basculerPanneau()
                    true
                }

                else -> false
            }
        }

        gestionnaire.addView(racine, params)
        majAffichage()
    }

    private fun basculerPanneau() {
        ouvert = !ouvert

        panneau.visibility = if (ouvert) View.VISIBLE else View.GONE
        entete.text = if (ouvert) "N     NAMIA BOT     ▲" else "N"

        params.width = dp(if (ouvert) 290 else 60)
        gestionnaire.updateViewLayout(racine, params)
    }

    private fun majAffichage() {

        if (!::statistiques.isInitialized) return

        statistiques.text =
            "État : " + when {
                EtatBot.enMarche && EtatBot.enPause -> "En pause"
                EtatBot.enMarche -> "En cours"
                else -> "Arrêté"
            } +
            "\nTâches : ${EtatBot.totalTaches}" +
            "\nValidés : ${EtatBot.validees}" +
            "\nRefusés : ${EtatBot.refusees}"

        val message = EtatBot.derniereErreur

        erreur.text = if (message.isNotBlank()) {
            "ERREUR : $message"
        } else {
            ""
        }

        erreur.visibility =
            if (message.isNotBlank()) View.VISIBLE else View.GONE
    }

    companion object {
        const val ACTION_BASCULER = "com.namia.prbot.BASCULER"
        const val ACTION_ARRETER = "com.namia.prbot.ARRETER"
    }
}
