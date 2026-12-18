package com.solar.orientador.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.solar.orientador.solar.SolarCalc
import java.util.Locale

fun Double.f(dec: Int = 1): String = String.format(Locale.getDefault(), "%.${dec}f", this)

/** Pide el permiso de ubicación una vez y devuelve si está concedido. */
@Composable
fun rememberPermisoUbicacion(alConceder: () -> Unit): Boolean {
    val ctx = LocalContext.current
    fun concedido() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    var ok by remember { mutableStateOf(concedido()) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        ok = concedido()
        if (ok) alConceder()
    }
    LaunchedEffect(Unit) {
        if (ok) alConceder()
        else lanzador.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    return ok
}

@Composable
fun Seccion(titulo: String, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            contenido()
        }
    }
}

@Composable
fun Dato(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

/** Texto de una orientación; con 0° el azimut no importa y se indica «horizontal». */
fun textoOrientacion(o: SolarCalc.Orientacion): String =
    if (o.inclinacion < 0.5) "0° (horizontal)"
    else "${o.inclinacion.f(0)}° hacia ${SolarCalc.cardinal(o.azimut)} (${o.azimut.f(0)}°)"

/** Fichas para elegir hacia dónde se apunta el panel: óptima, Sur o Norte. */
@Composable
fun SelectorDireccion(actual: SolarCalc.Direccion, alElegir: (SolarCalc.Direccion) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SolarCalc.Direccion.values().forEach { d ->
            FilterChip(
                selected = d == actual,
                onClick = { alElegir(d) },
                label = {
                    Text(
                        when (d) {
                            SolarCalc.Direccion.OPTIMA -> "Óptima"
                            SolarCalc.Direccion.SUR -> "Al Sur"
                            SolarCalc.Direccion.NORTE -> "Al Norte"
                        }
                    )
                }
            )
        }
    }
}
