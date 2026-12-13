package com.nanofitness.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.nanofitness.data.EstadoApp
import com.nanofitness.data.FirebaseSync
import com.nanofitness.location.TrackingService
import com.nanofitness.location.TrackingState
import com.nanofitness.model.Modalidade
import com.nanofitness.model.PontoRota
import com.nanofitness.model.Treino
import com.nanofitness.model.Usuario
import com.nanofitness.util.AntiTrapaca
import com.nanofitness.util.Formato
import com.nanofitness.util.Geo
import com.nanofitness.util.Regras
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.delay

// ---------------- Registrar treino ----------------

@Composable
internal fun TelaRegistrar(
    estado: EstadoApp,
    eu: Usuario,
    atualizar: (EstadoApp) -> Unit,
    aoPublicar: () -> Unit
) {
    val context = LocalContext.current
    var modalidade by remember { mutableStateOf(Modalidade.BIKE) }
    var rodando by remember { mutableStateOf(false) }
    var pausado by remember { mutableStateOf(false) }
    var segundos by remember { mutableLongStateOf(0L) }
    var finalizando by remember { mutableStateOf(false) }
    var titulo by remember { mutableStateOf("") }
    var kmManual by remember { mutableStateOf("") }
    var fotoUri by remember { mutableStateOf<String?>(null) }
    var grupoId by remember { mutableStateOf<String?>(null) }
    val pontos by TrackingState.pontos.collectAsState()
    val distanciaGps = Geo.distanciaTotalKm(pontos)
    val meusGrupos = estado.grupos.filter { eu.id in it.membrosIds }

    val pedirPermissao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            resultado[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            TrackingService.iniciar(context)
        }
    }
    val escolherFoto = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> fotoUri = uri?.toString() }
    val tirarFoto = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            runCatching {
                val arquivo = File(context.cacheDir, "treino_${System.currentTimeMillis()}.jpg")
                FileOutputStream(arquivo).use { saida ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, saida)
                }
                fotoUri = arquivo.toURI().toString()
            }
        }
    }
    val pedirCamera = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permitido -> if (permitido) tirarFoto.launch(null) }

    LaunchedEffect(rodando, pausado) {
        while (rodando && !pausado) {
            delay(1000)
            segundos++
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Registrar treino", fontSize = 26.sp, fontWeight = FontWeight.Black)
        Text(
            "Aperta começar e treina. Pode guardar o celular no bolso, " +
                "usar outra coisa e desligar a tela: continua marcando.",
            color = TextoSuave
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Modalidade.entries.forEach { opcao ->
                FilterChip(
                    selected = modalidade == opcao,
                    onClick = { if (!rodando) modalidade = opcao },
                    label = { Text(opcao.rotulo) }
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        MapaRota(pontos)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Distância", color = TextoSuave, fontSize = 12.sp)
                Text(
                    Formato.km(distanciaGps), fontSize = 26.sp,
                    fontWeight = FontWeight.Black, color = VerdeLimao
                )
            }
            Column {
                Text("Tempo", color = TextoSuave, fontSize = 12.sp)
                Text(Formato.duracao(segundos), fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
            Column {
                Text(
                    if (modalidade == Modalidade.BIKE) "Velocidade" else "Ritmo",
                    color = TextoSuave, fontSize = 12.sp
                )
                Text(
                    if (modalidade == Modalidade.BIKE) {
                        Formato.kmh(if (segundos > 0) distanciaGps / (segundos / 3600.0) else 0.0)
                    } else {
                        Formato.ritmo(
                            if (distanciaGps > 0) (segundos / 60.0) / distanciaGps else 0.0
                        )
                    },
                    fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        if (!rodando && !finalizando) {
            Button(
                onClick = {
                    TrackingState.limpar()
                    segundos = 0
                    rodando = true
                    pausado = false
                    val temPermissao = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (temPermissao) {
                        TrackingService.iniciar(context)
                    } else {
                        pedirPermissao.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VerdeLimao, contentColor = Color(0xFF10240B)
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Começar treino", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }

        if (rodando) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        pausado = !pausado
                        if (pausado) TrackingService.parar(context)
                        else TrackingService.iniciar(context)
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(if (pausado) "Continuar" else "Pausar") }
                Button(
                    onClick = {
                        rodando = false
                        pausado = false
                        TrackingService.parar(context)
                        finalizando = true
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Laranja, contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Terminar", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (pausado) "Treino pausado." else "Gravando teu treino... boa estrada! 💪",
                color = TextoSuave
            )
            TextButton(onClick = {
                val base = pontos.lastOrNull()
                val agora = System.currentTimeMillis()
                TrackingState.adicionar(
                    if (base == null) PontoRota(-1.9350, -50.8150, agora - 60_000)
                    else PontoRota(base.latitude + 0.002, base.longitude + 0.0012, agora)
                )
            }) { Text("Adicionar ponto de teste (só para experimentar)", color = TextoSuave) }
        }

        if (finalizando) {
            Text("Treino terminado! 🎉", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Campo(
                titulo, { titulo = it }, "Título do treino"
            )
            if (distanciaGps < 0.05) {
                Spacer(Modifier.height(10.dp))
                Campo(
                    kmManual, { kmManual = it },
                    "Quantos km tu fez?", teclado = KeyboardType.Decimal
                )
            }
            if (meusGrupos.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Postar também no grupo:", color = TextoSuave, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = grupoId == null,
                        onClick = { grupoId = null },
                        label = { Text("Nenhum") }
                    )
                    meusGrupos.take(2).forEach { grupo ->
                        FilterChip(
                            selected = grupoId == grupo.id,
                            onClick = { grupoId = grupo.id },
                            label = { Text(grupo.nome) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val temCamera = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (temCamera) tirarFoto.launch(null)
                        else pedirCamera.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tirar foto 📸")
                }
                OutlinedButton(
                    onClick = { escolherFoto.launch("image/*") },
                    modifier = Modifier.weight(1f)
                ) { Text("Escolher foto") }
            }
            fotoUri?.let {
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = it, contentDescription = "Foto do treino",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
            Spacer(Modifier.height(14.dp))
            BotaoPrincipal("Postar no feed") {
                val distancia = if (distanciaGps >= 0.05) distanciaGps
                else kmManual.replace(',', '.').toDoubleOrNull() ?: 0.0
                val avaliacao = AntiTrapaca.avaliar(modalidade, pontos, distancia, segundos)
                val treino = Treino(
                    donoId = eu.id,
                    modalidade = modalidade,
                    titulo = titulo.ifBlank { "${modalidade.rotulo} em ${eu.cidade}" },
                    distanciaKm = distancia,
                    duracaoSegundos = segundos,
                    rota = pontos,
                    fotoUri = fotoUri,
                    cidade = eu.cidade,
                    grupoId = grupoId,
                    sinalizadoTrapaca = avaliacao.suspeito,
                    motivoSinalizacao = avaliacao.motivo,
                    sincronizado = false
                )
                val comTreino = estado.copy(treinos = estado.treinos + treino)
                atualizar(comTreino)
                FirebaseSync.enviarTreino(context, treino) { sucesso ->
                    if (sucesso) {
                        atualizar(
                            comTreino.copy(
                                treinos = comTreino.treinos.map {
                                    if (it.id == treino.id) it.copy(sincronizado = true) else it
                                }
                            )
                        )
                    }
                }
                finalizando = false
                titulo = ""
                kmManual = ""
                fotoUri = null
                grupoId = null
                segundos = 0
                TrackingState.limpar()
                aoPublicar()
            }
            TextButton(onClick = {
                finalizando = false
                segundos = 0
                TrackingState.limpar()
            }) { Text("Descartar treino", color = Laranja) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------- Ranking municipal + global ----------------

@Composable
internal fun TelaRanking(
    estado: EstadoApp,
    eu: Usuario,
    abrir: (Destino) -> Unit
) {
    var global by remember { mutableStateOf(false) }
    val config = estado.configRanking
    val ranking = Regras.ranking(
        estado,
        cidade = if (global) null else eu.cidade
    )

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("Ranking da semana 🏆", fontSize = 26.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !global,
                    onClick = { global = false },
                    label = { Text("Municipal • ${eu.cidade}") }
                )
                FilterChip(
                    selected = global,
                    onClick = { global = true },
                    label = { Text("Global • Brasil") }
                )
            }
            Spacer(Modifier.height(14.dp))

            if (config.ativo && estado.configuracoes.rankingAtivo) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1D08)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp)) {
                        if (config.bannerImagemUri != null) {
                            AsyncImage(
                                model = config.bannerImagemUri,
                                contentDescription = "Banner do incentivo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(150.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            config.bannerTexto, color = TextoSuave, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Incentivo (${config.tipoIncentivo.rotulo.lowercase()})",
                            color = TextoSuave, fontSize = 12.sp
                        )
                        Text(
                            config.premio, color = Laranja, fontSize = 30.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Patrocínio: ${config.patrocinador}",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(config.descricao, color = TextoSuave)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (ranking.isEmpty()) {
            item {
                Text(
                    "Ninguém pontuou ainda nesta semana. Bora treinar! 💪",
                    color = TextoSuave
                )
            }
        }
        items(ranking.size) { indice ->
            val (usuario, km) = ranking[indice]
            val primeiro = indice == 0
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (primeiro) Color(0xFF24350F) else Cartao
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    .clickable { abrir(Destino.PerfilDe(usuario.id)) }
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when (indice) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> "${indice + 1}º"
                        },
                        fontSize = 22.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.width(46.dp)
                    )
                    Avatar(usuario.nome, 44, usuario.fotoUri)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            usuario.nome + if (primeiro) "  •  VENCEDOR" else "",
                            fontWeight = FontWeight.Bold,
                            color = if (primeiro) VerdeLimao else Color.White
                        )
                        Text(
                            "@${usuario.usuario} • ${usuario.cidade}",
                            color = TextoSuave, fontSize = 12.sp
                        )
                    }
                    Text(Formato.km(km), fontWeight = FontWeight.Black, fontSize = 17.sp)
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}
