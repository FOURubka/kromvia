package com.kromvia.client.mixin;

import com.kromvia.client.module.Extras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
	private void kromvia$ping(GuiGraphicsExtractor g, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
		if (!Extras.TAB_PING.enabled) return;
		ci.cancel();
		int ms = info.getLatency();
		if (ms < 0) return;
		String s = String.valueOf(Math.min(ms, 9999));
		var font = Minecraft.getInstance().font;
		g.pose().pushMatrix();
		g.pose().translate(x + width - 1, y + 1.5F);
		g.pose().scale(0.75F, 0.75F);
		g.text(font, s, -font.width(s), 0, Extras.TAB_PING.color(ms), true);
		g.pose().popMatrix();
	}

	@org.spongepowered.asm.mixin.injection.Inject(method = "getNameForDisplay", at = @org.spongepowered.asm.mixin.injection.At("RETURN"), cancellable = true)
	private void kromvia$streamer(net.minecraft.client.multiplayer.PlayerInfo info, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.network.chat.Component> cir) {
		if (com.kromvia.client.module.Privacy.on()) cir.setReturnValue(com.kromvia.client.module.Privacy.mask(cir.getReturnValue()));
		cir.setReturnValue(com.kromvia.client.module.HypixelStats.decorate(info, cir.getReturnValue()));
	}
}
