package com.sistema.cacador.data

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@kotlinx.serialization.Serializable
data class Backup(val formato: String = "arise-backup", val versao: Int = 1, val geradoEm: String = java.time.LocalDate.now().toString(), val estado: Estado)

class Repositorio(context: Context) {
    private val prefs = context.getSharedPreferences("sistema", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun carregar(): Estado {
        val texto = prefs.getString("estado", null) ?: return Estado()
        return runCatching { json.decodeFromString<Estado>(texto) }.getOrElse { Estado() }
    }

    fun salvar(e: Estado) {
        prefs.edit().putString("estado", json.encodeToString(e)).apply()
    }

    private val bonito = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    fun exportar(e: Estado): String = bonito.encodeToString(Backup(estado = e))

    fun importar(texto: String): Estado? = runCatching {
        val ini = texto.indexOf('{'); val fim = texto.lastIndexOf('}')
        val b = json.decodeFromString<Backup>(texto.substring(ini, fim + 1))
        b.estado.takeIf { b.formato == "arise-backup" && it.perfil != null }
    }.getOrNull()
}
