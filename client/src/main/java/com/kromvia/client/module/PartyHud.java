package com.kromvia.client.module;

import java.util.ArrayList;
import java.util.List;

import com.kromvia.client.Social;
import com.kromvia.client.compat.Gfx;
import com.kromvia.client.compat.Mc;
import com.kromvia.client.module.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.Items;

public final class PartyHud extends Module {
	public static final PartyHud INSTANCE = new PartyHud();
	private static final int W = 150, ROW = 13, PAD = 4, BAR = 40;

	public final BoolSetting distance = add(new BoolSetting("distance", "Show distance", true));
	public final BoolSetting health = add(new BoolSetting("health", "Show health", true));

	private static final class Row {
		final String name;
		final float hp;
		final int meters;

		Row(String name, float hp, int meters) {
			this.name = name;
			this.hp = hp;
			this.meters = meters;
		}
	}

	private PartyHud() {
		super("party_hud", "Party HUD", Module.Category.HUD, Module.Corner.TOP_LEFT, false);
		icon(Items.TOTEM_OF_UNDYING);
	}

	private List<Row> rows(Minecraft mc) {
		List<Row> out = new ArrayList<>();
		if (mc.player == null || mc.level == null || !Social.inParty()) return out;
		String self = mc.getUser().getName();
		for (String name : Social.members()) {
			if (name == null || name.equalsIgnoreCase(self)) continue;
			AbstractClientPlayer found = null;
			for (AbstractClientPlayer p : mc.level.players()) {
				if (p.getName().getString().equalsIgnoreCase(name)) {
					found = p;
					break;
				}
			}
			if (found == null) out.add(new Row(name, -1, -1));
			else out.add(new Row(name, Math.max(0, found.getHealth() / found.getMaxHealth()), Math.round(found.distanceTo(mc.player))));
		}
		return out;
	}

	private List<Row> shown(Minecraft mc) {
		List<Row> r = rows(mc);
		if (r.isEmpty() && Mc.screen() instanceof com.kromvia.client.ui.HudEditor) {
			r.add(new Row("Steve", 0.8F, 24));
			r.add(new Row("Alex", -1, -1));
		}
		return r;
	}

	@Override
	public boolean visible(Minecraft mc) {
		return !shown(mc).isEmpty();
	}

	@Override
	public int width(Minecraft mc) {
		return W;
	}

	@Override
	public int height(Minecraft mc) {
		return Math.max(1, shown(mc).size()) * ROW + PAD * 2;
	}

	@Override
	public void render(Gfx g, Minecraft mc, int x, int y) {
		List<Row> rows = shown(mc);
		g.fill(x, y, x + W, y + rows.size() * ROW + PAD * 2, TextModule.PLATE);
		int ry = y + PAD;
		for (Row r : rows) {
			String name = Privacy.mask(r.name);
			boolean near = r.meters >= 0;
			g.drawString(mc.font, name, x + PAD, ry + 2, near ? 0xFFFFFFFF : 0xFF8A8494, true);
			int right = x + W - PAD;
			if (!near) {
				String far = "far";
				g.drawString(mc.font, far, right - mc.font.width(far), ry + 2, 0xFF8A8494, true);
			} else {
				if (distance.on()) {
					String m = r.meters + "m";
					g.drawString(mc.font, m, right - mc.font.width(m), ry + 2, 0xFFC4BCCF, true);
					right -= 30;
				}
				if (health.on()) {
					int bx = right - BAR, by = ry + 4;
					int color = r.hp > 0.5F ? 0xFF5FD068 : r.hp > 0.25F ? 0xFFE0B04A : 0xFFE5484D;
					g.fill(bx, by, bx + BAR, by + 4, 0x66FFFFFF);
					g.fill(bx, by, bx + Math.round(BAR * r.hp), by + 4, color);
				}
			}
			ry += ROW;
		}
	}

	@Override
	public String sample() {
		return "Steve";
	}
}
