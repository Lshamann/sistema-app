package com.sistema.cacador.data

import com.sistema.cacador.data.Equip.*
import com.sistema.cacador.data.Tipo.*
import com.sistema.cacador.data.Unidade.*

object Biblioteca {

    val todos: List<Exercicio> = listOf(
        // ---- só o corpo ----
        Exercicio("flexao", "Flexão", FORCA, mapOf("Peitoral" to 1.0, "Tríceps" to 0.6, "Ombros" to 0.5, "Abdômen" to 0.2), base = 12,
            dica = "Corpo reto da cabeça aos pés. Se precisar, apoie os joelhos."),
        Exercicio("flexao_diamante", "Flexão diamante", FORCA, mapOf("Tríceps" to 1.0, "Peitoral" to 0.6, "Ombros" to 0.3), base = 10,
            dica = "Mãos juntas formando um losango embaixo do peito."),
        Exercicio("flexao_pike", "Flexão pike", FORCA, mapOf("Ombros" to 1.0, "Tríceps" to 0.5, "Trapézio" to 0.3), base = 8,
            dica = "Quadril alto, formando um V invertido. Desça a cabeça entre as mãos."),
        Exercicio("mergulho_cadeira", "Mergulho na cadeira", FORCA, mapOf("Tríceps" to 1.0, "Peitoral" to 0.4, "Ombros" to 0.3), base = 12,
            dica = "Use uma cadeira firme encostada na parede."),
        Exercicio("agachamento", "Agachamento livre", FORCA, mapOf("Quadríceps" to 1.0, "Glúteos" to 0.8, "Posteriores" to 0.3, "Lombar" to 0.2), base = 15,
            dica = "Joelhos na direção dos pés, peito aberto."),
        Exercicio("afundo", "Afundo", FORCA, mapOf("Quadríceps" to 1.0, "Glúteos" to 0.9, "Posteriores" to 0.4), base = 10,
            dica = "Alvo por perna. Joelho de trás quase encosta no chão."),
        Exercicio("ponte", "Ponte de glúteo", FORCA, mapOf("Glúteos" to 1.0, "Posteriores" to 0.6, "Lombar" to 0.3), base = 15),
        Exercicio("panturrilha", "Elevação de panturrilha", FORCA, mapOf("Panturrilhas" to 1.0), base = 20),
        Exercicio("prancha", "Prancha", FORCA, mapOf("Abdômen" to 1.0, "Ombros" to 0.3, "Lombar" to 0.3), unidade = SEG, base = 40),
        Exercicio("abdominal", "Abdominal", FORCA, mapOf("Abdômen" to 1.0), base = 20),
        Exercicio("superman", "Superman", FORCA, mapOf("Lombar" to 1.0, "Glúteos" to 0.4, "Trapézio" to 0.3), base = 15),
        Exercicio("burpee", "Burpee", CARDIO, mapOf("Quadríceps" to 0.5, "Peitoral" to 0.4, "Ombros" to 0.3, "Abdômen" to 0.3), impacto = true, base = 10),
        Exercicio("polichinelo", "Polichinelo", CARDIO, mapOf("Panturrilhas" to 0.5, "Ombros" to 0.3), impacto = true, unidade = SEG, base = 45),
        Exercicio("corrida", "Corrida", CARDIO, mapOf("Quadríceps" to 0.6, "Panturrilhas" to 0.8, "Canelas" to 0.5, "Posteriores" to 0.4), impacto = true, unidade = MIN, base = 15),
        Exercicio("caminhada", "Caminhada rápida", CARDIO, mapOf("Panturrilhas" to 0.4, "Quadríceps" to 0.3, "Canelas" to 0.4), unidade = MIN, base = 20),
        Exercicio("alongamento", "Alongamento completo", MOBILIDADE, emptyMap(), unidade = MIN, base = 8),
        Exercicio("mobilidade_quadril", "Mobilidade de quadril", MOBILIDADE, mapOf("Glúteos" to 0.2), unidade = MIN, base = 5),

        // ---- barra fixa ----
        Exercicio("barra", "Barra fixa", FORCA, mapOf("Dorsais" to 1.0, "Bíceps" to 0.7, "Antebraços" to 0.5, "Trapézio" to 0.3), setOf(BARRA_FIXA), base = 6,
            dica = "Se ainda não sobe, faça só a descida bem devagar."),
        Exercicio("barra_supinada", "Barra supinada", FORCA, mapOf("Bíceps" to 1.0, "Dorsais" to 0.8, "Antebraços" to 0.5), setOf(BARRA_FIXA), base = 6),
        Exercicio("elevacao_pernas", "Elevação de pernas na barra", FORCA, mapOf("Abdômen" to 1.0, "Antebraços" to 0.4), setOf(BARRA_FIXA), base = 10),

        // ---- halteres / kettlebell / elástico / corda ----
        Exercicio("rosca", "Rosca direta", FORCA, mapOf("Bíceps" to 1.0, "Antebraços" to 0.5), setOf(HALTERES), base = 12),
        Exercicio("remada_halter", "Remada unilateral", FORCA, mapOf("Dorsais" to 1.0, "Bíceps" to 0.4, "Trapézio" to 0.4), setOf(HALTERES, KETTLEBELL), base = 12),
        Exercicio("desenvolvimento_halter", "Desenvolvimento com halteres", FORCA, mapOf("Ombros" to 1.0, "Tríceps" to 0.5, "Trapézio" to 0.3), setOf(HALTERES), base = 10),
        Exercicio("stiff", "Stiff", FORCA, mapOf("Posteriores" to 1.0, "Glúteos" to 0.7, "Lombar" to 0.5), setOf(HALTERES, KETTLEBELL, BARRA_ANILHAS), base = 12,
            dica = "Coluna reta, desça o peso rente às pernas."),
        Exercicio("encolhimento", "Encolhimento", FORCA, mapOf("Trapézio" to 1.0, "Antebraços" to 0.4), setOf(HALTERES, BARRA_ANILHAS), base = 15),
        Exercicio("goblet", "Agachamento goblet", FORCA, mapOf("Quadríceps" to 1.0, "Glúteos" to 0.7, "Abdômen" to 0.3), setOf(HALTERES, KETTLEBELL), base = 12),
        Exercicio("supino_halter", "Supino com halteres", FORCA, mapOf("Peitoral" to 1.0, "Tríceps" to 0.5, "Ombros" to 0.4), setOf(HALTERES), base = 10),
        Exercicio("swing", "Kettlebell swing", FORCA, mapOf("Glúteos" to 1.0, "Posteriores" to 0.8, "Lombar" to 0.5, "Ombros" to 0.2), setOf(KETTLEBELL), base = 15),
        Exercicio("remada_elastico", "Remada com elástico", FORCA, mapOf("Dorsais" to 1.0, "Bíceps" to 0.4), setOf(ELASTICO), base = 15),
        Exercicio("face_pull", "Face pull com elástico", FORCA, mapOf("Trapézio" to 0.8, "Ombros" to 0.7), setOf(ELASTICO, POLIA), base = 15),
        Exercicio("hand_grip", "Hand grip", FORCA, mapOf("Antebraços" to 1.0), setOf(HAND_GRIP), base = 12,
            dica = "Alvo por mão. Feche até o fim, segure 1 s e abra devagar."),
        Exercicio("hand_grip_isometrico", "Hand grip isométrico", FORCA, mapOf("Antebraços" to 1.0), setOf(HAND_GRIP), unidade = SEG, base = 20,
            dica = "Alvo por mão. Feche e segure fechado."),
        Exercicio("pular_corda", "Pular corda", CARDIO, mapOf("Panturrilhas" to 1.0, "Ombros" to 0.3, "Antebraços" to 0.3), setOf(CORDA), impacto = true, unidade = SEG, base = 60),

        // ---- academia ----
        Exercicio("supino", "Supino reto", FORCA, mapOf("Peitoral" to 1.0, "Tríceps" to 0.6, "Ombros" to 0.5), setOf(BARRA_ANILHAS), base = 10),
        Exercicio("agachamento_barra", "Agachamento com barra", FORCA, mapOf("Quadríceps" to 1.0, "Glúteos" to 0.8, "Lombar" to 0.4, "Posteriores" to 0.3), setOf(BARRA_ANILHAS), base = 8),
        Exercicio("terra", "Levantamento terra", FORCA, mapOf("Posteriores" to 1.0, "Glúteos" to 0.9, "Lombar" to 0.9, "Trapézio" to 0.5, "Antebraços" to 0.5, "Dorsais" to 0.4), setOf(BARRA_ANILHAS), base = 6,
            dica = "Comece leve e aprenda o movimento antes de subir a carga."),
        Exercicio("remada_curvada", "Remada curvada", FORCA, mapOf("Dorsais" to 1.0, "Trapézio" to 0.5, "Bíceps" to 0.4, "Lombar" to 0.3), setOf(BARRA_ANILHAS), base = 10),
        Exercicio("desenvolvimento_barra", "Desenvolvimento militar", FORCA, mapOf("Ombros" to 1.0, "Tríceps" to 0.5), setOf(BARRA_ANILHAS), base = 8),
        Exercicio("leg_press", "Leg press", FORCA, mapOf("Quadríceps" to 1.0, "Glúteos" to 0.6), setOf(MAQUINAS), base = 12),
        Exercicio("mesa_flexora", "Mesa flexora", FORCA, mapOf("Posteriores" to 1.0), setOf(MAQUINAS), base = 12),
        Exercicio("panturrilha_maquina", "Panturrilha na máquina", FORCA, mapOf("Panturrilhas" to 1.0), setOf(MAQUINAS), base = 15),
        Exercicio("puxada", "Puxada na polia", FORCA, mapOf("Dorsais" to 1.0, "Bíceps" to 0.5), setOf(POLIA), base = 12),
        Exercicio("triceps_polia", "Tríceps na polia", FORCA, mapOf("Tríceps" to 1.0), setOf(POLIA), base = 12),
        Exercicio("esteira", "Esteira", CARDIO, mapOf("Quadríceps" to 0.5, "Panturrilhas" to 0.7, "Canelas" to 0.4), setOf(ESTEIRA), impacto = true, unidade = MIN, base = 20),
        Exercicio("bicicleta", "Bicicleta", CARDIO, mapOf("Quadríceps" to 0.8, "Panturrilhas" to 0.4, "Glúteos" to 0.3), setOf(BICICLETA), unidade = MIN, base = 20)
    )

    private val porId = todos.associateBy { it.id }

    fun existe(id: String): Boolean = id in porId

    fun ex(id: String): Exercicio = porId[id] ?: error("Exercício desconhecido: $id")

    /** Junta o exercício da biblioteca (se houver) com o que o plano personalizou. */
    fun resolver(item: ItemTreino): Exercicio {
        val base = porId[item.exId]
        return Exercicio(
            id = item.exId,
            nome = item.nome ?: base?.nome ?: item.exId,
            tipo = item.tipo ?: base?.tipo ?: Tipo.FORCA,
            musculos = item.musculos?.filterKeys { it in MUSCULOS } ?: base?.musculos ?: emptyMap(),
            requer = base?.requer ?: emptySet(),
            impacto = base?.impacto ?: false,
            unidade = item.unidade ?: base?.unidade ?: Unidade.REPS,
            base = base?.base ?: item.alvo,
            dica = item.dica ?: base?.dica ?: ""
        )
    }
}
