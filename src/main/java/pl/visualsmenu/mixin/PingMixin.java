package pl.visualsmenu.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualsmenu.Config;

@Mixin(PlayerEntityRenderer.class)
public class PingMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V", at = @At("TAIL"))
    private void visualsmenu$ping(AbstractClientPlayerEntity player, PlayerEntityRenderState state,
                                  float delta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.INSTANCE.selfTag || player != mc.player || state.displayName == null
                || mc.getNetworkHandler() == null) return;
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
        if (entry == null) return;
        Text name = entry.getDisplayName() != null ? entry.getDisplayName() : state.displayName;
        state.displayName = name.copy().append(Text.literal(" " + entry.getLatency() + " ms"));
    }
}
