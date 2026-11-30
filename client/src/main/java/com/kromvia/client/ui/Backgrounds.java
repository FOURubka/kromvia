package com.kromvia.client.ui;

import com.kromvia.client.compat.Gfx;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public final class Backgrounds {
	private static final long SHOW_MS = 30_000;
	private static final long FADE_MS = 4_000;
	private static int cur = -1, nxt = -1;
	private static float mix;

	private record Image(Identifier id, int w, int h) {}

	private static List<String> names;
	private static File own;
	private static final Map<Integer, Image> loaded = new HashMap<>();
	private record Decoded(NativeImage image) {}
	private static final Map<Integer, java.util.concurrent.Future<Decoded>> pending = new HashMap<>();
	private static final java.util.concurrent.ExecutorService DECODER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "kromvia-backgrounds");
		t.setDaemon(true);
		return t;
	});

	private Backgrounds() {}

	private static List<String> names() {
		if (names != null) return names;
		names = new ArrayList<>();
		File dir = new File(Minecraft.getInstance().gameDirectory, "kromvia/menu");
		String[] files = dir.list((d, n) -> n.toLowerCase().endsWith(".png"));
		if (files != null && files.length > 0) {
			Arrays.sort(files);
			names.addAll(Arrays.asList(files));
			own = dir;
			return names;
		}
		String shared = System.getProperty("kromvia.backgrounds");
		File sharedDir = shared == null ? null : new File(shared);
		String[] bundled = sharedDir == null ? null : sharedDir.list((d, n) -> n.toLowerCase().endsWith(".png"));
		if (bundled != null && bundled.length > 0) {
			Arrays.sort(bundled);
			names.addAll(Arrays.asList(bundled));
			own = sharedDir;
			return names;
		}
		try (InputStream idx = Backgrounds.class.getResourceAsStream("/kromvia/backgrounds/index.txt")) {
			if (idx == null) return names;
			BufferedReader r = new BufferedReader(new InputStreamReader(idx, StandardCharsets.UTF_8));
			String line;
			while ((line = r.readLine()) != null) {
				if (!line.isBlank()) names.add(line.trim());
			}
		} catch (IOException ignored) {
		}
		return names;
	}

	private static Image get(int i) {
		Image img = loaded.get(i);
		if (img != null || loaded.containsKey(i)) return img;
		java.util.concurrent.Future<Decoded> f = pending.get(i);
		if (f == null) {
			pending.put(i, DECODER.submit(() -> decode(i)));
			return null;
		}
		if (!f.isDone()) return null;
		pending.remove(i);
		Decoded d;
		try {
			d = f.get();
		} catch (Exception e) {
			d = null;
		}
		if (d != null) {
			Identifier id = Identifier.fromNamespaceAndPath("kromvia", "background/" + i);
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, d.image()));
			img = new Image(id, d.image().getWidth(), d.image().getHeight());
		}
		loaded.put(i, img);
		return img;
	}

	private static Decoded decode(int i) {
		try (InputStream in = open(i)) {
			if (in == null) return null;
			return new Decoded(NativeImage.read(in));
		} catch (IOException e) {
			return null;
		}
	}

	private static InputStream open(int i) throws IOException {
		return own != null ? new FileInputStream(new File(own, names.get(i))) : Backgrounds.class.getResourceAsStream("/kromvia/backgrounds/" + names.get(i));
	}

	private static void keepOnly(int a, int b) {
		loaded.entrySet().removeIf(e -> {
			if (e.getKey() == a || e.getKey() == b) return false;
			if (e.getValue() != null) Minecraft.getInstance().getTextureManager().release(e.getValue().id);
			return true;
		});
	}

	public static boolean render(Gfx g) {
		if (com.kromvia.client.compat.Reload.active()) {
			if (!loaded.isEmpty()) keepOnly(-1, -1);
			return false;
		}
		List<String> all = names();
		if (all.isEmpty()) return false;
		long now = System.currentTimeMillis();
		int i = (int) (now / SHOW_MS % all.size());
		int next = (i + 1) % all.size();
		keepOnly(i, next);
		Image cur0 = get(i);
		get(next);
		if (cur0 == null) return false;
		cur = i;
		nxt = next;
		draw(g, cur0, 1);
		long into = now % SHOW_MS;
		mix = 0;
		if (into > SHOW_MS - FADE_MS && all.size() > 1) {
			Image n = get(next);
			float t = (into - (SHOW_MS - FADE_MS)) / (float) FADE_MS;
			if (n != null) {
				mix = t * t * t * (t * (t * 6 - 15) + 10);
				draw(g, n, mix);
			}
		}
		g.nextStratum();
		Meteors.draw(g);
		return true;
	}

	private static void draw(Gfx g, Image img, float alpha) {
		int sw = g.guiWidth(), sh = g.guiHeight();
		float scale = Math.max(sw / (float) img.w, sh / (float) img.h);
		int rw = Math.round(sw / scale), rh = Math.round(sh / scale);
		int u = (img.w - rw) / 2, v = (img.h - rh) / 2;
		g.blit(img.id, 0, 0, u, v, sw, sh, rw, rh, img.w, img.h, ARGB.white(alpha));
	}
}
