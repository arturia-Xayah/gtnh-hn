package dev.structureterminal.wireless;

import static org.junit.Assert.*;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

public class WirelessDirectoryTest {

    @Test
    public void namesAndDomainsAreExact() {
        WirelessDirectory d = new WirelessDirectory("test");
        assertTrue(WirelessDirectory.validName("工业区_A01"));
        assertFalse(WirelessDirectory.validName("a b"));
        assertFalse(WirelessDirectory.validName("x:y"));
        assertFalse(WirelessDirectory.validName("§c红色"));
        assertFalse(WirelessDirectory.validName(""));
        assertFalse(WirelessDirectory.validName(new String(new char[33]).replace('\0', 'a')));
        WirelessDirectory.Channel a = d.create("p:a", "基地");
        assertNotEquals(a.id, d.create("t:a", "基地").id);
        assertNotEquals(d.create("p:a", "Power").id, d.create("p:a", "power").id);
        assertThrows(IllegalArgumentException.class, () -> d.create("p:a", "基地"));
        d.rename(a, "新基地");
        assertSame(a, d.channel(a.id));
        assertThrows(IllegalArgumentException.class, () -> d.rename(a, "Power"));
    }

    @Test
    public void deletionAndReloadDoNotReuseIdentity() {
        WirelessDirectory d = new WirelessDirectory("test");
        WirelessDirectory.Channel a = d.create("p:a", "频率_1");
        String id = a.id;
        d.delete(a);
        WirelessDirectory.Channel b = d.create("p:a", "频率_1");
        assertNotEquals(id, b.id);
        NBTTagCompound n = new NBTTagCompound();
        d.writeToNBT(n);
        WirelessDirectory restored = new WirelessDirectory("test");
        restored.readFromNBT(n);
        assertNull(restored.channel(id));
        assertEquals("频率_1", restored.channel(b.id).name);
        assertEquals(
            1,
            restored.list("p:a")
                .size());
        assertTrue(
            restored.list("p:other")
                .isEmpty());
    }

    @Test
    public void domainLimitIsIndependent() {
        WirelessDirectory d = new WirelessDirectory("test");
        for (int i = 0; i < WirelessDirectory.MAX_CHANNELS; i++) d.create("p:a", "c" + i);
        assertThrows(IllegalArgumentException.class, () -> d.create("p:a", "overflow"));
        assertNotNull(d.create("p:b", "overflow"));
    }
}
