package com.solar.orientador.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "paneles")
data class Panel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modelo: String,
    val fabricante: String = "",
    val cantidad: Int = 1,
    /** Potencia máxima STC (W) */
    val potenciaW: Double? = null,
    /** Tensión de circuito abierto (V) */
    val voc: Double? = null,
    /** Tensión en el punto de máxima potencia (V) */
    val vmp: Double? = null,
    /** Corriente de cortocircuito (A) */
    val isc: Double? = null,
    /** Corriente en el punto de máxima potencia (A) */
    val imp: Double? = null,
    val largoMm: Double? = null,
    val anchoMm: Double? = null,
    val espesorMm: Double? = null,
    val pesoKg: Double? = null,
    /** Fecha de la última limpieza (LocalDate.toEpochDay) */
    val ultimaLimpieza: Long? = null,
    /** Cada cuántos días conviene limpiar (para el aviso) */
    val intervaloLimpiezaDias: Int = 30,
    val ubicacion: String = "",
    val notas: String = ""
) {
    val areaM2: Double? get() = if (largoMm != null && anchoMm != null) largoMm * anchoMm / 1e6 else null
    /** Eficiencia aproximada del módulo en STC (1000 W/m²). */
    val eficiencia: Double? get() = areaM2?.let { a -> potenciaW?.let { it / (a * 1000.0) } }
    /** Factor de forma = Pmp / (Voc·Isc). */
    val factorForma: Double?
        get() = if (vmp != null && imp != null && voc != null && isc != null && voc * isc > 0)
            vmp * imp / (voc * isc) else null
}

@Dao
interface PanelDao {
    @Query("SELECT * FROM paneles ORDER BY modelo COLLATE NOCASE")
    fun todos(): Flow<List<Panel>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(panel: Panel): Long

    @Delete
    suspend fun borrar(panel: Panel)

    @Query("UPDATE paneles SET ultimaLimpieza = :dia WHERE id = :id")
    suspend fun marcarLimpieza(id: Long, dia: Long)
}

@Database(entities = [Panel::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun panelDao(): PanelDao

    companion object {
        @Volatile private var instancia: AppDatabase? = null
        fun get(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "paneles.db")
                .build().also { instancia = it }
        }
    }
}
