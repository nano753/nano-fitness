package com.nanofitness.model

import java.util.UUID

fun novoId(): String = UUID.randomUUID().toString()

enum class Modalidade(val rotulo: String, val velocidadeMaximaKmh: Double) {
    CAMINHADA("Caminhada", 12.0),
    CORRIDA("Corrida", 28.0),
    BIKE("Bike", 60.0);

    companion object {
        fun deNome(nome: String?): Modalidade =
            entries.firstOrNull { it.name == nome } ?: CORRIDA
    }
}

enum class TipoIncentivo(val rotulo: String) {
    DINHEIRO("Dinheiro"),
    PRODUTO("Produto"),
    PATROCINIO("Patrocínio");

    companion object {
        fun deNome(nome: String?): TipoIncentivo =
            entries.firstOrNull { it.name == nome } ?: DINHEIRO
    }
}

enum class StatusDesafio(val rotulo: String) {
    PENDENTE("Aguardando resposta"),
    ACEITO("Em andamento"),
    RECUSADO("Recusado"),
    ENCERRADO("Encerrado");

    companion object {
        fun deNome(nome: String?): StatusDesafio =
            entries.firstOrNull { it.name == nome } ?: PENDENTE
    }
}

enum class StatusDenuncia(val rotulo: String) {
    ABERTA("Aberta"),
    RESOLVIDA("Resolvida"),
    DESCARTADA("Descartada");

    companion object {
        fun deNome(nome: String?): StatusDenuncia =
            entries.firstOrNull { it.name == nome } ?: ABERTA
    }
}

data class Usuario(
    val id: String = novoId(),
    val nome: String,
    val usuario: String, // @usuario, sem o @
    val telefone: String = "",
    val dataNascimento: String = "", // DD/MM/AAAA
    val cidade: String = "Portel/PA",
    val email: String = "",
    val bio: String = "",
    val fotoUri: String? = null,
    val isAdmin: Boolean = false,
    val banido: Boolean = false,
    val loginGoogle: Boolean = false,
    val perfilCompleto: Boolean = true,
    val seguindoIds: List<String> = emptyList(),
    val criadoEm: Long = System.currentTimeMillis()
)

data class PontoRota(
    val latitude: Double,
    val longitude: Double,
    val tempoMs: Long,
    val velocidadeKmh: Double = 0.0
)

data class Comentario(
    val id: String = novoId(),
    val autorId: String,
    val autorNome: String,
    val texto: String,
    val criadoEm: Long = System.currentTimeMillis()
)

data class Treino(
    val id: String = novoId(),
    val donoId: String,
    val modalidade: Modalidade,
    val titulo: String,
    val distanciaKm: Double,
    val duracaoSegundos: Long,
    val rota: List<PontoRota> = emptyList(),
    val fotoUri: String? = null,
    val cidade: String = "Portel/PA",
    val grupoId: String? = null,
    val criadoEm: Long = System.currentTimeMillis(),
    val curtidasIds: List<String> = emptyList(),
    val comentarios: List<Comentario> = emptyList(),
    val sinalizadoTrapaca: Boolean = false,
    val motivoSinalizacao: String? = null,
    val removidoPeloAdmin: Boolean = false,
    val sincronizado: Boolean = false
) {
    val ritmoMinPorKm: Double
        get() = if (distanciaKm > 0) (duracaoSegundos / 60.0) / distanciaKm else 0.0

    val velocidadeMediaKmh: Double
        get() = if (duracaoSegundos > 0) distanciaKm / (duracaoSegundos / 3600.0) else 0.0

    val contaParaRanking: Boolean
        get() = !sinalizadoTrapaca && !removidoPeloAdmin
}

data class Anuncio(
    val id: String = novoId(),
    val loja: String,
    val texto: String,
    val cidade: String = "Portel/PA",
    val imagemUri: String? = null,
    val link: String = "",
    val ativo: Boolean = true,
    val criadoEm: Long = System.currentTimeMillis()
)

/** Incentivo do ranking semanal, cadastrado e editado pelo administrador. */
data class ConfigRanking(
    val cidade: String = "Portel/PA",
    val tipoIncentivo: TipoIncentivo = TipoIncentivo.DINHEIRO,
    val premio: String = "R$ 50,00",
    val patrocinador: String = "Loja de Esporte de Portel",
    val descricao: String = "Quem fizer mais km na semana leva o incentivo.",
    val bannerTexto: String = "Ranking da semana valendo incentivo!",
    val bannerImagemUri: String? = null,
    val ativo: Boolean = true
)

data class Mensagem(
    val id: String = novoId(),
    val remetenteId: String,
    val destinatarioId: String,
    val texto: String,
    val lida: Boolean = false,
    val criadoEm: Long = System.currentTimeMillis()
)

data class Grupo(
    val id: String = novoId(),
    val nome: String,
    val descricao: String = "",
    val cidade: String = "Portel/PA",
    val donoId: String,
    val membrosIds: List<String> = emptyList(),
    val criadoEm: Long = System.currentTimeMillis()
)

data class Desafio(
    val id: String = novoId(),
    val desafianteId: String,
    val desafiadoId: String,
    val titulo: String,
    val metaKm: Double,
    val dias: Int = 7,
    val status: StatusDesafio = StatusDesafio.PENDENTE,
    val criadoEm: Long = System.currentTimeMillis(),
    val inicioEm: Long? = null
) {
    val fimEm: Long
        get() = (inicioEm ?: criadoEm) + dias * 24L * 60 * 60 * 1000
}

data class Denuncia(
    val id: String = novoId(),
    val treinoId: String,
    val denuncianteId: String,
    val motivo: String,
    val status: StatusDenuncia = StatusDenuncia.ABERTA,
    val criadoEm: Long = System.currentTimeMillis()
)

/** Configurações gerais editáveis no painel do administrador. */
data class ConfiguracoesApp(
    val anuncioACadaTreinos: Int = 3,
    val rankingAtivo: Boolean = true,
    val cadastroAberto: Boolean = true,
    val mensagemBoasVindas: String = "Corre, pedala, posta e disputa o ranking da tua cidade 🏃🚴"
)

/** Medalha calculada a partir dos treinos da pessoa (não precisa salvar). */
data class Medalha(
    val emoji: String,
    val titulo: String,
    val descricao: String,
    val conquistada: Boolean
)
