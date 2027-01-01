package pl.visualsmenu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class VisualsMenuClient implements ClientModInitializer {
    public static KeyBinding openKey, emoteKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.visualsmenu.open",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, "category.visualsmenu"));
        emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.visualsmenu.emote",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.visualsmenu"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
            }
            while (emoteKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new EmoteWheel());
            }
            Emotes.tick(mc);
            Extras.tick(mc);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player) Extras.onAttack(entity);
            return ActionResult.PASS;
        });

        WorldRenderEvents.AFTER_ENTITIES.register(Sky::render);
        WorldRenderEvents.AFTER_ENTITIES.register(HitEffects::render);
        WorldRenderEvents.AFTER_ENTITIES.register(Extras::render);
        HudRenderCallback.EVENT.register((ctx, tick) -> TargetHud.render(ctx));
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new Cosmetics(player));
        });
    }
}
