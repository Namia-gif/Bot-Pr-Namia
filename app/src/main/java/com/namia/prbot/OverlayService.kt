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
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

// Bulle flottante : visible au-dessus des autres applications
class OverlayService : Service() {

    private var bulle: TextView? = null
    private lateinit var gestionnaire: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val rafraichir = object : Runnable {
        override fun run() {
            majCouleur()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        gestionnaire = getSystemService(WINDOW_SERVICE) as WindowManager
        if (Settings.canDrawOverlays(this)) creerBulle() else stopSelf()
        handler.post(rafraichir)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        bulle?.let {
            try {
                gestionnaire.removeView(it)
            } catch (e: Exception) {
            }
        }
        bulle = null
        super.onDestroy()
    }

    private fun dp(valeur: Int): Int = (valeur * resources.displayMetrics.density).toInt()

    private fun creerBulle() {
        val vue = TextView(this)
        vue.text = "N"
        vue.gravity = Gravity.CENTER
        vue.textSize = 22f
        vue.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        vue.setTextColor(0xFFE5F0FF.toInt())

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            dp(60), dp(60), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = dp(12)
        params.y = dp(220)

        var departX = 0
        var departY = 0
        var toucheX = 0f
        var toucheY = 0f
        var glisse = false

        vue.setOnTouchListener { _, e ->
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
                    if (abs(dx) > 12 || abs(dy) > 12) glisse = true
                    if (glisse) {
                        params.x = departX + dx.toInt()
                        params.y = departY + dy.toInt()
                        gestionnaire.updateViewLayout(vue, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!glisse) basculerBot()
                    true
                }
                else -> false
            }
        }

        gestionnaire.addView(vue, params)
        bulle = vue
        majCouleur()
    }

    // Anneau vert quand le bot tourne, gris sinon
    private fun majCouleur() {
        val vue = bulle ?: return
        val fond = GradientDrawable()
        fond.shape = GradientDrawable.OVAL
        fond.gradientType = GradientDrawable.RADIAL_GRADIENT
        fond.gradientRadius = dp(40).toFloat()
        fond.colors = intArrayOf(0xFF1B2A22.toInt(), 0xFF050805.toInt())
        fond.setStroke(dp(3), if (EtatBot.enMarche) 0xFF12E89B.toInt() else 0xFF64748B.toInt())
        vue.background = fond
    }

    private fun basculerBot() {
        val intention = Intent(this, MainActivity::class.java)
        intention.action = ACTION_BASCULER
        intention.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intention)
    }

    companion object {
        const val ACTION_BASCULER = "com.namia.prbot.BASCULER"
    }
}
