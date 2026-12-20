package com.kromvia.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class QuickJoinMixin {
	@Shadow
	private Overlay overlay;
	@Unique
	private GameConfig.ServerData kromvia$join;

	@Redirect(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/main/GameConfig$ServerData;hostname:Ljava/lang/String;"))
	private String kromvia$deferJoin(GameConfig.ServerData server) {
		if (server.hostname != null) kromvia$join = server;
		return null;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void kromvia$join(CallbackInfo ci) {
		if (kromvia$join == null || overlay != null) return;
		GameConfig.ServerData server = kromvia$join;
		kromvia$join = null;
		ConnectScreen.startConnecting(new TitleScreen(), (Minecraft) (Object) this, new ServerAddress(server.hostname, server.port), null);
	}
}
