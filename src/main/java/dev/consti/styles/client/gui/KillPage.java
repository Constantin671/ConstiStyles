package dev.consti.styles.client.gui;

import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.BurstParticle;
import dev.consti.styles.core.Config;
import dev.consti.styles.core.KillEffect;

final class KillPage implements Page {
	private String hint = "";

	@Override
	public int render(Ui ui, int x, int y, int w, int h, int scroll) {
		Config.Kill s = ConstiStylesClient.store().config().kill;
		int top = y - scroll;
		int cy = top;
		ui.toggle("kill.enabled", x, cy, w, "Kill Effects", s.enabled, () -> s.enabled = !s.enabled);
		cy += 18;
		ui.toggle("kill.players", x, cy, w, "Nur bei Spielern", s.playersOnly, () -> s.playersOnly = !s.playersOnly);
		cy += 18;
		ui.toggle("kill.sound", x, cy, w, "Sound beim Kill", s.sound, () -> s.sound = !s.sound);
		cy += 20;
		int bw = (w - 8) / 3;
		KillEffect[] effects = KillEffect.values();
		for (int i = 0; i < effects.length; i++) {
			KillEffect effect = effects[i];
			ui.button("kill." + effect, x + (i % 3) * (bw + 4), cy + (i / 3) * 20, bw, 16, effect.label,
					s.selected == effect, () -> s.selected = effect);
		}
		cy += 46;
		Config.Look look = s.look(s.selected);
		ui.slider(x, cy, w, "Größe", look.size, 0.3f, 3f, TotemPage.format(look.size), v -> look.size = (float) v);
		cy += 22;
		ui.slider(x, cy, w, "Dauer", look.duration, 0.3f, 3f, TotemPage.format(look.duration), v -> look.duration = (float) v);
		cy += 24;
		cy += ColorPicker.draw(ui, x, cy, w, "Farbe", look.color, c -> look.color = c) + 6;
		if (s.selected == KillEffect.BURST) {
			ui.button("kill.particle", x, cy, w, 16, "Partikel: " + s.burstParticle.label, false, () -> s.burstParticle =
					BurstParticle.values()[(s.burstParticle.ordinal() + 1) % BurstParticle.values().length]);
			cy += 20;
		}
		ui.button("kill.test", x, cy, w, 18, "Effekt testen (schließt das Menü)", false, () -> {
			if (ConstiStylesClient.kills().preview()) {
				net.minecraft.client.Minecraft.getInstance().gui.setScreen(null);
			} else {
				hint = "Testen geht nur innerhalb einer Welt.";
			}
		});
		cy += 22;
		ui.text(ui.fit(hint, w), x, cy, Theme.accent);
		cy += 12;
		return cy - top;
	}
}
