package pl.visualsmenu.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualsmenu.Emotes;

@Mixin(BipedEntityModel.class)
public class BipedModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
    private void visualsmenu$emote(BipedEntityRenderState state, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (Emotes.active >= 0 && mc.player != null
                && state instanceof PlayerEntityRenderState player && player.id == mc.player.getId()) {
            Emotes.pose((BipedEntityModel<?>) (Object) this);
        }
    }
}
