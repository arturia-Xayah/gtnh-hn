package dev.aeoptimizer.crafting;

import static org.junit.Assert.*;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.junit.Test;

import dev.aeoptimizer.ui.client.CoprocessorTexture;

public class CoprocessorTextureTest {

    @Test
    public void allTierInlaysFlattenWithoutTransparentPixelsAndKeepTheirOpaqueGlyphs() throws Exception {
        BufferedImage base = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) base.setRGB(x, y, 0xFF686868);
        for (int count : new int[] { 16384, 65536, 262144, 1048576 }) {
            try (InputStream source = getClass()
                .getResourceAsStream("/assets/aeorderoptimizer/textures/blocks/coprocessor/" + count + "_fit.png")) {
                assertNotNull(source);
                BufferedImage overlay = ImageIO.read(source);
                BufferedImage result = CoprocessorTexture.flatten(base, overlay);
                int transparent = 0;
                for (int y = 0; y < overlay.getHeight(); y++) for (int x = 0; x < overlay.getWidth(); x++) {
                    int old = overlay.getRGB(x, y), pixel = result.getRGB(x, y);
                    assertEquals(255, pixel >>> 24);
                    if (old >>> 24 == 255) assertEquals(old, pixel);
                    else {
                        transparent++;
                        assertEquals(0xFF686868, pixel);
                    }
                }
                assertTrue("fixture contains holes for tier " + count, transparent > 0);
            }
        }
    }
}
