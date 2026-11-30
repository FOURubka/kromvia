package com.kromvia.client.ui;

import com.kromvia.client.compat.Gfx;
import java.io.IOException;
import java.io.InputStream;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public final class UiStyle {
	public static final int BG = 0xFF0C0A10;
	public static final int PANEL = 0xF816131C;
	public static final int CARD = 0xFF201C27;
	public static final int LINE = 0xFF3A3445;
	public static final int TOP = 0xFFDCC8FF;
	public static final int FRONT = 0xFFCFB5FF;
	public static final int SIDE = 0xFF4A2D86;
	public static final int TEXT = 0xFFEDE6F3;
	public static final int MUTED = 0xFFC4BCCF;

	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("kromvia", "logo");
	private static boolean logoReady;

	private UiStyle() {}

	public static final int GLASS = 0xFF2A2533, GLASS_RIM = 0x00FFFFFF, GLASS_HOT = 0x14FFFFFF, INK = 0xFF2B0F5C;

	public static void button(Gfx g, int x, int y, int w, int h, boolean active, boolean lit) {
		button(g, x, y, w, h, h / 2F, active, lit);
	}

	public static void button(Gfx g, float x, float y, float w, float h, float r, boolean active, boolean lit) {
		int face = lit ? FRONT : active ? GLASS : 0xFF1D1A23;
		round(g, x, y, x + w, y + h, r, face);
	}

	public static void glass(Gfx g, float x, float y, float w, float h, float r, int face, int rim) {
		glass(g, x, y, w, h, r, face, rim, 1);
	}

	public static void glass(Gfx g, float x, float y, float w, float h, float r, int face, int rim, float alpha) {
		int solid = Math.max(face >>> 24, 0xE6) << 24 | face & 0xFFFFFF;
		round(g, x, y, x + w, y + h, r, fade(solid, alpha));
	}

	public static void plain(Gfx g, float x, float y, float w, float h, float r, int face, int rim, float alpha) {
		if (alpha <= 0.004F) return;
		if ((rim >>> 24) < 0x80) {
			round(g, x, y, x + w, y + h, r, fade(face, alpha));
			return;
		}
		round(g, x, y, x + w, y + h, r, fade(rim, alpha));
		int a = face >>> 24;
		int solid = 0xFF000000 | ARGB.srgbLerp(a / 255F, PANEL, face) & 0xFFFFFF;
		round(g, x + 1.5F, y + 1.5F, x + w - 1.5F, y + h - 1.5F, Math.max(0, r - 1.5F), fade(solid, alpha));
	}

	public static void panel(Gfx g, int x, int y, int w, int h) {
		round(g, x, y, x + w, y + h, 24, PANEL);
	}

	public static float spring(float t) {
		t = Mth.clamp(t, 0, 1);
		return 1 - (float) (Math.exp(-6 * t) * Math.cos(9 * t));
	}

	private static float scale() {
		return (float) (double) Minecraft.getInstance().getWindow().getGuiScale();
	}

	private static final Identifier CORNERS = Identifier.fromNamespaceAndPath("kromvia", "textures/gui/corners.png");
	private static final int CORNER_MAX = 64;

	public static void round(Gfx g, float x1, float y1, float x2, float y2, float r, int color) {
		if ((color >>> 24) == 0) return;
		float s = scale();
		int X1 = Math.round(x1 * s), Y1 = Math.round(y1 * s), X2 = Math.round(x2 * s), Y2 = Math.round(y2 * s);
		if (X2 <= X1 || Y2 <= Y1) return;
		float R = Math.max(0, Math.min(r * s, Math.min(X2 - X1, Y2 - Y1) / 2F));
		g.pose().pushMatrix();
		g.pose().scale(1 / s, 1 / s);
		int c = Math.round(R);
		if (c <= CORNER_MAX) corners(g, X1, Y1, X2, Y2, c, color);
		else rows(g, X1, Y1, X2, Y2, R, color);
		g.pose().popMatrix();
	}

	private static void corners(Gfx g, int X1, int Y1, int X2, int Y2, int c, int color) {
		if (c == 0) {
			g.fill(X1, Y1, X2, Y2, color);
			return;
		}
		if (Y2 - c > Y1 + c) g.fill(X1, Y1 + c, X2, Y2 - c, color);
		if (X2 - c > X1 + c) {
			g.fill(X1 + c, Y1, X2 - c, Y1 + c, color);
			g.fill(X1 + c, Y2 - c, X2 - c, Y2, color);
		}
		int u = c * (c - 1) / 2, w = CORNER_MAX * (CORNER_MAX + 1) / 2, h = CORNER_MAX * 4;
		g.blit(CORNERS, X1, Y1, u, 0, c, c, c, c, w, h, color);
		g.blit(CORNERS, X2 - c, Y1, u, CORNER_MAX, c, c, c, c, w, h, color);
		g.blit(CORNERS, X1, Y2 - c, u, CORNER_MAX * 2, c, c, c, c, w, h, color);
		g.blit(CORNERS, X2 - c, Y2 - c, u, CORNER_MAX * 3, c, c, c, c, w, h, color);
	}

	private static void rows(Gfx g, int X1, int Y1, int X2, int Y2, float R, int color) {
		int alpha = color >>> 24, rgb = color & 0xFFFFFF;
		int top = Y1 + (int) Math.ceil(R), bottom = Y2 - (int) Math.ceil(R);
		if (bottom > top) g.fill(X1, top, X2, bottom, color);
		else top = bottom = (Y1 + Y2) / 2;
		for (int y = Y1; y < top; y++) row(g, X1, X2, y, Y1 + R - (y + 0.5F), R, alpha, rgb, color);
		for (int y = bottom; y < Y2; y++) row(g, X1, X2, y, y + 0.5F - (Y2 - R), R, alpha, rgb, color);
	}

	private static void row(Gfx g, int X1, int X2, int y, float dy, float R, int alpha, int rgb, int color) {
		if (dy >= R) return;
		float inset = dy <= 0 ? 0 : R - (float) Math.sqrt(R * R - dy * dy);
		int whole = (int) inset;
		float cover = 1 - (inset - whole);
		if (X2 - whole - 1 > X1 + whole + 1) g.fill(X1 + whole + 1, y, X2 - whole - 1, y + 1, color);
		int edge = Math.round(alpha * cover) << 24 | rgb;
		g.fill(X1 + whole, y, X1 + whole + 1, y + 1, edge);
		g.fill(X2 - whole - 1, y, X2 - whole, y + 1, edge);
	}


	public static void dim(Gfx g, int w, int h, float t) {
		g.fill(0, 0, w, h, ARGB.color(Math.round(0xB0 * t), BG));
		int edge = Math.round(0x90 * t);
		g.fillGradient(0, 0, w, h / 3, ARGB.color(edge, 0), 0);
		g.fillGradient(0, h - h / 3, w, h, 0, ARGB.color(edge, 0));
	}

	public static float ease(float t) {
		t = Mth.clamp(t, 0, 1);
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	public static float since(long since, float ms) {
		return ease((System.currentTimeMillis() - since) / ms);
	}

	public static int fade(int argb, float a) {
		return ARGB.color(Math.round(ARGB.alpha(argb) * Mth.clamp(a, 0, 1)), argb);
	}

	public static void logo(Gfx g, int x, int y, int size) {
		if (!logoReady) {
			try (InputStream in = UiStyle.class.getResourceAsStream("/kromvia/logo.png")) {
				if (in != null) Minecraft.getInstance().getTextureManager().register(LOGO, new DynamicTexture(LOGO::toString, NativeImage.read(in)));
			} catch (IOException ignored) {
			}
			logoReady = true;
		}
		g.blit(LOGO, x, y, 0, 0, size, size, 128, 128, 128, 128);
	}

	public static java.util.List<String> wrap(net.minecraft.client.gui.Font font, String text, int width) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		if (text.isEmpty()) return lines;
		String line = "";
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (font.width(next) > width && !line.isEmpty()) {
				lines.add(line);
				line = word;
			} else {
				line = next;
			}
		}
		lines.add(line);
		return lines;
	}
}
