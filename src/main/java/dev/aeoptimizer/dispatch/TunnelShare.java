package dev.aeoptimizer.dispatch;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** Uncommitted craft counts only. Material ownership always remains with AE. */
public final class TunnelShare {

    public String owner = "";
    public final Map<String, Long> owed = new LinkedHashMap<>();
    public final Map<String, DispatchPass> passes = new LinkedHashMap<>();

    public void clear() {
        passes.clear();
        clearEven();
    }

    public void clearEven() {
        owner = "";
        owed.clear();
    }

    public void write(NBTTagCompound item) {
        item.removeTag("hnFirstPasses");
        NBTTagList savedPasses = new NBTTagList();
        for (Map.Entry<String, DispatchPass> e : passes.entrySet()) {
            if (e.getValue()
                .remaining() == 0) continue;
            NBTTagCompound row = new NBTTagCompound();
            row.setString("group", e.getKey());
            row.setInteger(
                "next",
                e.getValue()
                    .next());
            row.setLong(
                "remaining",
                e.getValue()
                    .remaining());
            savedPasses.appendTag(row);
        }
        if (savedPasses.tagCount() > 0) item.setTag("hnFirstPasses", savedPasses);
        item.removeTag("hnShares");
        if (owed.isEmpty()) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("input", owner);
        NBTTagList rows = new NBTTagList();
        for (Map.Entry<String, Long> e : owed.entrySet()) {
            NBTTagCompound row = new NBTTagCompound();
            row.setString("port", e.getKey());
            row.setLong("sets", e.getValue());
            rows.appendTag(row);
        }
        tag.setTag("ports", rows);
        item.setTag("hnShares", tag);
    }

    public void read(NBTTagCompound item) {
        clear();
        NBTTagList savedPasses = item.getTagList("hnFirstPasses", 10);
        for (int i = 0; i < savedPasses.tagCount(); i++) {
            NBTTagCompound row = savedPasses.getCompoundTagAt(i);
            DispatchPass pass = new DispatchPass();
            pass.resume(row.getInteger("next"), row.getLong("remaining"));
            passes.put(row.getString("group"), pass);
        }
        NBTTagCompound tag = item.getCompoundTag("hnShares");
        owner = tag.getString("input");
        NBTTagList rows = tag.getTagList("ports", 10);
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound row = rows.getCompoundTagAt(i);
            owed.put(row.getString("port"), Math.max(0L, row.getLong("sets")));
        }
    }
}
