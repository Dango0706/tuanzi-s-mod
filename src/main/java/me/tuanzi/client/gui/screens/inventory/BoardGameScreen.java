package me.tuanzi.client.gui.screens.inventory;

import me.tuanzi.game.board.BoardGameType;
import me.tuanzi.network.BoardGameActionC2SPacket;
import me.tuanzi.world.inventory.BoardGameMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 棋盘对局设置、应战确认与对局操作界面。
 */
@Environment(EnvType.CLIENT)
public class BoardGameScreen extends AbstractContainerScreen<BoardGameMenu> {
    private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
    private static final int LABEL_COLOR = 0xFF404040;

    private Button sideToggleBtn;
    private Button confirmWaitingBtn;
    private Button cancelWaitingBtn;

    private Button autoFillBtn;
    private Button acceptChallengeBtn;
    private Button declineChallengeBtn;

    private Button resignBtn;
    private Button drawActionBtn;
    private Button rejectDrawBtn;

    private boolean resignConfirmPending = false;

    public BoardGameScreen(BoardGameMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 194);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 100;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        // ===== 模式 0：房主设置 =====
        this.sideToggleBtn = this.addRenderableWidget(
                Button.builder(Component.empty(), btn -> sendAction(BoardGameActionC2SPacket.ACTION_TOGGLE_SIDE))
                        .bounds(x + 8, y + 22, 160, 18)
                        .build()
        );
        this.confirmWaitingBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.confirm_waiting"),
                                btn -> sendAction(BoardGameActionC2SPacket.ACTION_CONFIRM_WAITING))
                        .bounds(x + 52, y + 72, 76, 18)
                        .build()
        );
        this.cancelWaitingBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.cancel_waiting"),
                                btn -> sendAction(BoardGameActionC2SPacket.ACTION_CANCEL_WAITING))
                        .bounds(x + 132, y + 72, 36, 18)
                        .build()
        );

        // ===== 模式 1：挑战者应战 =====
        this.autoFillBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.auto_fill"),
                                btn -> sendAction(BoardGameActionC2SPacket.ACTION_AUTO_FILL_WAGER))
                        .bounds(x + 54, y + 47, 70, 18)
                        .build()
        );
        this.acceptChallengeBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.accept_challenge"),
                                btn -> sendAction(BoardGameActionC2SPacket.ACTION_ACCEPT_CHALLENGE))
                        .bounds(x + 8, y + 76, 94, 18)
                        .build()
        );
        this.declineChallengeBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.decline_challenge"),
                                btn -> sendAction(BoardGameActionC2SPacket.ACTION_DECLINE_CHALLENGE))
                        .bounds(x + 106, y + 76, 62, 18)
                        .build()
        );

        // ===== 模式 2：对局中认输/和棋操作 =====
        this.resignBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.resign"),
                                btn -> {
                                    if (!resignConfirmPending) {
                                        resignConfirmPending = true;
                                        updateButtonStates();
                                    } else {
                                        resignConfirmPending = false;
                                        sendAction(BoardGameActionC2SPacket.ACTION_RESIGN);
                                    }
                                })
                        .bounds(x + 18, y + 36, 140, 20)
                        .build()
        );
        this.drawActionBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.offer_draw"),
                                btn -> {
                                    resignConfirmPending = false;
                                    sendAction(BoardGameActionC2SPacket.ACTION_OFFER_OR_ACCEPT_DRAW);
                                })
                        .bounds(x + 18, y + 64, 140, 20)
                        .build()
        );
        this.rejectDrawBtn = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.tuanzis_mod.board_game.reject_draw"),
                                btn -> {
                                    resignConfirmPending = false;
                                    sendAction(BoardGameActionC2SPacket.ACTION_REJECT_DRAW);
                                })
                        .bounds(x + 18, y + 90, 140, 20)
                        .build()
        );

        updateButtonStates();
    }

    private void sendAction(int action) {
        ClientPlayNetworking.send(new BoardGameActionC2SPacket(this.menu.getBlockPos(), action));
    }

    private void updateButtonStates() {
        int mode = this.menu.getMode();
        BoardGameType gameType = this.menu.getGameType();
        boolean hostFirst = this.menu.isHostFirst();
        boolean wagerEnabled = this.menu.isWagerEnabled();
        boolean hasOppDraw = this.menu.hasDrawOfferFromOpponent();
        boolean hasSelfDraw = this.menu.hasDrawOfferFromSelf();

        boolean isHostMode = mode == BoardGameMenu.MODE_HOST_SETUP;
        boolean isChalMode = mode == BoardGameMenu.MODE_CHALLENGER_ACCEPT;
        boolean isMatchMode = mode == BoardGameMenu.MODE_MATCH_ACTIONS;

        if (sideToggleBtn != null) {
            sideToggleBtn.visible = isHostMode;
            Component sideName = Component.translatable(gameType.getSideKey(hostFirst));
            sideToggleBtn.setMessage(Component.translatable("gui.tuanzis_mod.board_game.host_side_btn", sideName));
        }
        if (confirmWaitingBtn != null) {
            confirmWaitingBtn.visible = isHostMode;
        }
        if (cancelWaitingBtn != null) {
            cancelWaitingBtn.visible = isHostMode;
        }

        if (autoFillBtn != null) {
            autoFillBtn.visible = isChalMode && wagerEnabled;
        }
        if (acceptChallengeBtn != null) {
            acceptChallengeBtn.visible = isChalMode;
            acceptChallengeBtn.active = this.menu.isWagerMatched();
        }
        if (declineChallengeBtn != null) {
            declineChallengeBtn.visible = isChalMode;
        }

        if (resignBtn != null) {
            resignBtn.visible = isMatchMode;
            resignBtn.setMessage(resignConfirmPending
                    ? Component.translatable("gui.tuanzis_mod.board_game.resign_confirm").withStyle(ChatFormatting.RED)
                    : Component.translatable("gui.tuanzis_mod.board_game.resign"));
        }
        if (drawActionBtn != null) {
            drawActionBtn.visible = isMatchMode;
            if (hasOppDraw) {
                drawActionBtn.active = true;
                drawActionBtn.setMessage(Component.translatable("gui.tuanzis_mod.board_game.accept_draw").withStyle(ChatFormatting.GREEN));
            } else if (hasSelfDraw) {
                drawActionBtn.active = false;
                drawActionBtn.setMessage(Component.translatable("gui.tuanzis_mod.board_game.draw_sent"));
            } else {
                drawActionBtn.active = true;
                drawActionBtn.setMessage(Component.translatable("gui.tuanzis_mod.board_game.offer_draw"));
            }
        }
        if (rejectDrawBtn != null) {
            rejectDrawBtn.visible = isMatchMode && hasOppDraw;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        updateButtonStates();
        int x = this.leftPos;
        int y = this.topPos;
        int mode = this.menu.getMode();

        if (mode == BoardGameMenu.MODE_MATCH_ACTIONS) {
            EaselScreen.drawContainerPanel(graphics, x, y, this.imageWidth, 124);
            return;
        }

        EaselScreen.drawContainerPanel(graphics, x, y, this.imageWidth, this.imageHeight);
        // 房主赌注槽底框 (26, 48 -> 25, 47)
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, x + 25, y + 47, 18, 18);
        if (mode == BoardGameMenu.MODE_CHALLENGER_ACCEPT && this.menu.isWagerEnabled()) {
            // 挑战者赌注槽底框 (134, 48 -> 133, 47)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, x + 133, y + 47, 18, 18);
        }
        EaselScreen.drawPlayerInventorySlots(graphics, x, y, 112);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR, false);
        int mode = this.menu.getMode();
        if (mode != BoardGameMenu.MODE_MATCH_ACTIONS) {
            graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, LABEL_COLOR, false);
        }

        BoardGameType gameType = this.menu.getGameType();
        if (mode == BoardGameMenu.MODE_HOST_SETUP) {
            ItemStack hostStack = this.menu.getHostWagerStack();
            if (hostStack.isEmpty()) {
                graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.friendly_hint"),
                        50, 48, 0xFF007A33, false);
                graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.wager_slot_hint"),
                        50, 58, 0xFF555555, false);
            } else {
                graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.wager_selected",
                        hostStack.getHoverName(), hostStack.getCount()), 50, 52, 0xFF994C00, false);
            }
        } else if (mode == BoardGameMenu.MODE_CHALLENGER_ACCEPT) {
            boolean chalFirst = !this.menu.isHostFirst();
            Component chalSide = Component.translatable(gameType.getSideKey(chalFirst));
            graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.your_side", chalSide),
                    8, 22, LABEL_COLOR, false);

            if (!this.menu.isWagerEnabled()) {
                graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.friendly_match"),
                        50, 52, 0xFF007A33, false);
            } else {
                graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.host_wager_label"),
                        8, 36, 0xFF555555, false);
                graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.your_wager_label"),
                        120, 36, 0xFF555555, false);
                if (!this.menu.isWagerMatched()) {
                    graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.wager_need_match"),
                            8, 66, 0xFFAA0000, false);
                }
            }
        } else if (mode == BoardGameMenu.MODE_MATCH_ACTIONS) {
            graphics.text(this.font, Component.translatable("gui.tuanzis_mod.board_game.match_actions_hint"),
                    18, 22, 0xFF555555, false);
        }
    }
}
