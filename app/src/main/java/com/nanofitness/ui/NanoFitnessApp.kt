package com.nanofitness.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nanofitness.data.EstadoApp
import com.nanofitness.data.FirebaseSync
import com.nanofitness.data.LocalStore
import com.nanofitness.data.PerfilGoogle
import com.nanofitness.model.Anuncio
import com.nanofitness.model.Comentario
import com.nanofitness.model.Denuncia
import com.nanofitness.model.Modalidade
import com.nanofitness.model.Treino
import com.nanofitness.model.Usuario
import com.nanofitness.util.Formato
import com.nanofitness.util.Regras

internal enum class Aba(val rotulo: String) {
    FEED("Início"), REGISTRAR("Treinar"), RANKING("Ranking"),
    SOCIAL("Social"), PERFIL("Perfil"), ADMIN("Painel")
}

/** Para onde navegar quando clica numa pessoa, lista etc. */
internal sealed class Destino {
    data class PerfilDe(val usuarioId: String) : Destino()
    data class ListaPessoas(val titulo: String, val usuarioId: String, val seguidores: Boolean) : Destino()
    data class Conversa(val outroId: String) : Destino()
    data class GrupoDetalhe(val grupoId: String) : Destino()
}

@Composable
fun NanoFitnessApp() {
    val context = LocalContext.current
    val store = remember { LocalStore(context) }
    var estado by remember { mutableStateOf(store.carregar()) }
    var aba by remember { mutableStateOf(Aba.FEED) }
    var destino by remember { mutableStateOf<Destino?>(null) }

    fun atualizar(novo: EstadoApp) {
        estado = novo
        store.salvar(novo)
    }

    // 1) Primeira abertura: permissões explicadas em português claro.
    if (!estado.permissoesVistas) {
        TelaPermissoes { atualizar(estado.copy(permissoesVistas = true)) }
        return
    }

    val eu = estado.usuarios.firstOrNull { it.id == estado.sessaoUsuarioId }

    // 2) Entrada / cadastro.
    if (eu == null) {
        TelaEntrada(
            estado = estado,
            aoEntrar = { usuario ->
                val existe = estado.usuarios.any { it.id == usuario.id }
                atualizar(
                    estado.copy(
                        usuarios = if (existe) {
                            estado.usuarios.map { if (it.id == usuario.id) usuario else it }
                        } else {
                            estado.usuarios + usuario
                        },
                        sessaoUsuarioId = usuario.id
                    )
                )
            }
        )
        return
    }

    if (eu.banido) {
        Column(
            Modifier.fillMaxSize().background(Fundo).padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Conta suspensa", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Laranja)
            Spacer(Modifier.height(10.dp))
            Text(
                "Sua conta foi suspensa pelo administrador. Se acha que foi engano, fala com o dono do aplicativo.",
                color = TextoSuave
            )
            Spacer(Modifier.height(18.dp))
            BotaoPrincipal("Sair") { atualizar(estado.copy(sessaoUsuarioId = null)) }
        }
        return
    }

    val abas = if (eu.isAdmin) Aba.entries else Aba.entries.filter { it != Aba.ADMIN }
    val naoLidas = estado.mensagens.count { it.destinatarioId == eu.id && !it.lida }

    Scaffold(
        containerColor = Fundo,
        bottomBar = {
            NavigationBar(containerColor = Cartao) {
                abas.forEach { item ->
                    NavigationBarItem(
                        selected = aba == item && destino == null,
                        onClick = { aba = item; destino = null },
                        icon = {
                            Box {
                                Icon(
                                    when (item) {
                                        Aba.FEED -> Icons.Filled.Home
                                        Aba.REGISTRAR -> Icons.Filled.AddCircle
                                        Aba.RANKING -> Icons.Filled.EmojiEvents
                                        Aba.SOCIAL -> Icons.Filled.Chat
                                        Aba.PERFIL -> Icons.Filled.Person
                                        Aba.ADMIN -> Icons.Filled.AdminPanelSettings
                                    },
                                    contentDescription = item.rotulo
                                )
                                if (item == Aba.SOCIAL && naoLidas > 0) {
                                    Text(
                                        "$naoLidas", color = Laranja, fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    )
                                }
                            }
                        },
                        label = { Text(item.rotulo) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(Fundo)) {
            val d = destino
            when {
                d is Destino.PerfilDe -> TelaPerfilDe(
                    estado, eu, d.usuarioId, ::atualizar,
                    abrir = { destino = it }, voltar = { destino = null }
                )
                d is Destino.ListaPessoas -> TelaListaPessoas(
                    estado, eu, d, ::atualizar,
                    abrir = { destino = it }, voltar = { destino = null }
                )
                d is Destino.Conversa -> TelaConversa(
                    estado, eu, d.outroId, ::atualizar, voltar = { destino = null }
                )
                d is Destino.GrupoDetalhe -> TelaGrupo(
                    estado, eu, d.grupoId, ::atualizar,
                    abrir = { destino = it }, voltar = { destino = null }
                )
                aba == Aba.FEED -> TelaFeed(estado, eu, ::atualizar) { destino = it }
                aba == Aba.REGISTRAR -> TelaRegistrar(estado, eu, ::atualizar) { aba = Aba.FEED }
                aba == Aba.RANKING -> TelaRanking(estado, eu) { destino = it }
                aba == Aba.SOCIAL -> TelaSocial(estado, eu, ::atualizar) { destino = it }
                aba == Aba.PERFIL -> TelaPerfil(estado, eu, ::atualizar) { destino = it }
                aba == Aba.ADMIN -> TelaAdmin(estado, eu, ::atualizar) { destino = it }
            }
        }
    }
}

// ---------------- Permissões (primeira abertura) ----------------

@Composable
private fun TelaPermissoes(aoContinuar: () -> Unit) {
    var pediuPrincipais by remember { mutableStateOf(false) }

    val pedirPrincipais = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { pediuPrincipais = true }
    val pedirSempre = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Column(
        Modifier.fillMaxSize().background(Fundo)
            .verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("NANO FITNESS", color = VerdeLimao, fontSize = 40.sp, fontWeight = FontWeight.Black)
        Text(
            "Antes de começar, o aplicativo precisa da tua permissão pra funcionar direitinho:",
            color = TextoSuave, fontSize = 16.sp
        )
        Spacer(Modifier.height(22.dp))

        ItemPermissao(
            "📍 Localização",
            "Pra marcar teu caminho, os quilômetros e o tempo do treino. " +
                "Continua marcando mesmo com a tela desligada e o celular no bolso."
        )
        ItemPermissao(
            "📸 Câmera e fotos",
            "Pra bater a foto no final do treino e escolher tua foto de perfil."
        )
        ItemPermissao(
            "🔔 Notificações",
            "Pra mostrar que o treino tá gravando e te avisar de mensagem e desafio."
        )

        Spacer(Modifier.height(24.dp))
        BotaoPrincipal("Permitir e continuar") {
            val permissoes = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.CAMERA
            )
            if (Build.VERSION.SDK_INT >= 33) {
                permissoes += Manifest.permission.POST_NOTIFICATIONS
                permissoes += Manifest.permission.READ_MEDIA_IMAGES
            }
            pedirPrincipais.launch(permissoes.toTypedArray())
        }

        if (pediuPrincipais) {
            Spacer(Modifier.height(16.dp))
            CartaoInfo {
                Text(
                    "Pra o treino continuar com a tela desligada, o Android pede " +
                        "mais uma permissão: na próxima tela, escolhe " +
                        "\"Permitir o tempo todo\" em Localização.",
                    color = TextoSuave
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 29) {
                            pedirSempre.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Permitir localização o tempo todo") }
            }
            Spacer(Modifier.height(16.dp))
            BotaoPrincipal("Pronto, entrar no aplicativo", aoClicar = aoContinuar)
        } else {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = aoContinuar, modifier = Modifier.fillMaxWidth()) {
                Text("Agora não, decidir depois", color = TextoSuave)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ItemPermissao(titulo: String, texto: String) {
    CartaoInfo {
        Text(titulo, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(4.dp))
        Text(texto, color = TextoSuave)
    }
    Spacer(Modifier.height(12.dp))
}

// ---------------- Entrada / cadastro / Google ----------------

private enum class ModoEntrada { CRIAR, ENTRAR, COMPLETAR_GOOGLE }

@Composable
private fun TelaEntrada(estado: EstadoApp, aoEntrar: (Usuario) -> Unit) {
    val context = LocalContext.current
    var modo by remember { mutableStateOf(ModoEntrada.CRIAR) }
    var perfilGoogle by remember { mutableStateOf<PerfilGoogle?>(null) }

    var nome by remember { mutableStateOf("") }
    var telefone by remember { mutableStateOf("") }
    var usuario by remember { mutableStateOf("") }
    var nascimento by remember { mutableStateOf("") }
    var cidade by remember { mutableStateOf("Portel/PA") }
    var email by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }

    fun usuarioLivre(excetoId: String? = null): Boolean =
        estado.usuarios.none {
            it.usuario.equals(usuario.trim().removePrefix("@"), ignoreCase = true) &&
                it.id != excetoId
        }

    fun validarCadastro(): String? = when {
        nome.isBlank() -> "Preenche teu nome."
        !Regras.usuarioValido(usuario) ->
            "O @usuário precisa ter de 3 a 20 letras/números, sem espaço."
        !usuarioLivre(perfilGoogle?.uid) ->
            "Esse @usuário já existe. Escolhe outro."
        !Regras.telefoneValido(telefone) ->
            "Preenche teu telefone com DDD, ex.: (91) 99999-9999."
        !Regras.dataNascimentoValida(nascimento) ->
            "Preenche tua data de nascimento certinha, ex.: 15/03/2000."
        cidade.isBlank() -> "Preenche tua cidade."
        modo == ModoEntrada.CRIAR && email.isNotBlank() && "@" !in email ->
            "Esse e-mail parece errado."
        modo == ModoEntrada.CRIAR && email.isNotBlank() && senha.length < 6 ->
            "A senha precisa ter pelo menos 6 letras/números."
        else -> null
    }

    Column(
        Modifier.fillMaxSize().background(Fundo)
            .verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Spacer(Modifier.height(20.dp))
        Text("NANO FITNESS", color = VerdeLimao, fontSize = 44.sp, fontWeight = FontWeight.Black)
        Text(estado.configuracoes.mensagemBoasVindas, color = TextoSuave, fontSize = 16.sp)
        Spacer(Modifier.height(22.dp))

        if (modo != ModoEntrada.COMPLETAR_GOOGLE) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = modo == ModoEntrada.CRIAR,
                    onClick = { modo = ModoEntrada.CRIAR; erro = null },
                    label = { Text("Criar conta") }
                )
                FilterChip(
                    selected = modo == ModoEntrada.ENTRAR,
                    onClick = { modo = ModoEntrada.ENTRAR; erro = null },
                    label = { Text("Já tenho conta") }
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        when (modo) {
            ModoEntrada.CRIAR -> {
                if (!estado.configuracoes.cadastroAberto) {
                    Text(
                        "O cadastro de contas novas está fechado por enquanto. " +
                            "Quem já tem conta pode entrar normalmente.",
                        color = Laranja
                    )
                    Spacer(Modifier.height(12.dp))
                }
                Campo(nome, { nome = it }, "Teu nome completo")
                Spacer(Modifier.height(10.dp))
                Campo(
                    telefone, { telefone = Regras.mascaraTelefone(it) },
                    "Telefone com DDD", teclado = KeyboardType.Phone
                )
                Spacer(Modifier.height(10.dp))
                Campo(
                    usuario, { usuario = it.removePrefix("@").trim().lowercase() },
                    "@usuário (ex.: nano)"
                )
                Spacer(Modifier.height(10.dp))
                Campo(
                    nascimento, { nascimento = Regras.mascaraData(it) },
                    "Data de nascimento (DD/MM/AAAA)", teclado = KeyboardType.Number
                )
                Spacer(Modifier.height(10.dp))
                Campo(cidade, { cidade = it }, "Cidade")
                Spacer(Modifier.height(10.dp))
                Campo(email, { email = it.trim() }, "E-mail", teclado = KeyboardType.Email)
                Spacer(Modifier.height(10.dp))
                Campo(senha, { senha = it }, "Senha", senha = true)
            }
            ModoEntrada.ENTRAR -> {
                Campo(usuario, { usuario = it.trim() }, "@usuário ou e-mail")
                Spacer(Modifier.height(10.dp))
                Campo(senha, { senha = it }, "Senha", senha = true)
            }
            ModoEntrada.COMPLETAR_GOOGLE -> {
                Text(
                    "Quase lá! Escolhe teu @usuário e completa teus dados. " +
                        "É esse @ que vai aparecer no feed e no ranking.",
                    color = TextoSuave
                )
                Spacer(Modifier.height(14.dp))
                Campo(nome, { nome = it }, "Teu nome completo")
                Spacer(Modifier.height(10.dp))
                Campo(
                    usuario, { usuario = it.removePrefix("@").trim().lowercase() },
                    "@usuário (tu escolhe, nada de nome aleatório)"
                )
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
                Text("E-mail do Google: $email", color = TextoSuave, fontSize = 13.sp)
            }
        }

        erro?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Laranja, fontWeight = FontWeight.SemiBold)
        }
        aviso?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = TextoSuave, fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))

        BotaoPrincipal(
            when (modo) {
                ModoEntrada.CRIAR -> "Criar conta e entrar"
                ModoEntrada.ENTRAR -> "Entrar"
                ModoEntrada.COMPLETAR_GOOGLE -> "Salvar e entrar"
            }
        ) {
            when (modo) {
                ModoEntrada.CRIAR -> {
                    val problema = validarCadastro()
                    if (problema != null) {
                        erro = problema
                    } else {
                        erro = null
                        val novo = Usuario(
                            nome = nome.trim(),
                            usuario = usuario.trim().removePrefix("@").lowercase(),
                            telefone = telefone.trim(),
                            dataNascimento = nascimento.trim(),
                            cidade = cidade.trim(),
                            email = email.trim(),
                            isAdmin = usuario.trim().equals("nano", ignoreCase = true)
                        )
                        if (email.isNotBlank() && senha.isNotBlank()) {
                            FirebaseSync.cadastrar(context, novo, senha) { _, _ -> }
                        }
                        aoEntrar(novo)
                    }
                }
                ModoEntrada.ENTRAR -> {
                    val chave = usuario.trim().removePrefix("@")
                    val existente = estado.usuarios.firstOrNull {
                        it.usuario.equals(chave, ignoreCase = true) ||
                            (chave.isNotBlank() && it.email.equals(chave, ignoreCase = true))
                    }
                    if (existente == null) {
                        erro = "Conta não encontrada. Confere o @usuário ou cria uma conta."
                    } else {
                        erro = null
                        aoEntrar(existente)
                    }
                }
                ModoEntrada.COMPLETAR_GOOGLE -> {
                    val problema = validarCadastro()
                    val google = perfilGoogle
                    if (problema != null) {
                        erro = problema
                    } else if (google != null) {
                        erro = null
                        val existente = estado.usuarios.firstOrNull { it.id == google.uid }
                        val completo = (existente ?: Usuario(
                            id = google.uid, nome = nome.trim(), usuario = usuario.trim()
                        )).copy(
                            nome = nome.trim(),
                            usuario = usuario.trim().removePrefix("@").lowercase(),
                            telefone = telefone.trim(),
                            dataNascimento = nascimento.trim(),
                            cidade = cidade.trim(),
                            email = email.trim(),
                            fotoUri = google.fotoUri,
                            loginGoogle = true,
                            perfilCompleto = true,
                            isAdmin = existente?.isAdmin
                                ?: usuario.trim().equals("nano", ignoreCase = true)
                        )
                        FirebaseSync.salvarPerfil(context, completo)
                        aoEntrar(completo)
                    }
                }
            }
        }

        if (modo != ModoEntrada.COMPLETAR_GOOGLE) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    erro = null
                    FirebaseSync.entrarComGoogle(
                        context,
                        aoSucesso = { google ->
                            val existente = estado.usuarios.firstOrNull { it.id == google.uid }
                            if (existente != null && existente.perfilCompleto &&
                                existente.telefone.isNotBlank()
                            ) {
                                aoEntrar(existente)
                            } else {
                                perfilGoogle = google
                                nome = google.nome
                                email = google.email
                                usuario = Regras.sugerirUsuario(
                                    google.email.ifBlank { google.nome }
                                )
                                modo = ModoEntrada.COMPLETAR_GOOGLE
                            }
                        },
                        aoErro = { mensagem -> erro = mensagem }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Entrar com conta Google", fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    estado.usuarios.firstOrNull { it.usuario == "nano" }?.let(aoEntrar)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Entrar como Nano (administrador)") }
        } else {
            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = { modo = ModoEntrada.CRIAR; perfilGoogle = null; erro = null },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Voltar", color = TextoSuave) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------- Feed ----------------

@Composable
internal fun TelaFeed(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    val banidos = estado.usuarios.filter { it.banido }.map { it.id }.toSet()
    val treinos = estado.treinos
        .filter { !it.removidoPeloAdmin && it.donoId !in banidos }
        .sortedByDescending { it.criadoEm }
    val anuncio = estado.anuncios.firstOrNull { it.ativo }
    val aCada = estado.configuracoes.anuncioACadaTreinos

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("NANO FITNESS", color = VerdeLimao, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("Treinos de ${eu.cidade} e da turma", color = TextoSuave)
            Spacer(Modifier.height(14.dp))
        }
        items(treinos.size) { indice ->
            CartaoTreino(estado, eu, treinos[indice], atualizar, abrir)
            Spacer(Modifier.height(14.dp))
            // Anúncio discreto no feed, de vez em quando.
            if (anuncio != null && aCada > 0 && (indice + 1) % aCada == 0) {
                CartaoAnuncio(anuncio)
                Spacer(Modifier.height(14.dp))
            }
        }
        if (treinos.isEmpty()) {
            item { Text("Nenhum treino ainda. Seja o primeiro! 💪", color = TextoSuave) }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
internal fun CartaoAnuncio(anuncio: Anuncio) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2410)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().then(
            if (anuncio.link.isNotBlank()) {
                Modifier.clickable {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(anuncio.link))
                        )
                    }
                }
            } else Modifier
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Patrocínio • ${anuncio.cidade}", color = TextoSuave, fontSize = 11.sp)
            Text(anuncio.loja, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(anuncio.texto, color = TextoSuave)
            if (anuncio.imagemUri != null) {
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = anuncio.imagemUri,
                    contentDescription = anuncio.loja,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        }
    }
}

@Composable
internal fun CartaoTreino(
    estado: EstadoApp,
    eu: Usuario,
    treino: Treino,
    atualizar: (EstadoApp) -> Unit,
    abrir: (Destino) -> Unit
) {
    val context = LocalContext.current
    val dono = estado.usuarios.firstOrNull { it.id == treino.donoId }
    val grupo = treino.grupoId?.let { gid -> estado.grupos.firstOrNull { it.id == gid } }
    var mostrarComentarios by remember(treino.id) { mutableStateOf(false) }
    var novoComentario by remember(treino.id) { mutableStateOf("") }
    var denunciando by remember(treino.id) { mutableStateOf(false) }
    val curti = eu.id in treino.curtidasIds
    val sigo = dono != null && dono.id in eu.seguindoIds

    fun salvarTreino(novo: Treino) {
        atualizar(estado.copy(treinos = estado.treinos.map { if (it.id == novo.id) novo else it }))
    }

    if (denunciando) {
        AlertDialog(
            onDismissRequest = { denunciando = false },
            title = { Text("Denunciar treino") },
            text = {
                Column {
                    Text("Por que tu tá denunciando?", color = TextoSuave)
                    Spacer(Modifier.height(10.dp))
                    listOf(
                        "Parece trapaça (foi de carro/moto)",
                        "Foto ou texto impróprio",
                        "Spam ou propaganda",
                        "Outro motivo"
                    ).forEach { motivo ->
                        TextButton(onClick = {
                            val denuncia = Denuncia(
                                treinoId = treino.id,
                                denuncianteId = eu.id,
                                motivo = motivo
                            )
                            atualizar(estado.copy(denuncias = estado.denuncias + denuncia))
                            FirebaseSync.enviarDenuncia(context, denuncia)
                            denunciando = false
                        }) { Text(motivo) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { denunciando = false }) { Text("Cancelar") }
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Cartao),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clickable {
                        if (dono != null) abrir(Destino.PerfilDe(dono.id))
                    }
                ) { Avatar(dono?.nome ?: "?", 44, dono?.fotoUri) }
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier.weight(1f).clickable {
                        if (dono != null) abrir(Destino.PerfilDe(dono.id))
                    }
                ) {
                    Text(dono?.nome ?: "Usuário", fontWeight = FontWeight.Bold)
                    Text(
                        "@${dono?.usuario ?: ""} • ${treino.cidade}" +
                            (grupo?.let { " • ${it.nome}" } ?: ""),
                        color = TextoSuave, fontSize = 12.sp
                    )
                }
                if (dono != null && dono.id != eu.id) {
                    BotaoSeguir(sigo) {
                        val novos = if (sigo) eu.seguindoIds - dono.id else eu.seguindoIds + dono.id
                        atualizar(
                            estado.copy(
                                usuarios = estado.usuarios.map {
                                    if (it.id == eu.id) it.copy(seguindoIds = novos) else it
                                }
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(treino.titulo, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${treino.modalidade.rotulo} • ${Formato.km(treino.distanciaKm)} • " +
                    "${Formato.duracao(treino.duracaoSegundos)} • " +
                    if (treino.modalidade == Modalidade.BIKE) {
                        Formato.kmh(treino.velocidadeMediaKmh)
                    } else {
                        Formato.ritmo(treino.ritmoMinPorKm)
                    },
                color = VerdeLimao, fontWeight = FontWeight.Bold
            )
            if (treino.sinalizadoTrapaca) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "⚠️ Treino fora do ranking: velocidade impossível para ${treino.modalidade.rotulo.lowercase()}.",
                    color = Laranja, fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            if (treino.fotoUri != null) {
                AsyncImage(
                    model = treino.fotoUri,
                    contentDescription = "Foto do treino",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(10.dp))
            }
            MapaRota(treino.rota)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    salvarTreino(
                        treino.copy(
                            curtidasIds = if (curti) treino.curtidasIds - eu.id
                            else treino.curtidasIds + eu.id
                        )
                    )
                }) {
                    Icon(
                        if (curti) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Curtir",
                        tint = if (curti) Laranja else Color.White
                    )
                }
                Text("${treino.curtidasIds.size}")
                Spacer(Modifier.width(12.dp))
                Text(
                    "💬 ${treino.comentarios.size}",
                    modifier = Modifier.clickable { mostrarComentarios = !mostrarComentarios }
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { compartilharTreino(context, dono, treino) }) {
                    Icon(Icons.Filled.Share, contentDescription = "Compartilhar treino")
                }
                if (dono != null && dono.id != eu.id) {
                    IconButton(onClick = { denunciando = true }) {
                        Icon(
                            Icons.Filled.Flag, contentDescription = "Denunciar treino",
                            tint = TextoSuave
                        )
                    }
                }
            }
            if (mostrarComentarios) {
                treino.comentarios.forEach { comentario ->
                    Text(
                        "${comentario.autorNome}: ${comentario.texto}",
                        color = TextoSuave, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = novoComentario,
                        onValueChange = { novoComentario = it },
                        placeholder = { Text("Comentar...") },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (novoComentario.isNotBlank()) {
                            salvarTreino(
                                treino.copy(
                                    comentarios = treino.comentarios + Comentario(
                                        autorId = eu.id, autorNome = eu.nome,
                                        texto = novoComentario.trim()
                                    )
                                )
                            )
                            novoComentario = ""
                        }
                    }) { Icon(Icons.Filled.Send, contentDescription = "Enviar comentário") }
                }
            }
        }
    }
}

/** Compartilha o card do treino (texto + foto) no WhatsApp e onde quiser. */
internal fun compartilharTreino(
    context: android.content.Context,
    dono: Usuario?,
    treino: Treino
) {
    val texto = buildString {
        append("🏃🚴 ${treino.titulo}\n")
        append("${treino.modalidade.rotulo} • ${Formato.km(treino.distanciaKm)} • ")
        append("${Formato.duracao(treino.duracaoSegundos)}\n")
        append("${dono?.nome ?: ""} (@${dono?.usuario ?: ""}) • ${treino.cidade}\n")
        append("No NANO FITNESS 💪")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        val foto = treino.fotoUri
        if (foto != null && (foto.startsWith("content://") || foto.startsWith("file://"))) {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(foto))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
        }
        putExtra(Intent.EXTRA_TEXT, texto)
        putExtra(Intent.EXTRA_SUBJECT, "Meu treino no NANO FITNESS")
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Compartilhar treino"))
    }
}
