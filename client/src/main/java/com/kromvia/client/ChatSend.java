package com.kromvia.client;

import net.minecraft.client.Minecraft;

public final class ChatSend {
	private ChatSend() {}

	public static void send(String text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.getConnection() != null) mc.getConnection().sendChat(text);
	}
}
