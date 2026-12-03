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

    private val DIAS = listOf("segunda", "terca", "quarta", "quinta", "sexta", "sabado", "domingo")

    private fun semAcento(s: String): String =
        java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

    /** O treino marcado para hoje (campo "dia" do plano: "Segunda", "Seg e Qui", "sábado"...). */
    fun ehHoje(dia: String?, hoje: java.time.LocalDate = java.time.LocalDate.now()): Boolean {
        if (dia.isNullOrBlank()) return false
        val alvo = DIAS[hoje.dayOfWeek.value - 1]
        return Regex("[a-z]+").findAll(semAcento(dia)).any { p -> p.value.length >= 3 && alvo.startsWith(p.value.take(3)) }
    }

    /** Desempenho das últimas sessões de um exercício (mais recente primeiro). */
    fun ultimas(e: Estado, exId: String, quantas: Int = 2): List<List<Int>> =
        e.historico.asReversed().mapNotNull { it.desempenho[exId] }.filter { it.isNotEmpty() }.take(quantas)

    /** Se as duas últimas sessões bateram o alvo em todas as séries, sugere subir um pouco. */
    fun sugestao(e: Estado, item: ItemTreino, unidade: Unidade): Int? {
        if (unidade == Unidade.MIN) return null
        val u = ultimas(e, item.exId, 2)
        if (u.size < 2 || u.any { s -> s.size < item.series || s.take(item.series).any { it < item.alvo } }) return null
        return item.alvo + when {
            unidade == Unidade.SEG -> 5
            item.alvo < 10 -> 1
            else -> 2
        }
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
