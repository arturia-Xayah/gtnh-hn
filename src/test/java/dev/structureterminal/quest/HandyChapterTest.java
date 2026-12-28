package dev.structureterminal.quest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.Test;

import dev.structureterminal.quest.HandyChapter.Book;
import dev.structureterminal.quest.HandyChapter.Quest;
import dev.structureterminal.quest.HandyChapter.Reference;

public class HandyChapterTest {

    private final Book book = HandyChapter.read();

    public HandyChapterTest() throws IOException {}

    private Set<UUID> vanilla() {
        Set<UUID> ids = new HashSet<>();
        for (Reference reference : book.references.values()) ids.add(reference.uuid);
        return ids;
    }

    @Test
    public void idsDoNotDependOnTranslationOrOrder() {
        assertEquals(UUID.fromString("f6b9c7e7-fad8-33af-ae74-3ab9297567fc"), HandyChapter.stableId("chapter"));
        assertEquals(UUID.fromString("dd72fa79-01e1-323e-82f9-309b554f06b9"), HandyChapter.stableId("F01"));
        assertEquals(UUID.fromString("7fa22281-252a-4db0-a87d-36895cb9cb46"), book.references.get("R15").uuid);
        assertEquals(new UUID(0, 1493), book.references.get("R09").uuid);
        Map<String, UUID> original = book.resolve(vanilla());
        book.quests[0].title = "Translated";
        java.util.Collections.reverse(Arrays.asList(book.quests));
        assertEquals(original, book.resolve(vanilla()));
        assertEquals(67, new HashSet<>(original.values()).size());
    }

    @Test
    public void conflictingOrUnknownBooksAreLeftAlone() {
        Set<UUID> ids = vanilla();
        ids.remove(new UUID(0, 1493));
        assertThrows(IllegalStateException.class, () -> book.resolve(ids));
        assertEquals(14, ids.size());
        ids.add(new UUID(0, 1493));
        ids.add(HandyChapter.stableId("F04"));
        assertThrows(IllegalStateException.class, () -> book.resolve(ids));
        assertEquals(16, ids.size());
    }

    @Test
    public void allPrerequisitesResolveWithoutCycles() {
        Map<String, Quest> quests = new HashMap<>();
        int retrieval = 0;
        for (Quest quest : book.quests) {
            quests.put(quest.key, quest);
            assertFalse(
                quest.title.trim()
                    .isEmpty());
            assertFalse(quest.description.contains("combinedfixture"));
            assertEquals(quest.detect == null, quest.rewards == null);
            if (quest.detect != null) {
                retrieval++;
                assertTrue(quest.detect.length > 0 && quest.rewards.length > 0);
            }
        }
        assertEquals(17, retrieval);
        assertEquals(52, quests.size());
        Set<String> done = new HashSet<>(book.references.keySet());
        for (int i = 0; i < quests.size(); i++) {
            for (Quest quest : quests.values()) {
                if (done.containsAll(Arrays.asList(quest.requires))) done.add(quest.key);
            }
        }
        assertTrue(done.containsAll(quests.keySet()));
        for (int i = 2; i <= 7; i++) {
            Quest child = quests.get("F0" + i);
            assertEquals(Arrays.asList("F01"), Arrays.asList(child.requires));
            assertTrue(child.detect == null);
        }
        assertEquals(2, quests.get("F01").rewards.length);
        assertEquals(2, quests.get("F01").rewards[0].count);
        assertEquals(2, quests.get("F01").rewards[1].count);
        assertEquals(2, quests.get("G01").rewards[0].count);
    }

    @Test
    public void skipPathsLeaveOriginalNbtUntouched() {
        NBTTagCompound incoming = new NBTTagCompound();
        NBTTagList lines = new NBTTagList();
        NBTTagList quests = new NBTTagList();
        incoming.setTag("questLines", lines);
        incoming.setTag("questDatabase", quests);
        incoming.setString("existingSetting", "keep");
        NBTTagCompound custom = entry("questLineID", UUID.fromString("00000000-0000-0000-0000-0000000abcde"));
        custom.setString("title", "User chapter");
        lines.appendTag(custom);
        for (UUID id : vanilla()) {
            if (!id.equals(new UUID(0, 1493))) quests.appendTag(entry("questID", id));
        }
        unchanged(incoming);
        quests.appendTag(entry("questID", new UUID(0, 1493)));
        quests.appendTag(entry("questID", HandyChapter.stableId("F04")));
        unchanged(incoming);
        lines.appendTag(entry("questLineID", HandyChapter.stableId("chapter")));
        unchanged(incoming);
    }

    private static NBTTagCompound entry(String prefix, UUID id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong(prefix + "High", id.getMostSignificantBits());
        tag.setLong(prefix + "Low", id.getLeastSignificantBits());
        return tag;
    }

    private static void unchanged(NBTTagCompound incoming) {
        NBTTagCompound before = (NBTTagCompound) incoming.copy();
        HandyChapter.install(incoming);
        assertEquals(before, incoming);
    }

    @Test
    public void picturesArePackaged() {
        for (String art : Arrays.asList("chapter", "cards", "cells", "vault", "split")) {
            assertNotNull(HandyChapter.class.getResource("/assets/gtnh-hn/textures/quests/" + art + ".png"));
        }
    }
}
