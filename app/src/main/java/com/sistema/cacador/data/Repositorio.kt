package com.sistema.cacador.data

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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
}
