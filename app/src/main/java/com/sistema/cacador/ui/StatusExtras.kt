package com.sistema.cacador.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.Estado
import com.sistema.cacador.data.Jogo
import java.time.LocalDate

private fun dataCurta(iso: String): String =
    runCatching { LocalDate.parse(iso).let { "%02d/%02d".format(it.dayOfMonth, it.monthValue) } }.getOrDefault(iso)

private val SEMANA = listOf("S", "T", "Q", "Q", "S", "S", "D")

/** O que tem para hoje: a dungeon do dia e a missão. */
@Composable
fun HojeCartao(vm: AppViewModel, e: Estado, irPara: (Int) -> Unit) {
    val plano = e.plano ?: return
    val deHoje = plano.treinos.filter { Jogo.ehHoje(it.dia) }
    val temDias = plano.treinos.any { !it.dia.isNullOrBlank() }
    val missaoFeita = e.ultimaMissao == LocalDate.now().toString()
    Janela("Hoje", borda = Cores.laranja) {
        if (deHoje.isEmpty()) {
            Text(if (temDias) "Sem dungeon marcada para hoje. Dia de recuperar." else "Escolha uma dungeon na aba Dungeons.",
                color = Cores.texto, fontSize = 14.sp)
        }
        deHoje.forEach { t ->
            val limpa = feitaHoje(e, t)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t.nome, color = Cores.texto, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (limpa) "Limpa hoje ✓" else t.foco, color = if (limpa) Cores.verde else Cores.apagado, fontSize = 12.sp)
                }
                if (!limpa) BotaoSistema("Entrar") {
                    if (e.treinoAtivo == null) vm.entrarDungeon(t.id)
                    irPara(2)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Missão diária", color = Cores.texto, fontWeight = FontWeight.SemiBold)
                Text(if (missaoFeita) "Concluída ✓" else "${e.missaoFeitos.size} / ${plano.missao.size} feitos",
                    color = if (missaoFeita) Cores.verde else Cores.apagado, fontSize = 12.sp)
            }
            if (!missaoFeita) BotaoSistema("Abrir", primario = false) { irPara(1) }
        }
    }
}

/** Peso corporal: última pesagem, variação e gráfico. */
@Composable
fun PesoCartao(vm: AppViewModel, e: Estado) {
    var aberto by remember { mutableStateOf(false) }
    val pesos = e.pesos
    val atual = pesos.lastOrNull()?.kg ?: e.perfil?.pesoKg
    Janela("Peso corporal") {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(atual?.let { "%.1f kg".format(it) } ?: "—", style = Numero, fontSize = 30.sp, color = Cores.texto)
                pesos.lastOrNull()?.let { Text("Pesado em ${dataCurta(it.data)}" + if (it.origem != "app") " · ${it.origem}" else "", color = Cores.apagado, fontSize = 12.sp) }
            }
            if (pesos.size >= 2) {
                val dif = pesos.last().kg - pesos.first().kg
                Column(horizontalAlignment = Alignment.End) {
                    Text("%+.1f kg".format(dif), style = Numero, fontSize = 18.sp, color = if (dif <= 0) Cores.verde else Cores.laranja)
                    Text("desde ${dataCurta(pesos.first().data)}", color = Cores.apagado, fontSize = 12.sp)
                }
            }
        }
        if (pesos.size >= 2) GraficoPeso(pesos.takeLast(60).map { it.data to it.kg })
        else Text("Pese-se de manhã, em jejum e depois de ir ao banheiro, 1 a 3 vezes por semana. O gráfico aparece a partir da segunda pesagem.",
            color = Cores.apagado, fontSize = 12.sp)
        // média da última semana contra a anterior: mais confiável que comparar dois dias
        if (pesos.size >= 4) {
            val hoje = LocalDate.now()
            val ult = pesos.filter { it.data > hoje.minusDays(7).toString() }.map { it.kg }
            val ant = pesos.filter { it.data > hoje.minusDays(14).toString() && it.data <= hoje.minusDays(7).toString() }.map { it.kg }
            if (ult.isNotEmpty() && ant.isNotEmpty()) {
                val d = ult.average() - ant.average()
                Text("Média da semana: %.1f kg (%+.1f kg em relação à semana anterior)".format(ult.average(), d),
                    color = Cores.texto, fontSize = 13.sp)
            }
        }
        BotaoSistema("Registrar peso", Modifier.fillMaxWidth(), primario = false) { aberto = true }
    }
    if (aberto) PesoDialogo(atual, fechar = { aberto = false }) { kg -> vm.registrarPeso(kg); aberto = false }
}

@Composable
private fun GraficoPeso(pontos: List<Pair<String, Double>>) {
    val min = pontos.minOf { it.second }
    val max = pontos.maxOf { it.second }
    val faixa = (max - min).coerceAtLeast(1.0)
    val d0 = LocalDate.parse(pontos.first().first).toEpochDay()
    val dias = (LocalDate.parse(pontos.last().first).toEpochDay() - d0).coerceAtLeast(1)
    val linha = Cores.destaque
    val grade = Cores.linha
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            Text("%.1f".format(max), color = Cores.apagado, fontSize = 10.sp, modifier = Modifier.weight(1f))
        }
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val w = size.width; val h = size.height
            for (k in 0..2) drawLine(grade, Offset(0f, h * k / 2f), Offset(w, h * k / 2f), 1f)
            fun ponto(p: Pair<String, Double>) = Offset(
                (LocalDate.parse(p.first).toEpochDay() - d0).toFloat() / dias * w,
                (1f - ((p.second - min) / faixa).toFloat()) * (h - 8f) + 4f
            )
            val path = Path()
            pontos.forEachIndexed { i, p -> val o = ponto(p); if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
            drawPath(path, linha, style = Stroke(width = 3f))
            pontos.forEach { drawCircle(linha, 4f, ponto(it)) }
        }
        Row {
            Text("%.1f".format(min), color = Cores.apagado, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Text("${dataCurta(pontos.first().first)} → ${dataCurta(pontos.last().first)}", color = Cores.apagado, fontSize = 10.sp)
        }
    }
}

@Composable
private fun PesoDialogo(atual: Double?, fechar: () -> Unit, salvar: (Double) -> Unit) {
    var texto by remember { mutableStateOf(atual?.let { "%.1f".format(it) } ?: "") }
    val kg = texto.replace(',', '.').toDoubleOrNull()
    AlertDialog(
        onDismissRequest = fechar,
        containerColor = Cores.painel,
        title = { Text("Registrar peso", color = Cores.texto) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = texto, onValueChange = { v -> texto = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6) },
                    label = { Text("Peso (kg)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth()
                )
                Text("Vale +10 XP uma vez por dia. Com o Health Connect, vai também para o Samsung Health.", color = Cores.apagado, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = { kg?.let(salvar) }, enabled = kg != null && kg in 30.0..300.0) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar", color = Cores.apagado) } }
    )
}

/** Os últimos 7 dias: dungeons, missões e minutos de bicicleta. */
@Composable
fun SemanaCartao(e: Estado) {
    val hoje = LocalDate.now()
    val dias = (6 downTo 0).map { hoje.minusDays(it.toLong()) }
    val desde = dias.first().toString()
    val recentes = e.historico.filter { it.data >= desde }
    val dungeons = recentes.filter { it.origem == "Sistema" }
    val bike = dungeons.sumOf { r -> r.desempenho["bicicleta"]?.sum() ?: 0 }
    val missoes = e.missoesConcluidas.count { it >= desde }
    val planejadas = e.plano?.treinos?.size ?: 0
    Janela("Últimos 7 dias") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Numerinho("Dungeons", "${dungeons.size}" + if (planejadas > 0) "/$planejadas" else "", Modifier.weight(1f))
            Numerinho("Missões", "$missoes/7", Modifier.weight(1f))
            Numerinho("Bike", "$bike min", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            dias.forEach { d ->
                val s = d.toString()
                val fezDungeon = dungeons.any { it.data == s }
                val fezMissao = s in e.missoesConcluidas
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        Modifier.size(30.dp)
                            .border(1.dp, if (d == hoje) Cores.destaque else Cores.linha)
                            .background(if (fezDungeon) Cores.destaque.copy(alpha = 0.55f) else Cores.painel),
                        contentAlignment = Alignment.Center
                    ) { if (fezMissao) Text("✓", color = Cores.texto, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Text(SEMANA[d.dayOfWeek.value - 1], color = Cores.apagado, fontSize = 10.sp)
                }
            }
        }
        Text("Quadrado azul = dungeon · ✓ = missão diária", color = Cores.apagado, fontSize = 11.sp)
        if (e.cardioSemanaMin > 0) Text("Cardio de outros apps (Health Connect): ${e.cardioSemanaMin} min", color = Cores.apagado, fontSize = 12.sp)
    }
}

@Composable
private fun Numerinho(rotulo: String, valor: String, modifier: Modifier) {
    Column(modifier) {
        Text(rotulo, color = Cores.apagado, fontSize = 11.sp)
        Text(valor, style = Numero, fontSize = 17.sp, color = Cores.texto)
    }
}

/** Histórico dos treinos, com o que foi feito em cada exercício. */
@Composable
fun UltimosTreinosCartao(e: Estado) {
    if (e.historico.isEmpty()) return
    var abertoIdx by remember { mutableIntStateOf(-1) }
    var todos by remember { mutableStateOf(false) }
    val lista = e.historico.asReversed().take(if (todos) 30 else 5)
    Janela("Últimos treinos") {
        lista.forEachIndexed { i, r ->
            Column(
                Modifier.fillMaxWidth().clickable(enabled = r.itens.isNotEmpty()) { abertoIdx = if (abertoIdx == i) -1 else i },
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dataCurta(r.data), style = Numero, fontSize = 12.sp, color = Cores.apagado, modifier = Modifier.width(48.dp))
                    Text(r.nome, color = Cores.texto, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${r.minutos} min", color = Cores.apagado, fontSize = 12.sp)
                    if (r.origem == "Sistema") Text(if (r.completo) "  ✓" else "  ½", color = if (r.completo) Cores.verde else Cores.laranja, fontSize = 12.sp)
                }
                if (r.origem != "Sistema") Text(r.origem, color = Cores.apagado, fontSize = 11.sp, modifier = Modifier.padding(start = 48.dp))
                if (abertoIdx == i) r.itens.forEach { Text(it, color = Cores.apagado, fontSize = 12.sp, modifier = Modifier.padding(start = 48.dp)) }
            }
        }
        if (e.historico.size > 5) TextButton(onClick = { todos = !todos }) { Text(if (todos) "Mostrar menos" else "Mostrar mais", color = Cores.apagado) }
        Text("Toque num treino para ver as séries.", color = Cores.apagado, fontSize = 11.sp)
    }
}

/** Salvar e restaurar todo o progresso num arquivo. */
@Composable
fun BackupCartao(vm: AppViewModel) {
    val contexto = LocalContext.current
    var aviso by remember { mutableStateOf<String?>(null) }
    var pendente by remember { mutableStateOf<String?>(null) }
    val salvar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) aviso = runCatching {
            contexto.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportarBackup().toByteArray()) }
            "Backup salvo."
        }.getOrElse { "Não consegui salvar o backup." }
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val texto = runCatching { contexto.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            if (texto == null) aviso = "Não consegui abrir o arquivo." else pendente = texto
        }
    }
    Janela("Backup do progresso") {
        Text("Guarda nível, XP, atributos, histórico, pesagens e plano num arquivo. Bom fazer antes de trocar de celular ou reinstalar o app.",
            color = Cores.apagado, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoSistema("Salvar", Modifier.weight(1f), primario = false) { salvar.launch("arise-backup-${LocalDate.now()}.json") }
            BotaoSistema("Restaurar", Modifier.weight(1f), primario = false) { abrir.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
        }
        aviso?.let { Text(it, color = Cores.destaque, fontSize = 13.sp) }
    }
    pendente?.let { texto ->
        AlertDialog(
            onDismissRequest = { pendente = null },
            containerColor = Cores.painel,
            title = { Text("Restaurar backup?", color = Cores.texto) },
            text = { Text("O progresso atual será trocado pelo do arquivo.", color = Cores.apagado) },
            confirmButton = { TextButton(onClick = { aviso = vm.importarBackup(texto); pendente = null }) { Text("Restaurar") } },
            dismissButton = { TextButton(onClick = { pendente = null }) { Text("Cancelar", color = Cores.apagado) } }
        )
    }
}
