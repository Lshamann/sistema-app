package com.sistema.cacador.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.*
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun DungeonsTela(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val plano = e.plano ?: return
    val ativo = plano.treinos.firstOrNull { it.id == e.treinoAtivo }
    if (ativo != null) DungeonAtiva(vm, ativo, e) else ListaDungeons(vm, plano.treinos, e)
}

/** Dungeon limpa hoje (pelo histórico). */
fun feitaHoje(e: Estado, t: Treino): Boolean {
    val hoje = LocalDate.now().toString()
    return e.historico.any { it.data == hoje && it.origem == "Sistema" && it.nome == t.nome }
}

@Composable
private fun ListaDungeons(vm: AppViewModel, treinos: List<Treino>, e: Estado) {
    // a dungeon de hoje vem primeiro
    val ordem = treinos.sortedByDescending { Jogo.ehHoje(it.dia) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Cabecalho("Dungeons") }
        item { PlanoCartao(vm) }
        item {
            Text("Limpar uma dungeon dá mais XP que a missão diária e, com o Health Connect conectado, o treino aparece também no Samsung Health ou Google Fit.",
                color = Cores.apagado, fontSize = 13.sp)
        }
        items(ordem) { t ->
            val hoje = Jogo.ehHoje(t.dia)
            val limpa = feitaHoje(e, t)
            Janela(borda = when { limpa -> Cores.verde; hoje -> Cores.laranja; else -> Cores.linha }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(44.dp).border(2.dp, Cores.destaque), contentAlignment = Alignment.Center) {
                        Text(t.rank, style = Numero, fontSize = 20.sp, color = Cores.texto)
                    }
                    Column(Modifier.weight(1f)) {
                        if (limpa) Rotulo("Limpa hoje", Cores.verde) else if (hoje) Rotulo("Dungeon de hoje", Cores.laranja)
                        Text(t.nome, fontWeight = FontWeight.Bold, color = Cores.texto, fontSize = 16.sp)
                        Text(listOfNotNull(t.dia, t.foco.ifBlank { null }, "${t.itens.size} exercícios").joinToString(" · "), color = Cores.apagado, fontSize = 12.sp)
                    }
                }
                Text(t.itens.joinToString(" · ") { Biblioteca.resolver(it).nome }, color = Cores.apagado, fontSize = 12.sp)
                t.notas?.let { Text(it, color = Cores.texto, fontSize = 12.sp) }
                BotaoSistema("Entrar", Modifier.fillMaxWidth(), primario = !limpa) { vm.entrarDungeon(t.id) }
            }
        }
    }
}

/** Duração total do cronômetro para um item (em segundos). */
private fun duracaoCron(item: ItemTreino, ex: Exercicio, valor: Int): Int = when {
    ex.unidade == Unidade.MIN && item.intervalos != null -> item.intervalos.totalSeg
    ex.unidade == Unidade.MIN -> valor * 60
    else -> valor
}

/** Em qual fase o cronômetro está: nome, segundos que faltam na fase e índice. */
private data class Fase(val nome: String, val resta: Int, val indice: Int)

private fun faseAtual(item: ItemTreino, decorrido: Int, total: Int): Fase {
    val fases = item.intervalos?.fases() ?: return Fase("", total - decorrido, 0)
    var t = 0
    fases.forEachIndexed { i, (nome, dur) ->
        if (decorrido < t + dur) return Fase(nome, t + dur - decorrido, i)
        t += dur
    }
    return Fase("Fim", 0, fases.size)
}

@Composable
private fun DungeonAtiva(vm: AppViewModel, t: Treino, e: Estado) {
    val series = e.treinoSeries
    val inicio = e.treinoInicio
    val contexto = LocalContext.current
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
    LaunchedEffect(descansoFim) {
        while (descansoFim > System.currentTimeMillis()) { agora = System.currentTimeMillis(); delay(250) }
        agora = System.currentTimeMillis()
        if (avisar && descansoFim > 0) { Aviso.tocar(contexto, longo = true); avisar = false }
    }
    val restante = ((descansoFim - agora + 999) / 1000).coerceAtLeast(0)

    fun iniciarDescanso(item: ItemTreino, ex: Exercicio, feitasDepois: Int) {
        val pausa = item.descansoSeg ?: if (ex.tipo == Tipo.FORCA) 60 else 0
        if (pausa > 0 && feitasDepois < item.series) {
            descansoTotal = pausa
            descansoFim = System.currentTimeMillis() + pausa * 1000L
            avisar = true
        }
    }

    // cronômetro (exercícios em segundos ou minutos, e intervalado da bicicleta)
    var cronItem by rememberSaveable { mutableIntStateOf(-1) }
    var cronInicio by rememberSaveable { mutableLongStateOf(0L) }
    var cronTotal by rememberSaveable { mutableIntStateOf(0) }
    var cronAgora by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun registrarCron(i: Int, decorridoSeg: Int) {
        val item = t.itens.getOrNull(i) ?: return
        val ex = Biblioteca.resolver(item)
        val valor = if (ex.unidade == Unidade.MIN) maxOf(1, Math.round(decorridoSeg / 60.0).toInt()) else decorridoSeg
        if (valor > 0) {
            vm.registrarSerie(i, valor, null)
            iniciarDescanso(item, ex, (series[i]?.size ?: 0) + 1)
        }
        cronItem = -1
    }

    LaunchedEffect(cronItem, cronInicio) {
        if (cronItem < 0) return@LaunchedEffect
        val item = t.itens[cronItem]
        var ultimoSeg = Int.MIN_VALUE
        var ultimaFase = -1
        while (true) {
            cronAgora = System.currentTimeMillis()
            val dec = Math.floorDiv(cronAgora - cronInicio, 1000L).toInt()
            if (dec != ultimoSeg) {
                ultimoSeg = dec
                if (dec in -3..-1) Aviso.tocar(contexto)                       // 3, 2, 1
                if (dec >= 0 && dec < cronTotal) {
                    val f = faseAtual(item, dec, cronTotal)
                    if (f.indice != ultimaFase) {
                        if (ultimaFase >= 0 || dec == 0) Aviso.tocar(contexto, longo = f.nome.startsWith("Forte"))
                        ultimaFase = f.indice
                    }
                }
                if (dec >= cronTotal) {
                    Aviso.tocar(contexto, longo = true)
                    registrarCron(cronItem, cronTotal)
                    break
                }
            }
            delay(100)
        }
    }

    // tela acesa durante a dungeon
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val totalSeries = t.itens.sumOf { it.series }
    val seriesFeitas = t.itens.indices.sumOf { minOf(series[it]?.size ?: 0, t.itens[it].series) }

    Column(Modifier.fillMaxSize()) {
        if (cronItem >= 0) {
            val item = t.itens[cronItem]
            val ex = Biblioteca.resolver(item)
            val dec = Math.floorDiv(cronAgora - cronInicio, 1000L).toInt()
            val f = if (dec < 0) Fase("Prepare-se", -dec, -1) else faseAtual(item, dec.coerceAtMost(cronTotal), cronTotal)
            val corFase = when {
                f.nome.startsWith("Forte") -> Cores.laranja
                f.nome.startsWith("Leve") -> Cores.destaque
                f.nome == "Prepare-se" -> Cores.roxo
                else -> Cores.verde
            }
            Column(
                Modifier.fillMaxWidth().background(Cores.painel).border(1.dp, corFase).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Rotulo(ex.nome, Cores.apagado)
                        if (f.nome.isNotBlank()) Text(f.nome.uppercase(), color = corFase, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 2.sp)
                    }
                    Text("%d:%02d".format(f.resta / 60, f.resta % 60), style = Numero, fontSize = 40.sp, color = Cores.texto)
                }
                Barra(if (cronTotal > 0) dec.coerceIn(0, cronTotal).toFloat() / cronTotal else 0f, corFase, altura = 8)
                if (item.intervalos != null && dec >= 0) {
                    val falta = (cronTotal - dec).coerceAtLeast(0)
                    Text("Total: faltam %d:%02d".format(falta / 60, falta % 60), color = Cores.apagado, fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { registrarCron(cronItem, dec.coerceAtLeast(0)) }) { Text("Parar e registrar") }
                    TextButton(onClick = { cronItem = -1 }) { Text("Cancelar", color = Cores.apagado) }
                }
            }
        } else if (restante > 0) {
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
                    ultima = Jogo.ultimas(e, item.exId, 1).firstOrNull(),
                    sugerido = Jogo.sugestao(e, item, ex.unidade),
                    cronometroLivre = cronItem < 0,
                    aoRegistrar = { valor, carga ->
                        vm.registrarSerie(i, valor, carga)
                        iniciarDescanso(item, ex, (series[i]?.size ?: 0) + 1)
                    },
                    aoCronometro = { valor ->
                        descansoFim = 0
                        cronTotal = duracaoCron(item, ex, valor)
                        cronInicio = System.currentTimeMillis() + 3000
                        cronItem = i
                    },
                    aoDesfazer = { vm.desfazerSerie(i) }
                )
            }
            item {
                Spacer(Modifier.height(6.dp))
                BotaoSistema("Concluir dungeon", Modifier.fillMaxWidth(), ativo = seriesFeitas > 0) { cronItem = -1; vm.concluirDungeon() }
                Spacer(Modifier.height(8.dp))
                if (!confirmarSaida) {
                    BotaoSistema("Sair sem concluir", Modifier.fillMaxWidth(), primario = false) { confirmarSaida = true }
                } else {
                    Text("Sair agora descarta o progresso desta dungeon.", color = Cores.laranja, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotaoSistema("Descartar", Modifier.weight(1f), primario = false) { cronItem = -1; vm.abandonarDungeon() }
                        BotaoSistema("Continuar", Modifier.weight(1f)) { confirmarSaida = false }
                    }
                }
            }
        }
    }
}

private fun descreverIntervalos(iv: Intervalos): String = buildList {
    if (iv.aquecimentoMin > 0) add("${iv.aquecimentoMin} min leve")
    add("${iv.vezes}× (${iv.forteSeg} s forte / ${iv.leveSeg} s leve)")
    if (iv.desaquecimentoMin > 0) add("${iv.desaquecimentoMin} min leve")
}.joinToString(" + ")

/** Um exercício da dungeon: cada série é registrada com o que foi feito de verdade. */
@Composable
private fun CartaoExercicio(
    item: ItemTreino,
    feitas: List<SerieFeita>,
    ultima: List<Int>?,
    sugerido: Int?,
    cronometroLivre: Boolean,
    aoRegistrar: (Int, String?) -> Unit,
    aoCronometro: (Int) -> Unit,
    aoDesfazer: () -> Unit
) {
    val ex = Biblioteca.resolver(item)
    val completo = feitas.size >= item.series
    var valor by remember(item, feitas.size) { mutableStateOf((feitas.lastOrNull()?.valor ?: sugerido ?: item.alvo).toString()) }
    var carga by remember(item) { mutableStateOf(feitas.lastOrNull()?.carga ?: item.carga ?: "") }
    val temCron = ex.unidade == Unidade.SEG || ex.unidade == Unidade.MIN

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
                item.intervalos?.let { Text(descreverIntervalos(it), color = Cores.laranja, fontSize = 12.sp) }
            }
            Text(
                if (ex.unidade == Unidade.MIN) "${item.alvo} min" else "${item.series} × ${item.alvo} ${ex.unidade.sufixo}",
                style = Numero, color = if (completo) Cores.apagado else Cores.texto
            )
            BotaoTutorial(item, ex.nome, ex.dica)
        }

        if (!completo && (ultima != null || sugerido != null)) {
            ultima?.let { Text("Última vez: ${it.joinToString(" · ")} ${ex.unidade.sufixo}", color = Cores.apagado, fontSize = 12.sp) }
            sugerido?.let { Text("▲ Você bateu o alvo nas duas últimas vezes. Tente $it ${ex.unidade.sufixo}.", color = Cores.verde, fontSize = 12.sp) }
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
            if (temCron) {
                BotaoSistema(
                    if (item.intervalos != null) "▶ Iniciar intervalado" else "▶ Cronômetro de ${valor.toIntOrNull() ?: item.alvo} ${ex.unidade.sufixo}",
                    Modifier.fillMaxWidth(), primario = false,
                    ativo = cronometroLivre && (item.intervalos != null || (valor.toIntOrNull() ?: 0) > 0)
                ) { aoCronometro(valor.toIntOrNull() ?: item.alvo) }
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
