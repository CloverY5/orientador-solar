package com.solar.orientador.ui.medir

import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solar.orientador.MainViewModel
import com.solar.orientador.Objetivo
import com.solar.orientador.sensors.LecturaOrientacion
import com.solar.orientador.sensors.LocationTracker
import com.solar.orientador.solar.SolarCalc
import com.solar.orientador.ui.Dato
import com.solar.orientador.ui.Seccion
import com.solar.orientador.ui.SelectorDireccion
import com.solar.orientador.ui.f
import com.solar.orientador.ui.rememberPermisoUbicacion
import com.solar.orientador.ui.theme.Alerta
import com.solar.orientador.ui.theme.Ok
import com.solar.orientador.ui.theme.Sol
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MedirScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val permiso = rememberPermisoUbicacion { vm.gps.iniciar() }
    val view = LocalView.current
    DisposableEffect(Unit) {
        vm.orientacion.iniciar()
        view.keepScreenOn = true
        onDispose {
            vm.orientacion.detener()
            view.keepScreenOn = false
        }
    }

    val vivo by vm.orientacion.lectura.collectAsState()
    val ubic by vm.ubicacion.collectAsState()
    val resultado by vm.resultado.collectAsState()
    val objetivo by vm.objetivo.collectAsState()
    val direccion by vm.direccion.collectAsState()
    var congelada by remember { mutableStateOf<LecturaOrientacion?>(null) }
    val lec = congelada ?: vivo

    val declinacion = ubic?.let {
        LocationTracker.declinacion(it.latitud, it.longitud, it.altitud ?: vivo.altitudBarometrica)
    }
    val azVerdadero = lec.azimutMagnetico?.let { ((it + (declinacion ?: 0.0)) % 360 + 360) % 360 }

    val meta: SolarCalc.Orientacion? = resultado?.let { r ->
        when (objetivo) {
            Objetivo.ANUAL -> r.anual
            Objetivo.MES_ACTUAL -> r.meses[LocalDate.now().monthValue - 1].orientacion
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Orientación e inclinación", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Apoya el teléfono sobre la superficie del panel con la pantalla hacia arriba. " +
                "Lejos de estructuras metálicas, imanes o cables con corriente para que la brújula no se desvíe.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!vivo.disponible) {
            Text("Este teléfono no tiene los sensores necesarios (acelerómetro y magnetómetro).", color = Alerta)
        }

        // Lecturas principales
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Grande("Inclinación", "${lec.inclinacion.f()}°", Modifier.weight(1f))
            Grande(
                "Orientación",
                azVerdadero?.let { "${it.f(0)}° ${SolarCalc.cardinal(it)}" } ?: "—",
                Modifier.weight(1f)
            )
        }
        if (declinacion == null && lec.azimutMagnetico != null) {
            Text(
                "Orientación respecto al norte magnético: falta la ubicación para corregir al norte verdadero.",
                style = MaterialTheme.typography.bodySmall, color = Alerta
            )
        }
        if (lec.azimutMagnetico == null) {
            Text(
                "El panel está casi horizontal: la orientación no se puede determinar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        FilledTonalButton(onClick = { congelada = if (congelada == null) vivo else null }) {
            Icon(if (congelada == null) Icons.Filled.Lock else Icons.Filled.LockOpen, null)
            Text(if (congelada == null) "  Retener lectura" else "  Volver a lectura en vivo")
        }

        // Objetivo
        Seccion("Objetivo") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = objetivo == Objetivo.MES_ACTUAL,
                    onClick = { vm.objetivo.value = Objetivo.MES_ACTUAL },
                    label = { Text("Óptimo de este mes") }
                )
                FilterChip(
                    selected = objetivo == Objetivo.ANUAL,
                    onClick = { vm.objetivo.value = Objetivo.ANUAL },
                    label = { Text("Óptimo anual") }
                )
            }
            SelectorDireccion(direccion) { vm.elegirDireccion(it) }
            if (meta == null) {
                Text("Esperando la ubicación (GPS o coordenadas en «Recomendado»)…")
            } else {
                Dato("Inclinación objetivo", "${meta.inclinacion.f(0)}°")
                Dato(
                    "Orientación objetivo",
                    if (meta.inclinacion < 0.5) "cualquiera (panel horizontal)"
                    else "${meta.azimut.f(0)}° ${SolarCalc.cardinal(meta.azimut)}"
                )
                Guia(lec.inclinacion, azVerdadero, meta)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Brujula(azVerdadero, meta?.takeIf { it.inclinacion >= 0.5 }?.azimut, Modifier.weight(1f).aspectRatio(1f))
            Nivel(lec.inclinacion, meta?.inclinacion, Modifier.weight(1f).aspectRatio(1f))
        }

        Seccion("Sensores y ubicación") {
            if (!permiso) Text("Sin permiso de ubicación: concédelo para usar el GPS.", color = Alerta)
            if (permiso && !vm.gps.gpsActivado()) Text("El GPS está desactivado en el teléfono.", color = Alerta)
            ubic?.let {
                Dato("Latitud", "${it.latitud.f(5)}°")
                Dato("Longitud", "${it.longitud.f(5)}°")
                Dato("Origen", it.origen + (it.precisionM?.let { p -> " (±${p.toDouble().f(0)} m)" } ?: ""))
                it.altitud?.let { a -> Dato("Altitud GPS", "${a.f(0)} m") }
            } ?: Text("Buscando señal GPS…")
            vivo.altitudBarometrica?.let {
                Dato("Altitud barométrica", "${it.f(0)} m (${vivo.presionHpa?.toDouble()?.f(1)} hPa)")
            } ?: Dato("Barómetro", if (vm.orientacion.tieneBarometro) "leyendo…" else "no disponible")
            declinacion?.let {
                Dato("Declinación magnética", "${abs(it).f(1)}° ${if (it >= 0) "E" else "O"}")
            }
            Dato("Sensores", vivo.fuente)
            val (txt, color) = when (vivo.precisionBrujula) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "Alta" to Ok
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Media" to Sol
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Baja" to Alerta
                else -> "Sin calibrar" to Alerta
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Precisión de la brújula", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(txt, color = color, fontWeight = FontWeight.Medium)
            }
            if (vivo.precisionBrujula < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) {
                Text(
                    "Calibra la brújula moviendo el teléfono en forma de 8 varias veces.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun Grande(titulo: String, valor: String, modifier: Modifier) {
    Seccion(titulo, modifier) {
        Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Guia(inclinacion: Double, azimut: Double?, meta: SolarCalc.Orientacion) {
    val dInc = meta.inclinacion - inclinacion
    val incOk = abs(dInc) <= 2
    Text(
        when {
            incOk -> "✔ Inclinación correcta"
            dInc > 0 -> "Levanta el panel ${dInc.f(0)}° más"
            else -> "Baja el panel ${(-dInc).f(0)}°"
        },
        color = if (incOk) Ok else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium
    )
    if (azimut != null && meta.inclinacion >= 1) {
        val dAz = SolarCalc.diferenciaAngular(azimut, meta.azimut)
        val azOk = abs(dAz) <= 3
        Text(
            when {
                azOk -> "✔ Orientación correcta"
                dAz > 0 -> "Gira el panel ${dAz.f(0)}° en sentido horario (visto desde arriba)"
                else -> "Gira el panel ${(-dAz).f(0)}° en sentido antihorario (visto desde arriba)"
            },
            color = if (azOk) Ok else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium
        )
    }
}

/** Rosa de los vientos con norte verdadero arriba: aguja = hacia dónde mira el panel, marca = objetivo. */
@Composable
private fun Brujula(azimut: Double?, objetivo: Double?, modifier: Modifier) {
    val colorTexto = MaterialTheme.colorScheme.onSurface
    val colorAro = MaterialTheme.colorScheme.outline
    val colorAguja = MaterialTheme.colorScheme.primary
    Canvas(modifier.padding(4.dp)) {
        val c = center
        val r = size.minDimension / 2 * 0.85f
        drawCircle(colorAro, r, c, style = Stroke(2.dp.toPx()))
        for (g in 0 until 360 step 30) {
            val a = Math.toRadians(g.toDouble())
            val p1 = punto(c, r, a)
            val p2 = punto(c, r * if (g % 90 == 0) 0.82f else 0.9f, a)
            drawLine(colorAro, p1, p2, 2.dp.toPx())
        }
        listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "O" to 270.0).forEach { (t, g) ->
            texto(t, punto(c, r * 0.66f, Math.toRadians(g)), colorTexto)
        }
        objetivo?.let {
            val a = Math.toRadians(it)
            drawLine(
                Ok, punto(c, r * 0.2f, a), punto(c, r * 1.08f, a), 4.dp.toPx(),
                cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
        }
        azimut?.let {
            val a = Math.toRadians(it)
            drawLine(colorAguja, c, punto(c, r * 0.95f, a), 6.dp.toPx(), cap = StrokeCap.Round)
        }
        drawCircle(colorAguja, 5.dp.toPx(), c)
    }
}

/** Perfil del panel: 0° = horizontal, 90° = vertical. */
@Composable
private fun Nivel(inclinacion: Double, objetivo: Double?, modifier: Modifier) {
    val colorAro = MaterialTheme.colorScheme.outline
    val colorPanel = MaterialTheme.colorScheme.primary
    val colorTexto = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.padding(4.dp)) {
        val r = size.minDimension * 0.8f
        val o = Offset(size.width * 0.12f, size.height * 0.88f)
        drawArc(
            colorAro, startAngle = -90f, sweepAngle = 90f, useCenter = false,
            topLeft = Offset(o.x - r, o.y - r), size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
            style = Stroke(2.dp.toPx())
        )
        drawLine(colorAro, o, Offset(o.x + r, o.y), 2.dp.toPx())
        drawLine(colorAro, o, Offset(o.x, o.y - r), 2.dp.toPx())
        objetivo?.let {
            val a = Math.toRadians(it)
            drawLine(
                Ok, o, Offset(o.x + (r * cos(a)).toFloat(), o.y - (r * sin(a)).toFloat()), 4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
        }
        val a = Math.toRadians(inclinacion.coerceIn(0.0, 90.0))
        drawLine(
            colorPanel, o, Offset(o.x + (r * 0.92f * cos(a)).toFloat(), o.y - (r * 0.92f * sin(a)).toFloat()),
            8.dp.toPx(), cap = StrokeCap.Round
        )
        texto("${inclinacion.f(0)}°", Offset(o.x + r * 0.45f, o.y - r * 0.12f), colorTexto)
    }
}

private fun punto(c: Offset, r: Float, a: Double) =
    Offset(c.x + (r * sin(a)).toFloat(), c.y - (r * cos(a)).toFloat())

private fun DrawScope.texto(t: String, p: Offset, color: Color) {
    val paint = android.graphics.Paint().apply {
        this.color = android.graphics.Color.argb(
            (color.alpha * 255).toInt(), (color.red * 255).toInt(),
            (color.green * 255).toInt(), (color.blue * 255).toInt()
        )
        textSize = 14.dp.toPx()
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(t, p.x, p.y + paint.textSize / 3, paint)
}
