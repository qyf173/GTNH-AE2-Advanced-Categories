package dev.gtnh.aecategories.client;

import dev.gtnh.aecategories.core.text.Text;
import codechicken.nei.ItemList;
import dev.gtnh.aecategories.client.ui.Ae2NativeTheme;
import dev.gtnh.aecategories.core.category.CategoryIcon;
import dev.gtnh.aecategories.core.category.EssentiaKey;
import dev.gtnh.aecategories.core.category.MinecraftItemAdapter;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Domain-independent icon picker. Icons are visual data, not membership; any
 * of the three icon kinds can be used on any category.
 */
public final class GuiIconPickerScreen extends GuiScreen {

    private static final String[] TABS = {Text.tr("\u7269\u54c1"), Text.tr("\u6d41\u4f53"), Text.tr("\u6e90\u8d28")};
    private static final int ROW_HEIGHT = 18;

    private final CategoryTerminalHost parent;
    private final GuiScreen returnScreen;
    private final String categoryId;
    private final String categoryName;
    private final List<Choice> choices = new ArrayList<Choice>();
    private final List<Choice> filtered = new ArrayList<Choice>();
    private int tab;
    private int scroll;
    private int x;
    private int y;
    private int w;
    private int h;
    private GuiTextField searchField;
    private String searchText = "";
    private String message = "";

    public GuiIconPickerScreen(CategoryTerminalHost parent, GuiScreen returnScreen,
            String categoryId, String categoryName) {
        this.parent = parent;
        this.returnScreen = returnScreen;
        this.categoryId = categoryId;
        this.categoryName = categoryName == null ? "" : categoryName;
    }

    @Override
    public void initGui() {
        this.w = Math.min(460, this.width - 20);
        this.h = Math.min(430, this.height - 20);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
        this.searchField = new GuiTextField(this.fontRendererObj, this.x + 10, this.y + 54, this.w - 20, 16);
        this.searchField.setMaxStringLength(128);
        this.searchField.setText(this.searchText == null ? "" : this.searchText);
        this.searchField.setFocused(true);
        this.loadTab();
        this.refreshFiltered();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        Ae2NativeTheme.panel(this.x, this.y, this.w, this.h);
        Ae2NativeTheme.header(this.x + 4, this.y + 4, this.w - 8, 20);
        this.fontRendererObj.drawString(Text.tr("选择图标"), this.x + 10, this.y + 10, Ae2NativeTheme.TEXT);
        this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(this.categoryName, this.w - 90),
                this.x + 68, this.y + 10, Ae2NativeTheme.TEXT);

        int tabWidth = Math.max(1, (this.w - 20 - 8) / 3);
        for (int i = 0; i < TABS.length; i++) {
            int tx = this.x + 10 + i * (tabWidth + 4);
            Ae2NativeTheme.buttonFrame(tx, this.y + 30, tabWidth, 18);
            if (i == this.tab) Ae2NativeTheme.selectedRow(tx + 1, this.y + 31, tabWidth - 2, 16);
            Ae2NativeTheme.centerText(this.fontRendererObj, TABS[i], tx, this.y + 30, tabWidth, 18,
                    Ae2NativeTheme.TEXT);
        }
        this.searchField.drawTextBox();
        int top = this.y + 78;
        int bottom = this.y + this.h - 38;
        int visible = Math.max(1, (bottom - top) / ROW_HEIGHT);
        int max = Math.max(0, this.filtered.size() - visible);
        if (this.scroll < 0) this.scroll = 0;
        else if (this.scroll > max) this.scroll = max;
        for (int i = 0; i < visible && this.scroll + i < this.filtered.size(); i++) {
            int yy = top + i * ROW_HEIGHT;
            Choice choice = this.filtered.get(this.scroll + i);
            if (mouseX >= this.x + 8 && mouseX < this.x + this.w - 8
                    && mouseY >= yy && mouseY < yy + 16) {
                Ae2NativeTheme.selectedRow(this.x + 8, yy, this.w - 16, 16);
            } else {
                Ae2NativeTheme.buttonFrame(this.x + 8, yy, this.w - 16, 16);
            }
            CategoryIcon icon = choice.icon();
            if (icon != null) {
                CategoryIconRenderer.render(this.fontRendererObj, icon, this.x + 11, yy, 16);
            }
            String label = choice.label == null ? "" : choice.label;
            this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(label, this.w - 44),
                    this.x + 31, yy + 3, Ae2NativeTheme.TEXT);
        }
        if (this.filtered.isEmpty()) {
            this.fontRendererObj.drawString(Text.tr("没有匹配的图标"), this.x + 14, top + 4, Ae2NativeTheme.TEXT);
        }
        if (this.filtered.size() > visible) {
            this.fontRendererObj.drawString(Text.tr("滚轮翻页"), this.x + this.w - 62, this.y + this.h - 52,
                    Ae2NativeTheme.TEXT);
        }
        int buttonY = this.y + this.h - 30;
        Ae2NativeTheme.buttonFrame(this.x + 10, buttonY, 120, 18);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("清除图标"), this.x + 10, buttonY, 120, 18,
                Ae2NativeTheme.TEXT);
        Ae2NativeTheme.buttonFrame(this.x + this.w - 110, buttonY, 100, 18);
        Ae2NativeTheme.centerText(this.fontRendererObj, Text.tr("返回"), this.x + this.w - 110, buttonY, 100, 18,
                Ae2NativeTheme.TEXT);
        if (this.message != null && !this.message.isEmpty()) {
            this.fontRendererObj.drawString(this.fontRendererObj.trimStringToWidth(this.message, this.w - 24),
                    this.x + 12, this.y + this.h - 14, Ae2NativeTheme.TEXT);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return;
        int tabWidth = Math.max(1, (this.w - 20 - 8) / 3);
        for (int i = 0; i < TABS.length; i++) {
            int tx = this.x + 10 + i * (tabWidth + 4);
            if (mouseX >= tx && mouseX < tx + tabWidth && mouseY >= this.y + 30 && mouseY < this.y + 48) {
                if (this.tab != i) {
                    this.tab = i;
                    this.scroll = 0;
                    this.loadTab();
                    this.refreshFiltered();
                }
                return;
            }
        }
        if (mouseX >= this.searchField.xPosition && mouseX < this.searchField.xPosition + this.searchField.width
                && mouseY >= this.searchField.yPosition
                && mouseY < this.searchField.yPosition + this.searchField.height) {
            this.searchField.mouseClicked(mouseX, mouseY, button);
            return;
        }
        this.searchField.setFocused(false);
        int top = this.y + 78;
        int bottom = this.y + this.h - 38;
        int visible = Math.max(1, (bottom - top) / ROW_HEIGHT);
        if (mouseX >= this.x + 8 && mouseX < this.x + this.w - 8
                && mouseY >= top && mouseY < top + visible * ROW_HEIGHT) {
            int index = this.scroll + (mouseY - top) / ROW_HEIGHT;
            if (index >= 0 && index < this.filtered.size()) {
                this.choose(this.filtered.get(index));
            }
            return;
        }
        int buttonY = this.y + this.h - 30;
        if (mouseY >= buttonY && mouseY < buttonY + 18) {
            if (mouseX >= this.x + 10 && mouseX < this.x + 130) {
                this.parent.getCategoryPanel().clearIcon(this.categoryId);
                this.returnToManager();
            } else if (mouseX >= this.x + this.w - 110 && mouseX < this.x + this.w - 10) {
                this.returnToManager();
            }
        }
    }

    private void choose(Choice choice) {
        CategoryIcon icon = choice.icon();
        if (icon == null) {
            this.message = Text.tr("该样本无法作为图标");
            return;
        }
        if (this.parent.getCategoryPanel().setIcon(this.categoryId, icon)) {
            this.parent.setCategoryFeedback(Text.tr("已设置\u300c") + this.categoryName + Text.tr("\u300d的图标"), false);
            this.returnToManager();
        } else {
            this.message = Text.tr("设置图标失败");
        }
    }

    private void returnToManager() {
        this.mc.displayGuiScreen(this.returnScreen);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            this.returnToManager();
            return;
        }
        if (this.searchField.isFocused()) {
            this.searchField.textboxKeyTyped(typedChar, keyCode);
            this.searchText = this.searchField.getText();
            this.scroll = 0;
            this.refreshFiltered();
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = org.lwjgl.input.Mouse.getEventDWheel();
        if (wheel == 0) return;
        int top = this.y + 78;
        int visible = Math.max(1, (this.y + this.h - 38 - top) / ROW_HEIGHT);
        int max = Math.max(0, this.filtered.size() - visible);
        this.scroll = Math.max(0, Math.min(max, this.scroll + (wheel > 0 ? -1 : 1)));
    }

    private void loadTab() {
        this.choices.clear();
        if (this.tab == 0) {
            try {
                if (ItemList.loadFinished && ItemList.items != null) {
                    for (ItemStack stack : ItemList.items) {
                        if (stack == null || stack.getItem() == null) continue;
                        String label;
                        try {
                            label = stack.getDisplayName();
                        } catch (RuntimeException ignored) {
                            label = stack.getItem().getUnlocalizedName();
                        }
                        String registry = "";
                        try {
                            registry = MinecraftItemAdapter.rawRegistryName(stack);
                        } catch (Throwable ignored) {
                        }
                        this.choices.add(new Choice(label, label + "\n" + registry, stack, null));
                    }
                }
            } catch (Throwable ignored) {
                // The picker may open before NEI finishes; it will be empty.
            }
        } else if (this.tab == 1) {
            for (FluidAttributeIndex.Entry entry : FluidAttributeIndex.INSTANCE.entries()) {
                this.choices.add(new Choice(entry.name, entry.name + "\n" + entry.registryName, null,
                        CategoryIcon.fromFluid(entry.registryName)));
            }
        } else {
            try {
                Class<?> aspectClass = Class.forName("thaumcraft.api.aspects.Aspect");
                Field aspectsField = aspectClass.getField("aspects");
                Object value = aspectsField.get(null);
                if (value instanceof Map) {
                    for (Object entryObject : ((Map<?, ?>) value).entrySet()) {
                        Map.Entry<?, ?> entry = (Map.Entry<?, ?>) entryObject;
                        Object aspect = entry.getValue();
                        if (aspect == null) continue;
                        String tag = String.valueOf(aspectClass.getMethod("getTag").invoke(aspect));
                        if (tag.trim().isEmpty()) continue;
                        String label = ResourceNames.essentia(new EssentiaKey(tag));
                        this.choices.add(new Choice(label, label + "\n" + tag, null,
                                CategoryIcon.fromEssentia(tag)));
                    }
                }
            } catch (Throwable ignored) {
                // Thaumcraft is optional.
            }
        }
    }

    private void refreshFiltered() {
        this.filtered.clear();
        String query = this.searchText == null ? "" : this.searchText.trim().toLowerCase(Locale.ROOT);
        int limit = query.isEmpty() ? 500 : Integer.MAX_VALUE;
        for (Choice choice : this.choices) {
            if (this.filtered.size() >= limit) break;
            if (query.isEmpty() || choice.search.toLowerCase(Locale.ROOT).contains(query)) {
                this.filtered.add(choice);
            }
        }
    }

    private static final class Choice {
        final String label;
        final String search;
        final ItemStack stack;
        private CategoryIcon icon;

        Choice(String label, String search, ItemStack stack, CategoryIcon icon) {
            this.label = label;
            this.search = search;
            this.stack = stack;
            this.icon = icon;
        }

        CategoryIcon icon() {
            if (this.icon == null && this.stack != null) {
                this.icon = CategoryIcon.fromStack(this.stack);
            }
            return this.icon;
        }
    }
}
