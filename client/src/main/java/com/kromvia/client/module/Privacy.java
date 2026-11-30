package com.kromvia.client.module;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Privacy extends Module {
	public static final Privacy INSTANCE = new Privacy();
	public static final String MASK = "Player";
	public static final String HIDDEN = "Hidden";
	private static final Logger PRESENCE = LoggerFactory.getLogger("kromvia-presence");

	private boolean told;
	private String name;
	private Pattern pattern;

	private Privacy() {
		super("streamer_mode", "Streamer Mode", Module.Category.UTILITY, Module.Corner.TOP_LEFT, false);
		icon(Items.ENDER_EYE);
	}

	@Override
	public boolean hud() {
		return false;
	}

	public static boolean on() {
		return INSTANCE.enabled;
	}

	public static void toggle() {
		INSTANCE.enabled = !INSTANCE.enabled;
		if (!INSTANCE.enabled) INSTANCE.disable(Minecraft.getInstance());
		com.kromvia.client.Config.save();
	}

	@Override
	public void tick(Minecraft mc) {
		if (!told) {
			PRESENCE.info("{\"streamer\":true}");
			told = true;
		}
	}

	@Override
	public void disable(Minecraft mc) {
		if (told) PRESENCE.info("{\"streamer\":false}");
		told = false;
	}

	private Pattern own() {
		Minecraft mc = Minecraft.getInstance();
		String n = mc.getUser() == null ? null : mc.getUser().getName();
		if (n == null || n.isEmpty()) return null;
		if (!n.equals(name)) {
			name = n;
			pattern = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(n) + "(?![A-Za-z0-9_])", Pattern.CASE_INSENSITIVE);
		}
		return pattern;
	}

	public static Component mask(Component message) {
		if (!on() || message == null) return message;
		Pattern p = INSTANCE.own();
		if (p == null) return message;
		String text = message.getString();
		Matcher m = p.matcher(text);
		if (!m.find()) return message;
		return Component.literal(m.replaceAll(MASK));
	}

	public static String mask(String text) {
		if (!on() || text == null) return text;
		Pattern p = INSTANCE.own();
		return p == null ? text : p.matcher(text).replaceAll(MASK);
	}

	public static boolean hidesCoords() {
		return on();
	}
}
