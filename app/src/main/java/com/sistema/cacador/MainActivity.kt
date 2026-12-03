package com.sistema.cacador

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sistema.cacador.ui.*

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) receber(intent)
        setContent { SistemaTema { App(vm) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receber(intent)
    }

    /** Plano chegando de fora: compartilhado pelo app do Claude (texto) ou um arquivo .json aberto com o Sistema. */
    private fun receber(intent: Intent?) {
        val texto = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { ler(it) }
            Intent.ACTION_VIEW -> intent.data?.let { ler(it) }
            else -> null
        }
        if (texto != null) vm.lerPlano(texto)
    }

    private fun ler(uri: Uri): String? =
        runCatching { contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
}

private data class Aba(val nome: String, val icone: ImageVector)

private val ABAS = listOf(
    Aba("Status", Icons.Filled.Home),
    Aba("Missão", Icons.Filled.List),
    Aba("Dungeons", Icons.Filled.Star),
    Aba("Corpo", Icons.Filled.Person),
    Aba("Boss", Icons.Filled.Favorite)
)

@Composable
fun App(vm: AppViewModel) {
    val e by vm.estado.collectAsState()

    // ao voltar para o app: abre o novo dia e relê o Health Connect
    LifecycleResumeEffect(Unit) {
        vm.aoVoltar()
        onPauseOrDispose { }
    }

    PreviaDialogo(vm)
    EventoDialogo(vm)

    if (e.perfil == null) {
        CadastroTela(inicial = e.perfilAnterior, aoConcluir = vm::criarPerfil)
        return
    }

    var aba by rememberSaveable { mutableIntStateOf(0) }
    val corpo = remember { CorpoWeb() }
    Scaffold(
        containerColor = Cores.fundo,
        bottomBar = {
            NavigationBar(containerColor = Cores.painel) {
                ABAS.forEachIndexed { i, a ->
                    NavigationBarItem(
                        selected = aba == i,
                        onClick = { aba = i },
                        icon = { Icon(a.icone, contentDescription = null) },
                        label = { Text(a.nome, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Cores.fundo,
                            selectedTextColor = Cores.destaque,
                            indicatorColor = Cores.destaque,
                            unselectedIconColor = Cores.apagado,
                            unselectedTextColor = Cores.apagado
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (aba) {
                0 -> StatusTela(vm) { aba = it }
                1 -> MissaoTela(vm)
                2 -> DungeonsTela(vm)
                3 -> CorpoTela(vm, corpo)
                else -> BossTela(vm)
            }
        }
    }
}
