package com.kromvia.client.ui;

import com.kromvia.client.compat.Gfx;
import com.kromvia.client.compat.DrawnButton;
import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class KButton extends DrawnButton {
	private static final float SLIDE_MS = 260;
	private final BooleanSupplier selected;
	private final long born = System.currentTimeMillis();
	private int delay;
	private float hover;
	private float press;
	private boolean flat;
	private boolean toggle;
	private boolean primary;
	private boolean plain;
	private String icon;
	private int iconColor;
	private int clipTop = Integer.MIN_VALUE, clipBottom = Integer.MAX_VALUE;

	public KButton(int x, int y, int w, int h, Component label, OnPress onPress, BooleanSupplier selected) {
		super(x, y, w, h, label, onPress);
		this.selected = selected;
	}

	public KButton(int x, int y, int w, int h, Component label, OnPress onPress) {
		this(x, y, w, h, label, onPress, () -> false);
	}

	public KButton appear(int delayMs) {
		delay = delayMs;
		return this;
	}

	public KButton flat() {
		flat = true;
		return this;
	}

	public KButton primary() {
		primary = true;
		return this;
	}

	public KButton plain() {
		plain = true;
		return this;
	}

	public KButton icon(String name, int color) {
		icon = name;
		iconColor = color;
		return this;
	}

	public KButton toggle() {
		toggle = true;
		return this;
	}

	public void clip(int top, int bottom) {
		clipTop = top;
		clipBottom = bottom;
	}

	@Override
	public boolean isMouseOver(double x, double y) {
		return y >= clipTop && y < clipBottom && super.isMouseOver(x, y);
	}

	@Override
	protected void pressed() {
		press = 1;
	}

	protected float entrance() {
		float t = Mth.clamp((System.currentTimeMillis() - born - delay) / SLIDE_MS, 0, 1);
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	@Override
	protected void drawContents(Gfx g, int mouseX, int mouseY, float delta) {
		float in = entrance();
		if (in <= 0) return;
		hover = Mth.lerp(0.35F, hover, isHoveredOrFocused() ? 1F : 0F);
		press = Mth.lerp(0.12F, press, 0);
		float r = getHeight() / 2F * (1 - 0.55F * press);
		g.pose().pushMatrix();
		g.pose().translate((1 - in) * -24, 0);
		int x2 = getX() + getWidth(), y2 = getY() + getHeight();
		boolean lit = primary || selected.getAsBoolean() && !toggle;
		int layer = lit ? 0x1F2B0F5C : 0x14FFFFFF;
		if (plain || flat) {
			if (hover > 0.02F) UiStyle.round(g, getX(), getY(), x2, y2, r, UiStyle.fade(0x14FFFFFF, hover));
		} else if (toggle) {
			boolean on = selected.getAsBoolean();
			UiStyle.button(g, getX(), getY(), getWidth(), getHeight(), r, active, false);
			if (hover > 0.02F) UiStyle.round(g, getX(), getY(), x2, y2, r, UiStyle.fade(layer, hover));
			int sw = 16, sh = 10, bx = x2 - sw - 8, by = getY() + (getHeight() - sh) / 2;
			UiStyle.round(g, bx, by, bx + sw, by + sh, sh / 2F, on ? UiStyle.FRONT : 0xFF3A3445);
			UiStyle.round(g, on ? bx + sw - sh + 2 : bx + 2, by + 2, on ? bx + sw - 2 : bx + sh - 2, by + sh - 2, (sh - 4) / 2F, on ? UiStyle.INK : UiStyle.MUTED);
		} else {
			UiStyle.button(g, getX(), getY(), getWidth(), getHeight(), r, active, lit);
			if (hover > 0.02F) UiStyle.round(g, getX(), getY(), x2, y2, r, UiStyle.fade(layer, hover));
		}
		if (press > 0.02F && !plain && !flat) UiStyle.round(g, getX(), getY(), x2, y2, r, UiStyle.fade(layer, press));
		label(g);
		g.pose().popMatrix();
	}

	private void label(Gfx g) {
		at(g, getX(), getY());
	}

	private void at(Gfx g, int bx, int by) {
		net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
		int color = !active ? UiStyle.MUTED : primary || selected.getAsBoolean() && !toggle && !flat ? UiStyle.INK : UiStyle.TEXT;
		int text = font.width(getMessage());
		if (icon != null) {
			int size = Math.min(getHeight() - 4, 10), gap = text > 0 ? 4 : 0;
			int ix = bx + (getWidth() - size - gap - text) / 2;
			Icons.draw(g, icon, ix, by + (getHeight() - size) / 2, size, iconColor == 0 ? color : iconColor);
			if (text > 0) g.drawString(font, getMessage(), ix + size + gap, by + (getHeight() - 8) / 2, color, false);
			return;
		}
		int tx = toggle ? bx + 10 : bx + (getWidth() - text) / 2;
		g.drawString(font, getMessage(), tx, by + (getHeight() - 8) / 2, color, false);
	}
}
