package com.sistema.cacador.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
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
import com.sistema.cacador.data.ItemTreino
import com.sistema.cacador.data.SerieFeita
import com.sistema.cacador.data.Tipo
import com.sistema.cacador.data.Treino
import com.sistema.cacador.data.Unidade
import kotlinx.coroutines.delay

@Composable
fun DungeonsTela(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val plano = e.plano ?: return
    val ativo = plano.treinos.firstOrNull { it.id == e.treinoAtivo }
    if (ativo != null) DungeonAtiva(vm, ativo, e.treinoSeries, e.treinoInicio) else ListaDungeons(vm, plano.treinos)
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
private fun DungeonAtiva(vm: AppViewModel, t: Treino, series: Map<Int, List<SerieFeita>>, inicio: Long) {
    var segundos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(inicio) {
        while (true) { segundos = (System.currentTimeMillis() - inicio) / 1000; delay(1000) }
    }
    var confirmarSaida by remember { mutableStateOf(false) }

    // descanso entre séries
    var descansoFim by rememberSaveable { mutableLongStateOf(0L) }
    var descansoTotal by rememberSaveable { mutableIntStateOf(0) }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var avisar by remember { mutableStateOf(false) }
    val haptico = LocalHapticFeedback.current
    LaunchedEffect(descansoFim) {
        while (descansoFim > System.currentTimeMillis()) { agora = System.currentTimeMillis(); delay(250) }
        agora = System.currentTimeMillis()
        if (avisar && descansoFim > 0) { haptico.performHapticFeedback(HapticFeedbackType.LongPress); avisar = false }
    }
    val restante = ((descansoFim - agora + 999) / 1000).coerceAtLeast(0)

    // tela acesa durante a dungeon
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val totalSeries = t.itens.sumOf { it.series }
    val seriesFeitas = t.itens.indices.sumOf { minOf(series[it]?.size ?: 0, t.itens[it].series) }

    Column(Modifier.fillMaxSize()) {
        if (restante > 0) {
            Column(
                Modifier.fillMaxWidth().background(Cores.painel).border(1.dp, Cores.destaque).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Rotulo("Descanso", Cores.destaque, Modifier.weight(1f))
                    Text("%d:%02d".format(restante / 60, restante % 60), style = Numero, fontSize = 28.sp, color = Cores.texto)
                }
                Barra(if (descansoTotal > 0) restante.toFloat() / descansoTotal else 0f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { descansoFim += 15_000; descansoTotal += 15 }) { Text("+15 s") }
                    TextButton(onClick = { avisar = false; descansoFim = 0 }) { Text("Pular descanso") }
                }
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Janela(borda = Cores.linhaForte) {
                    Rotulo("Dungeon Rank ${t.rank} · em andamento", Cores.destaque)
                    Text(t.nome, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Cores.texto)
                    t.notas?.let { Text(it, color = Cores.apagado, fontSize = 13.sp) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$seriesFeitas / $totalSeries séries", color = Cores.apagado)
                        Text("%02d:%02d".format(segundos / 60, segundos % 60), style = Numero, color = Cores.texto)
                    }
                    Barra(seriesFeitas.toFloat() / totalSeries)
                }
            }
            itemsIndexed(t.itens) { i, item ->
                val ex = Biblioteca.resolver(item)
                CartaoExercicio(
                    item = item,
                    feitas = series[i] ?: emptyList(),
                    aoRegistrar = { valor, carga ->
                        vm.registrarSerie(i, valor, carga)
                        val pausa = item.descansoSeg ?: if (ex.tipo == Tipo.FORCA) 60 else 0
                        if (pausa > 0) {
                            descansoTotal = pausa
                            descansoFim = System.currentTimeMillis() + pausa * 1000L
                            avisar = true
                        }
                    },
                    aoDesfazer = { vm.desfazerSerie(i) }
                )
            }
            item {
                Spacer(Modifier.height(6.dp))
                BotaoSistema("Concluir dungeon", Modifier.fillMaxWidth(), ativo = seriesFeitas > 0) { vm.concluirDungeon() }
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
}

/** Um exercício da dungeon: cada série é registrada com o que foi feito de verdade. */
@Composable
private fun CartaoExercicio(item: ItemTreino, feitas: List<SerieFeita>, aoRegistrar: (Int, String?) -> Unit, aoDesfazer: () -> Unit) {
    val ex = Biblioteca.resolver(item)
    val completo = feitas.size >= item.series
    var valor by remember(item, feitas.size) { mutableStateOf((feitas.lastOrNull()?.valor ?: item.alvo).toString()) }
    var carga by remember(item) { mutableStateOf(feitas.lastOrNull()?.carga ?: item.carga ?: "") }

    Column(
        Modifier.fillMaxWidth().border(1.dp, if (completo) Cores.destaque else Cores.linha).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(ex.nome, fontWeight = FontWeight.SemiBold, color = Cores.texto)
                Text(ex.musculos.entries.sortedByDescending { it.value }.take(3).joinToString(" · ") { it.key }, color = Cores.apagado, fontSize = 12.sp)
                val extras = listOfNotNull(item.carga, item.descansoSeg?.let { "descanso ${it}s" })
                if (extras.isNotEmpty()) Text(extras.joinToString(" · "), color = Cores.laranja, fontSize = 12.sp)
            }
            Text(
                if (ex.unidade == Unidade.MIN) "${item.alvo} min" else "${item.series} × ${item.alvo} ${ex.unidade.sufixo}",
                style = Numero, color = if (completo) Cores.apagado else Cores.texto
            )
            BotaoTutorial(item, ex.nome, ex.dica)
        }

        if (item.series > 1 || feitas.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(maxOf(item.series, feitas.size)) { k ->
                    val f = feitas.getOrNull(k)
                    Box(
                        Modifier.border(1.dp, if (f != null) Cores.destaque else Cores.linha)
                            .background(if (f != null) Cores.destaque.copy(alpha = 0.15f) else Cores.painel)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(f?.valor?.toString() ?: "S${k + 1}", style = Numero, fontSize = 13.sp, color = if (f != null) Cores.texto else Cores.apagado)
                    }
                }
            }
        }

        if (!completo) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = valor, onValueChange = { valor = it.filter(Char::isDigit).take(4) },
                    label = { Text(ex.unidade.sufixo) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(88.dp)
                )
                if (ex.tipo == Tipo.FORCA) {
                    OutlinedTextField(
                        value = carga, onValueChange = { carga = it.take(20) },
                        label = { Text("Carga") }, singleLine = true, modifier = Modifier.weight(1f)
                    )
                } else Spacer(Modifier.weight(1f))
                BotaoSistema(if (item.series > 1) "Série ${feitas.size + 1}" else "Feito", ativo = (valor.toIntOrNull() ?: 0) > 0) {
                    aoRegistrar(valor.toInt(), carga.trim().ifBlank { null })
                }
            }
        } else {
            Text("[CONCLUÍDO]", color = Cores.destaque, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        if (feitas.isNotEmpty()) {
            TextButton(onClick = aoDesfazer, contentPadding = PaddingValues(0.dp)) {
                Text("Desfazer última série", color = Cores.apagado, fontSize = 12.sp)
            }
        }
    }
}
