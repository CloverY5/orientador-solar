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
import com.solar.orientador.ui.f
import com.solar.orientador.ui.rememberPermisoUbicacion
import com.solar.orientador.ui.theme.Alerta
import java.time.LocalDate

private fun orient(o: SolarCalc.Orientacion) =
    "${o.inclinacion.f(0)}° hacia ${SolarCalc.cardinal(o.azimut)} (${o.azimut.f(0)}°)"

@Composable
fun RecomendadoScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    rememberPermisoUbicacion { vm.gps.iniciar() }
    val usarGps by vm.usarGps.collectAsState()
    val ubic by vm.ubicacion.collectAsState()
    val gpsUbic by vm.gps.ubicacion.collectAsState()
    val manual by vm.ubicacionManual.collectAsState()
    val r by vm.resultado.collectAsState()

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
        Seccion("Instalación fija (todo el año)") {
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

        Seccion("Este mes (${SolarCalc.MESES[mesActual]})") {
            Text(orient(res.meses[mesActual].orientacion), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
        }

        Seccion("Por mes") {
            Fila("Mes", "Incl.", "Orient.", "Sol 12h", "kWh/m²·d", encabezado = true)
            HorizontalDivider()
            res.meses.forEach { m ->
                Fila(
                    SolarCalc.MESES[m.mes].take(3),
                    "${m.orientacion.inclinacion.f(0)}°",
                    SolarCalc.cardinal(m.orientacion.azimut),
                    "${m.alturaMediodia.f(0)}°",
                    m.kwhDiaOptimo.f(2),
                    resaltar = m.mes == mesActual
                )
            }
            Text(
                "Sol 12h: altura del sol al mediodía solar. kWh/m²·d: energía diaria estimada con cielo " +
                    "despejado usando la inclinación del mes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

@Composable
private fun Fila(
    a: String, b: String, c: String, d: String, e: String,
    encabezado: Boolean = false, resaltar: Boolean = false
) {
    val peso = if (encabezado || resaltar) FontWeight.Bold else FontWeight.Normal
    val fondo = if (resaltar) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent
    Row(Modifier.fillMaxWidth().background(fondo).padding(vertical = 4.dp, horizontal = 4.dp)) {
        listOf(a to 1.1f, b to 0.9f, c to 1f, d to 1f, e to 1.2f).forEach { (t, w) ->
            Text(t, Modifier.weight(w), fontWeight = peso, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
