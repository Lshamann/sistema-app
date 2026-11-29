package com.sistema.cacador.data

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Monta o plano a partir do perfil. Hoje é feito por regras dentro do app (funciona offline e sem chave de API).
 * Para trocar por uma IA de verdade, crie outra implementação que devolva o mesmo Plano a partir do Perfil.
 */
object GeradorPlano {

    private data class Foco(val nome: String, val musculos: Map<String, Double>, val qtd: Int)

    private val EMPURRAR = Foco("Empurrar", mapOf("Peitoral" to 1.0, "Ombros" to 0.9, "Tríceps" to 0.8), 4)
    private val PUXAR = Foco("Puxar", mapOf("Dorsais" to 1.0, "Bíceps" to 0.8, "Trapézio" to 0.7, "Antebraços" to 0.4, "Lombar" to 0.4), 4)
    private val PERNAS = Foco("Pernas", mapOf("Quadríceps" to 1.0, "Glúteos" to 0.9, "Posteriores" to 0.8, "Panturrilhas" to 0.6), 4)
    private val CORE = Foco("Core", mapOf("Abdômen" to 1.0, "Lombar" to 0.7), 2)
    private val INTEIRO = Foco("Corpo inteiro", mapOf(
        "Peitoral" to 1.0, "Dorsais" to 1.0, "Quadríceps" to 1.0, "Glúteos" to 0.8, "Ombros" to 0.6, "Abdômen" to 0.5
    ), 5)

    private val NOMES = mapOf(
        "Empurrar" to "Fortaleza de Pedra", "Puxar" to "Covil das Correntes", "Pernas" to "Montanha dos Gigantes",
        "Core" to "Templo do Núcleo", "Corpo inteiro" to "Portal Duplo"
    )

    fun disponiveis(p: Perfil): List<Exercicio> {
        val equip = if (p.local == Local.ACADEMIA) p.equipamentos else p.equipamentos.filterNot { it.soAcademia }.toSet()
        return Biblioteca.todos.filter { ex ->
            (ex.requer.isEmpty() || ex.requer.any { it in equip }) && !(p.baixoImpacto && ex.impacto)
        }
    }

    fun gerar(p: Perfil): Plano {
        val lista = disponiveis(p)
        val focos = when (p.diasPorSemana.coerceIn(2, 6)) {
            2 -> listOf(INTEIRO, INTEIRO)
            3 -> listOf(EMPURRAR, PUXAR, PERNAS)
            4 -> listOf(EMPURRAR, PUXAR, PERNAS, CORE)
            5 -> listOf(EMPURRAR, PUXAR, PERNAS, CORE, INTEIRO)
            else -> listOf(EMPURRAR, PUXAR, PERNAS, EMPURRAR, PUXAR, PERNAS)
        }
        val rank = when (p.nivel) { Nivel.INICIANTE -> "E"; Nivel.INTERMEDIARIO -> "D"; Nivel.AVANCADO -> "C" }
        val treinos = focos.mapIndexed { i, foco ->
            // em dias repetidos, pula os primeiros escolhidos para variar
            val pular = focos.take(i).count { it == foco }
            val escolhidos = escolher(lista.filter { it.tipo == Tipo.FORCA }, foco, pular)
            val itens = escolhidos.map { item(it, p) }.toMutableList()
            if (foco != CORE) escolher(lista.filter { it.tipo == Tipo.FORCA }, CORE, pular).firstOrNull()
                ?.takeIf { c -> escolhidos.none { it.id == c.id } }?.let { itens += item(it, p) }
            cardio(lista, p)?.let { if (p.objetivo != Objetivo.FORCA || foco == CORE) itens += it }
            lista.firstOrNull { it.id == "alongamento" }?.let { itens += ItemTreino(it.id, 1, it.base) }
            Treino(
                id = "d$i",
                nome = NOMES[foco.nome] ?: foco.nome,
                foco = foco.nome,
                rank = rank,
                itens = itens
            )
        }
        return Plano(treinos, missao(p), criadoEm = java.time.LocalDate.now().toString())
    }

    /** Missão diária inspirada na do Jin-Woo (100 flexões, 100 abdominais, 100 agachamentos, 10 km), ajustada ao jogador. */
    private fun missao(p: Perfil): List<ItemTreino> {
        val (rep, cardioMin) = when (p.nivel) {
            Nivel.INICIANTE -> 15 to 10
            Nivel.INTERMEDIARIO -> 30 to 15
            Nivel.AVANCADO -> 50 to 20
        }
        val idade = if (p.idade >= 50) 0.8 else 1.0
        val r = (rep * idade).roundToInt()
        val cardio = if (p.baixoImpacto) "caminhada" else "corrida"
        return listOf(
            ItemTreino("flexao", 1, r),
            ItemTreino("abdominal", 1, r),
            ItemTreino("agachamento", 1, (r * 1.3).roundToInt()),
            ItemTreino(cardio, 1, cardioMin)
        )
    }

    private fun escolher(lista: List<Exercicio>, foco: Foco, pular: Int): List<Exercicio> {
        val restantes = lista.filter { ex -> ex.musculos.keys.any { it in foco.musculos } }.toMutableList()
        val cobertura = foco.musculos.toMutableMap()
        val escolhidos = mutableListOf<Exercicio>()
        repeat(foco.qtd + pular) {
            val melhor = restantes.maxByOrNull { ex ->
                ex.musculos.entries.sumOf { (m, w) -> w * (cobertura[m] ?: 0.0) }
            } ?: return@repeat
            restantes.remove(melhor)
            escolhidos += melhor
            melhor.musculos.forEach { (m, w) -> cobertura[m]?.let { cobertura[m] = max(0.0, it - w * 0.7) } }
        }
        return escolhidos.drop(pular).ifEmpty { escolhidos }
    }

    private fun item(ex: Exercicio, p: Perfil): ItemTreino {
        var fator = p.nivel.fator * (if (p.idade >= 50) 0.85 else 1.0)
        var series = p.nivel.series
        when (p.objetivo) {
            Objetivo.FORCA -> { if (ex.unidade == Unidade.REPS) fator *= 0.8; series += 1 }
            Objetivo.EMAGRECER -> fator *= 1.15
            Objetivo.CONDICIONAMENTO -> fator *= 1.1
        }
        return ItemTreino(ex.id, series.coerceAtMost(5), max(3, (ex.base * fator).roundToInt()))
    }

    private fun cardio(lista: List<Exercicio>, p: Perfil): ItemTreino? {
        val ordem = listOf("bicicleta", "esteira", "pular_corda", "corrida", "polichinelo", "burpee", "caminhada")
        val ex = ordem.firstNotNullOfOrNull { id -> lista.firstOrNull { it.id == id } } ?: return null
        val series = if (ex.unidade == Unidade.MIN) 1 else 3
        val fator = if (p.objetivo == Objetivo.EMAGRECER) 1.3 else 1.0
        return ItemTreino(ex.id, series, max(1, (ex.base * p.nivel.fator * fator).roundToInt()))
    }
}
