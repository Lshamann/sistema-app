package com.sistema.cacador.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sistema.cacador.AppViewModel

/** Janela do Sistema que aparece no level up e na promoção de rank. */
@Composable
fun EventoDialogo(vm: AppViewModel) {
    val ev by vm.evento.collectAsState()
    val evento = ev ?: return
    val haptico = LocalHapticFeedback.current
    var mostrar by remember(evento) { mutableStateOf(false) }
    LaunchedEffect(evento) {
        haptico.performHapticFeedback(HapticFeedbackType.LongPress)
        mostrar = true
    }
    val escala by animateFloatAsState(if (mostrar) 1f else 0.6f, spring(dampingRatio = 0.55f, stiffness = 300f), label = "escala")
    val alfa by animateFloatAsState(if (mostrar) 1f else 0f, tween(300), label = "alfa")
    val brilho by rememberInfiniteTransition(label = "brilho").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "brilhoBorda"
    )

    Dialog(onDismissRequest = { vm.fecharEvento() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xCC05080F))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.fecharEvento() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .padding(24.dp)
                    .graphicsLayer { scaleX = escala; scaleY = escala; alpha = alfa }
                    .border(2.dp, Cores.destaque.copy(alpha = brilho))
                    .background(Cores.painel)
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Cabecalho("Sistema · Notificação")
                Text(evento.titulo, color = Cores.destaque, fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, textAlign = TextAlign.Center)
                Text(evento.linha, style = Numero, fontSize = 20.sp, color = Cores.texto)
                Text(evento.detalhe, color = Cores.apagado, fontSize = 14.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text("Toque para continuar", color = Cores.apagado, fontSize = 12.sp)
            }
        }
    }
}
