package com.sistema.cacador.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.data.ItemTreino
import com.sistema.cacador.data.Tutorial
import com.sistema.cacador.data.Tutoriais
import kotlinx.coroutines.delay

/** Botão "como fazer". Só aparece se existir tutorial para o exercício. */
@Composable
fun BotaoTutorial(item: ItemTreino, nome: String, dicaDoPlano: String) {
    val contexto = LocalContext.current
    val tutorial = remember(item) { Tutoriais.para(contexto, item) }
    var aberto by remember { mutableStateOf(false) }
    if (tutorial == null && dicaDoPlano.isBlank()) return
    IconButton(onClick = { aberto = true }) {
        Icon(Icons.Filled.Info, contentDescription = "Como fazer: $nome", tint = Cores.destaque)
    }
    if (aberto) TutorialDialogo(tutorial, nome, dicaDoPlano) { aberto = false }
}

@Composable
fun TutorialDialogo(tutorial: Tutorial?, nome: String, dicaDoPlano: String, fechar: () -> Unit) {
    val contexto = LocalContext.current
    val quadros: List<ImageBitmap> = remember(tutorial) {
        tutorial?.imagens?.mapNotNull { arquivo ->
            runCatching {
                contexto.assets.open("tutoriais/$arquivo").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        } ?: emptyList()
    }
    var quadro by remember { mutableIntStateOf(0) }
    LaunchedEffect(quadros.size) {
        while (quadros.size > 1) {
            delay(900)
            quadro = (quadro + 1) % quadros.size
        }
    }

    AlertDialog(
        onDismissRequest = fechar,
        containerColor = Cores.painel,
        title = { Text(tutorial?.nome ?: nome, color = Cores.texto, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (quadros.isNotEmpty()) {
                    Crossfade(targetState = quadro, animationSpec = tween(250), label = "quadro") { q ->
                        Image(
                            bitmap = quadros[q % quadros.size],
                            contentDescription = "Execução de ${tutorial?.nome ?: nome}, posição ${q + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1.5f)
                        )
                    }
                }
                tutorial?.passos?.forEachIndexed { i, passo ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${i + 1}.", color = Cores.destaque, fontWeight = FontWeight.Bold)
                        Text(passo, color = Cores.texto, fontSize = 14.sp)
                    }
                }
                tutorial?.atencao?.takeIf { it.isNotBlank() }?.let { Text(it, color = Cores.laranja, fontSize = 13.sp) }
                if (dicaDoPlano.isNotBlank() && dicaDoPlano != tutorial?.atencao) {
                    Text("Dica do plano: $dicaDoPlano", color = Cores.apagado, fontSize = 13.sp)
                }
                if (quadros.isNotEmpty()) Text("Imagens: Free Exercise DB (domínio público)", color = Cores.apagado, fontSize = 11.sp)
            }
        },
        confirmButton = { TextButton(onClick = fechar) { Text("Entendi") } }
    )
}
