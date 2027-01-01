package pl.visualsmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;

public class TargetHud {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    public static void render(DrawContext ctx) {
        Config c = Config.INSTANCE;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.targetHud || mc.options.hudHidden || mc.currentScreen != null
                || !(mc.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof AbstractClientPlayerEntity t) || t.isInvisible()) return;

        int w = 156, h = 62;
        int x = ctx.getScaledWindowWidth() / 2 - w / 2, y = ctx.getScaledWindowHeight() / 2 + 24;
        MenuScreen.rounded(ctx, x, y, w, h, c.rounding, ((int) (c.menuAlpha * 255) << 24) | c.menuColor);
        PlayerSkinDrawer.draw(ctx, t.getSkinTextures(), x + 6, y + 6, 28);
        ctx.drawText(mc.textRenderer, t.getName().getString(), x + 40, y + 7, 0xFFFFFFFF, false);

        float hp = t.getHealth() + t.getAbsorptionAmount();
        String text = "HP " + (int) Math.ceil(hp) + "/" + (int) Math.ceil(t.getMaxHealth());
        ctx.drawText(mc.textRenderer, text, x + 40, y + 18, 0xFFCCCCCC, false);
        float f = Math.min(1, hp / t.getMaxHealth());
        MenuScreen.rounded(ctx, x + 40, y + 29, w - 46, 5, 2, 0x50FFFFFF);
        MenuScreen.rounded(ctx, x + 40, y + 29, Math.max(2, (int) ((w - 46) * f)), 5, 2, 0xFF000000 | c.accentColor);

        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = t.getEquippedStack(SLOTS[i]);
            int sx = x + 10 + i * 23 + (i >= 4 ? 6 : 0);
            MenuScreen.rounded(ctx, sx - 1, y + 40, 18, 18, 4, 0x30FFFFFF);
            ctx.drawItem(stack, sx, y + 41);
            ctx.drawStackOverlay(mc.textRenderer, stack, sx, y + 41);
        }
    }
}
