package pl.visualsmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.util.math.MathHelper;

public class Emotes {
    public static final String[] NAMES = {"Dab", "Griddy", "Take the L"};
    public static int active = -1;
    private static long start;
    private static Perspective before;

    public static void start(int emote) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (active < 0) before = mc.options.getPerspective();
        active = emote;
        start = System.currentTimeMillis();
        mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    public static void tick(MinecraftClient mc) {
        if (active >= 0 && (mc.player == null || mc.player.isDead() || mc.options.jumpKey.isPressed())) {
            active = -1;
            mc.options.setPerspective(before);
        }
    }

    public static void pose(BipedEntityModel<?> model) {
        float t = (System.currentTimeMillis() - start) / 1000f;
        float s = MathHelper.sin(t * 9);
        if (active == 0) { // dab
            float in = Math.min(1, t * 5);
            model.head.pitch = 0.55f * in;
            model.head.yaw = 0.5f * in;
            model.rightArm.pitch = -1.7f * in;
            model.rightArm.yaw = -1.0f * in;
            model.leftArm.pitch = -0.3f * in;
            model.leftArm.roll = -2.1f * in;
        } else if (active == 1) { // griddy
            model.rightLeg.pitch = Math.max(0, s) * -1.1f;
            model.leftLeg.pitch = Math.max(0, -s) * -1.1f;
            if ((int) (t / 1.4f) % 2 == 0) { // ręce jak wahadło
                model.rightArm.pitch = s * 1.3f;
                model.leftArm.pitch = s * 1.3f;
            } else { // „okulary” z dłoni
                model.rightArm.pitch = -2.1f;
                model.rightArm.yaw = -0.5f;
                model.leftArm.pitch = -2.1f;
                model.leftArm.yaw = 0.5f;
            }
        } else if (active == 2) { // take the L
            model.rightArm.pitch = -2.5f;
            model.rightArm.yaw = -0.65f;
            model.leftArm.pitch = 0.2f;
            model.leftArm.roll = -0.5f - Math.abs(s) * 0.3f;
            model.rightLeg.roll = Math.max(0, s) * 0.8f;
            model.leftLeg.roll = -Math.max(0, -s) * 0.8f;
            model.head.roll = s * 0.15f;
        }
    }
}
