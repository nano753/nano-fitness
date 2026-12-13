package com.nanofitness.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nanofitness.model.PontoRota
import com.nanofitness.model.Usuario

val VerdeLimao = Color(0xFFB6F09C)
val Laranja = Color(0xFFFF7A1A)
val Fundo = Color(0xFF0B0F0C)
val Cartao = Color(0xFF161D17)
val TextoSuave = Color(0xFF9DB2A0)

@Composable
fun NanoFitnessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = VerdeLimao,
            secondary = Laranja,
            background = Fundo,
            surface = Cartao,
            onBackground = Color.White,
            onSurface = Color.White,
            onPrimary = Color(0xFF10240B)
        ),
        content = content
    )
}

@Composable
fun Avatar(nome: String, tamanho: Int = 44, fotoUri: String? = null) {
    if (fotoUri != null) {
        AsyncImage(
            model = fotoUri,
            contentDescription = "Foto de $nome",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(tamanho.dp).clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(tamanho.dp)
                .clip(CircleShape)
                .background(Laranja),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = nome.trim().firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (tamanho / 2).sp
            )
        }
    }
}

/** Linha de pessoa (foto, nome, @) usada em listas de seguidores, mensagens etc. */
@Composable
fun LinhaUsuario(
    usuario: Usuario,
    detalhe: String? = null,
    aoClicar: (() -> Unit)? = null,
    acao: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (aoClicar != null) Modifier.clickable { aoClicar() } else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(usuario.nome, 44, usuario.fotoUri)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                usuario.nome + if (usuario.isAdmin) " ✓" else "",
                fontWeight = FontWeight.Bold
            )
            Text(
                detalhe ?: "@${usuario.usuario} • ${usuario.cidade}",
                color = TextoSuave, fontSize = 12.sp
            )
            if (usuario.banido) {
                Text("Conta banida", color = Laranja, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        acao?.invoke()
    }
}

@Composable
fun Campo(
    valor: String,
    aoMudar: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    teclado: KeyboardType = KeyboardType.Text,
    senha: Boolean = false,
    linhas: Int = 1
) {
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        label = { Text(rotulo) },
        modifier = modifier,
        singleLine = linhas == 1,
        minLines = linhas,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        visualTransformation = if (senha) PasswordVisualTransformation() else VisualTransformation.None
    )
}

@Composable
fun BotaoPrincipal(texto: String, habilitado: Boolean = true, aoClicar: () -> Unit) {
    Button(
        onClick = aoClicar,
        enabled = habilitado,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = VerdeLimao, contentColor = Color(0xFF10240B)
        )
    ) { Text(texto, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
fun TituloSecao(texto: String) {
    Spacer(Modifier.height(22.dp))
    Text(texto, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
}

@Composable
fun CartaoInfo(cor: Color = Cartao, conteudo: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = cor),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) { conteudo() }
    }
}

@Composable
fun NumeroResumo(valor: String, rotulo: String, destaque: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            valor, fontSize = 20.sp, fontWeight = FontWeight.Black,
            color = if (destaque) VerdeLimao else Color.White
        )
        Text(rotulo, color = TextoSuave, fontSize = 11.sp)
    }
}

@Composable
fun LinhaNumeros(itens: List<Triple<String, String, Boolean>>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        itens.forEach { (valor, rotulo, destaque) -> NumeroResumo(valor, rotulo, destaque) }
    }
}

@Composable
fun BotaoSeguir(
    sigo: Boolean,
    aoClicar: () -> Unit
) {
    if (sigo) {
        OutlinedButton(onClick = aoClicar) { Text("Seguindo") }
    } else {
        Button(
            onClick = aoClicar,
            colors = ButtonDefaults.buttonColors(
                containerColor = VerdeLimao, contentColor = Color(0xFF10240B)
            )
        ) { Text("Seguir", fontWeight = FontWeight.Bold) }
    }
}

/** Desenho simples do percurso. */
@Composable
fun MapaRota(rota: List<PontoRota>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF101A12)),
        contentAlignment = Alignment.Center
    ) {
        if (rota.size < 2) {
            Text("Seu percurso aparece aqui 📍", color = TextoSuave, fontSize = 13.sp)
        } else {
            Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                val minLat = rota.minOf { it.latitude }
                val maxLat = rota.maxOf { it.latitude }
                val minLon = rota.minOf { it.longitude }
                val maxLon = rota.maxOf { it.longitude }
                val margem = 28f
                fun ponto(p: PontoRota): Offset {
                    val x = if (maxLon == minLon) size.width / 2
                    else margem + ((p.longitude - minLon) / (maxLon - minLon)).toFloat() * (size.width - margem * 2)
                    val y = if (maxLat == minLat) size.height / 2
                    else size.height - margem - ((p.latitude - minLat) / (maxLat - minLat)).toFloat() * (size.height - margem * 2)
                    return Offset(x, y)
                }
                val caminho = Path()
                rota.forEachIndexed { i, p ->
                    val o = ponto(p)
                    if (i == 0) caminho.moveTo(o.x, o.y) else caminho.lineTo(o.x, o.y)
                }
                drawPath(caminho, color = VerdeLimao, style = Stroke(width = 7f, cap = StrokeCap.Round))
                drawCircle(Laranja, radius = 11f, center = ponto(rota.first()))
                drawCircle(Color.White, radius = 11f, center = ponto(rota.last()))
                drawCircle(VerdeLimao, radius = 7f, center = ponto(rota.last()))
            }
        }
    }
}
