package io.github.zeusisgood.weakspot.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import org.junit.Test;

public class ShapeQuadsTest {

    private static final int QUAD = 4 * ShapeQuads.STRIDE;

    private static FloatArrayList points(double... xyz) {
        FloatArrayList v = new FloatArrayList();
        for (int i = 0; i < xyz.length; i += 3) {
            v.add((float) xyz[i]);
            v.add((float) xyz[i + 1]);
            v.add((float) xyz[i + 2]);
            v.add(1);
            v.add(1);
            v.add(1);
            v.add(1);
        }
        return v;
    }

    private static FloatArrayList build(int mode, FloatArrayList v, boolean screen) {
        FloatArrayList out = new FloatArrayList();
        ShapeQuads.build(mode, v, screen, 0.01F, out);
        return out;
    }

    private static void assertNoNaN(FloatArrayList out) {
        for (int i = 0; i < out.size(); i++) {
            assertFalse("index " + i, Float.isNaN(out.getFloat(i)));
        }
    }

    /** 閉じた輪（Draw.endLoop が最初の点を足した形）。 */
    private static FloatArrayList closedSquare(double z) {
        return points(-1, -1, z, 1, -1, z, 1, 1, z, -1, 1, z, -1, -1, z);
    }

    @Test
    public void closedLoopHasOneQuadPerCorner() {
        FloatArrayList out = build(Draw.LINE_LOOP, closedSquare(-5), false);
        assertEquals(4 * QUAD, out.size());
        assertNoNaN(out);
    }

    @Test
    public void repeatedPointsAreSkipped() {
        FloatArrayList out = build(Draw.LINE_LOOP, points(0, 0, -5, 0, 0, -5, 1, 0, -5, 1, 0, -5, 0, 0, -5), false);
        assertEquals(2 * QUAD, out.size());
        assertNoNaN(out);
    }

    @Test
    public void edgeFacingTheCameraIsSkipped() {
        // 原点（カメラ）を通る直線の上の辺は、幅の向きが決まらない
        FloatArrayList out = build(Draw.LINE_LOOP, points(0, 0, -2, 0, 0, -4, 1, 0, -4, 0, 0, -2), false);
        assertEquals(2 * QUAD, out.size());
        assertNoNaN(out);
    }

    @Test
    public void worldLineWidthGrowsWithDistance() {
        FloatArrayList near = build(Draw.LINE_LOOP, points(-1, 0, -1, 1, 0, -1), false);
        FloatArrayList far = build(Draw.LINE_LOOP, points(-1, 0, -10, 1, 0, -10), false);
        double nearWidth = Math.abs(near.getFloat(1 + ShapeQuads.STRIDE) - near.getFloat(1));
        double farWidth = Math.abs(far.getFloat(1 + ShapeQuads.STRIDE) - far.getFloat(1));
        assertTrue(farWidth > 5 * nearWidth);
    }

    @Test
    public void stripGoesAroundTheEdge() {
        // 外 0・内 0・外 1・内 1 → 外 0・内 0・内 1・外 1
        FloatArrayList out = build(Draw.TRIANGLE_STRIP, points(0, 0, 0, 0, 1, 0, 2, 0, 0, 2, 1, 0), false);
        assertEquals(QUAD, out.size());
        assertEquals(2, out.getFloat(2 * ShapeQuads.STRIDE), 0);
        assertEquals(1, out.getFloat(2 * ShapeQuads.STRIDE + 1), 0);
        assertEquals(2, out.getFloat(3 * ShapeQuads.STRIDE), 0);
        assertEquals(0, out.getFloat(3 * ShapeQuads.STRIDE + 1), 0);
    }

    @Test
    public void fanAndTrianglesBecomeOneQuadPerTriangle() {
        assertEquals(3 * QUAD, build(Draw.TRIANGLE_FAN, points(0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0, -1, 0, 0), false).size());
        assertEquals(2 * QUAD, build(Draw.TRIANGLES, points(0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 0, 0, 1, 1, 0, 0, 1, 0), false).size());
    }

    @Test
    public void screenQuadsFaceTheSameWayAsVanillaFill() {
        // 時計回り・反時計回りのどちらで渡しても、符号付き面積が負になる
        FloatArrayList a = build(Draw.QUADS, points(0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0), true);
        FloatArrayList b = build(Draw.QUADS, points(0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0), true);
        assertTrue(area(a) < 0);
        assertTrue(area(b) < 0);
    }

    private static double area(FloatArrayList q) {
        double area = 0;
        for (int k = 0; k < 4; k++) {
            int p = k * ShapeQuads.STRIDE;
            int r = ((k + 1) % 4) * ShapeQuads.STRIDE;
            area += q.getFloat(p) * q.getFloat(r + 1) - q.getFloat(r) * q.getFloat(p + 1);
        }
        return area;
    }
}
