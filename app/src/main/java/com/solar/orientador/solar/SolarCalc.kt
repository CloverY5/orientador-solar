package com.solar.orientador.solar

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Cálculos de geometría solar y de irradiación sobre un plano inclinado.
 *
 * Modelo: cielo despejado (Meinel para la radiación directa, difusa ≈ 10 % de la
 * directa), cielo isotrópico (Liu-Jordan) y reflejo del suelo con albedo 0.2.
 * Para cada mes se usa el "día representativo" de Klein y se integra el día
 * completo en pasos de 5 minutos; el ángulo óptimo es el que maximiza esa energía.
 *
 * Convenciones: azimut en grados desde el Norte verdadero, en sentido horario
 * (0 = N, 90 = E, 180 = S, 270 = O). Inclinación 0 = horizontal, 90 = vertical.
 */
object SolarCalc {

    val MESES = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    private val DIA_REPRESENTATIVO = intArrayOf(17, 47, 75, 105, 135, 162, 198, 228, 258, 288, 318, 344)
    private val DIAS_MES = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    private const val ALBEDO = 0.2
    private const val PASO_MIN = 5.0

    private fun rad(d: Double) = d * PI / 180.0
    private fun deg(r: Double) = r * 180.0 / PI

    /** Declinación solar (Cooper) en grados para el día del año [n] (1..365). */
    fun declinacion(n: Int): Double = 23.45 * sin(rad(360.0 * (284 + n) / 365.0))

    /** Altura solar al mediodía solar, en grados. */
    fun alturaMediodia(latitud: Double, n: Int): Double =
        90.0 - abs(latitud - declinacion(n))

    /** Azimut hacia el ecuador: Sur (180) en el hemisferio norte, Norte (0) en el sur. */
    fun azimutEcuador(latitud: Double): Double = if (latitud >= 0) 180.0 else 0.0

    /**
     * Irradiación diaria (Wh/m²) con cielo despejado sobre un plano con inclinación
     * [inclinacion] y azimut [azimut] en la latitud [latitud], para el día [n].
     */
    fun irradiacionDiaria(latitud: Double, n: Int, inclinacion: Double, azimut: Double): Double {
        val phi = rad(latitud)
        val delta = rad(declinacion(n))
        val beta = rad(inclinacion)
        val gamma = rad(azimut)
        // Normal del panel en coordenadas locales (Este, Norte, Arriba)
        val ne = sin(beta) * sin(gamma)
        val nn = sin(beta) * cos(gamma)
        val nu = cos(beta)
        val i0 = 1361.0 * (1 + 0.033 * cos(rad(360.0 * n / 365.0)))
        val dtHoras = PASO_MIN / 60.0
        val pasos = (24 * 60 / PASO_MIN).toInt()
        var total = 0.0
        for (k in 0 until pasos) {
            val horaSolar = (k + 0.5) * dtHoras // 0..24
            val h = rad(15.0 * (horaSolar - 12.0))
            val su = sin(phi) * sin(delta) + cos(phi) * cos(delta) * cos(h)
            if (su <= 0.01) continue
            val se = -cos(delta) * sin(h)
            val sn = cos(phi) * sin(delta) - sin(phi) * cos(delta) * cos(h)
            val zenitDeg = deg(acos(su.coerceIn(-1.0, 1.0)))
            val masaAire = 1.0 / (su + 0.50572 * (96.07995 - zenitDeg).pow(-1.6364))
            val dni = i0 * 0.7.pow(masaAire.pow(0.678))
            val dhi = 0.1 * dni
            val ghi = dni * su + dhi
            val cosTheta = ne * se + nn * sn + nu * su
            val directa = dni * max(0.0, cosTheta)
            val difusa = dhi * (1 + nu) / 2
            val suelo = ghi * ALBEDO * (1 - nu) / 2
            total += (directa + difusa + suelo) * dtHoras
        }
        return total
    }

    /** Una orientación: inclinación (0..90) y azimut verdadero. */
    data class Orientacion(val inclinacion: Double, val azimut: Double)

    /**
     * Hacia dónde puede mirar el panel.
     * - [OPTIMA]: sin restricción; se elige el lado (ecuador o polo) que da más energía.
     * - [SUR] / [NORTE]: el azimut queda fijo (180° / 0°) y solo se busca la inclinación
     *   (0..90°). Si el sol queda "detrás" del panel, el óptimo puede ser 0° (horizontal).
     */
    enum class Direccion(val etiqueta: String, val azimut: Double?) {
        OPTIMA("Óptima", null),
        SUR("Mirando al Sur", 180.0),
        NORTE("Mirando al Norte", 0.0)
    }

    data class Mensual(
        val mes: Int,                  // 0..11
        val orientacion: Orientacion,
        val kwhDiaOptimo: Double,      // kWh/m²·día con el ángulo del mes (en la dirección elegida)
        val kwhDiaAnual: Double,       // kWh/m²·día con el ángulo anual (en la dirección elegida)
        val kwhDiaHorizontal: Double,
        val kwhDiaLibre: Double,       // kWh/m²·día con el óptimo del mes sin restricción
        val alturaMediodia: Double
    )

    data class Periodo(val nombre: String, val orientacion: Orientacion)

    data class Resultado(
        val latitud: Double,
        val direccion: Direccion,
        val meses: List<Mensual>,
        val anual: Orientacion,
        val kwhAnualFijo: Double,      // kWh/m²·año con ángulo anual fijo
        val kwhAnualMensual: Double,   // kWh/m²·año ajustando cada mes
        val estacional: List<Periodo>,
        val trimestral: List<Periodo>
    )

    /** Inclinación "con signo": positiva = mirando al ecuador, negativa = mirando al polo. */
    private fun aOrientacion(latitud: Double, signada: Int): Orientacion {
        val azEq = azimutEcuador(latitud)
        return if (signada >= 0) Orientacion(signada.toDouble(), azEq)
        else Orientacion(-signada.toDouble(), (azEq + 180.0) % 360.0)
    }

    /** Recomendaciones para una sola dirección. */
    fun calcular(latitud: Double, direccion: Direccion = Direccion.OPTIMA): Resultado =
        calcularTodas(latitud).getValue(direccion)

    /**
     * Recomendaciones para las tres direcciones (óptima, Sur y Norte). La tabla de
     * irradiación se calcula una sola vez y se comparte entre las tres.
     */
    fun calcularTodas(latitud: Double): Map<Direccion, Resultado> {
        require(latitud in -90.0..90.0) { "Latitud fuera de rango" }
        val inclinaciones = -90..90
        // tabla[mes][i] = Wh/m²·día para la inclinación con signo inclinaciones[i]
        val tabla = Array(12) { m ->
            val n = DIA_REPRESENTATIVO[m]
            DoubleArray(inclinaciones.count()) { i ->
                val o = aOrientacion(latitud, inclinaciones.first + i)
                irradiacionDiaria(latitud, n, o.inclinacion, o.azimut)
            }
        }
        val todosIdx = 0 until inclinaciones.count()
        fun mejor(meses: List<Int>, candidatos: IntRange): Int {
            var mejorI = candidatos.first
            var mejorV = -1.0
            for (i in candidatos) {
                val v = meses.sumOf { tabla[it][i] * DIAS_MES[it] }
                if (v > mejorV + 1e-9) { mejorV = v; mejorI = i }
            }
            return mejorI
        }
        val todos = (0..11).toList()
        val iHoriz = -inclinaciones.first // inclinación 0
        val iLibrePorMes = todos.map { mejor(listOf(it), todosIdx) }
        val azEq = azimutEcuador(latitud)

        return Direccion.values().associateWith { dir ->
            // Índices permitidos y conversión índice → orientación para esta dirección
            val azDir = dir.azimut
            val candidatos: IntRange = when {
                azDir == null -> todosIdx
                azDir == azEq -> iHoriz until inclinaciones.count()   // 0..+90 (hacia el ecuador)
                else -> 0..iHoriz                                     // -90..0 (hacia el polo)
            }
            fun orient(i: Int): Orientacion {
                val signada = inclinaciones.first + i
                return if (azDir == null) aOrientacion(latitud, signada)
                else Orientacion(abs(signada).toDouble(), azDir)
            }

            val iAnual = mejor(todos, candidatos)
            val meses = todos.map { m ->
                val iMes = mejor(listOf(m), candidatos)
                Mensual(
                    mes = m,
                    orientacion = orient(iMes),
                    kwhDiaOptimo = tabla[m][iMes] / 1000.0,
                    kwhDiaAnual = tabla[m][iAnual] / 1000.0,
                    kwhDiaHorizontal = tabla[m][iHoriz] / 1000.0,
                    kwhDiaLibre = tabla[m][iLibrePorMes[m]] / 1000.0,
                    alturaMediodia = alturaMediodia(latitud, DIA_REPRESENTATIVO[m])
                )
            }
            val kwhFijo = todos.sumOf { tabla[it][iAnual] * DIAS_MES[it] } / 1000.0
            val kwhMensual = meses.sumOf { it.kwhDiaOptimo * DIAS_MES[it.mes] }

            fun periodo(nombre: String, ms: List<Int>) = Periodo(nombre, orient(mejor(ms, candidatos)))

            // Equinoccios ~21 mar y ~23 sep: semestre abril-septiembre vs octubre-marzo
            val verano = if (latitud >= 0) "Primavera-verano" else "Otoño-invierno"
            val invierno = if (latitud >= 0) "Otoño-invierno" else "Primavera-verano"
            val estacional = listOf(
                periodo("$verano (abr-sep)", (3..8).toList()),
                periodo("$invierno (oct-mar)", listOf(9, 10, 11, 0, 1, 2))
            )
            val trimestral = listOf(
                periodo("Feb-Abr", listOf(1, 2, 3)),
                periodo("May-Jul", listOf(4, 5, 6)),
                periodo("Ago-Oct", listOf(7, 8, 9)),
                periodo("Nov-Ene", listOf(10, 11, 0))
            )
            Resultado(
                latitud, dir, meses, orient(iAnual),
                kwhFijo, kwhMensual, estacional, trimestral
            )
        }
    }

    /** Nombre cardinal (16 rumbos) para un azimut. */
    fun cardinal(azimut: Double): String {
        val nombres = arrayOf(
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSO", "SO", "OSO", "O", "ONO", "NO", "NNO"
        )
        val a = ((azimut % 360) + 360) % 360
        return nombres[((a + 11.25) / 22.5).toInt() % 16]
    }

    /** Diferencia angular normalizada a (-180, 180]. */
    fun diferenciaAngular(desde: Double, hasta: Double): Double {
        var d = (hasta - desde) % 360.0
        if (d > 180) d -= 360
        if (d <= -180) d += 360
        return d
    }
}
