package dev.consti.styles.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.consti.styles.client.gui.ConstiScreen;
import dev.consti.styles.core.ConfigStore;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConstiStylesClient implements ClientModInitializer {
	public static final String ID = "consti_styles";
	public static final Logger LOGGER = LoggerFactory.getLogger("Consti Styles");
	private static final byte TOTEM_EVENT = 35;

	private static ConfigStore store;
	private static KeyMapping menuKey;
	private static final TotemPop TOTEM = new TotemPop();
	private static final KillEffects KILLS = new KillEffects();
	private static MixerService mixer;

	@Override
	public void onInitializeClient() {
		store = new ConfigStore(FabricLoader.getInstance().getConfigDir().resolve("consti-styles"), LOGGER::warn);
		mixer = new MixerService(FabricLoader.getInstance().getGameDir().resolve("resourcepacks"));

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.consti_styles.open_menu",
				InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				client.gui.setScreen(new ConstiScreen(null));
			}
			guard("Kill-Effekte", () -> KILLS.tick(client));
			guard("Totem", TOTEM::tick);
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && player == Minecraft.getInstance().player && !player.isSpectator()) {
				KILLS.hit(entity);
			}
			return InteractionResult.PASS;
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "totem_pop"),
				(graphics, delta) -> guard("Totem-Anzeige", () -> TOTEM.renderHud(graphics)));
	}

	/** true = Vanilla-Verarbeitung unterdruecken. */
	public static boolean onEntityEvent(ClientboundEntityEventPacket packet) {
		Minecraft client = Minecraft.getInstance();
		if (packet.getEventId() != TOTEM_EVENT || client.level == null || !store.config().totem.enabled) return false;
		try {
			Entity entity = packet.getEntity(client.level);
			if (entity == null) return false;
			return TOTEM.pop(client, entity);
		} catch (RuntimeException e) {
			LOGGER.error("Totem-Animation fehlgeschlagen", e);
			return false;
		}
	}

	public static void onDamage(int targetId, int causeId) {
		guard("Schadensereignis", () -> KILLS.damage(targetId, causeId));
	}

	private static void guard(String what, Runnable action) {
		try {
			action.run();
		} catch (RuntimeException e) {
			LOGGER.error("Fehler in: {}", what, e);
		}
	}

	public static ConfigStore store() {
		return store;
	}

	public static KeyMapping menuKey() {
		return menuKey;
	}

	public static TotemPop totem() {
		return TOTEM;
	}

	public static KillEffects kills() {
		return KILLS;
	}

	public static MixerService mixer() {
		return mixer;
	}
}
