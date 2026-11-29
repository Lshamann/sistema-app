package com.sistema.cacador.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.AUTOR_AUTOMATICO
import com.sistema.cacador.data.Leitura
import java.time.LocalDate

/** Cartão no topo das Dungeons: de quem é o plano, enviar relatório ao Claude e receber o plano dele. */
@Composable
fun PlanoCartao(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val plano = e.plano ?: return
    val contexto = LocalContext.current

    var notasAbertas by remember { mutableStateOf(false) }
    var relatorioAberto by remember { mutableStateOf(false) }
    var colarAberto by remember { mutableStateOf(false) }
    var textoParaSalvar by remember { mutableStateOf("") }

    val salvarRelatorio = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            contexto.contentResolver.openOutputStream(uri)?.use { it.write(textoParaSalvar.toByteArray()) }
        }
    }
    val abrirPlano = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val texto = runCatching {
                contexto.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (texto != null) vm.lerPlano(texto) else vm.erroLeitura("Não consegui abrir o arquivo.")
        }
    }

    Janela("Plano de treino", borda = if (plano.autor == AUTOR_AUTOMATICO) Cores.linha else Cores.linhaForte) {
        val passadoPor = if (plano.autor == AUTOR_AUTOMATICO) "Montado automaticamente pelo app" else "Passado por ${plano.autor}"
        Text(passadoPor + (plano.criadoEm.takeIf { it.isNotBlank() }?.let { " em ${dataCurta(it)}" } ?: ""),
            color = Cores.texto, fontWeight = FontWeight.SemiBold)
        plano.validoAte?.let { ate ->
            val vencido = runCatching { LocalDate.parse(ate).isBefore(LocalDate.now()) }.getOrDefault(false)
            Text(if (vencido) "Venceu em ${dataCurta(ate)}. Hora de mandar um relatório novo." else "Válido até ${dataCurta(ate)}",
                color = if (vencido) Cores.laranja else Cores.apagado, fontSize = 13.sp)
        }
        plano.notas?.let { notas ->
            Text(
                notas,
                color = Cores.apagado, fontSize = 13.sp,
                maxLines = if (notasAbertas) Int.MAX_VALUE else 3,
                modifier = Modifier.clickable { notasAbertas = !notasAbertas }
            )
        }
        BotaoSistema("Enviar relatório ao Claude", Modifier.fillMaxWidth()) { relatorioAberto = true }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoSistema("Abrir arquivo", Modifier.weight(1f), primario = false) {
                abrirPlano.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
            BotaoSistema("Colar plano", Modifier.weight(1f), primario = false) { colarAberto = true }
        }
        if (e.planoAnterior != null) {
            TextButton(onClick = { vm.desfazerPlano() }) { Text("Voltar ao plano anterior", color = Cores.apagado) }
        }
    }

    if (relatorioAberto) {
        RelatorioDialogo(
            fechar = { relatorioAberto = false },
            compartilhar = { comentario ->
                val texto = vm.relatorio(comentario)
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Relatório do Sistema")
                    putExtra(Intent.EXTRA_TEXT, "Analise meu relatório do Sistema e me passe o próximo plano:\n\n$texto")
                }
                contexto.startActivity(Intent.createChooser(envio, "Enviar relatório"))
                relatorioAberto = false
            },
            salvar = { comentario ->
                textoParaSalvar = vm.relatorio(comentario)
                salvarRelatorio.launch("relatorio-sistema-${LocalDate.now()}.json")
                relatorioAberto = false
            }
        )
    }
    if (colarAberto) {
        ColarDialogo(fechar = { colarAberto = false }, ler = { texto -> colarAberto = false; vm.lerPlano(texto) })
    }
}

@Composable
private fun RelatorioDialogo(fechar: () -> Unit, compartilhar: (String) -> Unit, salvar: (String) -> Unit) {
    var comentario by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = fechar,
        containerColor = Cores.painel,
        title = { Text("Relatório para o Claude", color = Cores.texto) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Vai junto: seu perfil, treinos feitos, missões, bosses, carga dos músculos e dados de saúde. Escreva como foi, para o próximo plano sair certo.",
                    color = Cores.apagado, fontSize = 13.sp)
                OutlinedTextField(
                    value = comentario, onValueChange = { comentario = it },
                    label = { Text("Como foi? Dores, o que ficou fácil ou difícil") },
                    minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { salvar(comentario) }) { Text("Salvar arquivo") }
                TextButton(onClick = { compartilhar(comentario) }) { Text("Compartilhar") }
            }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar", color = Cores.apagado) } }
    )
}

@Suppress("DEPRECATION")
@Composable
private fun ColarDialogo(fechar: () -> Unit, ler: (String) -> Unit) {
    var texto by remember { mutableStateOf("") }
    val areaDeTransferencia = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = fechar,
        containerColor = Cores.painel,
        title = { Text("Colar plano", color = Cores.texto) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Copie a resposta do Claude (pode ser a mensagem inteira) e cole aqui.", color = Cores.apagado, fontSize = 13.sp)
                OutlinedTextField(
                    value = texto, onValueChange = { texto = it },
                    label = { Text("Plano") }, minLines = 5, maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { areaDeTransferencia.getText()?.text?.let { texto = it } }) {
                    Text("Colar da área de transferência")
                }
            }
        },
        confirmButton = { TextButton(onClick = { ler(texto) }, enabled = texto.isNotBlank()) { Text("Ler plano") } },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar", color = Cores.apagado) } }
    )
}

/** Mostra o plano recebido antes de trocar. Fica no App para funcionar também quando o plano chega compartilhado. */
@Composable
fun PreviaDialogo(vm: AppViewModel) {
    val previa by vm.previa.collectAsState()
    when (val p = previa) {
        null -> Unit
        is Leitura.Erro -> AlertDialog(
            onDismissRequest = { vm.fecharPrevia() },
            containerColor = Cores.painel,
            title = { Text("Não consegui ler o plano", color = Cores.texto) },
            text = { Text(p.motivo, color = Cores.apagado) },
            confirmButton = { TextButton(onClick = { vm.fecharPrevia() }) { Text("Entendi") } }
        )
        is Leitura.Ok -> AlertDialog(
            onDismissRequest = { vm.fecharPrevia() },
            containerColor = Cores.painel,
            title = { Text("[NOVO PLANO RECEBIDO]", color = Cores.destaque, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("De ${p.plano.autor}" + (p.plano.validoAte?.let { " · válido até ${dataCurta(it)}" } ?: ""), color = Cores.texto)
                    p.plano.treinos.forEach { t ->
                        Text("• " + listOfNotNull(t.dia, t.nome).joinToString(": ") + " (${t.itens.size} exercícios)", color = Cores.texto, fontSize = 14.sp)
                    }
                    if (p.plano.missao.isNotEmpty()) Text("Missão diária: ${p.plano.missao.size} itens", color = Cores.apagado, fontSize = 13.sp)
                    p.plano.notas?.let { Text(it, color = Cores.apagado, fontSize = 13.sp) }
                    p.avisos.forEach { Text("⚠ $it", color = Cores.laranja, fontSize = 12.sp) }
                    Text("O plano atual fica guardado e dá para voltar a ele.", color = Cores.apagado, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { vm.aceitarPlano(p.plano) }) { Text("Aceitar plano") } },
            dismissButton = { TextButton(onClick = { vm.fecharPrevia() }) { Text("Recusar", color = Cores.apagado) } }
        )
    }
}

private fun dataCurta(iso: String): String =
    runCatching { LocalDate.parse(iso).let { "%02d/%02d".format(it.dayOfMonth, it.monthValue) } }.getOrDefault(iso)
