package pl.visualsmenu;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

import static pl.visualsmenu.Gfx.*;

public class Sky {
    private static float radius;

    /** Punkt na kopule: az = kierunek, el = wysokość nad horyzontem (radiany). */
    private static float[] dome(float az, float el, float scale) {
        float r = radius * scale;
        return p(MathHelper.cos(el) * MathHelper.cos(az) * r, MathHelper.sin(el) * r,
                MathHelper.cos(el) * MathHelper.sin(az) * r);
    }

    private static int bright(int rgb, int alpha) {
        return shade((alpha << 24) | rgb, Config.INSTANCE.skyBright);
    }

    public static void render(WorldRenderContext ctx) {
        Config c = Config.INSTANCE;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (c.sky == 0 || ctx.matrixStack() == null || ctx.consumers() == null
                || mc.world == null || mc.world.getRegistryKey() != World.OVERWORLD) return;
        // kopuła leży za załadowanym terenem, więc bloki ją zasłaniają
        radius = Math.max(96, mc.options.getClampedViewDistance() * 16 * 1.6f);
        m = ctx.matrixStack().peek().getPositionMatrix();
        buf = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        float time = (System.currentTimeMillis() % 1_000_000) / 1000f;

        for (int i = 0; i < 32; i++) {
            float a = MathHelper.TAU * i / 32, b = MathHelper.TAU * (i + 1) / 32;
            for (int j = 0; j < 14; j++) {
                float e1 = -1.55f + 3.12f * j / 14, e2 = -1.55f + 3.12f * (j + 1) / 14;
                int c1 = mix(bright(c.skyBottom, 255), bright(c.skyTop, 255), e1 / 1.0f);
                int c2 = mix(bright(c.skyBottom, 255), bright(c.skyTop, 255), e2 / 1.0f);
                float[] p1 = dome(a, e1, 1), p2 = dome(b, e1, 1), p3 = dome(b, e2, 1), p4 = dome(a, e2, 1);
                v(p1[0], p1[1], p1[2], c1);
                v(p2[0], p2[1], p2[2], c1);
                v(p3[0], p3[1], p3[2], c2);
                v(p4[0], p4[1], p4[2], c2);
            }
        }

        Random rnd = new Random(42);
        if (c.sky == 1) { // mgławice
            int[] colors = {0x8B5CF6, 0x2563EB, 0xDB2777};
            for (int i = 0; i < 14; i++) {
                blob(rnd.nextFloat() * MathHelper.TAU, 0.2f + rnd.nextFloat(), 0.25f + rnd.nextFloat() * 0.25f,
                        colors[i % 3], 60, 0.985f);
            }
        }
        if (c.sky == 2) { // zorza
            for (int band = 0; band < 3; band++) {
                for (int i = 0; i < 64; i++) {
                    float a = MathHelper.TAU * i / 64, b = MathHelper.TAU * (i + 1) / 64;
                    float e1 = 0.35f + band * 0.18f + 0.1f * MathHelper.sin(a * 3 + time * 0.4f + band);
                    float e2 = 0.35f + band * 0.18f + 0.1f * MathHelper.sin(b * 3 + time * 0.4f + band);
                    float h = 0.2f + 0.08f * MathHelper.sin(a * 7 - time);
                    int low = bright(band == 2 ? 0xA855F7 : 0x34D399, 150), high = bright(0x22D3EE, 0);
                    float[] p1 = dome(a, e1, 0.98f), p2 = dome(b, e2, 0.98f);
                    float[] p3 = dome(b, e2 + h, 0.98f), p4 = dome(a, e1 + h, 0.98f);
                    v(p1[0], p1[1], p1[2], low);
                    v(p2[0], p2[1], p2[2], low);
                    v(p3[0], p3[1], p3[2], high);
                    v(p4[0], p4[1], p4[2], high);
                }
            }
        }
        if (c.sky == 3) blob(1.57f, 0.12f, 0.22f, 0xFFD27A, 255, 0.96f); // słońce
        if (c.sky == 4) { // chmurki
            for (int i = 0; i < 40; i++) {
                float az = i / 8 * MathHelper.TAU / 5 + rnd.nextFloat() * 0.4f + time * 0.005f;
                blob(az, 0.2f + (i / 8 % 3) * 0.2f + rnd.nextFloat() * 0.06f, 0.08f + rnd.nextFloat() * 0.08f,
                        0xFFFFFF, 130, 0.98f);
            }
        }
        if (c.sky == 5) { // krwawy księżyc
            blob(1.57f, 0.6f, 0.3f, 0xFF2A2A, 110, 0.97f);
            blob(1.57f, 0.6f, 0.11f, 0xFF5A4A, 255, 0.96f);
        }
        if (c.sky != 3 && c.sky != 4) {
            for (int i = 0; i < 500; i++) {
                float az = rnd.nextFloat() * MathHelper.TAU, el = rnd.nextFloat() * 1.5f;
                float size = 0.0015f + rnd.nextFloat() * 0.003f;
                int alpha = 150 + (int) (100 * MathHelper.sin(time * 2 + i));
                star(az, el, size, bright(0xFFFFFF, Math.max(40, Math.min(255, alpha))));
            }
        }
        if (c.sky == 6) { // spadające gwiazdy
            for (int i = 0; i < 5; i++) {
                float t = (time * 0.5f + i * 0.37f) % 1f;
                float az = i * 1.3f + t * 0.5f, el = 1.1f - t * 0.7f;
                for (int k = 0; k < 14; k++) {
                    star(az - k * 0.007f, el + k * 0.01f, 0.006f * (1 - k / 15f), bright(0xBFE3FF, 255 - k * 17));
                }
            }
        }
    }

    private static void star(float az, float el, float size, int color) {
        quad(dome(az - size, el, 0.97f), dome(az, el - size, 0.97f),
                dome(az + size, el, 0.97f), dome(az, el + size, 0.97f), color);
    }

    private static void blob(float az, float el, float size, int rgb, int alpha, float depth) {
        int in = bright(rgb, alpha), out = bright(rgb, alpha > 200 ? 220 : 0);
        float[] mid = dome(az, el, depth);
        float wide = 1f / Math.max(0.3f, MathHelper.cos(el));
        for (int i = 0; i < 20; i++) {
            float a = MathHelper.TAU * i / 20, b = MathHelper.TAU * (i + 1) / 20;
            float[] p1 = dome(az + MathHelper.cos(a) * size * wide, el + MathHelper.sin(a) * size, depth);
            float[] p2 = dome(az + MathHelper.cos(b) * size * wide, el + MathHelper.sin(b) * size, depth);
            v(mid[0], mid[1], mid[2], in);
            v(mid[0], mid[1], mid[2], in);
            v(p1[0], p1[1], p1[2], out);
            v(p2[0], p2[1], p2[2], out);
        }
    }
}
