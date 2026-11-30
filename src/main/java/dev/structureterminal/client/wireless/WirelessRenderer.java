package dev.structureterminal.client.wireless;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import dev.structureterminal.wireless.WirelessBlock;
import dev.structureterminal.wireless.WirelessTile;

/** Full-face HN textures; world lighting and ambient occlusion follow standard block rendering. */
public final class WirelessRenderer implements ISimpleBlockRenderingHandler {

    public static void register() {
        WirelessBlock.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new WirelessRenderer());
    }

    public int getRenderId() {
        return WirelessBlock.renderId;
    }

    public boolean shouldRender3DInInventory(int model) {
        return true;
    }

    private static void face(RenderBlocks r, Block b, int side, double x, double y, double z, IIcon icon) {
        switch (side) {
            case 0:
                r.renderFaceYNeg(b, x, y, z, icon);
                break;
            case 1:
                r.renderFaceYPos(b, x, y, z, icon);
                break;
            case 2:
                r.renderFaceZNeg(b, x, y, z, icon);
                break;
            case 3:
                r.renderFaceZPos(b, x, y, z, icon);
                break;
            case 4:
                r.renderFaceXNeg(b, x, y, z, icon);
                break;
            case 5:
                r.renderFaceXPos(b, x, y, z, icon);
                break;
            default:
                break;
        }
    }

    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int model, RenderBlocks r) {
        TileEntity tile = world.getTileEntity(x, y, z);
        ForgeDirection front = tile instanceof WirelessTile ? ((WirelessTile) tile).front : ForgeDirection.SOUTH;
        int[] previous = orientPanels(r, front);
        try {
            return r.renderStandardBlock(block, x, y, z);
        } finally {
            restorePanels(r, previous);
        }
    }

    /** Run all four casing panels along the port axis, including vertical placements. */
    private static int[] orientPanels(RenderBlocks r, ForgeDirection front) {
        int[] previous = { r.uvRotateBottom, r.uvRotateTop, r.uvRotateNorth, r.uvRotateSouth, r.uvRotateEast,
            r.uvRotateWest };
        r.uvRotateBottom = r.uvRotateTop = front.offsetZ != 0 ? 1 : 0;
        r.uvRotateNorth = r.uvRotateSouth = r.uvRotateEast = r.uvRotateWest = front.offsetY != 0 ? 1 : 0;
        return previous;
    }

    private static void restorePanels(RenderBlocks r, int[] previous) {
        r.uvRotateBottom = previous[0];
        r.uvRotateTop = previous[1];
        r.uvRotateNorth = previous[2];
        r.uvRotateSouth = previous[3];
        r.uvRotateEast = previous[4];
        r.uvRotateWest = previous[5];
    }

    public void renderInventoryBlock(Block block, int meta, int model, RenderBlocks r) {
        int[] previous = orientPanels(r, ForgeDirection.SOUTH);
        try {
            renderInventoryFaces(block, meta, r);
        } finally {
            restorePanels(r, previous);
        }
    }

    private static void renderInventoryFaces(Block block, int meta, RenderBlocks r) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glRotatef(90, 0, 1, 0);
        GL11.glTranslatef(-.5f, -.5f, -.5f);
        r.setRenderBounds(0, 0, 0, 1, 1, 1);
        for (int i = 0; i < 6; i++) {
            ForgeDirection n = ForgeDirection.getOrientation(i);
            Tessellator.instance.startDrawingQuads();
            Tessellator.instance.setNormal(n.offsetX, n.offsetY, n.offsetZ);
            Tessellator.instance.setColorOpaque_F(1, 1, 1);
            face(r, block, i, 0, 0, 0, block.getIcon(i, meta));
            Tessellator.instance.draw();
        }
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
