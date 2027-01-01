package io.github.zeusisgood.weakspot.client;

import it.unimi.dsi.fastutil.floats.FloatArrayList;

/**
 * Draw の形（扇・帯・三角・線の輪）を四角（4 頂点ずつ）に組み直す。26.3 の描き方が四角だけなので。
 * 頂点は x, y, z, r, g, b, a の 7 つずつ。
 */
final class ShapeQuads {

    static final int STRIDE = 7;

    private ShapeQuads() {
    }

    /**
     * @param screen GUI の座標（XY 平面。y は下向き）なら true、カメラからの相対座標なら false
     * @param halfWidth 線の幅の半分。GUI は座標の単位、ワールドはカメラからの距離 1 あたり（距離を掛ける）
     */
    static void build(int mode, FloatArrayList v, boolean screen, float halfWidth, FloatArrayList out) {
        int n = v.size() / STRIDE;
        int start = out.size();
        switch (mode) {
            case Draw.QUADS:
                for (int i = 0; i + 3 < n; i += 4) {
                    quad(v, i, i + 1, i + 2, i + 3, out);
                }
                break;
            case Draw.TRIANGLES:
                for (int i = 0; i + 2 < n; i += 3) {
                    quad(v, i, i + 1, i + 2, i + 2, out);
                }
                break;
            case Draw.TRIANGLE_FAN:
                for (int i = 1; i + 1 < n; i++) {
                    quad(v, 0, i, i + 1, i + 1, out);
                }
                break;
            case Draw.TRIANGLE_STRIP:
                // 呼ぶ側は外・内の順に並べる。並んだ順のままだと、ねじれた四角になる
                for (int i = 0; i + 3 < n; i += 2) {
                    quad(v, i, i + 1, i + 3, i + 2, out);
                }
                break;
            case Draw.LINE_LOOP:
                // 輪は Draw.endLoop が最初の点を足して閉じているので、最後から最初への辺は足さない
                for (int i = 0; i + 1 < n; i++) {
                    edge(v, i, i + 1, screen, halfWidth, out);
                }
                break;
            default:
                throw new IllegalArgumentException("mode " + mode);
        }
        if (screen) {
            faceFront(out, start);
        }
    }

    private static void quad(FloatArrayList v, int a, int b, int c, int d, FloatArrayList out) {
        copy(v, a, out);
        copy(v, b, out);
        copy(v, c, out);
        copy(v, d, out);
    }

    private static void copy(FloatArrayList v, int i, FloatArrayList out) {
        for (int k = 0; k < STRIDE; k++) {
            out.add(v.getFloat(i * STRIDE + k));
        }
    }

    private static void edge(FloatArrayList v, int a, int b, boolean screen, float halfWidth, FloatArrayList out) {
        double ax = v.getFloat(a * STRIDE);
        double ay = v.getFloat(a * STRIDE + 1);
        double az = v.getFloat(a * STRIDE + 2);
        double ex = v.getFloat(b * STRIDE) - ax;
        double ey = v.getFloat(b * STRIDE + 1) - ay;
        double ez = v.getFloat(b * STRIDE + 2) - az;
        double edgeLength = Math.sqrt(ex * ex + ey * ey + ez * ez);
        if (edgeLength < 1e-9) {
            return;
        }
        double wx;
        double wy;
        double wz;
        if (screen) {
            wx = -ey / edgeLength * halfWidth;
            wy = ex / edgeLength * halfWidth;
            wz = 0;
        } else {
            // 辺と視線（中点）の両方に垂直な向きに広げる
            double mx = ax + ex / 2;
            double my = ay + ey / 2;
            double mz = az + ez / 2;
            double midLength = Math.sqrt(mx * mx + my * my + mz * mz);
            double cx = ey * mz - ez * my;
            double cy = ez * mx - ex * mz;
            double cz = ex * my - ey * mx;
            double crossLength = Math.sqrt(cx * cx + cy * cy + cz * cz);
            if (crossLength < 1e-6 * edgeLength * midLength) {
                return;
            }
            double scale = halfWidth * midLength / crossLength;
            wx = cx * scale;
            wy = cy * scale;
            wz = cz * scale;
        }
        point(v, a, -wx, -wy, -wz, out);
        point(v, a, wx, wy, wz, out);
        point(v, b, wx, wy, wz, out);
        point(v, b, -wx, -wy, -wz, out);
    }

    private static void point(FloatArrayList v, int i, double dx, double dy, double dz, FloatArrayList out) {
        out.add((float) (v.getFloat(i * STRIDE) + dx));
        out.add((float) (v.getFloat(i * STRIDE + 1) + dy));
        out.add((float) (v.getFloat(i * STRIDE + 2) + dz));
        for (int k = 3; k < STRIDE; k++) {
            out.add(v.getFloat(i * STRIDE + k));
        }
    }

    /** GUI の pipeline は裏向きをカリングするので、バニラの fill と同じ向き（y 下向きで符号付き面積が負）にそろえる。 */
    private static void faceFront(FloatArrayList out, int start) {
        for (int q = start; q + 4 * STRIDE <= out.size(); q += 4 * STRIDE) {
            double area = 0;
            for (int k = 0; k < 4; k++) {
                int p = q + k * STRIDE;
                int r = q + ((k + 1) % 4) * STRIDE;
                area += out.getFloat(p) * out.getFloat(r + 1) - out.getFloat(r) * out.getFloat(p + 1);
            }
            if (area > 0) {
                // 1 番目と 3 番目を入れ替えると向きが逆になる
                for (int k = 0; k < STRIDE; k++) {
                    float t = out.getFloat(q + STRIDE + k);
                    out.set(q + STRIDE + k, out.getFloat(q + 3 * STRIDE + k));
                    out.set(q + 3 * STRIDE + k, t);
                }
            }
        }
    }
}
