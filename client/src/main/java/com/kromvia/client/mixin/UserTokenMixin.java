package com.kromvia.client.mixin;

import com.kromvia.client.Accounts;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(User.class)
public abstract class UserTokenMixin {
	@Inject(method = "getAccessToken", at = @At("HEAD"), cancellable = true)
	private void kromvia$freshToken(CallbackInfoReturnable<String> cir) {
		String token = Accounts.token;
		if (token != null) cir.setReturnValue(token);
	}
}
