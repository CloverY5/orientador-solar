package com.solar.orientador.ui.recomendado

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.solar.orientador.MainViewModel
import com.solar.orientador.solar.SolarCalc
import com.solar.orientador.ui.Dato
import com.solar.orientador.ui.Seccion
import com.solar.orientador.ui.SelectorDireccion
import com.solar.orientador.ui.f
import com.solar.orientador.ui.rememberPermisoUbicacion
import com.solar.orientador.ui.textoOrientacion
import com.solar.orientador.ui.theme.Alerta
import java.time.LocalDate

private fun orient(o: SolarCalc.Orientacion) = textoOrientacion(o)

@Composable
fun RecomendadoScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    rememberPermisoUbicacion { vm.gps.iniciar() }
    val usarGps by vm.usarGps.collectAsState()
    val ubic by vm.ubicacion.collectAsState()
    val gpsUbic by vm.gps.ubicacion.collectAsState()
    val manual by vm.ubicacionManual.collectAsState()
    val r by vm.resultado.collectAsState()
    val todas by vm.resultados.collectAsState()
    val direccion by vm.direccion.collectAsState()

    var latTxt by rememberSaveable { mutableStateOf(manual?.latitud?.toString() ?: "") }
    var lonTxt by rememberSaveable { mutableStateOf(manual?.longitud?.toString() ?: "") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Ángulos recomendados", style = MaterialTheme.typography.headlineSmall)

        Seccion("Ubicación") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = usarGps, onClick = { vm.elegirGps(true) },
                    label = { Text("GPS del teléfono") },
                    leadingIcon = { Icon(Icons.Filled.MyLocation, null) })
                FilterChip(selected = !usarGps, onClick = { vm.elegirGps(false) },
                    label = { Text("Coordenadas") })
            }
            if (usarGps) {
                gpsUbic?.let {
                    Dato("Latitud", "${it.latitud.f(5)}°")
                    Dato("Longitud", "${it.longitud.f(5)}°")
                    Button(onClick = {
                        latTxt = it.latitud.f(5).replace(',', '.')
                        lonTxt = it.longitud.f(5).replace(',', '.')
                    }) { Text("Copiar a coordenadas manuales") }
                } ?: Text("Buscando señal GPS…")
            } else {
                Text(
                    "Grados decimales. Latitud negativa = Sur; longitud negativa = Oeste.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        latTxt, { latTxt = it }, Modifier.weight(1f), label = { Text("Latitud") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                    OutlinedTextField(
                        lonTxt, { lonTxt = it }, Modifier.weight(1f), label = { Text("Longitud") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                }
                error?.let { Text(it, color = Alerta) }
                Button(onClick = {
                    val lat = latTxt.trim().replace(',', '.').toDoubleOrNull()
                    val lon = lonTxt.trim().replace(',', '.').toDoubleOrNull()
                    error = when {
                        lat == null || lat !in -90.0..90.0 -> "La latitud debe estar entre -90 y 90."
                        lon == null || lon !in -180.0..180.0 -> "La longitud debe estar entre -180 y 180."
                        else -> null
                    }
                    if (error == null) vm.fijarManual(lat!!, lon!!)
                }) { Text("Calcular") }
            }
        }

        Seccion("Hacia dónde mira el panel") {
            SelectorDireccion(direccion) { vm.elegirDireccion(it) }
            Text(
                when (direccion) {
                    SolarCalc.Direccion.OPTIMA ->
                        "Se elige el lado que da más energía en cada caso (puede cambiar de Sur a Norte según el mes)."
                    SolarCalc.Direccion.SUR ->
                        "Orientación fija al Sur (180°); solo se calcula la inclinación. Útil si el techo o la estructura caen hacia el Sur."
                    SolarCalc.Direccion.NORTE ->
                        "Orientación fija al Norte (0°); solo se calcula la inclinación. Útil si el techo o la estructura caen hacia el Norte."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val res = r
        if (ubic == null) {
            Text("Indica una ubicación para ver las recomendaciones.")
            return@Column
        }
        if (res == null) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            return@Column
        }

        val mesActual = LocalDate.now().monthValue - 1
        val sufijo = when (direccion) {
            SolarCalc.Direccion.OPTIMA -> ""
            SolarCalc.Direccion.SUR -> " · al Sur"
            SolarCalc.Direccion.NORTE -> " · al Norte"
        }
        Seccion("Instalación fija (todo el año)$sufijo") {
            Text(orient(res.anual), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Dato("Energía estimada (cielo despejado)", "${res.kwhAnualFijo.f(0)} kWh/m²·año")
            val ganancia = (res.kwhAnualMensual / res.kwhAnualFijo - 1) * 100
            Dato("Ajustando cada mes", "${res.kwhAnualMensual.f(0)} kWh/m²·año (+${ganancia.f(1)} %)")
            if (res.anual.inclinacion < 10) {
                Text(
                    "Se aconseja un mínimo de 10° para que la lluvia limpie el panel y no se acumule polvo.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Seccion("Este mes (${SolarCalc.MESES[mesActual]})$sufijo") {
            Text(orient(res.meses[mesActual].orientacion), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
        }

        todas?.let { mapa ->
            val ref = mapa.getValue(SolarCalc.Direccion.OPTIMA)
            Seccion("Comparación: Sur vs Norte") {
                Fila("", "Fijo anual", "Este mes", "kWh/m²·año", encabezado = true,
                    pesos = listOf(0.8f, 1.2f, 1f, 1.1f))
                HorizontalDivider()
                listOf(SolarCalc.Direccion.SUR, SolarCalc.Direccion.NORTE).forEach { d ->
                    val x = mapa.getValue(d)
                    val pct = x.kwhAnualFijo / ref.kwhAnualFijo * 100
                    Fila(
                        if (d == SolarCalc.Direccion.SUR) "Sur" else "Norte",
                        corto(x.anual),
                        corto(x.meses[mesActual].orientacion),
                        "${x.kwhAnualFijo.f(0)} (${pct.f(0)} %)",
                        resaltar = d == direccion,
                        pesos = listOf(0.8f, 1.2f, 1f, 1.1f)
                    )
                }
                Text(
                    "kWh/m²·año con la inclinación fija anual de cada dirección; el porcentaje es respecto " +
                        "a la instalación fija óptima (${ref.kwhAnualFijo.f(0)} kWh/m²·año).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val restringida = direccion != SolarCalc.Direccion.OPTIMA
        Seccion("Por mes") {
            val pesos = if (restringida) listOf(1f, 0.8f, 0.9f, 0.9f, 1.1f, 0.9f)
            else listOf(1.1f, 0.9f, 1f, 1f, 1.2f)
            Fila(
                "Mes", "Incl.", "Orient.", "Sol 12h", "kWh/m²·d",
                *(if (restringida) arrayOf("% ópt.") else emptyArray()),
                encabezado = true, pesos = pesos
            )
            HorizontalDivider()
            res.meses.forEach { m ->
                val plano = m.orientacion.inclinacion < 0.5
                Fila(
                    SolarCalc.MESES[m.mes].take(3),
                    "${m.orientacion.inclinacion.f(0)}°",
                    if (plano) "Plano" else SolarCalc.cardinal(m.orientacion.azimut),
                    "${m.alturaMediodia.f(0)}°",
                    m.kwhDiaOptimo.f(2),
                    *(if (restringida) arrayOf((m.kwhDiaOptimo / m.kwhDiaLibre * 100).f(0)) else emptyArray()),
                    resaltar = m.mes == mesActual, pesos = pesos
                )
            }
            Text(
                "Sol 12h: altura del sol al mediodía solar. kWh/m²·d: energía diaria estimada con cielo " +
                    "despejado usando la inclinación del mes." +
                    (if (restringida) " % ópt.: energía respecto a la mejor orientación posible de ese mes." else ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (restringida && res.meses.any { it.orientacion.inclinacion < 0.5 }) {
                Text(
                    "«Plano» (0°): ese mes el sol pasa del otro lado; con esta orientación lo mejor es " +
                        "dejar el panel lo más horizontal posible.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Seccion("Si ajustas 2 veces al año") {
            res.estacional.forEach { Dato(it.nombre, orient(it.orientacion)) }
        }
        Seccion("Si ajustas 4 veces al año") {
            res.trimestral.forEach { Dato(it.nombre, orient(it.orientacion)) }
        }
        Text(
            "Cálculo: posición solar para el día representativo de cada mes y modelo de cielo despejado " +
                "(directa + difusa isotrópica + reflejo del suelo). Orientación respecto al norte verdadero. " +
                "Sombras, nubosidad local y temperatura no se tienen en cuenta.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Orientación compacta para tablas: «18° S», «0° plano». */
private fun corto(o: SolarCalc.Orientacion) =
    if (o.inclinacion < 0.5) "0° plano" else "${o.inclinacion.f(0)}° ${SolarCalc.cardinal(o.azimut)}"

@Composable
private fun Fila(
    vararg celdas: String,
    encabezado: Boolean = false, resaltar: Boolean = false,
    pesos: List<Float> = List(celdas.size) { 1f }
) {
    val peso = if (encabezado || resaltar) FontWeight.Bold else FontWeight.Normal
    val fondo = if (resaltar) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
    Row(Modifier.fillMaxWidth().background(fondo).padding(vertical = 4.dp, horizontal = 4.dp)) {
        celdas.forEachIndexed { i, t ->
            Text(t, Modifier.weight(pesos.getOrElse(i) { 1f }), fontWeight = peso,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}
