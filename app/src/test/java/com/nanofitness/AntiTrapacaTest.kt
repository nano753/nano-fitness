package com.nanofitness

import com.nanofitness.model.Modalidade
import com.nanofitness.model.PontoRota
import com.nanofitness.util.AntiTrapaca
import com.nanofitness.util.Geo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AntiTrapacaTest {

    private fun rota(passoLat: Double, pontos: Int, intervaloSegundos: Long): List<PontoRota> =
        (0 until pontos).map { i ->
            PontoRota(-1.935 + i * passoLat, -50.815, i * intervaloSegundos * 1000)
        }

    @Test
    fun bikeNormalNaoEhTrapaca() {
        // ~0,22 km a cada 60s ≈ 13 km/h
        val r = rota(0.002, 10, 60)
        val resultado = AntiTrapaca.avaliar(Modalidade.BIKE, r, Geo.distanciaTotalKm(r), 9 * 60)
        assertFalse(resultado.suspeito)
    }

    @Test
    fun bikeDeCarroEhTrapaca() {
        // ~0,89 km a cada 30s ≈ 107 km/h
        val r = rota(0.008, 8, 30)
        val resultado = AntiTrapaca.avaliar(Modalidade.BIKE, r, Geo.distanciaTotalKm(r), 7 * 30)
        assertTrue(resultado.suspeito)
    }

    @Test
    fun corridaNormalNaoEhTrapaca() {
        val r = rota(0.001, 10, 60) // ~6,7 km/h
        val resultado = AntiTrapaca.avaliar(Modalidade.CORRIDA, r, Geo.distanciaTotalKm(r), 9 * 60)
        assertFalse(resultado.suspeito)
    }

    @Test
    fun distanciaHaversineBate() {
        val a = PontoRota(0.0, 0.0, 0)
        val b = PontoRota(0.0, 1.0, 60_000)
        assertEquals(111.19, Geo.distanciaKm(a, b), 0.5)
    }
}
