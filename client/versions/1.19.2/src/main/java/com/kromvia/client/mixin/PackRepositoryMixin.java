package com.kromvia.client.mixin;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.FolderPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {
	private static File kromvia$source;

	@Inject(method = "openAllSelected", at = @At("RETURN"), cancellable = true)
	private void kromvia$ownPack(CallbackInfoReturnable<List<PackResources>> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || (Object) this != mc.getResourcePackRepository()) return;
		File src = kromvia$source();
		if (src == null) return;
		List<PackResources> packs = new ArrayList<>(cir.getReturnValue());
		packs.add(Math.min(1, packs.size()), src.isDirectory() ? new FolderPackResources(src) : new FilePackResources(src));
		cir.setReturnValue(Collections.unmodifiableList(packs));
	}

	private static File kromvia$source() {
		if (kromvia$source != null) return kromvia$source;
		try {
			File f = new File(com.kromvia.client.KromviaClient.class.getProtectionDomain().getCodeSource().getLocation().toURI());
			if (!f.exists()) return null;
			return kromvia$source = f;
		} catch (Exception e) {
			return null;
		}
	}
}
