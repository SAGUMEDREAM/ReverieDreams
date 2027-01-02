package cc.thonly.reverie_dreams.world.region;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Polygon2DTest {
    @Test void concaveNotchAndBoundary() {
        var p=new Polygon2D(new double[]{0,6,6,2,2,0},new double[]{0,0,2,2,6,6},0);
        assertTrue(p.contains(1,5));assertTrue(p.contains(5,1));assertFalse(p.contains(4,4));
        assertTrue(p.contains(2,4));assertTrue(p.contains(2,2));assertTrue(p.contains(0,0));
        assertFalse(p.contains(6.001,1));assertFalse(p.contains(-.001,1));
    }
    @Test void negativeCoordinatesReversedWindingAndClosingVertex() {
        var p=new Polygon2D(new double[]{-8,-8,-2,-2,-8},new double[]{-8,-2,-2,-8,-8},0);
        assertTrue(p.contains(-5,-5));assertTrue(p.contains(-8,-4));assertTrue(p.contains(-2,-2));
        assertFalse(p.contains(0,0));assertFalse(p.contains(-9,-5));
    }
    @Test void exactBufferAndRoundedCorners() {
        var p=new Polygon2D(new double[]{0,10,10,0},new double[]{0,0,10,10},32);
        assertTrue(p.contains(41,5));assertTrue(p.contains(42,5));assertFalse(p.contains(43,5));
        assertTrue(p.contains(10+32/Math.sqrt(2),10+32/Math.sqrt(2)));
        assertFalse(p.contains(42,42));
    }
    @Test void invalidGeometryIsReportedAtLoad() {
        assertThrows(IllegalArgumentException.class,()->new Polygon2D(new double[]{0,1,2},new double[]{0,1,2},0));
        assertThrows(IllegalArgumentException.class,()->new Polygon2D(new double[]{0,1,Double.NaN},new double[]{0,0,1},0));
        assertThrows(IllegalArgumentException.class,()->new Polygon2D(new double[]{0,1,0},new double[]{0,0,1},-1));
    }
}
