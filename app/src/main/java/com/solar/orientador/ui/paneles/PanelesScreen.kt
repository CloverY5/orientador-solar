package com.solar.orientador.ui.paneles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.solar.orientador.MainViewModel
import com.solar.orientador.data.Panel
import com.solar.orientador.ui.Dato
import com.solar.orientador.ui.f
import com.solar.orientador.ui.theme.Alerta
import com.solar.orientador.ui.theme.Ok
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun PanelesScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val paneles by vm.paneles.collectAsState()
    var editando by remember { mutableStateOf<Panel?>(null) }
    var nuevo by remember { mutableStateOf(false) }
    var aBorrar by remember { mutableStateOf<Panel?>(null) }

    if (editando != null || nuevo) {
        FormularioPanel(
            inicial = editando,
            modifier = modifier,
            alGuardar = { vm.guardar(it); editando = null; nuevo = false },
            alCancelar = { editando = null; nuevo = false }
        )
        return
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Mis paneles", style = MaterialTheme.typography.headlineSmall) }
            if (paneles.isEmpty()) {
                item {
                    Text(
                        "Aún no hay paneles guardados. Pulsa «Añadir panel» para registrar el primero.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item { Resumen(paneles) }
            }
            items(paneles, key = { it.id }) { p ->
                TarjetaPanel(
                    p,
                    alEditar = { editando = p },
                    alBorrar = { aBorrar = p },
                    alLimpiar = { vm.limpiadoHoy(p) }
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = { nuevo = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("Añadir panel") }
        )
    }

    aBorrar?.let { p ->
        AlertDialog(
            onDismissRequest = { aBorrar = null },
            title = { Text("¿Borrar «${p.modelo}»?") },
            text = { Text("Se eliminarán sus datos de este teléfono.") },
            confirmButton = { TextButton(onClick = { vm.borrar(p); aBorrar = null }) { Text("Borrar") } },
            dismissButton = { TextButton(onClick = { aBorrar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Resumen(paneles: List<Panel>) {
    val modulos = paneles.sumOf { it.cantidad }
    val potencia = paneles.sumOf { (it.potenciaW ?: 0.0) * it.cantidad }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Dato("Módulos registrados", "$modulos")
            Dato("Potencia total instalada", if (potencia >= 1000) "${(potencia / 1000).f(2)} kWp" else "${potencia.f(0)} Wp")
        }
    }
}

@Composable
private fun TarjetaPanel(p: Panel, alEditar: () -> Unit, alBorrar: () -> Unit, alLimpiar: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.modelo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val sub = listOf(p.fabricante, if (p.cantidad > 1) "× ${p.cantidad}" else "", p.ubicacion)
                        .filter { it.isNotBlank() }.joinToString(" · ")
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = alEditar) { Icon(Icons.Filled.Edit, "Editar") }
                IconButton(onClick = alBorrar) { Icon(Icons.Filled.Delete, "Borrar") }
            }
            p.potenciaW?.let { Dato("Potencia (Pmax)", "${it.f(0)} W") }
            if (p.voc != null || p.vmp != null) Dato("Voc / Vmp", "${p.voc?.f(2) ?: "—"} V / ${p.vmp?.f(2) ?: "—"} V")
            if (p.isc != null || p.imp != null) Dato("Isc / Imp", "${p.isc?.f(2) ?: "—"} A / ${p.imp?.f(2) ?: "—"} A")
            if (p.largoMm != null || p.anchoMm != null) {
                Dato(
                    "Dimensiones",
                    listOfNotNull(p.largoMm, p.anchoMm, p.espesorMm).joinToString(" × ") { it.f(0) } + " mm"
                )
            }
            p.areaM2?.let { Dato("Área", "${it.f(2)} m²") }
            p.eficiencia?.let { Dato("Eficiencia", "${(it * 100).f(1)} %") }
            p.factorForma?.let { Dato("Factor de forma", "${(it * 100).f(1)} %") }
            p.pesoKg?.let { Dato("Peso", "${it.f(1)} kg") }

            val ult = p.ultimaLimpieza?.let { LocalDate.ofEpochDay(it) }
            if (ult == null) {
                Text("Sin limpieza registrada", color = Alerta)
            } else {
                val dias = ChronoUnit.DAYS.between(ult, LocalDate.now())
                val vencida = dias > p.intervaloLimpiezaDias
                Dato("Última limpieza", "${ult.format(FORMATO_FECHA)} (hace $dias d)")
                Text(
                    if (vencida) "Toca limpiar (cada ${p.intervaloLimpiezaDias} días)"
                    else "Próxima limpieza en ${p.intervaloLimpiezaDias - dias} días",
                    color = if (vencida) Alerta else Ok,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (p.notas.isNotBlank()) Text(p.notas, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = alLimpiar) {
                Icon(Icons.Filled.CleaningServices, null)
                Text("  Limpiado hoy")
            }
        }
    }
}

private enum class Campo(val etiqueta: String, val numerico: Boolean = true) {
    MODELO("Modelo *", false), FABRICANTE("Fabricante", false), CANTIDAD("Cantidad de módulos"),
    POTENCIA("Potencia máxima Pmax (W)"),
    VOC("Tensión circuito abierto Voc (V)"), VMP("Tensión máx. potencia Vmp (V)"),
    ISC("Corriente cortocircuito Isc (A)"), IMP("Corriente máx. potencia Imp (A)"),
    LARGO("Largo (mm)"), ANCHO("Ancho (mm)"), ESPESOR("Espesor (mm)"), PESO("Peso (kg)"),
    INTERVALO("Limpiar cada (días)"), UBICACION("Ubicación / instalación", false), NOTAS("Notas", false)
}

private fun Double?.s() = this?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormularioPanel(
    inicial: Panel?, modifier: Modifier, alGuardar: (Panel) -> Unit, alCancelar: () -> Unit
) {
    BackHandler(onBack = alCancelar)
    val valores = remember {
        mutableStateMapOf<Campo, String>().apply {
            val p = inicial
            put(Campo.MODELO, p?.modelo ?: "")
            put(Campo.FABRICANTE, p?.fabricante ?: "")
            put(Campo.CANTIDAD, (p?.cantidad ?: 1).toString())
            put(Campo.POTENCIA, p?.potenciaW.s())
            put(Campo.VOC, p?.voc.s()); put(Campo.VMP, p?.vmp.s())
            put(Campo.ISC, p?.isc.s()); put(Campo.IMP, p?.imp.s())
            put(Campo.LARGO, p?.largoMm.s()); put(Campo.ANCHO, p?.anchoMm.s())
            put(Campo.ESPESOR, p?.espesorMm.s()); put(Campo.PESO, p?.pesoKg.s())
            put(Campo.INTERVALO, (p?.intervaloLimpiezaDias ?: 30).toString())
            put(Campo.UBICACION, p?.ubicacion ?: ""); put(Campo.NOTAS, p?.notas ?: "")
        }
    }
    var limpieza by remember { mutableStateOf(inicial?.ultimaLimpieza) }
    var elegirFecha by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun num(c: Campo) = valores[c]?.trim()?.replace(',', '.')?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = alCancelar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
            Text(if (inicial == null) "Nuevo panel" else "Editar panel", style = MaterialTheme.typography.headlineSmall)
        }

        fun grupo(titulo: String) = titulo
        @Composable
        fun campo(c: Campo, mod: Modifier = Modifier.fillMaxWidth()) = OutlinedTextField(
            value = valores[c] ?: "",
            onValueChange = { valores[c] = it },
            modifier = mod,
            label = { Text(c.etiqueta) },
            singleLine = c != Campo.NOTAS,
            keyboardOptions = if (c.numerico) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default
        )

        Text(grupo("Identificación"), style = MaterialTheme.typography.titleSmall)
        campo(Campo.MODELO); campo(Campo.FABRICANTE); campo(Campo.CANTIDAD); campo(Campo.UBICACION)

        Text("Datos eléctricos (STC)", style = MaterialTheme.typography.titleSmall)
        campo(Campo.POTENCIA)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            campo(Campo.VOC, Modifier.weight(1f)); campo(Campo.VMP, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            campo(Campo.ISC, Modifier.weight(1f)); campo(Campo.IMP, Modifier.weight(1f))
        }

        Text("Dimensiones", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            campo(Campo.LARGO, Modifier.weight(1f)); campo(Campo.ANCHO, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            campo(Campo.ESPESOR, Modifier.weight(1f)); campo(Campo.PESO, Modifier.weight(1f))
        }

        Text("Mantenimiento", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Última limpieza: " + (limpieza?.let { LocalDate.ofEpochDay(it).format(FORMATO_FECHA) } ?: "sin registrar"),
                Modifier.weight(1f)
            )
            OutlinedButton(onClick = { elegirFecha = true }) { Text("Elegir fecha") }
        }
        TextButton(onClick = { limpieza = LocalDate.now().toEpochDay() }) { Text("Marcar hoy") }
        campo(Campo.INTERVALO)
        campo(Campo.NOTAS)

        error?.let { Text(it, color = Alerta) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = alCancelar) { Text("Cancelar") }
            Button(onClick = {
                val modelo = valores[Campo.MODELO]?.trim().orEmpty()
                val invalido = Campo.entries.filter { it.numerico }
                    .firstOrNull { !valores[it].isNullOrBlank() && num(it) == null }
                error = when {
                    modelo.isEmpty() -> "Indica el modelo del panel."
                    invalido != null -> "Valor no válido en «${invalido.etiqueta}»."
                    else -> null
                }
                if (error == null) {
                    alGuardar(
                        Panel(
                            id = inicial?.id ?: 0,
                            modelo = modelo,
                            fabricante = valores[Campo.FABRICANTE]?.trim().orEmpty(),
                            cantidad = num(Campo.CANTIDAD)?.toInt()?.coerceAtLeast(1) ?: 1,
                            potenciaW = num(Campo.POTENCIA),
                            voc = num(Campo.VOC), vmp = num(Campo.VMP),
                            isc = num(Campo.ISC), imp = num(Campo.IMP),
                            largoMm = num(Campo.LARGO), anchoMm = num(Campo.ANCHO),
                            espesorMm = num(Campo.ESPESOR), pesoKg = num(Campo.PESO),
                            ultimaLimpieza = limpieza,
                            intervaloLimpiezaDias = num(Campo.INTERVALO)?.toInt()?.coerceAtLeast(1) ?: 30,
                            ubicacion = valores[Campo.UBICACION]?.trim().orEmpty(),
                            notas = valores[Campo.NOTAS]?.trim().orEmpty()
                        )
                    )
                }
            }) { Text("Guardar") }
        }
    }

    if (elegirFecha) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = (limpieza ?: LocalDate.now().toEpochDay()) * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { elegirFecha = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let {
                        limpieza = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    elegirFecha = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { elegirFecha = false }) { Text("Cancelar") } }
        ) { DatePicker(estado) }
    }
}
