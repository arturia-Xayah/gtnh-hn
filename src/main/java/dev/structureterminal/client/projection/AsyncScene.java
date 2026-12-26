package dev.structureterminal.client.projection;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import dev.structureterminal.projection.PortalBakes;
import dev.structureterminal.projection.PortalMesh;

/** Lives for one source gate generation. World and rendering APIs are used on the client thread only. */
final class AsyncScene implements PortalBakes.Output<AsyncScene.Input, PortalMesh.Part[]> {

    private static final boolean[] CUBES = cubes();
    private static final PortalBakes<Input, PortalMesh.Part[]> QUEUE = new PortalBakes<>(1, 16, System::nanoTime);

    // Restrict direct quads to standard untinted, non-emissive, opaque vanilla cubes.
    private static boolean[] cubes() {
        boolean[] result = new boolean[4096];
        Block[] blocks = { Blocks.stone, Blocks.cobblestone, Blocks.bedrock, Blocks.planks, Blocks.sand, Blocks.gravel,
            Blocks.netherrack, Blocks.end_stone, Blocks.stonebrick, Blocks.brick_block, Blocks.mossy_cobblestone,
            Blocks.obsidian, Blocks.nether_brick, Blocks.coal_ore, Blocks.iron_ore, Blocks.gold_ore,
            Blocks.redstone_block, Blocks.iron_block, Blocks.gold_block, Blocks.diamond_block };
        for (Block block : blocks) {
            int id = Block.getIdFromBlock(block);
            if (id > 0 && id < result.length
                && block.getRenderType() == 0
                && block.isOpaqueCube()
                && block.getLightValue() == 0
                && block.getRenderBlockPass() == 0) result[id] = true;
        }
        return result;
    }

    static final class Input {

        // Packed samples are immutable: full replies own their array and TerrainDelta.apply clones before writing.
        final int[] cells;
        final boolean smooth;
        final SceneTerrain renderer;

        Input(SceneTerrain terrain) {
            cells = terrain.blocks;
            smooth = Minecraft.isAmbientOcclusionEnabled();
            renderer = terrain;
        }

        static PortalMesh.Part[] build(Input input, int mask) {
            return PortalMesh.build(input.cells, CUBES, mask, input.smooth);
        }
    }

    final PortalLists lists = new PortalLists();
    private final PortalBakes<Input, PortalMesh.Part[]>.Lane lane = QUEUE.open(Input::build, this);
    boolean failed;

    void update(SceneTerrain terrain, SceneTerrain previous, int[] delta) {
        int mask = terrain.changed(previous, delta);
        if (mask != 0) lane.offer(new Input(terrain), mask);
    }

    static void pump() {
        QUEUE.pump(1_000_000L);
    }

    @Override
    public void stage(Input source, PortalMesh.Part[] data, int section) {
        PortalMesh.Part part = data[section];
        if (part.empty()) {
            lists.stage(section, true, null);
            return;
        }
        int shader = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int mode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushClientAttrib(GL11.GL_CLIENT_VERTEX_ARRAY_BIT | GL11.GL_CLIENT_PIXEL_STORE_BIT);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL20.glUseProgram(0);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            lists.stage(section, false, pass -> source.renderer.submit(part, pass));
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(mode);
            GL11.glPopClientAttrib();
            GL11.glPopAttrib();
            GL20.glUseProgram(shader);
        }
    }

    @Override
    public void publish(Input input, int mask) {
        lists.publish(mask);
    }

    @Override
    public void fail(RuntimeException error) {
        failed = true;
        dispose();
        cpw.mods.fml.common.FMLLog.log(
            org.apache.logging.log4j.Level.WARN,
            error,
            "Portal mesh job failed. Reverting this portal to synchronous terrain.");
    }

    void dispose() {
        lane.close();
        lists.dispose();
    }
}
