package dev.consti.styles.core;

public enum BurstParticle {
	DUST("Farbstaub"), END_ROD("End-Stab"), FLAME("Flamme"), SOUL_FLAME("Seelenflamme"),
	SPARK("Funken"), CRIT("Krit"), TOTEM("Totem");

	public final String label;

	BurstParticle(String label) {
		this.label = label;
	}
}
