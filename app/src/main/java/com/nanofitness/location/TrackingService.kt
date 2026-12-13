package com.nanofitness.location

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.nanofitness.model.PontoRota
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * GPS offline: usa o LocationManager do Android (satélite, sem internet).
 * Roda em primeiro plano (foreground service) para continuar gravando com a
 * tela apagada na estrada. Os pontos ficam em memória e são salvos no
 * aparelho ao finalizar; a sincronização acontece quando voltar o sinal.
 */
object TrackingState {
    private val _pontos = MutableStateFlow<List<PontoRota>>(emptyList())
    val pontos: StateFlow<List<PontoRota>> = _pontos
    private val _gravando = MutableStateFlow(false)
    val gravando: StateFlow<Boolean> = _gravando

    fun limpar() { _pontos.value = emptyList() }
    fun definirGravando(valor: Boolean) { _gravando.value = valor }
    fun adicionar(ponto: PontoRota) { _pontos.value = _pontos.value + ponto }
}

class TrackingService : Service(), LocationListener {

    private var locationManager: LocationManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACAO_PARAR -> {
                parar()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> iniciar()
        }
        return START_STICKY
    }

    private fun iniciar() {
        criarCanal()
        startForeground(NOTIFICACAO_ID, notificacao())
        TrackingState.definirGravando(true)

        val temPermissao = ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!temPermissao) return

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            locationManager?.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, 2_000L, 3f, this
            )
        } catch (e: Exception) {
            // GPS desligado/indisponível: o treino continua pelo cronômetro.
        }
        try {
            locationManager?.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER, 5_000L, 10f, this
            )
        } catch (e: Exception) {
            // Sem rede na estrada é normal; o GPS sozinho resolve.
        }
    }

    private fun parar() {
        TrackingState.definirGravando(false)
        try {
            locationManager?.removeUpdates(this)
        } catch (e: Exception) {
            // ignora
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onLocationChanged(location: Location) {
        if (!TrackingState.gravando.value) return
        // Ignora ponto muito impreciso para não sujar o percurso.
        if (location.hasAccuracy() && location.accuracy > 50f) return
        TrackingState.adicionar(
            PontoRota(
                latitude = location.latitude,
                longitude = location.longitude,
                tempoMs = if (location.time > 0) location.time else System.currentTimeMillis(),
                velocidadeKmh = if (location.hasSpeed()) location.speed * 3.6 else 0.0
            )
        )
    }

    @Deprecated("Compatibilidade com Android antigo")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit

    private fun criarCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID, "Treino em andamento", NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(canal)
        }
    }

    private fun notificacao(): Notification =
        NotificationCompat.Builder(this, CANAL_ID)
            .setContentTitle("NANO FITNESS gravando seu treino")
            .setContentText("GPS ligado, mesmo sem internet. Boa estrada!")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

    companion object {
        const val ACAO_INICIAR = "com.nanofitness.INICIAR_TREINO"
        const val ACAO_PARAR = "com.nanofitness.PARAR_TREINO"
        private const val CANAL_ID = "nanofitness_treino"
        private const val NOTIFICACAO_ID = 1001

        fun iniciar(context: Context) {
            val intent = Intent(context, TrackingService::class.java).setAction(ACAO_INICIAR)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun parar(context: Context) {
            val intent = Intent(context, TrackingService::class.java).setAction(ACAO_PARAR)
            context.startService(intent)
        }
    }
}
