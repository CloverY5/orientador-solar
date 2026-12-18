package com.solar.orientador.solar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarCalcTest {

    @Test
    fun hemisferioNorteMiraAlSur() {
        val r = SolarCalc.calcular(40.4)
        assertEquals(180.0, r.anual.azimut, 0.0)
        assertTrue("anual=${r.anual.inclinacion}", r.anual.inclinacion in 28.0..42.0)
        // Invierno más inclinado que verano
        assertTrue(r.meses[11].orientacion.inclinacion > r.meses[5].orientacion.inclinacion)
    }

    @Test
    fun hemisferioSurMiraAlNorte() {
        val r = SolarCalc.calcular(-33.4)
        assertEquals(0.0, r.anual.azimut, 0.0)
        assertTrue(r.meses[5].orientacion.inclinacion > r.meses[11].orientacion.inclinacion)
    }

    @Test
    fun ajusteMensualNuncaPeorQueFijo() {
        for (lat in listOf(-50.0, -20.0, 0.0, 10.0, 19.4, 45.0, 60.0)) {
            val r = SolarCalc.calcular(lat)
            assertTrue(r.kwhAnualMensual >= r.kwhAnualFijo - 1e-6)
        }
    }

    @Test
    fun direccionFijaRespetaElAzimut() {
        for (lat in listOf(-33.4, -5.0, 0.0, 18.1, 40.4)) {
            val todas = SolarCalc.calcularTodas(lat)
            for ((d, az) in listOf(SolarCalc.Direccion.SUR to 180.0, SolarCalc.Direccion.NORTE to 0.0)) {
                val r = todas.getValue(d)
                assertEquals(d, r.direccion)
                val orientaciones = r.meses.map { it.orientacion } + r.anual +
                    r.estacional.map { it.orientacion } + r.trimestral.map { it.orientacion }
                orientaciones.forEach {
                    assertEquals("lat=$lat $d", az, it.azimut, 0.0)
                    assertTrue(it.inclinacion in 0.0..90.0)
                }
                // Restringir nunca da más energía que el óptimo libre
                r.meses.forEach { assertTrue(it.kwhDiaOptimo <= it.kwhDiaLibre + 1e-9) }
                assertTrue(r.kwhAnualFijo <= todas.getValue(SolarCalc.Direccion.OPTIMA).kwhAnualFijo + 1e-6)
            }
        }
    }

    @Test
    fun tropicoNorteMirandoAlNorte() {
        // 18.1° N (Coatzacoalcos): en verano el sol pasa al norte del cénit
        val norte = SolarCalc.calcular(18.1, SolarCalc.Direccion.NORTE)
        val sur = SolarCalc.calcular(18.1, SolarCalc.Direccion.SUR)
        assertTrue("jun norte=${norte.meses[5].orientacion}", norte.meses[5].orientacion.inclinacion in 3.0..25.0)
        assertEquals(0.0, norte.meses[11].orientacion.inclinacion, 0.0)   // diciembre: plano
        assertEquals(0.0, sur.meses[5].orientacion.inclinacion, 0.0)      // junio al sur: plano
        assertTrue(sur.meses[11].orientacion.inclinacion > 30.0)          // diciembre al sur: muy inclinado
        // El óptimo libre coincide con la mejor de las dos direcciones en cada mes
        val libre = SolarCalc.calcular(18.1)
        for (m in 0..11) {
            val mejor = maxOf(norte.meses[m].kwhDiaOptimo, sur.meses[m].kwhDiaOptimo)
            assertEquals(libre.meses[m].kwhDiaOptimo, mejor, 1e-9)
        }
    }

    @Test
    fun optimaIgualQueAntes() {
        // La dirección por defecto conserva el comportamiento anterior
        assertEquals(SolarCalc.calcular(40.4).anual, SolarCalc.calcular(40.4, SolarCalc.Direccion.OPTIMA).anual)
        assertEquals(180.0, SolarCalc.calcular(19.4).anual.azimut, 0.0)
    }

    @Test
    fun diferenciaAngular() {
        assertEquals(20.0, SolarCalc.diferenciaAngular(350.0, 10.0), 1e-9)
        assertEquals(-20.0, SolarCalc.diferenciaAngular(10.0, 350.0), 1e-9)
        assertEquals("S", SolarCalc.cardinal(180.0))
        assertEquals("N", SolarCalc.cardinal(359.0))
    }
}
