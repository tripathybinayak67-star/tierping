package com.tierping.mixin;

import com.tierping.render.NametagFormatter;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
    private void tierping$appendTierAndPing(T entity, CallbackInfoReturnable<Component> cir) {
        if (entity instanceof Player player) {
            Component base = cir.getReturnValue();
            Component decorated = NametagFormatter.decoratePlayerNametag(player, base);
            if (decorated != base) {
                cir.setReturnValue(decorated);
            }
        }
    }
}
