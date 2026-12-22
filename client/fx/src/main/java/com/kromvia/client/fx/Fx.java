package com.kromvia.client.fx;

import com.kromvia.client.module.Module;
import com.kromvia.client.module.setting.BoolSetting;
import com.kromvia.client.module.setting.ChoiceSetting;
import com.kromvia.client.module.setting.ColorSetting;
import com.kromvia.client.module.setting.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Fx {
	private Fx() {}

	private static final Logger LOG = LoggerFactory.getLogger("kromvia");
	private static final int VIOLET = 0xFF8B5CF6;

	private static class Flag extends Module {
		Flag(String id, String name, Category cat) {
			super(id, name, cat, Corner.TOP_LEFT, false);
		}

		@Override
		public boolean hud() {
			return false;
		}
	}

	private abstract static class WorldFx extends Flag {
		WorldFx(String id, String name, Category cat) {
			super(id, name, cat);
		}

		abstract void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial);
	}

	private static int rainbow(float hue) {
		return 0xFF000000 | Mth.hsvToRgb(hue - (float) Math.floor(hue), 0.75F, 1);
	}

	public static final class MotionBlur extends Flag {
		final ChoiceSetting strength = add(new ChoiceSetting("strength", "Strength", 1, "Low", "Medium", "High"));

		MotionBlur() {
			super("motion_blur", "Motion Blur", Category.UTILITY);
			icon(Items.ENDER_EYE);
		}

		private final Matrix4f view = new Matrix4f(), projection = new Matrix4f();
		private final Matrix4f prevView = new Matrix4f(), prevProjection = new Matrix4f();
		private Vec3 position = Vec3.ZERO, prevPosition = Vec3.ZERO;
		private boolean haveFrame, havePrevious;

		public void capture(Vec3 pos, Matrix4f viewMatrix, Matrix4f projectionMatrix) {
			if (haveFrame) {
				prevView.set(view);
				prevProjection.set(projection);
				prevPosition = position;
				havePrevious = true;
			}
			view.set(viewMatrix);
			projection.set(projectionMatrix);
			position = pos;
			haveFrame = true;
		}

		public void render(Minecraft mc, Object target, Object pool) {
			if (!enabled || !haveFrame) return;
			String name = "motion_blur_" + strength.current().toLowerCase(Locale.ROOT);
			boolean still = !havePrevious || position.subtract(prevPosition).lengthSqr() > 64;
			Matrix4f inverse = new Matrix4f(projection).mul(view).invert();
			Matrix4f previous = still ? new Matrix4f(projection).mul(view) : new Matrix4f(prevProjection).mul(prevView);
			try {
				BlurBackend.draw(mc, name, inverse, previous, Vec3.ZERO, target, pool);
			} catch (RuntimeException e) {
				LOG.warn("Motion blur {} failed, switching it off", name, e);
				enabled = false;
			}
		}

		public void audit(Minecraft mc) {
			for (String level : new String[] {"low", "medium", "high"}) {
				try {
					BlurBackend.load(mc, "motion_blur_" + level);
					LOG.info("Motion blur {} loads", level);
				} catch (RuntimeException e) {
					LOG.error("Motion blur {} does not load", level, e);
				}
			}
		}
	}

	public static final MotionBlur MOTION_BLUR = new MotionBlur();

	public static final class Saturation extends Flag {
		final SliderSetting amount = add(new SliderSetting("amount", "Saturation", 150, 0, 200, 25, "%"));
		final SliderSetting brightness = add(new SliderSetting("brightness", "Brightness", 100, 50, 150, 10, "%"));
		final SliderSetting contrast = add(new SliderSetting("contrast", "Contrast", 100, 50, 150, 10, "%"));
		final SliderSetting hue = add(new SliderSetting("hue", "Hue shift", 0, 0, 330, 30, "°"));

		Saturation() {
			super("screen_colours", "Screen Colours", Category.UTILITY);
			icon(Items.INK_SAC);
		}

		public void render(Minecraft mc, Object target, Object pool) {
			COLOUR_FILTER.render(mc, target, pool);
			if (!enabled) return;
			pass(mc, target, pool, "saturation", amount.value(), 25, 100);
			pass(mc, target, pool, "brightness", brightness.value(), 10, 100);
			pass(mc, target, pool, "contrast", contrast.value(), 10, 100);
			pass(mc, target, pool, "hue", hue.value(), 30, 0);
		}

		private void pass(Minecraft mc, Object target, Object pool, String name, float value, int step, int neutral) {
			int n = Math.round(value / step) * step;
			if (!enabled || n == neutral) return;
			try {
				BlurBackend.draw(mc, name + "_" + n, new Matrix4f(), new Matrix4f(), Vec3.ZERO, target, pool);
			} catch (RuntimeException e) {
				LOG.warn("Screen colours {} {} failed, switching it off", name, n, e);
				enabled = false;
			}
		}

		public void audit(Minecraft mc) {
			if (!BlurBackend.SUPPORTED) return;
			int failed = 0;
			for (String name : new String[] {"saturation", "brightness", "contrast", "hue"}) {
				int step = name.equals("saturation") ? 25 : name.equals("hue") ? 30 : 10;
				int min = name.equals("saturation") ? 0 : name.equals("hue") ? 30 : 50;
				int max = name.equals("saturation") ? 200 : name.equals("hue") ? 330 : 150;
				for (int n = min; n <= max; n += step) {
					if (n == 100 && !name.equals("hue")) continue;
					try {
						if (BlurBackend.load(mc, name + "_" + n) == null) {
							failed++;
							LOG.error("Screen colours {}_{} does not load", name, n);
						}
					} catch (RuntimeException e) {
						failed++;
						LOG.error("Screen colours {}_{} does not load", name, n, e);
					}
				}
			}
			if (failed == 0) LOG.info("Screen colours load");
		}
	}

	public static final class ColourFilter extends Flag {
		final ChoiceSetting type = add(new ChoiceSetting("type", "Type", 1, "Protanopia", "Deuteranopia", "Tritanopia"));

		ColourFilter() {
			super("colour_filter", "Colour Blind Filter", Category.UTILITY);
			icon(Items.SPYGLASS);
		}

		void render(Minecraft mc, Object target, Object pool) {
			if (!enabled) return;
			try {
				BlurBackend.draw(mc, "daltonize_" + (type.index() + 1), new Matrix4f(), new Matrix4f(), Vec3.ZERO, target, pool);
			} catch (RuntimeException e) {
				LOG.warn("Colour blind filter failed, switching it off", e);
				enabled = false;
			}
		}

		public void audit(Minecraft mc) {
			if (!BlurBackend.SUPPORTED) return;
			for (int n = 1; n <= 3; n++) {
				try {
					if (BlurBackend.load(mc, "daltonize_" + n) == null) LOG.error("Colour blind filter {} does not load", n);
				} catch (RuntimeException e) {
					LOG.error("Colour blind filter {} does not load", n, e);
				}
			}
		}
	}

	public static final ColourFilter COLOUR_FILTER = new ColourFilter();

	public static final Saturation SATURATION = new Saturation();

	public static final class Ambience extends Flag {
		final ColorSetting sky = add(new ColorSetting("sky", "Sky", VIOLET));
		final ColorSetting fog = add(new ColorSetting("fog", "Fog", VIOLET));
		final SliderSetting strength = add(new SliderSetting("strength", "Strength", 50, 5, 100, 5, "%"));

		Ambience() {
			super("ambience", "Ambience", Category.UTILITY);
			icon(Items.SUNFLOWER);
		}

		private float mix(float vanilla, int channel) {
			return Mth.lerp(strength.value() / 100, vanilla, channel / 255F);
		}

		public int sky(int rgb) {
			int c = sky.argb();
			return rgb & 0xFF000000 | Math.round(mix((rgb >> 16 & 0xFF) / 255F, c >> 16 & 0xFF) * 255) << 16
					| Math.round(mix((rgb >> 8 & 0xFF) / 255F, c >> 8 & 0xFF) * 255) << 8 | Math.round(mix((rgb & 0xFF) / 255F, c & 0xFF) * 255);
		}

		public void sky(Vector3f rgb) {
			int c = sky.argb();
			rgb.set(mix(rgb.x, c >> 16 & 0xFF), mix(rgb.y, c >> 8 & 0xFF), mix(rgb.z, c & 0xFF));
		}

		public void fog(Vector4f rgba) {
			int c = fog.argb();
			rgba.set(mix(rgba.x, c >> 16 & 0xFF), mix(rgba.y, c >> 8 & 0xFF), mix(rgba.z, c & 0xFF), rgba.w);
		}
	}

	public static final Ambience AMBIENCE = new Ambience();

	public static final Module OLD_ANIMATIONS = new Flag("old_animations", "1.7 Animations", Module.Category.PVP).icon(Items.CLOCK);

	public static final class HandPosition extends Flag {
		final SliderSetting x = add(new SliderSetting("x", "Sideways", 0, -0.5F, 0.5F, 0.05F, ""));
		final SliderSetting y = add(new SliderSetting("y", "Height", 0, -0.5F, 0.5F, 0.05F, ""));
		final SliderSetting z = add(new SliderSetting("z", "Depth", 0, -0.5F, 0.5F, 0.05F, ""));
		final SliderSetting scale = add(new SliderSetting("scale", "Size", 1, 0.5F, 1.5F, 0.05F, "x"));

		HandPosition() {
			super("hand_position", "Hand Position", Category.UTILITY);
			icon(Items.STICK);
		}

		public void apply(PoseStack pose) {
			pose.translate(x.value(), y.value(), z.value());
			float s = scale.value();
			pose.scale(s, s, s);
		}
	}

	public static final HandPosition HAND = new HandPosition();

	public static final class Trails extends WorldFx {
		final ColorSetting color = add(new ColorSetting("color", "Colour", 0xFF22F5C8));
		final BoolSetting rainbow = add(new BoolSetting("rainbow", "Rainbow", true));
		final SliderSetting length = add(new SliderSetting("life", "Fade time", 10, 4, 30, 2, "t"));
		final SliderSetting gap = add(new SliderSetting("gap", "Gap", 1, 1, 4, 1, "t"));
		final SliderSetting opacity = add(new SliderSetting("opacity", "Opacity", 45, 10, 90, 5, "%"));

		private record Pose(double x, double y, double z, float body, float head, float pitch, float walk, float speed, boolean crouch, int born) {}

		private final ArrayDeque<Pose> poses = new ArrayDeque<>();
		private Pose last;
		private int age;

		Trails() {
			super("trails", "Trails", Category.UTILITY);
			icon(Items.FIREWORK_ROCKET);
		}

		@Override
		public void tick(Minecraft mc) {
			if (mc.player == null) {
				poses.clear();
				last = null;
				return;
			}
			age++;
			int life = Math.round(length.value());
			while (!poses.isEmpty() && age - poses.peekLast().born > life) poses.removeLast();
			LivingEntity e = mc.player;
			if (age % Math.round(gap.value()) != 0) return;
			if (last != null && e.distanceToSqr(last.x, last.y, last.z) < 0.04) return;
			last = new Pose(e.getX(), e.getY(), e.getZ(), e.yBodyRot, e.getYHeadRot(), e.getXRot(), Ver.walkPos(e, 1), Ver.walkSpeed(e, 1), e.isCrouching(), age);
			poses.addFirst(last);
		}

		@Override
		public void disable(Minecraft mc) {
			poses.clear();
			last = null;
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			if (mc.player.isInvisible() || poses.isEmpty()) return;
			float life = length.value(), now = age + partial;
			boolean first = mc.options.getCameraType().isFirstPerson();
			Vec3 at = mc.player.getPosition(partial);
			for (Pose s : poses) {
				float t = (now - s.born) / life;
				if (t >= 1) continue;
				if (first && at.distanceToSqr(s.x, s.y, s.z) < 0.5) continue;
				int c = rainbow.on() ? rainbow(s.born / 24F) : color.argb();
				figure(b, p, s, s.x - cam.x, s.y - cam.y, s.z - cam.z, Draw.alpha(c, opacity.value() / 100F * (1 - t) * (1 - t)));
			}
		}

		private static void figure(VertexConsumer b, PoseStack.Pose p, Pose s, double x, double y, double z, int c) {
			float yaw = (float) Math.toRadians(s.body);
			double fx = -Mth.sin(yaw), fz = Mth.cos(yaw), rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
			float swing = s.walk * 0.6662F, amount = Math.min(s.speed, 1);
			float arm = Mth.cos(swing) * amount, leg = Mth.cos(swing) * 1.4F * amount;
			float lean = s.crouch ? 0.5F : 0, reach = s.crouch ? 0.4F : 0;
			double drop = s.crouch ? -3.2 : 0, back = s.crouch ? -4 : 0;
			float headYaw = (float) Math.toRadians(Mth.wrapDegrees(s.head - s.body)), pitch = (float) Math.toRadians(s.pitch);
			double[] o = {x, y, z, rx, rz, fx, fz};
			part(b, p, o, 1.9, 12, back, -2, 2, -12, 0, -2, 2, -leg, 0, c);
			part(b, p, o, -1.9, 12, back, -2, 2, -12, 0, -2, 2, leg, 0, c);
			part(b, p, o, 0, 24 + drop, 0, -4, 4, -12, 0, -2, 2, lean, 0, c);
			part(b, p, o, 6, 22 + drop, 0, -2, 2, -12, 2, -2, 2, arm - reach, 0, c);
			part(b, p, o, -6, 22 + drop, 0, -2, 2, -12, 2, -2, 2, -arm - reach, 0, c);
			part(b, p, o, 0, 24 + drop, 0, -4, 4, 0, 8, -4, 4, pitch, -headYaw, c);
		}

		private static void part(VertexConsumer b, PoseStack.Pose p, double[] o, double px, double py, double pz, double x0, double x1, double y0, double y1, double z0, double z1, float pitch, float yaw, int c) {
			double[][] v = new double[8][];
			float cp = Mth.cos(pitch), sp = Mth.sin(pitch), cy = Mth.cos(yaw), sy = Mth.sin(yaw);
			for (int i = 0; i < 8; i++) {
				double lx = (i & 1) == 0 ? x0 : x1, ly = (i & 2) == 0 ? y0 : y1, lz = (i & 4) == 0 ? z0 : z1;
				double ry = ly * cp - lz * sp, rz = ly * sp + lz * cp;
				double yx = lx * cy - rz * sy, yz = lx * sy + rz * cy;
				double mx = (px + yx) / 16, my = (py + ry) / 16, mz = (pz + yz) / 16;
				v[i] = new double[] {o[0] + mx * o[3] + mz * o[5], o[1] + my, o[2] + mx * o[4] + mz * o[6]};
			}
			int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
			for (int[] f : faces) {
				for (int k : f) Draw.vertex(b, p, v[k][0], v[k][1], v[k][2], c);
			}
		}
	}

	public static final Trails TRAILS = new Trails();

	public static final class JumpCircles extends WorldFx {
		private static final int LIFE = 20;
		final ColorSetting color = add(new ColorSetting("color", "Colour", VIOLET));
		final SliderSetting radius = add(new SliderSetting("radius", "Size", 1.2F, 0.5F, 3, 0.1F, "m"));
		final BoolSetting landing = add(new BoolSetting("landing", "Also when landing", true));
		final BoolSetting rainbow = add(new BoolSetting("rainbow", "Rainbow", false));

		private record Circle(Vec3 pos, int born) {}

		private final List<Circle> circles = new ArrayList<>();
		private boolean wasOnGround = true;
		private int age;

		JumpCircles() {
			super("jump_circles", "Jump Circles", Category.UTILITY);
			icon(Items.SLIME_BALL);
		}

		@Override
		public void tick(Minecraft mc) {
			age++;
			circles.removeIf(c -> age - c.born > LIFE);
			if (mc.player == null) return;
			boolean onGround = mc.player.onGround();
			if (wasOnGround && !onGround && mc.player.getDeltaMovement().y > 0) circles.add(new Circle(mc.player.position(), age));
			if (!wasOnGround && onGround && landing.on() && !mc.player.isInWater()) circles.add(new Circle(mc.player.position(), age));
			wasOnGround = onGround;
		}

		@Override
		public void disable(Minecraft mc) {
			circles.clear();
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			for (Circle c : circles) {
				float t = Mth.clamp((age - c.born + partial) / LIFE, 0, 1);
				float r = radius.value() * (1 - (1 - t) * (1 - t) * (1 - t));
				Vec3 at = c.pos.subtract(cam);
				int base = rainbow.on() ? rainbow((age + partial) / 40F + c.born / 13F) : color.argb();
				int col = Draw.alpha(base, 1 - t);
				Draw.ring(b, p, at.x, at.y + 0.02, at.z, r * 0.75F, r, Draw.alpha(col, 0), col, 48);
			}
		}
	}

	public static final JumpCircles JUMP_CIRCLES = new JumpCircles();

	public static final class ChinaHat extends WorldFx {
		private static final int SEGMENTS = 32;
		final ColorSetting color = add(new ColorSetting("color", "Colour", VIOLET));
		final BoolSetting rainbow = add(new BoolSetting("rainbow", "Rainbow", false));
		final SliderSetting size = add(new SliderSetting("size", "Size", 0.6F, 0.3F, 1.2F, 0.05F, "m"));
		private final int[] colors = new int[SEGMENTS];

		ChinaHat() {
			super("china_hat", "China Hat", Category.UTILITY);
			icon(Items.BOWL);
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			if (mc.options.getCameraType().isFirstPerson() || mc.player.isInvisible()) return;
			Vec3 at = mc.player.getPosition(partial).subtract(cam);
			float spin = (mc.player.tickCount + partial) / 80F;
			for (int i = 0; i < SEGMENTS; i++) colors[i] = rainbow.on() ? rainbow(spin + (float) i / SEGMENTS) : color.argb();
			float r = size.value();
			Draw.cone(b, p, at.x, at.y + mc.player.getBbHeight() + 0.05, at.z, r, r * 0.45F, colors, 0.4F, 0.8F);
		}
	}

	public static final ChinaHat CHINA_HAT = new ChinaHat();

	private static LivingEntity attacked;
	private static long attackedAt;

	private static LivingEntity target(Minecraft mc) {
		if (mc.crosshairPickEntity instanceof LivingEntity le && le.isAlive()) return le;
		boolean fresh = System.currentTimeMillis() - attackedAt < 4000;
		return fresh && attacked != null && attacked.isAlive() && attacked.level() == mc.level ? attacked : null;
	}

	public static final class TargetMarker extends WorldFx {
		final ChoiceSetting style = add(new ChoiceSetting("style", "Style", 0, "Wave", "Spinning ring", "Souls"));
		final ColorSetting color = add(new ColorSetting("color", "Colour", VIOLET));
		final BoolSetting rainbow = add(new BoolSetting("rainbow", "Rainbow", false));

		TargetMarker() {
			super("target_marker", "Target Marker", Category.PVP);
			icon(Items.TARGET);
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			LivingEntity e = target(mc);
			if (e == null || e == mc.player) return;
			Vec3 at = e.getPosition(partial).subtract(cam);
			float time = e.tickCount + partial;
			float h = e.getBbHeight();
			float r = e.getBbWidth() * 0.75F + 0.15F;
			int c = rainbow.on() ? rainbow(time / 60F) : color.argb();
			switch (style.index()) {
				case 1 -> spinningRing(b, p, at, r, time, c);
				case 2 -> souls(b, p, at, r, h, time, c);
				default -> {
					float y = h * (0.5F + 0.42F * Mth.sin(time * 0.1F));
					Draw.band(b, p, at.x, at.y + y, at.z, r, 0.35F, Draw.alpha(c, 0.6F), Draw.alpha(c, 0), 40);
					Draw.ring(b, p, at.x, at.y + y, at.z, r - 0.03F, r + 0.03F, Draw.alpha(c, 0.9F), Draw.alpha(c, 0.9F), 40);
				}
			}
		}

		private static void spinningRing(VertexConsumer b, PoseStack.Pose p, Vec3 at, float r, float time, int c) {
			int segments = 48;
			float spin = time * 0.08F, r0 = r + 0.05F, r1 = r + 0.2F;
			double y = at.y + 0.03;
			for (int i = 0; i < segments; i++) {
				if (i % 8 >= 5) continue;
				float a0 = spin + Mth.TWO_PI * i / segments, a1 = spin + Mth.TWO_PI * (i + 1) / segments;
				int col = Draw.alpha(c, 0.85F);
				Draw.vertex(b, p, at.x + Mth.cos(a0) * r0, y, at.z + Mth.sin(a0) * r0, col);
				Draw.vertex(b, p, at.x + Mth.cos(a0) * r1, y, at.z + Mth.sin(a0) * r1, Draw.alpha(c, 0.2F));
				Draw.vertex(b, p, at.x + Mth.cos(a1) * r1, y, at.z + Mth.sin(a1) * r1, Draw.alpha(c, 0.2F));
				Draw.vertex(b, p, at.x + Mth.cos(a1) * r0, y, at.z + Mth.sin(a1) * r0, col);
			}
		}

		private static void souls(VertexConsumer b, PoseStack.Pose p, Vec3 at, float r, float h, float time, int c) {
			for (int soul = 0; soul < 3; soul++) {
				for (int k = 0; k < 8; k++) {
					float t = time - k * 1.2F;
					float a = t * 0.12F + soul * Mth.TWO_PI / 3;
					float y = h * (0.5F + 0.4F * Mth.sin(t * 0.07F + soul * 2.1F));
					float size = 0.09F * (1 - k / 8F);
					int col = Draw.alpha(c, 0.9F * (1 - k / 8F));
					double x = at.x + Mth.cos(a) * r, z = at.z + Mth.sin(a) * r, cy = at.y + y;
					Draw.vertex(b, p, x - size, cy - size, z, col);
					Draw.vertex(b, p, x - size, cy + size, z, col);
					Draw.vertex(b, p, x + size, cy + size, z, col);
					Draw.vertex(b, p, x + size, cy - size, z, col);
					Draw.vertex(b, p, x, cy - size, z - size, col);
					Draw.vertex(b, p, x, cy + size, z - size, col);
					Draw.vertex(b, p, x, cy + size, z + size, col);
					Draw.vertex(b, p, x, cy - size, z + size, col);
				}
			}
		}
	}

	public static final TargetMarker TARGET_MARKER = new TargetMarker();

	public static final class HitBubbles extends WorldFx {
		private static final int LIFE = 12;
		final ColorSetting color = add(new ColorSetting("color", "Colour", VIOLET));

		private record Bubble(Vec3 pos, int born, float size) {}

		private final List<Bubble> bubbles = new ArrayList<>();
		private int age;

		HitBubbles() {
			super("hit_bubbles", "Hit Bubbles", Category.PVP);
			icon(Items.GLASS_BOTTLE);
		}

		void hit(Minecraft mc, Entity target) {
			Vec3 at = mc.hitResult != null && mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.ENTITY
					? mc.hitResult.getLocation() : target.getBoundingBox().getCenter();
			bubbles.add(new Bubble(at, age, 0.3F + target.getBbWidth() * 0.3F));
		}

		@Override
		public void tick(Minecraft mc) {
			age++;
			bubbles.removeIf(bb -> age - bb.born > LIFE);
		}

		@Override
		public void disable(Minecraft mc) {
			bubbles.clear();
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			for (Bubble bb : bubbles) {
				float t = Mth.clamp((age - bb.born + partial) / LIFE, 0, 1);
				float r = bb.size * (0.3F + 0.7F * (1 - (1 - t) * (1 - t)));
				Vec3 at = bb.pos.subtract(cam);
				int c = Draw.alpha(color.argb(), 1 - t);
				Draw.facingRing(b, p, at.x, at.y, at.z, r * 0.8F, r, Draw.alpha(c, 0.15F), c, 32);
				Draw.facingRing(b, p, at.x, at.y, at.z, 0, r * 0.8F, Draw.alpha(c, 0.05F), Draw.alpha(c, 0.15F), 32);
			}
		}
	}

	public static final HitBubbles HIT_BUBBLES = new HitBubbles();

	public static final class Hitboxes extends WorldFx {
		final ColorSetting players = add(new ColorSetting("players", "Players", VIOLET));
		final ColorSetting monsters = add(new ColorSetting("monsters", "Monsters", 0xFFFF5050));
		final ColorSetting animals = add(new ColorSetting("animals", "Other mobs", 0xFF50D070));
		final ColorSetting other = add(new ColorSetting("other", "Items and others", 0xFFFFFFFF));
		final SliderSetting thickness = add(new SliderSetting("thickness", "Thickness", 1.5F, 0.5F, 4, 0.5F, "px"));
		final BoolSetting look = add(new BoolSetting("look", "Look direction", true));

		Hitboxes() {
			super("hitboxes", "Hitboxes", Category.PVP);
			icon(Items.SCAFFOLDING);
		}

		private int color(Entity e) {
			if (e instanceof net.minecraft.world.entity.player.Player) return players.argb();
			if (e instanceof net.minecraft.world.entity.monster.Enemy) return monsters.argb();
			if (e instanceof LivingEntity) return animals.argb();
			return other.argb();
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			float px = thickness.value() * 0.0025F;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson() || e.isInvisibleTo(mc.player)) continue;
				Vec3 at = e.getPosition(partial);
				if (at.distanceToSqr(cam) > 64 * 64) continue;
				var box = e.getBoundingBox().move(at.subtract(e.position())).move(-cam.x, -cam.y, -cam.z);
				int c = color(e);
				double w = px * Math.max(1, Math.sqrt(box.getCenter().lengthSqr()));
				double[] xs = {box.minX, box.maxX}, ys = {box.minY, box.maxY}, zs = {box.minZ, box.maxZ};
				for (int i = 0; i < 2; i++) {
					for (int j = 0; j < 2; j++) {
						Draw.line(b, p, xs[0], ys[i], zs[j], xs[1], ys[i], zs[j], w, c);
						Draw.line(b, p, xs[i], ys[0], zs[j], xs[i], ys[1], zs[j], w, c);
						Draw.line(b, p, xs[i], ys[j], zs[0], xs[i], ys[j], zs[1], w, c);
					}
				}
				if (look.on() && e instanceof LivingEntity) {
					Vec3 eye = e.getEyePosition(partial).subtract(cam), to = eye.add(e.getViewVector(partial).scale(2));
					Draw.line(b, p, eye.x, eye.y, eye.z, to.x, to.y, to.z, w, 0xFF4080FF);
				}
			}
		}
	}

	public static final Hitboxes HITBOXES = new Hitboxes();

	public static final Module ITEM_PHYSICS = new Flag("item_physics", "Item Physics", Module.Category.UTILITY) {
		{
			icon(Items.DIAMOND);
			shown = false;
		}
	};

	public static final class SmoothHotbar extends Flag {
		final SliderSetting speed = add(new SliderSetting("speed", "Speed", 18, 6, 40, 2, ""));
		private float x = Float.NaN;
		private long last;

		SmoothHotbar() {
			super("smooth_hotbar", "Smooth Hotbar", Category.UTILITY);
			icon(Items.CHEST);
			shown = false;
		}

		public int x(int target) {
			long now = System.nanoTime();
			float dt = Math.min(0.1F, (now - last) / 1e9F);
			last = now;
			if (!enabled || Float.isNaN(x) || Math.abs(target - x) > 200) x = target;
			else x += (target - x) * (1 - (float) Math.exp(-dt * speed.value()));
			return Math.round(x);
		}
	}

	public static final SmoothHotbar SMOOTH_HOTBAR = new SmoothHotbar();

	public static final class TotemPop extends WorldFx {
		private static final int LIFE = 24;
		final ColorSetting color = add(new ColorSetting("color", "Colour", 0xFFFFC83D));
		final BoolSetting rainbow = add(new BoolSetting("rainbow", "Rainbow", false));
		public final SliderSetting size = add(new SliderSetting("size", "Screen animation size", 1, 0, 1.5F, 0.1F, "x"));

		private record Burst(Vec3 pos, float width, float height, int born) {}

		private final List<Burst> bursts = new ArrayList<>();
		private int age;

		TotemPop() {
			super("totem_pop", "Totem Pop Effect", Category.PVP);
			icon(Items.TOTEM_OF_UNDYING);
			size.shown = false;
		}

		void pop(Entity e) {
			if (enabled) bursts.add(new Burst(e.position(), e.getBbWidth(), e.getBbHeight(), age));
		}

		@Override
		public void tick(Minecraft mc) {
			age++;
			bursts.removeIf(b -> age - b.born > LIFE);
		}

		@Override
		public void disable(Minecraft mc) {
			bursts.clear();
		}

		@Override
		void draw(Minecraft mc, VertexConsumer b, PoseStack.Pose p, Vec3 cam, float partial) {
			for (Burst bu : bursts) {
				float t = Mth.clamp((age - bu.born + partial) / LIFE, 0, 1);
				float ease = 1 - (1 - t) * (1 - t) * (1 - t);
				int c = rainbow.on() ? rainbow(t + bu.born / 17F) : color.argb();
				Vec3 at = bu.pos.subtract(cam);
				float r = bu.width * 0.6F + ease * 1.6F;
				Draw.ring(b, p, at.x, at.y + 0.03, at.z, r * 0.8F, r, Draw.alpha(c, 0), Draw.alpha(c, 1 - t), 48);
				Draw.band(b, p, at.x, at.y, at.z, bu.width * 0.6F + ease * 0.5F, bu.height * (0.6F + ease), Draw.alpha(c, 0.7F * (1 - t)), Draw.alpha(c, 0), 32);
				Draw.ring(b, p, at.x, at.y + bu.height * (0.2F + ease), at.z, r * 0.45F, r * 0.55F, Draw.alpha(c, 0.9F * (1 - t)), Draw.alpha(c, 0), 40);
			}
		}
	}

	public static final TotemPop TOTEM_POP = new TotemPop();

	public static final class CustomSky extends Flag {
		final ChoiceSetting style = add(new ChoiceSetting("style", "Style", 0, "Starry night", "Sunset", "Custom colour"));
		final ColorSetting color = add(new ColorSetting("color", "Colour (custom)", 0xFF1B2A6B));
		final SliderSetting stars = add(new SliderSetting("stars", "Stars", 100, 0, 100, 10, "%"));

		CustomSky() {
			super("custom_sky", "Custom Sky", Category.UTILITY);
			icon(Items.ENDER_EYE);
			shown = false;
		}

		public void sky(Vector3f rgb) {
			switch (style.index()) {
				case 0 -> rgb.set(0.02F, 0.03F, 0.09F);
				case 1 -> rgb.set(0.95F, 0.45F, 0.28F);
				default -> {
					int c = color.argb();
					rgb.set((c >> 16 & 0xFF) / 255F, (c >> 8 & 0xFF) / 255F, (c & 0xFF) / 255F);
				}
			}
		}

		public float stars(float vanilla) {
			return Math.max(vanilla, stars.value() / 100);
		}

		public void fog(Vector4f rgba) {
			Vector3f sky = new Vector3f();
			sky(sky);
			rgba.set(Mth.lerp(0.5F, rgba.x, sky.x), Mth.lerp(0.5F, rgba.y, sky.y), Mth.lerp(0.5F, rgba.z, sky.z), rgba.w);
		}
	}

	public static final CustomSky CUSTOM_SKY = new CustomSky();

	private static final List<WorldFx> WORLD = List.of(TRAILS, JUMP_CIRCLES, CHINA_HAT, TARGET_MARKER, HIT_BUBBLES, HITBOXES, TOTEM_POP);

	public static final Players PLAYERS = new Players();

	static {
		Toasts.listen();
		com.kromvia.client.module.Extras.totemListener = TOTEM_POP::pop;
	}

	public static List<Module> modules() {
		List<Module> all = new ArrayList<>(List.of(AMBIENCE, CUSTOM_SKY, OLD_ANIMATIONS, HAND, TRAILS, JUMP_CIRCLES, CHINA_HAT, TARGET_MARKER, HIT_BUBBLES, HITBOXES, TOTEM_POP, ITEM_PHYSICS, SMOOTH_HOTBAR));
		if (BlurBackend.SUPPORTED) all.add(0, MOTION_BLUR);
		if (BlurBackend.SUPPORTED) all.add(1, SATURATION);
		if (BlurBackend.SUPPORTED) all.add(2, COLOUR_FILTER);
		if (com.kromvia.client.Launcher.PRESENT) all.add(0, PLAYERS);
		all.addAll(Tweaks.modules());
		all.addAll(More.modules());
		if (com.kromvia.client.Launcher.PRESENT) {
			all.add(Media.INSTANCE);
			all.add(Lyrics.INSTANCE);
		}
		return all;
	}

	public static void submitWorld(PoseStack pose, Object out, Vec3 cam) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		Lyrics.INSTANCE.world(mc, pose, out, cam);
		if (WORLD.stream().noneMatch(m -> m.enabled)) return;
		float partial = Ver.partial(mc);
		Types.shapes(out, pose, (p, b) -> {
			for (WorldFx m : WORLD) {
				if (m.enabled) m.draw(mc, b, p, cam, partial);
			}
		});
	}

	public static void onAttack(Entity target) {
		if (target instanceof LivingEntity le) {
			attacked = le;
			attackedAt = System.currentTimeMillis();
		}
		if (HIT_BUBBLES.enabled) HIT_BUBBLES.hit(Minecraft.getInstance(), target);
	}
}
