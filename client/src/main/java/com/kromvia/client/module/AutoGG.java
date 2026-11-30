package com.kromvia.client.module;

import java.util.regex.Pattern;

import com.kromvia.client.ChatSend;
import com.kromvia.client.module.setting.SliderSetting;
import com.kromvia.client.module.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class AutoGG extends Module {
	public static final AutoGG INSTANCE = new AutoGG();
	private static final Pattern END = Pattern.compile(
			"(1st Killer|Winner(s)?:|WINNER!|VICTORY!|Reward Summary|won the game|wins the game|You won|You win!|GAME OVER|Game Over!|has won|Match Complete|Your team won)",
			Pattern.CASE_INSENSITIVE);
	private static final long COOLDOWN_MS = 15_000;

	public final TextSetting text = add(new TextSetting("text", "Message", "gg", 64));
	public final SliderSetting delay = add(new SliderSetting("delay", "Delay", 1, 0, 5, 0.5F, " s"));

	private long sentAt;
	private long dueAt;

	private AutoGG() {
		super("auto_gg", "Auto GG", Module.Category.PVP, Module.Corner.TOP_LEFT, false);
		icon(Items.CAKE);
	}

	@Override
	public boolean hud() {
		return false;
	}

	public static void seen(Component message) {
		AutoGG m = INSTANCE;
		if (!m.enabled || message == null || m.dueAt != 0) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.getSingleplayerServer() != null) return;
		long now = System.currentTimeMillis();
		if (now - m.sentAt < COOLDOWN_MS) return;
		if (!END.matcher(message.getString()).find()) return;
		m.dueAt = now + (long) (m.delay.get() * 1000);
	}

	@Override
	public void tick(Minecraft mc) {
		if (dueAt == 0 || System.currentTimeMillis() < dueAt) return;
		dueAt = 0;
		String t = text.get().trim();
		if (t.isEmpty()) return;
		sentAt = System.currentTimeMillis();
		ChatSend.send(t);
	}
}
