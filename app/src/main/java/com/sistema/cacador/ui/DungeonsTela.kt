package com.sistema.cacador.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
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
import com.sistema.cacador.data.Treino
import com.sistema.cacador.data.Unidade
import kotlinx.coroutines.delay

@Composable
fun DungeonsTela(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val plano = e.plano ?: return
    val ativo = plano.treinos.firstOrNull { it.id == e.treinoAtivo }
    if (ativo != null) DungeonAtiva(vm, ativo, e.treinoFeitos, e.treinoInicio) else ListaDungeons(vm, plano.treinos)
}

@Composable
private fun ListaDungeons(vm: AppViewModel, treinos: List<Treino>) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Cabecalho("Dungeons") }
        item { PlanoCartao(vm) }
        item {
            Text("Limpar uma dungeon dá mais XP que a missão diária e, com o Health Connect conectado, o treino aparece também no Samsung Health ou Google Fit.",
                color = Cores.apagado, fontSize = 13.sp)
        }
        items(treinos) { t ->
            Janela {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(44.dp).border(2.dp, Cores.destaque), contentAlignment = Alignment.Center) {
                        Text(t.rank, style = Numero, fontSize = 20.sp, color = Cores.texto)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(t.nome, fontWeight = FontWeight.Bold, color = Cores.texto, fontSize = 16.sp)
                        Text(listOfNotNull(t.dia, t.foco.ifBlank { null }, "${t.itens.size} exercícios").joinToString(" · "), color = Cores.apagado, fontSize = 12.sp)
                    }
                }
                Text(t.itens.joinToString(" · ") { Biblioteca.resolver(it).nome }, color = Cores.apagado, fontSize = 12.sp)
                t.notas?.let { Text(it, color = Cores.texto, fontSize = 12.sp) }
                BotaoSistema("Entrar", Modifier.fillMaxWidth()) { vm.entrarDungeon(t.id) }
            }
        }
    }
}

@Composable
private fun DungeonAtiva(vm: AppViewModel, t: Treino, feitos: Set<Int>, inicio: Long) {
    var segundos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(inicio) {
        while (true) { segundos = (System.currentTimeMillis() - inicio) / 1000; delay(1000) }
    }
    var confirmarSaida by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Janela(borda = Cores.linhaForte) {
                Rotulo("Dungeon Rank ${t.rank} · em andamento", Cores.destaque)
                Text(t.nome, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Cores.texto)
                t.notas?.let { Text(it, color = Cores.apagado, fontSize = 13.sp) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${feitos.size} / ${t.itens.size} concluídos", color = Cores.apagado)
                    Text("%02d:%02d".format(segundos / 60, segundos % 60), style = Numero, color = Cores.texto)
                }
                Barra(feitos.size.toFloat() / t.itens.size)
            }
        }
        itemsIndexed(t.itens) { i, item ->
            val ex = Biblioteca.resolver(item)
            val feito = i in feitos
            Row(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (feito) Cores.destaque else Cores.linha)
                    .clickable(role = Role.Checkbox) { vm.marcarDungeon(i) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Checkbox(checked = feito, onCheckedChange = null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(ex.nome, fontWeight = FontWeight.SemiBold, color = Cores.texto)
                    Text(ex.musculos.entries.sortedByDescending { it.value }.take(3).joinToString(" · ") { it.key }, color = Cores.apagado, fontSize = 12.sp)
                    val extras = listOfNotNull(item.carga, item.descansoSeg?.let { "descanso ${it}s" })
                    if (extras.isNotEmpty()) Text(extras.joinToString(" · "), color = Cores.laranja, fontSize = 12.sp)
                    if (ex.dica.isNotBlank()) Text(ex.dica, color = Cores.apagado, fontSize = 12.sp)
                }
                Text(
                    if (ex.unidade == Unidade.MIN) "${item.alvo} min" else "${item.series} × ${item.alvo} ${ex.unidade.sufixo}",
                    style = Numero, color = if (feito) Cores.apagado else Cores.texto
                )
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            BotaoSistema("Concluir dungeon", Modifier.fillMaxWidth(), ativo = feitos.isNotEmpty()) { vm.concluirDungeon() }
            Spacer(Modifier.height(8.dp))
            if (!confirmarSaida) {
                BotaoSistema("Sair sem concluir", Modifier.fillMaxWidth(), primario = false) { confirmarSaida = true }
            } else {
                Text("Sair agora descarta o progresso desta dungeon.", color = Cores.laranja, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotaoSistema("Descartar", Modifier.weight(1f), primario = false) { vm.abandonarDungeon() }
                    BotaoSistema("Continuar", Modifier.weight(1f)) { confirmarSaida = false }
                }
            }
        }
    }
}
