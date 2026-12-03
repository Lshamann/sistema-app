package com.sistema.cacador.saude

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.sistema.cacador.data.Tipo
import java.time.Instant
import java.time.ZoneId

/**
 * Health Connect é a central de saúde do Android. O Samsung Health, o Google Fit, o Strava, o Fitbit e outros
 * apps gravam nele, então uma integração só cobre todos.
 */
class SaudeManager(private val context: Context) {

    val PASSOS = HealthPermission.getReadPermission(StepsRecord::class)
    val LER_TREINOS = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    val SONO = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val GRAVAR_TREINOS = HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    val LER_PESO = HealthPermission.getReadPermission(WeightRecord::class)
    val GRAVAR_PESO = HealthPermission.getWritePermission(WeightRecord::class)

    val permissoes: Set<String> = setOf(PASSOS, LER_TREINOS, SONO, GRAVAR_TREINOS, LER_PESO, GRAVAR_PESO)

    fun disponibilidade(): Int = HealthConnectClient.getSdkStatus(context)

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun concedidas(): Set<String> = client.permissionController.getGrantedPermissions()

    suspend fun passos(inicio: Instant, fim: Instant): Long {
        val resposta = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(inicio, fim)
            )
        )
        return resposta[StepsRecord.COUNT_TOTAL] ?: 0L
    }

    suspend fun treinos(inicio: Instant, fim: Instant): List<ExerciseSessionRecord> =
        client.readRecords(
            ReadRecordsRequest(
                recordType = ExerciseSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(inicio, fim)
            )
        ).records

    suspend fun sono(inicio: Instant, fim: Instant): List<SleepSessionRecord> =
        client.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(inicio, fim)
            )
        ).records

    suspend fun pesos(inicio: Instant, fim: Instant): List<WeightRecord> =
        client.readRecords(
            ReadRecordsRequest(
                recordType = WeightRecord::class,
                timeRangeFilter = TimeRangeFilter.between(inicio, fim)
            )
        ).records

    /** Grava a pesagem feita no app, para aparecer no Samsung Health / Google Fit também. */
    suspend fun gravarPeso(kg: Double, quando: Instant) {
        val registro = WeightRecord(
            time = quando,
            zoneOffset = ZoneId.systemDefault().rules.getOffset(quando),
            weight = Mass.kilograms(kg),
            metadata = Metadata.manualEntry()
        )
        client.insertRecords(listOf(registro))
    }

    /** Grava uma dungeon concluída como treino, para aparecer no Samsung Health / Google Fit também. */
    suspend fun gravarTreino(inicio: Instant, fim: Instant, titulo: String, semEquipamento: Boolean) {
        val zona = ZoneId.systemDefault()
        val registro = ExerciseSessionRecord(
            startTime = inicio,
            startZoneOffset = zona.rules.getOffset(inicio),
            endTime = fim,
            endZoneOffset = zona.rules.getOffset(fim),
            exerciseType = if (semEquipamento) ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
            else ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            title = titulo,
            metadata = Metadata.activelyRecorded(device = Device(type = Device.TYPE_PHONE))
        )
        client.insertRecords(listOf(registro))
    }

    companion object {
        const val PACOTE_PROVEDOR = "com.google.android.apps.healthdata"

        fun tipo(exerciseType: Int): Tipo = when (exerciseType) {
            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
            ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> Tipo.FORCA
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA,
            ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING,
            ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> Tipo.MOBILIDADE
            else -> Tipo.CARDIO
        }

        fun nome(exerciseType: Int, titulo: String?): String = when (exerciseType) {
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Corrida"
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Caminhada"
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Pedalada"
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "Natação"
            ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Musculação"
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Levantamento de peso"
            ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> "Calistenia"
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
            ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> "Alongamento"
            ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "Pilates"
            else -> titulo?.takeIf { it.isNotBlank() } ?: "Treino"
        }

        /** Peso de cada músculo por 10 minutos de cardio, conforme o tipo. */
        fun musculosCardio(exerciseType: Int): Map<String, Double> = when (exerciseType) {
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING ->
                mapOf("Quadríceps" to 0.6, "Panturrilhas" to 0.8, "Canelas" to 0.5, "Posteriores" to 0.4)
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING ->
                mapOf("Panturrilhas" to 0.3, "Quadríceps" to 0.2, "Canelas" to 0.3)
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING ->
                mapOf("Quadríceps" to 0.8, "Glúteos" to 0.3, "Panturrilhas" to 0.4)
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL ->
                mapOf("Dorsais" to 0.6, "Ombros" to 0.6, "Tríceps" to 0.3)
            else -> mapOf("Quadríceps" to 0.4, "Panturrilhas" to 0.4)
        }

        fun origem(pacote: String): String = when (pacote) {
            "com.sec.android.app.shealth" -> "Samsung Health"
            "com.google.android.apps.fitness" -> "Google Fit"
            "com.fitbit.FitbitMobile" -> "Fitbit"
            "com.strava" -> "Strava"
            else -> "outro app"
        }
    }
}
