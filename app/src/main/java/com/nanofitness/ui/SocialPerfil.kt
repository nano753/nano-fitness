package com.nanofitness.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.nanofitness.model.Desafio
import com.nanofitness.model.Grupo
import com.nanofitness.model.Mensagem
import com.nanofitness.model.StatusDesafio
import com.nanofitness.model.Usuario
import com.nanofitness.util.Formato
import com.nanofitness.util.Regras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun hora(ms: Long): String =
    SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")).format(Date(ms))

@Composable
internal fun CabecalhoVoltar(titulo: String, voltar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = voltar) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar")
        }
        Text(titulo, fontSize = 21.sp, fontWeight = FontWeight.Black)
    }
}

private fun alternarSeguir(
    estado: EstadoApp,
    eu: Usuario,
    outroId: String,
    atualizar: (EstadoApp) -> Unit
) {
    val novos = if (outroId in eu.seguindoIds) {
        eu.seguindoIds - outroId
    } else {
        eu.seguindoIds + outroId
    }
    atualizar(
        estado.copy(
            usuarios = estado.usuarios.map {
                if (it.id == eu.id) it.copy(seguindoIds = novos) else it
            }
        )
    )
}

// ---------------- Perfil (meu e dos outros) ----------------

@Composable
internal fun TelaPerfil(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    var editando by remember { mutableStateOf(false) }
    if (editando) {
        TelaEditarPerfil(estado, eu, atualizar) { editando = false }
        return
    }
    CorpoPerfil(
        estado = estado, eu = eu, dono = eu, atualizar = atualizar, abrir = abrir,
        acoes = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { editando = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VerdeLimao, contentColor = Color(0xFF10240B)
                    )
                ) { Text("Editar perfil", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { atualizar(estado.copy(sessaoUsuarioId = null)) },
                    modifier = Modifier.weight(1f)
                ) { Text("Sair") }
            }
        }
    )
}

@Composable
internal fun TelaPerfilDe(
    estado: EstadoApp,
    eu: Usuario,
    usuarioId: String,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit,
    voltar: () -> Unit
) {
    val dono = estado.usuarios.firstOrNull { it.id == usuarioId }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        CabecalhoVoltar(dono?.nome ?: "Perfil", voltar)
        if (dono == null) {
            Text("Pessoa não encontrada.", color = TextoSuave)
            return
        }
        Box(Modifier.weight(1f)) {
            CorpoPerfil(
                estado = estado, eu = eu, dono = dono, atualizar = atualizar, abrir = abrir,
                acoes = {
                    if (dono.id != eu.id) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                BotaoSeguir(dono.id in eu.seguindoIds) {
                                    alternarSeguir(estado, eu, dono.id, atualizar)
                                }
                            }
                            OutlinedButton(
                                onClick = { abrir(Destino.Conversa(dono.id)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Mensagem") }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun CorpoPerfil(
    estado: EstadoApp,
    eu: Usuario,
    dono: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit,
    acoes: @Composable () -> Unit
) {
    val treinos = estado.treinos
        .filter { it.donoId == dono.id && !it.removidoPeloAdmin }
        .sortedByDescending { it.criadoEm }
    val totalKm = Regras.totalKm(estado, dono.id)
    val seguidores = estado.usuarios.count { dono.id in it.seguindoIds }
    val medalhas = Regras.medalhas(estado, dono)

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(dono.nome, 72, dono.fotoUri)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(dono.nome, fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Text("@${dono.usuario} • ${dono.cidade}", color = TextoSuave)
                    if (dono.isAdmin) {
                        Text(
                            "Administrador do NANO FITNESS",
                            color = VerdeLimao, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Regras.idadeAnos(dono.dataNascimento)?.let { idade ->
                        Text("$idade anos", color = TextoSuave, fontSize = 12.sp)
                    }
                }
            }
            if (dono.bio.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(dono.bio)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                NumeroResumo(Formato.km(totalKm), "km no total", destaque = true)
                NumeroResumo("${treinos.size}", "treinos")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        abrir(Destino.ListaPessoas("Seguidores", dono.id, seguidores = true))
                    }
                ) {
                    Text("$seguidores", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("seguidores", color = TextoSuave, fontSize = 11.sp)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        abrir(Destino.ListaPessoas("Seguindo", dono.id, seguidores = false))
                    }
                ) {
                    Text("${dono.seguindoIds.size}", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("seguindo", color = TextoSuave, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            acoes()

            TituloSecao("🏅 Medalhas e recordes")
            medalhas.chunked(2).forEach { dupla ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    dupla.forEach { medalha ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (medalha.conquistada) {
                                    Color(0xFF24350F)
                                } else Cartao
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).padding(bottom = 10.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    medalha.emoji, fontSize = 24.sp,
                                    color = if (medalha.conquistada) Color.White else TextoSuave
                                )
                                Text(
                                    medalha.titulo, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                    color = if (medalha.conquistada) Color.White else TextoSuave
                                )
                                Text(medalha.descricao, color = TextoSuave, fontSize = 11.sp)
                                if (!medalha.conquistada) {
                                    Text("Ainda não", color = TextoSuave, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    if (dupla.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            TituloSecao("Treinos")
        }
        if (treinos.isEmpty()) {
            item { Text("Nenhum treino postado ainda.", color = TextoSuave) }
        }
        items(treinos) { treino ->
            CartaoTreino(estado, eu, treino, atualizar, abrir)
            Spacer(Modifier.height(14.dp))
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun TelaEditarPerfil(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    voltar: () -> Unit
) {
    val context = LocalContext.current
    var nome by remember { mutableStateOf(eu.nome) }
    var usuario by remember { mutableStateOf(eu.usuario) }
    var telefone by remember { mutableStateOf(eu.telefone) }
    var nascimento by remember { mutableStateOf(eu.dataNascimento) }
    var cidade by remember { mutableStateOf(eu.cidade) }
    var bio by remember { mutableStateOf(eu.bio) }
    var fotoUri by remember { mutableStateOf(eu.fotoUri) }
    var erro by remember { mutableStateOf<String?>(null) }

    val escolherFoto = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) fotoUri = uri.toString() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        CabecalhoVoltar("Editar perfil", voltar)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(nome.ifBlank { eu.nome }, 72, fotoUri)
            Spacer(Modifier.width(14.dp))
            OutlinedButton(onClick = { escolherFoto.launch("image/*") }) {
                Text("Trocar foto")
            }
        }
        Spacer(Modifier.height(18.dp))
        Campo(nome, { nome = it }, "Nome")
        Spacer(Modifier.height(10.dp))
        Campo(usuario, { usuario = it.removePrefix("@").trim().lowercase() }, "@usuário")
        Spacer(Modifier.height(10.dp))
        Campo(
            telefone, { telefone = Regras.mascaraTelefone(it) },
            "Telefone com DDD", teclado = KeyboardType.Phone
        )
        Spacer(Modifier.height(10.dp))
        Campo(
            nascimento, { nascimento = Regras.mascaraData(it) },
            "Data de nascimento (DD/MM/AAAA)", teclado = KeyboardType.Number
        )
        Spacer(Modifier.height(10.dp))
        Campo(cidade, { cidade = it }, "Cidade")
        Spacer(Modifier.height(10.dp))
        Campo(bio, { bio = it }, "Bio (fala de ti em uma frase)", linhas = 2)
        erro?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Laranja, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(18.dp))
        BotaoPrincipal("Salvar perfil") {
            val usuarioLimpo = usuario.trim().removePrefix("@").lowercase()
            erro = when {
                nome.isBlank() -> "Preenche teu nome."
                !Regras.usuarioValido(usuarioLimpo) ->
                    "O @usuário precisa ter de 3 a 20 letras/números, sem espaço."
                estado.usuarios.any {
                    it.id != eu.id && it.usuario.equals(usuarioLimpo, ignoreCase = true)
                } -> "Esse @usuário já existe. Escolhe outro."
                telefone.isNotBlank() && !Regras.telefoneValido(telefone) ->
                    "Telefone com DDD, ex.: (91) 99999-9999."
                nascimento.isNotBlank() && !Regras.dataNascimentoValida(nascimento) ->
                    "Data de nascimento certinha, ex.: 15/03/2000."
                else -> null
            }
            if (erro == null) {
                val atualizado = eu.copy(
                    nome = nome.trim(), usuario = usuarioLimpo,
                    telefone = telefone.trim(), dataNascimento = nascimento.trim(),
                    cidade = cidade.trim().ifBlank { eu.cidade },
                    bio = bio.trim(), fotoUri = fotoUri, perfilCompleto = true
                )
                atualizar(
                    estado.copy(
                        usuarios = estado.usuarios.map {
                            if (it.id == eu.id) atualizado else it
                        }
                    )
                )
                FirebaseSync.salvarPerfil(context, atualizado)
                voltar()
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun TelaListaPessoas(
    estado: EstadoApp,
    eu: Usuario,
    destino: Destino.ListaPessoas,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit,
    voltar: () -> Unit
) {
    val dono = estado.usuarios.firstOrNull { it.id == destino.usuarioId }
    val pessoas = if (destino.seguidores) {
        estado.usuarios.filter { destino.usuarioId in it.seguindoIds }
    } else {
        estado.usuarios.filter { it.id in (dono?.seguindoIds ?: emptyList()) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        CabecalhoVoltar(
            "${destino.titulo} de ${dono?.nome ?: ""}",
            voltar
        )
        if (pessoas.isEmpty()) {
            Text(
                if (destino.seguidores) "Ninguém segue ainda."
                else "Não segue ninguém ainda.",
                color = TextoSuave
            )
        }
        LazyColumn {
            items(pessoas) { pessoa ->
                LinhaUsuario(
                    usuario = pessoa,
                    aoClicar = { abrir(Destino.PerfilDe(pessoa.id)) },
                    acao = if (pessoa.id != eu.id) {
                        {
                            BotaoSeguir(pessoa.id in eu.seguindoIds) {
                                alternarSeguir(estado, eu, pessoa.id, atualizar)
                            }
                        }
                    } else null
                )
            }
        }
    }
}

// ---------------- Social: mensagens, grupos, desafios ----------------

private enum class AbaSocial { MENSAGENS, GRUPOS, DESAFIOS }

@Composable
internal fun TelaSocial(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    var aba by remember { mutableStateOf(AbaSocial.MENSAGENS) }
    val desafiosPendentes = estado.desafios.count {
        it.desafiadoId == eu.id && it.status == StatusDesafio.PENDENTE
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Social", fontSize = 26.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = aba == AbaSocial.MENSAGENS,
                onClick = { aba = AbaSocial.MENSAGENS },
                label = { Text("Mensagens") }
            )
            FilterChip(
                selected = aba == AbaSocial.GRUPOS,
                onClick = { aba = AbaSocial.GRUPOS },
                label = { Text("Grupos") }
            )
            FilterChip(
                selected = aba == AbaSocial.DESAFIOS,
                onClick = { aba = AbaSocial.DESAFIOS },
                label = {
                    Text(
                        "Desafios" + if (desafiosPendentes > 0) " ($desafiosPendentes)" else ""
                    )
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f)) {
            when (aba) {
                AbaSocial.MENSAGENS -> ListaConversas(estado, eu, abrir)
                AbaSocial.GRUPOS -> ListaGrupos(estado, eu, atualizar, abrir)
                AbaSocial.DESAFIOS -> ListaDesafios(estado, eu, atualizar, abrir)
            }
        }
    }
}

@Composable
private fun ListaConversas(
    estado: EstadoApp,
    eu: Usuario,
    abrir: (Destino) -> Unit
) {
    val conversas = estado.usuarios
        .filter { it.id != eu.id && !it.banido }
        .map { pessoa ->
            val msgs = estado.mensagens.filter {
                (it.remetenteId == eu.id && it.destinatarioId == pessoa.id) ||
                    (it.remetenteId == pessoa.id && it.destinatarioId == eu.id)
            }
            pessoa to msgs.maxByOrNull { it.criadoEm }
        }
        .sortedByDescending { it.second?.criadoEm ?: 0L }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                "Combina o treino com a turma por aqui 👇",
                color = TextoSuave, fontSize = 13.sp
            )
            Spacer(Modifier.height(6.dp))
        }
        items(conversas) { (pessoa, ultima) ->
            val naoLidas = estado.mensagens.count {
                it.remetenteId == pessoa.id && it.destinatarioId == eu.id && !it.lida
            }
            LinhaUsuario(
                usuario = pessoa,
                detalhe = when {
                    ultima == null -> "@${pessoa.usuario} • chama pra treinar"
                    naoLidas > 0 -> "🔴 $naoLidas nova(s): ${ultima.texto}"
                    else -> ultima.texto
                },
                aoClicar = { abrir(Destino.Conversa(pessoa.id)) }
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun TelaConversa(
    estado: EstadoApp,
    eu: Usuario,
    outroId: String,
    atualizar: (EstadoApp) -> Unit,
    voltar: () -> Unit
) {
    val context = LocalContext.current
    val outro = estado.usuarios.firstOrNull { it.id == outroId }
    var texto by remember { mutableStateOf("") }
    val mensagens = estado.mensagens
        .filter {
            (it.remetenteId == eu.id && it.destinatarioId == outroId) ||
                (it.remetenteId == outroId && it.destinatarioId == eu.id)
        }
        .sortedBy { it.criadoEm }

    LaunchedEffect(outroId) {
        if (estado.mensagens.any {
                it.remetenteId == outroId && it.destinatarioId == eu.id && !it.lida
            }
        ) {
            atualizar(
                estado.copy(
                    mensagens = estado.mensagens.map {
                        if (it.remetenteId == outroId && it.destinatarioId == eu.id) {
                            it.copy(lida = true)
                        } else it
                    }
                )
            )
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        CabecalhoVoltar(outro?.nome ?: "Conversa", voltar)
        LazyColumn(Modifier.weight(1f)) {
            if (mensagens.isEmpty()) {
                item {
                    Text(
                        "Nenhuma mensagem ainda. Chama ${outro?.nome ?: "a pessoa"} pra treinar! 💪",
                        color = TextoSuave
                    )
                }
            }
            items(mensagens) { mensagem ->
                val minha = mensagem.remetenteId == eu.id
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = if (minha) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (minha) Color(0xFF24350F) else Cartao
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(mensagem.texto)
                            Text(hora(mensagem.criadoEm), color = TextoSuave, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                placeholder = { Text("Mensagem...") },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (texto.isNotBlank()) {
                    val mensagem = Mensagem(
                        remetenteId = eu.id, destinatarioId = outroId,
                        texto = texto.trim(), lida = false
                    )
                    atualizar(estado.copy(mensagens = estado.mensagens + mensagem))
                    FirebaseSync.enviarMensagem(context, mensagem)
                    texto = ""
                }
            }) { Icon(Icons.Filled.Send, contentDescription = "Enviar mensagem") }
        }
    }
}

@Composable
private fun ListaGrupos(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    val context = LocalContext.current
    var criando by remember { mutableStateOf(false) }
    var nome by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                "Turmas com ranking próprio da semana 🏆",
                color = TextoSuave, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            if (!criando) {
                BotaoPrincipal("Criar grupo") { criando = true }
            } else {
                Campo(nome, { nome = it }, "Nome do grupo (ex.: Turma da Bike)")
                Spacer(Modifier.height(10.dp))
                Campo(descricao, { descricao = it }, "Descrição", linhas = 2)
                Spacer(Modifier.height(12.dp))
                BotaoPrincipal("Salvar grupo") {
                    if (nome.isNotBlank()) {
                        val grupo = Grupo(
                            nome = nome.trim(), descricao = descricao.trim(),
                            cidade = eu.cidade, donoId = eu.id,
                            membrosIds = listOf(eu.id)
                        )
                        atualizar(estado.copy(grupos = estado.grupos + grupo))
                        FirebaseSync.salvarGrupo(context, grupo)
                        nome = ""
                        descricao = ""
                        criando = false
                    }
                }
                TextButton(onClick = { criando = false }) {
                    Text("Cancelar", color = TextoSuave)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        items(estado.grupos) { grupo ->
            val souMembro = eu.id in grupo.membrosIds
            Card(
                colors = CardDefaults.cardColors(containerColor = Cartao),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    .clickable { abrir(Destino.GrupoDetalhe(grupo.id)) }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(grupo.nome, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (grupo.descricao.isNotBlank()) {
                        Text(grupo.descricao, color = TextoSuave)
                    }
                    Text(
                        "${grupo.membrosIds.size} pessoa(s) • ${grupo.cidade}" +
                            if (souMembro) " • tu tá dentro ✓" else "",
                        color = if (souMembro) VerdeLimao else TextoSuave,
                        fontSize = 12.sp
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
internal fun TelaGrupo(
    estado: EstadoApp,
    eu: Usuario,
    grupoId: String,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit,
    voltar: () -> Unit
) {
    val context = LocalContext.current
    val grupo = estado.grupos.firstOrNull { it.id == grupoId }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        CabecalhoVoltar(grupo?.nome ?: "Grupo", voltar)
        if (grupo == null) {
            Text("Grupo não encontrado.", color = TextoSuave)
            return
        }
        val souMembro = eu.id in grupo.membrosIds
        val rankingGrupo = Regras.ranking(estado, grupoId = grupo.id)
        val treinosGrupo = estado.treinos
            .filter { it.grupoId == grupo.id && !it.removidoPeloAdmin }
            .sortedByDescending { it.criadoEm }

        LazyColumn(Modifier.fillMaxSize()) {
            item {
                if (grupo.descricao.isNotBlank()) {
                    Text(grupo.descricao, color = TextoSuave)
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    "${grupo.membrosIds.size} pessoa(s) • ${grupo.cidade}",
                    color = TextoSuave, fontSize = 13.sp
                )
                Spacer(Modifier.height(12.dp))
                if (souMembro) {
                    OutlinedButton(
                        onClick = {
                            val atualizado = grupo.copy(
                                membrosIds = grupo.membrosIds - eu.id
                            )
                            atualizar(
                                estado.copy(
                                    grupos = estado.grupos.map {
                                        if (it.id == grupo.id) atualizado else it
                                    }
                                )
                            )
                            FirebaseSync.salvarGrupo(context, atualizado)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Sair do grupo") }
                } else {
                    BotaoPrincipal("Entrar no grupo") {
                        val atualizado = grupo.copy(
                            membrosIds = grupo.membrosIds + eu.id
                        )
                        atualizar(
                            estado.copy(
                                grupos = estado.grupos.map {
                                    if (it.id == grupo.id) atualizado else it
                                }
                            )
                        )
                        FirebaseSync.salvarGrupo(context, atualizado)
                    }
                }

                TituloSecao("🏆 Ranking do grupo (semana)")
                if (rankingGrupo.isEmpty()) {
                    Text(
                        "Ninguém pontuou no grupo ainda. Posta um treino escolhendo o grupo!",
                        color = TextoSuave
                    )
                }
                rankingGrupo.forEachIndexed { indice, (pessoa, km) ->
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
                            Text(pessoa.nome, fontWeight = FontWeight.Bold)
                            Text("@${pessoa.usuario}", color = TextoSuave, fontSize = 12.sp)
                        }
                        Text(Formato.km(km), fontWeight = FontWeight.Black, color = VerdeLimao)
                    }
                }

                TituloSecao("👥 Quem tá no grupo")
                estado.usuarios.filter { it.id in grupo.membrosIds }.forEach { pessoa ->
                    LinhaUsuario(
                        usuario = pessoa,
                        detalhe = "@${pessoa.usuario}" +
                            if (pessoa.id == grupo.donoId) " • criou o grupo" else "",
                        aoClicar = { abrir(Destino.PerfilDe(pessoa.id)) }
                    )
                }

                TituloSecao("Treinos do grupo")
            }
            if (treinosGrupo.isEmpty()) {
                item { Text("Nenhum treino no grupo ainda.", color = TextoSuave) }
            }
            items(treinosGrupo) { treino ->
                CartaoTreino(estado, eu, treino, atualizar, abrir)
                Spacer(Modifier.height(14.dp))
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ListaDesafios(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    val context = LocalContext.current
    var criando by remember { mutableStateOf(false) }
    var desafiadoId by remember { mutableStateOf<String?>(null) }
    var meta by remember { mutableStateOf("30") }
    var dias by remember { mutableStateOf(7) }
    val amigos = estado.usuarios.filter { it.id != eu.id && !it.banido }
    val meusDesafios = estado.desafios
        .filter { it.desafianteId == eu.id || it.desafiadoId == eu.id }
        .sortedByDescending { it.criadoEm }

    fun salvarDesafio(desafio: Desafio) {
        atualizar(
            estado.copy(
                desafios = if (estado.desafios.any { it.id == desafio.id }) {
                    estado.desafios.map { if (it.id == desafio.id) desafio else it }
                } else {
                    estado.desafios + desafio
                }
            )
        )
        FirebaseSync.salvarDesafio(context, desafio)
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                "Desafia um amigo: quem fizer mais km no prazo, ganha 😎",
                color = TextoSuave, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            if (!criando) {
                BotaoPrincipal("Desafiar um amigo") { criando = true }
            } else {
                Text("Quem tu vai desafiar?", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                amigos.forEach { pessoa ->
                    Row(
                        Modifier.fillMaxWidth().clickable { desafiadoId = pessoa.id }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (desafiadoId == pessoa.id) "●" else "○",
                            color = VerdeLimao, fontSize = 18.sp
                        )
                        Spacer(Modifier.width(8.dp))
                        Avatar(pessoa.nome, 34, pessoa.fotoUri)
                        Spacer(Modifier.width(8.dp))
                        Text("${pessoa.nome} (@${pessoa.usuario})")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Campo(
                    meta, { meta = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                    "Meta em km (ex.: 30)", teclado = KeyboardType.Decimal
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 7, 14, 30).forEach { opcao ->
                        FilterChip(
                            selected = dias == opcao,
                            onClick = { dias = opcao },
                            label = { Text("$opcao dias") }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                BotaoPrincipal("Enviar desafio") {
                    val alvo = desafiadoId
                    val metaKm = meta.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (alvo != null && metaKm > 0) {
                        salvarDesafio(
                            Desafio(
                                desafianteId = eu.id, desafiadoId = alvo,
                                titulo = "Quem faz ${Formato.km(metaKm)} primeiro",
                                metaKm = metaKm, dias = dias
                            )
                        )
                        criando = false
                        desafiadoId = null
                    }
                }
                TextButton(onClick = { criando = false }) {
                    Text("Cancelar", color = TextoSuave)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        if (meusDesafios.isEmpty()) {
            item { Text("Nenhum desafio ainda. Desafia alguém! 💪", color = TextoSuave) }
        }
        items(meusDesafios) { desafio ->
            val desafiante = estado.usuarios.firstOrNull { it.id == desafio.desafianteId }
            val desafiado = estado.usuarios.firstOrNull { it.id == desafio.desafiadoId }
            val (kmDesafiante, kmDesafiado) = Regras.progressoDesafio(estado, desafio)
            val vencido = desafio.status == StatusDesafio.ACEITO &&
                System.currentTimeMillis() > desafio.fimEm
            Card(
                colors = CardDefaults.cardColors(containerColor = Cartao),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(desafio.titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "Meta: ${Formato.km(desafio.metaKm)} em ${desafio.dias} dias • " +
                            if (vencido) "Prazo encerrado" else desafio.status.rotulo,
                        color = TextoSuave, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    LinhaProgressoDesafio(
                        desafiante?.nome ?: "?", kmDesafiante, desafio.metaKm
                    )
                    LinhaProgressoDesafio(
                        desafiado?.nome ?: "?", kmDesafiado, desafio.metaKm
                    )
                    if (vencido || desafio.status == StatusDesafio.ENCERRADO) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                kmDesafiante > kmDesafiado ->
                                    "🏆 ${desafiante?.nome} venceu!"
                                kmDesafiado > kmDesafiante ->
                                    "🏆 ${desafiado?.nome} venceu!"
                                else -> "🤝 Empate!"
                            },
                            color = VerdeLimao, fontWeight = FontWeight.Bold
                        )
                    }
                    if (desafio.status == StatusDesafio.PENDENTE &&
                        desafio.desafiadoId == eu.id
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    salvarDesafio(
                                        desafio.copy(
                                            status = StatusDesafio.ACEITO,
                                            inicioEm = System.currentTimeMillis()
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VerdeLimao,
                                    contentColor = Color(0xFF10240B)
                                )
                            ) { Text("Aceitar 💪", fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = {
                                    salvarDesafio(
                                        desafio.copy(status = StatusDesafio.RECUSADO)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Recusar") }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LinhaProgressoDesafio(nome: String, km: Double, metaKm: Double) {
    val fracao = if (metaKm > 0) (km / metaKm).coerceIn(0.0, 1.0).toFloat() else 0f
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(nome, fontWeight = FontWeight.SemiBold)
            Text(
                "${Formato.km(km)} de ${Formato.km(metaKm)}",
                color = if (km >= metaKm) VerdeLimao else TextoSuave,
                fontWeight = FontWeight.Bold, fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(8.dp)
                .background(Color(0xFF243028), RoundedCornerShape(4.dp))
        ) {
            Box(
                Modifier.fillMaxWidth(fracao).height(8.dp)
                    .background(VerdeLimao, RoundedCornerShape(4.dp))
            )
        }
    }
}
