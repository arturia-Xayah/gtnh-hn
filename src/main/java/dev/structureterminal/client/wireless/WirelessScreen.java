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
    private int offset, endpointOffset;
    private String detail = "";
    private static final int LIST_X = 12, LIST_Y = 74, ROW_H = 18;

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
        xSize = Math.min(340, width - 4);
        deleting = "";
        String text = name == null ? "" : name.getText();
        super.initGui();
        name = new GuiTextField(fontRendererObj, guiLeft + 13, guiTop + 193, xSize - 178, 16);
        name.setMaxStringLength(64);
        name.setText(text);
        layout();
        send(7);
    }

    private void button(int id, int x, int y, int w, String label, boolean enabled) {
        GuiButton b = new GuiButton(id, guiLeft + x, guiTop + y, w, 18, label);
        b.enabled = enabled;
        buttonList.add(b);
    }

    private void layout() {
        buttonList.clear();
        if (!detail.isEmpty()) {
            button(11, xSize - 88, 28, 76, tr("back"), true);
            return;
        }
        boolean input = state.getBoolean("input");
        int half = (xSize - 28) / 2;
        button(1, 12, 28, half, tr("input"), !input);
        button(2, 16 + half, 28, half, tr("output"), input);
        int tabWidth = (xSize - 180) / 2;
        button(3, 12, 51, tabWidth, tr("team"), !teamPage);
        button(4, 16 + tabWidth, 51, tabWidth, tr("private"), teamPage);
        boolean row = !selected.isEmpty();
        button(5, xSize - 152, 74, 140, tr("join"), row);
        button(
            6,
            xSize - 152,
            94,
            140,
            tr("rename"),
            row && name != null && WirelessDirectory.validName(name.getText()));
        button(7, xSize - 152, 114, 140, tr(deleting.equals(selected) && row ? "confirmDelete" : "delete"), row);
        button(
            8,
            xSize - 152,
            134,
            140,
            tr("leave"),
            !state.getString("current")
                .isEmpty());
        button(10, xSize - 152, 154, 140, tr("details"), row);
        button(
            9,
            xSize - 152,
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
        n.setString("id", detail.isEmpty() ? selected : detail);
        n.setInteger("endpointOffset", endpointOffset);
        n.setString("name", name == null ? "" : name.getText());
        n.setBoolean("input", action == 1 && !state.getBoolean("input"));
        TerminalNetwork.channel.sendToServer(new TerminalNetwork.Request(n));
    }

    private void refresh() {
        send(0);
    }

    private String shortName(String value, int space) {
        if (fontRendererObj.getStringWidth(value) <= space) return value;
        int available = space - fontRendererObj.getStringWidth("…");
        return fontRendererObj.trimStringToWidth(value, available / 2) + "…"
            + fontRendererObj.trimStringToWidth(value, available / 2, true);
    }

    private String selectedName() {
        NBTTagList rows = state.getTagList("rows", 10);
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound row = rows.getCompoundTagAt(i);
            if (selected.equals(row.getString("id"))) return row.getString("name");
        }
        return "";
    }

    private void clearSelection() {
        if (!selected.isEmpty()) name.setText("");
        selected = deleting = "";
    }

    public void receive(NBTTagCompound n) {
        if (n.getInteger("window") != menu.windowId) return;
        String oldName = selectedName();
        boolean pageChanged = teamPage != n.getBoolean("teamPage") || offset != n.getInteger("offset");
        state = n;
        detail = n.getString("detail");
        endpointOffset = n.getInteger("endpointOffset");
        teamPage = n.getBoolean("teamPage");
        offset = n.getInteger("offset");
        if (pageChanged || !detail.isEmpty()
            || (!selected.isEmpty() && (oldName.isEmpty() || !oldName.equals(selectedName())))) clearSelection();
        layout();
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id != 7 && !deleting.isEmpty()) {
            deleting = "";
            layout();
        }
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
                if (selected.isEmpty() || selectedName().isEmpty()) {
                    clearSelection();
                } else if (deleting.equals(selected)) {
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
            case 10:
                send(8);
                break;
            case 11:
                detail = "";
                clearSelection();
                layout();
                send(8);
                break;
            default:
                break;
        }
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        super.mouseClicked(x, y, button);
        if (!detail.isEmpty()) {
            int index = (y - guiTop - 52) / 35;
            NBTTagList endpoints = state.getTagList("endpoints", 10);
            if (button == 0 && x >= guiLeft + 12
                && x < guiLeft + xSize - 12
                && y >= guiTop + 52
                && index >= 0
                && index < endpoints.tagCount()) {
                NBTTagCompound endpoint = endpoints.getCompoundTagAt(index);
                if (endpoint.getInteger("dim") == mc.thePlayer.dimension) {
                    NBTTagCompound n = new NBTTagCompound();
                    n.setBoolean("wireless", true);
                    n.setInteger("window", menu.windowId);
                    n.setInteger("action", 9);
                    n.setString("id", detail);
                    n.setString("endpoint", endpoint.getString("id"));
                    TerminalNetwork.channel.sendToServer(new TerminalNetwork.Request(n));
                }
            }
            return;
        }
        name.mouseClicked(x, y, button);
        int row = (y - guiTop - LIST_Y) / ROW_H;
        NBTTagList rows = state.getTagList("rows", 10);
        if (button == 0 && x >= guiLeft + LIST_X
            && x < guiLeft + xSize - 166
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
        if (!detail.isEmpty()) {
            if (wheel != 0 && x >= guiLeft + 12 && x < guiLeft + xSize - 12 && y >= guiTop + 52 && y < guiTop + 192) {
                endpointOffset = Math.max(
                    0,
                    Math.min(
                        Math.max(0, state.getInteger("endpointTotal") - WirelessMenu.ENDPOINT_ROWS),
                        endpointOffset + (wheel < 0 ? 1 : -1)));
                refresh();
            }
            return;
        }
        if (wheel != 0 && x >= guiLeft + LIST_X
            && x <= guiLeft + xSize - 160
            && y >= guiTop + LIST_Y
            && y < guiTop + LIST_Y + WirelessMenu.ROWS * ROW_H) {
            int next = Math.max(
                0,
                Math.min(Math.max(0, state.getInteger("total") - WirelessMenu.ROWS), offset + (wheel < 0 ? 1 : -1)));
            if (next != offset) {
                clearSelection();
                offset = next;
                layout();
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
        if (detail.isEmpty() && name.isFocused()) {
            deleting = "";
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
        if (!detail.isEmpty()) {
            drawDetails(l, t);
            return;
        }
        drawRect(l + 10, t + 72, l + xSize - 160, t + 184, 0xff343e4c);
        NBTTagList rows = state.getTagList("rows", 10);
        for (int i = 0; i < rows.tagCount(); i++) {
            NBTTagCompound r = rows.getCompoundTagAt(i);
            String id = r.getString("id");
            int yy = t + LIST_Y + i * ROW_H;
            drawRect(l + LIST_X, yy, l + xSize - 166, yy + 17, id.equals(selected) ? 0xff456480 : 0xff414c5b);
            String prefix = id.equals(state.getString("current")) ? "\u2713 " : "";
            fontRendererObj.drawString(shortName(prefix + r.getString("name"), xSize - 189), l + 16, yy + 5, 0xeaf2ff);
        }
        if (rows.tagCount() == 0) fontRendererObj.drawSplitString(
            tr(teamPage && !state.getBoolean("hasTeam") ? "noTeam" : "empty"),
            l + 19,
            t + 90,
            xSize - 195,
            0xbdc9d8);
        int total = state.getInteger("total");
        if (total > WirelessMenu.ROWS) {
            int h = Math.max(10, 108 * WirelessMenu.ROWS / total),
                pos = (108 - h) * offset / (total - WirelessMenu.ROWS);
            drawRect(l + xSize - 164, t + 74 + pos, l + xSize - 161, t + 74 + pos + h, 0xff8cccec);
        }
        String status = state.getString("status");
        boolean bad = !"connected".equals(status);
        String message = state.getString("error")
            .isEmpty() ? tr("status." + status) : tr("error." + state.getString("error"));
        fontRendererObj.drawString(bad ? "!" : "\u2022", l + xSize - 152, t + 177, bad ? 0x821225 : 0x214866);
        fontRendererObj.drawString(
            fontRendererObj.trimStringToWidth(message, 124),
            l + xSize - 141,
            t + 177,
            bad || !state.getString("error")
                .isEmpty() ? 0x821225 : 0x253547);
        name.drawTextBox();
        String current = state.getString("currentName");
        String footer = deleting.isEmpty() ? tr("current") + ": " + (current.isEmpty() ? tr("none") : current)
            : tr("delete") + ": " + selectedName();
        fontRendererObj.drawString(shortName(footer, xSize - 30), l + 12, t + 214, 0x26394c);
        fontRendererObj.drawString(
            fontRendererObj.trimStringToWidth(teamPage ? state.getString("teamName") : tr("privateHint"), 140),
            l + xSize - 152,
            t + 56,
            0x344557);
    }

    private void drawDetails(int l, int t) {
        fontRendererObj.drawString(
            fontRendererObj.trimStringToWidth(state.getString("detailName"), xSize - 110),
            l + 12,
            t + 33,
            0x26394c);
        NBTTagList endpoints = state.getTagList("endpoints", 10);
        for (int i = 0; i < endpoints.tagCount(); i++) {
            NBTTagCompound e = endpoints.getCompoundTagAt(i);
            int yy = t + 52 + i * 35;
            drawRect(l + 12, yy, l + xSize - 16, yy + 33, 0xff414c5b);
            String place = e.getString("world") + " ["
                + e.getInteger("dim")
                + "] "
                + e.getInteger("x")
                + ", "
                + e.getInteger("y")
                + ", "
                + e.getInteger("z");
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(place, xSize - 40), l + 17, yy + 5, 0xeaf2ff);
            String status = tr(e.getBoolean("input") ? "input" : "output") + " · "
                + tr("status." + e.getString("status"));
            fontRendererObj
                .drawString(fontRendererObj.trimStringToWidth(status, xSize - 40), l + 17, yy + 20, 0xbad9ee);
        }
        if (endpoints.tagCount() == 0) fontRendererObj.drawString(tr("noEndpoints"), l + 16, t + 64, 0x26394c);
        int total = state.getInteger("endpointTotal");
        if (total > WirelessMenu.ENDPOINT_ROWS) {
            int h = Math.max(10, 140 * WirelessMenu.ENDPOINT_ROWS / total);
            int pos = (140 - h) * endpointOffset / (total - WirelessMenu.ENDPOINT_ROWS);
            drawRect(l + xSize - 15, t + 52 + pos, l + xSize - 12, t + 52 + pos + h, 0xff456480);
        }
        fontRendererObj
            .drawString(fontRendererObj.trimStringToWidth(tr("detailHint"), xSize - 24), l + 12, t + 201, 0x26394c);
        fontRendererObj
            .drawString(fontRendererObj.trimStringToWidth(tr("runtimeStats"), xSize - 24), l + 12, t + 214, 0x26394c);
    }

    private void detailTooltip(int x, int y) {
        int i = (y - guiTop - 52) / 35;
        NBTTagList endpoints = state.getTagList("endpoints", 10);
        if (x < guiLeft + 12 || x >= guiLeft + xSize - 12 || y < guiTop + 52 || i < 0 || i >= endpoints.tagCount())
            return;
        NBTTagCompound e = endpoints.getCompoundTagAt(i);
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add(
            e.getString("world") + " ["
                + e.getInteger("dim")
                + "] "
                + e.getInteger("x")
                + ", "
                + e.getInteger("y")
                + ", "
                + e.getInteger("z"));
        lines.add(tr("status." + e.getString("status")));
        int[] windows = { 5, 60, 3600, 86400 };
        String[] labels = { "5s", "60s", "60min", "24h" };
        for (int j = 0; j < windows.length; j++) lines.add(
            labels[j] + ": "
                + String.format(
                    java.util.Locale.ROOT,
                    "%.4g EU / %.4g A",
                    e.getDouble("eu" + windows[j]),
                    e.getDouble("amps" + windows[j])));
        lines.add(tr("statsMeaning"));
        lines.add(tr("statsResolution"));
        lines.add(tr(e.getInteger("dim") == mc.thePlayer.dimension ? "highlightHint" : "otherDimension"));
        drawHoveringText(lines, x, y, fontRendererObj);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {}

    @Override
    public void drawScreen(int x, int y, float partial) {
        super.drawScreen(x, y, partial);
        if (!detail.isEmpty()) {
            detailTooltip(x, y);
            return;
        }
        if (x >= guiLeft + xSize - 152 && x < guiLeft + xSize - 12 && y >= guiTop + 174 && y < guiTop + 190) {
            String error = state.getString("error");
            drawHoveringText(
                java.util.Arrays.asList(
                    error.isEmpty() ? tr("status." + state.getString("status")) : tr("error." + error),
                    tr("throughput") + ": " + state.getLong("eu") + " EU/t"),
                x,
                y,
                fontRendererObj);
        }
        if (x >= guiLeft + LIST_X && x < guiLeft + xSize - 164 && y >= guiTop + LIST_Y && y < guiTop + 182) {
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
