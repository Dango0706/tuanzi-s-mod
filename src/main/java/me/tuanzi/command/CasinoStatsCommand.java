package me.tuanzi.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.minevegas.casino.CasinoMachine;
import me.tuanzi.casino.stats.CasinoStatsData;
import me.tuanzi.casino.stats.CasinoStatsManager;
import me.tuanzi.util.ModLog;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 赌场统计查询与管理指令（/casino stats ...）。
 */
public final class CasinoStatsCommand {
    private static final List<String> MACHINE_OPTIONS = buildMachineOptions();

    private static final SuggestionProvider<CommandSourceStack> MACHINE_SUGGESTIONS =
            ((ServerOnlyCustomSuggestion) (server, context, builder) -> SuggestionContext.suggest(MACHINE_OPTIONS, builder))
                    .toBrigadier();

    private CasinoStatsCommand() {
    }

    private static List<String> buildMachineOptions() {
        List<String> list = new ArrayList<>(CasinoStatsData.MACHINE_TYPES.size() + 1);
        list.add("all");
        list.addAll(CasinoStatsData.MACHINE_TYPES);
        return List.copyOf(list);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("casino")
                .then(Commands.literal("stats")
                        .executes(ctx -> queryStats(ctx, null, "all"))
                        .then(Commands.literal("player")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> queryStats(ctx, EntityArgument.getPlayer(ctx, "target"), "all"))
                                        .then(Commands.argument("machine", StringArgument.word())
                                                .suggests(MACHINE_SUGGESTIONS)
                                                .executes(ctx -> queryStats(
                                                        ctx,
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        StringArgument.getString(ctx, "machine")
                                                ))
                                        )
                                )
                        )
                        .then(Commands.literal("reset")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> resetStats(ctx, EntityArgument.getPlayer(ctx, "target"), "all"))
                                        .then(Commands.argument("machine", StringArgument.word())
                                                .suggests(MACHINE_SUGGESTIONS)
                                                .executes(ctx -> resetStats(
                                                        ctx,
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        StringArgument.getString(ctx, "machine")
                                                ))
                                        )
                                )
                        )
                        .then(Commands.argument("machine", StringArgument.word())
                                .suggests(MACHINE_SUGGESTIONS)
                                .executes(ctx -> queryStats(ctx, null, StringArgument.getString(ctx, "machine")))
                        )
                )
        );
    }

    private static boolean isValidMachineOption(String machine) {
        return "all".equals(machine) || CasinoStatsData.MACHINE_TYPES.contains(machine);
    }

    private static int queryStats(CommandContext<CommandSourceStack> ctx, ServerPlayer explicitTarget, String machine) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = explicitTarget != null ? explicitTarget : source.getPlayer();
        if (target == null) {
            source.sendFailure(Component.translatable("commands.tuanzis_mod.casino_stats.player_only"));
            return 0;
        }
        if (!isValidMachineOption(machine)) {
            source.sendFailure(Component.translatable("commands.tuanzis_mod.casino_stats.invalid_machine", machine));
            return 0;
        }

        MinecraftServer server = source.getServer();
        CasinoStatsData.PlayerCasinoStats allStats = CasinoStatsManager.getPlayerStats(server, target.getUUID());
        boolean isAll = "all".equals(machine);
        CasinoStatsData.MachineStats scoped = isAll ? allStats.computeTotal() : allStats.machine(machine);

        Component scopeName = isAll
                ? Component.translatable("gui.tuanzis_mod.casino_stats.scope.all")
                : CasinoMachine.typeName(machine);
        source.sendSuccess(() -> Component.translatable(
                "commands.tuanzis_mod.casino_stats.header",
                target.getDisplayName(),
                scopeName
        ), false);

        if (scoped.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.tuanzis_mod.casino_stats.empty"), false);
            ModLog.debug(target, "【赌场统计指令】查询统计结果为空: 玩家=%s, 范围=%s", target.getScoreboardName(), machine);
            return 1;
        }

        String rate = String.format(Locale.ROOT, "%.1f%%", scoped.winRate() * 100.0D);
        source.sendSuccess(() -> Component.translatable(
                "commands.tuanzis_mod.casino_stats.summary",
                scoped.gamesPlayed(),
                scoped.wins(),
                scoped.losses(),
                scoped.pushes(),
                rate
        ), false);

        if (isAll) {
            for (String type : CasinoStatsData.MACHINE_TYPES) {
                CasinoStatsData.MachineStats ms = allStats.machine(type);
                if (!ms.isEmpty()) {
                    source.sendSuccess(() -> Component.translatable(
                            "commands.tuanzis_mod.casino_stats.machine_line",
                            CasinoMachine.typeName(type),
                            ms.gamesPlayed(),
                            ms.wins(),
                            ms.losses(),
                            ms.pushes()
                    ), false);
                }
            }
        }

        if (!scoped.items().isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.tuanzis_mod.casino_stats.items_header"), false);
            List<Map.Entry<Identifier, CasinoStatsData.ItemStat>> sorted = new ArrayList<>(scoped.items().entrySet());
            sorted.sort(Comparator.<Map.Entry<Identifier, CasinoStatsData.ItemStat>>comparingLong(e -> e.getValue().bet()).reversed()
                    .thenComparing(e -> e.getKey().toString()));
            for (Map.Entry<Identifier, CasinoStatsData.ItemStat> entry : sorted) {
                CasinoStatsData.ItemStat st = entry.getValue();
                Component itemName = BuiltInRegistries.ITEM.getOptional(entry.getKey())
                        .filter(i -> i != Items.AIR)
                        .map(i -> new ItemStack(i).getHoverName())
                        .orElseGet(() -> Component.literal(entry.getKey().toString()));
                long net = st.netProfit();
                String netStr = net > 0L ? "§a+" + net : (net < 0L ? "§c" + net : "§70");
                source.sendSuccess(() -> Component.translatable(
                        "commands.tuanzis_mod.casino_stats.item_line",
                        itemName,
                        st.bet(),
                        st.won(),
                        st.lost(),
                        netStr
                ), false);
            }
        }

        ModLog.debug(target, "【赌场统计指令】查询统计: 玩家=%s, 范围=%s, 总局数=%d", target.getScoreboardName(), machine, scoped.gamesPlayed());
        return 1;
    }

    private static int resetStats(CommandContext<CommandSourceStack> ctx, ServerPlayer target, String machine) {
        CommandSourceStack source = ctx.getSource();
        if (!isValidMachineOption(machine)) {
            source.sendFailure(Component.translatable("commands.tuanzis_mod.casino_stats.invalid_machine", machine));
            return 0;
        }
        CasinoStatsManager.reset(source.getServer(), target.getUUID(), machine);
        Component scopeName = "all".equals(machine)
                ? Component.translatable("gui.tuanzis_mod.casino_stats.scope.all")
                : CasinoMachine.typeName(machine);
        source.sendSuccess(() -> Component.translatable(
                "commands.tuanzis_mod.casino_stats.reset_done",
                target.getDisplayName(),
                scopeName
        ), true);
        return 1;
    }
}
