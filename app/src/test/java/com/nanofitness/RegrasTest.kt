package com.nanofitness

import com.nanofitness.data.EstadoApp
import com.nanofitness.model.Modalidade
import com.nanofitness.model.Treino
import com.nanofitness.model.Usuario
import com.nanofitness.util.Regras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegrasTest {

    private val agora = System.currentTimeMillis()
    private val dia = 24L * 60 * 60 * 1000

    private fun estadoExemplo(): EstadoApp {
        val nano = Usuario(id = "nano", nome = "Nano", usuario = "nano")
        val maria = Usuario(id = "maria", nome = "Maria", usuario = "mariaclara")
        val joao = Usuario(
            id = "joao", nome = "João", usuario = "joaopedro", cidade = "Breves/PA"
        )
        fun treino(dono: String, km: Double, cidade: String, grupo: String? = null) = Treino(
            donoId = dono, modalidade = Modalidade.BIKE, titulo = "Treino",
            distanciaKm = km, duracaoSegundos = 3600, cidade = cidade,
            grupoId = grupo, criadoEm = agora - dia
        )
        return EstadoApp(
            usuarios = listOf(nano, maria, joao),
            treinos = listOf(
                treino("maria", 40.2, "Portel/PA", "g1"),
                treino("nano", 10.0, "Portel/PA", "g1"),
                treino("joao", 50.0, "Breves/PA")
            )
        )
    }

    @Test
    fun rankingMunicipalSoDaCidade() {
        val ranking = Regras.ranking(estadoExemplo(), cidade = "Portel/PA")
        assertEquals("maria", ranking.first().first.id)
        assertEquals(2, ranking.size)
    }

    @Test
    fun rankingGlobalBrasilTodo() {
        val ranking = Regras.ranking(estadoExemplo(), cidade = null)
        assertEquals("joao", ranking.first().first.id)
    }

    @Test
    fun rankingDoGrupo() {
        val ranking = Regras.ranking(estadoExemplo(), grupoId = "g1")
        assertEquals(listOf("maria", "nano"), ranking.map { it.first.id })
    }

    @Test
    fun validacaoCadastro() {
        assertTrue(Regras.usuarioValido("maria.clara2"))
        assertFalse(Regras.usuarioValido("maria clara"))
        assertTrue(Regras.telefoneValido("(91) 99999-9999"))
        assertFalse(Regras.telefoneValido("9999-9999"))
        assertTrue(Regras.dataNascimentoValida("15/03/2000"))
        assertFalse(Regras.dataNascimentoValida("31/02/2000"))
        assertEquals("maria.clara", Regras.sugerirUsuario("Maria.Clara@gmail.com"))
    }
}
