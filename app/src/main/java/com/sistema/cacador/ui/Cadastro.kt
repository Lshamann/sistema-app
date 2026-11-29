package com.sistema.cacador.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.data.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CadastroTela(inicial: Perfil?, aoConcluir: (Perfil) -> Unit) {
    var nome by rememberSaveable { mutableStateOf(inicial?.nome ?: "") }
    var idade by rememberSaveable { mutableStateOf(inicial?.idade?.toString() ?: "") }
    var peso by rememberSaveable { mutableStateOf(inicial?.pesoKg?.toString() ?: "") }
    var altura by rememberSaveable { mutableStateOf(inicial?.alturaCm?.toString() ?: "") }
    var nivel by remember { mutableStateOf(inicial?.nivel ?: Nivel.INICIANTE) }
    var objetivo by remember { mutableStateOf(inicial?.objetivo ?: Objetivo.FORCA) }
    var local by remember { mutableStateOf(inicial?.local ?: Local.CASA) }
    var equip by remember { mutableStateOf(inicial?.equipamentos ?: emptySet()) }
    var academiaCompleta by remember { mutableStateOf(inicial?.let { it.local == Local.ACADEMIA && it.equipamentos.size == Equip.entries.size } ?: true) }
    var dias by remember { mutableFloatStateOf((inicial?.diasPorSemana ?: 3).toFloat()) }
    var erro by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Cores.fundo)
            .verticalScroll(rememberScrollState())
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Cabecalho("Sistema · Notificação")
        Janela(borda = Cores.linhaForte) {
            Text("[Você foi escolhido como Jogador]", color = Cores.destaque, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Para montar seus treinos, o Sistema precisa conhecer você.", color = Cores.apagado)
        }

        Janela("Jogador") {
            Campo("Nome ou apelido", nome, { nome = it })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Campo("Idade", idade, { idade = it.filter(Char::isDigit) }, numero = true, modifier = Modifier.weight(1f))
                Campo("Peso (kg)", peso, { peso = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, numero = true, modifier = Modifier.weight(1f))
                Campo("Altura (cm)", altura, { altura = it.filter(Char::isDigit) }, numero = true, modifier = Modifier.weight(1f))
            }
        }

        Janela("Nível atual") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Nivel.entries.forEach { n -> Opcao(n.rotulo, nivel == n) { nivel = n } }
            }
        }

        Janela("Objetivo") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Objetivo.entries.forEach { o -> Opcao(o.rotulo, objetivo == o) { objetivo = o } }
            }
        }

        Janela("Onde você treina") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Local.entries.forEach { l -> Opcao(l.rotulo, local == l) { local = l } }
            }
            if (local == Local.ACADEMIA) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Academia completa", color = Cores.texto, modifier = Modifier.weight(1f).padding(top = 12.dp))
                    Switch(checked = academiaCompleta, onCheckedChange = { academiaCompleta = it })
                }
            }
            if (local == Local.CASA || !academiaCompleta) {
                Text(
                    if (local == Local.CASA) "Marque o que você tem em casa. Sem nada marcado, o treino usa só o peso do corpo."
                    else "Marque os aparelhos disponíveis.",
                    color = Cores.apagado, fontSize = 13.sp
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Equip.entries.filter { local == Local.ACADEMIA || !it.soAcademia }.forEach { eq ->
                        Opcao(eq.rotulo, eq in equip) { equip = if (eq in equip) equip - eq else equip + eq }
                    }
                }
            }
        }

        Janela("Dias de treino por semana") {
            Text("${dias.toInt()} dias", style = Numero, fontSize = 22.sp, color = Cores.texto)
            Slider(value = dias, onValueChange = { dias = it }, valueRange = 2f..6f, steps = 3)
        }

        erro?.let { Text(it, color = Cores.vermelho) }

        BotaoSistema("Despertar", Modifier.fillMaxWidth()) {
            val i = idade.toIntOrNull()
            val p = peso.replace(',', '.').toDoubleOrNull()
            val a = altura.toIntOrNull()
            erro = when {
                nome.isBlank() -> "Diga seu nome ou apelido."
                i == null || i !in 12..90 -> "Idade entre 12 e 90 anos."
                p == null || p !in 30.0..250.0 -> "Peso entre 30 e 250 kg."
                a == null || a !in 120..230 -> "Altura entre 120 e 230 cm."
                else -> null
            }
            if (erro == null) {
                val equipamentos = when {
                    local == Local.ACADEMIA && academiaCompleta -> Equip.entries.toSet()
                    local == Local.CASA -> equip.filterNot { it.soAcademia }.toSet()
                    else -> equip
                }
                aoConcluir(Perfil(nome.trim(), i!!, p!!, a!!, nivel, objetivo, local, equipamentos, dias.toInt()))
            }
        }
        Text(
            "O plano é montado a partir da sua idade, peso, altura, nível e equipamentos. Ele não substitui orientação de um profissional de educação física ou médico.",
            color = Cores.apagado, fontSize = 12.sp
        )
    }
}

@Composable
private fun Campo(rotulo: String, valor: String, mudar: (String) -> Unit, numero: Boolean = false, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = valor,
        onValueChange = mudar,
        label = { Text(rotulo) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numero) KeyboardType.Number else KeyboardType.Text),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun Opcao(texto: String, selecionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selecionado,
        onClick = onClick,
        label = { Text(texto) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Cores.destaque,
            selectedLabelColor = Cores.fundo,
            labelColor = Cores.texto
        )
    )
}
