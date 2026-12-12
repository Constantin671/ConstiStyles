package dev.consti.styles.client;

import dev.consti.styles.core.BurstParticle;
import dev.consti.styles.core.Config;
import dev.consti.styles.core.KillEffect;
import dev.consti.styles.core.KillTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Erkennt eigene Kills aus den Daten, die der Client ohnehin bekommt, und spielt lokale Effekte ab. */
public final class KillEffects {
	private static final class Running {
		KillEffect effect;
		ParticleOptions particle;
		double x, y, z, height;
		float size;
		int age, total;
	}

	private final KillTracker<LivingEntity> tracker = new KillTracker<>();
	private final List<Running> running = new ArrayList<>();
	private final Random random = new Random();
	private ClientLevel level;
	private long ticks;

	void hit(Entity entity) {
		if (accepts(entity)) tracker.hit(entity.getId(), ticks);
	}

	void damage(int targetId, int causeId) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || causeId < 0) return;
		if (causeId != client.player.getId()) {
			tracker.claimedByOther(targetId);
			return;
		}
		Entity target = client.level.getEntity(targetId);
		if (target != null) hit(target);
	}

	private boolean accepts(Entity entity) {
		Config.Kill settings = ConstiStylesClient.store().config().kill;
		if (!settings.enabled || !(entity instanceof LivingEntity) || entity == Minecraft.getInstance().player) return false;
		return !settings.playersOnly || entity instanceof Player;
	}

	void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			tracker.clear();
			running.clear();
		}
		if (level == null || client.isPaused()) return;
		ticks++;
		tracker.tick(ticks, this::status, target -> {
			Config.Kill settings = ConstiStylesClient.store().config().kill;
			if (settings.enabled) start(settings.selected, target.getX(), target.getY(), target.getZ(), target.getBbHeight());
		});
		Iterator<Running> it = running.iterator();
		while (it.hasNext()) {
			Running r = it.next();
			for (KillEffect.Point p : r.effect.points(r.age, r.total, r.size, r.height, random)) {
				level.addParticle(r.particle, r.x + p.x(), r.y + p.y(), r.z + p.z(), p.vx(), p.vy(), p.vz());
			}
			if (++r.age >= r.total) it.remove();
		}
	}

	private KillTracker.Status<LivingEntity> status(int id) {
		if (!(level.getEntity(id) instanceof LivingEntity living)) {
			return new KillTracker.Status<>(KillTracker.State.GONE, null);
		}
		return new KillTracker.Status<>(living.isDeadOrDying() ? KillTracker.State.DEAD : KillTracker.State.ALIVE, living);
	}

	private void start(KillEffect effect, double x, double y, double z, double height) {
		Config.Kill settings = ConstiStylesClient.store().config().kill;
		Config.Look look = settings.look(effect);
		Running r = new Running();
		r.effect = effect;
		r.particle = effect == KillEffect.BURST ? burst(settings.burstParticle, look) : dust(look);
		r.x = x;
		r.y = y;
		r.z = z;
		r.height = height;
		r.size = look.size;
		r.total = effect.ticks(look.duration);
		if (running.size() >= 8) running.remove(0);
		running.add(r);
		if (settings.sound) {
			level.playLocalSound(x, y, z,
					effect == KillEffect.LIGHTNING ? SoundEvents.LIGHTNING_BOLT_THUNDER : SoundEvents.FIREWORK_ROCKET_BLAST,
					SoundSource.PLAYERS, 0.7f, 1.0f, false);
		}
	}

	private static ParticleOptions dust(Config.Look look) {
		return new DustParticleOptions(look.color, Math.min(4f, 1.2f * look.size));
	}

	private static ParticleOptions burst(BurstParticle choice, Config.Look look) {
		return switch (choice) {
			case DUST -> dust(look);
			case END_ROD -> ParticleTypes.END_ROD;
			case FLAME -> ParticleTypes.FLAME;
			case SOUL_FLAME -> ParticleTypes.SOUL_FIRE_FLAME;
			case SPARK -> ParticleTypes.ELECTRIC_SPARK;
			case CRIT -> ParticleTypes.CRIT;
			case TOTEM -> ParticleTypes.TOTEM_OF_UNDYING;
		};
	}

	/** Testeffekt vier Bloecke vor dem Spieler; false ausserhalb einer Welt. */
	public boolean preview() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) return false;
		if (client.level != level) {
			level = client.level;
			running.clear();
			tracker.clear();
		}
		Vec3 look = client.player.getLookAngle();
		double length = Math.max(0.01, Math.hypot(look.x, look.z));
		start(ConstiStylesClient.store().config().kill.selected,
				client.player.getX() + look.x / length * 4, client.player.getY(),
				client.player.getZ() + look.z / length * 4, 1.8);
		return true;
	}
}
