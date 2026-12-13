package com.nanofitness.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanofitness.data.EstadoApp
import com.nanofitness.data.FirebaseSync
import com.nanofitness.model.Anuncio
import com.nanofitness.model.ConfigRanking
import com.nanofitness.model.StatusDenuncia
import com.nanofitness.model.TipoIncentivo
import com.nanofitness.model.Usuario
import com.nanofitness.util.Formato
import com.nanofitness.util.Regras

private enum class SecaoAdmin(val rotulo: String) {
    RESUMO("Resumo"),
    USUARIOS("Usuários"),
    TREINOS("Treinos"),
    DENUNCIAS("Denúncias"),
    TRAPACAS("Trapaças"),
    INCENTIVO("Incentivo"),
    ANUNCIOS("Anúncios"),
    RANKINGS("Rankings"),
    CONFIGURACOES("Configurações")
}

@Composable
internal fun TelaAdmin(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    var secao by remember { mutableStateOf(SecaoAdmin.RESUMO) }
    val denunciasAbertas = estado.denuncias.count { it.status == StatusDenuncia.ABERTA }
    val trapacas = estado.treinos.count { it.sinalizadoTrapaca && !it.removidoPeloAdmin }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            Text("Painel do administrador", fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text(
                "Tudo do NANO FITNESS num lugar só, ${eu.nome} 👑",
                color = TextoSuave
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SecaoAdmin.entries.forEach { item ->
                val selo = when (item) {
                    SecaoAdmin.DENUNCIAS ->
                        if (denunciasAbertas > 0) " ($denunciasAbertas)" else ""
                    SecaoAdmin.TRAPACAS ->
                        if (trapacas > 0) " ($trapacas)" else ""
                    else -> ""
                }
                FilterChip(
                    selected = secao == item,
                    onClick = { secao = item },
                    label = { Text(item.rotulo + selo) }
                )
            }
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            when (secao) {
                SecaoAdmin.RESUMO -> AdminResumo(estado, eu)
                SecaoAdmin.USUARIOS -> AdminUsuarios(estado, eu, atualizar, abrir)
                SecaoAdmin.TREINOS -> AdminTreinos(estado, atualizar, somenteTrapaca = false)
                SecaoAdmin.DENUNCIAS -> AdminDenuncias(estado, atualizar, abrir)
                SecaoAdmin.TRAPACAS -> AdminTreinos(estado, atualizar, somenteTrapaca = true)
                SecaoAdmin.INCENTIVO -> AdminIncentivo(estado, atualizar)
                SecaoAdmin.ANUNCIOS -> AdminAnuncios(estado, atualizar)
                SecaoAdmin.RANKINGS -> AdminRankings(estado, eu, abrir)
                SecaoAdmin.CONFIGURACOES -> AdminConfiguracoes(estado, atualizar)
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun CartaoTotal(emoji: String, valor: String, rotulo: String, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Cartao),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(emoji, fontSize = 22.sp)
            Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Black, color = VerdeLimao)
            Text(rotulo, color = TextoSuave, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AdminResumo(estado: EstadoApp, eu: Usuario) {
    val semanaAtras = System.currentTimeMillis() - Regras.SEMANA_MS
    val treinosSemana = estado.treinos.filter { it.criadoEm >= semanaAtras }
    val totalKm = estado.treinos.filter { it.contaParaRanking }.sumOf { it.distanciaKm }
    val curtidas = estado.treinos.sumOf { it.curtidasIds.size }
    val comentarios = estado.treinos.sumOf { it.comentarios.size }
    val vencedorMunicipal = Regras.ranking(estado, cidade = eu.cidade).firstOrNull()
    val vencedorGlobal = Regras.ranking(estado, cidade = null).firstOrNull()

    TituloSecao("📊 Totais")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoTotal("👥", "${estado.usuarios.size}", "usuários", Modifier.weight(1f))
        CartaoTotal("🏃", "${estado.treinos.size}", "treinos", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoTotal("📏", Formato.km(totalKm), "km no total", Modifier.weight(1f))
        CartaoTotal("📅", "${treinosSemana.size}", "treinos na semana", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoTotal("❤️", "$curtidas", "curtidas", Modifier.weight(1f))
        CartaoTotal("💬", "$comentarios", "comentários", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoTotal(
            "🚩",
            "${estado.denuncias.count { it.status == StatusDenuncia.ABERTA }}",
            "denúncias abertas", Modifier.weight(1f)
        )
        CartaoTotal(
            "⚠️",
            "${estado.treinos.count { it.sinalizadoTrapaca }}",
            "treinos sinalizados", Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoTotal("👥", "${estado.grupos.size}", "grupos", Modifier.weight(1f))
        CartaoTotal("⚔️", "${estado.desafios.size}", "desafios", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoTotal("✉️", "${estado.mensagens.size}", "mensagens", Modifier.weight(1f))
        CartaoTotal(
            "🚫", "${estado.usuarios.count { it.banido }}",
            "usuários banidos", Modifier.weight(1f)
        )
    }

    TituloSecao("🏆 Vencedores da semana")
    CartaoInfo {
        Text(
            "Municipal (${eu.cidade}): " +
                (vencedorMunicipal?.let {
                    "${it.first.nome} (@${it.first.usuario}) • ${Formato.km(it.second)}"
                } ?: "ninguém pontuou ainda"),
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Global (Brasil): " +
                (vencedorGlobal?.let {
                    "${it.first.nome} (@${it.first.usuario}) • ${Formato.km(it.second)}"
                } ?: "ninguém pontuou ainda"),
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Incentivo: ${estado.configRanking.premio} " +
                "(${estado.configRanking.tipoIncentivo.rotulo.lowercase()}) • " +
                "Patrocínio: ${estado.configRanking.patrocinador}",
            color = TextoSuave
        )
    }

    TituloSecao("🆕 Últimos treinos")
    estado.treinos.sortedByDescending { it.criadoEm }.take(5).forEach { treino ->
        val dono = estado.usuarios.firstOrNull { it.id == treino.donoId }
        Text(
            "• ${treino.titulo} — ${dono?.nome ?: "?"} • ${Formato.km(treino.distanciaKm)}",
            color = TextoSuave, modifier = Modifier.padding(vertical = 2.dp)
        )
    }
}

@Composable
private fun AdminUsuarios(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    val context = LocalContext.current
    var busca by remember { mutableStateOf("") }
    val lista = estado.usuarios.filter {
        busca.isBlank() ||
            it.nome.contains(busca, ignoreCase = true) ||
            it.usuario.contains(busca.removePrefix("@"), ignoreCase = true) ||
            it.cidade.contains(busca, ignoreCase = true)
    }

    TituloSecao("👥 Usuários (${estado.usuarios.size})")
    Campo(busca, { busca = it }, "Buscar por nome, @ ou cidade")
    Spacer(Modifier.height(10.dp))

    fun salvarUsuario(atualizado: Usuario) {
        atualizar(
            estado.copy(
                usuarios = estado.usuarios.map {
                    if (it.id == atualizado.id) atualizado else it
                }
            )
        )
        FirebaseSync.salvarPerfil(context, atualizado)
    }

    lista.forEach { usuario ->
        val km = Regras.totalKm(estado, usuario.id)
        val treinos = estado.treinos.count { it.donoId == usuario.id }
        val seguidores = estado.usuarios.count { usuario.id in it.seguindoIds }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (usuario.banido) Color(0xFF2E1414) else Cartao
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                LinhaUsuario(
                    usuario = usuario,
                    detalhe = "@${usuario.usuario} • ${usuario.cidade} • " +
                        "${Formato.km(km)} • $treinos treino(s) • $seguidores seguidor(es)",
                    aoClicar = { abrir(Destino.PerfilDe(usuario.id)) }
                )
                if (usuario.telefone.isNotBlank() || usuario.email.isNotBlank()) {
                    Text(
                        listOf(usuario.telefone, usuario.email)
                            .filter { it.isNotBlank() }.joinToString(" • "),
                        color = TextoSuave, fontSize = 12.sp
                    )
                }
                if (usuario.dataNascimento.isNotBlank()) {
                    Text(
                        "Nascimento: ${usuario.dataNascimento}" +
                            (Regras.idadeAnos(usuario.dataNascimento)
                                ?.let { " ($it anos)" } ?: ""),
                        color = TextoSuave, fontSize = 12.sp
                    )
                }
                if (usuario.id != eu.id) {
                    Row {
                        TextButton(onClick = {
                            salvarUsuario(usuario.copy(banido = !usuario.banido))
                        }) {
                            Text(
                                if (usuario.banido) "Desbanir" else "Banir",
                                color = if (usuario.banido) VerdeLimao else Laranja,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = {
                            salvarUsuario(usuario.copy(isAdmin = !usuario.isAdmin))
                        }) {
                            Text(
                                if (usuario.isAdmin) "Tirar admin" else "Tornar admin",
                                color = TextoSuave
                            )
                        }
                    }
                } else {
                    Text("Tu (administrador) 👑", color = VerdeLimao, fontSize = 12.sp)
                }
            }
        }
    }
    if (lista.isEmpty()) Text("Nenhum usuário encontrado.", color = TextoSuave)
}

@Composable
private fun AdminTreinos(
    estado: EstadoApp,
    atualizar: (EstadoApp) -> Unit,
    somenteTrapaca: Boolean
) {
    val context = LocalContext.current
    val lista = estado.treinos
        .filter { !somenteTrapaca || it.sinalizadoTrapaca }
        .sortedByDescending { it.criadoEm }

    TituloSecao(
        if (somenteTrapaca) "⚠️ Treinos sinalizados (${lista.size})"
        else "🏃 Todos os treinos (${lista.size})"
    )
    if (somenteTrapaca) {
        Text(
            "Velocidade impossível para a modalidade. Já estão fora do ranking. " +
                "Confere e decide: remover de vez ou liberar.",
            color = TextoSuave
        )
        Spacer(Modifier.height(10.dp))
    }
    if (lista.isEmpty()) {
        Text(
            if (somenteTrapaca) "Nenhuma trapaça sinalizada. Tudo limpo! ✅"
            else "Nenhum treino ainda.",
            color = TextoSuave
        )
    }

    lista.forEach { treino ->
        val dono = estado.usuarios.firstOrNull { it.id == treino.donoId }
        val denuncias = estado.denuncias.count {
            it.treinoId == treino.id && it.status == StatusDenuncia.ABERTA
        }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (treino.sinalizadoTrapaca) Color(0xFF2E1A08) else Cartao
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    "${treino.titulo} — ${dono?.nome ?: "?"} (@${dono?.usuario ?: ""})",
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${treino.modalidade.rotulo} • ${Formato.km(treino.distanciaKm)} • " +
                        "${Formato.duracao(treino.duracaoSegundos)} • ${treino.cidade} • " +
                        "❤️ ${treino.curtidasIds.size} • 💬 ${treino.comentarios.size}" +
                        if (denuncias > 0) " • 🚩 $denuncias denúncia(s)" else "",
                    color = TextoSuave, fontSize = 13.sp
                )
                if (treino.sinalizadoTrapaca) {
                    Text(
                        "⚠️ ${treino.motivoSinalizacao ?: "Sinalizado como trapaça"}",
                        color = Laranja, fontSize = 13.sp
                    )
                }
                if (treino.removidoPeloAdmin) {
                    Text("Removido pelo administrador", color = Laranja, fontSize = 13.sp)
                }
                Row {
                    if (!treino.removidoPeloAdmin) {
                        TextButton(onClick = {
                            val atualizado = treino.copy(removidoPeloAdmin = true)
                            atualizar(
                                estado.copy(
                                    treinos = estado.treinos.map {
                                        if (it.id == treino.id) atualizado else it
                                    }
                                )
                            )
                            FirebaseSync.enviarTreino(context, atualizado) { }
                        }) { Text("Remover treino", color = Laranja) }
                    } else {
                        TextButton(onClick = {
                            val atualizado = treino.copy(removidoPeloAdmin = false)
                            atualizar(
                                estado.copy(
                                    treinos = estado.treinos.map {
                                        if (it.id == treino.id) atualizado else it
                                    }
                                )
                            )
                            FirebaseSync.enviarTreino(context, atualizado) { }
                        }) { Text("Restaurar treino", color = VerdeLimao) }
                    }
                    if (treino.sinalizadoTrapaca) {
                        TextButton(onClick = {
                            val atualizado = treino.copy(
                                sinalizadoTrapaca = false, motivoSinalizacao = null
                            )
                            atualizar(
                                estado.copy(
                                    treinos = estado.treinos.map {
                                        if (it.id == treino.id) atualizado else it
                                    }
                                )
                            )
                            FirebaseSync.enviarTreino(context, atualizado) { }
                        }) { Text("Não é trapaça, liberar", color = VerdeLimao) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDenuncias(
    estado: EstadoApp,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    val context = LocalContext.current
    val lista = estado.denuncias.sortedByDescending { it.criadoEm }

    TituloSecao("🚩 Denúncias (${lista.size})")
    if (lista.isEmpty()) {
        Text("Nenhuma denúncia. A turma tá comportada ✅", color = TextoSuave)
    }

    fun salvarDenuncia(atualizada: com.nanofitness.model.Denuncia) {
        atualizar(
            estado.copy(
                denuncias = estado.denuncias.map {
                    if (it.id == atualizada.id) atualizada else it
                }
            )
        )
        FirebaseSync.enviarDenuncia(context, atualizada)
    }

    lista.forEach { denuncia ->
        val treino = estado.treinos.firstOrNull { it.id == denuncia.treinoId }
        val dono = treino?.let { t -> estado.usuarios.firstOrNull { it.id == t.donoId } }
        val denunciante = estado.usuarios.firstOrNull { it.id == denuncia.denuncianteId }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (denuncia.status == StatusDenuncia.ABERTA) {
                    Color(0xFF2E1A08)
                } else Cartao
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(denuncia.motivo, fontWeight = FontWeight.Bold)
                Text(
                    "Treino: ${treino?.titulo ?: "(apagado)"} — ${dono?.nome ?: "?"} " +
                        "(@${dono?.usuario ?: ""})",
                    color = TextoSuave, fontSize = 13.sp
                )
                Text(
                    "Denunciou: ${denunciante?.nome ?: "?"} (@${denunciante?.usuario ?: ""}) • " +
                        denuncia.status.rotulo,
                    color = TextoSuave, fontSize = 13.sp
                )
                if (denuncia.status == StatusDenuncia.ABERTA) {
                    Row {
                        TextButton(onClick = {
                            salvarDenuncia(
                                denuncia.copy(status = StatusDenuncia.RESOLVIDA)
                            )
                        }) { Text("Resolver", color = VerdeLimao) }
                        if (treino != null && !treino.removidoPeloAdmin) {
                            TextButton(onClick = {
                                val treinoRemovido = treino.copy(removidoPeloAdmin = true)
                                atualizar(
                                    estado.copy(
                                        treinos = estado.treinos.map {
                                            if (it.id == treino.id) treinoRemovido else it
                                        },
                                        denuncias = estado.denuncias.map {
                                            if (it.id == denuncia.id) {
                                                it.copy(status = StatusDenuncia.RESOLVIDA)
                                            } else it
                                        }
                                    )
                                )
                                FirebaseSync.enviarTreino(context, treinoRemovido) { }
                                FirebaseSync.enviarDenuncia(
                                    context,
                                    denuncia.copy(status = StatusDenuncia.RESOLVIDA)
                                )
                            }) { Text("Remover treino", color = Laranja) }
                        }
                        TextButton(onClick = {
                            salvarDenuncia(
                                denuncia.copy(status = StatusDenuncia.DESCARTADA)
                            )
                        }) { Text("Descartar", color = TextoSuave) }
                    }
                }
                if (dono != null) {
                    TextButton(onClick = { abrir(Destino.PerfilDe(dono.id)) }) {
                        Text("Ver perfil do dono do treino", color = TextoSuave)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminIncentivo(estado: EstadoApp, atualizar: (EstadoApp) -> Unit) {
    val context = LocalContext.current
    val atual = estado.configRanking
    var tipo by remember(atual) { mutableStateOf(atual.tipoIncentivo) }
    var premio by remember(atual) { mutableStateOf(atual.premio) }
    var patrocinador by remember(atual) { mutableStateOf(atual.patrocinador) }
    var descricao by remember(atual) { mutableStateOf(atual.descricao) }
    var bannerTexto by remember(atual) { mutableStateOf(atual.bannerTexto) }
    var bannerImagem by remember(atual) { mutableStateOf(atual.bannerImagemUri ?: "") }
    var cidade by remember(atual) { mutableStateOf(atual.cidade) }
    var ativo by remember(atual) { mutableStateOf(atual.ativo) }
    var salvo by remember { mutableStateOf(false) }

    TituloSecao("🏆 Incentivo do ranking")
    Text(
        "Tu cadastra e edita quando quiser: pode ser dinheiro, produto ou " +
            "patrocínio de loja. Aparece no topo do ranking com banner.",
        color = TextoSuave
    )
    Spacer(Modifier.height(14.dp))
    Text("Tipo de incentivo", fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoIncentivo.entries.forEach { opcao ->
            FilterChip(
                selected = tipo == opcao,
                onClick = { tipo = opcao; salvo = false },
                label = { Text(opcao.rotulo) }
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Campo(
        premio, { premio = it; salvo = false },
        when (tipo) {
            TipoIncentivo.DINHEIRO -> "Valor (ex.: R$ 50,00)"
            TipoIncentivo.PRODUTO -> "Produto (ex.: Tênis de corrida)"
            TipoIncentivo.PATROCINIO -> "Patrocínio (ex.: 1 mês de academia)"
        }
    )
    Spacer(Modifier.height(10.dp))
    Campo(patrocinador, { patrocinador = it; salvo = false }, "Patrocinador / loja")
    Spacer(Modifier.height(10.dp))
    Campo(bannerTexto, { bannerTexto = it; salvo = false }, "Texto do banner")
    Spacer(Modifier.height(10.dp))
    Campo(
        bannerImagem, { bannerImagem = it; salvo = false },
        "Imagem do banner (link, opcional)"
    )
    Spacer(Modifier.height(10.dp))
    Campo(descricao, { descricao = it; salvo = false }, "Descrição / regras", linhas = 2)
    Spacer(Modifier.height(10.dp))
    Campo(cidade, { cidade = it; salvo = false }, "Cidade do ranking municipal")
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Incentivo ativo no ranking", fontWeight = FontWeight.SemiBold)
        Switch(checked = ativo, onCheckedChange = { ativo = it; salvo = false })
    }
    Spacer(Modifier.height(14.dp))
    BotaoPrincipal("Salvar incentivo") {
        val novo = ConfigRanking(
            cidade = cidade.trim().ifBlank { atual.cidade },
            tipoIncentivo = tipo,
            premio = premio.trim(),
            patrocinador = patrocinador.trim(),
            descricao = descricao.trim(),
            bannerTexto = bannerTexto.trim(),
            bannerImagemUri = bannerImagem.trim().ifBlank { null },
            ativo = ativo
        )
        atualizar(estado.copy(configRanking = novo))
        FirebaseSync.salvarIncentivo(context, novo)
        salvo = true
    }
    if (salvo) {
        Spacer(Modifier.height(10.dp))
        Text("Incentivo salvo ✓ Já aparece no ranking.", color = VerdeLimao)
    }
}

@Composable
private fun AdminAnuncios(estado: EstadoApp, atualizar: (EstadoApp) -> Unit) {
    val context = LocalContext.current
    var editandoId by remember { mutableStateOf<String?>(null) }
    var loja by remember { mutableStateOf("") }
    var texto by remember { mutableStateOf("") }
    var cidade by remember { mutableStateOf("Portel/PA") }
    var imagem by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var ativo by remember { mutableStateOf(true) }

    fun limpar() {
        editandoId = null
        loja = ""; texto = ""; imagem = ""; link = ""
        cidade = "Portel/PA"; ativo = true
    }

    TituloSecao("📣 Anúncios no feed")
    Text(
        "Card pequeno e discreto no meio dos treinos, de vez em quando. " +
            "Nada de tela cheia travando o povo.",
        color = TextoSuave
    )
    Spacer(Modifier.height(14.dp))
    Text(
        if (editandoId == null) "Novo anúncio" else "Editando anúncio",
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(8.dp))
    Campo(loja, { loja = it }, "Nome da loja")
    Spacer(Modifier.height(10.dp))
    Campo(texto, { texto = it }, "Texto do anúncio", linhas = 2)
    Spacer(Modifier.height(10.dp))
    Campo(cidade, { cidade = it }, "Cidade")
    Spacer(Modifier.height(10.dp))
    Campo(imagem, { imagem = it }, "Imagem (link, opcional)")
    Spacer(Modifier.height(10.dp))
    Campo(link, { link = it }, "Link ao tocar (opcional, ex.: WhatsApp da loja)")
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Anúncio ativo", fontWeight = FontWeight.SemiBold)
        Switch(checked = ativo, onCheckedChange = { ativo = it })
    }
    Spacer(Modifier.height(12.dp))
    BotaoPrincipal(if (editandoId == null) "Cadastrar anúncio" else "Salvar anúncio") {
        if (loja.isNotBlank() && texto.isNotBlank()) {
            val existente = estado.anuncios.firstOrNull { it.id == editandoId }
            val anuncio = (existente ?: Anuncio(loja = loja, texto = texto)).copy(
                loja = loja.trim(), texto = texto.trim(),
                cidade = cidade.trim().ifBlank { "Portel/PA" },
                imagemUri = imagem.trim().ifBlank { null },
                link = link.trim(), ativo = ativo
            )
            atualizar(
                estado.copy(
                    anuncios = if (existente == null) {
                        listOf(anuncio) + estado.anuncios
                    } else {
                        estado.anuncios.map { if (it.id == anuncio.id) anuncio else it }
                    }
                )
            )
            FirebaseSync.salvarAnuncio(context, anuncio)
            limpar()
        }
    }
    if (editandoId != null) {
        TextButton(onClick = { limpar() }) { Text("Cancelar edição", color = TextoSuave) }
    }

    TituloSecao("Anúncios cadastrados (${estado.anuncios.size})")
    estado.anuncios.forEach { anuncio ->
        Card(
            colors = CardDefaults.cardColors(containerColor = Cartao),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    anuncio.loja + if (anuncio.ativo) "  •  ATIVO" else "  •  pausado",
                    fontWeight = FontWeight.Bold,
                    color = if (anuncio.ativo) VerdeLimao else Color.White
                )
                Text(anuncio.texto, color = TextoSuave)
                Text(anuncio.cidade, color = TextoSuave, fontSize = 12.sp)
                Row {
                    TextButton(onClick = {
                        editandoId = anuncio.id
                        loja = anuncio.loja
                        texto = anuncio.texto
                        cidade = anuncio.cidade
                        imagem = anuncio.imagemUri ?: ""
                        link = anuncio.link
                        ativo = anuncio.ativo
                    }) { Text("Editar", color = VerdeLimao) }
                    TextButton(onClick = {
                        val atualizado = anuncio.copy(ativo = !anuncio.ativo)
                        atualizar(
                            estado.copy(
                                anuncios = estado.anuncios.map {
                                    if (it.id == anuncio.id) atualizado else it
                                }
                            )
                        )
                        FirebaseSync.salvarAnuncio(context, atualizado)
                    }) { Text(if (anuncio.ativo) "Pausar" else "Ativar") }
                    TextButton(onClick = {
                        atualizar(
                            estado.copy(
                                anuncios = estado.anuncios.filter { it.id != anuncio.id }
                            )
                        )
                        if (editandoId == anuncio.id) limpar()
                    }) { Text("Excluir", color = Laranja) }
                }
            }
        }
    }
    if (estado.anuncios.isEmpty()) {
        Text("Nenhum anúncio cadastrado.", color = TextoSuave)
    }
}

@Composable
private fun AdminRankings(
    estado: EstadoApp,
    eu: Usuario,
    abrir: (Destino) -> Unit
) {
    @Composable
    fun ListaRanking(titulo: String, ranking: List<Pair<Usuario, Double>>) {
        TituloSecao(titulo)
        if (ranking.isEmpty()) {
            Text("Ninguém pontuou ainda nesta semana.", color = TextoSuave)
        }
        ranking.forEachIndexed { indice, (pessoa, km) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .clickable { abrir(Destino.PerfilDe(pessoa.id)) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when (indice) {
                        0 -> "🥇"
                        1 -> "🥈"
                        2 -> "🥉"
                        else -> "${indice + 1}º"
                    },
                    fontSize = 20.sp, modifier = Modifier.width(42.dp)
                )
                Avatar(pessoa.nome, 38, pessoa.fotoUri)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        pessoa.nome + if (indice == 0) "  •  VENCEDOR" else "",
                        fontWeight = FontWeight.Bold,
                        color = if (indice == 0) VerdeLimao else Color.White
                    )
                    Text(
                        "@${pessoa.usuario} • ${pessoa.cidade}",
                        color = TextoSuave, fontSize = 12.sp
                    )
                }
                Text(Formato.km(km), fontWeight = FontWeight.Black)
            }
        }
    }

    ListaRanking(
        "🏆 Ranking municipal • ${estado.configRanking.cidade}",
        Regras.ranking(estado, cidade = estado.configRanking.cidade)
    )
    ListaRanking(
        "🌎 Ranking global • Brasil",
        Regras.ranking(estado, cidade = null)
    )
    estado.grupos.forEach { grupo ->
        ListaRanking(
            "👥 Grupo: ${grupo.nome}",
            Regras.ranking(estado, grupoId = grupo.id)
        )
    }
}

@Composable
private fun AdminConfiguracoes(estado: EstadoApp, atualizar: (EstadoApp) -> Unit) {
    val atual = estado.configuracoes
    var aCada by remember(atual) { mutableStateOf(atual.anuncioACadaTreinos.toString()) }
    var rankingAtivo by remember(atual) { mutableStateOf(atual.rankingAtivo) }
    var cadastroAberto by remember(atual) { mutableStateOf(atual.cadastroAberto) }
    var boasVindas by remember(atual) { mutableStateOf(atual.mensagemBoasVindas) }
    var salvo by remember { mutableStateOf(false) }

    TituloSecao("⚙️ Configurações do aplicativo")
    Campo(
        aCada, { aCada = it.filter { c -> c.isDigit() }; salvo = false },
        "Anúncio a cada quantos treinos no feed? (0 = sem anúncio)",
        teclado = KeyboardType.Number
    )
    Spacer(Modifier.height(14.dp))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text("Ranking ativo", fontWeight = FontWeight.SemiBold)
            Text("Mostra o incentivo no topo do ranking", color = TextoSuave, fontSize = 12.sp)
        }
        Switch(checked = rankingAtivo, onCheckedChange = { rankingAtivo = it; salvo = false })
    }
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text("Cadastro aberto", fontWeight = FontWeight.SemiBold)
            Text("Permite contas novas", color = TextoSuave, fontSize = 12.sp)
        }
        Switch(
            checked = cadastroAberto,
            onCheckedChange = { cadastroAberto = it; salvo = false }
        )
    }
    Spacer(Modifier.height(14.dp))
    Campo(
        boasVindas, { boasVindas = it; salvo = false },
        "Mensagem da tela de entrada", linhas = 2
    )
    Spacer(Modifier.height(16.dp))
    BotaoPrincipal("Salvar configurações") {
        atualizar(
            estado.copy(
                configuracoes = atual.copy(
                    anuncioACadaTreinos = (aCada.toIntOrNull() ?: 3).coerceIn(0, 20),
                    rankingAtivo = rankingAtivo,
                    cadastroAberto = cadastroAberto,
                    mensagemBoasVindas = boasVindas.trim().ifBlank { atual.mensagemBoasVindas }
                )
            )
        )
        salvo = true
    }
    if (salvo) {
        Spacer(Modifier.height(10.dp))
        Text("Configurações salvas ✓", color = VerdeLimao)
    }

    TituloSecao("ℹ️ Sobre")
    CartaoInfo {
        Text("NANO FITNESS • versão 1.0", fontWeight = FontWeight.Bold)
        Text(
            "Corrida, caminhada e bike com feed, ranking municipal e global, " +
                "grupos, desafios, mensagens e incentivo patrocinado.",
            color = TextoSuave
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "${estado.usuarios.size} usuários • ${estado.treinos.size} treinos • " +
                "${estado.grupos.size} grupos • ${estado.desafios.size} desafios",
            color = TextoSuave, fontSize = 13.sp
        )
    }
}
