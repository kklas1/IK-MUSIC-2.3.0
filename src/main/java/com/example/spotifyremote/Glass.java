package com.example.spotifyremote;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Themeable glass capsules with a soft glow and floating, twinkling sparkles. Respects Glass.alpha. */
public final class Glass {
	public static float alpha = 1f;

	public static final int WHITE = 0xFFFFFF;
	public static int SOFT = 0xEDE4FF;   // secondary text
	public static int MUTED = 0xCDBDF7;  // hint text

	private static int glowC, rim, bodyTop, bodyBot;
	private static int btnRim, btnRimHov, btnTop, btnBot, btnTopHov, btnBotHov;
	private static int pillRimOn, pillTopOn, pillBotOn, pillRimOff, pillTopOff, pillBotOff, pillRimHov, pillTopHov, pillBotHov;
	private static int fieldRim, fieldBg, sparkCore, sparkHalo, holeC;
	private static int crBodyTop, crBodyBot, crRim, crGlowRgb, crBtnFill, crBtnFillHov, crBtnRim, crPillOn, crPillOff, crPillHov, crField, crAccent, crTileTop, crTileBot;

	/** True when the "Crystal" look is selected in the settings. */
	public static boolean crystal() { return Config.style == 1; }

	static { applyTheme(); }

	private Glass() {}

	private static int argb(int a, int rgb) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

	/** HSV (h 0..1, s 0..1, v 0..1) to 0xRRGGBB. */
	public static int hsb(float h, float s, float v) {
		s = Math.max(0f, Math.min(1f, s));
		v = Math.max(0f, Math.min(1f, v));
		h = (h - (float) Math.floor(h)) * 6f;
		int i = (int) h;
		float f = h - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
		float r, g, b;
		switch (i % 6) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return ((int) (r * 255 + .5f) << 16) | ((int) (g * 255 + .5f) << 8) | (int) (b * 255 + .5f);
	}

	/** Recomputes every colour from the user's hue / saturation / brightness / opacity. */
	public static void applyTheme() {
		float h = Config.hue / 360f, S = Config.sat, B = Config.bri;
		int body = Math.round(255 * Config.opacity);
		int light = hsb(h, 0.18f * S, 1f);

		bodyTop = argb(body, hsb(h, 0.37f * S, 0.96f * B));
		bodyBot = argb(body - 4, hsb(h, 0.63f * S, 0.80f * B));
		rim = argb(0xE6, hsb(h, 0.20f * S, 1f));
		glowC = argb(0x12, hsb(h, 0.50f * S, 1f));

		btnRim = argb(0xB8, light);
		btnRimHov = argb(0xFF, hsb(h, 0.08f * S, 1f));
		btnTop = argb(0xC8, hsb(h, 0.38f * S, 0.94f * B));
		btnBot = argb(0xC8, hsb(h, 0.64f * S, 0.79f * B));
		btnTopHov = argb(0xE8, hsb(h, 0.30f * S, 0.98f * B));
		btnBotHov = argb(0xE8, hsb(h, 0.60f * S, 0.86f * B));

		pillRimOn = argb(0xFF, hsb(h, 0.08f * S, 1f));
		pillTopOn = argb(0xF4, hsb(h, 0.30f * S, 1f));
		pillBotOn = argb(0xF4, hsb(h, 0.56f * S, 0.91f * B));
		pillRimOff = argb(0x90, light);
		pillTopOff = argb(0x80, hsb(h, 0.40f * S, 0.92f * B));
		pillBotOff = argb(0x80, hsb(h, 0.67f * S, 0.74f * B));
		pillRimHov = argb(0xD0, light);
		pillTopHov = argb(0xB0, hsb(h, 0.40f * S, 0.92f * B));
		pillBotHov = argb(0xB0, hsb(h, 0.67f * S, 0.74f * B));

		fieldRim = argb(0x8C, light);
		fieldBg = argb(0x80, hsb(h, 0.85f * S, 0.40f * B));
		holeC = argb(0xFF, hsb(h, 0.63f * S, 0.70f * B));

		sparkCore = hsb(h, 0.10f * S, 1f);
		sparkHalo = hsb(h, 0.55f * S, 1f);
		SOFT = hsb(h, 0.10f * S, 1f);
		MUTED = hsb(h, 0.30f * S, 0.97f);

		// Crystal style: see-through body, bright rims, glass buttons
		int cBody = Math.round(255 * Config.opacity * 0.82f);
		crBodyTop = argb(cBody, hsb(h, 0.42f * S, 0.62f * B));
		crBodyBot = argb(cBody - 10, hsb(h, 0.62f * S, 0.42f * B));
		crRim = argb(0xF0, hsb(h, 0.10f * S, 1f));
		crGlowRgb = hsb(h, 0.45f * S, 1f);
		crBtnFill = argb(0x5C, hsb(h, 0.35f * S, 0.95f * B));
		crBtnFillHov = argb(0x8C, hsb(h, 0.30f * S, 1f));
		crBtnRim = argb(0xD8, hsb(h, 0.12f * S, 1f));
		crPillOn = argb(0x84, hsb(h, 0.30f * S, 1f));
		crPillOff = argb(0x34, hsb(h, 0.35f * S, 0.95f * B));
		crPillHov = argb(0x56, hsb(h, 0.32f * S, 1f));
		crField = argb(0x58, hsb(h, 0.70f * S, 0.30f * B));
		crAccent = hsb(h, 0.45f * S, 1f);
		crTileTop = argb(0xA0, hsb(h, 0.25f * S, 1f));
		crTileBot = argb(0x80, hsb(h, 0.55f * S, 0.95f * B));
	}

	public static int a(int argb) {
		int al = (int) (((argb >>> 24) & 0xFF) * alpha);
		return (al << 24) | (argb & 0xFFFFFF);
	}

	private static int lerp(int c1, int c2, float t) {
		int a = (int) (((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
		int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
		int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
		int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static int inset(int i, int h, int r) {
		int dy = i < r ? r - i : (i >= h - r ? i - (h - r - 1) : 0);
		if (dy <= 0) return 0;
		double d = dy - 0.5;
		return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - d * d)));
	}

	public static void rounded(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r, int argb) {
		roundedGrad(ctx, x, y, w, h, r, argb, argb);
	}

	public static void roundedGrad(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r, int top, int bottom) {
		if (w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		// Rows with the same corner inset are drawn as ONE rectangle (gradients in bands of 4 rows).
		// This keeps the number of rectangles per frame small so the game does not lag while the panel is open.
		int maxBand = top == bottom ? Integer.MAX_VALUE : 4;
		int i = 0;
		while (i < h) {
			int in = inset(i, h, r);
			int j = i + 1;
			while (j < h && j - i < maxBand && inset(j, h, r) == in) j++;
			float mid = (i + j - 1) / 2f;
			int c = a(lerp(top, bottom, h <= 1 ? 0f : mid / (float) (h - 1)));
			if ((c >>> 24) != 0) ctx.fill(x + in, y + i, x + w - in, y + j, c);
			i = j;
		}
	}

	public static void fill(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int argb) {
		argb = a(argb);
		if ((argb >>> 24) == 0) return;
		ctx.fill(x1, y1, x2, y2, argb);
	}

	public static void text(GuiGraphicsExtractor ctx, Font tr, String s, int x, int y, int rgb) {
		int al = (int) (255 * alpha);
		if (al < 12) return;
		ctx.text(tr, s, x, y, (al << 24) | (rgb & 0xFFFFFF), true);
	}

	/** Cuts the string so it fits into maxWidth pixels (no ellipsis). */
	public static String trim(Font tr, String s, int maxWidth) {
		if (s == null) return "";
		if (tr.width(s) <= maxWidth) return s;
		int lo = 0, hi = s.length();
		while (lo < hi) {
			int mid = (lo + hi + 1) >>> 1;
			if (tr.width(s.substring(0, mid)) <= maxWidth) lo = mid; else hi = mid - 1;
		}
		return s.substring(0, lo);
	}

	public static void textCentered(GuiGraphicsExtractor ctx, Font tr, String s, int cx, int y, int rgb) {
		text(ctx, tr, s, cx - tr.width(s) / 2, y, rgb);
	}

	// ------------------------------------------------------------------ shapes
	private static void glow(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r) {
		for (int i = 5; i >= 1; i--) rounded(ctx, x - i, y - i, w + i * 2, h + i * 2, r + i, glowC);
	}

	public static void panel(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r) {
		if (crystal()) { crystalPanel(ctx, x, y, w, h, r, true); return; }
		glow(ctx, x, y, w, h, r);
		rounded(ctx, x, y, w, h, r, rim);
		roundedGrad(ctx, x + 1, y + 1, w - 2, h - 2, r - 1, bodyTop, bodyBot);
		rounded(ctx, x + 5, y + 2, w - 10, Math.max(4, h / 7), Math.max(2, r - 5), 0x24FFFFFF);
		sparkles(ctx, x, y, w, h);
	}

	public static void capsule(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
		if (crystal()) { crystalPanel(ctx, x, y, w, h, h / 2, false); return; }
		int r = h / 2;
		glow(ctx, x, y, w, h, r);
		rounded(ctx, x, y, w, h, r, rim);
		roundedGrad(ctx, x + 1, y + 1, w - 2, h - 2, r - 1, bodyTop, bodyBot);
		rounded(ctx, x + 6, y + 2, w - 12, Math.max(3, h / 3), Math.max(2, r - 5), 0x26FFFFFF);
		sparkles(ctx, x, y, w, h);
	}

	public static void button(GuiGraphicsExtractor ctx, int x, int y, int size, boolean hovered) {
		if (crystal()) { crystalButton(ctx, x, y, size, hovered); return; }
		int r = size / 2;
		rounded(ctx, x, y, size, size, r, hovered ? btnRimHov : btnRim);
		roundedGrad(ctx, x + 1, y + 1, size - 2, size - 2, r - 1, hovered ? btnTopHov : btnTop, hovered ? btnBotHov : btnBot);
	}

	public static void pill(GuiGraphicsExtractor ctx, int x, int y, int w, int h, boolean active, boolean hovered) {
		if (crystal()) { crystalPill(ctx, x, y, w, h, active, hovered); return; }
		int r = h / 2;
		rounded(ctx, x, y, w, h, r, active ? pillRimOn : (hovered ? pillRimHov : pillRimOff));
		roundedGrad(ctx, x + 1, y + 1, w - 2, h - 2, r - 1,
			active ? pillTopOn : (hovered ? pillTopHov : pillTopOff),
			active ? pillBotOn : (hovered ? pillBotHov : pillBotOff));
	}

	public static void field(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
		if (crystal()) { crystalField(ctx, x, y, w, h); return; }
		int r = h / 2;
		rounded(ctx, x, y, w, h, r, fieldRim);
		rounded(ctx, x + 1, y + 1, w - 2, h - 2, r - 1, fieldBg);
	}

	/** Small round gear button (16 px). */
	public static void gear(GuiGraphicsExtractor ctx, int x, int y, boolean hovered) {
		button(ctx, x, y, 16, hovered);
		int cx = x + 8, cy = y + 8, w = 0xFFFFFFFF;
		fill(ctx, cx - 1, cy - 6, cx + 1, cy - 4, w);
		fill(ctx, cx - 1, cy + 4, cx + 1, cy + 6, w);
		fill(ctx, cx - 6, cy - 1, cx - 4, cy + 1, w);
		fill(ctx, cx + 4, cy - 1, cx + 6, cy + 1, w);
		fill(ctx, cx - 5, cy - 5, cx - 3, cy - 3, w);
		fill(ctx, cx + 3, cy - 5, cx + 5, cy - 3, w);
		fill(ctx, cx - 5, cy + 3, cx - 3, cy + 5, w);
		fill(ctx, cx + 3, cy + 3, cx + 5, cy + 5, w);
		rounded(ctx, cx - 4, cy - 4, 8, 8, 4, w);
		rounded(ctx, cx - 2, cy - 2, 4, 4, 2, holeC);
	}

	// ------------------------------------------------------------------ animated sparkles
	/** Stars float around the edges and pulse in size, dust motes rise, and one star glides along the top edge. */
	public static void sparkles(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
		if (!Config.sparkles) return;
		double t = System.currentTimeMillis() / 1000.0;
		boolean big = h > 40;

		int n = big ? 6 : 3;
		for (int i = 0; i < n; i++) {
			double ph = i * 2.1;
			boolean left = (i % 2 == 0);
			double frac = 0.18 + 0.64 * ((i * 0.381966) % 1.0);
			double bx = (left ? x - 9 : x + w + 9) + Math.sin(t * 0.8 + ph) * 3.5 * (left ? -1 : 1);
			double by = y + h * frac + Math.sin(t * 0.6 + ph * 1.3) * (big ? 7 : 3);
			float pulse = (float) (0.5 + 0.5 * Math.sin(t * 2.4 + ph));
			star(ctx, (int) Math.round(bx), (int) Math.round(by), 2 + Math.round(2 * pulse), 0.45f + 0.55f * pulse);
		}

		int dust = big ? 9 : 4;
		for (int i = 0; i < dust; i++) {
			double life = (t * 0.22 + i * 0.173) % 1.0;
			boolean left = i % 2 == 0;
			double dx = left ? x - 4 - ((i * 7) % 9) : x + w + 4 + ((i * 5) % 9);
			dx += Math.sin(t * 1.5 + i) * 2;
			double dy = y + h - life * (h + 6);
			float k = (float) Math.sin(life * Math.PI);
			int al = (int) (230 * k);
			if (al > 8) fill(ctx, (int) Math.round(dx), (int) Math.round(dy), (int) Math.round(dx) + 2, (int) Math.round(dy) + 2, (al << 24) | sparkCore);
		}

		if (big) {
			double f = (t * 0.10) % 1.0;
			float k = (float) Math.sin(f * Math.PI);
			star(ctx, x + 10 + (int) ((w - 20) * f), y - 2, 2 + Math.round(k), 0.3f + 0.7f * k);
		}
	}

	private static void star(GuiGraphicsExtractor ctx, int cx, int cy, int r, float k) {
		int al = Math.max(0, Math.min(255, (int) (255 * k)));
		int core = (al << 24) | sparkCore;
		int halo = ((int) (al * 0.25f) << 24) | sparkHalo;
		fill(ctx, cx - 2, cy - 2, cx + 3, cy + 3, halo);
		fill(ctx, cx - r, cy, cx + r + 1, cy + 1, core);
		fill(ctx, cx, cy - r, cx + 1, cy + r + 1, core);
		fill(ctx, cx - 1, cy - 1, cx + 2, cy + 2, core);
	}

	// ------------------------------------------------------------------ Crystal style (see-through glass with bright rims)
	private static int withAlpha(int rgb, int a) { return argb(a, rgb); }

	/** Outline of a rounded rectangle, t px thick. Unlike a filled shape the middle stays see-through. */
	public static void ring(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r, int t, int argb) {
		if (w <= 2 * t || h <= 2 * t) { rounded(ctx, x, y, w, h, r, argb); return; }
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		int c = a(argb);
		if ((c >>> 24) == 0) return;
		int i = 0;
		while (i < h) {
			int outer = inset(i, h, r);
			int inner = ringInner(i, w, h, r, t, outer);
			int j = i + 1;
			while (j < h && inset(j, h, r) == outer && ringInner(j, w, h, r, t, outer) == inner) j++;
			if (inner < 0) {
				ctx.fill(x + outer, y + i, x + w - outer, y + j, c);
			} else {
				ctx.fill(x + outer, y + i, x + inner, y + j, c);
				ctx.fill(x + w - inner, y + i, x + w - outer, y + j, c);
			}
			i = j;
		}
	}

	/** Left edge of the hollow part for row i, or -1 when the whole row belongs to the ring. */
	private static int ringInner(int i, int w, int h, int r, int t, int outer) {
		if (i < t || i >= h - t) return -1;
		int inner = t + inset(i - t, h - 2 * t, Math.max(0, r - t));
		return (inner <= outer || inner >= w - inner) ? -1 : inner;
	}

	private static void glint(GuiGraphicsExtractor ctx, int cx, int cy, double tm, double ph) {
		float k = (float) (0.55 + 0.45 * Math.sin(tm * 2.0 + ph));
		star(ctx, cx, cy, 2 + Math.round(2 * k), 0.5f + 0.5f * k);
	}

	private static void streak(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r) {
		for (int yy = 4; yy < h - 4; yy += 4) {
			float f = yy / (float) h;
			int cx = x + (int) (w * (0.92f - 0.62f * f));
			int lo = x + 5, hi = x + w - 5;
			if (yy < r || yy > h - r) { lo = x + r; hi = x + w - r; }
			int x1 = Math.max(lo, cx - 9), x2 = Math.min(hi, cx + 9);
			if (x2 > x1) fill(ctx, x1, y + yy, x2, y + yy + 4, 0x0EFFFFFF);
		}
	}

	private static void crystalPanel(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r, boolean big) {
		int t = big ? 2 : 1;
		for (int i = big ? 3 : 2; i >= 1; i--) {
			ring(ctx, x - i, y - i, w + 2 * i, h + 2 * i, r + i, 1, withAlpha(crGlowRgb, (big ? 0x30 : 0x28) / i));
		}
		roundedGrad(ctx, x + 1, y + 1, w - 2, h - 2, r - 1, crBodyTop, crBodyBot);
		rounded(ctx, x + r / 2 + 2, y + 3, w - r - 4, Math.max(3, h / (big ? 8 : 4)), Math.max(2, r / 3), 0x22FFFFFF);
		if (big) streak(ctx, x, y, w, h, r);
		ring(ctx, x + t + 1, y + t + 1, w - 2 * (t + 1), h - 2 * (t + 1), Math.max(2, r - t - 1), 1, 0x38FFFFFF);
		ring(ctx, x, y, w, h, r, t, crRim);
		if (Config.sparkles) {
			double tm = System.currentTimeMillis() / 1000.0;
			glint(ctx, x + 7, y + 7, tm, 0.0);
			glint(ctx, x + w - 7, y + h - 7, tm, 1.7);
			if (big) {
				glint(ctx, x + w - 7, y + 7, tm, 0.8);
				glint(ctx, x + 7, y + h - 7, tm, 2.5);
			}
		}
		sparkles(ctx, x, y, w, h);
	}

	private static void crystalButton(GuiGraphicsExtractor ctx, int x, int y, int size, boolean hovered) {
		int r = size / 2;
		rounded(ctx, x, y, size, size, r, hovered ? crBtnFillHov : crBtnFill);
		ring(ctx, x, y, size, size, r, 1, hovered ? 0xFFFFFFFF : crBtnRim);
		if (size >= 16) {
			ring(ctx, x + 2, y + 2, size - 4, size - 4, r - 2, 1, 0x34FFFFFF);
			fill(ctx, x + size / 4, y + 2, x + size / 2 + 1, y + 3, 0xB8FFFFFF);          // glossy highlight, top-left
			fill(ctx, x + 2, y + size / 4, x + 3, y + size / 2 + 1, 0xB8FFFFFF);
			fill(ctx, x + size / 2, y + size - 3, x + size * 3 / 4, y + size - 2, 0x66FFFFFF); // glint, bottom
		}
	}

	private static void crystalPill(GuiGraphicsExtractor ctx, int x, int y, int w, int h, boolean active, boolean hovered) {
		int r = h / 2;
		rounded(ctx, x, y, w, h, r, active ? crPillOn : (hovered ? crPillHov : crPillOff));
		ring(ctx, x, y, w, h, r, 1, active ? 0xFFFFFFFF : (hovered ? 0xE8FFFFFF : crBtnRim));
		fill(ctx, x + r, y + 1, x + w - r, y + 2, active ? 0x78FFFFFF : 0x38FFFFFF);
	}

	private static void crystalField(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
		int r = h / 2;
		rounded(ctx, x, y, w, h, r, crField);
		ring(ctx, x, y, w, h, r, 1, crBtnRim);
		fill(ctx, x + r, y + 1, x + w - r, y + 2, 0x2AFFFFFF);
	}

	/** Cover picture frame (a glass tile in Crystal style). */
	public static void coverTile(GuiGraphicsExtractor ctx, int x, int y, int s) {
		if (!crystal()) { rounded(ctx, x, y, s, s, 6, 0xCCF3ECFF); return; }
		roundedGrad(ctx, x, y, s, s, 8, crTileTop, crTileBot);
		ring(ctx, x, y, s, s, 8, 1, 0xF0FFFFFF);
		if (s >= 40) {
			ring(ctx, x + 2, y + 2, s - 4, s - 4, 6, 1, 0x30FFFFFF);
			fill(ctx, x + 8, y + 2, x + s / 2, y + 3, 0x90FFFFFF);
			fill(ctx, x + 2, y + 8, x + 3, y + s / 2, 0x90FFFFFF);
		}
	}

	/** Big music note shown instead of a cover picture. */
	public static void noteIcon(GuiGraphicsExtractor ctx, int x, int y) {
		int c = 0xF2FFFFFF;
		rounded(ctx, x + 1, y + 20, 9, 7, 3, c);
		rounded(ctx, x + 15, y + 17, 9, 7, 3, c);
		fill(ctx, x + 8, y + 5, x + 10, y + 23, c);
		fill(ctx, x + 22, y + 2, x + 24, y + 20, c);
		fill(ctx, x + 8, y + 5, x + 16, y + 9, c);
		fill(ctx, x + 16, y + 3, x + 24, y + 7, c);
	}

	public static void magnifier(GuiGraphicsExtractor ctx, int x, int y) {
		ring(ctx, x, y, 7, 7, 3, 1, 0xE8FFFFFF);
		fill(ctx, x + 6, y + 6, x + 8, y + 8, 0xE8FFFFFF);
		fill(ctx, x + 8, y + 8, x + 9, y + 9, 0xE8FFFFFF);
	}

	public static void crystalTrack(GuiGraphicsExtractor ctx, int x, int y, int w) {
		rounded(ctx, x, y, w, 6, 3, 0x30FFFFFF);
		ring(ctx, x, y, w, 6, 3, 1, 0x78FFFFFF);
	}

	public static void crystalFill(GuiGraphicsExtractor ctx, int x, int y, int w) {
		if (w < 6) w = 6;
		int n = Math.max(1, Math.min(6, w / 8));
		for (int i = 0; i < n; i++) {
			int x1 = x + w * i / n, x2 = x + w * (i + 1) / n;
			float k = n == 1 ? 1f : i / (float) (n - 1);
			int c = lerp(0xF0000000 | crAccent, 0xFFFFFFFF, k);
			if (i == 0 || i == n - 1) rounded(ctx, x1, y, x2 - x1, 6, 3, c);
			else ctx.fill(x1, y, x2, y + 6, a(c));
		}
		fill(ctx, x + 3, y + 1, x + w - 3, y + 2, 0x66FFFFFF);
	}

	public static void crystalKnob(GuiGraphicsExtractor ctx, int cx, int cy) {
		rounded(ctx, cx - 8, cy - 8, 16, 16, 8, 0x22FFFFFF);
		rounded(ctx, cx - 5, cy - 5, 10, 10, 5, 0xFFFFFFFF);
		rounded(ctx, cx - 2, cy - 2, 4, 4, 2, 0xFF000000 | crAccent);
	}

	// ------------------------------------------------------------------ icons
	public static void triangleRight(GuiGraphicsExtractor ctx, int x, int cy, int halfH, int len) {
		for (int dy = -halfH; dy <= halfH; dy++) {
			int w = (int) Math.round(len * (1.0 - Math.abs(dy) / (double) (halfH + 1)));
			fill(ctx, x, cy + dy, x + w, cy + dy + 1, 0xFFFFFFFF);
		}
	}

	public static void triangleLeft(GuiGraphicsExtractor ctx, int xRight, int cy, int halfH, int len) {
		for (int dy = -halfH; dy <= halfH; dy++) {
			int w = (int) Math.round(len * (1.0 - Math.abs(dy) / (double) (halfH + 1)));
			fill(ctx, xRight - w, cy + dy, xRight, cy + dy + 1, 0xFFFFFFFF);
		}
	}
}
