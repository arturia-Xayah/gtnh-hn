package dev.structureterminal.client.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import dev.structureterminal.debug.PowerDebugMenu;
import dev.structureterminal.net.TerminalNetwork;
import gregtech.api.enums.GTValues;

public final class PowerDebugScreen extends GuiContainer {

    private final PowerDebugMenu menu;
    private NBTTagCompound state = new NBTTagCompound();
    private GuiButton power, face;
    private boolean compact;
    private int tableTop, rowHeight, totalY;

    public PowerDebugScreen(PowerDebugMenu menu) {
        super(menu);
        this.menu = menu;
        xSize = 380;
        ySize = 300;
    }

    private static String tr(String key) {
        return StatCollector.translateToLocal("powerdebug." + key);
    }

    @Override
    public void initGui() {
        compact = height < 306;
        xSize = Math.min(380, width - 4);
        ySize = compact ? 234 : 300;
        tableTop = compact ? 40 : 57;
        rowHeight = compact ? 20 : 27;
        totalY = compact ? 178 : 244;
        super.initGui();
        buttonList.clear();
        int edge = (xSize - 160) / 2, y = guiTop + (compact ? 18 : 29);
        power = new LightButton(1, guiLeft + 12, y, edge, 20, tr("start"));
        face = new LightButton(3, guiLeft + 18 + edge, y, 124, 20, tr("face"));
        buttonList.add(power);
        buttonList.add(face);
        buttonList.add(new LightButton(2, guiLeft + xSize - edge - 12, y, edge, 20, tr("reset")));
        refreshButtons();
        send(0);
    }

    private void send(int action) {
        NBTTagCompound n = new NBTTagCompound();
        n.setBoolean("powerDebug", true);
        n.setInteger("window", menu.windowId);
        n.setInteger("action", action);
        n.setBoolean("enabled", !state.getBoolean("enabled"));
        n.setInteger("face", (state.getInteger("face") + 1) % 6);
        TerminalNetwork.channel.sendToServer(new TerminalNetwork.Request(n));
    }

    public void receive(NBTTagCompound n) {
        if (n.getInteger("window") != menu.windowId) return;
        state = n;
        refreshButtons();
    }

    private void refreshButtons() {
        if (power != null) {
            power.displayString = tr(state.getBoolean("enabled") ? "stop" : "start");
            face.displayString = tr("face") + ": " + tr("face." + state.getInteger("face"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        send(button.id);
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE || key == mc.gameSettings.keyBindInventory.getKeyCode()) {
            mc.thePlayer.closeScreen();
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        rounded(guiLeft + 1, guiTop + 3, xSize, ySize, 0x44000000);
        rounded(guiLeft, guiTop, xSize, ySize, 0xFFAEBCCA);
        rounded(guiLeft + 1, guiTop + 1, xSize - 2, ySize - 2, 0xFFF0F3F6);
        int header = compact ? 14 : 20;
        int bottom = tableTop + header + 6 * rowHeight;
        rounded(guiLeft + 10, guiTop + tableTop, xSize - 20, bottom - tableTop + 1, 0xFFD1DBE4);
        rounded(guiLeft + 11, guiTop + tableTop + 1, xSize - 22, bottom - tableTop - 1, 0xFFFFFFFF);
        int first = tableTop + header;
        drawRect(guiLeft + 11, guiTop + tableTop + 1, guiLeft + xSize - 11, guiTop + first, 0xFFE4EBF2);
        for (int i = 1; i < 6; i++) {
            int y = guiTop + first + i * rowHeight;
            drawRect(guiLeft + 16, y, guiLeft + xSize - 16, y + 1, 0xFFE3E9EE);
        }
        rounded(guiLeft + 10, guiTop + totalY, xSize - 20, 16, 0xFFE4EBF2);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(guiLeft, guiTop, 0);
            drawLabels(first);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void drawLabels(int first) {
        int color = 0x304458;
        fontRendererObj.drawString(tr("title"), 12, compact ? 5 : 10, color);
        fontRendererObj.drawString(
            tr(state.getBoolean("enabled") ? "running" : "stopped"),
            xSize - 82,
            compact ? 5 : 10,
            state.getBoolean("enabled") ? 0x246B38 : color);
        int[] x = { 14, 78, 78 + (xSize - 92) / 3, 78 + (xSize - 92) * 2 / 3, xSize - 12 };
        String[] heads = { "period", "amps", "voltage", "power" };
        for (int i = 0; i < 4; i++)
            fontRendererObj.drawString(tr(heads[i]), x[i], tableTop + (compact ? 3 : 6), 0x41596D);
        NBTTagList rows = state.getTagList("rows", 10);
        String[] names = { "second", "five", "minute", "fiveMinutes", "hour", "day" };
        for (int i = 0; i < 6; i++) {
            int y = first + (compact ? 1 : 5) + i * rowHeight;
            NBTTagCompound row = rows.getCompoundTagAt(i);
            fontRendererObj.drawString(tr(names[i]), x[0], y, 0x41596D);
            String[] values = { row.getString("amps"), row.getString("voltage"), row.getString("power") };
            for (int j = 0; j < 3; j++)
                fontRendererObj.drawString(values[j].isEmpty() ? "—" : values[j], x[j + 1], y, 0x263D56);
            if (row.hasKey("equivalentAmps")) {
                int tier = row.getInteger("tier");
                String name = tier <= 14 ? GTValues.VN[tier] : "MAX+" + (tier - 14);
                String label = GTValues.TIER_COLORS[Math.min(tier, 15)] + row.getString("equivalentAmps")
                    + " A "
                    + name
                    + "§r";
                boolean brightText = tier == 2 || tier == 3 || tier == 6 || tier == 7 || tier >= 14;
                if (brightText) {
                    String outline = label.replaceAll("§[0-9a-f]", "§8");
                    for (int edge = 0; edge < 4; edge++) {
                        GL11.glPushMatrix();
                        GL11.glTranslatef(
                            edge == 0 ? -.5f : edge == 1 ? .5f : 0,
                            edge == 2 ? -.5f : edge == 3 ? .5f : 0,
                            0);
                        fontRendererObj.drawString(outline, x[2], y + (compact ? 9 : 11), 0x555555);
                        GL11.glPopMatrix();
                    }
                }
                fontRendererObj.drawString(label, x[2], y + (compact ? 9 : 11), 0xFFFFFF);
            }
        }
        fontRendererObj.drawString(tr("total") + ": " + state.getString("total") + " EU", 12, totalY + 4, color);
        fontRendererObj.drawSplitString(tr("note"), 12, totalY + 20, xSize - 24, color);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void rounded(int x, int y, int width, int height, int color) {
        drawRect(x, y + 3, x + width, y + height - 3, color);
        drawRect(x + 1, y + 1, x + width - 1, y + 3, color);
        drawRect(x + 3, y, x + width - 3, y + 1, color);
        drawRect(x + 1, y + height - 3, x + width - 1, y + height - 1, color);
        drawRect(x + 3, y + height - 1, x + width - 3, y + height, color);
    }

    private static final class LightButton extends GuiButton {

        LightButton(int id, int x, int y, int width, int height, String label) {
            super(id, x, y, width, height, label);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            boolean hover = enabled && mouseX >= xPosition
                && mouseY >= yPosition
                && mouseX < xPosition + width
                && mouseY < yPosition + height;
            rounded(xPosition, yPosition, width, height, hover ? 0xFF6A91B7 : 0xFFB9C9D7);
            int fill = id == 1 ? (hover ? 0xFFD6E7F4 : 0xFFE1EDF7) : (hover ? 0xFFEAF1F7 : 0xFFFFFFFF);
            rounded(xPosition + 1, yPosition + 1, width - 2, height - 2, fill);
            mc.fontRenderer.drawString(
                displayString,
                xPosition + (width - mc.fontRenderer.getStringWidth(displayString)) / 2,
                yPosition + (height - 8) / 2,
                enabled ? 0x304F6D : 0x8996A1);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

}
