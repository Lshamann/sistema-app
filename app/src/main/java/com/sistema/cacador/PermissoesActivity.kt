package com.sistema.cacador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sistema.cacador.ui.*

/** Tela que o Health Connect abre quando a pessoa pergunta por que o app quer os dados. */
class PermissoesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SistemaTema {
                Column(
                    Modifier.fillMaxSize().background(Cores.fundo).systemBarsPadding()
                        .verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Cabecalho("Sistema · Privacidade")
                    Text("Como o Sistema usa seus dados de saúde", color = Cores.texto, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Item("Passos", "Mostrar os passos do dia e dar XP e Energia quando você passa de 8.000.")
                    Item("Treinos", "Transformar corridas, pedaladas e treinos feitos em outros apps em XP, atributos e carga muscular.")
                    Item("Sono", "Dar Vitalidade quando você dorme 7 horas ou mais.")
                    Item("Peso", "Ler as pesagens da balança ou do Samsung Health para o gráfico de peso, e gravar as pesagens feitas no app.")
                    Item("Gravar treinos", "Salvar as dungeons concluídas como treino, para elas aparecerem no Samsung Health e no Google Fit.")
                    Text("Os dados ficam só neste aparelho. O Sistema não envia nada para servidores e não compartilha com ninguém. Você pode tirar o acesso a qualquer momento nas configurações do Health Connect.",
                        color = Cores.apagado, fontSize = 14.sp)
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun Item(titulo: String, texto: String) {
    Janela(titulo) { Text(texto, color = Cores.texto, fontSize = 14.sp) }
}
