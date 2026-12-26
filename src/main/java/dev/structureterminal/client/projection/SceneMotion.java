package dev.structureterminal.client.projection;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

import dev.structureterminal.projection.PortalLens;
import dev.structureterminal.projection.SceneView;

/** Smooth samples on the client clock. Never extrapolate a lost update or sweep a teleport through the gate. */
final class SceneMotion {

    private final double[] from = new double[7], to = new double[7];
    private double start;
    private boolean initialized;

    private double value(int axis, double time) {
        return PortalLens
            .interpolate(from[axis], to[axis], (time - start) / SceneView.LIVE_TICKS, axis == 3 || axis == 4);
    }

    void sample(NBTTagCompound pos, double tick) {
        double[] next = { pos.getFloat("x"), pos.getFloat("y"), pos.getFloat("z"), pos.getFloat("yaw"),
            pos.getFloat("head"), pos.getFloat("swing"), pos.getFloat("amount") };
        double squared = 0;
        for (int i = 0; i < 3; i++) squared += (next[i] - to[i]) * (next[i] - to[i]);
        boolean snap = !initialized || tick < start || tick - start > 20 || squared > 64;
        for (int i = 0; i < next.length; i++) from[i] = snap ? next[i] : value(i, tick);
        System.arraycopy(next, 0, to, 0, next.length);
        start = tick;
        initialized = true;
    }

    void pose(EntityLivingBase actor, double now) {
        actor.setPosition(value(0, now), value(1, now), value(2, now));
        actor.prevRenderYawOffset = actor.renderYawOffset = actor.prevRotationYaw = actor.rotationYaw = (float) value(
            3,
            now);
        actor.prevRotationYawHead = actor.rotationYawHead = (float) value(4, now);
        actor.limbSwing = (float) value(5, now);
        actor.prevLimbSwingAmount = actor.limbSwingAmount = (float) value(6, now);
    }
}
