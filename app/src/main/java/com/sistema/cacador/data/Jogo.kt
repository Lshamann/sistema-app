package com.sistema.cacador.data

import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt

object Jogo {

    val RANKS = listOf("E", "D", "C", "B", "A", "S")
    const val META_PASSOS = 8000L

    fun xpParaProximo(nivel: Int): Long = 100L + 40L * (nivel - 1)

    private fun rankPorNivel(nivel: Int): Int = when {
        nivel < 10 -> 0
        nivel < 20 -> 1
        nivel < 30 -> 2
        nivel < 45 -> 3
        nivel < 60 -> 4
        else -> 5
    }

    /** O rank sobe com o nível, mas só depois de vencer o Boss (teste de promoção). */
    fun rank(e: Estado): String = RANKS[min(rankPorNivel(e.nivel), e.bossesVencidos)]

    fun promocaoPendente(e: Estado): Boolean = rankPorNivel(e.nivel) > e.bossesVencidos

    fun proximoRank(e: Estado): String = RANKS[min(e.bossesVencidos + 1, RANKS.lastIndex)]

    fun titulo(e: Estado): String {
        if (e.nivel < 5) return "Despertado"
        val a = e.atributos
        val maior = listOf("Guerreiro" to a.forca, "Assassino" to a.energia, "Ladino" to a.agilidade, "Tanque" to a.vitalidade)
            .maxBy { it.second }
        return maior.first
    }

    fun alvoMissao(item: ItemTreino, nivel: Int): Int {
        val ex = Biblioteca.resolver(item)
        val escalado = (item.alvo * (1.0 + 0.03 * (nivel - 1))).roundToInt()
        return if (ex.unidade == Unidade.REPS) min(100, escalado) else min(60, escalado)
    }

    fun msg(e: Estado, texto: String): Estado =
        e.copy(mensagens = (listOf(Mensagem(System.currentTimeMillis(), texto)) + e.mensagens).take(40))

    fun ganharXp(e: Estado, xp: Long): Estado {
        var nivel = e.nivel
        var total = e.xp + xp
        var s = e
        while (total >= xpParaProximo(nivel)) {
            total -= xpParaProximo(nivel)
            nivel++
            s = msg(s, "[LEVEL UP] Você alcançou o nível $nivel.")
        }
        return s.copy(xp = total, nivel = nivel)
    }

    /** series = quantas séries completas o músculo recebeu (1 série de esforço principal = 1.0) */
    fun aplicarCarga(e: Estado, musculos: Map<String, Double>, series: Double, agora: Long = System.currentTimeMillis()): Estado {
        if (series <= 0.0 || musculos.isEmpty()) return e
        val novas = musculos.map { (m, w) -> Carga(m, w * series, agora) }
        val limite = agora - 7L * 24 * 3600 * 1000
        return e.copy(cargas = (e.cargas.filter { it.quando > limite } + novas))
    }

    /** % de carga por músculo: soma do volume recente com recuperação gradual (meia-vida de ~25 h). 8 séries = 100%. */
    fun cargaAtual(e: Estado, agora: Long = System.currentTimeMillis()): Map<String, Int> {
        val soma = HashMap<String, Double>()
        for (c in e.cargas) {
            val horas = (agora - c.quando) / 3_600_000.0
            soma[c.musculo] = (soma[c.musculo] ?: 0.0) + c.valor * exp(-horas / 36.0)
        }
        return MUSCULOS.associateWith { m -> min(100, ((soma[m] ?: 0.0) / 8.0 * 100).roundToInt()) }
    }
}
