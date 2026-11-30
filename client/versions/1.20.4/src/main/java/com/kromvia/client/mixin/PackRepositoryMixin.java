package com.kromvia.client.mixin;

import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {
	private static Path kromvia$root;

	@Inject(method = "openAllSelected", at = @At("RETURN"), cancellable = true)
	private void kromvia$ownPack(CallbackInfoReturnable<List<PackResources>> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || (Object) this != mc.getResourcePackRepository()) return;
		Path root = kromvia$root();
		if (root == null) return;
		List<PackResources> packs = new ArrayList<>(cir.getReturnValue());
		packs.add(Math.min(1, packs.size()), new PathPackResources("kromvia", root, true));
		cir.setReturnValue(Collections.unmodifiableList(packs));
	}

	private static Path kromvia$root() {
		if (kromvia$root != null) return kromvia$root;
		try {
			Path src = Paths.get(com.kromvia.client.KromviaClient.class.getProtectionDomain().getCodeSource().getLocation().toURI());
			if (Files.isDirectory(src)) return kromvia$root = src;
			if (!Files.isRegularFile(src)) return null;
			URI uri = URI.create("jar:" + src.toUri());
			FileSystem fs;
			try {
				fs = FileSystems.getFileSystem(uri);
			} catch (Exception e) {
				fs = FileSystems.newFileSystem(uri, Collections.<String, Object>emptyMap());
			}
			Path root = fs.getPath("/");
			if (!Files.isDirectory(root.resolve("assets"))) return null;
			return kromvia$root = root;
		} catch (Exception e) {
			return null;
		}
	}
}
