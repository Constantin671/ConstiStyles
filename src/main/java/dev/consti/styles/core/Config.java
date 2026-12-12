package dev.consti.styles.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Alle gespeicherten Einstellungen. {@link #sanitize()} repariert fehlende oder ungueltige Werte. */
public final class Config {
	public boolean uiAnimations = true;
	/** Akzentfarbe des Menues. */
	public int accentColor = 0xFF8C1A;
	public Totem totem = new Totem();
	public Kill kill = new Kill();
	public Mixer mixer = new Mixer();

	public static final class Totem {
		public boolean enabled = true;
		public boolean replaceVanilla = true;
		public TotemStyle style = TotemStyle.SPIN;
		public int color = 0xFF8C1A;
		public float size = 1.0f;
		public float speed = 1.0f;
		public boolean particles = true;
		public boolean worldParticles = true;
		public TotemSound sound = TotemSound.TOTEM;
		public float volume = 0.8f;
	}

	public static final class Kill {
		public boolean enabled = true;
		public boolean playersOnly = false;
		public boolean sound = false;
		public KillEffect selected = KillEffect.ORANGE_SHOCKWAVE;
		public BurstParticle burstParticle = BurstParticle.DUST;
		public Map<KillEffect, Look> looks = new EnumMap<>(KillEffect.class);

		public Look look(KillEffect effect) {
			return looks.computeIfAbsent(effect, KillEffect::defaultLook);
		}
	}

	public static final class Look {
		public int color;
		public float size = 1.0f;
		public float duration = 1.0f;

		public Look() {
		}

		public Look(int color) {
			this.color = color;
		}
	}

	public static final class Mixer {
		/** Dateinamen der Packs, erster Eintrag hat die hoechste Prioritaet. */
		public List<String> order = new ArrayList<>();
		public List<String> enabled = new ArrayList<>();
		/** Texturpfad -> Pack, aus dem genau diese Textur kommt. */
		public Map<String, String> overrides = new LinkedHashMap<>();
	}

	public Config sanitize() {
		accentColor &= 0xFFFFFF;
		if (totem == null) totem = new Totem();
		if (kill == null) kill = new Kill();
		if (mixer == null) mixer = new Mixer();
		if (totem.style == null) totem.style = TotemStyle.SPIN;
		if (totem.sound == null) totem.sound = TotemSound.TOTEM;
		totem.color &= 0xFFFFFF;
		totem.size = clamp(totem.size, 0.4f, 2.5f);
		totem.speed = clamp(totem.speed, 0.4f, 2.5f);
		totem.volume = clamp(totem.volume, 0f, 1f);
		if (kill.selected == null) kill.selected = KillEffect.ORANGE_SHOCKWAVE;
		if (kill.burstParticle == null) kill.burstParticle = BurstParticle.DUST;
		Map<KillEffect, Look> looks = new EnumMap<>(KillEffect.class);
		if (kill.looks != null) {
			kill.looks.forEach((effect, look) -> {
				if (effect == null || look == null) return;
				look.color &= 0xFFFFFF;
				look.size = clamp(look.size, 0.3f, 3f);
				look.duration = clamp(look.duration, 0.3f, 3f);
				looks.put(effect, look);
			});
		}
		kill.looks = looks;
		if (mixer.order == null) mixer.order = new ArrayList<>();
		if (mixer.enabled == null) mixer.enabled = new ArrayList<>();
		if (mixer.overrides == null) mixer.overrides = new LinkedHashMap<>();
		mixer.order.removeIf(s -> s == null);
		mixer.enabled.removeIf(s -> s == null);
		mixer.overrides.values().removeIf(s -> s == null);
		return this;
	}

	static float clamp(float v, float min, float max) {
		if (Float.isNaN(v)) return min;
		return Math.max(min, Math.min(max, v));
	}
}
