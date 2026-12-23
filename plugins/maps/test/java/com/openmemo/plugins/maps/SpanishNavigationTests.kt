package com.openmemo.plugins.maps

import org.junit.Assert.assertEquals
import org.junit.Test

/** Google Maps in Spanish (the language Alabuen's fork hard-coded; here it is one of Settings → Language). */
class SpanishNavigationTests {
    @Test
    fun spanishManeuvers() {
        assertEquals(15, MapsNavigationParser.maneuverId("Gira a la derecha en Av. Reforma"))
        assertEquals(2, MapsNavigationParser.maneuverId("Gira a la izquierda"))
        assertEquals(6, MapsNavigationParser.maneuverId("Gira ligeramente a la izquierda"))
        assertEquals(19, MapsNavigationParser.maneuverId("Gira levemente a la derecha"))
        assertEquals(30, MapsNavigationParser.maneuverId("Mantente a la derecha en la bifurcación"))
        assertEquals(28, MapsNavigationParser.maneuverId("Mantente a la izquierda"))
        assertEquals(32, MapsNavigationParser.maneuverId("Da vuelta en U"))
        assertEquals(46, MapsNavigationParser.maneuverId("Tu destino está a la derecha"))
        assertEquals(46, MapsNavigationParser.maneuverId("Has llegado a tu destino"))
        assertEquals(55, MapsNavigationParser.maneuverId("Toma el transbordador"))
        assertEquals(1, MapsNavigationParser.maneuverId("Continúa recto"))
    }

    @Test
    fun spanishRoadNames() {
        assertEquals("Av. Reforma", MapsNavigationParser.roadName("Gira a la derecha en Av. Reforma"))
        assertEquals("Periférico Sur", MapsNavigationParser.roadName("Continúa por Periférico Sur"))
        assertEquals("Periférico Sur", MapsNavigationParser.roadName("Toma la salida hacia Periférico Sur"))
        // "por la derecha" names a direction, not a road, so nothing is cut off the instruction.
        assertEquals("Continúa por la derecha", MapsNavigationParser.roadName("Continúa por la derecha"))
        // The road that follows it is still the answer.
        assertEquals("Carretera 57", MapsNavigationParser.roadName("Continúa por la derecha en Carretera 57"))
        assertEquals("Gira a la derecha", MapsNavigationParser.roadName("Gira a la derecha"))
        assertEquals("Gira a la izquierda", MapsNavigationParser.roadName("Gira a la izquierda"))
    }
}
