package com.solar.orientador.sensors

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Ubicacion(
    val latitud: Double,
    val longitud: Double,
    val altitud: Double? = null,
    val precisionM: Float? = null,
    val origen: String = "GPS"
)

/** Seguimiento de la posición con el GPS del teléfono (sin servicios de Google). */
class LocationTracker(context: Context) {

    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val _ubicacion = MutableStateFlow<Ubicacion?>(null)
    val ubicacion: StateFlow<Ubicacion?> = _ubicacion.asStateFlow()

    private var activo = false

    private val listener = LocationListener { loc -> publicar(loc) }

    private fun publicar(loc: Location) {
        val actual = _ubicacion.value
        // Preferimos el GPS; una posición de red solo reemplaza si es más precisa o no hay otra.
        if (actual != null && loc.provider != LocationManager.GPS_PROVIDER &&
            actual.origen == "GPS" && (actual.precisionM ?: 999f) <= loc.accuracy
        ) return
        _ubicacion.value = Ubicacion(
            latitud = loc.latitude,
            longitud = loc.longitude,
            altitud = if (loc.hasAltitude()) loc.altitude else null,
            precisionM = if (loc.hasAccuracy()) loc.accuracy else null,
            origen = if (loc.provider == LocationManager.GPS_PROVIDER) "GPS" else "Red"
        )
    }

    @SuppressLint("MissingPermission")
    fun iniciar() {
        if (activo) return
        activo = true
        try {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { p ->
                if (lm.isProviderEnabled(p)) {
                    lm.getLastKnownLocation(p)?.let { publicar(it) }
                    lm.requestLocationUpdates(p, 1000L, 0f, listener, Looper.getMainLooper())
                }
            }
        } catch (e: SecurityException) {
            activo = false
        }
    }

    fun detener() {
        if (!activo) return
        lm.removeUpdates(listener)
        activo = false
    }

    fun gpsActivado(): Boolean = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)

    companion object {
        /** Declinación magnética (°, positiva al Este) según el modelo WMM incluido en Android. */
        fun declinacion(lat: Double, lon: Double, alt: Double?): Double =
            GeomagneticField(
                lat.toFloat(), lon.toFloat(), (alt ?: 0.0).toFloat(), System.currentTimeMillis()
            ).declination.toDouble()
    }
}
