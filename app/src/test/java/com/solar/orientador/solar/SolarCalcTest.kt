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
    fun diferenciaAngular() {
        assertEquals(20.0, SolarCalc.diferenciaAngular(350.0, 10.0), 1e-9)
        assertEquals(-20.0, SolarCalc.diferenciaAngular(10.0, 350.0), 1e-9)
        assertEquals("S", SolarCalc.cardinal(180.0))
        assertEquals("N", SolarCalc.cardinal(359.0))
    }
}
