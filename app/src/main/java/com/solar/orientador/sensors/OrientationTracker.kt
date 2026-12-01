package com.solar.orientador.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Lectura de la orientación del plano sobre el que está apoyado el teléfono
 * (pantalla hacia arriba). La normal de la pantalla es la normal del panel.
 */
data class LecturaOrientacion(
    /** Inclinación del panel respecto a la horizontal, en grados (0..180). */
    val inclinacion: Double = 0.0,
    /** Hacia dónde "mira" el panel (azimut magnético de la caída), grados 0..360. Null si está casi horizontal. */
    val azimutMagnetico: Double? = null,
    /** Precisión de la brújula según Android: 0 = no fiable, 3 = alta. */
    val precisionBrujula: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
    val fuente: String = "",
    val presionHpa: Float? = null,
    val altitudBarometrica: Double? = null,
    val disponible: Boolean = true
)

class OrientationTracker(context: Context) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotacion = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val acelerometro = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometro = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val barometro = sm.getDefaultSensor(Sensor.TYPE_PRESSURE)
    val tieneGiroscopio = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
    val tieneBarometro = barometro != null

    private val _lectura = MutableStateFlow(
        LecturaOrientacion(
            fuente = when {
                rotacion != null && tieneGiroscopio -> "Fusión: giroscopio + acelerómetro + magnetómetro"
                rotacion != null -> "Vector de rotación (acelerómetro + magnetómetro)"
                else -> "Acelerómetro + magnetómetro"
            },
            disponible = rotacion != null || (acelerometro != null && magnetometro != null)
        )
    )
    val lectura: StateFlow<LecturaOrientacion> = _lectura.asStateFlow()

    private val r = FloatArray(9)
    private val gravedad = FloatArray(3)
    private val campo = FloatArray(3)
    private var tieneGravedad = false
    private var tieneCampo = false

    // Normal suavizada (Este, Norte, Arriba)
    private var normal: DoubleArray? = null
    private val alfa = 0.12

    fun iniciar() {
        val ritmo = SensorManager.SENSOR_DELAY_GAME
        if (rotacion != null) {
            sm.registerListener(this, rotacion, ritmo)
        } else {
            acelerometro?.let { sm.registerListener(this, it, ritmo) }
        }
        // El magnetómetro se registra siempre para conocer su precisión (calibración).
        magnetometro?.let { sm.registerListener(this, it, ritmo) }
        barometro?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    fun detener() {
        sm.unregisterListener(this)
        normal = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(r, event.values)
                actualizarDesdeMatriz()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravedad, 0, 3)
                tieneGravedad = true
                if (rotacion == null && tieneCampo &&
                    SensorManager.getRotationMatrix(r, null, gravedad, campo)
                ) actualizarDesdeMatriz()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, campo, 0, 3)
                tieneCampo = true
            }
            Sensor.TYPE_PRESSURE -> {
                val p = event.values[0]
                _lectura.value = _lectura.value.copy(
                    presionHpa = p,
                    altitudBarometrica = SensorManager.getAltitude(
                        SensorManager.PRESSURE_STANDARD_ATMOSPHERE, p
                    ).toDouble()
                )
            }
        }
    }

    /**
     * R transforma del sistema del dispositivo al sistema del mundo (Este, Norte, Arriba).
     * El eje Z del dispositivo (normal de la pantalla) en el mundo es la 3.ª columna de R.
     */
    private fun actualizarDesdeMatriz() {
        val nuevo = doubleArrayOf(r[2].toDouble(), r[5].toDouble(), r[8].toDouble())
        val n = normal?.let { prev ->
            DoubleArray(3) { i -> prev[i] + alfa * (nuevo[i] - prev[i]) }
        } ?: nuevo
        val mod = sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2])
        for (i in 0..2) n[i] /= mod
        normal = n

        val inclinacion = Math.toDegrees(acos(n[2].coerceIn(-1.0, 1.0)))
        val horizontal = sqrt(n[0] * n[0] + n[1] * n[1])
        val azimut = if (horizontal < 0.03) null // < ~1.7°: el rumbo no está definido
        else (Math.toDegrees(atan2(n[0], n[1])) + 360.0) % 360.0
        _lectura.value = _lectura.value.copy(inclinacion = inclinacion, azimutMagnetico = azimut)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                _lectura.value = _lectura.value.copy(precisionBrujula = accuracy)
            }
        }
    }
}
