package com.hubwise.books.narration

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.hubwise.books.R
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.hubwise.books.HubWiseApp
import com.hubwise.books.MainActivity

/*
 * A5 · H1/H2 — serviço de mídia em primeiro plano.
 * Mantém a leitura viva com a tela apagada e publica a sessão de mídia:
 * notificação, tela de bloqueio, fone, Bluetooth, Android Auto e relógio.
 * A notificação e o "primeiro plano" são cuidados pelo Media3 enquanto toca.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    /** fone tirado ou Bluetooth desconectado: pausa (decisão D3) */
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                (application as HubWiseApp).container.narrator.pause()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val container = (application as HubWiseApp).container
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, container.mediaPlayer)
            .setSessionActivity(open)
            .build()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(R.drawable.ic_notification) },
        )
        ContextCompat.registerReceiver(
            this, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /**
     * O botão "tocar" da notificação pausada inicia o serviço como "primeiro plano".
     * Se o toque não virar leitura (ligação em curso, livro removido), o Android exige
     * mesmo assim um startForeground em poucos segundos, senão fecha o app.
     * Aqui cumprimos a regra com uma notificação discreta e saímos dela na hora.
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        if (!isPlaybackOngoing) {
            runCatching {
                val nm = getSystemService(NotificationManager::class.java)
                if (nm.getNotificationChannel(CHANNEL) == null) {
                    nm.createNotificationChannel(NotificationChannel(CHANNEL, "Leitura", NotificationManager.IMPORTANCE_LOW))
                }
                val n = NotificationCompat.Builder(this, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("HubWise Books")
                    .setSilent(true)
                    .build()
                if (Build.VERSION.SDK_INT >= 29) {
                    startForeground(GUARD_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
                } else {
                    startForeground(GUARD_ID, n)
                }
                // o Media3 volta a cuidar da notificação quando a leitura começar
                if (!isPlaybackOngoing) stopForeground(STOP_FOREGROUND_REMOVE)
            }
        }
        return result
    }

    /** fechou o app pelos recentes: tocando, continua; pausado, encerra (H1.5) */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady) {
            (application as HubWiseApp).container.narrator.stop()
            stopSelf()
        }
    }

    private companion object {
        const val CHANNEL = "leitura_reserva"
        const val GUARD_ID = 4401
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(noisy) }
        // o Player é do app (AppContainer): só a sessão é liberada aqui
        session?.release()
        session = null
        super.onDestroy()
    }
}
