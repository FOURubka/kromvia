package com.kromvia.client.mixin;

import com.kromvia.client.module.Features;
import com.kromvia.client.ui.Notes;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CreativeModeTabs.class)
public abstract class CreativeTabGuardMixin {
	@Unique
	private static final Set<String> kromvia$reported = new HashSet<>();

	@Redirect(method = "*", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;buildContents(Lnet/minecraft/world/item/CreativeModeTab$ItemDisplayParameters;)V"))
	private static void kromvia$guard(CreativeModeTab tab, CreativeModeTab.ItemDisplayParameters parameters) {
		try {
			tab.buildContents(parameters);
		} catch (RuntimeException | LinkageError e) {
			String mod = Features.culprit(e);
			org.slf4j.LoggerFactory.getLogger("kromvia").error("Creative tab from {} crashed, left it empty", mod, e);
			if (kromvia$reported.add(String.valueOf(mod)))
				Notes.add(new Notes.Note("Creative tab skipped", (mod == null ? "A mod" : mod) + " broke its creative tab, so it is empty. The rest works.", null));
		}
	}
}
