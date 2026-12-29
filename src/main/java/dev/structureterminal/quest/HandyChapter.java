package dev.structureterminal.quest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;

import dev.structureterminal.TerminalConfig;

/**
 * Adds native definitions to BQ's incoming book, before BQ restores player or party progress.
 * No access to save files, progress or live databases. Never reuse a key for a different quest.
 */
public final class HandyChapter {

    private static final Logger LOG = LogManager.getLogger("GTNH-HN/Questbook");
    private static final String RESOURCE = "/assets/gtnh-hn/quests/chapter.json";
    private static final UUID LINE = stableId("chapter");

    private static final UUID AE = new UUID(0L, 35L);
    private static final String NAME = "GTNH-HN · 自动化与建造";
    private static final String INTRO = "搭建多方块、分配 AE 原料、扩充存储、接线和设置传送门。";

    private HandyChapter() {}

    static UUID stableId(String key) {
        return UUID.nameUUIDFromBytes(("gtnh-hn:quests/" + key).getBytes(StandardCharsets.UTF_8));
    }

    static Book read() throws IOException {
        try (InputStream stream = HandyChapter.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) throw new IOException(RESOURCE);
            return new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), Book.class);
        }
    }

    public static void install(NBTTagCompound incoming) {
        try {
            if (incoming == null) return;
            NBTTagList lines = incoming.getTagList("questLines", 10);
            NBTTagList quests = incoming.getTagList("questDatabase", 10);
            if (lines.tagCount() == 0 || quests.tagCount() == 0) return;
            NBTTagCompound installed = null;
            for (int i = 0; i < lines.tagCount(); i++) {
                NBTTagCompound line = lines.getCompoundTagAt(i);
                if (LINE.equals(id(line, "questLineID"))) installed = line;
            }
            Book book = read();
            if (installed != null) {
                updateText(book, installed, quests);
                placeAfterAE(lines, installed, false);
                return;
            }
            Set<UUID> existing = new HashSet<>();
            for (int i = 0; i < quests.tagCount(); i++) existing.add(id(quests.getCompoundTagAt(i), "questID"));
            Map<String, UUID> ids = book.resolve(existing);
            // Stage the entire chapter before appending anything. A missing mod, bad resource
            // or conflicting UUID must not leave half of a chapter in a player's world.
            NBTTagList positions = new NBTTagList();
            Map<UUID, NBTTagCompound> additions = new LinkedHashMap<>();
            for (Map.Entry<String, Reference> entry : book.references.entrySet()) {
                Reference ref = entry.getValue();
                if (ref.x != 0) positions.appendTag(position(ids.get(entry.getKey()), ref.x, ref.y, 24));
            }
            for (Quest quest : book.quests) {
                UUID key = ids.get(quest.key);
                positions.appendTag(position(key, quest.x, quest.y, quest.main ? 28 : 24));
                additions.put(key, quest.definition(ids));
            }
            NBTTagCompound chapter = identified("questLineID", LINE);
            chapter.setTag("quests", positions);
            NBTTagCompound props = properties(chapter);
            props.setString("name", NAME);
            props.setString("desc", INTRO);
            props.setString("visibility", "UNLOCKED");
            props.setString("bg_image", "gtnh-hn:textures/quests/chapter.png");
            props.setInteger("bg_size", 880);
            props.setTag("icon", Stack.tag("gtnh-hn:structure_terminal", 0, 1));

            placeAfterAE(lines, chapter, true);
            for (NBTTagCompound quest : additions.values()) quests.appendTag(quest);
            lines.appendTag(chapter);
            LOG.info("Added {} HN quests to the loaded BetterQuesting book", additions.size());
        } catch (IOException | RuntimeException error) {
            LOG.warn("Skipping HN chapter. Keeping the incoming BetterQuesting book unchanged.", error);
        }
    }

    // BQ reads chapters through a sorted map keyed by order. Duplicate order values hide chapters.
    // First establish a complete order, then move only HN, keeping all other chapters in sequence.
    static void placeAfterAE(NBTTagList lines, NBTTagCompound chapter, boolean firstInstall) {
        List<NBTTagCompound> ordered = new ArrayList<>();
        NBTTagCompound ae = null;
        for (int i = 0; i < lines.tagCount(); i++) {
            NBTTagCompound line = lines.getCompoundTagAt(i);
            if (line == chapter) continue;
            if (AE.equals(id(line, "questLineID"))) ae = line;
            ordered.add(line);
        }
        if (ae == null && !firstInstall) return;
        ordered.sort(
            Comparator.comparingInt(
                line -> line.hasKey("order", 99) && line.getInteger("order") >= 0 ? line.getInteger("order")
                    : Integer.MAX_VALUE));
        ordered.add(ae == null ? ordered.size() : ordered.indexOf(ae) + 1, chapter);
        for (int i = 0; i < ordered.size(); i++) ordered.get(i)
            .setInteger("order", i);
    }

    private static NBTTagCompound textOf(NBTTagCompound entry) {
        return entry.getCompoundTag("properties")
            .getCompoundTag("betterquesting");
    }

    // Only upgrade the exact text shipped in alpha.3. Editors may have changed either field
    // independently. Never recreate deleted tasks or replace a definition to update its prose.
    static void updateText(Book book, NBTTagCompound chapter, NBTTagList quests) {
        Map<UUID, Quest> byId = new HashMap<>();
        for (Quest q : book.quests) byId.put(stableId(q.key), q);
        for (int i = 0; i < quests.tagCount(); i++) {
            NBTTagCompound entry = quests.getCompoundTagAt(i);
            Quest q = byId.get(id(entry, "questID"));
            if (q == null) continue;
            NBTTagCompound text = textOf(entry);
            if (text.getString("name")
                .equals(q.previousTitle)) text.setString("name", q.title);
            String desc = text.getString("desc");
            if (!q.description.equals(desc) && UUID.nameUUIDFromBytes(desc.getBytes(StandardCharsets.UTF_8))
                .equals(q.previousDescriptionId)) text.setString("desc", q.description);
        }
        NBTTagCompound text = textOf(chapter);
        if ("GTNH-HN · 少点几下".equals(text.getString("name"))) text.setString("name", NAME);
        if ("建机器、写样板、搬库存。".equals(text.getString("desc"))) text.setString("desc", INTRO);
    }

    private static UUID id(NBTTagCompound tag, String prefix) {
        if (!tag.hasKey(prefix + "Low", 99)) return new UUID(0, tag.getInteger(prefix));
        return new UUID(tag.getLong(prefix + "High"), tag.getLong(prefix + "Low"));
    }

    private static NBTTagCompound identified(String prefix, UUID id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong(prefix + "High", id.getMostSignificantBits());
        tag.setLong(prefix + "Low", id.getLeastSignificantBits());
        return tag;
    }

    private static NBTTagCompound position(UUID key, int x, int y, int size) {
        NBTTagCompound pos = identified("questID", key);
        pos.setInteger("x", x - size / 2);
        pos.setInteger("y", y - size / 2);
        pos.setInteger("sizeX", size);
        pos.setInteger("sizeY", size);
        return pos;
    }

    private static NBTTagCompound properties(NBTTagCompound definition) {
        NBTTagCompound props = new NBTTagCompound();
        NBTTagCompound group = new NBTTagCompound();
        group.setTag("betterquesting", props);
        definition.setTag("properties", group);
        return props;
    }

    static final class Book {

        Map<String, Reference> references;
        Quest[] quests;

        Map<String, UUID> resolve(Set<UUID> existing) {
            Map<String, UUID> ids = new HashMap<>();
            for (Map.Entry<String, Reference> entry : references.entrySet()) {
                Reference ref = entry.getValue();
                if (!existing.contains(ref.uuid))
                    throw new IllegalStateException("Missing GTNH prerequisite: " + ref.name);
                ids.put(entry.getKey(), ref.uuid);
            }
            for (Quest quest : quests) {
                UUID key = stableId(quest.key);
                if (existing.contains(key) || ids.put(quest.key, key) != null)
                    throw new IllegalStateException("Quest ID collision: " + quest.key);
            }
            return ids;
        }
    }

    static final class Reference {

        UUID uuid;
        String name;
        int x, y;
    }

    static final class Quest {

        String key, title, description, previousTitle;
        UUID previousDescriptionId;
        Stack icon;
        int x, y;
        boolean main, any;
        String[] requires;
        Stack[] detect, rewards;

        NBTTagCompound definition(Map<String, UUID> ids) {
            NBTTagCompound quest = identified("questID", ids.get(key));
            NBTTagCompound props = properties(quest);
            props.setString("name", title);
            props.setString("desc", description);
            props.setTag("icon", icon.tag());
            props.setBoolean("isMain", main);
            props.setBoolean("partySingleReward", true);
            props.setInteger("repeatTime", -1);
            props.setString("questLogic", "AND");
            props.setString("taskLogic", "AND");
            props.setString("visibility", "ALWAYS");
            NBTTagList pre = new NBTTagList();
            for (String parent : requires) {
                NBTTagCompound edge = identified("questID", ids.get(parent));
                edge.setByte("type", (byte) 0);
                pre.appendTag(edge);
            }
            quest.setTag("preRequisites", pre);

            NBTTagList tasks = new NBTTagList();
            NBTTagCompound task = new NBTTagCompound();
            task.setInteger("index", 0);
            if (detect == null) {
                task.setString("taskID", "bq_standard:checkbox");
            } else {
                task.setString("taskID", "bq_standard:retrieval");
                task.setBoolean("consume", false);
                task.setBoolean("autoConsume", false);
                task.setBoolean("ignoreNBT", true);
                task.setBoolean("partialMatch", true);
                task.setBoolean("requireOnlyOneItem", any);
                task.setTag("requiredItems", Stack.list(detect));
            }
            tasks.appendTag(task);
            quest.setTag("tasks", tasks);

            NBTTagList prizes = new NBTTagList();
            if (rewards != null) {
                NBTTagCompound reward = new NBTTagCompound();
                reward.setString("rewardID", "bq_standard:item");
                reward.setInteger("index", 0);
                reward.setTag("rewards", Stack.list(rewards));
                prizes.appendTag(reward);
            }
            quest.setTag("rewards", prizes);
            return quest;
        }
    }

    static final class Stack {

        String id;
        int count = 1, damage;

        static NBTTagList list(Stack[] stacks) {
            NBTTagList list = new NBTTagList();
            for (Stack stack : stacks) list.appendTag(stack.tag());
            return list;
        }

        NBTTagCompound tag() {
            switch (id) {
                case "$input":
                    return tag("gregtech:gt.blockmachines", TerminalConfig.mixedInputId, count);
                case "$advancedInput":
                    return tag("gregtech:gt.blockmachines", TerminalConfig.mixedAdvancedInputId, count);
                case "$output":
                    return tag("gregtech:gt.blockmachines", TerminalConfig.mixedOutputId, count);
                default:
                    return tag(id, damage, count);
            }
        }

        static NBTTagCompound tag(String name, int meta, int quantity) {
            if (Item.itemRegistry.getObject(name) == null) throw new IllegalStateException("Unknown item: " + name);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("id", name);
            tag.setShort("Damage", (short) meta);
            tag.setInteger("Count", quantity);
            tag.setString("OreDict", "");
            return tag;
        }
    }
}
