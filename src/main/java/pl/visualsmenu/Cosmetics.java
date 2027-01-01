package pl.visualsmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import static pl.visualsmenu.Gfx.*;

public class Cosmetics extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public Cosmetics(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    private interface Draw {
        void draw(MatrixStack ms, Config.Cosmetic k, int color, int color2);
    }

    @Override
    public void render(MatrixStack ms, VertexConsumerProvider consumers, int light,
                       PlayerEntityRenderState state, float a, float b) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (state.invisible || mc.player == null || mc.world == null) return;
        boolean self = state.id == mc.player.getId();
        Config c = Config.INSTANCE;
        Entity entity = mc.world.getEntityById(state.id);
        float speed = entity == null ? 0 : (float) Math.min(1,
                Math.hypot(entity.getX() - entity.prevX, entity.getZ() - entity.prevZ) * 4);
        float time = (System.currentTimeMillis() % 100000) / 1000f;
        buf = consumers.getBuffer(RenderLayer.getDebugQuads());

        part(ms, true, self, c.hat, (s, k, col, col2) -> hat(s, k, col, col2, time));
        part(ms, true, self, c.glasses, (s, k, col, col2) -> glasses(k.style, col, col2));
        part(ms, false, self, c.cape, (s, k, col, col2) -> cape(k, col, col2, speed, time));
        part(ms, false, self, c.wings, (s, k, col, col2) -> wings(s, k.style, col, col2, time));
    }

    private void part(MatrixStack ms, boolean head, boolean self, Config.Cosmetic k, Draw draw) {
        if (k.style == 0 || (k.who == 0 && !self) || (k.who == 1 && self)) return;
        ms.push();
        (head ? getContextModel().head : getContextModel().body).rotate(ms);
        ms.translate(0, -k.height, 0); // w modelu oś Y idzie w dół
        float pivot = head ? -0.5f : 0.2f;
        if (head && k.style > 0) {
            ms.translate(0, pivot, 0);
            ms.scale(k.size, k.size, k.size);
            ms.translate(0, -pivot, 0);
        } else {
            ms.scale(k.size, k.size, 1);
        }
        m = ms.peek().getPositionMatrix();
        int alpha = (int) (k.alpha * 255) << 24;
        draw.draw(ms, k, alpha | k.color, alpha | k.color2);
        ms.pop();
    }

    private static void hat(MatrixStack ms, Config.Cosmetic k, int c, int c2, float time) {
        if (k.spin) {
            ms.multiply(RotationAxis.POSITIVE_Y.rotation(time * 2));
            m = ms.peek().getPositionMatrix();
        }
        int white = (c & 0xFF000000) | 0xFFFFFF;
        switch (k.style) {
            case 1 -> cone(-0.48f, 0.55f, -0.8f, 0.01f, c);
            case 2 -> {
                int red = (c & 0xFF000000) | 0xD91E2A;
                cone(-0.46f, 0.31f, -0.56f, 0.31f, white);
                cone(-0.56f, 0.28f, -0.8f, 0.14f, red);
                cone(-0.8f, 0.14f, -0.92f, 0.05f, red);
                box(0.02f, -0.98f, -0.06f, 0.14f, -0.86f, 0.06f, white);
            }
            case 3 -> {
                cone(-0.52f, 0.44f, -0.53f, 0.001f, c);
                cone(-0.52f, 0.28f, -0.95f, 0.28f, c);
                cone(-0.95f, 0.28f, -0.951f, 0.001f, c);
                cone(-0.54f, 0.285f, -0.62f, 0.285f, c2);
            }
            case 4 -> {
                cone(-0.5f, 0.3f, -0.6f, 0.31f, c);
                for (int i = 0; i < 8; i++) {
                    float a = MathHelper.TAU * i / 8;
                    float x = MathHelper.cos(a) * 0.31f, z = MathHelper.sin(a) * 0.31f;
                    float x1 = MathHelper.cos(a - 0.3f) * 0.31f, z1 = MathHelper.sin(a - 0.3f) * 0.31f;
                    float x2 = MathHelper.cos(a + 0.3f) * 0.31f, z2 = MathHelper.sin(a + 0.3f) * 0.31f;
                    quad(p(x1, -0.6f, z1), p(x2, -0.6f, z2), p(x, -0.78f, z), p(x, -0.78f, z), c);
                    box(x - 0.025f, -0.81f, z - 0.025f, x + 0.025f, -0.76f, z + 0.025f, c2);
                }
            }
            case 5 -> {
                float y = -0.75f + MathHelper.sin(time * 2) * 0.03f;
                cone(y, 0.34f, y, 0.25f, c);
                cone(y - 0.03f, 0.3f, y + 0.03f, 0.3f, shade(c, 1.2f));
            }
            default -> {
                cone(-0.5f, 0.52f, -0.51f, 0.001f, c);
                cone(-0.5f, 0.3f, -0.85f, 0.16f, c);
                cone(-0.85f, 0.16f, -1.15f, 0.01f, shade(c, 0.85f));
                cone(-0.54f, 0.3f, -0.62f, 0.27f, c2);
            }
        }
    }

    private static void glasses(int style, int c, int c2) {
        float z = -0.3f;
        if (style == 3) { // cyber
            box(-0.27f, -0.28f, z, 0.27f, -0.19f, z + 0.02f, c);
            box(-0.27f, -0.245f, z - 0.01f, 0.27f, -0.225f, z, c2);
        } else {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.115f;
                if (style == 1) {
                    box(x - 0.085f, -0.29f, z, x + 0.085f, -0.18f, z + 0.02f, c);
                } else {
                    for (int i = 0; i < 16; i++) {
                        float a = MathHelper.TAU * i / 16, b = MathHelper.TAU * (i + 1) / 16;
                        quad(p(x + MathHelper.cos(a) * 0.065f, -0.235f + MathHelper.sin(a) * 0.065f, z),
                                p(x + MathHelper.cos(b) * 0.065f, -0.235f + MathHelper.sin(b) * 0.065f, z),
                                p(x + MathHelper.cos(b) * 0.085f, -0.235f + MathHelper.sin(b) * 0.085f, z),
                                p(x + MathHelper.cos(a) * 0.085f, -0.235f + MathHelper.sin(a) * 0.085f, z), c);
                    }
                }
            }
            box(-0.04f, -0.26f, z, 0.04f, -0.24f, z + 0.02f, c2);
        }
        for (int side = -1; side <= 1; side += 2) {
            box(side * 0.27f - 0.008f, -0.26f, z, side * 0.27f + 0.008f, -0.235f, 0.05f, c2);
        }
    }

    private static void cape(Config.Cosmetic k, int c, int c2, float speed, float time) {
        int cols = 10, rows = 16;
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                float u = (i + 0.5f) / cols, v = (j + 0.5f) / rows;
                int color = switch (k.style) {
                    case 2 -> mix(c, c2, v);
                    case 3 -> (c & 0xFF000000) | (MathHelper.hsvToRgb((v + time * 0.3f) % 1f, 0.8f, 1f) & 0xFFFFFF);
                    case 4 -> ((i * 37 + j * 17) % 23 == 0) ? (c | 0xFFFFFF)
                            : mix(shade(c, 0.25f), shade(c2, 0.6f), 0.5f + 0.5f * MathHelper.sin(u * 4 + v * 5 + time));
                    case 5 -> mix((c & 0xFF000000) | 0x1A0500, mix(c, c2, v),
                            v * 1.4f - 0.4f + 0.3f * MathHelper.sin(i * 1.9f + time * 6 - j * 0.7f));
                    case 6 -> Math.abs(u - 0.5f - 0.22f * ((j / 3) % 2 == 0 ? 1 : -1) * ((j % 3) / 3f - 0.3f)) < 0.09f
                            ? mix(c2, c | 0xFFFFFF, 0.5f + 0.5f * MathHelper.sin(time * 9)) : shade(c, 0.35f);
                    default -> c;
                };
                quad(capePoint(i / (float) cols, j / (float) rows, speed, time),
                        capePoint((i + 1) / (float) cols, j / (float) rows, speed, time),
                        capePoint((i + 1) / (float) cols, (j + 1) / (float) rows, speed, time),
                        capePoint(i / (float) cols, (j + 1) / (float) rows, speed, time), color);
            }
        }
    }

    private static float[] capePoint(float u, float v, float speed, float time) {
        float lift = 0.12f + speed * 0.7f;
        float wave = MathHelper.sin(time * (3 + speed * 6) - v * 5) * 0.025f * v;
        return p((u - 0.5f) * (0.5f + v * 0.12f), v * (1.0f - speed * 0.2f), 0.2f + v * lift * 0.6f + wave);
    }

    private static void wings(MatrixStack ms, int style, int c, int c2, float time) {
        float flap = 0.45f + MathHelper.sin(time * (style == 3 ? 5 : 2.5f)) * 0.3f;
        for (int side = -1; side <= 1; side += 2) {
            ms.push();
            ms.translate(side * 0.05f, 0.2f, 0.22f);
            ms.multiply(RotationAxis.POSITIVE_Y.rotation(-side * flap));
            m = ms.peek().getPositionMatrix();
            float s = side;
            if (style == 1) { // pióra
                for (int i = 0; i < 9; i++) {
                    float t = i / 8f;
                    float x = s * (0.05f + t * 0.85f), y = -0.1f - MathHelper.sin(t * 2.6f) * 0.3f;
                    float len = 0.35f + t * 0.35f;
                    quad(p(x, y, 0), p(x + s * 0.13f, y, 0), p(x + s * 0.2f, y + len, 0.001f * i),
                            p(x + s * 0.1f, y + len + 0.05f, 0.001f * i), mix(c, c2, t));
                }
            } else if (style == 2) { // błona
                float[][] tips = {{0.45f, -0.55f}, {1.05f, -0.4f}, {0.85f, 0.05f}, {0.75f, 0.45f}, {0.4f, 0.3f}, {0.05f, 0.45f}};
                for (int i = 0; i + 1 < tips.length; i++) {
                    float[] a = p(s * tips[i][0], tips[i][1], 0), b = p(s * tips[i + 1][0], tips[i + 1][1], 0);
                    quad(p(0, 0, 0), a, b, b, shade(c, 0.5f + i * 0.08f));
                    quad(p(0, 0, 0), a, p(a[0] * 0.97f, a[1] + 0.04f, 0), p(0, 0.03f, 0), c2);
                }
            } else { // motyle
                lobe(s * 0.42f, -0.22f, 0.4f, 0.32f, c, c2);
                lobe(s * 0.3f, 0.25f, 0.27f, 0.24f, c2, c);
            }
            ms.pop();
        }
    }

    private static void lobe(float cx, float cy, float rx, float ry, int in, int out) {
        for (int i = 0; i < 24; i++) {
            float a = MathHelper.TAU * i / 24, b = MathHelper.TAU * (i + 1) / 24;
            float[] o1 = p(cx + MathHelper.cos(a) * rx, cy + MathHelper.sin(a) * ry, 0);
            float[] o2 = p(cx + MathHelper.cos(b) * rx, cy + MathHelper.sin(b) * ry, 0);
            v(cx, cy, 0, in);
            v(cx, cy, 0, in);
            v(o1[0], o1[1], o1[2], out);
            v(o2[0], o2[1], o2[2], out);
        }
    }
}
