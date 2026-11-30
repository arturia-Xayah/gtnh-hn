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

/** Native GT casing and energy-port overlays; cyan input, amber output. No client-only resources in server code. */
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

    private static void color(boolean input, float shade) {
        Tessellator.instance
            .setColorOpaque_F((input ? .35f : 1f) * shade, (input ? .85f : .65f) * shade, (input ? 1f : .25f) * shade);
    }

    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int model, RenderBlocks r) {
        r.renderStandardBlock(block, x, y, z);
        TileEntity t = world.getTileEntity(x, y, z);
        ForgeDirection side = t instanceof WirelessTile ? ((WirelessTile) t).front : ForgeDirection.NORTH;
        boolean input = !(t instanceof WirelessTile) || ((WirelessTile) t).input;
        if (r.renderAllFaces || block
            .shouldSideBeRendered(world, x + side.offsetX, y + side.offsetY, z + side.offsetZ, side.ordinal())) {
            boolean ao = r.enableAO;
            r.enableAO = false;
            Tessellator.instance.setBrightness(
                block.getMixedBrightnessForBlock(world, x + side.offsetX, y + side.offsetY, z + side.offsetZ));
            color(
                input,
                side == ForgeDirection.DOWN ? .5f : side == ForgeDirection.UP ? 1f : side.offsetZ != 0 ? .8f : .6f);
            face(
                r,
                block,
                side.ordinal(),
                x + side.offsetX * .001,
                y + side.offsetY * .001,
                z + side.offsetZ * .001,
                input ? WirelessBlock.INSTANCE.inputIcon : WirelessBlock.INSTANCE.outputIcon);
            r.enableAO = ao;
        }
        return true;
    }

    public void renderInventoryBlock(Block block, int meta, int model, RenderBlocks r) {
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
        Tessellator.instance.startDrawingQuads();
        Tessellator.instance.setNormal(0, 0, 1);
        color(true, 1);
        face(r, block, 3, 0, 0, .001, WirelessBlock.INSTANCE.inputIcon);
        Tessellator.instance.draw();
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
