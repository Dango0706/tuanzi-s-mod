package me.tuanzi.mixin.client;

import me.tuanzi.client.casino.CasinoStatsRefreshable;
import me.tuanzi.client.gui.screens.stats.CasinoStatisticsTab;
import me.tuanzi.network.CasinoStatsRequestC2SPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.tabs.LoadingTab;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 向原版「统计信息」界面追加第 4 个「赌场」标签页。
 */
@Mixin(StatsScreen.class)
public abstract class StatsScreenMixin extends Screen implements CasinoStatsRefreshable {
    @Shadow
    private @Nullable MenuTabBar tabNavigationBar;

    @Shadow
    @Final
    private HeaderAndFooterLayout layout;

    @Unique
    private @Nullable CasinoStatisticsTab tuanzis_mod$casinoTab;

    protected StatsScreenMixin(Component title) {
        super(title);
    }

    @Redirect(
            method = "init",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/tabs/MenuTabBar$Builder;build()Lnet/minecraft/client/gui/components/tabs/MenuTabBar;"
            )
    )
    private MenuTabBar tuanzis_mod$appendLoadingCasinoTab(MenuTabBar.Builder builder) {
        builder.addTab(
                Component.translatable("stat.tuanzis_mod.casinoButton"),
                new LoadingTab(this.getFont(), Component.translatable("multiplayer.downloadingStats"))
        );
        return builder.build();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void tuanzis_mod$onInitTail(CallbackInfo ci) {
        if (this.tabNavigationBar != null) {
            this.tabNavigationBar.setTabActiveState(3, false);
        }
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            ClientPlayNetworking.send(CasinoStatsRequestC2SPacket.INSTANCE);
        }
    }

    @Redirect(
            method = "onStatsUpdated",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/tabs/MenuTabBar$Builder;build()Lnet/minecraft/client/gui/components/tabs/MenuTabBar;"
            )
    )
    private MenuTabBar tuanzis_mod$appendCasinoTab(MenuTabBar.Builder builder) {
        this.tuanzis_mod$casinoTab = new CasinoStatisticsTab(
                this.minecraft,
                this.getFont(),
                this.width,
                this.layout.getContentHeight(),
                this.layout.getHeaderHeight()
        );
        builder.addTab(Component.translatable("stat.tuanzis_mod.casinoButton"), this.tuanzis_mod$casinoTab);
        return builder.build();
    }

    @Inject(method = "onStatsUpdated", at = @At("TAIL"))
    private void tuanzis_mod$onStatsUpdatedTail(CallbackInfo ci) {
        if (this.tabNavigationBar != null) {
            this.tabNavigationBar.setTabActiveState(3, true);
        }
    }

    @Override
    public void tuanzis_mod$refreshCasinoStats() {
        if (this.tuanzis_mod$casinoTab != null) {
            this.tuanzis_mod$casinoTab.refresh();
        }
    }
}
