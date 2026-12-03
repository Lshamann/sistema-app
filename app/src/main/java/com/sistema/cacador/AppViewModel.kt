package com.sistema.cacador

import android.app.Application
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sistema.cacador.data.*
import com.sistema.cacador.lembrete.Lembretes
import com.sistema.cacador.saude.SaudeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min

data class Evento(val titulo: String, val linha: String, val detalhe: String)

data class SaudeStatus(
    val disponibilidade: Int = -1,
    val concedidas: Set<String> = emptySet(),
    val sincronizando: Boolean = false,
    val erro: String? = null
) {
    val disponivel get() = disponibilidade == HealthConnectClient.SDK_AVAILABLE
    val precisaAtualizar get() = disponibilidade == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED
}

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    private val repo = Repositorio(app)
    val saude = SaudeManager(app)

    private val _estado = MutableStateFlow(repo.carregar())
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private val _saude = MutableStateFlow(SaudeStatus())
    val saudeStatus: StateFlow<SaudeStatus> = _saude.asStateFlow()

    /** Plano recebido esperando a pessoa aceitar (ou o erro de leitura). */
    private val _previa = MutableStateFlow<Leitura?>(null)
    val previa: StateFlow<Leitura?> = _previa.asStateFlow()

    /** Level up ou promoção de rank, para a janela animada. */
    private val _evento = MutableStateFlow<Evento?>(null)
    val evento: StateFlow<Evento?> = _evento.asStateFlow()

    init {
        atualizar { verificarDia(it) }
        if (_estado.value.lembreteAtivo) Lembretes.agendar(app, _estado.value.lembreteHora)
        viewModelScope.launch { checarSaude(sincronizar = true) }
    }

    private fun atualizar(f: (Estado) -> Estado) {
        val antes = _estado.value
        _estado.update(f)
        val depois = _estado.value
        repo.salvar(depois)
        detectarEvento(antes, depois)
    }

    private fun hoje(): String = LocalDate.now().toString()

    /** Abre o dia: zera a missão e aplica a penalidade leve se ontem passou em branco. */
    private fun verificarDia(e: Estado): Estado {
        val hoje = hoje()
        if (e.missaoDia == hoje) return e
        var s = e.copy(missaoDia = hoje, missaoFeitos = emptySet())
        val ontem = LocalDate.now().minusDays(1).toString()
        if (s.sequencia > 0 && s.ultimaMissao != ontem && s.ultimaMissao != hoje) {
            s = Jogo.msg(s.copy(sequencia = 0), "[PENALIDADE] A missão diária não foi cumprida. Bônus de sequência perdido.")
        }
        if (s.perfil != null) s = Jogo.msg(s, "[MISSÃO DIÁRIA DISPONÍVEL] Preparação para se tornar forte.")
        return s
    }

    fun aoVoltar() {
        atualizar { verificarDia(it) }
        viewModelScope.launch { checarSaude(sincronizar = true) }
    }

    // ---------------- cadastro ----------------

    fun criarPerfil(p: Perfil) = atualizar { e ->
        val novo = e.perfilAnterior == null && e.plano == null
        var s = e.copy(perfil = p, perfilAnterior = null, plano = GeradorPlano.gerar(p), planoAnterior = e.plano, treinoAtivo = null)
        s = Jogo.msg(s, if (novo) "[SISTEMA] Jogador registrado. Bem-vindo, ${p.nome}." else "[SISTEMA] Plano recalculado.")
        verificarDia(s)
    }

    fun refazerCadastro() = atualizar { it.copy(perfilAnterior = it.perfil, perfil = null) }

    // ---------------- missão diária ----------------

    fun marcarMissao(i: Int) = atualizar { e ->
        val plano = e.plano ?: return@atualizar e
        if (e.ultimaMissao == hoje()) return@atualizar e
        val feitos = if (i in e.missaoFeitos) e.missaoFeitos - i else e.missaoFeitos + i
        var s = e.copy(missaoFeitos = feitos)
        if (feitos.size == plano.missao.size) {
            val seq = e.sequencia + 1
            val xp = 100L + 10L * min(seq, 10)
            plano.missao.forEach { item ->
                val ex = Biblioteca.resolver(item)
                val series = if (ex.unidade == Unidade.MIN) item.alvo / 10.0 else Jogo.alvoMissao(item, e.nivel) / 12.0
                s = Jogo.aplicarCarga(s, ex.musculos, series)
            }
            s = s.copy(sequencia = seq, ultimaMissao = hoje(), missoesConcluidas = (s.missoesConcluidas + hoje()).takeLast(90),
                atributos = s.atributos.copy(forca = s.atributos.forca + 1, energia = s.atributos.energia + 1))
            s = Jogo.msg(s, "[MISSÃO CONCLUÍDA] +$xp XP · Força +1 · Energia +1 · Sequência de $seq dia(s).")
            s = Jogo.ganharXp(s, xp)
        }
        s
    }

    // ---------------- dungeons ----------------

    fun entrarDungeon(id: String) = atualizar {
        it.copy(treinoAtivo = id, treinoInicio = System.currentTimeMillis(), treinoFeitos = emptySet(), treinoSeries = emptyMap())
    }

    fun marcarDungeon(i: Int) = atualizar { e ->
        e.copy(treinoFeitos = if (i in e.treinoFeitos) e.treinoFeitos - i else e.treinoFeitos + i)
    }

    fun abandonarDungeon() = atualizar { it.copy(treinoAtivo = null, treinoFeitos = emptySet(), treinoSeries = emptyMap()) }

    fun registrarSerie(i: Int, valor: Int, carga: String?) = atualizar { e ->
        val treino = e.plano?.treinos?.firstOrNull { it.id == e.treinoAtivo } ?: return@atualizar e
        val item = treino.itens.getOrNull(i) ?: return@atualizar e
        val lista = (e.treinoSeries[i] ?: emptyList()) + SerieFeita(valor, carga)
        e.copy(
            treinoSeries = e.treinoSeries + (i to lista),
            treinoFeitos = if (lista.size >= item.series) e.treinoFeitos + i else e.treinoFeitos
        )
    }

    fun desfazerSerie(i: Int) = atualizar { e ->
        val lista = e.treinoSeries[i]?.dropLast(1) ?: return@atualizar e
        e.copy(
            treinoSeries = if (lista.isEmpty()) e.treinoSeries - i else e.treinoSeries + (i to lista),
            treinoFeitos = e.treinoFeitos - i
        )
    }

    fun concluirDungeon() {
        val e = _estado.value
        val treino = e.plano?.treinos?.firstOrNull { it.id == e.treinoAtivo } ?: return
        val feitosIdx = e.treinoSeries.filterValues { it.isNotEmpty() }.keys.ifEmpty { e.treinoFeitos }
        if (feitosIdx.isEmpty()) return
        val inicio = Instant.ofEpochMilli(e.treinoInicio)
        val fim = maxOf(Instant.now(), inicio.plusSeconds(60))
        atualizar { s0 ->
            var s = s0
            var forca = false; var cardio = false; var mob = false
            val linhas = mutableListOf<String>()
            treino.itens.forEachIndexed { i, item ->
                if (i !in feitosIdx) return@forEachIndexed
                val ex = Biblioteca.resolver(item)
                when (ex.tipo) { Tipo.FORCA -> forca = true; Tipo.CARDIO -> cardio = true; Tipo.MOBILIDADE -> mob = true }
                val registradas = s0.treinoSeries[i].orEmpty()
                val volume = when {
                    ex.unidade == Unidade.MIN -> (registradas.sumOf { it.valor }.takeIf { it > 0 } ?: item.alvo) / 10.0
                    registradas.isNotEmpty() -> registradas.size.toDouble()
                    else -> item.series.toDouble()
                }
                s = Jogo.aplicarCarga(s, ex.musculos, volume)
                val valores = if (registradas.isNotEmpty()) registradas.joinToString(", ") { it.valor.toString() } else "${item.series}×${item.alvo}"
                val cargas = registradas.mapNotNull { it.carga }.distinct().ifEmpty { listOfNotNull(item.carga) }
                linhas += "${ex.nome}: $valores ${ex.unidade.sufixo}" +
                    (if (cargas.isNotEmpty()) " (${cargas.joinToString(" / ")})" else "") +
                    " [alvo ${item.series}×${item.alvo}]"
            }
            val completa = treino.itens.indices.all { i -> (s0.treinoSeries[i]?.size ?: if (i in s0.treinoFeitos) treino.itens[i].series else 0) >= treino.itens[i].series }
            val desempenho = treino.itens.indices
                .mapNotNull { i -> s0.treinoSeries[i]?.takeIf { it.isNotEmpty() }?.let { treino.itens[i].exId to it.map { f -> f.valor } } }
                .toMap()
            s = s.copy(historico = (s.historico + RegistroTreino(
                data = hoje(), nome = treino.nome, origem = "Sistema",
                minutos = Duration.between(inicio, fim).toMinutes(), itens = linhas, completo = completa,
                desempenho = desempenho
            )).takeLast(120))
            val xp = 20L * feitosIdx.size + if (completa) 60L else 0L
            val a = s.atributos
            s = s.copy(
                treinoAtivo = null, treinoFeitos = emptySet(), treinoSeries = emptyMap(),
                atributos = a.copy(
                    forca = a.forca + if (forca) 1 else 0,
                    energia = a.energia + if (cardio) 1 else 0,
                    agilidade = a.agilidade + if (mob) 1 else 0
                )
            )
            val ganhos = listOfNotNull("Força +1".takeIf { forca }, "Energia +1".takeIf { cardio }, "Agilidade +1".takeIf { mob })
            s = Jogo.msg(s, (if (completa) "[DUNGEON LIMPA] " else "[DUNGEON CONCLUÍDA PELA METADE] ") +
                "${treino.nome}: +$xp XP" + ganhos.joinToString("") { " · $it" })
            Jogo.ganharXp(s, xp)
        }
        if (saude.GRAVAR_TREINOS in _saude.value.concedidas) {
            val semEquip = treino.itens.all { Biblioteca.resolver(it).requer.isEmpty() }
            viewModelScope.launch {
                runCatching { saude.gravarTreino(inicio, fim, "Arise: ${treino.nome}", semEquip) }
            }
        }
    }

    // ---------------- peso ----------------

    fun registrarPeso(kg: Double) {
        if (kg !in 30.0..300.0) return
        val valor = Math.round(kg * 10) / 10.0
        atualizar { e0 ->
            val hoje = hoje()
            var e = e0.copy(
                pesos = (e0.pesos.filterNot { it.data == hoje } + RegistroPeso(hoje, valor)).sortedBy { it.data }.takeLast(400),
                perfil = e0.perfil?.copy(pesoKg = valor)
            )
            val anterior = e0.pesos.lastOrNull { it.data < hoje }
            val dif = anterior?.let { valor - it.kg }
            val txt = "[PESAGEM] %.1f kg".format(valor) + (if (anterior != null && dif != null) " (%+.1f kg desde %s)".format(dif, dataCurta(anterior.data)) else "") + "."
            if (e.pesoPremiado != hoje) {
                e = Jogo.msg(e.copy(pesoPremiado = hoje), "$txt +10 XP.")
                e = Jogo.ganharXp(e, 10)
            } else e = Jogo.msg(e, txt)
            e
        }
        if (saude.GRAVAR_PESO in _saude.value.concedidas) {
            viewModelScope.launch { runCatching { saude.gravarPeso(valor, Instant.now()) } }
        }
    }

    fun apagarPeso(data: String) = atualizar { e -> e.copy(pesos = e.pesos.filterNot { it.data == data }) }

    private fun dataCurta(iso: String): String =
        runCatching { LocalDate.parse(iso).let { "%02d/%02d".format(it.dayOfMonth, it.monthValue) } }.getOrDefault(iso)

    // ---------------- backup ----------------

    /** Todo o progresso num JSON, para guardar fora do app. */
    fun exportarBackup(): String = repo.exportar(_estado.value)

    /** Troca o progresso pelo do arquivo. Devolve a mensagem para mostrar. */
    fun importarBackup(texto: String): String {
        val novo = repo.importar(texto) ?: return "Esse arquivo não é um backup do Arise."
        atualizar { verificarDia(Jogo.msg(novo, "[SISTEMA] Progresso restaurado do backup.")) }
        if (novo.lembreteAtivo) Lembretes.agendar(app, novo.lembreteHora) else Lembretes.cancelar(app)
        return "Progresso restaurado: nível ${novo.nivel}, ${novo.historico.size} treinos no histórico."
    }

    // ---------------- lembrete ----------------

    fun configurarLembrete(ativo: Boolean, hora: Int) {
        atualizar { it.copy(lembreteAtivo = ativo, lembreteHora = hora.coerceIn(0, 23)) }
        if (ativo) Lembretes.agendar(app, hora) else Lembretes.cancelar(app)
    }

    // ---------------- level up ----------------

    fun fecharEvento() {
        _evento.value = null
    }

    private fun detectarEvento(antes: Estado, depois: Estado) {
        if (antes.perfil == null || depois.perfil == null) return
        val r0 = Jogo.rank(antes)
        val r1 = Jogo.rank(depois)
        when {
            r1 != r0 -> _evento.value = Evento("PROMOÇÃO", "Rank $r0 → Rank $r1", "Você agora é um Caçador Rank $r1.")
            depois.nivel > antes.nivel -> _evento.value = Evento(
                "LEVEL UP!", "Nível ${antes.nivel} → ${depois.nivel}",
                "Título: ${Jogo.titulo(depois)}. As missões ficaram um pouco mais difíceis."
            )
        }
    }

    // ---------------- boss ----------------

    fun enfrentarBoss(flexoes: Int, agachamentos: Int, pranchaSeg: Int) = atualizar { e ->
        val mes = YearMonth.now().toString()
        val jaVenceu = e.bosses.any { it.mes == mes && it.vitoria }
        val melhorF = e.bosses.maxOfOrNull { it.flexoes } ?: 0
        val melhorA = e.bosses.maxOfOrNull { it.agachamentos } ?: 0
        val melhorP = e.bosses.maxOfOrNull { it.pranchaSeg } ?: 0
        val superou = e.bosses.isEmpty() || flexoes > melhorF || agachamentos > melhorA || pranchaSeg > melhorP
        val vitoria = superou && !jaVenceu
        var s = e.copy(bosses = e.bosses + BossTentativa(mes, flexoes, agachamentos, pranchaSeg, vitoria))
        s = Jogo.aplicarCarga(s, mapOf("Peitoral" to 1.0, "Tríceps" to 0.6, "Ombros" to 0.4), flexoes / 15.0)
        s = Jogo.aplicarCarga(s, mapOf("Quadríceps" to 1.0, "Glúteos" to 0.8), agachamentos / 20.0)
        s = Jogo.aplicarCarga(s, mapOf("Abdômen" to 1.0, "Lombar" to 0.3), pranchaSeg / 45.0)
        if (vitoria) {
            val promover = Jogo.promocaoPendente(s)
            s = s.copy(bossesVencidos = s.bossesVencidos + 1)
            s = Jogo.msg(s, if (promover) "[PROMOÇÃO] Boss derrotado. Você agora é Caçador Rank ${Jogo.rank(s)}."
            else "[BOSS DERROTADO] Você superou seu recorde. +300 XP.")
            s = Jogo.ganharXp(s, 300)
        } else {
            s = Jogo.msg(s, if (jaVenceu) "[BOSS] O boss deste mês já foi derrotado. +50 XP pelo treino."
            else "[BOSS] Recorde não superado. Tente de novo. +50 XP.")
            s = Jogo.ganharXp(s, 50)
        }
        s
    }

    // ---------------- plano passado pelo Claude ----------------

    fun lerPlano(texto: String) {
        _previa.value = Arquivos.lerPlano(texto)
    }

    fun erroLeitura(motivo: String) {
        _previa.value = Leitura.Erro(motivo)
    }

    fun fecharPrevia() {
        _previa.value = null
    }

    fun aceitarPlano(novo: Plano) {
        atualizar { e ->
            val missao = novo.missao.ifEmpty { e.plano?.missao ?: e.perfil?.let { GeradorPlano.gerar(it).missao } ?: emptyList() }
            val mesmaMissao = missao == e.plano?.missao
            val s = e.copy(
                planoAnterior = e.plano,
                plano = novo.copy(missao = missao),
                treinoAtivo = null,
                treinoFeitos = emptySet(),
                missaoFeitos = if (mesmaMissao) e.missaoFeitos else emptySet()
            )
            Jogo.msg(s, "[NOVO PLANO RECEBIDO] ${novo.autor} montou ${novo.treinos.size} dungeon(s) para você.")
        }
        _previa.value = null
    }

    fun desfazerPlano() = atualizar { e ->
        val anterior = e.planoAnterior ?: return@atualizar e
        Jogo.msg(e.copy(plano = anterior, planoAnterior = e.plano, treinoAtivo = null, missaoFeitos = emptySet()),
            "[SISTEMA] Plano anterior restaurado.")
    }

    fun relatorio(comentario: String): String =
        Arquivos.relatorio(_estado.value, comentario, _saude.value.concedidas.isNotEmpty(), Tutoriais.ids(app))

    // ---------------- saúde ----------------

    suspend fun checarSaude(sincronizar: Boolean) {
        val disp = saude.disponibilidade()
        if (disp != HealthConnectClient.SDK_AVAILABLE) {
            _saude.value = SaudeStatus(disponibilidade = disp)
            return
        }
        val concedidas = runCatching { saude.concedidas() }.getOrDefault(emptySet())
        _saude.update { it.copy(disponibilidade = disp, concedidas = concedidas) }
        if (sincronizar && concedidas.isNotEmpty()) sincronizarAgora()
    }

    fun aoReceberPermissoes(@Suppress("UNUSED_PARAMETER") concedidas: Set<String>) {
        viewModelScope.launch { checarSaude(sincronizar = true) }
    }

    fun sincronizar() {
        viewModelScope.launch { sincronizarAgora() }
    }

    private class Dados(
        val passosPorDia: List<Pair<LocalDate, Long>>,
        val treinos: List<ExerciseSessionRecord>,
        val sonos: List<SleepSessionRecord>,
        val agora: Instant,
        val inicioSemana: Instant,
        val pesos: List<WeightRecord> = emptyList()
    )

    private suspend fun sincronizarAgora() {
        val conc = _saude.value.concedidas
        if (conc.isEmpty() || _saude.value.sincronizando) return
        _saude.update { it.copy(sincronizando = true, erro = null) }
        try {
            val zona = ZoneId.systemDefault()
            val hoje = LocalDate.now(zona)
            val agora = Instant.now()
            val inicioSemana = hoje.minusDays(6).atStartOfDay(zona).toInstant()

            val passos = if (saude.PASSOS in conc) (0..6).map { d ->
                val dia = hoje.minusDays(d.toLong())
                val ini = dia.atStartOfDay(zona).toInstant()
                val fim = if (d == 0) agora else dia.plusDays(1).atStartOfDay(zona).toInstant()
                dia to saude.passos(ini, fim)
            } else emptyList()
            val treinos = if (saude.LER_TREINOS in conc) saude.treinos(inicioSemana, agora) else emptyList()
            val sonos = if (saude.SONO in conc) saude.sono(hoje.minusDays(2).atStartOfDay(zona).toInstant(), agora) else emptyList()
            val pesos = if (saude.LER_PESO in conc) runCatching { saude.pesos(hoje.minusDays(60).atStartOfDay(zona).toInstant(), agora) }.getOrDefault(emptyList()) else emptyList()

            val dados = Dados(passos, treinos, sonos, agora, inicioSemana, pesos)
            atualizar { aplicarSaude(it, dados) }
        } catch (ex: Exception) {
            _saude.update { it.copy(erro = ex.message ?: "Erro ao ler o Health Connect") }
        } finally {
            _saude.update { it.copy(sincronizando = false) }
        }
    }

    private fun aplicarSaude(e0: Estado, d: Dados): Estado {
        var e = e0
        val processados = e.processados.toMutableList()

        // passos
        d.passosPorDia.firstOrNull()?.let { e = e.copy(passosHoje = it.second) }
        if (d.passosPorDia.isNotEmpty()) e = e.copy(passos7d = d.passosPorDia.associate { (dia, qtd) -> dia.toString() to qtd })
        for ((dia, qtd) in d.passosPorDia) {
            val chave = dia.toString()
            if (qtd >= Jogo.META_PASSOS && chave !in e.passosPremiados) {
                e = e.copy(passosPremiados = (e.passosPremiados + chave), atributos = e.atributos.copy(energia = e.atributos.energia + 1))
                e = Jogo.msg(e, "[+30 XP] ${"%,d".format(qtd).replace(',', '.')} passos em ${dia.dayOfMonth}/${dia.monthValue}. Energia +1.")
                e = Jogo.ganharXp(e, 30)
            }
        }

        // treinos feitos em outros apps
        var cardioSemana = 0L
        for (t in d.treinos) {
            val minutos = Duration.between(t.startTime, t.endTime).toMinutes()
            val tipo = SaudeManager.tipo(t.exerciseType)
            if (tipo == Tipo.CARDIO) cardioSemana += minutos
            val id = t.metadata.id
            if (t.metadata.dataOrigin.packageName == app.packageName || id in processados || minutos < 5) continue
            processados += id
            val nome = SaudeManager.nome(t.exerciseType, t.title)
            val fonte = SaudeManager.origem(t.metadata.dataOrigin.packageName)
            val dataTreino = t.startTime.atZone(ZoneId.systemDefault()).toLocalDate().toString()
            e = e.copy(historico = (e.historico + RegistroTreino(dataTreino, nome, fonte, minutos)).takeLast(80))
            val a = e.atributos
            when (tipo) {
                Tipo.CARDIO -> {
                    val pontos = min(3L, max(1L, minutos / 20)).toInt()
                    val xp = min(150L, minutos * 2)
                    e = e.copy(atributos = a.copy(energia = a.energia + pontos))
                    e = Jogo.aplicarCarga(e, SaudeManager.musculosCardio(t.exerciseType), minutos / 10.0, t.endTime.toEpochMilli())
                    e = Jogo.msg(e, "[+$xp XP] $nome de $minutos min ($fonte). Energia +$pontos.")
                    e = Jogo.ganharXp(e, xp)
                }
                Tipo.FORCA -> {
                    val pontos = min(3L, max(1L, minutos / 30)).toInt()
                    val xp = min(150L, minutos * 2)
                    e = e.copy(atributos = a.copy(forca = a.forca + pontos))
                    e = Jogo.msg(e, "[+$xp XP] $nome de $minutos min ($fonte). Força +$pontos.")
                    e = Jogo.ganharXp(e, xp)
                }
                Tipo.MOBILIDADE -> {
                    val xp = min(60L, minutos)
                    e = e.copy(atributos = a.copy(agilidade = a.agilidade + 1))
                    e = Jogo.msg(e, "[+$xp XP] $nome de $minutos min ($fonte). Agilidade +1.")
                    e = Jogo.ganharXp(e, xp)
                }
            }
        }

        // sono
        val ultimo = d.sonos.maxByOrNull { it.endTime }
        e = e.copy(sonoUltimaNoiteMin = ultimo?.let { Duration.between(it.startTime, it.endTime).toMinutes() } ?: e.sonoUltimaNoiteMin)
        for (s in d.sonos) {
            val id = s.metadata.id
            if (id in processados) continue
            processados += id
            val minutos = Duration.between(s.startTime, s.endTime).toMinutes()
            val horas = "%.1f".format(minutos / 60.0)
            if (minutos >= 420) {
                e = e.copy(atributos = e.atributos.copy(vitalidade = e.atributos.vitalidade + 1))
                e = Jogo.msg(e, "[+20 XP] Você dormiu $horas h. Vitalidade +1.")
                e = Jogo.ganharXp(e, 20)
            } else if (minutos >= 360) {
                e = Jogo.msg(e, "[+10 XP] Você dormiu $horas h. Com 7 h, a Vitalidade sobe.")
                e = Jogo.ganharXp(e, 10)
            }
        }

        // pesagens de outros apps (balança, Samsung Health): a mais recente de cada dia
        val externas = d.pesos.filter { it.metadata.dataOrigin.packageName != app.packageName }
            .groupBy { it.time.atZone(ZoneId.systemDefault()).toLocalDate().toString() }
            .mapValues { (_, l) -> l.maxBy { it.time } }
        if (externas.isNotEmpty()) {
            val dias = e.pesos.associateBy { it.data }.toMutableMap()
            externas.forEach { (dia, r) ->
                val atual = dias[dia]
                if (atual == null || atual.origem != "app") {
                    dias[dia] = RegistroPeso(dia, Math.round(r.weight.inKilograms * 10) / 10.0, SaudeManager.origem(r.metadata.dataOrigin.packageName))
                }
            }
            val lista = dias.values.sortedBy { it.data }.takeLast(400)
            e = e.copy(pesos = lista, perfil = e.perfil?.copy(pesoKg = lista.last().kg))
        }

        return e.copy(
            processados = processados.takeLast(500),
            cardioSemanaMin = if (d.treinos.isEmpty() && saude.LER_TREINOS !in _saude.value.concedidas) e.cardioSemanaMin else cardioSemana,
            ultimaSync = d.agora.toEpochMilli()
        )
    }
}
