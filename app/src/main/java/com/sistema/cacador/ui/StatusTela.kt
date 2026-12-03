package com.sistema.cacador.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.Jogo
import com.sistema.cacador.saude.SaudeManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatusTela(vm: AppViewModel, irPara: (Int) -> Unit = {}) {
    val e by vm.estado.collectAsState()
    val saude by vm.saudeStatus.collectAsState()
    val perfil = e.perfil ?: return
    val contexto = LocalContext.current
    val pedirPermissoes = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.aoReceberPermissoes(it)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Cabecalho("Sistema") }

        item {
            Janela(borda = Cores.linhaForte) {
                Text("STATUS", color = Cores.destaque, fontSize = 20.sp, letterSpacing = 6.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally))
                HorizontalDivider(color = Cores.linha)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Rotulo("Nível")
                        Text("${e.nivel}", style = Numero, fontSize = 44.sp, color = Cores.texto)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(perfil.nome, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Cores.texto)
                        Text("Título: ${Jogo.titulo(e)}", color = Cores.apagado, fontSize = 13.sp)
                        Text("Sequência: ${e.sequencia} dia(s)", color = Cores.apagado, fontSize = 13.sp)
                    }
                    Column(
                        Modifier.size(56.dp).border(2.dp, Cores.destaque),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Text("RANK", fontSize = 9.sp, color = Cores.apagado, letterSpacing = 1.sp)
                        Text(Jogo.rank(e), style = Numero, fontSize = 24.sp, color = Cores.texto)
                    }
                }
                val alvo = Jogo.xpParaProximo(e.nivel)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Rotulo("Experiência")
                    Text("${e.xp} / $alvo XP", color = Cores.texto, fontSize = 12.sp)
                }
                Barra(e.xp.toFloat() / alvo, altura = 8)
                if (Jogo.promocaoPendente(e)) {
                    Text("[Teste de promoção disponível] Vença o Boss do mês para subir para o Rank ${Jogo.proximoRank(e)}.",
                        color = Cores.laranja, fontSize = 13.sp)
                }
            }
        }

        item { HojeCartao(vm, e, irPara) }

        item { PesoCartao(vm, e) }

        item { SemanaCartao(e) }

        item {
            val a = e.atributos
            val maior = maxOf(20, a.forca, a.energia, a.agilidade, a.vitalidade).toFloat()
            Janela("Atributos") {
                Atributo("Força", "Musculação e peso corporal", a.forca, maior, Cores.destaque)
                Atributo("Energia", "Cardio e passos", a.energia, maior, Cores.laranja)
                Atributo("Agilidade", "Mobilidade, alongamento, yoga", a.agilidade, maior, Cores.verde)
                Atributo("Vitalidade", "Noites de 7 h ou mais", a.vitalidade, maior, Cores.roxo)
            }
        }

        item {
            Janela("Saúde conectada") {
                when {
                    saude.disponibilidade == -1 -> Text("Verificando o Health Connect…", color = Cores.apagado)
                    !saude.disponivel -> {
                        Text(
                            if (saude.precisaAtualizar) "O Health Connect precisa ser atualizado para o Sistema ler seus dados."
                            else "Este aparelho não tem o Health Connect. Ele vem no Android 14 ou mais novo e pode ser instalado pela Play Store nas versões anteriores.",
                            color = Cores.apagado, fontSize = 14.sp
                        )
                        BotaoSistema("Abrir na Play Store", Modifier.fillMaxWidth(), primario = false) {
                            val uri = Uri.parse("market://details?id=${SaudeManager.PACOTE_PROVEDOR}&url=healthconnect%3A%2F%2Fonboarding")
                            runCatching { contexto.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.android.vending")) }
                        }
                    }
                    saude.concedidas.isEmpty() -> {
                        Text("Conecte para ganhar XP com o que você já faz: passos, corridas e treinos do Samsung Health, Google Fit, Strava ou do relógio, e horas de sono.",
                            color = Cores.texto, fontSize = 14.sp)
                        Text("No Samsung Health, ative antes: Samsung Health › Configurações › Health Connect.",
                            color = Cores.apagado, fontSize = 12.sp)
                        BotaoSistema("Conectar Health Connect", Modifier.fillMaxWidth()) { pedirPermissoes.launch(vm.saude.permissoes) }
                    }
                    else -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Medida("Passos hoje", "%,d".format(e.passosHoje).replace(',', '.'), Modifier.weight(1f))
                            Medida("Sono", if (e.sonoUltimaNoiteMin > 0) "%.1f h".format(e.sonoUltimaNoiteMin / 60.0) else "—", Modifier.weight(1f))
                            Medida("Cardio 7 dias", "${e.cardioSemanaMin} min", Modifier.weight(1f))
                        }
                        Barra(e.passosHoje.toFloat() / Jogo.META_PASSOS, Cores.laranja)
                        Text("Meta: ${"%,d".format(Jogo.META_PASSOS).replace(',', '.')} passos = +30 XP e Energia +1", color = Cores.apagado, fontSize = 12.sp)
                        if (vm.saude.permissoes.any { it !in saude.concedidas }) {
                            Text("Algumas permissões não foram dadas.", color = Cores.laranja, fontSize = 12.sp)
                            BotaoSistema("Revisar permissões", Modifier.fillMaxWidth(), primario = false) { pedirPermissoes.launch(vm.saude.permissoes) }
                        }
                        saude.erro?.let { Text("Erro: $it", color = Cores.vermelho, fontSize = 12.sp) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (e.ultimaSync > 0) "Sincronizado às " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(e.ultimaSync)) else "Ainda não sincronizado",
                                color = Cores.apagado, fontSize = 12.sp, modifier = Modifier.weight(1f)
                            )
                            BotaoSistema(if (saude.sincronizando) "Lendo…" else "Sincronizar", ativo = !saude.sincronizando, primario = false) { vm.sincronizar() }
                        }
                    }
                }
            }
        }

        item { UltimosTreinosCartao(e) }

        item { LembreteCartao(vm) }

        item { Rotulo("Registro do Sistema") }
        items(e.mensagens.take(12)) { m ->
            Text(m.texto, color = if (m.texto.startsWith("[LEVEL UP]") || m.texto.startsWith("[PROMOÇÃO]")) Cores.destaque else Cores.texto, fontSize = 13.sp)
        }

        item {
            Spacer(Modifier.height(8.dp))
            BotaoSistema("Refazer cadastro e plano", Modifier.fillMaxWidth(), primario = false) { vm.refazerCadastro() }
        }

        item { BackupCartao(vm) }

        item {
            Text("Arise ${com.sistema.cacador.BuildConfig.VERSION_NAME}", color = Cores.apagado, fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun LembreteCartao(vm: AppViewModel) {
    val e by vm.estado.collectAsState()
    val contexto = LocalContext.current
    val pedirNotificacao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.configurarLembrete(ok, e.lembreteHora)
    }
    var hora by remember(e.lembreteHora) { mutableFloatStateOf(e.lembreteHora.toFloat()) }
    Janela("Lembrete da missão") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Avisar se a missão diária não estiver feita", color = Cores.texto, fontSize = 14.sp)
                Text(if (e.lembreteAtivo) "Todo dia às ${hora.roundToInt()}h" else "Desligado", color = Cores.apagado, fontSize = 12.sp)
            }
            Switch(checked = e.lembreteAtivo, onCheckedChange = { ligar ->
                val precisaPermissao = Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (ligar && precisaPermissao) pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
                else vm.configurarLembrete(ligar, e.lembreteHora)
            })
        }
        if (e.lembreteAtivo) {
            Slider(
                value = hora, onValueChange = { hora = it },
                onValueChangeFinished = { vm.configurarLembrete(true, hora.roundToInt()) },
                valueRange = 6f..22f, steps = 15
            )
        }
    }
}

@Composable
private fun Atributo(nome: String, fonte: String, valor: Int, maior: Float, cor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(nome, fontWeight = FontWeight.Bold, color = Cores.texto, fontSize = 16.sp)
                Text(fonte, color = Cores.apagado, fontSize = 12.sp)
            }
            Text("$valor", style = Numero, fontSize = 22.sp, color = Cores.texto)
        }
        Barra(valor / maior, cor, altura = 4)
    }
}

@Composable
private fun Medida(rotulo: String, valor: String, modifier: Modifier) {
    Column(modifier) {
        Text(rotulo, color = Cores.apagado, fontSize = 11.sp)
        Text(valor, style = Numero, fontSize = 17.sp, color = Cores.texto)
    }
}
