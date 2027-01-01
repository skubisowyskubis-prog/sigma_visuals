package pl.visualsmenu;

import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/** Proste rysowanie kolorowych czworokątów w 3D. */
final class Gfx {
    static VertexConsumer buf;
    static Matrix4f m;

    static void v(float x, float y, float z, int color) {
        buf.vertex(m, x, y, z).color(color);
    }

    static void quad(float[] a, float[] b, float[] c, float[] d, int color) {
        v(a[0], a[1], a[2], color);
        v(b[0], b[1], b[2], color);
        v(c[0], c[1], c[2], color);
        v(d[0], d[1], d[2], color);
    }

    static float[] p(float x, float y, float z) {
        return new float[]{x, y, z};
    }

    static int shade(int argb, float f) {
        int r = Math.min(255, (int) (((argb >> 16) & 255) * f));
        int g = Math.min(255, (int) (((argb >> 8) & 255) * f));
        int b = Math.min(255, (int) ((argb & 255) * f));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int s = 0; s <= 24; s += 8) {
            int x = (a >>> s) & 255, y = (b >>> s) & 255;
            out |= (int) (x + (y - x) * t) << s;
        }
        return out;
    }

    static void box(float x1, float y1, float z1, float x2, float y2, float z2, int c) {
        quad(p(x1, y1, z1), p(x2, y1, z1), p(x2, y2, z1), p(x1, y2, z1), c);
        quad(p(x1, y1, z2), p(x2, y1, z2), p(x2, y2, z2), p(x1, y2, z2), shade(c, 0.8f));
        quad(p(x1, y1, z1), p(x1, y1, z2), p(x1, y2, z2), p(x1, y2, z1), shade(c, 0.7f));
        quad(p(x2, y1, z1), p(x2, y1, z2), p(x2, y2, z2), p(x2, y2, z1), shade(c, 0.7f));
        quad(p(x1, y1, z1), p(x2, y1, z1), p(x2, y1, z2), p(x1, y1, z2), shade(c, 1.1f));
        quad(p(x1, y2, z1), p(x2, y2, z1), p(x2, y2, z2), p(x1, y2, z2), shade(c, 0.6f));
    }

    /** Ścięty stożek od promienia r1 na wysokości y1 do r2 na y2. */
    static void cone(float y1, float r1, float y2, float r2, int c) {
        for (int i = 0; i < 28; i++) {
            float a = (float) (Math.PI * 2 * i / 28), b = (float) (Math.PI * 2 * (i + 1) / 28);
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float cb = (float) Math.cos(b), sb = (float) Math.sin(b);
            quad(p(ca * r1, y1, sa * r1), p(cb * r1, y1, sb * r1), p(cb * r2, y2, sb * r2),
                    p(ca * r2, y2, sa * r2), shade(c, 0.8f + 0.2f * ca));
        }
    }
}
