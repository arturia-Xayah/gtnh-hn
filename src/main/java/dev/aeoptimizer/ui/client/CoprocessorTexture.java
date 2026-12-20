package dev.aeoptimizer.ui.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.client.FMLClientHandler;

/** Flatten the AE base and HN inlay at resource reload, so cutout/mipmap rendering cannot expose holes. */
public final class CoprocessorTexture extends TextureAtlasSprite {

    private final ResourceLocation overlay;
    private static final ResourceLocation BASE = new ResourceLocation(
        "appliedenergistics2",
        "textures/blocks/BlockCraftingFitSolid.png");

    public CoprocessorTexture(String name) {
        super(name + "_opaque");
        ResourceLocation id = new ResourceLocation(name);
        overlay = new ResourceLocation(id.getResourceDomain(), "textures/blocks/" + id.getResourcePath() + ".png");
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    @Override
    public boolean load(IResourceManager manager, ResourceLocation location) {
        try (InputStream base = manager.getResource(BASE)
            .getInputStream();
            InputStream top = manager.getResource(overlay)
                .getInputStream()) {
            BufferedImage a = ImageIO.read(base), b = ImageIO.read(top);
            if (a == null || b == null || a.getWidth() != a.getHeight() || b.getWidth() != b.getHeight())
                throw new IOException("Expected square coprocessor textures");
            BufferedImage[] mipmaps = new BufferedImage[32 - Integer.numberOfLeadingZeros(b.getWidth())];
            mipmaps[0] = flatten(a, b);
            loadSprite(mipmaps, null, false);
            return false;
        } catch (IOException e) {
            FMLClientHandler.instance()
                .trackBrokenTexture(overlay, e.getMessage());
            return true;
        }
    }

    public static BufferedImage flatten(BufferedImage base, BufferedImage top) {
        BufferedImage result = new BufferedImage(top.getWidth(), top.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < result.getHeight(); y++) for (int x = 0; x < result.getWidth(); x++) {
            int a = base.getRGB(x * base.getWidth() / result.getWidth(), y * base.getHeight() / result.getHeight());
            int b = top.getRGB(x, y), opacity = b >>> 24;
            int color = 0xFF000000;
            for (int shift = 0; shift <= 16; shift += 8)
                color |= (((b >>> shift & 255) * opacity + (a >>> shift & 255) * (255 - opacity) + 127) / 255) << shift;
            result.setRGB(x, y, color);
        }
        return result;
    }
}
