package com.kromvia.client.module;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kromvia.client.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class HypixelStats extends Module {
	public static final HypixelStats INSTANCE = new HypixelStats();
	private static final String API = "https://api.kromvia.com/v1/hypixel?uuids=";
	private static final int BATCH = 16;
	private static final int MAX_CACHE = 3000;
	private static final long RETRY_MS = 60_000L;
	private static final String NICK = "";
	private static final String[] PRESTIGE = {"§7", "§f", "§6", "§b", "§2", "§3", "§4", "§d", "§9", "§5"};

	private final Map<UUID, String> suffix = new ConcurrentHashMap<>();
	private final Set<UUID> wanted = new LinkedHashSet<>();
	private volatile boolean busy;
	private volatile long pausedUntil;
	private boolean onHypixel;

	private HypixelStats() {
		super("hypixel_stats", "Hypixel Stats", Category.PVP, Corner.TOP_LEFT, true);
		icon(Items.TNT);
	}

	@Override
	public boolean hud() {
		return false;
	}

	@Override
	public void tick(Minecraft mc) {
		String server = Config.currentServer(mc);
		onHypixel = server != null && (server.equals("hypixel.net") || server.endsWith(".hypixel.net") || server.startsWith("hypixel.net:"));
		if (!onHypixel || busy || System.currentTimeMillis() < pausedUntil) return;
		List<UUID> batch = new ArrayList<>();
		synchronized (wanted) {
			for (UUID u : wanted) {
				if (batch.size() >= BATCH) break;
				batch.add(u);
			}
		}
		if (batch.isEmpty()) return;
		busy = true;
		Thread t = new Thread(() -> fetch(batch), "Kromvia Hypixel stats");
		t.setDaemon(true);
		t.start();
	}

	@Override
	public void disable(Minecraft mc) {
		synchronized (wanted) {
			wanted.clear();
		}
	}

	private void fetch(List<UUID> batch) {
		StringBuilder ids = new StringBuilder();
		for (UUID u : batch) {
			if (ids.length() > 0) ids.append(',');
			ids.append(u.toString().replace("-", ""));
		}
		try {
			HttpURLConnection c = (HttpURLConnection) new URL(API + ids).openConnection();
			c.setConnectTimeout(5000);
			c.setReadTimeout(10000);
			c.setRequestProperty("User-Agent", "Kromvia");
			if (c.getResponseCode() != 200) {
				pausedUntil = System.currentTimeMillis() + RETRY_MS;
				return;
			}
			try (InputStream in = c.getInputStream()) {
				JsonObject o = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
				if (suffix.size() > MAX_CACHE) suffix.clear();
				for (UUID u : batch) {
					String key = u.toString().replace("-", "");
					if (!o.has(key)) continue;
					JsonElement e = o.get(key);
					suffix.put(u, e.isJsonObject() ? format(e.getAsJsonObject()) : NICK);
					synchronized (wanted) {
						wanted.remove(u);
					}
				}
			}
		} catch (Exception e) {
			pausedUntil = System.currentTimeMillis() + RETRY_MS;
		} finally {
			busy = false;
		}
	}

	static String format(JsonObject s) {
		int star = s.has("star") ? s.get("star").getAsInt() : 0;
		double fkdr = s.has("fkdr") ? s.get("fkdr").getAsDouble() : 0;
		String starColor = star >= 1000 ? "§e" : PRESTIGE[Math.max(0, star / 100)];
		String fkdrColor = fkdr < 1 ? "§7" : fkdr < 2 ? "§f" : fkdr < 3 ? "§6" : fkdr < 5 ? "§2" : fkdr < 10 ? "§c" : "§5";
		return " §8[" + starColor + star + "✫§8] " + fkdrColor + String.format(java.util.Locale.ROOT, "%.2f", fkdr);
	}

	public static Component decorate(PlayerInfo info, Component name) {
		HypixelStats h = INSTANCE;
		if (!h.enabled || !h.onHypixel || name == null || info == null) return name;
		UUID id = info.getProfile().id();
		if (id == null || id.version() != 4) return name;
		String s = h.suffix.get(id);
		if (s == null) {
			synchronized (h.wanted) {
				h.wanted.add(id);
			}
			return name;
		}
		if (s.isEmpty()) s = " §8[§cnick?§8]";
		return Component.literal("").append(name).append(Component.literal(s));
	}
}
