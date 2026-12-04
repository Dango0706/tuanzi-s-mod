package me.tuanzi.client.gui.screens.stats;

import fr.minevegas.casino.CasinoMachine;
import me.tuanzi.casino.stats.CasinoStatsData;
import me.tuanzi.client.casino.CasinoStatsClientCache;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.ItemDisplayWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 原版统计信息界面的「赌场」标签页。
 */
@Environment(EnvType.CLIENT)
public final class CasinoStatisticsTab extends GridLayoutTab {
    private static final Component TITLE = Component.translatable("stat.tuanzis_mod.casinoButton");
    private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
    private static final int FILTER_BTN_HEIGHT = 18;
    private static final int FILTER_GAP = 3;
    private static final int LIST_ROW_WIDTH = 344;

    private final Minecraft minecraft;
    private final Font font;
    private final List<String> filterKeys = new ArrayList<>();
    private final List<Button> filterButtons = new ArrayList<>();
    private final CasinoStatisticsList list;

    private String selectedMachine = "all";
    private SortColumn sortColumn = SortColumn.BET;
    private boolean sortAscending = false;
    private ScreenRectangle lastRect;

    public CasinoStatisticsTab(Minecraft minecraft, Font font, int screenWidth, int contentHeight, int headerHeight) {
        super(TITLE);
        this.minecraft = minecraft;
        this.font = font;

        this.filterKeys.add("all");
        this.filterKeys.addAll(CasinoStatsData.MACHINE_TYPES);

        for (String key : this.filterKeys) {
            Component label = filterLabel(key);
            Button btn = Button.builder(label, b -> this.selectMachine(key))
                    .size(44, FILTER_BTN_HEIGHT)
                    .tooltip(Tooltip.create(fullMachineName(key)))
                    .build();
            this.filterButtons.add(btn);
        }

        int filterHeight = computeFilterHeight(screenWidth);
        this.list = new CasinoStatisticsList(minecraft, screenWidth, Math.max(40, contentHeight - filterHeight), headerHeight + filterHeight);
        this.updateFilterButtonStates();
        this.rebuildEntries();
    }

    public void refresh() {
        this.rebuildEntries();
    }

    private void selectMachine(String machineKey) {
        if (!this.selectedMachine.equals(machineKey)) {
            this.selectedMachine = machineKey;
            this.updateFilterButtonStates();
            this.rebuildEntries();
        }
    }

    private void toggleSort(SortColumn column) {
        if (this.sortColumn == column) {
            this.sortAscending = !this.sortAscending;
        } else {
            this.sortColumn = column;
            this.sortAscending = false;
        }
        this.rebuildEntries();
    }

    private void updateFilterButtonStates() {
        for (int i = 0; i < this.filterKeys.size(); i++) {
            String key = this.filterKeys.get(i);
            this.filterButtons.get(i).active = !key.equals(this.selectedMachine);
        }
    }

    private int computeFilterHeight(int width) {
        boolean singleRow = width >= 380;
        return singleRow ? (FILTER_BTN_HEIGHT + 8) : (FILTER_BTN_HEIGHT * 2 + FILTER_GAP + 8);
    }

    @Override
    public void visitChildren(Consumer<AbstractWidget> childrenConsumer) {
        for (Button btn : this.filterButtons) {
            childrenConsumer.accept(btn);
        }
        childrenConsumer.accept(this.list);
    }

    @Override
    public void doLayout(ScreenRectangle rect) {
        this.lastRect = rect;
        int width = rect.width();
        int top = rect.top();
        boolean singleRow = width >= 380;
        int cols = singleRow ? 8 : 4;
        int maxBarWidth = Math.min(width - 16, singleRow ? 420 : 320);
        int btnWidth = Math.max(36, (maxBarWidth - (cols - 1) * FILTER_GAP) / cols);
        int actualBarWidth = cols * btnWidth + (cols - 1) * FILTER_GAP;
        int startX = rect.left() + (width - actualBarWidth) / 2;
        int startY = top + 4;

        for (int i = 0; i < this.filterButtons.size(); i++) {
            int row = i / cols;
            int col = i % cols;
            Button btn = this.filterButtons.get(i);
            btn.setX(startX + col * (btnWidth + FILTER_GAP));
            btn.setY(startY + row * (FILTER_BTN_HEIGHT + FILTER_GAP));
            btn.setWidth(btnWidth);
            btn.setHeight(FILTER_BTN_HEIGHT);
        }

        int filterHeight = computeFilterHeight(width);
        int listHeight = Math.max(40, rect.height() - filterHeight);
        this.list.updateSizeAndPosition(width, listHeight, top + filterHeight);
    }

    private void rebuildEntries() {
        this.list.rebuild();
    }

    private static Component filterLabel(String key) {
        if ("all".equals(key)) {
            return Component.translatable("gui.tuanzis_mod.casino_stats.filter.all");
        }
        return Component.translatable("gui.tuanzis_mod.casino_stats.filter." + key);
    }

    private static Component fullMachineName(String key) {
        if ("all".equals(key)) {
            return Component.translatable("gui.tuanzis_mod.casino_stats.scope.all");
        }
        return CasinoMachine.typeName(key);
    }

    private static ItemStack machineIcon(String type) {
        Identifier itemId = Identifier.fromNamespaceAndPath("roulettecasino", CasinoMachine.blockId(type));
        Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(Items.GOLD_BLOCK);
        return new ItemStack(item);
    }

    private enum SortColumn {
        BET, WON, LOST, NET
    }

    @Environment(EnvType.CLIENT)
    private final class CasinoStatisticsList extends ContainerObjectSelectionList<CasinoStatisticsList.Entry> {
        public CasinoStatisticsList(Minecraft minecraft, int width, int height, int y) {
            super(minecraft, width, height, y, 24);
        }

        @Override
        public int getRowWidth() {
            return LIST_ROW_WIDTH;
        }

        @Override
        protected void extractListBackground(GuiGraphicsExtractor graphics) {
        }

        @Override
        protected void extractListSeparators(GuiGraphicsExtractor graphics) {
        }

        public void rebuild() {
            this.clearEntries();
            CasinoStatsData.PlayerCasinoStats allStats = CasinoStatsClientCache.current();
            boolean isAll = "all".equals(CasinoStatisticsTab.this.selectedMachine);
            CasinoStatsData.MachineStats scoped = isAll
                    ? allStats.computeTotal()
                    : allStats.machine(CasinoStatisticsTab.this.selectedMachine);

            this.addEntry(new SummaryEntry(CasinoStatisticsTab.this.selectedMachine, scoped));

            if (scoped.isEmpty()) {
                this.addEntry(new EmptyEntry(Component.translatable("gui.tuanzis_mod.casino_stats.empty")));
                return;
            }

            if (isAll) {
                this.addEntry(new SectionHeaderEntry(Component.translatable("gui.tuanzis_mod.casino_stats.section.machines")));
                for (String type : CasinoStatsData.MACHINE_TYPES) {
                    this.addEntry(new MachineRow(type, allStats.machine(type)));
                }
            }

            if (!scoped.items().isEmpty()) {
                this.addEntry(new SectionHeaderEntry(Component.translatable("gui.tuanzis_mod.casino_stats.section.items")));
                this.addEntry(new ItemHeaderEntry());
                List<Map.Entry<Identifier, CasinoStatsData.ItemStat>> rows = new ArrayList<>(scoped.items().entrySet());
                rows.sort(itemComparator());
                for (Map.Entry<Identifier, CasinoStatsData.ItemStat> entry : rows) {
                    Item item = BuiltInRegistries.ITEM.getOptional(entry.getKey()).orElse(Items.BARRIER);
                    this.addEntry(new ItemRow(item, entry.getKey(), entry.getValue()));
                }
            }
            this.setScrollAmount(0.0D);
        }

        private Comparator<Map.Entry<Identifier, CasinoStatsData.ItemStat>> itemComparator() {
            Comparator<Map.Entry<Identifier, CasinoStatsData.ItemStat>> base = switch (CasinoStatisticsTab.this.sortColumn) {
                case BET -> Comparator.comparingLong(e -> e.getValue().bet());
                case WON -> Comparator.comparingLong(e -> e.getValue().won());
                case LOST -> Comparator.comparingLong(e -> e.getValue().lost());
                case NET -> Comparator.comparingLong(e -> e.getValue().netProfit());
            };
            if (!CasinoStatisticsTab.this.sortAscending) {
                base = base.reversed();
            }
            return base.thenComparing(e -> e.getKey().toString());
        }

        @Environment(EnvType.CLIENT)
        private abstract static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        }

        @Environment(EnvType.CLIENT)
        private final class SummaryEntry extends Entry {
            private final Component scopeLine;
            private final Component countsLine;
            private final Component winRateLine;

            private SummaryEntry(String scopeKey, CasinoStatsData.MachineStats stats) {
                this.scopeLine = fullMachineName(scopeKey);
                this.countsLine = Component.translatable(
                        "gui.tuanzis_mod.casino_stats.summary.counts",
                        stats.gamesPlayed(),
                        stats.wins(),
                        stats.losses(),
                        stats.pushes()
                );
                String rate = String.format(Locale.ROOT, "%.1f%%", stats.winRate() * 100.0D);
                this.winRateLine = Component.translatable("gui.tuanzis_mod.casino_stats.summary.win_rate", rate);
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
                int left = this.getContentX();
                int right = this.getContentRight();
                int top = this.getContentY();
                graphics.fill(left, top, right, top + this.getContentHeight(), 0x44000000);
                graphics.text(CasinoStatisticsTab.this.font, this.scopeLine, left + 4, top + 1, 0xFFFFAA00);
                graphics.text(CasinoStatisticsTab.this.font, this.winRateLine, right - CasinoStatisticsTab.this.font.width(this.winRateLine) - 4, top + 1, 0xFF55FFFF);
                graphics.text(CasinoStatisticsTab.this.font, this.countsLine, left + 4, top + 11, 0xFFE0E0E0);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        @Environment(EnvType.CLIENT)
        private final class SectionHeaderEntry extends Entry {
            private final Component text;

            private SectionHeaderEntry(Component text) {
                this.text = text;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
                int y = this.getContentYMiddle() - 4;
                graphics.text(CasinoStatisticsTab.this.font, this.text, this.getContentX() + 2, y, 0xFFFFD966);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        @Environment(EnvType.CLIENT)
        private final class EmptyEntry extends Entry {
            private final Component text;

            private EmptyEntry(Component text) {
                this.text = text;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
                int y = this.getContentYMiddle() - 4;
                int x = this.getContentXMiddle() - CasinoStatisticsTab.this.font.width(this.text) / 2;
                graphics.text(CasinoStatisticsTab.this.font, this.text, x, y, 0xFFAAAAAA);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        @Environment(EnvType.CLIENT)
        private final class MachineRow extends Entry {
            private final String machineType;
            private final CasinoStatsData.MachineStats stats;
            private final ItemDisplayWidget iconWidget;
            private final Component nameText;

            private MachineRow(String machineType, CasinoStatsData.MachineStats stats) {
                this.machineType = machineType;
                this.stats = stats;
                ItemStack icon = machineIcon(machineType);
                this.nameText = CasinoMachine.typeName(machineType);
                this.iconWidget = new ItemDisplayWidget(CasinoStatisticsTab.this.minecraft, 1, 1, 18, 18, this.nameText, icon, false, false);
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                // 本版本 MouseButtonInfo 的左键编号为 1（见 AbstractWidget#isValidClickButton），
                // 早期版本为 0，此处同时兼容两者，避免点击机器行无法切换筛选。
                if (event.button() == 1 || event.button() == 0) {
                    CasinoStatisticsTab.this.selectMachine(this.machineType);
                    return true;
                }
                return super.mouseClicked(event, doubleClick);
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
                int left = this.getContentX();
                int top = this.getContentY();
                int right = this.getContentRight();
                if (hovered) {
                    graphics.fill(left, top, right, top + this.getContentHeight(), 0x33FFFFFF);
                }
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, left, top, 18, 18);
                this.iconWidget.setPosition(left, top);
                this.iconWidget.extractRenderState(graphics, mouseX, mouseY, a);

                int textY = this.getContentYMiddle() - 4;
                int nameColor = this.stats.gamesPlayed() > 0L ? 0xFFFFFFFF : 0xFF888888;
                graphics.text(CasinoStatisticsTab.this.font, this.nameText, left + 22, textY, nameColor);

                Component summary = Component.translatable(
                        "gui.tuanzis_mod.casino_stats.machine_row.stats",
                        this.stats.gamesPlayed(),
                        this.stats.wins(),
                        this.stats.losses(),
                        this.stats.pushes()
                );
                int summaryColor = this.stats.gamesPlayed() > 0L ? 0xFFD0D0D0 : 0xFF777777;
                graphics.text(CasinoStatisticsTab.this.font, summary, right - CasinoStatisticsTab.this.font.width(summary) - 4, textY, summaryColor);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of(this.iconWidget);
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of(this.iconWidget);
            }
        }

        @Environment(EnvType.CLIENT)
        private final class ItemHeaderEntry extends Entry {
            private final List<Button> sortButtons = new ArrayList<>();

            private ItemHeaderEntry() {
                addSortBtn(SortColumn.BET, "gui.tuanzis_mod.casino_stats.col.bet");
                addSortBtn(SortColumn.WON, "gui.tuanzis_mod.casino_stats.col.won");
                addSortBtn(SortColumn.LOST, "gui.tuanzis_mod.casino_stats.col.lost");
                addSortBtn(SortColumn.NET, "gui.tuanzis_mod.casino_stats.col.net");
            }

            private void addSortBtn(SortColumn col, String langKey) {
                Component base = Component.translatable(langKey);
                Component label = CasinoStatisticsTab.this.sortColumn == col
                        ? base.copy().append(CasinoStatisticsTab.this.sortAscending ? " ▲" : " ▼")
                        : base;
                Button btn = Button.builder(label, b -> CasinoStatisticsTab.this.toggleSort(col))
                        .size(48, 16)
                        .build();
                this.sortButtons.add(btn);
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
                int left = this.getContentX();
                int right = this.getContentRight();
                int top = this.getContentY();
                graphics.text(CasinoStatisticsTab.this.font, Component.translatable("gui.tuanzis_mod.casino_stats.col.item"), left + 4, top + 4, 0xFFCCCCCC);
                for (int i = 0; i < this.sortButtons.size(); i++) {
                    int colRight = right - (3 - i) * 50 - 2;
                    Button btn = this.sortButtons.get(i);
                    btn.setPosition(colRight - 48, top + 1);
                    btn.extractRenderState(graphics, mouseX, mouseY, a);
                }
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return this.sortButtons;
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return this.sortButtons;
            }
        }

        @Environment(EnvType.CLIENT)
        private final class ItemRow extends Entry {
            private final ItemStack stack;
            private final Component itemName;
            private final CasinoStatsData.ItemStat stat;
            private final ItemDisplayWidget itemWidget;

            private ItemRow(Item item, Identifier id, CasinoStatsData.ItemStat stat) {
                this.stack = item == Items.AIR ? new ItemStack(Items.BARRIER) : new ItemStack(item);
                this.itemName = item == Items.AIR ? Component.literal(id.toString()) : this.stack.getHoverName();
                this.stat = stat;
                this.itemWidget = new ItemDisplayWidget(CasinoStatisticsTab.this.minecraft, 1, 1, 18, 18, this.itemName, this.stack, false, true);
            }

            @Override
            public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
                int left = this.getContentX();
                int top = this.getContentY();
                int right = this.getContentRight();
                int index = CasinoStatisticsList.this.children().indexOf(this);
                int rowBg = (index % 2 == 0) ? 0x18FFFFFF : 0x08000000;
                graphics.fill(left, top, right, top + this.getContentHeight(), rowBg);

                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, left, top, 18, 18);
                this.itemWidget.setPosition(left, top);
                this.itemWidget.extractRenderState(graphics, mouseX, mouseY, a);

                int textY = this.getContentYMiddle() - 4;
                int maxNameWidth = Math.max(40, (right - 205) - (left + 22));
                String clipped = CasinoStatisticsTab.this.font.plainSubstrByWidth(this.itemName.getString(), maxNameWidth);
                graphics.text(CasinoStatisticsTab.this.font, clipped, left + 22, textY, 0xFFFFFFFF);

                drawRightAligned(graphics, Long.toString(this.stat.bet()), right - 152, textY, 0xFFE0E0E0);
                drawRightAligned(graphics, Long.toString(this.stat.won()), right - 102, textY, 0xFF55FF55);
                drawRightAligned(graphics, Long.toString(this.stat.lost()), right - 52, textY, 0xFFFF5555);

                long net = this.stat.netProfit();
                String netStr = net > 0L ? "+" + net : Long.toString(net);
                int netColor = net > 0L ? 0xFF55FF55 : (net < 0L ? 0xFFFF5555 : 0xFFAAAAAA);
                drawRightAligned(graphics, netStr, right - 2, textY, netColor);
            }

            private void drawRightAligned(GuiGraphicsExtractor graphics, String msg, int rightX, int y, int color) {
                graphics.text(CasinoStatisticsTab.this.font, msg, rightX - CasinoStatisticsTab.this.font.width(msg), y, color);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of(this.itemWidget);
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of(this.itemWidget);
            }
        }
    }
}
