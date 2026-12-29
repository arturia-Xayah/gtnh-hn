package dev.structureterminal.quest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    public void schematicLinksResolveAndTextUsesThemeColors() {
        Pattern tag = Pattern.compile("\\[img height=([0-9]+)\\]gtnh-hn:(textures/quests/[a-z]+\\.png)\\[/img\\]");
        Set<String> pictures = new HashSet<>();
        for (Quest quest : book.quests) {
            assertNotNull(quest.previousTitle);
            assertNotNull(quest.previousDescriptionId);
            assertFalse(quest.description.contains("§"));
            Matcher links = tag.matcher(quest.description);
            while (links.find()) {
                assertTrue(Integer.parseInt(links.group(1)) > 0);
                assertNotNull(quest.key, HandyChapter.class.getResource("/assets/gtnh-hn/" + links.group(2)));
                pictures.add(links.group(2));
            }
            assertFalse(
                quest.key,
                links.replaceAll("")
                    .contains("[img"));
        }
        assertTrue(pictures.size() >= 50);
        assertNotNull(HandyChapter.class.getResource("/assets/gtnh-hn/textures/quests/chapter.png"));
    }

    @Test
    public void reorderUsesStoredIdsAndKeepsOtherChaptersInOrder() {
        for (int start : new int[] { 0, 2, 3, -1 }) {
            NBTTagList lines = new NBTTagList();
            NBTTagCompound chapter = entry("questLineID", HandyChapter.stableId("chapter"));
            int order = 0;
            for (int n : new int[] { 14, 35, 20 }) {
                if (order == start) chapter.setInteger("order", order++);
                NBTTagCompound line = entry("questLineID", new UUID(0, n));
                line.setInteger("order", order++);
                lines.appendTag(line);
            }
            if (start == 3) chapter.setInteger("order", start);
            if (start != -1) lines.appendTag(chapter);
            HandyChapter.placeAfterAE(lines, chapter, start == -1);
            if (start == -1) lines.appendTag(chapter);
            assertEquals(2, chapter.getInteger("order"));
            assertEquals(
                0,
                lines.getCompoundTagAt(0)
                    .getInteger("order"));
            assertEquals(
                1,
                lines.getCompoundTagAt(1)
                    .getInteger("order"));
            assertEquals(
                3,
                lines.getCompoundTagAt(2)
                    .getInteger("order"));
            NBTTagList saved = (NBTTagList) lines.copy();
            HandyChapter.placeAfterAE(lines, chapter, false);
            assertEquals(saved, lines);
        }
    }

    @Test
    public void customBookWithoutAEKeepsItsOrdering() {
        NBTTagList lines = new NBTTagList();
        NBTTagCompound chapter = entry("questLineID", HandyChapter.stableId("chapter"));
        lines.appendTag(entry("questLineID", new UUID(5, 35)));
        HandyChapter.placeAfterAE(lines, chapter, true);
        assertEquals(1, chapter.getInteger("order"));
        chapter.setInteger("order", 19);
        lines.appendTag(chapter);
        HandyChapter.placeAfterAE(lines, chapter, false);
        assertEquals(19, chapter.getInteger("order"));
    }

    @Test
    public void migrateOnlyOriginalFieldsAndKeepEditedTextAndTasks() {
        Quest q = book.quests[0];
        q.previousDescriptionId = UUID.nameUUIDFromBytes("old".getBytes(StandardCharsets.UTF_8));
        for (boolean editTitle : new boolean[] { true, false }) {
            NBTTagCompound saved = entry("questID", HandyChapter.stableId(q.key));
            NBTTagCompound properties = new NBTTagCompound();
            NBTTagCompound text = new NBTTagCompound();
            text.setString("name", editTitle ? "custom" : q.previousTitle);
            text.setString("desc", editTitle ? "old" : "edited");
            properties.setTag("betterquesting", text);
            saved.setTag("properties", properties);
            saved.setString("tasks", "unchanged");
            NBTTagList quests = new NBTTagList();
            quests.appendTag(saved);
            for (int i = 0; i < 2; i++) {
                HandyChapter.updateText(book, new NBTTagCompound(), quests);
                assertEquals(editTitle ? "custom" : q.title, text.getString("name"));
                assertEquals(editTitle ? q.description : "edited", text.getString("desc"));
                assertEquals("unchanged", saved.getString("tasks"));
                assertEquals(1, quests.tagCount());
            }
        }
    }
}
