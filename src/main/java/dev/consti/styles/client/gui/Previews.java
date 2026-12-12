package dev.consti.styles.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.consti.styles.client.ConstiStylesClient;
import dev.consti.styles.core.PackSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Laedt Vorschaubilder direkt aus den Packs; begrenzter Zwischenspeicher. */
final class Previews {
	private static final int LIMIT = 48;

	private record Image(Identifier id, int width, int height) {
	}

	private final Map<String, Image> cache = new LinkedHashMap<>(16, 0.75f, true);
	private int counter;

	/** Zeichnet die Textur eingepasst in ein Quadrat. false, wenn sie nicht ladbar ist. */
	boolean draw(GuiGraphicsExtractor graphics, PackSource pack, String texture, int x, int y, int box) {
		Image image = load(pack, texture);
		if (image == null) return false;
		// Animierte Texturen sind hohe Streifen: nur das erste Bild zeigen.
		int height = image.height > image.width && image.height % image.width == 0 ? image.width : image.height;
		float scale = Math.min((float) box / image.width, (float) box / height);
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + (box - image.width * scale) / 2f, y + (box - height * scale) / 2f);
		graphics.pose().scale(scale);
		graphics.blit(RenderPipelines.GUI_TEXTURED, image.id, 0, 0, 0, 0, image.width, height, image.width, image.height);
		graphics.pose().popMatrix();
		return true;
	}

	private Image load(PackSource pack, String texture) {
		String key = pack.name() + "|" + texture;
		if (cache.containsKey(key)) return cache.get(key);
		Image result = null;
		try {
			byte[] data = pack.read(texture);
			if (data != null) {
				NativeImage pixels = NativeImage.read(new ByteArrayInputStream(data));
				int width = pixels.getWidth();
				int height = pixels.getHeight();
				Identifier id = Identifier.fromNamespaceAndPath(ConstiStylesClient.ID, "preview/" + counter++);
				Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, pixels));
				result = new Image(id, width, height);
			}
		} catch (Exception e) {
			ConstiStylesClient.LOGGER.warn("Keine Vorschau fuer {}: {}", key, e.getMessage());
		}
		cache.put(key, result);
		Iterator<Image> oldest = cache.values().iterator();
		while (cache.size() > LIMIT && oldest.hasNext()) {
			release(oldest.next());
			oldest.remove();
		}
		return result;
	}

	void clear() {
		cache.values().forEach(Previews::release);
		cache.clear();
	}

	private static void release(Image image) {
		if (image != null) Minecraft.getInstance().getTextureManager().release(image.id);
	}
}
