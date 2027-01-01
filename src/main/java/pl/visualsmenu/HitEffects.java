package pl.visualsmenu;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class HitEffects {
    private static final float TAU = MathHelper.TAU;

    private static VertexConsumer buf;
    private static Matrix4f m;
    private static float cx, cy, cz;

    /** Kolor w zależności od miejsca na kształcie (0..1) i czasu. */
    public static int colorAt(float frac) {
        Config c = Config.INSTANCE;
        float time = (System.currentTimeMillis() % 3000) / 3000f;
        float f = (frac + time) % 1f;
        if (c.colorMode == 1) return MathHelper.hsvToRgb(f, 0.8f, 1.0f) & 0xFFFFFF;
        if (c.colorMode == 2) {
            float t = 1 - Math.abs(2 * f - 1); // płynnie tam i z powrotem
            int out = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int a = (c.effectColor >> shift) & 255, b = (c.secondColor >> shift) & 255;
                out |= (int) (a + (b - a) * t) << shift;
            }
            return out;
        }
        return c.effectColor;
    }

    public static void render(WorldRenderContext ctx) {
        Config c = Config.INSTANCE;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.enabled || ctx.matrixStack() == null || ctx.consumers() == null) return;

        // crosshairTarget wskazuje encję tylko wtedy, gdy jest w zasięgu ciosu i nie zasłania jej blok
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !target.isAlive() || target.isInvisible()) return;
        if (c.onlyPlayers && !(target instanceof PlayerEntity)) return;

        long period = Math.max(200, (long) (c.duration * 2000));
        float spin = (System.currentTimeMillis() % period) / (float) period * TAU;

        float tickDelta = ctx.tickCounter().getTickDelta(false);
        Vec3d pos = target.getLerpedPos(tickDelta).subtract(ctx.camera().getPos());
        cx = (float) pos.x;
        cy = (float) pos.y + target.getHeight() * 0.48f; // wysokość brzucha
        cz = (float) pos.z;
        m = ctx.matrixStack().peek().getPositionMatrix();
        buf = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());

        // kierunek od celu do kamery: przód orbity opada zawsze w Twoją stronę
        float face = (float) MathHelper.atan2(-cz, -cx);
        float k = (float) Math.tan(Math.toRadians(c.tilt));
        float r = (target.getWidth() * 0.75f + 0.1f) * c.size;
        float th = c.thickness;
        float h = target.getHeight();

        switch (c.shape) {
            case 1 -> polygon(r * 1.7f, 3, spin, face, k, th);
            case 2 -> polygon(r * 1.35f, 4, spin, face, k, th);
            case 3 -> star(r, spin, face, k, th);
            case 4 -> stripes(r, h, spin, th);
            case 5 -> polygon(r * 1.15f, 6, spin, face, k, th);
            case 6 -> { // przerywane
                for (int i = 0; i < 12; i++) {
                    float a = spin + TAU * i / 12;
                    arc(r, a, a + 0.15f, face, k, 0, th, i / 12f, false);
                    arc(r, a + 0.15f, a + 0.3f, face, k, 0, th, i / 12f, false);
                }
            }
            case 7 -> { // podwójne, skrzyżowane
                polygon(r, 48, spin, face, k, th);
                polygon(r, 48, -spin, face, -k, th);
            }
            case 8 -> spiral(r, h, spin, th);
            case 9 -> { // komety
                for (int i = 0; i < 3; i++) {
                    float a = spin * 2 + TAU * i / 3;
                    arc(r, a - 1.6f, a, face, k, 0, th * 1.5f, i / 3f, true);
                }
            }
            case 10 -> { // atom: trzy orbity
                for (int i = 0; i < 3; i++) {
                    float dir = spin * 0.5f + TAU * i / 3;
                    for (int j = 0; j < 48; j++) {
                        arc(r, TAU * j / 48, TAU * (j + 1) / 48, dir, 0.8f, 0, th * 0.6f, i / 3f, false);
                    }
                }
            }
            case 11 -> { // łuki na brzuchu
                front(target.getWidth());
                for (int i = 0; i < 3; i++) curve(0.27f * c.size, spin + TAU * i / 3, 1.6f, th * 0.7f);
            }
            case 12 -> band(r, h, spin, 0.16f);
            case 13 -> { // celownik
                front(target.getWidth());
                for (int i = 0; i < 4; i++) {
                    float a = spin * 0.5f + TAU * i / 4;
                    curve(0.3f * c.size, a - 0.3f, 0.6f, th * 0.8f);
                }
            }
            case 14 -> { // zaokrąglony kwadrat z przerwami
                front(target.getWidth());
                for (int i = 0; i < 4; i++) squircle(0.24f * c.size, spin * 0.5f, i * TAU / 4 + 0.15f, TAU / 4 - 0.3f, th * 0.7f);
            }
            case 15 -> { front(target.getWidth()); skull(0.04f * c.size); }
            case 16 -> { // gruby pochylony pierścień
                arc(r, spin, spin + 2.6f, face, 0.45f, 0, th * 2.6f, 0f, true);
                arc(r, spin + TAU / 2, spin + TAU / 2 + 2.6f, face, 0.45f, 0, th * 2.6f, 0.5f, true);
            }
            default -> polygon(r, 48, spin, face, k, th);
        }
    }

    private static org.joml.Vector3f right, up;

    /** Przesuwa środek przed ciało i ustawia płaszczyznę zwróconą do kamery. */
    private static void front(float width) {
        float len = Math.max(0.01f, MathHelper.sqrt(cx * cx + cy * cy + cz * cz));
        float pull = (width * 0.75f) / len;
        cx -= cx * pull;
        cy -= cy * pull;
        cz -= cz * pull;
        org.joml.Quaternionf q = MinecraftClient.getInstance().gameRenderer.getCamera().getRotation();
        right = new org.joml.Vector3f(1, 0, 0).rotate(q);
        up = new org.joml.Vector3f(0, 1, 0).rotate(q);
    }

    private static void flat(float x, float y, int color) {
        vertex(cx + right.x * x + up.x * y, cy + right.y * x + up.y * y, cz + right.z * x + up.z * y, color);
    }

    private static void stroke(float a, float ra, float b, float rb, float th, int color) {
        flat(MathHelper.cos(a) * ra, MathHelper.sin(a) * ra, color);
        flat(MathHelper.cos(b) * rb, MathHelper.sin(b) * rb, color);
        flat(MathHelper.cos(b) * (rb + th), MathHelper.sin(b) * (rb + th), color);
        flat(MathHelper.cos(a) * (ra + th), MathHelper.sin(a) * (ra + th), color);
    }

    private static void curve(float r, float from, float len, float th) {
        for (int i = 0; i < 10; i++) {
            float a = from + len * i / 10, b = from + len * (i + 1) / 10;
            stroke(a, r, b, r, th * MathHelper.sin((i + 0.5f) / 10 * MathHelper.PI) + 0.008f, 0xE6000000 | colorAt(i / 10f));
        }
    }

    private static void squircle(float r, float rot, float from, float len, float th) {
        for (int i = 0; i < 12; i++) {
            float a = from + len * i / 12, b = from + len * (i + 1) / 12;
            stroke(a + rot, sq(r, a), b + rot, sq(r, b), th, 0xE6000000 | colorAt(i / 12f));
        }
    }

    private static float sq(float r, float a) {
        double c = Math.cos(a), s = Math.sin(a);
        return (float) (r / Math.pow(c * c * c * c + s * s * s * s, 0.25));
    }

    private static final String[] SKULL = {
            "X.XXXXX.X", "XXXXXXXXX", "..X.X.X..", "..XXXXX..", "...XXX...", "XX.X.X.XX", "X.......X"};

    private static void skull(float px) {
        for (int row = 0; row < SKULL.length; row++) {
            for (int col = 0; col < 9; col++) {
                if (SKULL[row].charAt(col) != 'X') continue;
                float x = (col - 4.5f) * px, y = (3.5f - row) * px;
                int color = 0xE6000000 | colorAt(col / 9f);
                flat(x, y, color);
                flat(x + px, y, color);
                flat(x + px, y - px, color);
                flat(x, y - px, color);
            }
        }
    }

    /** Półprzezroczysta opaska jeżdżąca w górę i w dół. */
    private static void band(float r, float h, float spin, float half) {
        float y = cy + MathHelper.sin(spin) * h * 0.3f;
        for (int i = 0; i < 40; i++) {
            float a = TAU * i / 40, b = TAU * (i + 1) / 40;
            float ax = cx + MathHelper.cos(a) * r, az = cz + MathHelper.sin(a) * r;
            float bx = cx + MathHelper.cos(b) * r, bz = cz + MathHelper.sin(b) * r;
            int color = 0x70000000 | colorAt(i / 40f);
            vertex(ax, y - half, az, color);
            vertex(bx, y - half, bz, color);
            vertex(bx, y + half, bz, color);
            vertex(ax, y + half, az, color);
        }
    }

    /** Punkt na pochylonej orbicie. */
    private static float[] point(float a, float r, float dir, float k, float lift) {
        float x = MathHelper.cos(a) * r, z = MathHelper.sin(a) * r;
        float y = lift - k * (x * MathHelper.cos(dir) + z * MathHelper.sin(dir));
        return new float[]{cx + x, cy + y, cz + z};
    }

    private static void polygon(float r, int sides, float rot, float dir, float k, float th) {
        for (int i = 0; i < sides; i++) {
            float a = rot + TAU * i / sides, n = rot + TAU * (i + 1) / sides;
            line(point(a, r, dir, k, 0), point(n, r, dir, k, 0), th, colorAt((float) i / sides), 230);
        }
    }

    private static void star(float r, float rot, float dir, float k, float th) {
        for (int i = 0; i < 10; i++) {
            float ra = i % 2 == 0 ? r * 1.7f : r * 1.1f;
            float rn = i % 2 == 0 ? r * 1.1f : r * 1.7f;
            line(point(rot + TAU * i / 10, ra, dir, k, 0), point(rot + TAU * (i + 1) / 10, rn, dir, k, 0),
                    th, colorAt(i / 10f), 230);
        }
    }

    /** Łuk; z ogonem, który zanika, jeśli fade = true. */
    private static void arc(float r, float from, float to, float dir, float k, float lift,
                            float th, float frac, boolean fade) {
        int parts = fade ? 16 : 1;
        for (int i = 0; i < parts; i++) {
            float a = from + (to - from) * i / parts, n = from + (to - from) * (i + 1) / parts;
            int alpha = fade ? 230 * (i + 1) / parts : 230;
            float width = fade ? th * (0.3f + 0.7f * (i + 1) / parts) : th;
            line(point(a, r, dir, k, lift), point(n, r, dir, k, lift), width, colorAt(frac), alpha);
        }
    }

    private static void stripes(float r, float h, float spin, float th) {
        for (int s = 0; s < 6; s++) {
            float a = spin * (s % 2 == 0 ? 1.5f : -1.5f) + s * TAU / 6;
            arc(r, a, a + 1.0f, 0, 0, (s / 5f - 0.5f) * h * 0.8f, th * 0.8f, s / 6f, true);
        }
    }

    private static void spiral(float r, float h, float spin, float th) {
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < 64; i++) {
                float f = i / 64f, g = (i + 1) / 64f;
                float offset = spin + s * MathHelper.PI;
                line(point(offset + f * TAU * 2, r, 0, 0, (f - 0.5f) * h),
                        point(offset + g * TAU * 2, r, 0, 0, (g - 0.5f) * h),
                        th * 0.7f, colorAt(f), (int) (230 * MathHelper.sin(f * MathHelper.PI)));
            }
        }
    }

    /** Odcinek widoczny z boku i z góry, z delikatną poświatą. */
    private static void line(float[] a, float[] b, float th, int rgb, int alpha) {
        int solid = (alpha << 24) | rgb;
        int glow = ((alpha / 5) << 24) | rgb;
        vertical(a, b, th * 0.5f, solid);
        vertical(a, b, th * 1.6f, glow);

        float ax = a[0] - cx, az = a[2] - cz, bx = b[0] - cx, bz = b[2] - cz;
        float sa = th / Math.max(0.01f, MathHelper.sqrt(ax * ax + az * az));
        float sb = th / Math.max(0.01f, MathHelper.sqrt(bx * bx + bz * bz));
        vertex(a[0], a[1], a[2], solid);
        vertex(b[0], b[1], b[2], solid);
        vertex(b[0] + bx * sb, b[1], b[2] + bz * sb, solid);
        vertex(a[0] + ax * sa, a[1], a[2] + az * sa, solid);
    }

    private static void vertical(float[] a, float[] b, float half, int color) {
        vertex(a[0], a[1] - half, a[2], color);
        vertex(b[0], b[1] - half, b[2], color);
        vertex(b[0], b[1] + half, b[2], color);
        vertex(a[0], a[1] + half, a[2], color);
    }

    private static void vertex(float x, float y, float z, int color) {
        buf.vertex(m, x, y, z).color(color);
    }
}
