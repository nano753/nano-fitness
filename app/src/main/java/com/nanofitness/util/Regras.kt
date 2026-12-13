package com.nanofitness.util

import com.nanofitness.data.EstadoApp
import com.nanofitness.model.Desafio
import com.nanofitness.model.Medalha
import com.nanofitness.model.Usuario
import java.text.Normalizer
import java.util.Calendar

/** Regras de ranking, medalhas, desafios e validação de cadastro. */
object Regras {

    const val SEMANA_MS = 7L * 24 * 60 * 60 * 1000

    fun usuariosValidos(estado: EstadoApp): List<Usuario> =
        estado.usuarios.filter { !it.banido }

    /**
     * Ranking semanal por km.
     * cidade == null -> ranking global (Brasil todo).
     * grupoId != null -> só treinos postados naquele grupo.
     */
    fun ranking(
        estado: EstadoApp,
        cidade: String? = null,
        grupoId: String? = null,
        desdeMs: Long = System.currentTimeMillis() - SEMANA_MS
    ): List<Pair<Usuario, Double>> {
        val banidos = estado.usuarios.filter { it.banido }.map { it.id }.toSet()
        val kmPorUsuario = estado.treinos
            .filter {
                it.criadoEm >= desdeMs && it.contaParaRanking &&
                    it.donoId !in banidos &&
                    (cidade == null || it.cidade.equals(cidade, ignoreCase = true)) &&
                    (grupoId == null || it.grupoId == grupoId)
            }
            .groupBy { it.donoId }
            .mapValues { (_, treinos) -> treinos.sumOf { it.distanciaKm } }
        return kmPorUsuario.entries
            .mapNotNull { (id, km) -> estado.usuarios.firstOrNull { it.id == id }?.let { it to km } }
            .sortedByDescending { it.second }
    }

    fun totalKm(estado: EstadoApp, usuarioId: String): Double =
        estado.treinos
            .filter { it.donoId == usuarioId && it.contaParaRanking }
            .sumOf { it.distanciaKm }

    fun kmNoPeriodo(estado: EstadoApp, usuarioId: String, inicioMs: Long, fimMs: Long): Double =
        estado.treinos
            .filter {
                it.donoId == usuarioId && it.contaParaRanking &&
                    it.criadoEm in inicioMs..fimMs
            }
            .sumOf { it.distanciaKm }

    /** Progresso de cada lado do desafio (km desde o aceite). */
    fun progressoDesafio(estado: EstadoApp, desafio: Desafio): Pair<Double, Double> {
        val inicio = desafio.inicioEm ?: desafio.criadoEm
        val fim = minOf(desafio.fimEm, System.currentTimeMillis())
        return kmNoPeriodo(estado, desafio.desafianteId, inicio, fim) to
            kmNoPeriodo(estado, desafio.desafiadoId, inicio, fim)
    }

    fun medalhas(estado: EstadoApp, usuario: Usuario): List<Medalha> {
        val meus = estado.treinos.filter { it.donoId == usuario.id && it.contaParaRanking }
        val total = meus.sumOf { it.distanciaKm }
        val maiorTreino = meus.maxOfOrNull { it.distanciaKm } ?: 0.0
        val seguidores = estado.usuarios.count { usuario.id in it.seguindoIds }
        val semana = ranking(estado, cidade = usuario.cidade)
        val venceuSemana = semana.firstOrNull()?.first?.id == usuario.id && semana.isNotEmpty()
        val mesAtras = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        val kmMes = meus.filter { it.criadoEm >= mesAtras }.sumOf { it.distanciaKm }

        return listOf(
            Medalha("🌱", "Primeiro treino", "Postou o primeiro treino", meus.isNotEmpty()),
            Medalha("🔥", "5 treinos", "Completou 5 treinos", meus.size >= 5),
            Medalha("💪", "10 treinos", "Completou 10 treinos", meus.size >= 10),
            Medalha("🥉", "50 km no total", "Somou 50 km de treinos", total >= 50),
            Medalha("🥈", "100 km no total", "Somou 100 km de treinos", total >= 100),
            Medalha("🥇", "500 km no total", "Somou 500 km de treinos", total >= 500),
            Medalha("🚀", "Treino de 20 km", "Fez um treino de 20 km ou mais", maiorTreino >= 20),
            Medalha("🏆", "Vencedor da semana", "Ficou em 1º no ranking da cidade", venceuSemana),
            Medalha("📅", "100 km no mês", "Somou 100 km nos últimos 30 dias", kmMes >= 100),
            Medalha("⭐", "10 seguidores", "Chegou a 10 seguidores", seguidores >= 10)
        )
    }

    // ---------- validação de cadastro ----------

    private val regexUsuario = Regex("^[a-z0-9._]{3,20}$")

    fun usuarioValido(usuario: String): Boolean =
        regexUsuario.matches(usuario.trim().removePrefix("@").lowercase())

    fun telefoneValido(telefone: String): Boolean {
        val digitos = telefone.filter { it.isDigit() }
        return digitos.length in 10..13
    }

    /** Data no formato DD/MM/AAAA, real e com idade entre 10 e 110 anos. */
    fun dataNascimentoValida(texto: String): Boolean {
        val partes = texto.trim().split("/")
        if (partes.size != 3) return false
        val dia = partes[0].toIntOrNull() ?: return false
        val mes = partes[1].toIntOrNull() ?: return false
        val ano = partes[2].toIntOrNull() ?: return false
        if (ano < 1900 || mes !in 1..12 || dia !in 1..31) return false
        val cal = Calendar.getInstance()
        cal.isLenient = false
        return try {
            cal.set(ano, mes - 1, dia, 0, 0, 0)
            cal.timeInMillis // força a validação
            val idade = idadeAnos(texto) ?: return false
            idade in 10..110
        } catch (e: Exception) {
            false
        }
    }

    fun idadeAnos(dataNascimento: String): Int? {
        val partes = dataNascimento.trim().split("/")
        if (partes.size != 3) return null
        val dia = partes[0].toIntOrNull() ?: return null
        val mes = partes[1].toIntOrNull() ?: return null
        val ano = partes[2].toIntOrNull() ?: return null
        val hoje = Calendar.getInstance()
        var idade = hoje.get(Calendar.YEAR) - ano
        val mesHoje = hoje.get(Calendar.MONTH) + 1
        if (mesHoje < mes || (mesHoje == mes && hoje.get(Calendar.DAY_OF_MONTH) < dia)) idade--
        return idade
    }

    /** Sugere um @ a partir do nome/e-mail, sem acento nem símbolo estranho. */
    fun sugerirUsuario(base: String): String {
        val semAcento = Normalizer.normalize(base, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        val limpo = semAcento.lowercase()
            .substringBefore("@")
            .replace(Regex("[^a-z0-9._]"), "")
            .trim('.', '_')
            .take(20)
        return if (limpo.length >= 3) limpo else "atleta$limpo"
    }

    /** Máscara simples enquanto digita a data: DD/MM/AAAA. */
    fun mascaraData(texto: String): String {
        val d = texto.filter { it.isDigit() }.take(8)
        return when {
            d.length <= 2 -> d
            d.length <= 4 -> "${d.take(2)}/${d.drop(2)}"
            else -> "${d.take(2)}/${d.substring(2, 4)}/${d.drop(4)}"
        }
    }

    /** Máscara simples de telefone: (91) 99999-9999. */
    fun mascaraTelefone(texto: String): String {
        val d = texto.filter { it.isDigit() }.take(11)
        return when {
            d.length <= 2 -> d
            d.length <= 7 -> "(${d.take(2)}) ${d.drop(2)}"
            else -> "(${d.take(2)}) ${d.substring(2, 7)}-${d.drop(7)}"
        }
    }
}
