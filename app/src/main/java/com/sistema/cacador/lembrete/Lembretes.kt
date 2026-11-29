package com.sistema.cacador.lembrete

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sistema.cacador.MainActivity
import com.sistema.cacador.R
import com.sistema.cacador.data.Biblioteca
import com.sistema.cacador.data.Jogo
import com.sistema.cacador.data.Repositorio
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Lembrete diário: no horário escolhido, avisa se a missão diária ainda não foi feita. */
object Lembretes {
    private const val CANAL = "missao"
    private const val TRABALHO = "lembrete_missao"

    fun agendar(context: Context, hora: Int) {
        val agora = LocalDateTime.now()
        var alvo = agora.toLocalDate().atTime(hora.coerceIn(0, 23), 0)
        if (!alvo.isAfter(agora)) alvo = alvo.plusDays(1)
        val atraso = Duration.between(agora, alvo).toMillis()
        val pedido = PeriodicWorkRequestBuilder<LembreteWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(atraso, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(TRABALHO, ExistingPeriodicWorkPolicy.UPDATE, pedido)
    }

    fun cancelar(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(TRABALHO)
    }

    private fun criarCanal(context: Context) {
        val canal = NotificationChannel(CANAL, "Missão diária", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Aviso quando a missão diária ainda não foi feita"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    @SuppressLint("MissingPermission")
    fun notificar(context: Context, texto: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        criarCanal(context)
        val abrir = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notificacao = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setColor(0xFF4FC3F7.toInt())
            .setContentTitle("[MISSÃO DIÁRIA DISPONÍVEL]")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1, notificacao)
    }
}

class LembreteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val e = Repositorio(applicationContext).carregar()
        val hoje = LocalDate.now().toString()
        if (e.perfil == null || !e.lembreteAtivo || e.ultimaMissao == hoje) return Result.success()
        val itens = e.plano?.missao?.joinToString(" · ") {
            val ex = Biblioteca.resolver(it)
            "${ex.nome} ${Jogo.alvoMissao(it, e.nivel)} ${ex.unidade.sufixo}"
        } ?: ""
        val horas = Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay()).toHours()
        val sequencia = if (e.sequencia > 0) " Não perca a sequência de ${e.sequencia} dia(s)." else ""
        Lembretes.notificar(applicationContext, "Preparação para se tornar forte: $itens. Faltam $horas h.$sequencia")
        return Result.success()
    }
}
