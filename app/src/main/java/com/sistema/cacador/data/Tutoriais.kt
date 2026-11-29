package com.sistema.cacador.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/** Como fazer cada exercício. Imagens do Free Exercise DB (domínio público), textos em português. */
@Serializable
data class Tutorial(
    val id: String,
    val nome: String,
    val aliases: List<String> = emptyList(),
    val imagens: List<String> = emptyList(),
    val passos: List<String>,
    val atencao: String = ""
)

object Tutoriais {
    @Volatile
    private var cache: Map<String, Tutorial>? = null
    private val json = Json { ignoreUnknownKeys = true }

    fun todos(context: Context): Map<String, Tutorial> {
        cache?.let { return it }
        val lista = runCatching {
            val texto = context.assets.open("tutoriais/tutoriais.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<Tutorial>>(texto)
        }.getOrDefault(emptyList())
        val mapa = HashMap<String, Tutorial>()
        lista.forEach { t ->
            mapa[t.id] = t
            t.aliases.forEach { mapa[it] = t }
        }
        cache = mapa
        return mapa
    }

    fun ids(context: Context): List<String> = todos(context).values.map { it.id }.distinct().sorted()

    /** Procura pelo tutorial do plano, depois pelo id do exercício (exercícios personalizados usam "custom_<nome>"). */
    fun para(context: Context, item: ItemTreino): Tutorial? {
        val mapa = todos(context)
        return item.tutorial?.let { mapa[it] } ?: mapa[item.exId]
    }
}
