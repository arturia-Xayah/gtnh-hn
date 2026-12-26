package dev.structureterminal.client.projection;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import com.mojang.authlib.GameProfile;

import dev.structureterminal.projection.PortalLens;
import dev.structureterminal.projection.Projection;
import dev.structureterminal.projection.SceneQuality;
import dev.structureterminal.projection.TerrainDelta;

/** Single non-recursive off-screen view. Never swaps Minecraft's world, camera or chunk renderer. */
final class SceneImage {

    private Framebuffer image;
    private final SceneOptics optics = new SceneOptics();
    private int mesh;
    private SceneTerrain terrain;
    private boolean dirty;
    private NBTTagCompound view;
    private Map<Integer, EntityLivingBase> actors = new HashMap<>();
    long revision;
    boolean rendered, needsFrame;

    private LiveWindow window;
    private SceneSections sections;
    private AsyncScene async;
    private Map<Integer, SceneMotion> motion;
    private SceneQuality.Clock clock;
    private PortalLens lens;

    boolean experimental() {
        return window != null;
    }

    void accept(NBTTagCompound reply, boolean live, long tick) {
        if (live && window == null) {
            window = new LiveWindow();
            clock = new SceneQuality.Clock();
            if (dev.structureterminal.TerminalConfig.asyncPortalMeshes) async = new AsyncScene();
            else sections = new SceneSections();
            motion = new HashMap<>();
        }
        NBTTagCompound next = reply.getCompoundTag("view");
        long id = reply.getLong("revision");
        boolean metadata = view == null || !next.getTag("machines")
            .equals(view.getTag("machines")) || next.getInteger("biome") != view.getInteger("biome");
        if (id != revision || metadata) {
            int[] cells = terrain == null ? null : terrain.blocks;
            int[] delta = null;
            if (live && reply.hasKey("terrainDeltaV1")) {
                delta = reply.getIntArray("terrainDeltaV1");
                cells = TerrainDelta.apply(cells, revision, reply.getLong("baseRevision"), delta);
                if (cells == null) {
                    reset();
                    return;
                }
            } else if (reply.hasKey("terrain")) cells = reply.getIntArray("terrain");
            else if (live && id != revision) cells = null;
            if (live && async == null) sections.invalidate(metadata ? null : delta);
            if (cells == null || cells.length != dev.structureterminal.projection.SceneView.VOLUME) {
                reset();
                return;
            }
            SceneTerrain previous = terrain;
            terrain = new SceneTerrain(cells, next, async == null ? null : previous);
            if (async != null) async.update(terrain, previous, delta);
            dirty = true;
        }
        revision = id;
        view = next;
        Map<Integer, EntityLivingBase> nextActors = new HashMap<>();
        NBTTagList list = next.getTagList("actors", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound n = list.getCompoundTagAt(i);
            String kind = n.getString("kind");
            Minecraft mc = Minecraft.getMinecraft();
            int entityId = n.getInteger("id");
            EntityLivingBase actor = actors.get(entityId);
            if (live && actor != null) {
                boolean same = "@player".equals(kind) ? actor instanceof EntityOtherPlayerMP && actor.getUniqueID()
                    .toString()
                    .equals(n.getString("uuid")) : kind.equals(EntityList.getEntityString(actor));
                if (!same) actor = null;
            }
            if (actor == null) {
                if (live) motion.remove(entityId);
                Entity e;
                if ("@player".equals(kind)) e = new EntityOtherPlayerMP(
                    mc.theWorld,
                    new GameProfile(UUID.fromString(n.getString("uuid")), n.getString("name")));
                else e = EntityList.createEntityByName(kind, mc.theWorld);
                if (!(e instanceof EntityLivingBase)) continue;
                actor = (EntityLivingBase) e;
            }
            if (live) motion.computeIfAbsent(entityId, ignored -> new SceneMotion())
                .sample(n, tick);
            actor.setPosition(n.getFloat("x"), n.getFloat("y"), n.getFloat("z"));
            actor.prevRenderYawOffset = actor.renderYawOffset = actor.prevRotationYaw = actor.rotationYaw = n
                .getFloat("yaw");
            actor.prevRotationYawHead = actor.rotationYawHead = n.getFloat("head");
            actor.limbSwing = n.getFloat("swing");
            actor.prevLimbSwingAmount = actor.limbSwingAmount = n.getFloat("amount");
            nextActors.put(entityId, actor);
        }
        actors = nextActors;
        if (live) motion.keySet()
            .retainAll(actors.keySet());
        needsFrame = true;
    }

    int facing() {
        return view == null ? 0 : view.getInteger("facing");
    }

    boolean ready() {
        return terrain != null;
    }

    void reset() {
        if (mesh != 0) {
            GL11.glDeleteLists(mesh, 2);
            mesh = 0;
        }
        if (image != null) {
            int bound = GL11.glGetInteger(0x8ca6);
            GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
            try {
                image.deleteFramebuffer();
            } finally {
                OpenGlHelper.func_153171_g(0x8d40, bound);
                GL11.glPopAttrib();
            }
            image = null;
        }
        if (async != null) async.dispose();
        async = null;
        if (sections != null) sections.dispose();
        window = null;
        sections = null;
        motion = null;
        lens = null;
        clock = null;
        actors.clear();
        view = null;
        terrain = null;
        rendered = false;
        revision = 0;
    }

    boolean live(Projection gate, Projection.Path path, int transparency, long frame, double now,
        SceneQuality quality) {
        if (window == null) return false;
        if (async != null && async.failed) {
            async = null;
            sections = new SceneSections();
            clock = new SceneQuality.Clock();
        }
        if (async != null && !async.lists.ready()) return false;
        PortalLens current = window.read(gate, quality);
        if (current == null) return false;
        if (clock.redraw(frame, System.nanoTime(), current.back, quality.fps)) {
            lens = current;
            render(null, gate, path, now, 0);
        }
        if (lens == null || lens.back != current.back) return false;
        draw(gate, path, lens.back, transparency);
        return rendered;
    }

    void render(double[] direction, Projection gate, int snapshotEdge) {
        render(direction, gate, null, 0, snapshotEdge);
    }

    private void render(double[] direction, Projection gate, Projection.Path path, double now, int snapshotEdge) {
        if (terrain == null || !OpenGlHelper.isFramebufferEnabled()) return;
        Minecraft mc = Minecraft.getMinecraft();
        int previous = GL11.glGetInteger(0x8ca6), matrix = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        int shader = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushClientAttrib(GL11.GL_CLIENT_VERTEX_ARRAY_BIT | GL11.GL_CLIENT_PIXEL_STORE_BIT);
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL20.glUseProgram(0);
            int edge = snapshotEdge > 0 ? Math.min(snapshotEdge, dev.structureterminal.TerminalConfig.portalPixelLimit)
                : dev.structureterminal.TerminalConfig.sceneResolution;
            edge = Math.min(edge, GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE));
            int w = Math.max(1, edge * gate.width / Math.max(gate.width, gate.height));
            int h = Math.max(1, edge * gate.height / Math.max(gate.width, gate.height));
            if (lens != null) {
                w = LiveWindow.reuse(image == null ? 0 : image.framebufferWidth, lens.width);
                h = LiveWindow.reuse(image == null ? 0 : image.framebufferHeight, lens.height);
            }
            if (image == null || image.framebufferWidth != w || image.framebufferHeight != h) {
                if (image != null) image.deleteFramebuffer();
                image = new Framebuffer(w, h, true);
                image.setFramebufferFilter(GL11.GL_LINEAR);
                if (lens != null) {
                    image.bindFramebufferTexture();
                    GL11.glTexParameteri(
                        GL11.GL_TEXTURE_2D,
                        GL11.GL_TEXTURE_WRAP_S,
                        org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
                    GL11.glTexParameteri(
                        GL11.GL_TEXTURE_2D,
                        GL11.GL_TEXTURE_WRAP_T,
                        org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
                    image.unbindFramebufferTexture();
                }
            }
            image.bindFramebuffer(true);
            GL11.glDrawBuffer(0x8ce0);
            GL11.glColorMask(true, true, true, true);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            float day = 1 - view.getInteger("skyLoss") / 15f;
            if (view.getBoolean("noSky")) GL11.glClearColor(.12f, .08f, .09f, 1);
            else GL11.glClearColor(.12f + .34f * day, .15f + .48f * day, .22f + .63f * day, 1);
            GL11.glClearDepth(lens == null ? 1 : 0);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            if (lens == null) optics.camera(direction, gate);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (lens != null) LiveWindow.setup(lens, gate, path, facing());
            optics.clip(facing());
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.entityRenderer.enableLightmap(0);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .05f);
            mc.getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            // Asynchronous lists are committed at frame end. Never wait for a worker here.
            if (lens != null && async == null) sections.compile(terrain);
            else if (lens == null && dirty) {
                if (mesh == 0) mesh = GL11.glGenLists(2);
                for (int i = 0; i < 2; i++) {
                    GL11.glNewList(mesh + i, GL11.GL_COMPILE);
                    try {
                        terrain.mesh(i);
                    } finally {
                        GL11.glEndList();
                    }
                }
                dirty = false;
            }
            GL11.glPushMatrix();
            GL11.glTranslated(-.5, -view.getDouble("cy"), -.5);
            GL11.glDisable(GL11.GL_BLEND);
            try {
                if (async != null) async.lists.draw(0, lens, facing(), view.getDouble("cy"));
                else if (lens != null) sections.draw(0);
                else GL11.glCallList(mesh);
            } finally {
                GL11.glPopMatrix();
            }
            for (Map.Entry<Integer, EntityLivingBase> entry : actors.entrySet()) {
                EntityLivingBase actor = entry.getValue();
                if (lens != null) motion.get(entry.getKey())
                    .pose(actor, now);
                net.minecraft.client.renderer.entity.Render r = RenderManager.instance.getEntityRenderObject(actor);
                if (r != null) {
                    GL11.glPushMatrix();
                    try {
                        r.doRender(actor, actor.posX, actor.posY, actor.posZ, actor.rotationYaw, 0);
                    } finally {
                        GL11.glPopMatrix();
                    }
                }
            }
            mc.getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glTranslated(-.5, -view.getDouble("cy"), -.5);
            if (async != null) async.lists.draw(1, lens, facing(), view.getDouble("cy"));
            else if (lens != null) sections.draw(1);
            else GL11.glCallList(mesh + 1);
            rendered = true;
            needsFrame = false;
        } finally {
            OpenGlHelper.func_153171_g(0x8d40, previous);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glPopMatrix();
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glPopMatrix();
            GL11.glMatrixMode(matrix);
            GL11.glPopClientAttrib();
            GL11.glPopAttrib();
            GL20.glUseProgram(shader);
        }
    }

    /** Mask the already rendered texture with the same profile used by the luminous rim. */
    void draw(Projection g, Projection.Path path, boolean back, int transparency) {
        if (!rendered) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            image.bindFramebufferTexture();
            GL11.glDisable(GL11.GL_LIGHTING);
            if (lens != null) LiveWindow.composite(lens, g, path, transparency);
            else SceneOptics.drawDestination(g, path, back, transparency);
        } finally {
            GL11.glPopAttrib();
        }
    }

}
