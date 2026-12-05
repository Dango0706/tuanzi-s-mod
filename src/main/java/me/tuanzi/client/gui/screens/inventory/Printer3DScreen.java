package me.tuanzi.client.gui.screens.inventory;

import me.tuanzi.block.entity.Printer3DBlockEntity;
import me.tuanzi.network.canvas.Printer3DActionC2SPacket;
import me.tuanzi.world.canvas.CanvasPrintCalculator;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.inventory.canvas.Printer3DMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * 3D 打印机操作界面：放入画布与打印原料、选择缩放倍率、预览消耗并执行打印。
 */
@Environment(EnvType.CLIENT)
public class Printer3DScreen extends AbstractContainerScreen<Printer3DMenu> {
    private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
    private static final int LABEL_COLOR = 0xFF404040;
    private static final int[] SCALE_OPTIONS = {1, 2, 4, 8, 16};

    private final Button[] scaleButtons = new Button[SCALE_OPTIONS.length];
    private Button printBtn;

    public Printer3DScreen(Printer3DMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 178);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 84;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        for (int i = 0; i < SCALE_OPTIONS.length; i++) {
            final int scaleVal = SCALE_OPTIONS[i];
            scaleButtons[i] = this.addRenderableWidget(
                    Button.builder(Component.literal(scaleVal + "x"),
                                    btn -> ClientPlayNetworking.send(new Printer3DActionC2SPacket(
                                            this.menu.getBlockPos(), Printer3DActionC2SPacket.ACTION_SELECT_SCALE, scaleVal)))
                            .bounds(x + 8 + i * 24, y + 42, 22, 14)
                            .build()
            );
        }

        this.printBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.printer.print_btn"),
                                btn -> ClientPlayNetworking.send(new Printer3DActionC2SPacket(
                                        this.menu.getBlockPos(),
                                        this.menu.isPrinting() ? Printer3DActionC2SPacket.ACTION_CANCEL : Printer3DActionC2SPacket.ACTION_PRINT,
                                        this.menu.getSelectedScale())))
                        .bounds(x + 130, y + 42, 38, 14)
                        .build()
        );
        updateButtonStates();
    }

    private void updateButtonStates() {
        int size = this.menu.getCanvasSize();
        CanvasType type = this.menu.getCanvasType();
        int selected = this.menu.getSelectedScale();
        boolean printing = this.menu.isPrinting();
        List<Integer> allowed = CanvasPrintCalculator.getAllowedScales(size, type);

        for (int i = 0; i < SCALE_OPTIONS.length; i++) {
            int val = SCALE_OPTIONS[i];
            Button btn = scaleButtons[i];
            if (btn != null) {
                boolean valid = allowed.contains(val);
                btn.active = !printing && valid && val != selected;
                btn.setMessage(Component.literal(val == selected ? ("[" + val + "x]") : (val + "x")));
            }
        }
        if (printBtn != null) {
            if (printing) {
                printBtn.setMessage(Component.translatable("gui.tuanzis_mod.printer.cancel_btn"));
                printBtn.active = true;
            } else {
                printBtn.setMessage(Component.translatable("gui.tuanzis_mod.printer.print_btn"));
                printBtn.active = this.menu.getStatusCode() == Printer3DBlockEntity.STATUS_READY;
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int x = this.leftPos;
        int y = this.topPos;
        EaselScreen.drawContainerPanel(graphics, x, y, this.imageWidth, this.imageHeight);
        // 槽位底框：画布(16,22) 原料(52,22) 输出(140,22)
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, x + 15, y + 21, 18, 18);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, x + 51, y + 21, 18, 18);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, x + 139, y + 21, 18, 18);

        // 进度条底槽 (74, 24) 宽 60 高 12
        int barX = x + 74;
        int barY = y + 24;
        int barW = 60;
        int barH = 12;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF8B8B8B);
        graphics.fill(barX + 1, barY + 1, barX + barW - 1, barY + barH - 1, 0xFF373737);
        if (this.menu.isPrinting()) {
            int total = Math.max(1, this.menu.getTargetCost());
            int consumed = Math.max(0, Math.min(total, this.menu.getConsumedMaterial()));
            int fillW = (int) Math.round((double) consumed * (barW - 2) / total);
            int fillColor = this.menu.getStatusCode() == Printer3DBlockEntity.STATUS_WAITING_MATERIAL
                    ? 0xFFD99B26
                    : 0xFF3DA63D;
            if (fillW > 0) {
                graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, fillColor);
            }
        }

        EaselScreen.drawPlayerInventorySlots(graphics, x, y, 96);
        updateButtonStates();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR, false);
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, LABEL_COLOR, false);

        graphics.text(this.font, "+", 40, 26, LABEL_COLOR, false);
        if (this.menu.isPrinting()) {
            int total = Math.max(1, this.menu.getTargetCost());
            int consumed = Math.max(0, Math.min(total, this.menu.getConsumedMaterial()));
            int pct = (int) Math.min(100, Math.round(consumed * 100.0 / total));
            String pctText = pct + "%";
            int tx = 74 + (60 - this.font.width(pctText)) / 2;
            graphics.text(this.font, pctText, tx, 26, 0xFFFFFFFF, true);
        } else {
            graphics.text(this.font, "→", 100, 26, LABEL_COLOR, false);
        }

        int status = this.menu.getStatusCode();
        if (status != Printer3DBlockEntity.STATUS_NO_CANVAS) {
            int displayCost = this.menu.isPrinting() ? this.menu.getTargetCost() : this.menu.getCost();
            Component costText = Component.translatable("gui.tuanzis_mod.printer.cost", displayCost);
            Component voxelText = Component.translatable("gui.tuanzis_mod.printer.voxels", this.menu.getNonEmptyVoxels(), this.menu.getVoxelLimit());
            graphics.text(this.font, costText, 8, 59, 0xFF1F5A1F, false);
            int voxelX = Math.max(8 + this.font.width(costText) + 6, 168 - this.font.width(voxelText));
            graphics.text(this.font, voxelText, voxelX, 59, LABEL_COLOR, false);
        }

        Component statusText = switch (status) {
            case Printer3DBlockEntity.STATUS_READY -> Component.translatable("gui.tuanzis_mod.printer.status.ready");
            case Printer3DBlockEntity.STATUS_NO_CANVAS -> Component.translatable("gui.tuanzis_mod.printer.status.no_canvas");
            case Printer3DBlockEntity.STATUS_UNSET_TYPE -> Component.translatable("gui.tuanzis_mod.printer.status.unset_type");
            case Printer3DBlockEntity.STATUS_EMPTY_CANVAS -> Component.translatable("gui.tuanzis_mod.printer.status.empty_canvas");
            case Printer3DBlockEntity.STATUS_EXCEEDS_LIMIT -> Component.translatable("gui.tuanzis_mod.printer.status.exceeds_limit");
            case Printer3DBlockEntity.STATUS_NO_MATERIAL -> Component.translatable("gui.tuanzis_mod.printer.status.no_material");
            case Printer3DBlockEntity.STATUS_OUTPUT_FULL -> Component.translatable("gui.tuanzis_mod.printer.status.output_full");
            case Printer3DBlockEntity.STATUS_CORRUPTED -> Component.translatable("gui.tuanzis_mod.printer.status.corrupted");
            case Printer3DBlockEntity.STATUS_PRINTING -> Component.translatable(
                    "gui.tuanzis_mod.printer.status.printing", this.menu.getConsumedMaterial(), this.menu.getTargetCost());
            case Printer3DBlockEntity.STATUS_WAITING_MATERIAL -> Component.translatable(
                    "gui.tuanzis_mod.printer.status.waiting_material", this.menu.getConsumedMaterial(), this.menu.getTargetCost());
            default -> Component.empty();
        };
        int statusColor = switch (status) {
            case Printer3DBlockEntity.STATUS_READY, Printer3DBlockEntity.STATUS_PRINTING -> 0xFF1F7A1F;
            case Printer3DBlockEntity.STATUS_WAITING_MATERIAL -> 0xFFB06800;
            default -> 0xFFB02020;
        };
        graphics.text(this.font, statusText, 8, 71, statusColor, false);
    }
}
