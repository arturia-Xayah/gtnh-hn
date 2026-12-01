package dev.aeoptimizer.ui.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import appeng.client.gui.ScreenColor;
import appeng.client.gui.widgets.GuiAeButton;
import appeng.client.texture.ExtraBlockTextures;
import appeng.core.localization.ColorUtils;
import dev.aeoptimizer.dispatch.BatchLimitMath;
import dev.aeoptimizer.quantity.QuantityCard;
import dev.aeoptimizer.quantity.QuantitySettings;
import dev.structureterminal.util.AmountExpression;

public final class QuantityPanel extends Gui implements LimitEditor {

    public interface Host {

        void hn$openQuantity();
    }

    private final QuantitySettings settings;
    private final Minecraft mc = Minecraft.getMinecraft();
    private final GuiTextField items, fluids;
    private final GuiButton itemOn, fluidOn, itemMode, fluidMode, apply, cancel;
    private final int x, y;
    private int flags;
    private boolean open = true, invalid;

    private static String tr(String key) {
        return QuantityCard.tr(key);
    }

    public QuantityPanel(QuantitySettings settings, int width, int height) {
        this.settings = settings;
        flags = settings.quantityFlags();
        x = (width - 280) / 2;
        y = (height - 210) / 2;
        items = field(66, settings.quantityItems());
        fluids = field(124, settings.quantityFluids());
        itemOn = button(0, 12, 42, 116, "");
        itemMode = button(1, 138, 42, 130, "");
        fluidOn = button(2, 12, 100, 116, "");
        fluidMode = button(3, 138, 100, 130, "");
        apply = button(4, 12, 180, 122, BatchLimitPanel.tr("apply"));
        cancel = button(5, 146, 180, 122, BatchLimitPanel.tr("cancel"));
        labels();
        items.setFocused(true);
    }

    private GuiButton button(int id, int dx, int dy, int w, String text) {
        return new GuiAeButton(id, x + dx, y + dy, w, 20, text, "");
    }

    private GuiTextField field(int dy, long value) {
        GuiTextField f = new GuiTextField(mc.fontRenderer, x + 12, y + dy, 256, 18);
        f.setMaxStringLength(AmountExpression.LENGTH);
        f.setText(Long.toString(Math.max(1, value)));
        return f;
    }

    private void labels() {
        itemOn.displayString = tr("items") + ": " + tr((flags & 1) != 0 ? "on" : "off");
        fluidOn.displayString = tr("fluids") + ": " + tr((flags & 2) != 0 ? "on" : "off");
        itemMode.displayString = tr((flags & 4) != 0 ? "each" : "sum");
        fluidMode.displayString = tr((flags & 8) != 0 ? "each" : "sum");
    }

    public boolean isOpen() {
        return open;
    }

    public void draw(int mx, int my, int width, int height) {
        if (!settings.hasQuantityCard()) {
            open = false;
            return;
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        drawRect(0, 0, width, height, 0xA0000000);
        mc.getTextureManager()
            .bindTexture(ExtraBlockTextures.GuiTexture("guis/craftAmt.png"));
        ScreenColor.setGuiColor();
        int[] u = { 0, 4, 172 }, v = { 0, 4, 103 }, size = { 4, 1, 4 };
        int[] dx = { 0, 4, 276 }, dy = { 0, 4, 206 }, w = { 4, 272, 4 }, h = { 4, 202, 4 };
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++)
            func_152125_a(x + dx[c], y + dy[r], u[c], v[r], size[c], size[r], w[c], h[r], 256, 256);
        ScreenColor.resetGuiColor();
        int color = ColorUtils.guiTextColorGray.getColor();
        mc.fontRenderer.drawString(tr("title"), x + 12, y + 9, color);
        mc.fontRenderer.drawString(tr("andHint"), x + 12, y + 25, color);
        items.drawTextBox();
        fluids.drawTextBox();
        mc.fontRenderer
            .drawSplitString(tr(invalid ? "invalid" : "hint"), x + 12, y + 150, 256, invalid ? 0x962C26 : color);
        for (GuiButton b : new GuiButton[] { itemOn, itemMode, fluidOn, fluidMode, apply, cancel })
            b.drawButton(mc, mx, my);
        GL11.glPopAttrib();
    }

    private void apply() {
        try {
            long i = BatchLimitMath.parse(items.getText()), f = BatchLimitMath.parse(fluids.getText());
            if (i < 1 || f < 1) throw new IllegalArgumentException();
            settings.setQuantityLimits(flags, i, f);
            open = false;
        } catch (IllegalArgumentException | ArithmeticException e) {
            invalid = true;
        }
    }

    public void click(int mx, int my, int button) {
        items.mouseClicked(mx, my, button);
        fluids.mouseClicked(mx, my, button);
        if (button != 0) return;
        if (itemOn.mousePressed(mc, mx, my)) flags ^= 1;
        if (fluidOn.mousePressed(mc, mx, my)) flags ^= 2;
        if (itemMode.mousePressed(mc, mx, my)) flags ^= 4;
        if (fluidMode.mousePressed(mc, mx, my)) flags ^= 8;
        if (apply.mousePressed(mc, mx, my)) apply();
        if (cancel.mousePressed(mc, mx, my)) open = false;
        labels();
    }

    public void key(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            open = false;
            return;
        }
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            apply();
            return;
        }
        if (key == Keyboard.KEY_TAB) {
            boolean b = items.isFocused();
            items.setFocused(!b);
            fluids.setFocused(b);
            return;
        }
        items.textboxKeyTyped(c, key);
        fluids.textboxKeyTyped(c, key);
        invalid = false;
    }

    public void tick() {
        items.updateCursorCounter();
        fluids.updateCursorCounter();
    }
}
