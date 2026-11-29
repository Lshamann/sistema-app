package com.sistema.cacador.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Cores {
    val fundo = Color(0xFF0B0F1A)
    val painel = Color(0xFF0F1626)
    val linha = Color(0xFF1E2A44)
    val linhaForte = Color(0xFF2B4F7A)
    val texto = Color(0xFFE6EDF7)
    val apagado = Color(0xFF9AA8BF)
    val destaque = Color(0xFF4FC3F7)
    val laranja = Color(0xFFF5A524)
    val verde = Color(0xFF7DD3A8)
    val roxo = Color(0xFFC4B5FD)
    val vermelho = Color(0xFFF08A7E)
    val trilho = Color(0xFF1A2438)
}

private val esquema = darkColorScheme(
    primary = Cores.destaque,
    onPrimary = Cores.fundo,
    secondary = Cores.laranja,
    background = Cores.fundo,
    onBackground = Cores.texto,
    surface = Cores.painel,
    onSurface = Cores.texto,
    surfaceVariant = Cores.linha,
    onSurfaceVariant = Cores.apagado,
    outline = Cores.linhaForte,
    error = Cores.vermelho
)

@Composable
fun SistemaTema(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = conteudo)
}

val Numero = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)

/** Rótulo em caixa alta com espaçamento, como os textos da janela do Sistema. */
@Composable
fun Rotulo(texto: String, cor: Color = Cores.apagado, modifier: Modifier = Modifier) {
    Text(texto.uppercase(), color = cor, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

/** Painel com borda fina: a "janela do Sistema". */
@Composable
fun Janela(
    titulo: String? = null,
    modifier: Modifier = Modifier,
    borda: Color = Cores.linha,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .border(1.dp, borda)
            .background(Cores.painel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (titulo != null) Rotulo(titulo)
        conteudo()
    }
}

@Composable
fun Barra(progresso: Float, cor: Color = Cores.destaque, altura: Int = 6) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(altura.dp)
            .background(Cores.trilho)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progresso.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(cor)
        )
    }
}

@Composable
fun Cabecalho(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Cores.destaque))
        Rotulo(texto)
    }
}

@Composable
fun BotaoSistema(texto: String, modifier: Modifier = Modifier, ativo: Boolean = true, primario: Boolean = true, onClick: () -> Unit) {
    if (primario) {
        Button(
            onClick = onClick, enabled = ativo, modifier = modifier.heightIn(min = 48.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cores.destaque, contentColor = Cores.fundo)
        ) { Text(texto.uppercase(), letterSpacing = 2.sp, fontWeight = FontWeight.Bold) }
    } else {
        OutlinedButton(
            onClick = onClick, enabled = ativo, modifier = modifier.heightIn(min = 48.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Cores.linhaForte)
        ) { Text(texto.uppercase(), letterSpacing = 2.sp, color = Cores.texto) }
    }
}

fun corCarga(p: Int): Color = when {
    p < 25 -> Color(0xFF8FB8DE)
    p < 60 -> Color(0xFF4FA3EE)
    else -> Cores.laranja
}
