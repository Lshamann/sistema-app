package com.sistema.cacador.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Bipe e vibração para o cronômetro e o fim do descanso (funciona com a tela do celular na mesa). */
object Aviso {
    private var tom: ToneGenerator? = null

    private fun vibrador(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    /** curto: um toque; longo: fim (três toques). */
    fun tocar(context: Context, longo: Boolean = false) {
        runCatching {
            val t = tom ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90).also { tom = it }
            t.startTone(if (longo) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP, if (longo) 600 else 160)
        }
        runCatching {
            val v = vibrador(context) ?: return
            val efeito = if (longo) VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250, 120, 400), -1)
            else VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
            v.vibrate(efeito)
        }
    }
}
