package com.namia.prbot

// État du bot lu par la bulle flottante
object EtatBot {
    @Volatile var enMarche = false
    @Volatile var enPause = false
    @Volatile var validees = 0
    @Volatile var gain = 0.0
}
