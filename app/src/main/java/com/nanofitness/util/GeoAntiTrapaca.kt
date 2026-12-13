package com.nanofitness.util

import com.nanofitness.model.Modalidade
import com.nanofitness.model.PontoRota
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    /** Distância entre dois pontos em km (Haversine). */
    fun distanciaKm(a: PontoRota, b: PontoRota): Double {
        val raioTerraKm = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * raioTerraKm * atan2(sqrt(h), sqrt(1 - h))
    }

    fun distanciaTotalKm(rota: List<PontoRota>): Double =
        rota.zipWithNext().sumOf { (a, b) -> distanciaKm(a, b) }
}

data class ResultadoAntiTrapaca(
    val suspeito: Boolean,
    val motivo: String? = null,
    val velocidadeMaximaKmh: Double = 0.0
)

object AntiTrapaca {
    /**
     * Sinaliza treino com velocidade impossível para a modalidade
     * (ex.: "bike" a 80 km/h = carro/moto). Treino sinalizado sai do
     * ranking automaticamente e o admin pode remover de vez.
     *
     * Regra: pelo menos 3 trechos seguidos acima do limite, ou velocidade
     * média total acima do limite, para não punir um pico de GPS isolado.
     */
    fun avaliar(modalidade: Modalidade, rota: List<PontoRota>, distanciaKm: Double, duracaoSegundos: Long): ResultadoAntiTrapaca {
        val limite = modalidade.velocidadeMaximaKmh
        var maxKmh = 0.0
        var trechosSeguidosAcima = 0
        var maiorSequencia = 0

        rota.zipWithNext().forEach { (a, b) ->
            val segundos = (b.tempoMs - a.tempoMs) / 1000.0
            if (segundos > 0) {
                val kmh = Geo.distanciaKm(a, b) / (segundos / 3600.0)
                if (kmh > maxKmh) maxKmh = kmh
                if (kmh > limite) {
                    trechosSeguidosAcima++
                    if (trechosSeguidosAcima > maiorSequencia) maiorSequencia = trechosSeguidosAcima
                } else {
                    trechosSeguidosAcima = 0
                }
            }
        }

        val mediaKmh = if (duracaoSegundos > 0) distanciaKm / (duracaoSegundos / 3600.0) else 0.0
        if (mediaKmh > maxKmh) maxKmh = mediaKmh

        return when {
            maiorSequencia >= 3 -> ResultadoAntiTrapaca(
                true,
                "Velocidade de até ${"%.0f".format(maxKmh)} km/h em ${modalidade.rotulo.lowercase()} (limite ${"%.0f".format(limite)} km/h). Fora do ranking.",
                maxKmh
            )
            mediaKmh > limite -> ResultadoAntiTrapaca(
                true,
                "Velocidade média de ${"%.0f".format(mediaKmh)} km/h em ${modalidade.rotulo.lowercase()} (limite ${"%.0f".format(limite)} km/h). Fora do ranking.",
                maxKmh
            )
            else -> ResultadoAntiTrapaca(false, null, maxKmh)
        }
    }
}

object Formato {
    fun km(valor: Double): String = "%.2f km".format(valor).replace('.', ',')
    fun duracao(segundos: Long): String {
        val h = segundos / 3600
        val m = (segundos % 3600) / 60
        val s = segundos % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
    fun ritmo(minPorKm: Double): String {
        if (minPorKm <= 0) return "--:-- /km"
        val min = minPorKm.toInt()
        val seg = ((minPorKm - min) * 60).toInt()
        return "%d:%02d /km".format(min, seg)
    }
    fun kmh(valor: Double): String = "%.1f km/h".format(valor).replace('.', ',')
}
