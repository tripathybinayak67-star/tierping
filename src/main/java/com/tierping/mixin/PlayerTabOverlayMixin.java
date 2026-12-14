package com.tierping.mixin;

import com.tierping.render.NametagFormatter;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void tierping$appendTabInfo(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        Component base = cir.getReturnValue();
        Component decorated = NametagFormatter.decorateTabEntry(info, base);
        if (decorated != base) {
            cir.setReturnValue(decorated);
        }
    }
}
