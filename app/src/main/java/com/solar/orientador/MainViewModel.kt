package com.solar.orientador

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solar.orientador.data.AppDatabase
import com.solar.orientador.data.Panel
import com.solar.orientador.sensors.LocationTracker
import com.solar.orientador.sensors.OrientationTracker
import com.solar.orientador.sensors.Ubicacion
import com.solar.orientador.solar.SolarCalc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

enum class Objetivo { MES_ACTUAL, ANUAL }

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    val gps = LocationTracker(app)
    val orientacion = OrientationTracker(app)

    private val prefs = app.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    /** true = usar el GPS; false = usar las coordenadas escritas. */
    val usarGps = MutableStateFlow(prefs.getBoolean("usarGps", true))
    val ubicacionManual = MutableStateFlow(
        if (prefs.contains("lat")) Ubicacion(
            prefs.getFloat("lat", 0f).toDouble(), prefs.getFloat("lon", 0f).toDouble(), origen = "Manual"
        ) else null
    )
    val objetivo = MutableStateFlow(Objetivo.MES_ACTUAL)

    /** Hacia dónde se quiere apuntar el panel (óptima, Sur o Norte). */
    val direccion = MutableStateFlow(
        runCatching { SolarCalc.Direccion.valueOf(prefs.getString("direccion", null) ?: "") }
            .getOrDefault(SolarCalc.Direccion.OPTIMA)
    )

    val ubicacion: StateFlow<Ubicacion?> =
        combine(usarGps, gps.ubicacion, ubicacionManual) { usar, g, m -> if (usar) g ?: m else m ?: g }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Recomendaciones de las tres direcciones para la latitud activa
     * (redondeada a 0.1° para no recalcular sin necesidad).
     */
    val resultados: StateFlow<Map<SolarCalc.Direccion, SolarCalc.Resultado>?> = ubicacion
        .map { it?.let { u -> (u.latitud * 10).roundToInt() / 10.0 } }
        .distinctUntilChanged()
        .mapLatest { lat -> lat?.let { SolarCalc.calcularTodas(it) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Recomendaciones para la dirección elegida. */
    val resultado: StateFlow<SolarCalc.Resultado?> =
        combine(resultados, direccion) { todas, d -> todas?.get(d) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun elegirDireccion(d: SolarCalc.Direccion) {
        direccion.value = d
        prefs.edit().putString("direccion", d.name).apply()
    }

    fun fijarManual(lat: Double, lon: Double) {
        ubicacionManual.value = Ubicacion(lat, lon, origen = "Manual")
        usarGps.value = false
        prefs.edit().putFloat("lat", lat.toFloat()).putFloat("lon", lon.toFloat())
            .putBoolean("usarGps", false).apply()
    }

    fun elegirGps(usar: Boolean) {
        usarGps.value = usar
        prefs.edit().putBoolean("usarGps", usar).apply()
    }

    // --- Paneles ---
    private val dao = AppDatabase.get(app).panelDao()
    val paneles: StateFlow<List<Panel>> = dao.todos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun guardar(panel: Panel) = viewModelScope.launch { dao.guardar(panel) }
    fun borrar(panel: Panel) = viewModelScope.launch { dao.borrar(panel) }
    fun limpiadoHoy(panel: Panel) = viewModelScope.launch {
        dao.marcarLimpieza(panel.id, LocalDate.now().toEpochDay())
    }

    override fun onCleared() {
        gps.detener()
        orientacion.detener()
    }
}
