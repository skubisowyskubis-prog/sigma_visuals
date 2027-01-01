package pl.visualsmenu;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static pl.visualsmenu.Gfx.*;

/** Piorun po zabiciu, gwiazdki przy krytach i cząsteczki. */
public class Extras {
    private record Star(Vec3d pos, Vec3d vel, long start) {}

    private static final List<Star> STARS = new ArrayList<>();
    private static final Random RND = new Random();
    private static LivingEntity lastHit;
    private static long lastHitTime;

    public static void onAttack(Entity entity) {
        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        if (!(entity instanceof LivingEntity target) || me == null) return;
        lastHit = target;
        lastHitTime = System.currentTimeMillis();

        boolean crit = me.getAttackCooldownProgress(0.5f) > 0.9f && me.fallDistance > 0 && !me.isOnGround()
                && !me.isClimbing() && !me.isTouchingWater() && !me.hasStatusEffect(StatusEffects.BLINDNESS)
                && !me.hasVehicle() && !me.isSprinting();
        if (!crit || !Config.INSTANCE.critStars) return;
        Vec3d mid = target.getPos().add(0, target.getHeight() * 0.65, 0);
        for (int i = 0; i < (int) Config.INSTANCE.starCount; i++) {
            Vec3d vel = new Vec3d(RND.nextGaussian(), RND.nextDouble() * 1.6, RND.nextGaussian()).multiply(0.8);
            STARS.add(new Star(mid, vel, lastHitTime));
        }
    }

    public static void tick(MinecraftClient mc) {
        if (lastHit == null || mc.world == null) return;
        if (System.currentTimeMillis() - lastHitTime > 4000) {
            lastHit = null;
        } else if (lastHit.isDead()) {
            if (Config.INSTANCE.lightning) {
                LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
                bolt.setPosition(lastHit.getX(), lastHit.getY(), lastHit.getZ());
                bolt.setCosmetic(true); // tylko wygląd i dźwięk
                mc.world.addEntity(bolt);
            }
            lastHit = null;
        }
    }

    public static void render(WorldRenderContext ctx) {
        Config c = Config.INSTANCE;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (ctx.matrixStack() == null || ctx.consumers() == null || mc.player == null) return;
        long now = System.currentTimeMillis();
        STARS.removeIf(s -> now - s.start > 900);
        if (STARS.isEmpty() && !c.particles) return;

        m = ctx.matrixStack().peek().getPositionMatrix();
        buf = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        Vec3d cam = ctx.camera().getPos();
        Quaternionf q = ctx.camera().getRotation();
        Vector3f right = new Vector3f(1, 0, 0).rotate(q), up = new Vector3f(0, 1, 0).rotate(q);

        for (Star s : STARS) {
            float t = (now - s.start) / 900f;
            Vec3d pos = s.pos.add(s.vel.multiply(t)).add(0, -1.2 * t * t, 0).subtract(cam);
            sparkle(pos, right, up, 0.13f * c.starSize * (1 - t * 0.5f),
                    ((int) (255 * (1 - t)) << 24) | c.starColor);
        }
        if (c.particles) {
            float time = (now % 1_000_000) / 1000f;
            Vec3d base = mc.player.getPos();
            Random r = new Random(7);
            for (int i = 0; i < 60; i++) {
                double x = r.nextDouble() * 24 - 12, z = r.nextDouble() * 24 - 12;
                double y = (r.nextDouble() * 6 + time * 0.2) % 6;
                // siatka powtarzana wokół gracza, żeby cząsteczki nie „szły” razem z nim
                x += Math.floor((base.x - x) / 24 + 0.5) * 24;
                z += Math.floor((base.z - z) / 24 + 0.5) * 24;
                Vec3d pos = new Vec3d(x + MathHelper.sin(time + i) * 0.3, base.y + y - 1, z).subtract(cam);
                sparkle(pos, right, up, 0.05f + 0.03f * MathHelper.sin(time * 3 + i), 0xC0000000 | c.particleColor);
            }
        }
    }

    /** Czteroramienna gwiazdka zwrócona do kamery. */
    private static void sparkle(Vec3d p, Vector3f right, Vector3f up, float size, int color) {
        for (int i = 0; i < 4; i++) {
            float a = MathHelper.HALF_PI * i;
            point(p, right, up, 0, 0, color);
            point(p, right, up, MathHelper.cos(a - 0.78f) * size * 0.3f, MathHelper.sin(a - 0.78f) * size * 0.3f, color);
            point(p, right, up, MathHelper.cos(a) * size, MathHelper.sin(a) * size, color);
            point(p, right, up, MathHelper.cos(a + 0.78f) * size * 0.3f, MathHelper.sin(a + 0.78f) * size * 0.3f, color);
        }
    }

    private static void point(Vec3d p, Vector3f right, Vector3f up, float x, float y, int color) {
        v((float) p.x + right.x * x + up.x * y, (float) p.y + right.y * x + up.y * y,
                (float) p.z + right.z * x + up.z * y, color);
    }
}
