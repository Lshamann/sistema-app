package com.sistema.cacador.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.time.LocalDate
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------------
// Plano: o arquivo que o Claude devolve e o app importa  (formato "sistema-plano", versão 1)
// ---------------------------------------------------------------------------------------------

@Serializable
data class ItemArquivo(
    /** id da biblioteca (ex.: "supino"). Pode faltar se "nome" vier preenchido. */
    val exercicio: String? = null,
    val nome: String? = null,
    /** "forca", "cardio" ou "mobilidade" */
    val tipo: String? = null,
    /** músculo -> peso de 0 a 1 (1 = principal). Nomes iguais aos do corpo 3D. */
    val musculos: Map<String, Double>? = null,
    /** "reps", "s" ou "min" */
    val unidade: String? = null,
    val series: Int = 1,
    val alvo: Int,
    /** texto livre, ex.: "40 kg", "elástico forte", "RPE 8" */
    val carga: String? = null,
    val descansoSeg: Int? = null,
    val dica: String? = null,
    /** id de um tutorial do app (lista no guia do formato) */
    val tutorial: String? = null,
    /** cardio intervalado: {aquecimentoMin, forteSeg, leveSeg, vezes, desaquecimentoMin} */
    val intervalos: Intervalos? = null
)

@Serializable
data class TreinoArquivo(
    val nome: String,
    val foco: String = "",
    val rank: String = "E",
    val dia: String? = null,
    val notas: String? = null,
    val itens: List<ItemArquivo>
)

@Serializable
data class PlanoArquivo(
    val formato: String = "sistema-plano",
    val versao: Int = 1,
    val autor: String = "Claude",
    val criadoEm: String? = null,
    val validoAte: String? = null,
    val notas: String? = null,
    val missao: List<ItemArquivo> = emptyList(),
    val treinos: List<TreinoArquivo>
)

sealed class Leitura {
    data class Ok(val plano: Plano, val avisos: List<String>) : Leitura()
    data class Erro(val motivo: String) : Leitura()
}

// ---------------------------------------------------------------------------------------------
// Relatório: o arquivo que o app exporta para o Claude analisar  (formato "sistema-relatorio")
// ---------------------------------------------------------------------------------------------

@Serializable
data class PerfilRelatorio(
    val idade: Int,
    val pesoKg: Double,
    val alturaCm: Int,
    val imc: Double,
    val nivel: String,
    val objetivo: String,
    val local: String,
    val equipamentos: List<String>,
    val diasPorSemana: Int
)

@Serializable
data class JogadorRelatorio(
    val nivel: Int,
    val rank: String,
    val titulo: String,
    val atributos: Atributos,
    val sequenciaMissao: Int
)

@Serializable
data class SaudeRelatorio(
    val conectado: Boolean,
    val passosPorDia: Map<String, Long>,
    val cardioUltimos7DiasMin: Long,
    val sonoUltimaNoiteHoras: Double? = null
)

@Serializable
data class RelatorioArquivo(
    val formato: String = "sistema-relatorio",
    val versao: Int = 1,
    val geradoEm: String,
    val comentarioDoJogador: String,
    val perfil: PerfilRelatorio,
    val jogador: JogadorRelatorio,
    val missoesConcluidasUltimos30Dias: Int,
    val historico: List<RegistroTreino>,
    val bosses: List<BossTentativa>,
    val cargaMuscularAtual: Map<String, Int>,
    val saude: SaudeRelatorio,
    val planoAtual: PlanoArquivo? = null,
    val exerciciosDaBiblioteca: List<String>,
    val musculosValidos: List<String>,
    val tutoriaisDisponiveis: List<String> = emptyList(),
    /** pesagens (mais antiga primeiro), do app e do Health Connect */
    val historicoPeso: List<RegistroPeso> = emptyList(),
    val comoResponder: String
)

@OptIn(ExperimentalSerializationApi::class)
object Arquivos {

    private val leitor = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
    private val escritor = Json { prettyPrint = true; encodeDefaults = true; explicitNulls = false }

    private const val COMO_RESPONDER =
        "Para o Claude: analise este relatório e responda com um JSON no formato \"sistema-plano\" versão 1: " +
            "{formato, versao, autor, criadoEm, validoAte, notas, missao: [item], treinos: [{nome, foco, rank, dia, notas, itens: [item]}]}. " +
            "Cada item: {exercicio (id da lista exerciciosDaBiblioteca) OU nome + tipo (forca|cardio|mobilidade) + musculos (nomes de musculosValidos, peso 0 a 1), " +
            "unidade (reps|s|min), series, alvo, carga, descansoSeg, dica, tutorial (id da lista tutoriaisDisponiveis, opcional), " +
            "intervalos (opcional, cardio em min: {aquecimentoMin, forteSeg, leveSeg, vezes, desaquecimentoMin})}. Até 7 treinos, até 15 itens cada. " +
            "A missão diária tem 3 a 5 itens curtos. O jogador importa o JSON no app em Dungeons › Receber plano."

    // ---------------- ler plano ----------------

    fun lerPlano(texto: String): Leitura {
        val ini = texto.indexOf('{')
        val fim = texto.lastIndexOf('}')
        if (ini < 0 || fim <= ini) return Leitura.Erro("Não encontrei um plano no texto. O plano começa com { e termina com }.")
        val arq = try {
            leitor.decodeFromString<PlanoArquivo>(texto.substring(ini, fim + 1))
        } catch (e: Exception) {
            return Leitura.Erro("O texto não está no formato de plano do Sistema.\n${e.message?.take(200) ?: ""}")
        }
        if (arq.formato != "sistema-plano") {
            return Leitura.Erro("Este arquivo é do tipo \"${arq.formato}\", não um plano. O relatório é para enviar ao Claude, não para importar.")
        }
        if (arq.versao > 1) return Leitura.Erro("Este plano usa a versão ${arq.versao} do formato. Atualize o app.")
        if (arq.treinos.isEmpty()) return Leitura.Erro("O plano não tem nenhum treino.")

        val avisos = mutableListOf<String>()

        fun converter(a: ItemArquivo, onde: String): ItemTreino? {
            val id = a.exercicio?.trim()?.takeIf { it.isNotEmpty() }
            val conhecido = id != null && Biblioteca.existe(id)
            val nome = a.nome?.trim()?.takeIf { it.isNotEmpty() }
            if (!conhecido && nome == null) {
                avisos += "$onde: o exercício \"${id ?: "?"}\" não existe na biblioteca e veio sem nome. Ficou de fora."
                return null
            }
            val musculos = a.musculos?.let { m ->
                val invalidos = m.keys.filter { it !in MUSCULOS }
                if (invalidos.isNotEmpty()) avisos += "$onde: músculos desconhecidos ignorados (${invalidos.joinToString()})."
                m.filterKeys { it in MUSCULOS }.mapValues { it.value.coerceIn(0.0, 1.0) }
            }
            if (!conhecido && musculos.isNullOrEmpty()) {
                avisos += "$onde: \"$nome\" veio sem músculos, então não aparece no mapa do corpo."
            }
            return ItemTreino(
                exId = if (conhecido) id!! else "custom_" + slug(nome!!),
                series = a.series.coerceIn(1, 10),
                alvo = a.alvo.coerceIn(1, 1000),
                nome = nome,
                musculos = musculos,
                tipo = tipo(a.tipo),
                unidade = unidade(a.unidade),
                dica = a.dica?.takeIf { it.isNotBlank() },
                carga = a.carga?.takeIf { it.isNotBlank() },
                descansoSeg = a.descansoSeg?.coerceIn(0, 600),
                tutorial = a.tutorial?.trim()?.takeIf { it.isNotEmpty() },
                intervalos = a.intervalos?.let { iv ->
                    Intervalos(
                        aquecimentoMin = iv.aquecimentoMin.coerceIn(0, 30),
                        forteSeg = iv.forteSeg.coerceIn(5, 600),
                        leveSeg = iv.leveSeg.coerceIn(5, 600),
                        vezes = iv.vezes.coerceIn(1, 30),
                        desaquecimentoMin = iv.desaquecimentoMin.coerceIn(0, 30)
                    )
                }
            )
        }

        if (arq.treinos.size > 7) avisos += "O plano tinha ${arq.treinos.size} treinos. Ficaram os 7 primeiros."
        val treinos = arq.treinos.take(7).mapIndexedNotNull { i, t ->
            if (t.itens.size > 15) avisos += "${t.nome}: só os 15 primeiros exercícios entraram."
            val itens = t.itens.take(15).mapIndexedNotNull { j, a -> converter(a, "${t.nome}, item ${j + 1}") }
            if (itens.isEmpty()) {
                avisos += "${t.nome}: nenhum exercício válido. O treino ficou de fora."
                null
            } else Treino(
                id = "c$i",
                nome = t.nome.ifBlank { "Treino ${i + 1}" },
                foco = t.foco,
                rank = t.rank.uppercase().takeIf { it in Jogo.RANKS } ?: "E",
                itens = itens,
                dia = t.dia?.takeIf { it.isNotBlank() },
                notas = t.notas?.takeIf { it.isNotBlank() }
            )
        }
        if (treinos.isEmpty()) return Leitura.Erro("Nenhum treino do plano tinha exercícios válidos.\n" + avisos.joinToString("\n"))

        val missao = arq.missao.take(6).mapIndexedNotNull { j, a -> converter(a, "Missão diária, item ${j + 1}") }
        if (arq.missao.isEmpty()) avisos += "O plano não trouxe missão diária. A atual continua valendo."

        val plano = Plano(
            treinos = treinos,
            missao = missao,
            autor = arq.autor.ifBlank { "Claude" },
            criadoEm = arq.criadoEm ?: LocalDate.now().toString(),
            validoAte = arq.validoAte,
            notas = arq.notas?.takeIf { it.isNotBlank() }
        )
        return Leitura.Ok(plano, avisos)
    }

    private fun tipo(s: String?): Tipo? = when (s?.trim()?.lowercase()?.replace("ç", "c")) {
        "forca" -> Tipo.FORCA
        "cardio" -> Tipo.CARDIO
        "mobilidade" -> Tipo.MOBILIDADE
        else -> null
    }

    private fun unidade(s: String?): Unidade? = when (s?.trim()?.lowercase()) {
        "reps", "rep", "repeticoes", "repetições" -> Unidade.REPS
        "s", "seg", "segundos" -> Unidade.SEG
        "min", "minutos" -> Unidade.MIN
        else -> null
    }

    private fun slug(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)

    // ---------------- escrever ----------------

    fun paraArquivo(p: Plano): PlanoArquivo = PlanoArquivo(
        autor = p.autor,
        criadoEm = p.criadoEm.ifBlank { null },
        validoAte = p.validoAte,
        notas = p.notas,
        missao = p.missao.map { itemArquivo(it) },
        treinos = p.treinos.map { t -> TreinoArquivo(t.nome, t.foco, t.rank, t.dia, t.notas, t.itens.map { itemArquivo(it) }) }
    )

    private fun itemArquivo(i: ItemTreino): ItemArquivo {
        val ex = Biblioteca.resolver(i)
        val daBiblioteca = Biblioteca.existe(i.exId)
        return ItemArquivo(
            exercicio = if (daBiblioteca) i.exId else null,
            nome = ex.nome,
            tipo = if (daBiblioteca) null else ex.tipo.name.lowercase(),
            musculos = if (daBiblioteca) null else ex.musculos,
            unidade = ex.unidade.sufixo,
            series = i.series,
            alvo = i.alvo,
            carga = i.carga,
            descansoSeg = i.descansoSeg,
            dica = i.dica,
            tutorial = i.tutorial,
            intervalos = i.intervalos
        )
    }

    fun planoJson(p: Plano): String = escritor.encodeToString(paraArquivo(p))

    fun relatorio(e: Estado, comentario: String, saudeConectada: Boolean, tutoriais: List<String> = emptyList()): String {
        val perfil = e.perfil ?: error("Sem perfil")
        val hoje = LocalDate.now()
        val limite30 = hoje.minusDays(30).toString()
        val rel = RelatorioArquivo(
            geradoEm = hoje.toString(),
            comentarioDoJogador = comentario.trim(),
            perfil = PerfilRelatorio(
                idade = perfil.idade,
                pesoKg = e.pesos.lastOrNull()?.kg ?: perfil.pesoKg,
                alturaCm = perfil.alturaCm,
                imc = (perfil.imc * 10).roundToInt() / 10.0,
                nivel = perfil.nivel.rotulo,
                objetivo = perfil.objetivo.rotulo,
                local = perfil.local.rotulo,
                equipamentos = perfil.equipamentos.map { it.rotulo }.ifEmpty { listOf("nenhum (só o peso do corpo)") },
                diasPorSemana = perfil.diasPorSemana
            ),
            jogador = JogadorRelatorio(e.nivel, Jogo.rank(e), Jogo.titulo(e), e.atributos, e.sequencia),
            missoesConcluidasUltimos30Dias = e.missoesConcluidas.count { it >= limite30 },
            historico = e.historico.takeLast(40),
            bosses = e.bosses.takeLast(6),
            cargaMuscularAtual = Jogo.cargaAtual(e).filterValues { it > 0 },
            saude = SaudeRelatorio(
                conectado = saudeConectada,
                passosPorDia = e.passos7d.toSortedMap(),
                cardioUltimos7DiasMin = e.cardioSemanaMin,
                sonoUltimaNoiteHoras = if (e.sonoUltimaNoiteMin > 0) (e.sonoUltimaNoiteMin / 6.0).roundToInt() / 10.0 else null
            ),
            planoAtual = e.plano?.let { paraArquivo(it) },
            exerciciosDaBiblioteca = GeradorPlano.disponiveis(perfil).map { "${it.id}: ${it.nome} (${it.tipo.name.lowercase()}, ${it.unidade.sufixo})" },
            musculosValidos = MUSCULOS,
            tutoriaisDisponiveis = tutoriais,
            historicoPeso = e.pesos.takeLast(30),
            comoResponder = COMO_RESPONDER
        )
        return escritor.encodeToString(rel)
    }
}
