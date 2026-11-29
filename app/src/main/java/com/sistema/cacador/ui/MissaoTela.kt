package com.sistema.cacador.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.Biblioteca
import com.sistema.cacador.data.Jogo
import com.sistema.cacador.data.Unidade
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun MissaoTela(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val plano = e.plano ?: return
    val concluida = e.ultimaMissao == LocalDate.now().toString()

    var restante by remember { mutableStateOf(Duration.ZERO) }
    LaunchedEffect(Unit) {
        while (true) {
            val agora = LocalDateTime.now()
            restante = Duration.between(agora, agora.toLocalDate().plusDays(1).atStartOfDay())
            delay(1000)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Cabecalho("Sistema · Notificação")
        Janela(borda = Cores.linhaForte) {
            Text("MISSÃO DIÁRIA", color = Cores.destaque, fontSize = 18.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally))
            Text("Preparação para se tornar forte", color = Cores.apagado, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally))
            HorizontalDivider(color = Cores.linha)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Rotulo("Tempo restante")
                val seg = restante.seconds
                Text("%02d:%02d:%02d".format(seg / 3600, (seg % 3600) / 60, seg % 60),
                    style = Numero, color = if (restante.toHours() < 3 && !concluida) Cores.laranja else Cores.texto)
            }
        }

        plano.missao.forEachIndexed { i, item ->
            val ex = Biblioteca.resolver(item)
            val alvo = Jogo.alvoMissao(item, e.nivel)
            val feito = concluida || i in e.missaoFeitos
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .border(1.dp, if (feito) Cores.destaque else Cores.linha)
                    .clickable(enabled = !concluida, role = Role.Checkbox) { vm.marcarMissao(i) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Checkbox(checked = feito, onCheckedChange = null)
                Column(Modifier.weight(1f)) {
                    Text(ex.nome, fontWeight = FontWeight.SemiBold, color = Cores.texto)
                    Text(if (ex.unidade == Unidade.MIN) "Energia · cardio" else "Força · pode dividir em séries", color = Cores.apagado, fontSize = 12.sp)
                }
                Text("$alvo ${ex.unidade.sufixo}", style = Numero, fontSize = 16.sp, color = if (feito) Cores.apagado else Cores.texto)
                BotaoTutorial(item, ex.nome, ex.dica)
            }
        }

        val feitos = if (concluida) plano.missao.size else e.missaoFeitos.size
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Rotulo("Progresso")
            Text("$feitos / ${plano.missao.size}", color = Cores.texto, fontSize = 12.sp)
        }
        Barra(feitos.toFloat() / plano.missao.size)

        Janela("Recompensa") {
            Text("+${100 + 10 * minOf(e.sequencia + 1, 10)} XP · Força +1 · Energia +1", color = Cores.texto, fontWeight = FontWeight.SemiBold)
            Text("Cada dia seguido aumenta o bônus, até +100 XP. Se a missão não for feita, você só perde a sequência.",
                color = Cores.apagado, fontSize = 12.sp)
            if (concluida) Text("[MISSÃO CONCLUÍDA · RECOMPENSA RECEBIDA]", color = Cores.destaque, fontWeight = FontWeight.Bold)
        }
        Text("Jin-Woo faz 100 de cada e corre 10 km. O Sistema começa no seu nível e aumenta os números conforme você sobe de nível.",
            color = Cores.apagado, fontSize = 12.sp)
    }
}
