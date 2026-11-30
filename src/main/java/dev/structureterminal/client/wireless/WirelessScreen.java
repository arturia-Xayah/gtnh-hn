package dev.structureterminal.client.wireless;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;

import org.lwjgl.input.Mouse;

import dev.structureterminal.net.TerminalNetwork;
import dev.structureterminal.wireless.WirelessDirectory;
import dev.structureterminal.wireless.WirelessMenu;

/** A compact two-tab channel browser; edits are server-authoritative and do not close the screen. */
public final class WirelessScreen extends GuiContainer {

    private final WirelessMenu menu;
    private NBTTagCompound state = new NBTTagCompound();
    private GuiTextField name;
    private String selected = "", deleting = "";
    private boolean teamPage;
    private int offset;
    private static final int LIST_X = 12, LIST_Y = 74, LIST_W = 164, ROW_H = 18;

    public WirelessScreen(WirelessMenu menu) {
        super(menu);
        this.menu = menu;
        xSize = 340;
        ySize = 226;
    }

    private String tr(String key) {
        return StatCollector.translateToLocal("wireless." + key);
    }

    @Override
    public void initGui() {
        String text = name == null ? "" : name.getText();
        super.initGui();
        name = new GuiTextField(fontRendererObj, guiLeft + 13, guiTop + 193, 162, 16);
        name.setMaxStringLength(64);
        name.setText(text);
        layout();
        refresh();
    }

    private void button(int id, int x, int y, int w, String label, boolean enabled) {
        GuiButton b = new GuiButton(id, guiLeft + x, guiTop + y, w, 18, label);
        b.enabled = enabled;
        buttonList.add(b);
    }

    private void layout() {
        buttonList.clear();
        boolean input = state.getBoolean("input");
        button(1, 12, 28, 156, tr("input"), !input);
        button(2, 172, 28, 156, tr("output"), input);
        button(3, 12, 51, 80, tr("team"), !teamPage);
        button(4, 96, 51, 80, tr("private"), teamPage);
        boolean row = !selected.isEmpty();
        button(5, 188, 74, 140, tr("join"), row);
        button(6, 188, 97, 140, tr("rename"), row && name != null && WirelessDirectory.validName(name.getText()));
        button(7, 188, 120, 140, tr(deleting.equals(selected) && row ? "confirmDelete" : "delete"), row);
        button(
            8,
            188,
            143,
            140,
            tr("leave"),
            !state.getString("current")
                .isEmpty());
        button(
            9,
            188,
            192,
            140,
            tr("create"),
            (!teamPage || state.getBoolean("hasTeam")) && name != null && WirelessDirectory.validName(name.getText()));
    }

    private void send(int action) {
        NBTTagCompound n = new NBTTagCompound();
        n.setBoolean("wireless", true);
        n.setInteger("window", menu.windowId);
        n.setInteger("action", action);
        n.setBoolean("teamPage", teamPage);
        n.setInteger("offset", offset);
        n.setString("id", selected);
        n.setString("name", name == null ? "" : name.getText());
        n.setBoolean("input", action == 1 && !state.getBoolean("input"));
        TerminalNetwork.channel.sendToServer(new TerminalNetwork.Request(n));
    }

    private void refresh() {
        send(0);
    }

    public void receive(NBTTagCompound n) {
        if (n.getInteger("window") != menu.windowId) return;
        state = n;
        teamPage = n.getBoolean("teamPage");
        offset = n.getInteger("offset");
        layout();
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        switch (b.id) {
            case 1:
            case 2:
                send(1);
                break;
            case 3:
            case 4:
                teamPage = b.id == 3;
                offset = 0;
                selected = "";
                deleting = "";
                name.setText("");
                layout();
                refresh();
                break;
            case 5:
                send(5);
                break;
            case 6:
                send(3);
                break;
            case 7:
                if (deleting.equals(selected)) {
                    send(4);
                    selected = "";
                    deleting = "";
                    name.setText("");
                } else deleting = selected;
                layout();
                break;
            case 8:
                send(6);
                break;
            case 9:
                send(2);
                break;
            default:
                break;
        }
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
        name.mouseClicked(x, y, button);
        int row = (y - guiTop - LIST_Y) / ROW_H;
        NBTTagList rows = state.getTagList("rows", 10);
        if (button == 0 && x >= guiLeft + LIST_X
            && x < guiLeft + LIST_X + LIST_W
            && y >= guiTop + LIST_Y
            && row >= 0
            && row < rows.tagCount()) {
            NBTTagCompound r = rows.getCompoundTagAt(row);
            selected = r.getString("id");
            name.setText(r.getString("name"));
            deleting = "";
            layout();
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int x = Mouse.getEventX() * width / mc.displayWidth,
            y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (wheel != 0 && x >= guiLeft + LIST_X
            && x <= guiLeft + 180
            && y >= guiTop + LIST_Y
            && y < guiTop + LIST_Y + WirelessMenu.ROWS * ROW_H) {
            int next = Math.max(
                0,
                Math.min(Math.max(0, state.getInteger("total") - WirelessMenu.ROWS), offset + (wheel < 0 ? 1 : -1)));
            if (next != offset) {
                offset = next;
                refresh();
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == 1) {
            mc.thePlayer.closeScreen();
            return;
        }
        if (name.isFocused()) {
            name.textboxKeyTyped(c, key);
            layout();
            return;
        }
        if (key == mc.gameSettings.keyBindInventory.getKeyCode()) mc.thePlayer.closeScreen();
        else super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        name.updateCursorCounter();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        int l = guiLeft, t = guiTop;
        drawRect(l, t, l + xSize, t + ySize, 0xff252b35);
        drawRect(l + 1, t + 1, l + xSize - 1, t + ySize - 1, 0xffb6bac2);
        drawRect(l + 4, t + 4, l + xSize - 4, t + 24, 0xff374557);
        fontRendererObj.drawString(tr("title"), l + 12, t + 10, 0xf0f5ff);
        drawRect(l + 10, t + 72, l + 180, t + 184, 0xff343e4c);
        NBTTagList rows = state.getTagList("rows", 10);
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound r = rows.getCompoundTagAt(i);
            String id = r.getString("id");
            int yy = t + LIST_Y + i * ROW_H;
            drawRect(l + LIST_X, yy, l + 174, yy + 17, id.equals(selected) ? 0xff456480 : 0xff414c5b);
            String prefix = id.equals(state.getString("current")) ? "\u2713 " : "";
            fontRendererObj.drawString(
                fontRendererObj.trimStringToWidth(prefix + r.getString("name"), 151),
                l + 16,
                yy + 5,
                0xeaf2ff);
        }
        if (rows.tagCount() == 0) fontRendererObj.drawSplitString(
            tr(teamPage && !state.getBoolean("hasTeam") ? "noTeam" : "empty"),
            l + 19,
            t + 90,
            145,
            0xbdc9d8);
        int total = state.getInteger("total");
        if (total > WirelessMenu.ROWS) {
            int h = Math.max(10, 108 * WirelessMenu.ROWS / total),
                pos = (108 - h) * offset / (total - WirelessMenu.ROWS);
            drawRect(l + 176, t + 74 + pos, l + 179, t + 74 + pos + h, 0xff8cccec);
        }
        String status = state.getString("status");
        boolean bad = status.equals("conflict") || status.equals("identity")
            || status.equals("teamGone")
            || status.equals("deleted");
        String message = state.getString("error")
            .isEmpty() ? tr("status." + status) : tr("error." + state.getString("error"));
        fontRendererObj.drawString(bad ? "!" : "\u2022", l + 188, t + 168, bad ? 0xc51f32 : 0x214866);
        fontRendererObj.drawString(
            fontRendererObj.trimStringToWidth(message, 124),
            l + 199,
            t + 168,
            bad || !state.getString("error")
                .isEmpty() ? 0xb02131 : 0x253547);
        name.drawTextBox();
        String current = state.getString("currentName");
        fontRendererObj.drawString(
            fontRendererObj.trimStringToWidth(tr("current") + ": " + (current.isEmpty() ? tr("none") : current), 310),
            l + 12,
            t + 214,
            0x26394c);
        fontRendererObj.drawString(
            fontRendererObj.trimStringToWidth(teamPage ? state.getString("teamName") : tr("privateHint"), 140),
            l + 188,
            t + 56,
            0x344557);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {}

    @Override
    public void drawScreen(int x, int y, float partial) {
        super.drawScreen(x, y, partial);
        if (x >= guiLeft + 188 && x < guiLeft + 328 && y >= guiTop + 163 && y < guiTop + 185) {
            String error = state.getString("error");
            drawHoveringText(
                java.util.Arrays.asList(
                    error.isEmpty() ? tr("status." + state.getString("status")) : tr("error." + error),
                    tr("throughput") + ": " + state.getLong("eu") + " EU/t"),
                x,
                y,
                fontRendererObj);
        }
        if (x >= guiLeft + LIST_X && x < guiLeft + 176 && y >= guiTop + LIST_Y && y < guiTop + 182) {
            int index = (y - guiTop - LIST_Y) / ROW_H;
            NBTTagList rows = state.getTagList("rows", 10);
            if (index < rows.tagCount()) {
                NBTTagCompound r = rows.getCompoundTagAt(index);
                drawHoveringText(
                    java.util.Arrays.asList(
                        r.getString("name"),
                        tr("input") + ": "
                            + r.getInteger("inputs")
                            + "  "
                            + tr("output")
                            + ": "
                            + r.getInteger("outputs"),
                        tr("loadedOutputs") + ": " + r.getInteger("loaded")),
                    x,
                    y,
                    fontRendererObj);
            }
        }
    }
}
