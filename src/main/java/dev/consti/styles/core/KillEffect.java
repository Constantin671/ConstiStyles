package dev.consti.styles.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Kill-Effekte als reine Geometrie: pro Tick eine Liste von Partikelpunkten relativ zum Ziel. */
public enum KillEffect {
	RED_SHOCKWAVE("Schock Rot", 0xFF2A2A),
	ORANGE_SHOCKWAVE("Schock Orange", 0xFF8C1A),
	RING("Ring", 0xFFB347),
	MINIMAL("Minimal", 0xFFFFFF),
	LIGHTNING("Blitz", 0x9FD8FF),
	BURST("Partikel-Burst", 0xFF6A00);

	public final String label;
	private final int defaultColor;

	KillEffect(String label, int defaultColor) {
		this.label = label;
		this.defaultColor = defaultColor;
	}

	Config.Look defaultLook() {
		return new Config.Look(defaultColor);
	}

	public record Point(double x, double y, double z, double vx, double vy, double vz) {
	}

	/** Laufzeit in Ticks bei Dauer-Faktor 1. */
	public int ticks(float duration) {
		int base = switch (this) {
			case MINIMAL -> 4;
			case LIGHTNING -> 8;
			case BURST -> 6;
			case RING -> 24;
			default -> 14;
		};
		return Math.max(1, Math.round(base * duration));
	}

	public List<Point> points(int tick, int total, float size, double height, Random random) {
		List<Point> out = new ArrayList<>();
		double t = (tick + 1) / (double) total;
		switch (this) {
			case RED_SHOCKWAVE, ORANGE_SHOCKWAVE -> ring(out, 0.3 + 3.2 * size * t, 0.1, (int) (24 + 48 * t * size));
			case RING -> {
				ring(out, 0.9 * size, height * t, (int) (20 * size) + 8);
				ring(out, 0.9 * size, height * (1 - t), (int) (20 * size) + 8);
			}
			case MINIMAL -> {
				for (int i = 0; i < 3; i++) {
					out.add(new Point(spread(random, 0.35 * size), random.nextDouble() * height, spread(random, 0.35 * size), 0, 0.02, 0));
				}
			}
			case LIGHTNING -> {
				if (tick % 2 == 0) bolt(out, size, random);
			}
			case BURST -> {
				int count = (int) (14 * size) + 6;
				for (int i = 0; i < count; i++) {
					double yaw = random.nextDouble() * Math.PI * 2;
					double pitch = (random.nextDouble() - 0.35) * Math.PI;
					double speed = (0.12 + random.nextDouble() * 0.22) * size;
					out.add(new Point(0, height / 2, 0, Math.cos(yaw) * Math.cos(pitch) * speed,
							Math.sin(pitch) * speed, Math.sin(yaw) * Math.cos(pitch) * speed));
				}
			}
		}
		return out;
	}

	private static void ring(List<Point> out, double radius, double y, int count) {
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * i / count;
			out.add(new Point(Math.cos(a) * radius, y, Math.sin(a) * radius, 0, 0, 0));
		}
	}

	private static void bolt(List<Point> out, float size, Random random) {
		double x = 0;
		double z = 0;
		double top = 6.0 * size;
		double segment = top / 10;
		for (int i = 0; i < 10; i++) {
			double nx = i == 9 ? 0 : spread(random, 0.45 * size);
			double nz = i == 9 ? 0 : spread(random, 0.45 * size);
			double y = top - i * segment;
			for (int j = 0; j < 5; j++) {
				double f = j / 5.0;
				out.add(new Point(x + (nx - x) * f, y - segment * f, z + (nz - z) * f, 0, 0, 0));
			}
			x = nx;
			z = nz;
		}
	}

	private static double spread(Random random, double amount) {
		return (random.nextDouble() * 2 - 1) * amount;
	}
}
