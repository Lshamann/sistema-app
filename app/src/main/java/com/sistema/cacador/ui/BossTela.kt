package com.sistema.cacador.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.Jogo
import java.time.YearMonth

@Composable
fun BossTela(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val mes = YearMonth.now().toString()
    val vencidoNoMes = e.bosses.any { it.mes == mes && it.vitoria }
    var flex by remember { mutableStateOf("") }
    var agach by remember { mutableStateOf("") }
    var prancha by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Cabecalho("Boss do mês")
        Janela(borda = if (Jogo.promocaoPendente(e)) Cores.laranja else Cores.linhaForte) {
            if (Jogo.promocaoPendente(e)) {
                Rotulo("Teste de promoção", Cores.laranja)
                Text("Vença para subir para o Rank ${Jogo.proximoRank(e)}.", color = Cores.texto, fontWeight = FontWeight.SemiBold)
            } else {
                Rotulo("Teste de evolução", Cores.destaque)
            }
            Text("Uma vez por mês, faça o máximo que conseguir em cada teste. Superar qualquer recorde vence o boss.",
                color = Cores.apagado, fontSize = 13.sp)
            if (vencidoNoMes) Text("[BOSS DESTE MÊS JÁ DERROTADO] Você ainda pode registrar novas marcas.", color = Cores.destaque, fontSize = 13.sp)
        }

        val melhorF = e.bosses.maxOfOrNull { it.flexoes }
        val melhorA = e.bosses.maxOfOrNull { it.agachamentos }
        val melhorP = e.bosses.maxOfOrNull { it.pranchaSeg }
        Janela("Testes") {
            Teste("Flexões seguidas (máximo)", flex, { flex = it.filter(Char::isDigit) }, melhorF?.let { "Recorde: $it" })
            Teste("Agachamentos em 1 minuto", agach, { agach = it.filter(Char::isDigit) }, melhorA?.let { "Recorde: $it" })
            Teste("Prancha (segundos)", prancha, { prancha = it.filter(Char::isDigit) }, melhorP?.let { "Recorde: $it s" })
        }
        BotaoSistema("Enfrentar o boss", Modifier.fillMaxWidth(), ativo = flex.isNotBlank() || agach.isNotBlank() || prancha.isNotBlank()) {
            vm.enfrentarBoss(flex.toIntOrNull() ?: 0, agach.toIntOrNull() ?: 0, prancha.toIntOrNull() ?: 0)
            flex = ""; agach = ""; prancha = ""
        }
        e.mensagens.firstOrNull { it.texto.startsWith("[BOSS") || it.texto.startsWith("[PROMOÇÃO]") }?.let {
            Text(it.texto, color = Cores.destaque, fontSize = 13.sp)
        }

        if (e.bosses.isNotEmpty()) {
            Janela("Histórico") {
                e.bosses.takeLast(6).reversed().forEach { b ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(b.mes, color = Cores.apagado, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text("${b.flexoes} flex · ${b.agachamentos} agach · ${b.pranchaSeg} s", color = Cores.texto, fontSize = 12.sp)
                        Text(if (b.vitoria) "  ✓" else "", color = Cores.verde, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Teste(rotulo: String, valor: String, mudar: (String) -> Unit, recorde: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = valor, onValueChange = mudar, label = { Text(rotulo) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()
        )
        if (recorde != null) Text(recorde, color = Cores.apagado, fontSize = 12.sp)
    }
}
