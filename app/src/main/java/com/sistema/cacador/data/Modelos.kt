package com.sistema.cacador.data

import kotlinx.serialization.Serializable

/** Os 14 músculos que o corpo 3D mostra. Os nomes precisam bater com os da página do corpo. */
val MUSCULOS = listOf(
    "Peitoral", "Ombros", "Tríceps", "Bíceps", "Antebraços", "Trapézio", "Dorsais",
    "Lombar", "Abdômen", "Glúteos", "Quadríceps", "Posteriores", "Panturrilhas", "Canelas"
)

@Serializable
enum class Local(val rotulo: String) { CASA("Casa"), ACADEMIA("Academia") }

@Serializable
enum class Nivel(val rotulo: String, val fator: Double, val series: Int) {
    INICIANTE("Iniciante", 0.7, 2),
    INTERMEDIARIO("Intermediário", 1.0, 3),
    AVANCADO("Avançado", 1.3, 4)
}

@Serializable
enum class Objetivo(val rotulo: String) {
    FORCA("Força e músculo"),
    EMAGRECER("Emagrecer"),
    CONDICIONAMENTO("Condicionamento")
}

@Serializable
enum class Equip(val rotulo: String, val soAcademia: Boolean = false) {
    HALTERES("Halteres"),
    BARRA_FIXA("Barra fixa"),
    ELASTICO("Elástico"),
    KETTLEBELL("Kettlebell"),
    CORDA("Corda de pular"),
    BICICLETA("Bicicleta ergométrica"),
    HAND_GRIP("Hand grip"),
    ESTEIRA("Esteira"),
    BARRA_ANILHAS("Barra e anilhas", true),
    MAQUINAS("Máquinas", true),
    POLIA("Polia / cross", true)
}

@Serializable
enum class Tipo { FORCA, CARDIO, MOBILIDADE }

/** Treino intervalado (bicicleta, por exemplo): aquecimento, N vezes forte/leve, desaquecimento. */
@Serializable
data class Intervalos(
    val aquecimentoMin: Int = 0,
    val forteSeg: Int,
    val leveSeg: Int,
    val vezes: Int,
    val desaquecimentoMin: Int = 0
) {
    val totalSeg: Int get() = aquecimentoMin * 60 + vezes * (forteSeg + leveSeg) + desaquecimentoMin * 60

    /** As fases em ordem: nome e duração em segundos. */
    fun fases(): List<Pair<String, Int>> = buildList {
        if (aquecimentoMin > 0) add("Aquecimento" to aquecimentoMin * 60)
        repeat(vezes) { k ->
            add("Forte ${k + 1}/$vezes" to forteSeg)
            add("Leve ${k + 1}/$vezes" to leveSeg)
        }
        if (desaquecimentoMin > 0) add("Desaquecimento" to desaquecimentoMin * 60)
    }
}

@Serializable
enum class Unidade(val sufixo: String) { REPS("reps"), SEG("s"), MIN("min") }

data class Exercicio(
    val id: String,
    val nome: String,
    val tipo: Tipo,
    /** músculo -> peso (1.0 = principal) */
    val musculos: Map<String, Double>,
    /** precisa de UM destes equipamentos; vazio = só o corpo */
    val requer: Set<Equip> = emptySet(),
    val impacto: Boolean = false,
    val unidade: Unidade = Unidade.REPS,
    /** alvo por série para nível intermediário */
    val base: Int,
    val dica: String = ""
)

@Serializable
data class Perfil(
    val nome: String,
    val idade: Int,
    val pesoKg: Double,
    val alturaCm: Int,
    val nivel: Nivel,
    val objetivo: Objetivo,
    val local: Local,
    val equipamentos: Set<Equip>,
    val diasPorSemana: Int
) {
    val imc: Double get() = pesoKg / ((alturaCm / 100.0) * (alturaCm / 100.0))
    /** Evita exercícios de impacto (saltos, corrida) para proteger joelhos e tornozelos */
    val baixoImpacto: Boolean get() = imc >= 30.0 || idade >= 55
}

/**
 * Um exercício dentro de um treino. exId aponta para a Biblioteca; os campos opcionais permitem
 * exercícios que não estão nela (planos passados pelo Claude) ou ajustes como carga e descanso.
 */
@Serializable
data class ItemTreino(
    val exId: String,
    val series: Int,
    val alvo: Int,
    val nome: String? = null,
    val musculos: Map<String, Double>? = null,
    val tipo: Tipo? = null,
    val unidade: Unidade? = null,
    val dica: String? = null,
    val carga: String? = null,
    val descansoSeg: Int? = null,
    /** id do tutorial (ver assets/tutoriais); se faltar, usa o exId */
    val tutorial: String? = null,
    /** cardio intervalado: o cronômetro da dungeon conduz as fases */
    val intervalos: Intervalos? = null
)

/** Uma série registrada na dungeon: reps (ou segundos/minutos) feitas de verdade e a carga usada. */
@Serializable
data class SerieFeita(val valor: Int, val carga: String? = null)

@Serializable
data class Treino(
    val id: String,
    val nome: String,
    val foco: String,
    val rank: String,
    val itens: List<ItemTreino>,
    val dia: String? = null,
    val notas: String? = null
)

const val AUTOR_AUTOMATICO = "Sistema (automático)"

@Serializable
data class Plano(
    val treinos: List<Treino>,
    val missao: List<ItemTreino>,
    val autor: String = AUTOR_AUTOMATICO,
    val criadoEm: String = "",
    val validoAte: String? = null,
    val notas: String? = null
)

/** Um treino feito: dungeon do app ou sessão importada do Health Connect. Vai no relatório. */
@Serializable
data class RegistroTreino(
    val data: String,
    val nome: String,
    val origem: String,
    val minutos: Long,
    val itens: List<String> = emptyList(),
    val completo: Boolean = true,
    /** id do exercício -> o que foi feito em cada série (para mostrar "última vez" e sugerir progressão) */
    val desempenho: Map<String, List<Int>> = emptyMap()
)

/** Uma pesagem. origem: "app" ou o app de saúde de onde veio. */
@Serializable
data class RegistroPeso(val data: String, val kg: Double, val origem: String = "app")

@Serializable
data class Atributos(val forca: Int = 1, val energia: Int = 1, val agilidade: Int = 1, val vitalidade: Int = 1)

@Serializable
data class Carga(val musculo: String, val valor: Double, val quando: Long)

@Serializable
data class BossTentativa(val mes: String, val flexoes: Int, val agachamentos: Int, val pranchaSeg: Int, val vitoria: Boolean)

@Serializable
data class Mensagem(val quando: Long, val texto: String)

@Serializable
data class Estado(
    val perfil: Perfil? = null,
    val perfilAnterior: Perfil? = null,
    val plano: Plano? = null,
    val planoAnterior: Plano? = null,
    val xp: Long = 0,
    val nivel: Int = 1,
    val atributos: Atributos = Atributos(),
    // missão diária
    val missaoDia: String = "",
    val missaoFeitos: Set<Int> = emptySet(),
    val sequencia: Int = 0,
    val ultimaMissao: String = "",
    val missoesConcluidas: List<String> = emptyList(),
    val historico: List<RegistroTreino> = emptyList(),
    // corpo
    val cargas: List<Carga> = emptyList(),
    // dungeon em andamento
    val treinoAtivo: String? = null,
    val treinoInicio: Long = 0,
    val treinoFeitos: Set<Int> = emptySet(),
    val treinoSeries: Map<Int, List<SerieFeita>> = emptyMap(),
    // boss
    val bosses: List<BossTentativa> = emptyList(),
    val bossesVencidos: Int = 0,
    // saúde
    val processados: List<String> = emptyList(),
    val passosPremiados: Set<String> = emptySet(),
    val passosHoje: Long = 0,
    val passos7d: Map<String, Long> = emptyMap(),
    val sonoUltimaNoiteMin: Long = 0,
    val cardioSemanaMin: Long = 0,
    val ultimaSync: Long = 0,
    // lembrete diário da missão
    val lembreteAtivo: Boolean = false,
    val lembreteHora: Int = 19,
    // registro do Sistema
    val mensagens: List<Mensagem> = emptyList(),
    // peso corporal
    val pesos: List<RegistroPeso> = emptyList(),
    val pesoPremiado: String = ""
)
