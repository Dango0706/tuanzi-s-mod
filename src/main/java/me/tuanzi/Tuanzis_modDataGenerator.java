package me.tuanzi;

import me.tuanzi.datagen.ModEnchantmentGenerator;
import me.tuanzi.datagen.ModEnchantmentTagProvider;
import me.tuanzi.init.ModItems;
import me.tuanzi.init.ModStatusEffects;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

import java.util.concurrent.CompletableFuture;

public class Tuanzis_modDataGenerator implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
        pack.addProvider(ModEnchantmentGenerator::new);
        pack.addProvider(ModEnchantmentTagProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModBlockTagProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModItemTagProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModEntityTypeTagProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModPoiTypeTagProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModRecipeProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModModelProvider::new);
        pack.addProvider(me.tuanzi.datagen.ModDimensionGenerator::new);
        pack.addProvider(TuanziChineseLanguageProvider::new);
        pack.addProvider(TuanziEnglishLanguageProvider::new);
    }

    @Override
    public void buildRegistry(RegistrySetBuilder registryBuilder) {
        registryBuilder.add(Registries.ENCHANTMENT, context -> {
        });
        registryBuilder.add(Registries.DIMENSION_TYPE, me.tuanzi.init.ModDimensions::bootstrapDimensionType);
        registryBuilder.add(Registries.LEVEL_STEM, me.tuanzi.init.ModDimensions::bootstrapLevelStem);
    }

    private record CoinLangEntry(net.minecraft.world.item.Item item, String idPath, String zhName, String zhDenom, String enName, String enDenom) {
    }

    private static final java.util.List<CoinLangEntry> COIN_LANG_ENTRIES = java.util.List.of(
            new CoinLangEntry(ModItems.COIN_1_FEN, "coin_1_fen", "1分钱币", "1分", "1 Fen Coin", "1 Fen"),
            new CoinLangEntry(ModItems.COIN_1_JIAO, "coin_1_jiao", "1毛钱币", "1毛", "1 Jiao Coin", "1 Jiao"),
            new CoinLangEntry(ModItems.COIN_1_YUAN, "coin_1_yuan", "1块钱币", "1块", "1 Yuan Coin", "1 Yuan"),
            new CoinLangEntry(ModItems.COIN_5_YUAN, "coin_5_yuan", "5块钱币", "5块", "5 Yuan Coin", "5 Yuan"),
            new CoinLangEntry(ModItems.COIN_10_YUAN, "coin_10_yuan", "10块钱币", "10块", "10 Yuan Coin", "10 Yuan"),
            new CoinLangEntry(ModItems.COIN_20_YUAN, "coin_20_yuan", "20块钱币", "20块", "20 Yuan Coin", "20 Yuan"),
            new CoinLangEntry(ModItems.COIN_50_YUAN, "coin_50_yuan", "50块钱币", "50块", "50 Yuan Coin", "50 Yuan"),
            new CoinLangEntry(ModItems.COIN_100_YUAN, "coin_100_yuan", "100块钱币", "100块", "100 Yuan Coin", "100 Yuan"),
            new CoinLangEntry(ModItems.COIN_200_YUAN, "coin_200_yuan", "200块钱币", "200块", "200 Yuan Coin", "200 Yuan"),
            new CoinLangEntry(ModItems.COIN_500_YUAN, "coin_500_yuan", "500块钱币", "500块", "500 Yuan Coin", "500 Yuan"),
            new CoinLangEntry(ModItems.COIN_1000_YUAN, "coin_1000_yuan", "1000块钱币", "1000块", "1000 Yuan Coin", "1000 Yuan"),
            new CoinLangEntry(ModItems.COIN_5000_YUAN, "coin_5000_yuan", "5000块钱币", "5000块", "5000 Yuan Coin", "5000 Yuan"),
            new CoinLangEntry(ModItems.COIN_10000_YUAN, "coin_10000_yuan", "10000块钱币", "10000块", "10000 Yuan Coin", "10000 Yuan"),
            new CoinLangEntry(ModItems.COIN_50000_YUAN, "coin_50000_yuan", "50000块钱币", "50000块", "50000 Yuan Coin", "50000 Yuan"),
            new CoinLangEntry(ModItems.COIN_100000_YUAN, "coin_100000_yuan", "100000块钱币", "100000块", "100000 Yuan Coin", "100000 Yuan")
    );

    private record ChipLangEntry(net.minecraft.world.level.block.Block block, String idPath, String zhName, String zhDenom, String enName, String enDenom) {
    }

    private static final java.util.List<ChipLangEntry> CHIP_LANG_ENTRIES = java.util.List.of(
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_50, "chip_50", "50块筹码", "50块", "50 Yuan Chip", "50 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_100, "chip_100", "100块筹码", "100块", "100 Yuan Chip", "100 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_500, "chip_500", "500块筹码", "500块", "500 Yuan Chip", "500 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_1000, "chip_1000", "1000块筹码", "1000块", "1000 Yuan Chip", "1000 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_5000, "chip_5000", "5000块筹码", "5000块", "5000 Yuan Chip", "5000 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_10000, "chip_10000", "10000块筹码", "10000块", "10000 Yuan Chip", "10000 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_50000, "chip_50000", "50000块筹码", "50000块", "50000 Yuan Chip", "50000 Yuan"),
            new ChipLangEntry(me.tuanzi.init.ModBlocks.CHIP_100000, "chip_100000", "100000块筹码", "100000块", "100000 Yuan Chip", "100000 Yuan")
    );

    private static class TuanziChineseLanguageProvider extends FabricLanguageProvider {
        protected TuanziChineseLanguageProvider(net.fabricmc.fabric.api.datagen.v1.FabricPackOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
            super(dataOutput, "zh_cn", registryLookup);
        }

        @Override
        public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
            translationBuilder.add("itemGroup.tuanzis_mod.tuanzis_mod_tab", "团子的模组");
            translationBuilder.add("enchantment.tuanzis_mod.soulbound", "灵魂绑定");
            translationBuilder.add("enchantment.tuanzis_mod.experience", "阅历");
            translationBuilder.add("enchantment.tuanzis_mod.smelting", "熔炼");
            translationBuilder.add(ModItems.RAINBOW_SPONGE, "彩虹海绵");
            translationBuilder.add(ModItems.YURIS_REVENGE, "尤里的复仇");
            translationBuilder.add(ModItems.IMMORTAL_TALISMAN, "不朽圣符");
            translationBuilder.add("item.tuanzis_mod.immortal_talisman.tooltip", "持有此符，死亡时保留所有物品与经验值。");
            translationBuilder.add(ModItems.BERSERK_CHARM, "狂暴护符");
            translationBuilder.add("item.tuanzis_mod.berserk_charm.tooltip", "放入副手，当生命值低于 30% 时自动激活。获得 15 秒的力量 II 与速度 II，并消耗一个护符。");
            translationBuilder.add(ModItems.WOLF_COMMAND, "战狼护符");
            translationBuilder.add("item.tuanzis_mod.wolf_command.tooltip", "放入副手时，驯服的狼获得额外生命值、撕裂攻击及致命伤害保护。");
            translationBuilder.add(ModItems.CRAFTSMAN_CHARM, "工匠护符");
            translationBuilder.add("item.tuanzis_mod.craftsman_charm.tooltip", "右键打开便携 3x3 合成，关闭时保留格内材料。");
            translationBuilder.add("container.tuanzis_mod.craftsman_charm", "工匠护符");
            translationBuilder.add("jei.tuanzis_mod.craftsman_charm.description", "【工匠护符】\n一个实用的便携合成道具，主体拥有工作台纹理的浅棕色金属质感，边缘镶嵌着紫水晶和黑曜石。\n\n§e功能机制：\n1. §b便携合成：手持护符并右键点击，可直接打开 3x3 的便携合成界面。\n2. §b缓存保护：护符内部带有 9 个缓存格子。关闭界面时，已放置在合成格里的材料会安全保留在护符内部，不会掉落。\n3. §b物品限制：无法把工匠护符自身放入护符内部的缓存格。且该护符只支持玩家手动操作，无法被漏斗或投掷器等自动化设备交互。\n4. §b防灾防篡关闭：当玩家在 GUI 界面内拖拽或移开正在操作的工匠护符（即护符不在原本手持的格子中时），GUI 界面将自动强制关闭。");
            translationBuilder.add(ModItems.WARDEN_HEART, "坚守者的心脏");
            translationBuilder.add(ModItems.ECHO_BREAKER, "回响破障者");
            translationBuilder.add(ModStatusEffects.FLIGHT.value(), "飞行");
            translationBuilder.add(ModStatusEffects.UNDYING.value(), "不死");
            translationBuilder.add(ModStatusEffects.TEARING.value(), "撕裂");
            translationBuilder.add("death.attack.tuanzis_mod.tearing", "%s 因伤口撕裂大出血而亡");
            translationBuilder.add(ModItems.SCARECROW, "稻草人");
            translationBuilder.add(ModItems.DECOY_TOTEM, "假目标");
            translationBuilder.add("entity.tuanzis_mod.decoy", "假目标幻影");

            // 蓝图系统中文翻译
            translationBuilder.add(ModItems.COMPRESSED_BUILD_SLURRY, "压缩建造浆料");
            translationBuilder.add(ModItems.BLANK_BLUEPRINT, "空白蓝图");
            translationBuilder.add(ModItems.STRUCTURE_BLUEPRINT, "结构蓝图");
            translationBuilder.add(ModItems.LOGIC_CORE, "逻辑核心");
            translationBuilder.add(ModItems.PLAYER_CONTROL_CORE, "玩家控制核心");
            translationBuilder.add(ModItems.CREATIVE_CORE, "创造核心");
            translationBuilder.add("tooltip.tuanzis_mod.creative_core.desc", "§e调试用道具§7，当蓝图大炮检测到周围箱子内有此物品时，无视材料与浆料缺少并免消耗继续打印。");
            translationBuilder.add("tooltip.tuanzis_mod.creative_core.speed", "发射速度: 每 %d ticks 发射 %d 次");
            translationBuilder.add("tooltip.tuanzis_mod.creative_core.usage", "手持右键可打开射速配置界面");
            translationBuilder.add("gui.tuanzis_mod.creative_core.title", "创造核心 - 发射速度配置");
            translationBuilder.add("gui.tuanzis_mod.creative_core.interval_label", "间隔 (ticks)");
            translationBuilder.add("gui.tuanzis_mod.creative_core.shots_label", "每次发射次数");
            translationBuilder.add("gui.tuanzis_mod.creative_core.preview", "当前配置: 每 %d ticks 发射 %d 次");
            translationBuilder.add("gui.tuanzis_mod.creative_core.confirm", "确定");
            translationBuilder.add("gui.tuanzis_mod.creative_core.reset", "重置默认");
            translationBuilder.add("gui.tuanzis_mod.creative_core.cancel", "取消");
            translationBuilder.add("message.tuanzis_mod.creative_core.configured", "创造核心射速已设为: 每 %d ticks 发射 %d 次");
            translationBuilder.add("jei.tuanzis_mod.logic_core.description", "【逻辑核心】\n这是合成玩家模拟器所必需的关键控制硬件。\n\n主体是一个精密的微芯片电路板，外部带有钢制外壳，内部密布着闪烁幽红光芒的微缩红石走线，能够稳定处理各种复杂的高速脉冲逻辑计算。");
            translationBuilder.add("jei.tuanzis_mod.player_control_core.description", "【玩家控制核心】\n这是用于读取并解析玩家行为模式的高级智能运算核心，是合成玩家模拟器的神经中枢。\n\n其核心是一个微型人类头颅模样的生物电子芯片，通过外部的红石电路和红石能量流，能够高度模拟并映射在线玩家的左键、右键以及充能攻击等各种交互逻辑行为。");
            translationBuilder.add("jei.tuanzis_mod.creative_core.description", "【创造核心】\n这是专为蓝图构筑系统设计的调试核心道具。\n\n§e核心机制：\n当蓝图大炮在其周围 5 格内的任意容器（包括普通箱子、木桶以及潜影盒内部）中检测到存有【创造核心】时，将自动开启无限创造建造模式：\n1. §b无视材料缺失：即使箱子内缺乏蓝图所需的方块或实体材料，蓝图大炮也不会暂停，而是无视材料缺失直接继续打印构建。\n2. §b零材料与燃料消耗：建造过程中完全不扣除或消耗容器中的任何建筑方块与实体材料，且不再消耗压缩建造浆料（无燃料亦可直接打印）。\n3. §b自定义发射速度：手持【创造核心】右键可打开配置界面，自由设置蓝图大炮的发射频率（每 1~1200 ticks 发射 1~64 次，默认为每 5 ticks 发射 1 次）。");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_CANNON, "蓝图大炮");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_CANNON.asItem(), "蓝图大炮");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_TABLE, "蓝图桌");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_TABLE.asItem(), "蓝图桌");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR, "玩家模拟器(待开发)");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR.asItem(), "玩家模拟器(待开发)");

            translationBuilder.add("container.tuanzis_mod.blueprint_cannon", "蓝图大炮");
            translationBuilder.add("container.tuanzis_mod.blueprint_table", "蓝图桌");
            translationBuilder.add("container.tuanzis_mod.player_simulator", "玩家模拟器(待开发)");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_BREAKER, "方块破坏器");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_BREAKER.asItem(), "方块破坏器");
            translationBuilder.add("container.tuanzis_mod.block_breaker", "方块破坏器");
            translationBuilder.add("jei.tuanzis_mod.block_breaker.description", "【方块破坏器】\n一个中期红石自动化方块，用于替代玩家手动挖掘方块，完全模拟真实玩家破坏流程。\n\n§e工作机制：\n1. §b朝向与工作面：正面为破坏面，破坏前方 1 格方块；背面为红石输入端口；侧面/底面可接漏斗或管道抽出掉落物；顶面可接入漏斗补充工具。\n2. §b规则模拟：\n   - 模拟玩家手持工具槽中的工具进行逐 Tick 真实挖掘，同步显示裂纹动画，并受时运、精准采集等附魔加成。\n   - 每次成功破坏消耗工具 1 点耐久（遵守耐久附魔）；挖掘失败不扣除耐久。\n   - 掉落物直接进入内部 9 格输出缓冲，缓冲满则停止工作。\n   - 默认禁止破坏基岩、屏障、命令方块等不可破坏或黑名单方块。\n3. §b红石与双模式：\n   - 【单次模式】：仅接收背面红石上升沿脉冲触发一次挖掘。\n   - 【持续模式】：背面保持红石信号时，每次挖掘完成后冷却 20 ticks（1秒）自动开始下一次。\n4. §b潜影盒与活塞特性：\n   - 使用镐子破坏时保留内部工具和全部缓冲物品。\n   - 完美支持活塞与粘性活塞推拉移动，移动期间完整迁移内部方块实体状态且绝不掉落物品。\n5. §b红石比较器输出：0 为无工具，1~14 为缓冲槽占用比例，15 为缓冲满或发生错误。");

            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_PLACER, "方块放置器");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_PLACER.asItem(), "方块放置器");
            translationBuilder.add("container.tuanzis_mod.block_placer", "方块放置器");
            translationBuilder.add("gui.tuanzis_mod.block_placer.filter_hint", "过滤(空=全)");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.single", "单次");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.continuous", "连续");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.latch", "锁存");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.tooltip", "切换红石触发模式：单次（上升沿）/ 连续（按间隔重复）/ 锁存（断开冷却 2 tick）");
            translationBuilder.add("gui.tuanzis_mod.block_placer.interval", "每%dt");
            translationBuilder.add("gui.tuanzis_mod.block_placer.interval.tooltip", "切换连续触发间隔：4 / 10 / 20 tick（20 tick = 1 秒）");
            translationBuilder.add("gui.tuanzis_mod.block_placer.sneak.on", "潜行:开");
            translationBuilder.add("gui.tuanzis_mod.block_placer.sneak.off", "潜行:关");
            translationBuilder.add("gui.tuanzis_mod.block_placer.sneak.tooltip", "控制假玩家放置方块时是否模拟潜行状态");
            translationBuilder.add("gui.tuanzis_mod.block_placer.extract.on", "底抽:开");
            translationBuilder.add("gui.tuanzis_mod.block_placer.extract.off", "底抽:关");
            translationBuilder.add("gui.tuanzis_mod.block_placer.extract.tooltip", "控制是否允许从方块放置器底面抽出内部库存物品");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.ready", "§2就绪");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.success", "§2放置成功");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.no_item", "§6缺料");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.filter_mismatch", "§6过滤不匹配");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.target_blocked", "§c目标不可放置");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.collision", "§c实体碰撞阻挡");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.protected", "§c被保护拒绝");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.cooldown", "§6冷却/限频中");
            translationBuilder.add("jei.tuanzis_mod.block_placer.description", "【方块放置器】\n一个六向机械红石方块，用于模拟玩家在正面相邻格自动放置方块物品（仅支持 BlockItem）。\n\n§e工作机制：\n1. §b朝向与状态灯：放置时正面朝向玩家，仅在正面相邻格尝试放置。正面配有状态灯：绿灯=就绪/成功，黄灯=缺料/过滤不匹配/冷却，红灯=目标不可替换/碰撞/被保护拒绝。\n2. §b红石输入与三种模式：除正面外任意 5 面均可接收红石信号。\n   - 【单次】：上升沿触发一次，持续信号不重复。\n   - 【连续】：上升沿立即触发并按设定间隔（4 / 10 / 20 tick）重复尝试。\n   - 【锁存】：上升沿触发一次并锁存，信号断开 2 tick 冷却后才可再次触发。\n3. §b库存、过滤与漏斗：拥有 1 格独立过滤槽（留空允许全部合法方块）和 9 格库存（从左到右取用）。顶面/侧面可输入，底面可按开关决定是否允许抽出；比较器读取库存占用比例。\n4. §b安全与兼容：基于原版放置上下文决定楼梯/原木/半砖等朝向，默认黑名单屏蔽基岩、命令方块等；破坏时直接掉落所有内部物品。");

            // 虚影控制面板 GUI 翻译
            translationBuilder.add("gui.tuanzis_mod.ghost_control.title", "虚影控制面板");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.rotate", "旋转");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.mirror", "镜像");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.toggle", "显示/隐藏虚影");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.move_x", "X 平移");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.move_y", "Y 平移");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.move_z", "Z 平移");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.place_building", "放置此建筑");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.place_building.tooltip", "直接将蓝图中的建筑放置到当前虚影位置（仅创造模式管理员可用，保留虚影）");
            translationBuilder.add("jei.tuanzis_mod.player_simulator.description", "【玩家模拟器】\n一个可以模拟真实玩家行为的高级红石方块，正面印有玩家面庞，侧面为红石管道。\n\n§e工作机制：\n1. §b3x3 快捷栏：内部可存放 9 个物品，充当模拟玩家的快捷栏。顶面/侧面输入，底面抽出。\n2. §b红石上升沿触发：每次接收到红石上升沿脉冲，按行优先顺序（轮流/Round-Robin）执行其中一个非空槽位内的假玩家交互。\n3. §b假玩家模拟：\n   - §6右键使用优先：尝试对朝向面进行 useOn（放置方块、使用骨粉、装水/放水、点火等），或 use（使用空气：食用食物、喝药水、蓄力射弓等）。\n   - §6左键攻击与挖掘：若右键无效，如有实体则执行物理攻击；如是可挖方块，则开始挖掘。\n4. §b持续阻塞与冷却：\n   - 如果挖掘需要时间或武器（弓/弩/三叉戟）需要蓄力，序列将阻塞挂起并花费实际游戏 tick 进行模拟，期间无视任何其他红石信号。\n   - 动作执行完或超时后，指针顺延移动，模拟器进入 2 ticks 冷却。");

            // 蓝图大炮 GUI 按钮
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.start", "▶ 开始");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.continue", "▶ 继续");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.pause", "⏸ 暂停");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.terminate", "⏹ 终止");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.settings", "⚙ 设置");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.material_list", "清单");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.mode_destroy", "模式:破坏");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.mode_drop", "模式:清除");

            // 材料清单 GUI
            translationBuilder.add("gui.tuanzis_mod.material_list.title", "材料清单");
            translationBuilder.add("gui.tuanzis_mod.material_list.toggle_view", "切换视图");

            // 蓝图桌 GUI 按钮
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.search_hint", "搜索文件...");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.preview", "预览");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.cancel_preview", "取消预览");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.import", "导入蓝图");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.export", "导出蓝图");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.parsing", "解析中...");

            // 蓝图桌消息
            translationBuilder.add("message.tuanzis_mod.blueprint_table.preview_success", "预览解析成功，虚影已就绪。");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.parse_fail", "文件解析失败，请检查文件格式是否正确！");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.import_success", "蓝图导入成功！");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.export_success", "蓝图已导出到: %s");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.export_fail", "导出失败，请检查文件系统权限！");

            translationBuilder.add("message.tuanzis_mod.blueprint.pos1_set", "已设定角点 1: %s, %s, %s");
            translationBuilder.add("message.tuanzis_mod.blueprint.pos2_set", "已设定角点 2: %s, %s, %s");
            translationBuilder.add("message.tuanzis_mod.blueprint.dim_mismatch", "两个角点必须处于同一维度！");
            translationBuilder.add("message.tuanzis_mod.blueprint.confirm_btn", "[确认构筑]");
            translationBuilder.add("message.tuanzis_mod.blueprint.confirm_prompt", "已选定区域，点击此处");
            translationBuilder.add("message.tuanzis_mod.blueprint.cleared", "已清除设定的角点。");
            translationBuilder.add("message.tuanzis_mod.blueprint.invalid", "此蓝图未包含任何有效的结构数据！");
            translationBuilder.add("message.tuanzis_mod.blueprint.ghost_placed", "已放置虚影预览，基点位置: %s, %s, %s");
            translationBuilder.add("message.tuanzis_mod.blueprint.ghost_cleared", "已清除虚影预览。");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.size", "尺寸: %s x %s x %s");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.blocks", "总方块数: %s");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.ghost_active", "虚影已激活，当前基准位置: %s, %s, %s");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.empty", "空白的结构蓝图");

            // 快捷键翻译
            translationBuilder.add("key.tuanzis_mod.blueprint_toggle_ghost", "显示/隐藏虚影");
            translationBuilder.add("key.tuanzis_mod.blueprint_open_controller", "打开虚影控制面板");
            translationBuilder.add("key.tuanzis_mod.blueprint_rotate", "旋转虚影");
            translationBuilder.add("key.tuanzis_mod.blueprint_mirror", "镜像虚影");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_north", "虚影向北平移");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_south", "虚影向南平移");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_west", "虚影向西平移");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_east", "虚影向东平移");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_up", "虚影向上平移");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_down", "虚影向下平移");

            // 蓝图大炮与蓝图桌 UI 各种翻译键
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.fuel_status", "燃料: %d/64");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.no_blueprint", "无蓝图");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.fuel_insufficient", "燃料不足！");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.block_missing", "缺少方块！");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.running", "运行中");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.paused", "已暂停");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.terminated", "已终止");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.status_prefix", "状态: %s");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.destroy", "销毁");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.drop", "掉落");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.backpack", "背包");

            translationBuilder.add("gui.tuanzis_mod.blueprint_table.import_btn", "导入");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.export_btn", "导出");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.preview_btn", "预览");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.cancel_btn", "取消");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.title", "蓝图桌");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.backpack", "背包");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.saved_blueprints", "已存蓝图");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.size_format", "尺寸: %s x %s x %s");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.total_blocks_format", "共 %d 个方块");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.refresh", "刷新列表");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.open_folder_btn", "打开目录");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.open_folder_tooltip", "快速打开蓝图存放文件夹 (schematics)");

            // 3D 蓝图检视器 GUI
            translationBuilder.add("gui.tuanzis_mod.blueprint_inspector.title", "3D 蓝图检视器");
            translationBuilder.add("gui.tuanzis_mod.inspector.search_hint", "搜索方块名称或 ID...");
            translationBuilder.add("gui.tuanzis_mod.inspector.project_world", "投影到世界");
            translationBuilder.add("gui.tuanzis_mod.inspector.clear_ghost", "清除虚影");
            translationBuilder.add("gui.tuanzis_mod.inspector.back", "返回");
            translationBuilder.add("gui.tuanzis_mod.inspector.sort", "切换排序");
            translationBuilder.add("gui.tuanzis_mod.inspector.mode_single", "单层剖析");
            translationBuilder.add("gui.tuanzis_mod.inspector.mode_all", "累计切层");
            translationBuilder.add("gui.tuanzis_mod.inspector.block_list_title", "方块清单(双击可替换方块)");
            translationBuilder.add("gui.tuanzis_mod.inspector.list_item_hint", "左键单击高亮 | 左键双击替换该方块");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_title", "替换蓝图方块");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_confirm", "确定");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_recolor", "修改颜色");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_cancel", "取消");
            translationBuilder.add("gui.tuanzis_mod.inspector.color_picker_title", "选择替换颜色");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_select_hint", "请选择目标方块");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_click_select", "左键点击选择该方块");
            translationBuilder.add("gui.tuanzis_mod.inspector.tab_all_blocks", "全部方块");
            translationBuilder.add("gui.tuanzis_mod.inspector.special_air", "空气 (清除该方块)");
            translationBuilder.add("gui.tuanzis_mod.inspector.special_water_source", "水 (水源)");
            translationBuilder.add("gui.tuanzis_mod.inspector.special_lava_source", "熔岩 (岩浆源)");

            // 实体捕获的 Tooltip
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.entities", "包含生物 (数量: %s):");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.entity_entry", "  - %s [相对: %.1f, %.1f, %.1f]");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.entities_more", "  ... 还有 %s 个实体（按住 Shift 显示全部）");

            translationBuilder.add("message.tuanzis_mod.blueprint.not_holding", "必须手持空白蓝图！");
            translationBuilder.add("message.tuanzis_mod.blueprint.no_points", "尚未设定任何角点！");
            translationBuilder.add("message.tuanzis_mod.blueprint.incomplete_points", "设定不完整，请设定两个角点后再确认！");
            translationBuilder.add("message.tuanzis_mod.blueprint.too_large", "选择区域过大！体积上限为 262,144 格。");
            translationBuilder.add("message.tuanzis_mod.blueprint.record_success", "成功将 %s x %s x %s 区域录制为结构蓝图！");
            translationBuilder.add("message.tuanzis_mod.blueprint.direct_placed", "已将蓝图建筑直接放置到虚影位置（放置 %s 个方块，%s 个实体）。");
            translationBuilder.add("message.tuanzis_mod.blueprint.no_permission", "只有创造模式且为服务器管理员才能执行此操作！");
            translationBuilder.add("message.tuanzis_mod.blueprint.no_active_ghost", "当前没有激活的蓝图虚影！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_invalid", "无效的方块替换请求！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_same_block", "目标方块与原方块相同！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_same_color", "目标方块与原方块颜色相同！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_multiblock_to_single", "无法将多格方块 [%s] 替换为普通单格方块 [%s]！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_single_to_multiblock", "无法将普通单格方块 [%s] 替换为多格方块 [%s]！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_multiblock_mismatch", "多格方块 [%s] 与 [%s] 的结构部件不兼容，无法直接替换！");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_success", "已将蓝图中的 [%s] 替换为 [%s]（共替换 %s 格）");

            translationBuilder.add("jei.tuanzis_mod.compressed_build_slurry.description", "【压缩建造浆料】\n用于为蓝图大炮提供动力的高能燃料。每个可以支持大炮放置或破坏 64 个方块。\n\n§e合成配方：\n有序合成（产出 3 个）：第一行火药×3；第二行火药、岩浆桶、火药；第三行岩浆桶、火药、岩浆桶（合成后返还空铁桶）。");
            translationBuilder.add("jei.tuanzis_mod.blank_blueprint.description", "【空白蓝图】\n用于录制世界中既有建筑的空白模版。\n\n§e使用方法：\n1. 手持空白蓝图，右键点击对角线的两个端点。\n2. 设定完成后，点击聊天栏中的 §e[确认构筑]§r 进行区域录制，会消耗 1 个空白蓝图，产出带有结构数据的结构蓝图。\n3. Shift + 右键空气可清除设定的角点。\n\n§e合成配方：\n有序合成（产出 1 个）：第一行纸×3；第二行淡蓝色染料、纸、淡蓝色染料；第三行中间放置木棍。");
            translationBuilder.add("jei.tuanzis_mod.structure_blueprint.description", "【结构蓝图】\n记录了特定建筑三维结构的蓝图。\n\n§e功能机制：\n1. §b虚影预览§r：手持它右键地面，可在点击处上方产生透明虚影预览。再次右键可以清除虚影.按 V 键显示/隐藏虚影，按 G 键可以打开虚影控制悬浮面板。\n2. §b快捷键调整§r：手持它时，按 R 旋转虚影，按 F 水平镜像。按住 Ctrl 配合方向键平移，PageUp/PageDown 上下调整高度。\n3. §b大炮构建§r：将结构蓝图放入蓝图大炮中作为建造模板。\n4. §b管理员直放§r：当玩家处于创造模式且为服务器管理员时，虚影控制面板会额外显示「放置此建筑」按钮，可将蓝图建筑直接放置到虚影位置。");
            translationBuilder.add("jei.tuanzis_mod.blueprint_cannon.description", "【蓝图大炮】\n自动且精准构筑建筑的机械方块。主要用于大中型建筑的后期自动化建造。\n\n§e工作流程：\n1. 放好蓝图大炮，将录制好的结构蓝图放入蓝图槽，自动锁定要建造的基准位置。\n2. 放入压缩建造浆料作为燃料（大炮工作 5 ticks/方块，每次放置/移除方块都消耗 1 点浆料耐久。创造模式免燃料）。\n3. 大炮会自动检索周围 5 格内的箱子/木桶/潜影盒中的物料并将其消耗以进行构筑。支持自动匹配与提取嵌套潜影盒里的物资。\n4. 打开 GUI，可以控制开始、暂停、终止，并支持“非匹配方块移除”和“精准NBT匹配”功能。\n5. 支持在画布编辑空间（含外围 8 格缓冲）内临时放置以自动建造；将自动跳过并提示超出画布边界的坐标或禁用方块，且退出画布前需先收走。");
            translationBuilder.add("jei.tuanzis_mod.blueprint_table.description", "【蓝图桌】\n处理外部设计文件导入与导出的高科技操作台。\n\n§e主要功能：\n1. §b导出蓝图§r：将已录制的结构蓝图放入左槽，在 GUI 中点击“导出”，可自动在游戏目录 `schematics`（与投影模组 Litematica 一致）下生成 `.litematic` 格式的投影文件。\n2. §b导入外部设计§r：将外部投影文件 `.litematic` 或 Sponge `.schem` 放入 `schematics` 文件夹下。在蓝图桌右槽放入空白蓝图，在 GUI 中选择文件导入，即可将外部设计写入结构蓝图中。\n3. §b快速打开目录§r：点击界面右侧“打开目录”按钮，可快速打开 `schematics` 蓝图存放位置。\n4. §b3D旋转预览§r：在导入和导出时，可在预览检视器中查看建筑立体外观。\n5. §b画布空间支持§r：允许在画布编辑空间（含外围 8 格缓冲）内临时放置并使用，不计入画布作品，退出画布前需先收走。\n\n§e合成配方：\n有序合成（产出 1 个）：第一行刷子、空白蓝图、书与笔；第二行与第三行左右两侧各放置任意木板（共 4 块）。");

            translationBuilder.add("jei.tuanzis_mod.smelting.description", "【熔炼附魔】\n省去回家烧炉子的繁琐步骤。使用该工具挖掘“可在熔炉中烧炼的方块”时，直接掉落其烧炼后的产物。\n\n§e功能：§r\n1. §b自动熔炼§r：挖掘矿石或原木等可熔炼方块时直接掉落成品。\n2. §b完美兼容§r：与 §b时运 (Fortune)§r 完美兼容，可以获得更多掉落物。\n\n§e限制与惩罚：§r\n1. §b互斥机制§r：与 §b精准采集 (Silk Touch)§r 互斥。\n2. §b耐久消耗§r：每挖掘一个可熔炼方块，额外消耗 §c1§r 点耐久（共计消耗 2 点）。\n\n§7获取方式：无法从附魔台中直接获得。属于“宝藏附魔”，仅能通过搜刮下界要塞遗迹箱子、沙漠神殿宝箱或高等级图书管理员村民交易（极罕见，需 40-64 绿宝石）获取。");

            // 药水翻译
            translationBuilder.add("item.minecraft.potion.effect.flight", "飞行药水");
            translationBuilder.add("item.minecraft.splash_potion.effect.flight", "喷溅型飞行药水");
            translationBuilder.add("item.minecraft.lingering_potion.effect.flight", "滞留型飞行药水");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.flight", "飞行药箭");
            translationBuilder.add("item.minecraft.potion.effect.long_flight", "飞行药水 (延长)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_flight", "喷溅型飞行药水 (延长)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_flight", "滞留型飞行药水 (延长)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_flight", "飞行药箭 (延长)");

            translationBuilder.add("item.minecraft.potion.effect.undying", "不死药水");
            translationBuilder.add("item.minecraft.splash_potion.effect.undying", "喷溅型不死药水");
            translationBuilder.add("item.minecraft.lingering_potion.effect.undying", "滞留型不死药水");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.undying", "不死药箭");
            translationBuilder.add("item.minecraft.potion.effect.long_undying", "不死药水 (延长)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_undying", "喷溅型不死药水 (延长)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_undying", "滞留型不死药水 (延长)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_undying", "不死药箭 (延长)");

            String spongeDesc = "【彩虹海绵：高级定制指南】\n" +
                    "彩虹海绵是一张魔法指令卡。先通过在铁砧中命名来“编程”，再将其与物品合并来应用样式。\n\n" +
                    "§n一、编程语法 (重命名海绵)§r\n" +
                    "1. §b十六进制§r：'#RRGGBB' (如 #FF5555)。[费: 8级]\n" +
                    "2. §b样式代码§r：'&L' (如 &l加粗, &o倾斜, &n下划线)。[费: 每项 +4级]\n" +
                    "3. §b分割系统§r：',' 分隔样式 (如 &c,&b,&l)。样式循环应用到每个字。[费: 每个 ',' +2级]\n" +
                    "4. §b智能渐变§r：'&qN#Start-#End'。N为字数，End可省。系统生成平滑过渡。[费: 每字 8级]\n" +
                    "§7注意：渐变指令 (&q) 预览不显色，其余写法均实时显示染色效果作为示范。§r\n\n" +
                    "§n二、应用样式 (合并物品)§r\n" +
                    "1. §e普通/样式合并§r：基础 32 级 + (样式项×16 + 逗号数×8)。\n" +
                    "2. §e渐变合并§r：每字 32 级。\n" +
                    "3. §e重置属性§r：将命名的 '&r' 海绵与物品合并可清除所有颜色样式。[费: 16级]";
            translationBuilder.add("jei.tuanzis_mod.rainbow_sponge.description", spongeDesc);

            translationBuilder.add("item.tuanzis_mod.yuris_revenge.jei.description", "【尤里的复仇】\n一把拥有神秘力量的工具。它能够以前所未有的速度粉碎坚不可摧的基岩。\n\n§e功能：§r\n1. §b破坏基岩§r：它是唯一能够挖掘并掉落基岩工具。\n2. §b极速挖掘§r：在面对基岩时拥有惊人的破坏速度。\n\n§7注：除了基岩，它在面对其他方块时几乎毫无用处。§r");
            translationBuilder.add("jei.tuanzis_mod.immortal_talisman.description", "【不朽圣符】\n一件保命的神器。只要它存在于你的物品栏中，死亡将不再是终点。\n\n§e效果：§r\n1. §b死亡不掉落§r：保留所有物品、盔甲和经验。\n2. §b自我牺牲§r：在发挥作用后，圣符会消耗掉一个。");
            translationBuilder.add("jei.tuanzis_mod.berserk_charm.description", "【狂暴护符】\n一个能够激发潜在力量的特殊护符。\n\n§e触发条件：§r\n1. 必须处于§b副手栏§r。\n2. 玩家生命值低于 §c30%§r。\n\n§e激活效果：§r\n1. 消耗 §e1 个§r 护符。\n2. 获得 15 秒的 §6力量 II§r 与 §b速度 II§r 效果。\n3. 该物品会进入 §e15 秒的冷却状态§r，在此期间无法再次触发（即便生命值依然低于 30%），从而防止同一时间消耗掉多个护符。");
            translationBuilder.add("jei.tuanzis_mod.compatibility.infinity_mending", "【附魔兼容性增强】\n现在 §b无限 (Infinity)§r 与 §b经验修补 (Mending)§r 互相兼容，可以同时附魔在同一把弓上。");
            translationBuilder.add("item.minecraft.warden_spawn_egg.jei.description", "【监守者】\n一种极其危险的生物，通常潜伏在深暗之域的远古城市中。\n\n§e奖励增强：§r\n1. §b经验提升§r：现在被玩家或被驯服的狼杀死时，会掉落 §a275§r 点经验值（原为 5 点）。\n2. §b稀有掉落§r：若玩家对单个监守者累计造成超过 §c50%§r 最大生命值的伤害，该监守者死亡时有 §a10%§r 的概率掉落§6《灵魂绑定》§r附魔书（受抢夺影响，每级增加 2.5%）。\n\n§7提示：虽然经验变多了，但它依然非常危险，建议做好充分准备再进行挑战。§r");

            translationBuilder.add("jei.tuanzis_mod.experience.description", "【阅历附魔】\n增加击杀生物时获得的经验收益。\n\n§e效果：§r\n1. §b收益提升§r：每一级增加 §a25%§r 的经验收益（向上取整）。\n2. §b生效条件§r：仅在主手持有该附魔武器击杀生物时生效。\n3. §b范围§r：对除击杀玩家外的所有生物有效。\n\n§7说明：最高等级为 4 级。30 级附魔台最高只能刷出 3 级，4 级需通过铁砧合并或特殊战利品获得。§r");
            translationBuilder.add("jei.tuanzis_mod.warden_heart.description", "【坚守者的心脏】\n击杀监守者 (Warden) 获得的核心材料，蕴含着其顽强生命力与声波能量。\n\n§e获取方式：§r\n1. §b稀有掉落§r：击杀监守者 (Warden) 时有 §a25%§r 的概率掉落（受抢夺附魔影响，每级抢夺增加 10% 掉落概率）。\n\n§e用途：§r\n1. §b合成原料§r：与 3 个 §b回响碎片 (Echo Shard)§r 和 1 根 §b木棍§r 合成强力防御武器——§6回响破障者§r。\n2. §b装备修复§r：可用于在铁砧中修复§6回响破障者§r武器。");
            translationBuilder.add("jei.tuanzis_mod.echo_breaker.description", "【回响破障者】\n使用坚守者的心脏与回响碎片锻造的终极防御型防具/武器。蕴藏着能抵御甚至反弹声波伤害的神奇力量。\n\n§e被动效果：§r\n1. §b声波吸收§r：仅在主手持有生效，副手及快捷栏不生效。在受到监守者音波爆破伤害时，§a自动减免 15%§r 伤害。\n\n§e主动效果 (右键使用)：§r\n1. §b使用限制§r：仅在§c副手无物品§r时才可以使用右键格挡。\n2. §b完美格挡§r：右键格挡持续 §e0.75 秒§r。格挡期间§a免疫 100% 音波爆破伤害§r。\n3. §b声波反弹§r：在完美格挡音波爆破时，将声波完美反弹给发射源，对目标造成 §c18 点§r 真实伤害并附加 §9强烈击退§r 效果。\n4. §b格挡代价§r：每次格挡成功将额外扣除 §c3 点§r 耐久值。\n5. §b冷却机制§r：格挡§c失败§r则触发 §e2.0 秒§r 冷却，若格挡§a成功§r则触发 §64.0 秒§r 冷却。\n\n§e修复与维护：§r\n可以使用§b坚守者的心脏§r在铁砧中修复其耐久度。");
            translationBuilder.add("enchantment.tuanzis_mod.chain_mining", "连锁采掘");
            translationBuilder.add("enchantment.tuanzis_mod.blood_rage", "血怒");
            translationBuilder.add("enchantment.tuanzis_mod.berserker", "狂战士");
            translationBuilder.add("enchantment.tuanzis_mod.buzzing_rhythm", "蜂鸣节律");
            translationBuilder.add("effect.tuanzis_mod.blood_rage", "血怒");
            translationBuilder.add("effect.tuanzis_mod.buzzing_rhythm", "节律");
            translationBuilder.add("death.attack.tuanzis_mod.blood_rage_feedback", "%s 因血怒反噬而亡");
            translationBuilder.add("key.tuanzis_mod.chain_mining", "连锁采掘激活键");
            translationBuilder.add("key.category.tuanzis_mod", "团子的模组");
            translationBuilder.add("key.category.minecraft.tuanzis_mod", "团子的模组");
            translationBuilder.add("key.category.tuanzis_mod.tuanzis_mod", "团子的模组");

            String chainDesc = "【连锁采掘附魔】\n" +
                    "按住快捷键同时挖掘方块，可瞬间将周围相连的同类方块一并采集。\n\n" +
                    "§e功能：§r\n" +
                    "1. §b连锁采集§r：挖掘一个方块时，自动破坏周围相连的同类方块，掉落物正常生成。\n" +
                    "2. §b开采上限§r：等级 I 连锁 16 个，等级 II 连锁 32 个，等级 III 连锁 48 个，等级 IV 连锁 64 个。\n\n" +
                    "§e惩罚与限制：§r\n" +
                    "1. §b耐久损耗§r：每次连锁挖掘如常规采掘般，正常扣除工具耐久。若连锁过程中工具损毁，连锁会立刻安全切断。\n" +
                    "2. §b饱食度消耗§r：每额外挖掘 1 个方块，额外增加 §c0.25§r 点消耗度。游戏将直接计算并即时扣除您的饱和度和饥饿值。\n\n" +
                    "§7获取方式：目前无生存获取方式，仅限创造模式获取。§r";
            translationBuilder.add("jei.tuanzis_mod.chain_mining.description", chainDesc);

            String bloodRageDesc = "【血怒附魔】\n" +
                    "将战斗的狂热转化为纯粹的破坏力。这是一把双刃剑。\n\n" +
                    "§e功能：§r\n" +
                    "1. §b击杀爆发§r：击杀任何生物时，玩家获得持续 §e7 秒§r 的“血怒”buff。\n" +
                    "2. §b伤害狂飙§r：血怒期间，玩家造成的攻击伤害提升 §a40%§r (乘算)。\n\n" +
                    "§e代价与反噬：§r\n" +
                    "1. §b防御崩塌§r：血怒期间，玩家受到的所有伤害也提升 §c30%§r (乘算)。\n" +
                    "2. §b命悬一线§r：若在 7 秒内未再次击杀生物刷新时间，状态结束时将受到 §c2 点 (1颗心)§r 无视护甲、不被保护附魔减免的反馈伤害。\n" +
                    "3. §b冲突互斥§r：与 §b火焰附加 (Fire Aspect)§r 排斥，但完美兼容 §b锋利 (Sharpness)§r、§b亡灵杀手§r 和 §b节肢杀手§r。\n\n" +
                    "§7获取方式：最高等级 I 级。可通过附魔台直接附魔、地牢箱搜刮或村民交易获得。§r";
            String berserkerDesc = "【狂战士附魔】\n" +
                    "将濒死的绝境转化为毁天灭地的反击力量。\n\n" +
                    "§e功能：§r\n" +
                    "1. §b绝境怒火§r：穿戴该附魔胸甲时，近战攻击伤害随已损失生命值比例获得提升。每损失 10% 最大生命值，近战伤害增加 §a5%（等级 I）§r 或 §a8%（等级 II）§r。最多提升至生命值低于 §c5%§r 时达到上限。\n" +
                    "2. §b伤势实时变化§r：当生命值因治疗而恢复时，伤害加成实时下降。\n\n" +
                    "§e代价与惩罚：§r\n" +
                    "1. §b破甲减免§r：作为代价，胸甲本身提供的基础护甲值减少 §c35%（等级 I）§r 或 §c30%（等级 II）§r（即实际保留胸甲基础护甲值的 65% 或 70%，例如 8 点护甲 of 钻石胸甲在 II 级下仅扣除 2 点，仍可提供 6 点护甲，绝非削减到仅剩 30%）。\n" +
                    "2. §b冲突互斥§r：与 §b保护§r、§b火焰保护§r、§b爆炸保护§r、§b弹射物保护§r、§b摔落保护§r 等所有保护类附魔互斥。\n\n" +
                    "§7获取方式：最高等级 II 级。可通过附魔台直接附魔（稀有级）、战利品箱搜刮或村民交易获得。§r";
            translationBuilder.add("jei.tuanzis_mod.blood_rage.description", bloodRageDesc);
            translationBuilder.add("jei.tuanzis_mod.berserker.description", berserkerDesc);

            translationBuilder.add("hud.tuanzis_mod.chain_mining.active", "连锁挖掘§a已激活");
            translationBuilder.add("jei.tuanzis_mod.scarecrow.description", "【稻草人】\n一个普通的装饰性物品，也是制作高级防御道具——§b假目标 (Decoy Totem)§r 的核心基础组件。\n\n§e获取方式：§r\n1. §b无序合成§r：由 1 个干草块、1 根木棍和 1 个雕刻南瓜合成。");
            translationBuilder.add("jei.tuanzis_mod.decoy_totem.description", "【假目标】\n极其强大的战略防御道具。使用后可以完美吸引周围敌对生物的注意力，为自己创造安全的输出或逃生环境。\n\n§e效果与机制：§r\n1. §b幻影生成§r：放置后产生一个持续 §e15 秒§r 的玩家幻影，吸引半径 §a10 格§r 内所有怪物的仇恨。\n2. §b完美伪装§r：幻影与释放时的玩家一模一样（包括皮肤、身上所穿盔甲与手持物品）。\n3. §b属性继承§r：幻影的血量与护甲值完美继承释放瞬间玩家的数据。\n4. §b拟真行为§r：幻影会随机进行走动、跑动、跳跃等模拟真实玩家的动作。在受到伤害时，会立即切换为奔跑动作大跳着逃跑，远离伤害来源！\n5. §b碎裂余威§r：幻影死亡时不掉落任何物品，但发出玻璃般的碎裂声。激怒半径 §a10 格§r 内所有怪物，使其获得 §c速度 II§r 效果持续 §e10 秒§r。\n\n§e获取方式：§r\n1. §b有序合成§r：上排为[空、幽匿脉络、空]，中排为[幻翼膜、稻草人、幻翼膜]，下排为[萤石、红石、萤石]。\n\n§7注：每次使用会触发 §c15 秒§r 的物品冷却时间。");

            // 缚灵笼翻译
            translationBuilder.add(ModItems.VILLAGER_CAGE, "缚灵笼");
            translationBuilder.add("item.tuanzis_mod.villager_cage.tooltip.empty", "§7空笼");
            translationBuilder.add("item.tuanzis_mod.villager_cage.tooltip.filled", "§b内含: %s - %s（等级%d）");
            translationBuilder.add("message.tuanzis_mod.villager_cage.need_solid", "§c需要固体方块表面才能释放村民！");
            translationBuilder.add("message.tuanzis_mod.villager_cage.golem_aggro", "§c附近守护中的铁傀儡对你产生了敌意！");
            translationBuilder.add("jei.tuanzis_mod.villager_cage.description",
                    "【缚灵笼】\n一件神秘的囚禁装置，可将村民封印于其中并跨维度运输。\n\n" +
                            "§e捕捉村民：§r\n" +
                            "1. §b主手持有§r缚灵笼，§b右键村民§r即可捕捉，播放灵魂沙音效并产生末影粒子。\n" +
                            "2. 村民所有数据（职业/等级/交易/命名）均完整保存，§c捕捉后笼子即销毁§r（一次性使用）。\n" +
                            "3. §c注意§r：若村民受到铁傀儡主动保护，捕捉将引发半径 §c16格§r 内所有傀儡的仇恨！\n\n" +
                            "§e释放村民：§r\n" +
                            "1. §b潜行 + 右键固体方块表面§r释放，村民在方块上方生成，数据完整恢复。\n" +
                            "2. 释放后笼子消失；若目标位置无固体方块或空间不足则拒绝释放并提示。\n\n" +
                            "§e特殊说明：§r\n" +
                            "1. §b跨维度运输§r：村民数据存于物品中，可在任意维度释放。\n" +
                            "2. 交易锁定状态保留，但床与工作站绑定会清除（需重新绑定）。\n\n" +
                            "§e合成：§r\n铁锭 绿宝石块 铁锭\n铁锭  灵魂沙  铁锭\n铁锭  铁锭  铁锭");

            // 试炼假人翻译资源
            translationBuilder.add(me.tuanzi.init.ModItems.TRIAL_DUMMY, "试炼假人");
            translationBuilder.add("entity.tuanzis_mod.trial_dummy", "试炼假人");
            translationBuilder.add("jei.tuanzis_mod.trial_dummy.description", "【试炼假人】\n用于测试玩家伤害输出与DPS的专业实体辅助工具。\n\n§e使用规则：§r\n1. §b放置§r：手持右键方块表面放置，生成假人。只能放置在固体方块上方。\n2. §b回收§r：空手且潜行状态下右键点击假人可将其收回为物品。每次回收消耗 1 点物品耐久度。耐久归零时物品消失，假人消散并掉落木棍和干草块。收回时身上穿戴的全部盔甲也将无损掉落！\n3. §b无敌与防御继承§r：假人实体本身无敌（除创造模式左键一击即碎），不受任何火烧、跌落等环境伤害。允许玩家右键为其穿戴/对换任意盔甲防具与武器，假人将完美继承所有盔甲防御值、韧性、附魔保护及药水减免，提供100%最真实的伤害测试环境！\n4. §b武器与箭矢保护§r：攻击假不消耗玩家武器工具耐久，射击不消耗箭矢。\n5. §bDPS统计§r：受击时头顶生成橙色伤害跳字。Action bar 实时显示累计伤害与DPS。未攻击 4 秒自动归档重置。空手非潜行右键可向聊天栏输出上一轮（或进行中）的极其详尽的伤害测试数据！");
            translationBuilder.add("hud.tuanzis_mod.trial_dummy.actionbar", "⚔ 累计伤害: %s | DPS: %s");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.reset", "§c[试炼假人] 测试结束，DPS 统计已归档重置。");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.no_tests", "§6[试炼假人] 当前没有任何测试数据。攻击假人以开启测试。");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.title_active", "============ §a试炼假人 伤害统计 (进行中)§r ============");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.title_archive", "============ §6试炼假人 伤害统计 (已归档)§r ============");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.total_damage", "▶ 累计输出伤害: §e%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.max_damage", "▶ 单次最大伤害: §e%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.hits", "▶ 有效攻击次数: §e%s§r 次");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.dps", "▶ 平均每秒伤害 (DPS): §c%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.duration", "▶ 伤害测试时长: §a%s§r 秒");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.footer", "================================================");

            // 灵笼贸易站中文翻译
            translationBuilder.add(me.tuanzi.init.ModBlocks.SOUL_MERCHANT_STATION, "灵笼贸易站");
            translationBuilder.add(me.tuanzi.init.ModBlocks.SOUL_MERCHANT_STATION.asItem(), "灵笼贸易站");
            translationBuilder.add("item.tuanzis_mod.soul_merchant_station.tooltip", "右键放置，导入村民以进行无AI超高TPS无实体村民交易。");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.imported", "§a村民已入驻！");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.no_villager", "§c当前贸易站尚未入驻村民！");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.already_has_villager", "§c该贸易站中已经入驻了一位村民！");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.extracted", "§a村民已被重新封装！");
            translationBuilder.add("jei.tuanzis_mod.soul_merchant_station.description",
                    "【灵笼贸易站】\n一个革命性的无AI无实体村民交易装置。极大优化服务器FPS/TPS，同时保留核心玩法。\n\n" +
                            "§e功能：§r\n" +
                            "1. §b村民导入§r：手持装有村民的§b缚灵笼§r右键此方块，可将村民导入贸易站。缚灵笼消耗，同时外观上显示村民职业的3D浮空图标。\n" +
                            "2. §b村民取出§r：手持§c空缚灵笼§r且§e潜行+右键§r此方块，可安全地将村民重新封入空缚灵笼中，方块本身完好。\n" +
                            "3. §b无AI交易§r：右键它会直接打开完整的村民交易界面，经验累积、等级提升与原版完全同步，且村民100%安全，不受伤害。\n" +
                            "4. §b自动刷新§r：每天黎明或睡醒时，若贸易站相邻 6 面（东、西、南、北、上、下）贴有该村民所对应且§b未被占用的工作站点§r，锁定的交易会自动刷新（清空红叉）。\n" +
                            "5. §b命名支持§r：对贸易站使用§b命名牌§r可修改其名称，显示在交易界面顶部。\n" +
                            "6. §b完全防爆§r：方块本身完全免疫任何爆炸，村民处于永久温室中绝对安全。");

            // 旅者手札相关中文翻译
            translationBuilder.add(ModItems.TRAVELERS_NOTEBOOK, "旅者手札");
            translationBuilder.add(ModItems.TELEPORTATION_PAPER, "传送纸");
            translationBuilder.add(ModItems.SIGNPOST_RUNE, "道标符石");

            translationBuilder.add("item.tuanzis_mod.travelers_notebook.tooltip.energy", "⏣ 能量：%d/%d");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.unbound", "§8[未绑定]§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.bind_hint", "§7潜行+右键以绑定当前位置§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.bound", "§a[已绑定]§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.dimension", "§7维度：%s§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.coords", "§7坐标：X: %s, Y: %s, Z: %s§r");

            translationBuilder.add("message.tuanzis_mod.signpost_rune.bound", "§a位置已成功绑定！§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.insufficient_energy", "§c旅者手札：能量不足§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.interrupted", "§c传送被打断§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.starting", "§d传送开始引导... 请保持静止，持续 3 秒§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.cooldown", "§c旅者手札：冷却中... 剩余 %.1f 秒§r");

            translationBuilder.add("container.tuanzis_mod.travelers_notebook", "旅者手札存储");

            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.teleport", "传送");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.energy_status", "⏣ 能量：%d/64");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.empty_slots", "请在存储界面中放入道标符石进行目的地标记。");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.select_hint", "请在左侧列表中选择一个已绑定的道标符石开始传送。");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.dim_label", "维度：%s");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.energy_cost", "传送消耗：%d 能量");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.no_energy_warning", "能量不足");

            // 维度翻译
            translationBuilder.add("dimension.minecraft.overworld", "主世界");
            translationBuilder.add("dimension.minecraft.the_nether", "下界");
            translationBuilder.add("dimension.minecraft.the_end", "末路之地");

            translationBuilder.add("jei.tuanzis_mod.travelers_notebook.description", "【旅者手札】\n一本凝聚了虚空维度的传送手札。\n\n§e使用方法：§r\n1. §b右键点击§r：打开水晶书本传送界面。选择一个已绑定的符石并点击传送按钮。\n2. §b潜行+右键§r：打开内部存储界面（3x9 共 27格）。\n\n§e存储与充能：§r\n1. 最左上角第一格（Slot 0）为 §e燃料格§r。在此格放入 §b传送纸§r 并在关闭界面时自动将其消耗充能，每张增加 1 点能量，上限 64 点。\n2. 剩余 26 格仅限放置已绑定的 §b道标符石§r。\n3. 手札本身无法被附魔或在砧上修复。\n\n§e传送规则与消耗：§r\n1. §b同维度§r传送消耗 §a1§r 点能量，§b跨维度§r传送消耗 §a2§r 点能量。\n2. 传送伴随 §e3 秒引导时间§r，期间受到伤害或产生移动都将打断传送。\n3. 传送后同维度冷却 3 秒，跨维度冷却 5 秒。\n\n§c安全警告：§r\n若手札物品实体在世界中被火烧、爆炸或被仙人掌摧毁，其内部存储的所有物品将全部在原地掉出！");
            translationBuilder.add("jei.tuanzis_mod.teleportation_paper.description", "【传送纸】\n一种被注入微弱末影能量的羊皮纸。\n\n§e用途：§r\n唯一的充能媒介。将其放进 §b旅者手札§r 存储界面的第一格（燃料格），在关闭界面后手札将消耗纸张进行能量充实，每消耗一张补充 1 点能量。");
            translationBuilder.add("jei.tuanzis_mod.signpost_rune.description", "【道标符石】\n记录世界之维空间坐标的符石。\n\n§e使用方法：§r\n1. §b绑定位置§r：主手或副手手持它并在任意地点右键点击，符石将立即绑定当前坐标与维度，并播放清脆的音效。\n2. §b自定义名称§r：绑定的符石可以使用 §b铁砧§r 进行重命名，该自定义名称将在 §b旅者手札§r 的传送列表里直接显示。\n\n§7注：符石不可堆叠。只有绑定了位置的符石才能放进手札的存储格中用于传送。");

            // 肾上腺素药水效果中文翻译
            translationBuilder.add(ModStatusEffects.ADRENALINE.value(), "肾上腺素");
            translationBuilder.add(ModStatusEffects.ADRENALINE_OVERDRAW.value(), "肾上腺素透支");

            translationBuilder.add("item.minecraft.potion.effect.adrenaline", "肾上腺素药水");
            translationBuilder.add("item.minecraft.splash_potion.effect.adrenaline", "喷溅型肾上腺素药水");
            translationBuilder.add("item.minecraft.lingering_potion.effect.adrenaline", "滞留型肾上腺素药水");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.adrenaline", "肾上腺素药箭");

            translationBuilder.add("item.minecraft.potion.effect.adrenaline_ii", "肾上腺素药水 II");
            translationBuilder.add("item.minecraft.splash_potion.effect.adrenaline_ii", "喷溅型肾上腺素药水 II");
            translationBuilder.add("item.minecraft.lingering_potion.effect.adrenaline_ii", "滞留型肾上腺素药水 II");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.adrenaline_ii", "肾上腺素药箭 II");

            translationBuilder.add("item.minecraft.potion.effect.long_adrenaline", "肾上腺素药水 (延长)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_adrenaline", "喷溅型肾上腺素药水 (延长)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_adrenaline", "滞留型肾上腺素药水 (延长)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_adrenaline", "肾上腺素药箭 (延长)");

            translationBuilder.add("jei.tuanzis_mod.adrenaline_potion.description", "【肾上腺素药水】\n一种能瞬间激发潜能、大幅提升行动与攻击速度的强效药剂，但会导致严重的透支反噬。\n\n§e饮用效果：§r\n1. §b极限加成§r：饮用后攻击速度提升 §a15% * 等级§r，移动速度提升 §a7.5% * 等级§r。\n2. §b持续时间§r：普通版 45 秒，增强版 II 级 30 秒，延长版 1 分 30 秒。\n\n§e透支与惩罚机制：§r\n1. §b立即透支§r：饮用时立即获得一层§c“肾上腺素透支”§r效果（持续至药水Buff结束）。\n2. §b无法消除§r：透支效果§e无法被牛奶清除§r。如果在药水Buff结束时仍处于透支状态，将触发透支副作用。\n3. §b副作用表现§r：每级透支给予 §c30 秒的虚弱 I + 挖掘疲劳 I§r。\n4. §b连续饮用叠加§r：若在透支效果未结束时连续饮用，会§6叠加透支效果的等级与时间§r。每多喝一瓶，透支等级提升 1 级（最高 IV 级），结束时的副作用持续时间也随之线性叠加（I级30秒，II级60秒，III级90秒，IV级120秒）。");

            // 净化药水与背水药水中文翻译
            translationBuilder.add(ModStatusEffects.PURIFYING_PULSE.value(), "净化脉冲");
            translationBuilder.add(ModStatusEffects.DESPERATE_STAND.value(), "背水一战");

            translationBuilder.add("item.minecraft.potion.effect.purifying", "净化药水");
            translationBuilder.add("item.minecraft.splash_potion.effect.purifying", "喷溅型净化药水");
            translationBuilder.add("item.minecraft.lingering_potion.effect.purifying", "滞留型净化药水");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.purifying", "净化药箭");

            translationBuilder.add("item.minecraft.potion.effect.long_purifying", "净化药水 (延长)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_purifying", "喷溅型净化药水 (延长)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_purifying", "滞留型净化药水 (延长)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_purifying", "净化药箭 (延长)");

            translationBuilder.add("item.minecraft.potion.effect.desperate_stand", "背水药水");
            translationBuilder.add("item.minecraft.splash_potion.effect.desperate_stand", "喷溅型背水药水");
            translationBuilder.add("item.minecraft.lingering_potion.effect.desperate_stand", "滞留型背水药水");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.desperate_stand", "背水药箭");

            translationBuilder.add("death.attack.tuanzis_mod.desperate_stand", "%1$s 在背水一战后因积攒的创伤爆发而亡");
            translationBuilder.add("death.attack.tuanzis_mod.desperate_stand.player", "%1$s 在与 %2$s 战斗后的背水一战创伤结算中倒下了");
            translationBuilder.add("hud.tuanzis_mod.trauma_bar", "创伤 %s | %ss");

            translationBuilder.add("jei.tuanzis_mod.purifying_potion.description", "【净化药水】\n能够持续驱散负面侵蚀并保留正面增益的净化药剂。\n\n§e状态效果 - 净化脉冲：§r\n1. §b瞬间净化§r：饮用瞬间立即清除身上所有§a牛奶可清除的负面状态§r（保留全部正面与中性状态）。\n2. §b周期驱散§r：普通版持续 45 秒，延长版持续 90 秒。持续期间每 §e5 秒§r 自动清除 1 个当前负面状态。\n3. §b负面抗性§r：持续期间新获得的牛奶可清除的负面状态，其持续时间 §a-50%§r。\n4. §c特殊限制§r：对「肾上腺素透支」无效，且无法清除 Boss 过热条等非状态效果机制。\n5. §7与牛奶区别§r：牛奶会一次性清除所有状态，净化药水只清理负面并完整保留正面状态。");
            translationBuilder.add("jei.tuanzis_mod.desperate_stand_potion.description", "【背水药水】\n将痛苦记账延后、以杀敌消账的高风险战斗药剂（持续 30 秒，无延长版本）。\n\n§e状态效果 - 背水一战：§r\n1. §b伤害延后§r：效果期间受到的常规伤害不会立即扣减生命，而是以§f“创伤值”§r形式记账延后。\n2. §b杀敌消账§r：延迟期间每击杀 1 个敌对生物，创伤值减少该生物§a最大生命值 × 10%§r。\n3. §b近战增伤§r：效果期间造成的近战伤害 §a+10%§r。\n4. §b最终结算§r：效果结束后的 1 tick 统一结算（提前清除仍会结算）。若剩余创伤值大于 0，受到等同于剩余创伤值的§c真实伤害§r（无视护甲、抗性、伤害吸收），可致死（不死图腾/不死药水可触发免死）。\n5. §b创伤 HUD§r：生命条上方显示白色心形创伤条与倒计时，可在模组配置中调整冲突显示位置。");

            String wolfCommandDesc = "【战狼护符】\n" +
                    "一个能够赐予驯养战狼无穷威能与生命力的护符。\n\n" +
                    "§e持有效果（必须置于副手）：§r\n" +
                    "1. §b生命加成§r：你所有驯服的狼获得额外 §a+4§r 点最大生命值。\n" +
                    "2. §b撕裂利爪§r：狼的攻击有 §a15%§r 概率使目标进入 §c撕裂§r 状态，持续 8 秒。若目标已处于撕裂状态，则刷新时间并增加 1 级（最高 4 级）。\n" +
                    "3. §b不死战意§r：当狼受到致命伤害时，不会死亡，而是会获得 §e5 秒的无敌与激怒§r（攻击速度翻倍，移动和攻击力增强），随后狼会力竭倒地并消耗护符 1 点耐久。\n\n" +
                    "§e倒地状态：§r\n" +
                    "倒地的狼无法移动、无法攻击、免疫一切常规伤害且禁止使用拴绳牵引。喂食其 §e腐肉 10 次§r 即可使其满血复活！\n\n" +
                    "§e状态效果 - 撕裂：§r\n" +
                    "每 0.5s（10 ticks）判定一次。若在此期间实体移动，则受到 §c0.5 * 等级§r 点的魔法伤害；若不移动则不受伤害。\n\n" +
                    "§c注意：护符无法修复，耐久上限为 3，最大堆叠为 1。§r";
            translationBuilder.add("jei.tuanzis_mod.wolf_command.description", wolfCommandDesc);

            String seekingArrowDesc = "【追踪箭附魔】\n" +
                    "仅适用于弩的宝藏级附魔。在瞄准与射击时，赋予弩神秘的弹道修正能力。\n\n" +
                    "§e附魔效果：§r\n" +
                    "1. §b目标高亮§r：手持已装填此附魔的弩瞄准时，被瞄准的生物会在客户端高亮显示（仅限瞄准者本人可见）。\n" +
                    "2. §b弹道修正§r：箭矢射出后，在 0.5 秒（10 ticks）后，向射出瞬间准星瞄准的高亮实体（若有）或指向的坐标点（若无实体）进行一次不超过 30 度的自动修正。优先追踪实体！\n\n" +
                    "§e使用限制：§r\n" +
                    "1. §b单次修正§r：每支箭矢在飞行中仅可且仅会进行一次修正，无法在空中拐大弯。\n" +
                    "2. §b移动预判§r：对移动的目标具有预判逻辑（基于发射时目标的移动向量，推算 0.5 秒后的位置），但无法追踪目标的加速度或运动方向改变（若目标在修正后改变方向，箭矢仍会射失）。\n" +
                    "3. §b互斥机制§r：与 §b多重射击 (Multishot)§r 互斥。\n\n" +
                    "§7获取途径：属于“宝藏附魔”，无法通过附魔台获得，也无法与村民交易。仅能从野外遗迹、要塞等宝箱中开出。";
            translationBuilder.add("jei.tuanzis_mod.seeking_arrow.description", seekingArrowDesc);
            translationBuilder.add("enchantment.tuanzis_mod.seeking_arrow", "追踪箭");

            // 手里剑与地狱炖菜中文翻译
            translationBuilder.add(ModItems.SHURIKEN, "手里剑");
            translationBuilder.add(ModStatusEffects.SHURIKEN_STUCK.value(), "手里剑嵌入");

            String shurikenDesc = "【手里剑】\n" +
                    "一种轻巧且飞行速度极快的极速远程投掷武器。\n\n" +
                    "§e特殊投掷：§r\n" +
                    "1. §b极速普通投掷§r：伤害为 4，飞行速度是箭的 1.5 倍，无任何抛物线下坠。单发右键有 0.2 秒的投掷冷却。\n" +
                    "2. §b潜行三连发§r：按住潜行 (Shift) + 右键可一次性消耗 3 枚，向前方的扇形区域射出 3 枚手里剑。每发手里剑独立计算并造成伤害。使用后进入 0.6 秒的额外整体冷却。\n\n" +
                    "§e手里剑嵌入负面效果：§r\n" +
                    "1. §b移动惩罚§r：击中目标时，有 20% 的概率对目标施加“手里剑嵌入”效果。每一枚嵌入的手里剑使目标移动速度 -10%，最多嵌入 3 枚（即移速 -30% 限制）。\n" +
                    "2. §b时间刷新§r：再次命中目标时，会将目标身上所有已嵌入的手里剑的持续时间全部刷新回 8 秒。\n" +
                    "3. §b物品脱落§r：8秒内未刷新，手里剑会自动从目标身上脱落，掉落在目标脚下成为可拾取实体。\n" +
                    "4. §bPVP脱落对抗§r：玩家被嵌入时，每次受到伤害有 15% 概率脱落 1 枚手里剑，每次挥动作战手臂有 10% 概率脱落 1 枚手里剑。";
            translationBuilder.add("jei.tuanzis_mod.shuriken.description", shurikenDesc);

            translationBuilder.add(ModItems.NETHER_STEW, "地狱炖菜");
            translationBuilder.add(ModStatusEffects.HELL_FIRE.value(), "地狱之火");
            translationBuilder.add(ModStatusEffects.BLAZING_HUNGER.value(), "烈焰饥渴");
            translationBuilder.add(ModStatusEffects.HYDROPHOBIA.value(), "惧水");
            translationBuilder.add("death.attack.tuanzis_mod.hydrophobia", "%s 碰到了水，痛苦地蒸发了");

            String netherStewDesc = "【地狱炖菜】\n" +
                    "一种由地狱火种提炼而成的魔化热辣炖菜，可堆叠至 64 个，食用后返还空碗。食用后将赋予玩家持续 1 分 30 秒的双刃剑式三大状态效果：\n\n" +
                    "§e正面效果 - 地狱之火：§r\n" +
                    "1. 获得完全的§6免疫火焰与岩浆伤害§r能力。\n" +
                    "2. 近战攻击有 60% 概率点燃目标 2 秒。\n" +
                    "3. 攻击处于着火状态的目标时，近战伤害额外 +1 点。\n\n" +
                    "§c副作用 1 - 烈焰饥渴：§r\n" +
                    "玩家的饱食度与饱和度消耗速度翻倍。\n\n" +
                    "§c副作用 2 - 惧水：§r\n" +
                    "1. 玩家变得极度惧怕水源。在水中（或雨中）时每 1 秒受到 2 点伤害。\n" +
                    "2. 此伤害属于真实伤害，无视任何护甲，且绝对不会因为任何抗性提升或伤害吸收效果而减少！";
            translationBuilder.add("jei.tuanzis_mod.nether_stew.description", netherStewDesc);

            // 处决与连锁苦痛中文翻译
            translationBuilder.add("enchantment.tuanzis_mod.execute", "处决");
            translationBuilder.add("death.attack.tuanzis_mod.execute_backlash", "%s 无法承受自身杀意的反噬");
            String executeDesc = "【处决附魔】\n" +
                    "一种可附魔于剑和斧上的强力战斗型附魔。通过引导自身的狂乱杀意对低生命值目标进行绝对斩杀！\n\n" +
                    "§e附魔效果：§r\n" +
                    "当攻击目标的当前生命百分比低于指定阈值时触发，近战伤害获得极大比例的爆发式乘算增幅！\n" +
                    "1. §a等级 I§r：生命值低于 §e15%§r 触发，近战伤害提升 §a+25%§r。\n" +
                    "2. §a等级 II§r：生命值低于 §e25%§r 触发，近战伤害提升 §a+50%§r。\n" +
                    "3. §a等级 III§r：生命值低于 §e35%§r 触发，近战伤害提升 §a+75%§r。\n\n" +
                    "§c负面反噬代价 - 嗜血反噬：§r\n" +
                    "1. 每次成功触发处决斩杀伤害提升时，自身的杀意也会疯狂反噬自身！玩家自身将立刻受到伤害：\n" +
                    "   §c等级 * 1 点（I级1点，II级2点，III级3点）的真实伤害§r。\n" +
                    "2. 该反噬伤害为绝对真实伤害，无视任何护甲，且绝对不会因为任何抗性提升或伤害吸收效果而减少！极其致命！\n\n" +
                    "§e冲突与限制：§r\n" +
                    "与常规增伤附魔 §b锋利 (Sharpness)§r、§b亡灵杀手 (Smite)§r、§b节肢杀手 (Bane of Arthropods)§r 互斥。";
            translationBuilder.add("jei.tuanzis_mod.execute.description", executeDesc);

            translationBuilder.add("enchantment.tuanzis_mod.chain_pain", "连锁苦痛");
            translationBuilder.add("death.attack.tuanzis_mod.chain_pain", "%s 无法承受溢出的苦痛冲击波");
            String chainPainDesc = "【连锁苦痛附魔】\n" +
                    "仅可附魔于斧头武器的宝藏级稀有战斗附魔。能将击杀瞬间产生的多余溢出苦痛，以波荡形式无情链击并传导给周围所有的敌人！\n\n" +
                    "§e附魔效果：§r\n" +
                    "使用附有此效果的斧头击杀任意敌人时，计算这次致死一击产生的溢出伤害（即实际造成的最终伤害减去目标被杀前的剩余生命值），并对其周围 §a5 格§r 范围内的其它所有敌人造成该溢出伤害的 §c50%§r。\n" +
                    "1. 苦痛传导会自动从近到远依次选择周围最多 §e5 个§r 敌对目标进行连锁轰击。\n" +
                    "2. 苦痛涟漪为溅射类型，能一次性对群体敌人造成毁灭性的清场扫尾！\n\n" +
                    "§e规则限制与互斥：§r\n" +
                    "1. §b无循环套娃§r：由该涟漪造成的传导伤害，绝对不会再次触发连锁苦痛效果，防范无限套娃崩盘。\n" +
                    "2. §b宝藏附魔§r：无法通过附魔台附魔获取，也无法与村民交易，仅能通过搜刮地牢、要塞、远古城市箱子产出。\n" +
                    "3. §b冲突互斥§r：与常规工具附魔 §b精准采集 (Silk Touch)§r 互斥。";
            translationBuilder.add("jei.tuanzis_mod.chain_pain.description", chainPainDesc);

            String buzzingRhythmDesc = "【蜂鸣节律附魔】\n" +
                    "一种可附魔于剑类武器的稀有战斗型附魔。可以通过极富节奏的连续打击极大地强化自身的攻击伤害！\n\n" +
                    "§e附魔效果：§r\n" +
                    "1. §b节律增伤§r：当持有者使用带有此附魔的武器连续攻击带有“蜂毒”或“蜂毒冷却”的目标时，每次攻击命中后叠加一层“节律”状态，持续 3 秒，最多叠加 1 + 等级（最高 5）层。每层节律使持有者的攻击伤害额外提升 §a3%§r（最高提升 15% 伤害）。\n" +
                    "2. §b时间过期§r：若 3 秒内未命中该带毒目标，节律层数立刻清零。\n" +
                    "3. §b触及范围加成§r：每一级附魔将为持有者额外增加 §b0.0625 格§r 的触及距离（最高增加 0.25 格）。\n\n" +
                    "§e冲突与限制：§r\n" +
                    "与常规战斗附魔 §b横扫之刃 (Sweeping Edge)§r、§b火焰附加 (Fire Aspect)§r、§b击退 (Knockback)§r 互斥。";
            translationBuilder.add("jei.tuanzis_mod.buzzing_rhythm.description", buzzingRhythmDesc);

            // 抽卡物品中文翻译
            translationBuilder.add(ModItems.STAR_TRAVEL_CARD_PACK, "星旅卡牌包");
            translationBuilder.add(ModItems.STAR_TRAVEL_CARD_CHEST, "星旅卡牌箱");
            translationBuilder.add(ModItems.SAKURA_FESTIVAL_CARD_PACK, "樱花祭卡牌包");
            translationBuilder.add(ModItems.SAKURA_FESTIVAL_CARD_CHEST, "樱花祭卡牌箱");
            translationBuilder.add(ModItems.NATIONAL_DAY_CARD_PACK, "国庆祭卡牌包");
            translationBuilder.add(ModItems.NATIONAL_DAY_CARD_CHEST, "国庆祭卡牌盒");
            translationBuilder.add(ModItems.HALLOWEEN_CARD_PACK, "万圣祭卡牌包");
            translationBuilder.add(ModItems.HALLOWEEN_CARD_CHEST, "万圣祭卡牌盒");
            translationBuilder.add(ModItems.CHRISTMAS_CARD_PACK, "圣诞祭卡牌包");
            translationBuilder.add(ModItems.CHRISTMAS_CARD_CHEST, "圣诞祭卡牌盒");
            translationBuilder.add(ModItems.NEW_YEAR_CARD_PACK, "元旦祭卡牌包");
            translationBuilder.add(ModItems.NEW_YEAR_CARD_CHEST, "元旦祭卡牌盒");
            translationBuilder.add(ModItems.PRIME_MINISTER_CARD_PACK, "新年祭卡牌包");
            translationBuilder.add(ModItems.PRIME_MINISTER_CARD_CHEST, "新年祭卡牌盒");
            translationBuilder.add("jei.tuanzis_mod.national_day_card_pack.description",
                    "【国庆祭卡牌包】\n" +
                            "国庆祭限定抽卡消耗凭证（单抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b单抽体验§r：手持右键点击使用，消耗 1 个卡牌包并在面前发射烟花，抽取 1 次国庆祭限定卡池奖励。\n" +
                            "2. §b卡池预览§r：按住 Shift + 右键点击，可直接打开卡池详情与定轨设置面板，实时查看各品质物品与当前保底抽数。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.national_day_card_chest.description",
                    "【国庆祭卡牌盒】\n" +
                            "国庆祭限定抽卡礼盒（十连抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b十连盛典§r：手持右键点击使用，消耗 1 个卡牌盒，环绕玩家周身升空 10 枚绚烂烟花，连续抽取 10 次国庆祭限定奖励！\n" +
                            "2. §b十连保底§r：十连抽必定至少获得 1 件稀有（含）以上品质奖励。\n" +
                            "3. §b卡池预览§r：按住 Shift + 右键点击打开卡池预览与定轨面板。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");

            translationBuilder.add("jei.tuanzis_mod.halloween_card_pack.description",
                    "【万圣祭卡牌包】\n" +
                            "万圣祭限定抽卡消耗凭证（单抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b单抽体验§r：手持右键点击使用，消耗 1 个卡牌包并在面前发射烟花，抽取 1 次万圣祭限定卡池奖励。\n" +
                            "2. §b卡池预览§r：按住 Shift + 右键点击，可直接打开卡池详情与定轨设置面板，实时查看各品质物品与当前保底抽数。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.halloween_card_chest.description",
                    "【万圣祭卡牌盒】\n" +
                            "万圣祭限定抽卡礼盒（十连抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b十连盛典§r：手持右键点击使用，消耗 1 个卡牌盒，环绕玩家周身升空 10 枚绚烂烟花，连续抽取 10 次万圣祭限定奖励！\n" +
                            "2. §b十连保底§r：十连抽必定至少获得 1 件稀有（含）以上品质奖励。\n" +
                            "3. §b卡池预览§r：按住 Shift + 右键点击打开卡池预览与定轨面板。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");

            translationBuilder.add("jei.tuanzis_mod.christmas_card_pack.description",
                    "【圣诞祭卡牌包】\n" +
                            "圣诞祭限定抽卡消耗凭证（单抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b单抽体验§r：手持右键点击使用，消耗 1 个卡牌包并在面前发射烟花，抽取 1 次圣诞祭限定卡池奖励。\n" +
                            "2. §b卡池预览§r：按住 Shift + 右键点击，可直接打开卡池详情与定轨设置面板，实时查看各品质物品与当前保底抽数。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.christmas_card_chest.description",
                    "【圣诞祭卡牌盒】\n" +
                            "圣诞祭限定抽卡礼盒（十连抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b十连盛典§r：手持右键点击使用，消耗 1 个卡牌盒，环绕玩家周身升空 10 枚绚烂烟花，连续抽取 10 次圣诞祭限定奖励！\n" +
                            "2. §b十连保底§r：十连抽必定至少获得 1 件稀有（含）以上品质奖励。\n" +
                            "3. §b卡池预览§r：按住 Shift + 右键点击打开卡池预览与定轨面板。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.new_year_card_pack.description",
                    "【元旦祭卡牌包】\n" +
                            "元旦祭限定抽卡消耗凭证（单抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b单抽体验§r：手持右键点击使用，消耗 1 个卡牌包并在面前发射烟花，抽取 1 次元旦祭限定卡池奖励。\n" +
                            "2. §b卡池预览§r：按住 Shift + 右键点击，可直接打开卡池详情与定轨设置面板，实时查看各品质物品与当前保底抽数。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.new_year_card_chest.description",
                    "【元旦祭卡牌盒】\n" +
                            "元旦祭限定抽卡礼盒（十连抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b十连盛典§r：手持右键点击使用，消耗 1 个卡牌盒，环绕玩家周身升空 10 枚绚烂烟花，连续抽取 10 次元旦祭限定奖励！\n" +
                            "2. §b十连保底§r：十连抽必定至少获得 1 件稀有（含）以上品质奖励。\n" +
                            "3. §b卡池预览§r：按住 Shift + 右键点击打开卡池预览与定轨面板。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.prime_minister_card_pack.description",
                    "【新年祭卡牌包】\n" +
                            "2027新年祭限定抽卡消耗凭证（以“首相”为主题，单抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b单抽体验§r：手持右键点击使用，消耗 1 个卡牌包并在面前发射烟花，抽取 1 次2027新年祭限定卡池奖励。\n" +
                            "2. §b卡池预览§r：按住 Shift + 右键点击，可直接打开卡池详情与定轨设置面板，实时查看各品质物品与当前保底抽数。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");
            translationBuilder.add("jei.tuanzis_mod.prime_minister_card_chest.description",
                    "【新年祭卡牌盒】\n" +
                            "2027新年祭限定抽卡礼盒（以“首相”为主题，十连抽）。\n\n" +
                            "§e使用方式：§r\n" +
                            "1. §b十连盛典§r：手持右键点击使用，消耗 1 个卡牌盒，环绕玩家周身升空 10 枚绚烂烟花，连续抽取 10 次2027新年祭限定奖励！\n" +
                            "2. §b十连保底§r：十连抽必定至少获得 1 件稀有（含）以上品质奖励。\n" +
                            "3. §b卡池预览§r：按住 Shift + 右键点击打开卡池预览与定轨面板。\n\n" +
                            "§e保底机制：§r\n" +
                            "与限定池共享保底。最多 90 抽必出当期限定传说大奖，20 抽内必出史诗级奖励！");

            // 裂虚之痕中文翻译
            translationBuilder.add(ModItems.RIFT_SCAR, "裂虚之痕");
            translationBuilder.add("item.tuanzis_mod.rift_scar.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.rift_scar.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.1", "外观: §a无形");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.2", "外观: §e涟漪");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.3", "外观: §6蚀痕");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.4", "外观: §c崩解");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.5", "外观: §4残响");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.1", "§7刚从虚空抽出，锋刃无形，完美无瑕。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.2", "§7剑脊浮现虚空涟漪，切割轨迹略带滞涩。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.3", "§7裂痕如蛛网蔓延，剑身呈现半透明紫色。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.4", "§7结构剧烈波动，每次挥砍都崩落细碎虚空尘。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.5", "§7几乎完全透明，仅余一道暗影轮廓，轻触即散。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.1", "§8在末地外沿的虚无夹缝中，一位末影骑士将自身的暗影");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.2", "§8与折断的龙息碎片融合，锻造出这柄剑。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.3", "§8它能察觉敌人护甲的缺失，一旦目标毫无防备，");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.4", "§8剑刃便穿透现实，直接撕扯灵魂。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.5", "§8据说剑中的虚空回响渴求着每次完美的切割。");
            translationBuilder.add("item.tuanzis_mod.rift_scar.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");

            String riftScarDesc = "【裂虚之痕】\n在末地外沿的虚无夹缝中，一位末影骑士将自身的暗影与折断的龙息碎片融合，锻造出这柄剑。它能察觉敌人护甲的缺失，一旦目标毫无防备，剑刃便穿透现实，直接撕扯灵魂。据说剑中的虚空回响渴求着每次完美的切割。\n\n§e属性：§r\n1. §a攻击力§r: 5.12 点。\n2. §a攻击速度§r: 2.0。\n3. §a横扫攻击比率§r: 0.25。\n\n§e虚无切割被动：§r\n1. 当攻击的目标当前护甲值为 0 时，你造成的伤害会提升至 175%。\n2. 若目标拥有护甲，则伤害保持原始值。\n\n§e磨损度外观机制：§r\n此剑的磨损度在诞生的那一刻便已随机决定 (0-1)，永久不可变更，与耐久度无关。不同的磨损度对应五种不同的外观阶段 (无形、涟漪、蚀痕、崩解、残响) 并在挥动/击中时具有独特的粒子和音效。\n\n§e修复与维护：§r\n可在铁砧中使用§b回响碎片§r修复其耐久度。";
            translationBuilder.add("jei.tuanzis_mod.rift_scar.description", riftScarDesc);

            // 钢御壁垒 (Steel Barrier) 与 坚盾之赐 (Steel Shield Gift) 翻译
            translationBuilder.add(ModItems.STEEL_BARRIER, "钢御壁垒");
            translationBuilder.add(ModStatusEffects.STEEL_SHIELD.value(), "钢盾");
            translationBuilder.add("enchantment.tuanzis_mod.steel_shield_gift", "坚盾之赐");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.1", "外观: §a崭新铸成");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.2", "外观: §e初经战阵");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.3", "外观: §6裂痕蔓延");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.4", "外观: §c千钧壁垒");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.5", "外观: §4濒毁残御");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.1", "§7刀身镜面般光洁，钢盾符文流转不息，散发出坚实的金属光泽。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.2", "§7刃口微卷，守护铭文泛起热锻青光，散发战斗初期的温热感。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.3", "§7护手处隐现发丝细纹，剑脊上的钢盾似在低鸣。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.4", "§7剑身斑驳蚀刻，布满裂痕，每道伤痕都记录着守卫的不屈。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.5", "§7符文破碎闪烁，钢盾虚影薄如蝉翼，似乎随时都会消散。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.1", "§8这是最后一位城墙守卫遗留的断刃之剑。其身虽殒，其志犹存。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.2", "§8匠人以秘法将骑士残魂与他的碎盾熔入剑脊，重新锻造。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.3", "§8挥动此剑时，钢盾虚影在身周流转加持，牢不可破。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.4", "§8一如当年，他以身为盾，不退半步。");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");

            String steelBarrierJeiDesc = "【钢御壁垒】\n最后一位城墙守卫的遗剑，其身虽殒，其志犹存。匠人以秘法将骑士残魂与碎盾熔入剑脊，挥动时钢盾虚影加身，一如当年他以身为盾，不退半步。\n\n§e属性：§r\n1. §a攻击力§r: 7.7 点。\n2. §a攻击速度§r: 1.6。\n\n§e钢盾被动：§r\n1. 每次持剑攻击命中目标时，获得1层“钢盾”状态效果，最高叠加至 5 层。\n2. 每层钢盾提供 §a+2 护甲值§r（可突破原版20上限）。\n3. 持续时间（5秒）结束后，钢盾层数衰减 1 层，衰减后仍持续 5 秒，而非直接消失，形成平缓的防御消退。";
            translationBuilder.add("jei.tuanzis_mod.steel_barrier.description", steelBarrierJeiDesc);

            String steelShieldGiftJeiDesc = "【坚盾之赐】\n最大等级 IV。对近战武器与工具生效。此附魔与其他归一化附魔互斥。\n\n§e属性：§r\n1. 提供 §a+0.5 × 等级 护甲值§r。\n2. 当持有者的护甲值超过 20 点时，每 1 点溢出护甲值使你的攻击伤害增加 §c0.0625 / 0.125 / 0.1875 / 0.25 × 溢出点数§r 的数值。";
            translationBuilder.add("jei.tuanzis_mod.steel_shield_gift.description", steelShieldGiftJeiDesc);

            // 星隙裁刃 (Star Rift Blade) 与 隙间裁决 (Gap Verdict) 中文翻译
            translationBuilder.add(ModItems.STAR_RIFT_BLADE, "星隙裁刃");
            translationBuilder.add(ModStatusEffects.STAR_RIFT.value(), "星隙");
            translationBuilder.add(ModStatusEffects.GAP_VERDICT_COOLDOWN.value(), "隙间裁决冷却");
            translationBuilder.add("enchantment.tuanzis_mod.gap_verdict", "隙间裁决");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.1", "外观: §a星芒初绽");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.2", "外观: §e轨痕微偏");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.3", "外观: §6隙光斑驳");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.4", "外观: §c星屑剥落");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.5", "外观: §4黯淡将熄");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.1", "§7刃口完整，星隙清晰明亮。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.2", "§7细小划痕沿星隙蔓延。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.3", "§7星隙忽明忽暗，边缘起毛。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.4", "§7刃脊缺蚀，星屑不断脱落。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.5", "§7星隙濒临闭合，只余微光。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.1", "§8星隙裁刃由坠星裂片与观星者的旧刃锻合而成，");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.2", "§8剑脊中封着一线未能闭合的星隙。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.3", "§8它第一次斩中目标时只留下裂隙，第二次斩击才会沿裂隙切入。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.4", "§8持有者必须持续追猎同一目标，才能让星隙真正张开；若频繁换敌，这把剑便只是一柄锋刃尚可的轻剑。");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");

            String starRiftBladeJeiDesc = "【星隙裁刃】\n由坠星裂片与观星者的旧刃锻合而成，剑脊中封着一线未能闭合的星隙。\n\n§e属性：§r\n1. §a基础攻击力§r: 7.0 点。\n2. §a攻击速度§r: 1.6。\n\n§e星隙机制：§r\n1. 命中目标时，若目标没有“星隙”，为其施加“星隙” 4 秒。\n2. 命中已带有“星隙”的目标时，本次攻击额外造成基础攻击力 20% (1.4 点) 的物理伤害，并刷新“星隙”持续时间 (4 秒)。\n3. 明确取舍：第一击只负责留下星隙，不享受额外伤害；切换目标会重新从“第一击”开始。对持续压制的单体目标收益高，对频繁切目标的群体战收益低。\n4. 星隙施加来源记录：由星隙裁刃自身机制施加的星隙标记为“本武器来源”；由附魔施加的星隙标记为“其他来源”，该记录用于附魔分层结算。\n\n§e磨损度外观机制：§r\n生成时随机决定磨损度 (0.0001 ~ 1.0)，永久固定。划分为五个阶段 (星芒初绽、轨痕微偏、隙光斑驳、星屑剥落、黯淡将熄)。按住 Shift 键查看详细背景故事与磨损详情。";
            translationBuilder.add("jei.tuanzis_mod.star_rift_blade.description", starRiftBladeJeiDesc);

            String gapVerdictJeiDesc = "【隙间裁决】\n最大等级 IV。适用于近战武器。\n\n§e附魔机制：§r\n1. 攻击命中后，若目标没有“星隙”，使其获得“星隙” 4 秒；该施加效果有 4 秒冷却。\n2. 攻击带有“星隙”的目标时：\n  - 若星隙由本武器本身施加：攻击速度提高 §a5% × 等级§r，伤害提高 §c2% × 等级§r；\n  - 若星隙由其他来源(如附魔)施加：攻击速度提高 §a0.75% × 等级§r，伤害提高 §c0.75% × 等级§r。\n3. 数值平衡限制：\n  - 若武器攻击速度高于 1.6，攻击速度加成减半；\n  - 若武器基础攻击力高于 7.0，伤害加成减半。";
            translationBuilder.add("jei.tuanzis_mod.gap_verdict.description", gapVerdictJeiDesc);

            // 地脉定桩锤 (Earth Pile Hammer) 与 贯震铭刻 (Pervading Vibration) 翻译
            translationBuilder.add(ModItems.EARTH_PILE_HAMMER, "地脉定桩锤");
            translationBuilder.add(ModStatusEffects.EARTH_PULSE_SLOW.value(), "地脉迟滞");
            translationBuilder.add(ModStatusEffects.EARTH_ECHO.value(), "地脉回响");
            translationBuilder.add(ModStatusEffects.PERVADING_VIBRATION.value(), "贯震");
            translationBuilder.add("enchantment.tuanzis_mod.pervading_vibration", "贯震铭刻");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.1", "外观: §a星纹崭新");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.2", "外观: §e桩纹微裂");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.3", "外观: §6地脉失稳");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.4", "外观: §c核心裸露");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.5", "外观: §4余震将熄");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.1", "§7锤面星纹完整，定桩声清亮。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.2", "§7边缘出现细裂，余震略闷。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.3", "§7锤芯泛暗，震荡波带杂音。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.4", "§7外壳剥落，定桩时火星四溅。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.5", "§7裂纹贯穿锤体，挥动如最后一击。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.lore.1", "§8由地脉星核残片与黑石桩基锻成。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.lore.2", "§8它不追求连砸，而要求持锤者等待大地回响，在冷却将满时一锤定桩。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.lore.3", "§8每次定桩都把余震压入岩层，让战场如鼓面震动；锤芯裸露后，余震仍会回应最后站定的人。");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");

            String earthPileHammerJeiDesc = "【地脉定桩锤】\n由地脉星核残片与黑石桩基锻成。它不追求连砸，而要求持锤者等待大地回响，在冷却将满时一锤定桩。\n\n§e属性：§r\n1. §a基础攻击力§r: 16.0 点。\n2. §a攻击速度§r: 0.8。\n\n§e专属机制：定桩重击§r\n1. §b定桩重击§r：攻击时若攻击冷却 ≥80%，本次攻击判定为“定桩重击”，造成 100% 完整攻击力，并在命中点产生半径 2.5 格震荡波，对主目标外最多 3 个敌人造成 35% 攻击力的物理伤害，并施加“地脉迟滞”（减速 20% 持续 1.5 秒，Boss 减半为 10%）。\n2. §c失衡惩罚§r：若攻击冷却 <80%，本次攻击仅造成 65% 攻击力，且自身获得 0.5 秒缓慢 I。\n3. §b地脉回响§r：定桩重击命中后，若 2 秒内未移动，获得“地脉回响”增益（下一次近战攻击的冷却恢复速度 +10%，锁存最多 5 秒）；下一次近战攻击动作开始时消耗。\n\n§e磨损度外观机制：§r\n生成时随机决定磨损度 (0.0001 ~ 1.0)，永久固定。划分为五个阶段 (星纹崭新、桩纹微裂、地脉失稳、核心裸露、余震将熄)。按住 Shift 键查看详细背景故事与磨损详情。\n\n§e修复与维护：§r\n可在铁砧中使用§b哭泣的黑石§r修复其耐久度。";
            translationBuilder.add("jei.tuanzis_mod.earth_pile_hammer.description", earthPileHammerJeiDesc);

            String pervadingVibrationJeiDesc = "【贯震铭刻】\n最大等级 V。归一化专属附魔。适用于近战武器。与其他归一化附魔互斥。\n\n§e机制：§r\n1. 攻击冷却 ≥80% 时，命中目标直接获得 5 层“贯震”并刷新持续时间 4 秒，本次攻击直接享受 5 层增伤加成。\n2. 攻击冷却 <80% 时，本次攻击先按命中前已有层数结算伤害，命中后获得 1 层“贯震”（最多 5 层）并刷新持续时间 4 秒。\n3. 每层使攻击伤害 +0.24 × 附魔等级（5 级满层提供 +6.0 点物理伤害）。\n4. 攻击速度高于 1.0 的武器，每层效果仅生效 17.5%（低攻速重型武器享有全额加成）。\n\n§e互斥规则：§r\n此附魔属于归一化附魔互斥组，与其他归一化附魔互斥。";
            translationBuilder.add("jei.tuanzis_mod.pervading_vibration.description", pervadingVibrationJeiDesc);

            // 蜂刺余响翻译
            translationBuilder.add(ModItems.BEE_STING_ECHO, "蜂刺余响");
            translationBuilder.add(ModStatusEffects.BEE_POISON.value(), "蜂毒");
            translationBuilder.add(ModStatusEffects.BEE_POISON_COOLDOWN.value(), "蜂毒冷却");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.1", "外观: §a初振之锋");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.2", "外观: §e微疲之纹");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.3", "外观: §6劳损之痕");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.4", "外观: §c衰振之音");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.5", "外观: §4残响空巢");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.1", "§7剑身薄如蝉翼，呈现半透明的琥珀金色，刃纹呈密集的六边形网格状。挥动时空中残留金色残影。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.2", "§7琥珀金色变淡为蜂蜜色，不再透明。六边形刃纹有几处断续，护手翼膜上现出数道放射状裂纹。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.3", "§7剑身呈现磨砂质感的老蜜色，整体黯淡无光。剑刃边缘有细碎锯齿状缺口，护手一侧完全穿孔。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.4", "§7剑身已呈暗褐色的古旧蜜蜡色，表面布满风化般的微孔。刃纹完全消失，取而代之的是无序分布的细密裂纹。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.5", "§7整把剑呈焦黑色，覆盖着蓝紫色氧化斑。原本的薄刃上布满贯穿孔洞，大小不一，边缘融化成泪滴状。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.1", "§8在某个被遗忘的蜂语者的传说中，这把剑由蜂后的最后一根螫针锻造而成。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.2", "§8当蜂巢覆灭、族群消亡之际，蜂后将毕生未释放的刺注入一块凡铁，于是有了这把薄刃。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.3", "§8每位持剑者在第一次握紧它时，都会感到掌心传来微弱的持续振动。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.4", "§8它在高速交击中将对手拖入无尽的刺痛节奏，直到敌人发现伤口已多到无从包扎。");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");
            translationBuilder.add("death.attack.tuanzis_mod.bee_sting_explosion", "%s 被引爆的蜂毒噬体而亡");
            translationBuilder.add("death.attack.tuanzis_mod.bee_sting_explosion.player", "%s 在与 %s 的战斗中，被满层蜂毒的爆破真实伤害终结了生命");

            String beeStingEchoDesc = "【蜂刺余响】\n由蜂后的最后一根螫针锻造而成的绝影薄刃。拥有极快的攻速与独特的叠刺爆毒被动。\n\n§e属性：§r\n1. §a攻击力§r: 7 点（比下界合金剑低 1 点）。\n2. §a攻击速度§r: 2.1（显著快于下界合金剑的 1.6）。\n3. §a限制§r: 该武器的攻击距离缩短 0.25 格，且无法触发横扫攻击。\n\n§e叠刺被动：§r\n1. 每次成功命中目标时，为其叠加一层 §6蜂毒§r 效果，持续 5 秒，最高叠加 5 层。\n2. 每层蜂毒使目标受到的下一次伤害提升 §a3%§r（对真实伤害同样有效）。如果是非蜂刺余响造成的伤害，会在触发增幅后立即消耗（清空）所有层数。\n3. 当蜂毒叠满 5 层时，会立刻引爆所有层数，造成合计 §c15%§r 该次命中最终伤害的§4额外真实伤害§r，并清空层数。\n4. 引爆后，目标进入 §e8 秒的引爆冷却§r 状态，期间无法再被叠加蜂毒。\n\n§e磨损度外观机制：§r\n此剑的磨损度在诞生的那一刻便已随机决定 (0-1)，永久不可变更，与耐久度无关。不同的磨损度对应五种不同的外观阶段 (初振之锋、微疲之纹、劳损之痕、衰振之音、残响空巢) 以及不同频率的蜂鸣声。\n\n§e修复与维护：§r\n可在铁砧中使用§b蜜脾块§r修复其耐久度。";
            translationBuilder.add("jei.tuanzis_mod.bee_sting_echo.description", beeStingEchoDesc);

            // 脉冲谐振剑翻译
            translationBuilder.add(ModItems.PULSE_RESONANCE_SWORD, "脉冲谐振剑");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.pulse_info", "§b内部电容脉冲: %s §7/ 3");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.1", "外观: §a线圈校准");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.2", "外观: §e电容微漏");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.3", "外观: §6齿轮微滞");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.4", "外观: §c绝缘破损");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.5", "外观: §4核心崩溃");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.1", "§7电容充放电完美同步，剑身无一丝杂音。崭新的黄铜齿轮高速咬合，脉冲线圈流淌着纯净璀璨的青蓝电光。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.2", "§7外壳出现细微擦痕，脉冲偶发微弱杂波。黄铜光泽微退，线圈辉光偶有微小杂色与轻微衰减。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.3", "§7传动机构产生细微卡顿，攻击时能感到轻微延迟。黄铜出现氧化暗斑，线圈能量流出现轻微断续。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.4", "§7漏电现象频发，剑身周围可闻噼啪声。绝缘层剥落破损，线圈外露，伴有紊乱的电火花溅射。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.5", "§7脉冲紊乱，线圈过热，随时可能永久停机。剑身焦黑炭化，核心线圈过载赤红发烫，濒临融毁。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.1", "§8它诞生于红石研究院废墟的最底层，由一位被遗忘的机械师用黄铜齿轮与脉冲线圈铸成。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.2", "§8剑刃并非为了切割，而是为了传导。每一次斩击都在为内部电容充能。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.3", "§8三击之后，过载的电流将化为一道致命电弧。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.4", "§8精密机械的轰鸣，是废墟深处永不熄灭的科技余火。");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");

            String pulseResonanceSwordDesc = "【脉冲谐振剑】\n诞生于红石研究院废墟最底层的机械遗刃。由被遗忘的机械师用黄铜齿轮与脉冲线圈铸成。剑刃并非为了切割，而是为了传导。\n\n§e属性：§r\n1. §a基础攻击力§r: 6 点。\n2. §a攻击速度§r: 2.5。\n3. §a基础DPS§r: 6 × 2.5 = 15.0。\n\n§e脉冲充能被动：§r\n1. 每次普通近战攻击命中目标后，剑身内部电容自动叠加 1 层“脉冲”（当攻击蓄力时间 < 80% 时，无法叠加电容脉冲）。\n2. 当脉冲达到 3 层时，下一次攻击将额外释放一次 §c脉冲电击§r，对主目标造成相当于基础攻击力 50%（即 3 点）的额外伤害，随后脉冲层数清零。\n3. 该机制使这把剑在高攻速下能高频触发额外电击，形成“普攻穿插爆发”的高频快攻节奏。\n\n§e磨损度外观机制：§r\n此剑诞生时随机决定磨损度 (0-1)，永久不可变更。不同的磨损度对应五种外观阶段（线圈校准、电容微漏、齿轮微滞、绝缘破损、核心崩溃）与动态材质渐变，击中音效也会随磨损程度产生变化。\n\n§e修复与维护：§r\n可在铁砧中使用§b紫水晶块§r修复其耐久度。";
            translationBuilder.add("jei.tuanzis_mod.pulse_resonance_sword.description", pulseResonanceSwordDesc);

            // 虚无共鸣 (Void Resonance) 翻译
            translationBuilder.add("enchantment.tuanzis_mod.void_resonance", "虚无共鸣");
            String voidResonanceJeiDesc = "【虚无共鸣】\n最大等级 V。攻击护甲为0的目标时，攻击力增加 (0.8×等级) × (攻击速度 ÷ 武器基础攻击力) 点。此效果对所有武器生效方式完全相同。此附魔与其他归一化附魔互斥。";
            translationBuilder.add("jei.tuanzis_mod.void_resonance.description", voidResonanceJeiDesc);

            // 过载协议 (Overload Protocol) 翻译
            translationBuilder.add("enchantment.tuanzis_mod.overload_protocol", "过载协议");
            String overloadProtocolJeiDesc = "【过载协议】\n最大等级 V。归一化专属附魔。可附魔于近战武器与工具。\n\n§e机制：§r\n1. 攻击时有 §b5% + 5% × 等级§r 的概率为武器叠加 1 层“脉冲”（与脉冲谐振剑脉冲机制相同，最高叠加至 3 层；当攻击蓄力时间 < 80% 时，无法叠加电容脉冲；若附魔于脉冲谐振剑，移除概率叠加脉冲判定，保持普攻固定叠加 1 层）。\n2. 当脉冲达到 3 层时，下一次近战攻击将额外造成一次 §c脉冲电击伤害§r：基础固定伤害为 §e武器基础伤害 × (10% + 5% × 等级)§r，每级额外提升 §a0.85 点§r 伤害（若附魔于脉冲谐振剑，在此基础上额外叠加其固有的 3.0 点武器被动电击伤害），随后脉冲层数清零。\n3. 该效果对所有武器/工具生效，不绑定特定武器，也不限定攻击环境。\n\n§e互斥规则：§r\n此附魔与其他归一化附魔互斥。";
            translationBuilder.add("jei.tuanzis_mod.overload_protocol.description", overloadProtocolJeiDesc);

            // 古卷附魔-汲血 (Ancient Scroll - Blood Leech) 翻译
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_blood_leech", "古卷附魔-汲血");
            String bloodLeechJeiDesc = "【古卷附魔-汲血】\n" +
                    "失落古卷中记载的禁忌血炼秘术。最高等级 IV 级。适用类型：剑、斧。\n\n" +
                    "§e核心效果：§r\n" +
                    "造成近战伤害时，根据最终造成的伤害值恢复生命值：\n" +
                    "§a恢复生命值 = 造成伤害值 × (5% + 5% × 等级)§r\n" +
                    "- §b等级 I§r：恢复造成伤害的 §a10%§r\n" +
                    "- §b等级 II§r：恢复造成伤害的 §a15%§r\n" +
                    "- §b等级 III§r：恢复造成伤害的 §a20%§r\n" +
                    "- §b等级 IV§r：恢复造成伤害的 §a25%§r\n\n" +
                    "§e获取途径与古卷规则：§r\n" +
                    "1. §b附魔台限定§r：古卷附魔仅能在附魔台中自然生成，无法通过村民交易、宝箱战利品或生物生成获得。\n" +
                    "2. §b等级门槛§r：强制需求附魔台等级 §630 级及以上§r（需摆满 15 个书架的第 3 槽位）才有可能出现。\n" +
                    "3. §b初生等级限制§r：附魔台中最高仅能获取 §e1 级§r 附魔。\n" +
                    "4. §b铁砧升级§r：后续需使用两件 1 级附魔物品或附魔书在铁砧中合并升级，逐级升至最高 IV 级。";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_blood_leech.description", bloodLeechJeiDesc);

            // 古卷附魔-切金断玉 (Ancient Scroll - Metal Cleaver) 翻译
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_metal_cutter", "古卷附魔-切金断玉");
            String metalCutterJeiDesc = "【古卷附魔-切金断玉】\n" +
                    "失落古卷中记载的锋刃破阵秘法。最高等级 IV 级。适用类型：剑、斧。\n\n" +
                    "§e核心效果：§r\n" +
                    "造成的近战伤害无视对方 §c(10 + 5 × 等级)%§r 的护甲值：\n" +
                    "- §b等级 I§r：无视对方 §c15%§r 的护甲值\n" +
                    "- §b等级 II§r：无视对方 §c20%§r 的护甲值\n" +
                    "- §b等级 III§r：无视对方 §c25%§r 的护甲值\n" +
                    "- §b等级 IV§r：无视对方 §c30%§r 的护甲值\n\n" +
                    "§e获取途径与古卷规则：§r\n" +
                    "1. §b附魔台限定§r：古卷附魔仅能在附魔台中自然生成，无法通过村民交易、宝箱战利品或生物生成获得。\n" +
                    "2. §b等级门槛§r：强制需求附魔台等级 §630 级及以上§r（需摆满 15 个书架的第 3 槽位）才有可能出现。\n" +
                    "3. §b初生等级限制§r：附魔台中最高仅能获取 §e1 级§r 附魔。\n" +
                    "4. §b铁砧升级§r：后续需使用两件 1 级附魔物品或附魔书在铁砧中合并升级，逐级升至最高 IV 级。";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_metal_cutter.description", metalCutterJeiDesc);

            // 古卷附魔-贯革 (Ancient Scroll - Hide Piercer) 翻译
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_leather_piercer", "古卷附魔-贯革");
            String leatherPiercerJeiDesc = "【古卷附魔-贯革】\n" +
                    "失落古卷中记载的穿甲射艺秘录。最高等级 IV 级。适用类型：弓、弩。\n\n" +
                    "§e核心效果：§r\n" +
                    "射击造成的伤害无视对方 §c(10 + 5 × 等级)%§r 的护甲值：\n" +
                    "- §b等级 I§r：无视对方 §c15%§r 的护甲值\n" +
                    "- §b等级 II§r：无视对方 §c20%§r 的护甲值\n" +
                    "- §b等级 III§r：无视对方 §c25%§r 的护甲值\n" +
                    "- §b等级 IV§r：无视对方 §c30%§r 的护甲值\n\n" +
                    "§e获取途径与古卷规则：§r\n" +
                    "1. §b附魔台限定§r：古卷附魔仅能在附魔台中自然生成，无法通过村民交易、宝箱战利品或生物生成获得。\n" +
                    "2. §b等级门槛§r：强制需求附魔台等级 §630 级及以上§r（需摆满 15 个书架的第 3 槽位）才有可能出现。\n" +
                    "3. §b初生等级限制§r：附魔台中最高仅能获取 §e1 级§r 附魔。\n" +
                    "4. §b铁砧升级§r：后续需使用两件 1 级附魔物品或附魔书在铁砧中合并升级，逐级升至最高 IV 级。";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_leather_piercer.description", leatherPiercerJeiDesc);

            // 天气附魔：玄冥雨刃 (Rain Blade)
            translationBuilder.add("enchantment.tuanzis_mod.rain_blade", "玄冥雨刃");
            String rainBladeJeiDesc = "【玄冥雨刃】\n" +
                    "引玄冥水泽之力的锋刃附魔。最高等级 V 级。适用类型：剑、斧。\n" +
                    "与青女霜刃、雷公霆刃、金乌炽刃互斥。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b雨意增幅§r：当使用者所在位置处于§9下雨天§r时，增加 §a(等级 × 1.15 + 1)§r 点基础伤害：\n" +
                    "   - §b等级 I§r：增加 §a+2.15§r 点基础伤害\n" +
                    "   - §b等级 II§r：增加 §a+3.30§r 点基础伤害\n" +
                    "   - §b等级 III§r：增加 §a+4.45§r 点基础伤害\n" +
                    "   - §b等级 IV§r：增加 §a+5.60§r 点基础伤害\n" +
                    "   - §b等级 V§r：增加 §a+6.75§r 点基础伤害\n" +
                    "2. §c非雨衰减§r：若所在位置§c非下雨天§r，则降低 §c(0.1625 × (6 - 等级))§r 点基础伤害：\n" +
                    "   - §b等级 I§r：降低 §c-0.8125§r 点基础伤害\n" +
                    "   - §b等级 II§r：降低 §c-0.6500§r 点基础伤害\n" +
                    "   - §b等级 III§r：降低 §c-0.4875§r 点基础伤害\n" +
                    "   - §b等级 IV§r：降低 §c-0.3250§r 点基础伤害\n" +
                    "   - §b等级 V§r：降低 §c-0.1625§r 点基础伤害\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.rain_blade.description", rainBladeJeiDesc);

            // 天气附魔：青女霜刃 (Frost Blade)
            translationBuilder.add("enchantment.tuanzis_mod.frost_blade", "青女霜刃");
            String frostBladeJeiDesc = "【青女霜刃】\n" +
                    "引青女素霜之力的锋刃附魔。最高等级 V 级。适用类型：剑、斧。\n" +
                    "与玄冥雨刃、雷公霆刃、金乌炽刃互斥。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b霜雪增幅§r：当使用者所在位置处于§b下雪天§r时，增加 §a(等级 × 1.15 + 1)§r 点基础伤害：\n" +
                    "   - §b等级 I§r：增加 §a+2.15§r 点基础伤害\n" +
                    "   - §b等级 II§r：增加 §a+3.30§r 点基础伤害\n" +
                    "   - §b等级 III§r：增加 §a+4.45§r 点基础伤害\n" +
                    "   - §b等级 IV§r：增加 §a+5.60§r 点基础伤害\n" +
                    "   - §b等级 V§r：增加 §a+6.75§r 点基础伤害\n" +
                    "2. §c非雪衰减§r：若所在位置§c非下雪天§r，则降低 §c(0.1625 × (6 - 等级))§r 点基础伤害：\n" +
                    "   - §b等级 I§r：降低 §c-0.8125§r 点基础伤害\n" +
                    "   - §b等级 II§r：降低 §c-0.6500§r 点基础伤害\n" +
                    "   - §b等级 III§r：降低 §c-0.4875§r 点基础伤害\n" +
                    "   - §b等级 IV§r：降低 §c-0.3250§r 点基础伤害\n" +
                    "   - §b等级 V§r：降低 §c-0.1625§r 点基础伤害\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.frost_blade.description", frostBladeJeiDesc);

            // 天气附魔：雷公霆刃 (Thunder Blade)
            translationBuilder.add("enchantment.tuanzis_mod.thunder_blade", "雷公霆刃");
            String thunderBladeJeiDesc = "【雷公霆刃】\n" +
                    "引雷公神霆之力的锋刃附魔。最高等级 V 级。适用类型：剑、斧。\n" +
                    "与玄冥雨刃、青女霜刃、金乌炽刃互斥。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b雷霆增幅§r：当使用者所在位置处于§e雷雨/雷雪天§r时，增加 §a(等级 × 1.45 + 1)§r 点基础伤害：\n" +
                    "   - §b等级 I§r：增加 §a+2.45§r 点基础伤害\n" +
                    "   - §b等级 II§r：增加 §a+3.90§r 点基础伤害\n" +
                    "   - §b等级 III§r：增加 §a+5.35§r 点基础伤害\n" +
                    "   - §b等级 IV§r：增加 §a+6.80§r 点基础伤害\n" +
                    "   - §b等级 V§r：增加 §a+8.25§r 点基础伤害\n" +
                    "2. §c非雷暴衰减§r：若所在位置§c非雷雨/雷雪天§r，则降低 §c(0.1825 × (6 - 等级))§r 点基础伤害：\n" +
                    "   - §b等级 I§r：降低 §c-0.9125§r 点基础伤害\n" +
                    "   - §b等级 II§r：降低 §c-0.7300§r 点基础伤害\n" +
                    "   - §b等级 III§r：降低 §c-0.5475§r 点基础伤害\n" +
                    "   - §b等级 IV§r：降低 §c-0.3650§r 点基础伤害\n" +
                    "   - §b等级 V§r：降低 §c-0.1825§r 点基础伤害\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.thunder_blade.description", thunderBladeJeiDesc);

            // 天气附魔：金乌炽刃 (Sun Blade)
            translationBuilder.add("enchantment.tuanzis_mod.sun_blade", "金乌炽刃");
            String sunBladeJeiDesc = "【金乌炽刃】\n" +
                    "引金乌烈阳之力的锋刃附魔。最高等级 V 级。适用类型：剑、斧。\n" +
                    "与玄冥雨刃、青女霜刃、雷公霆刃互斥。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b晴阳增幅§r：当使用者所在位置处于§6晴天§r时（包含沙漠等无降水群系及下界、末地），增加 §a(等级 × 1.15 + 1)§r 点基础伤害：\n" +
                    "   - §b等级 I§r：增加 §a+2.15§r 点基础伤害\n" +
                    "   - §b等级 II§r：增加 §a+3.30§r 点基础伤害\n" +
                    "   - §b等级 III§r：增加 §a+4.45§r 点基础伤害\n" +
                    "   - §b等级 IV§r：增加 §a+5.60§r 点基础伤害\n" +
                    "   - §b等级 V§r：增加 §a+6.75§r 点基础伤害\n" +
                    "2. §c非晴衰减§r：若所在位置§c非晴天§r（处于雨雪中），则降低 §c(0.1625 × (6 - 等级))§r 点基础伤害：\n" +
                    "   - §b等级 I§r：降低 §c-0.8125§r 点基础伤害\n" +
                    "   - §b等级 II§r：降低 §c-0.6500§r 点基础伤害\n" +
                    "   - §b等级 III§r：降低 §c-0.4875§r 点基础伤害\n" +
                    "   - §b等级 IV§r：降低 §c-0.3250§r 点基础伤害\n" +
                    "   - §b等级 V§r：降低 §c-0.1625§r 点基础伤害\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.sun_blade.description", sunBladeJeiDesc);

            // 昼夜附魔：羲和昼刃 (Day Blade)
            translationBuilder.add("enchantment.tuanzis_mod.day_blade", "羲和昼刃");
            String dayBladeJeiDesc = "【羲和昼刃】\n" +
                    "引羲和御日神威之力的锋刃附魔。最高等级 V 级。适用类型：剑、斧。\n" +
                    "与望舒夜刃互斥。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b日光增幅§r：当使用者所在位置处于§6白天§r时（0 ~ 12000 ticks，有昼夜循环维度），增加 §a(等级 × 0.675 + 0.2)§r 点基础伤害：\n" +
                    "   - §b等级 I§r：增加 §a+0.875§r 点基础伤害\n" +
                    "   - §b等级 II§r：增加 §a+1.550§r 点基础伤害\n" +
                    "   - §b等级 III§r：增加 §a+2.225§r 点基础伤害\n" +
                    "   - §b等级 IV§r：增加 §a+2.900§r 点基础伤害\n" +
                    "   - §b等级 V§r：增加 §a+3.575§r 点基础伤害\n" +
                    "2. §7非白天状态§r：若所在位置非白天（黑夜或无昼夜循环维度），则保持原武器面板，不获得增伤。\n\n" +
                    "§e获取途径：§r\n" +
                    "稀有度为稀有（Rare），可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.day_blade.description", dayBladeJeiDesc);

            // 昼夜附魔：望舒夜刃 (Night Blade)
            translationBuilder.add("enchantment.tuanzis_mod.night_blade", "望舒夜刃");
            String nightBladeJeiDesc = "【望舒夜刃】\n" +
                    "引望舒驭月玄妙之力的锋刃附魔。最高等级 V 级。适用类型：剑、斧。\n" +
                    "与羲和昼刃互斥。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b月影增幅§r：当使用者所在位置处于§9黑夜§r时（12000 ~ 24000 ticks，有昼夜循环维度），增加 §a(等级 × 0.675 + 0.2)§r 点基础伤害：\n" +
                    "   - §b等级 I§r：增加 §a+0.875§r 点基础伤害\n" +
                    "   - §b等级 II§r：增加 §a+1.550§r 点基础伤害\n" +
                    "   - §b等级 III§r：增加 §a+2.225§r 点基础伤害\n" +
                    "   - §b等级 IV§r：增加 §a+2.900§r 点基础伤害\n" +
                    "   - §b等级 V§r：增加 §a+3.575§r 点基础伤害\n" +
                    "2. §7非黑夜状态§r：若所在位置非黑夜（白天或无昼夜循环维度），则保持原武器面板，不获得增伤。\n\n" +
                    "§e获取途径：§r\n" +
                    "稀有度为稀有（Rare），可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.night_blade.description", nightBladeJeiDesc);

            // 游侠速装 (Ranger Reload)
            translationBuilder.add("enchantment.tuanzis_mod.ranger_reload", "游侠速装");
            String rangerReloadJeiDesc = "【游侠速装】\n" +
                    "赋予弩手如行云流水般迅捷身姿的专属射手附魔。最高等级 I 级。适用类型：弩。\n" +
                    "可与所有弩附魔（包括快速装填、多重射击、穿透等）完美兼容共存。\n\n" +
                    "§e核心机制：§r\n" +
                    "1. §b移除减速惩罚§r：彻底移除装填弩时的移动减速惩罚（使用速度倍率恢复为 100%），装填过程中可自由奔跑与疾跑，不再迟缓。\n" +
                    "2. §b疾跑加速窗口§r：装填完成后的 §a2.5 秒§r 内，玩家获得爆发性的短时间§e“速度 II”疾跑加速§r（+40% 移动速度），并在装填瞬间自动激活动态疾跑。\n" +
                    "3. §b射击保持疾跑§r：在 2.5 秒窗口期内，无论单发射击还是接续装填下一发箭矢，扣动扳机射击均§a绝不打断疾跑状态§r，保持高度机动性与拉扯作战优势。\n\n" +
                    "§e获取途径：§r\n" +
                    "稀有度为稀有（Rare），可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.ranger_reload.description", rangerReloadJeiDesc);

            // 古卷附魔-预备弹仓 (Ancient Scroll - Reserved Chamber)
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_reserved_chamber", "古卷附魔-预备弹仓");
            String reservedChamberJeiDesc = "【古卷附魔-预备弹仓】\n" +
                    "失落古卷中记载的弩手机括秘传。最高等级 IV 级。适用类型：弩。\n" +
                    "与快速装填、多重射击、游侠速装互斥。\n\n" +
                    "§e核心机制：§r\n" +
                    "1. §b多发连续射击§r：装填一次后可连续扣动扳机射击 §a(等级 + 1) 次§r（I级2发，II级3发，III级4发，IV级5发），射击期间无需重复拉弦装填。\n" +
                    "2. §b副发伤害衰减§r：第一箭保留 100% 完整伤害，第一箭之后的每一箭伤害同第一箭减少 §c(60 - 10 × 等级)%§r：\n" +
                    "   - §b等级 I§r：后续箭矢伤害减少 §c50%§r\n" +
                    "   - §b等级 II§r：后续箭矢伤害减少 §c40%§r\n" +
                    "   - §b等级 III§r：后续箭矢伤害减少 §c30%§r\n" +
                    "   - §b等级 IV§r：后续箭矢伤害减少 §c20%§r\n" +
                    "   （副发弹药由弹仓机制备齐且不可拾取回收，伤害衰减均接入 DamageCalculator 统一结算）\n" +
                    "3. §b拉弦时间延长§r：装填弹仓需要更细致的整备动作，拉弦时间额外延长 §e(1 + 0.25 × 等级) 秒§r（I级+1.25秒，IV级+2.00秒）。\n\n" +
                    "§e获取途径与古卷规则：§r\n" +
                    "1. §b附魔台限定§r：古卷附魔仅能在附魔台中自然生成，无法通过村民交易、宝箱战利品或生物生成获得。\n" +
                    "2. §b等级门槛§r：强制需求附魔台等级 §630 级及以上§r（需摆满 15 个书架的第 3 槽位）才有可能出现。\n" +
                    "3. §b初生等级限制§r：附魔台中最高仅能获取 §e1 级§r 附魔。\n" +
                    "4. §b铁砧升级§r：后续需使用两件 1 级附魔物品或附魔书在铁砧中合并升级，逐级升至最高 IV 级。";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_reserved_chamber.description", reservedChamberJeiDesc);

            // 古卷附魔-屹立不倒 (Ancient Scroll - Standing Firm)
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_standing_firm", "古卷附魔-屹立不倒");
            String standingFirmJeiDesc = "【古卷附魔-屹立不倒】\n" +
                    "失落古卷中记载的不屈御体秘法。最高等级 V 级。适用类型：胸甲。\n\n" +
                    "§e核心效果：§r\n" +
                    "当玩家受到致命伤害时，有 §a(等级 × 20%)§r 的概率进行判定（早于不死图腾与不死药水等一切免死触发之前）：\n" +
                    "- §b等级 I§r：§a20%§r 触发概率\n" +
                    "- §b等级 II§r：§a40%§r 触发概率\n" +
                    "- §b等级 III§r：§a60%§r 触发概率\n" +
                    "- §b等级 IV§r：§a80%§r 触发概率\n" +
                    "- §b等级 V§r：§a100%§r 触发概率\n\n" +
                    "§e经验判定与消耗机制：§r\n" +
                    "1. §b致死伤害值 x§r：若玩家有 10 血受到 20 血伤害，保留 1 血则承受 9 点伤害，免除额外 11 点致死伤害（即 x = 11）。\n" +
                    "2. §b消耗经验计算 E(x, y) 与保底要求§r：单次免死判定与消耗存在保底经验最小值：§6300 - 50 × 等级§r 点经验（I 级 250 点，V 级 50 点）。若玩家持有的总经验点数 > E(x, y)，则扣除 E 点经验值（不少于保底），使玩家免疫额外超额致死伤害并保留 1.0F 生命值，同时获得短暂受击无敌帧与专属音效粒子护体。\n" +
                    "3. §b保命顺位§r：若判定未通过或经验不足（未大于保底或所需经验），则保留原有伤害，后续正常结算不死图腾/不死药水。\n\n" +
                    "§e获取途径与古卷规则：§r\n" +
                    "1. §b附魔台限定§r：古卷附魔仅能在附魔台中自然生成，无法通过村民交易、宝箱战利品或生物生成获得。\n" +
                    "2. §b等级门槛§r：强制需求附魔台等级 §630 级及以上§r（需摆满 15 个书架的第 3 槽位）才有可能出现。\n" +
                    "3. §b初生等级限制§r：附魔台中最高仅能获取 §e1 级§r 附魔。\n" +
                    "4. §b铁砧升级§r：后续需使用两件 1 级附魔物品或附魔书在铁砧中合并升级，逐级升至最高 V 级。";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_standing_firm.description", standingFirmJeiDesc);
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.advanced_header", "§d【古卷附魔-屹立不倒】§r");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.block_chance", "§7- 免死判定概率: §a%s%%");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.block_damage", "§7- 当前经验可抵挡致死伤害: §e+%s 点");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.insufficient_xp", "§7- 当前经验可抵挡致死伤害: §c0.0 点 (经验不足)");

            // 古卷附魔-经验老辣 (Ancient Scroll - Seasoned)
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_seasoned", "古卷附魔-经验老辣");
            String seasonedJeiDesc = "【古卷附魔-经验老辣】\n" +
                    "失落古卷中记载的汲灵炼魄秘法。最高等级 IV 级。适用类型：头盔（仅能附魔在头盔上）。\n\n" +
                    "§e核心效果：§r\n" +
                    "当玩家汲取经验球时，大幅提升实际获得的经验数量：\n" +
                    "§7提升比例公式：§a5% × 等级 + max(0, 等级 - 3) × 5%§r\n" +
                    "- §b等级 I§r：提升 §a+5.0%§r 经验获得\n" +
                    "- §b等级 II§r：提升 §a+10.0%§r 经验获得\n" +
                    "- §b等级 III§r：提升 §a+15.0%§r 经验获得\n" +
                    "- §b等级 IV§r：提升 §a+25.0%§r 经验获得\n\n" +
                    "§e经验结算机制：§r\n" +
                    "1. §b实际获得经验公式§r：基础经验值 × (1 + 5% × 等级 + max(0, 等级 - 3) × 5%)。\n" +
                    "   例如：汲取基础经验值为 5 的经验球，IV 级时实际理论获得经验为 5 × (1 + 25%) = 6.25 点。\n" +
                    "2. §b概率进位期望守恒§r：若计算产生的额外增量包含小数，采用期望守恒随机进位算法，确保小额经验球（如 1 点经验）长期收益无损。\n" +
                    "3. §b全面受惠§r：增幅的经验同样完全支持装备经验修补（Mending）与直接经验吸收。\n\n" +
                    "§e获取途径与古卷规则：§r\n" +
                    "1. §b附魔台限定§r：古卷附魔仅能在附魔台中自然生成，无法通过村民交易、宝箱战利品或生物生成获得。\n" +
                    "2. §b等级门槛§r：强制需求附魔台等级 §630 级及以上§r（需摆满 15 个书架的第 3 槽位）才有可能出现。\n" +
                    "3. §b初生等级限制§r：附魔台中最高仅能获取 §e1 级§r 附魔。\n" +
                    "4. §b铁砧升级§r：后续需使用两件 1 级附魔物品或附魔书在铁砧中合并升级，逐级升至最高 IV 级。";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_seasoned.description", seasonedJeiDesc);
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_seasoned.advanced_header", "§d【古卷附魔-经验老辣】§r");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_seasoned.boost", "§7- 汲取经验数量提升: §a+%s%%");

            // 幽匿裂片（Scully Shard）与 共振脉冲（Resonance Pulse）翻译
            translationBuilder.add(ModItems.SCULLY_SHARD, "幽匿裂片");
            translationBuilder.add(ModStatusEffects.RESONANCE.value(), "共鸣");
            translationBuilder.add("enchantment.tuanzis_mod.resonance_pulse", "共振脉冲");
            translationBuilder.add("item.tuanzis_mod.scully_shard.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.scully_shard.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.1", "外观: §a深空回响");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.2", "外观: §e微纹共鸣");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.3", "外观: §6脉动裂痕");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.4", "外观: §c衰变尖啸");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.5", "外观: §4静默残片");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.1", "§7剑身如深空水晶般透彻，内部可见缓慢流动的幽蓝色星云状光雾。剑格回响碎片晶莹饱满，散发柔和的蓝白色脉冲光晕。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.2", "§7透明剑身开始出现细微的银色冰裂纹，光泽略微变暗，星云光雾的流速加快且略显紊乱。剑格碎片边缘出现细小的暗色蚀点，光晕转为不稳定的间歇式闪烁。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.3", "§7剑身内部裂纹交织成网状，幽蓝光雾已混入暗紫色紊流，仿佛被困的能量在挣扎。剑格碎片表面布满深浅不一的蚀痕，脉冲光晕变得暗淡且失去规律，偶尔会出现短暂的暗灭。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.4", "§7剑身浑浊发黑，只有少数裂纹间隙仍透出垂死挣扎的微弱蓝光，大部分区域呈现幽匿块原生的暗绿色。剑格碎片边缘崩缺，蚀痕扩散如霉斑。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.5", "§7剑身几乎完全被暗色裂隙覆盖，仅剩极细如发丝的光线证明幽能尚未彻底消散。剑格碎片色泽浑浊且严重缺损，光晕已彻底消失。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.1", "§8由深暗之域深处的幽匿核心碎片与凝聚的回响结晶炼制。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.2", "§8它能捕捉并放大空气中细微的声波振动，与目标的灵魂产生不可磨灭的共鸣。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.3", "§8当共鸣被打破时，积压的音波脉冲将如超声轰击般，在虚空中撕碎一切敌人的防御。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.4", "§8然而，幽能的反噬也在无情地侵蚀着剑身，直至万籁俱寂，空留残片。");
            translationBuilder.add("item.tuanzis_mod.scully_shard.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");

            String scullyShardJeiDesc = "【幽匿裂片】\n来自深暗之域的幽能魔刃，拥有专属的音波共鸣被动与独特的磨损特性。\n\n" +
                    "§e属性：§r\n" +
                    "1. §a攻击力§r: 10 点。\n" +
                    "2. §a攻击速度§r: 1.25。\n\n" +
                    "§e固有机制——“幽匿共鸣”：§r\n" +
                    "1. 每次命中目标时，对其施加持续 2.5 秒的 §b“共鸣”§r 状态（不叠加层数，可刷新持续时间）。\n" +
                    "2. 若命中的目标已带“共鸣”，则消耗并移除共鸣，对其额外造成 §c2 点音波魔法伤害§r（无视护甲，触发时可与共振脉冲附魔产生强力联动）。\n\n" +
                    "§e磨损度外观机制：§r\n" +
                    "1. 本剑在诞生时会随机生成磨损度 (0-1)，永久不可变更。不同的磨损度对应五种外观阶段，并在击中时播放不同音效。";
            translationBuilder.add("jei.tuanzis_mod.scully_shard.description", scullyShardJeiDesc);

            String resonancePulseJeiDesc = "【共振脉冲附魔】\n仅可附魔于剑类武器的音波附魔，能够与幽匿裂片的共鸣被动完美联动。\n\n" +
                    "§e附魔效果：§r\n" +
                    "1. §b共鸣施加§r：每次命中时，有 §a10% * 等级§r 的概率对目标施加持续 2.5 秒的 §b“共鸣”§r 状态。\n" +
                    "2. §b脉冲爆发§r：当攻击命中已带有“共鸣”的目标时，立即消耗共鸣并产生一次共振脉冲，对目标及周围 §a2格§r 内所有敌人造成 §c0.2 + 0.4 * 等级§r 点音波魔法伤害（无视护甲，无冷却，可多次连环触发）。";
            translationBuilder.add("jei.tuanzis_mod.resonance_pulse.description", resonancePulseJeiDesc);

            String tideCleaverJeiDesc = "【潮汐切割者】\n一把凝结了海洋能量的奇特武器，具有独特的“潮汐节拍”被动与磨损机制。\n\n§e潮汐节拍：§r\n1. §b合拍窗口§r：攻击冷却在 §a80% 至 100%§r，或完全充满后的 §e0.2 秒 (4 ticks)§r 内。在此期间攻击为“合拍攻击”，获得 1 层潮汐充能（最高 5 层），每层提供 §a+2% 近战伤害§r。\n2. §b失拍攻击§r：在冷却低于 §c80%§r 时攻击，伤害降低 §c15%§r 并失去 1 层充能。\n3. §b正常攻击§r：冷却满超过 0.2 秒后攻击，伤害无修正，层数不变。\n\n§e被动效果：§r\n1. §b潮汐侵蚀§r：当持有的充能层数 §a>= 2 层§r 时，每次近战攻击会使目标获得 2 秒“潮汐侵蚀”效果，每秒造成 §c1 点魔法伤害§r。\n2. §b潮涌爆发§r：充能达到 5 层时，下一次合拍攻击额外造成 §c3点无视护甲魔法伤害§r，随后充能重置为 1。该爆发有 §e7 秒内置冷却§r。\n\n§e修复与维护：§r\n可在铁砧中使用§b海洋之心§r修复其耐久度。";
            translationBuilder.add(ModItems.TIDE_CLEAVER, "潮汐切割者");
            translationBuilder.add(ModStatusEffects.TIDE_EROSION.value(), "潮汐侵蚀");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.wear", "磨损值: %s");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.unidentified", "§7[未鉴定磨损度]");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.1", "外观: §a永澜之锋");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.2", "外观: §e浅湾余波");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.3", "外观: §6暗礁潜流");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.4", "外观: §c退潮裂礁");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.5", "外观: §4枯潮死心");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.1", "§7剑身呈现完美的深海钴蓝至浅海碧色渐变，虹彩珍珠光泽流转不息。剑格内海洋之心饱满剔透，液态能量缓缓涨落，边缘清晰。剑刃无任何划痕，在阳光下可见波浪纹理的反光。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.2", "§7剑刃边缘出现极细微的磨损痕迹，渐变色彩稍微变得柔和，虹彩减弱。海洋之心依旧充盈，但液态能量涨落时偶尔出现微小的暗色波痕，如浅湾底部的沙纹。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.3", "§7剑身出现数道可见划痕，刃部有轻微卷口，整体色调偏向灰蓝，仿佛被海底暗流侵蚀。海洋之心内部出现絮状浑浊物，能量流动不再顺畅，偶尔停滞。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.4", "§7剑身裂纹扩大，几处刃口崩缺，渐变涂层大面积剥落，露出暗沉的金属底色。海洋之心表面出现明显裂痕，液态能量持续向外泄漏为微弱光点。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.5", "§7剑身多处结构性断裂，仅靠残余的魔法能量勉强维系在一起，断裂处透出微弱的蓝光。海洋之心彻底暗淡，几乎停止旋转，内部只剩下最后一点微弱的荧光。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.1", "§8凝聚了满月下深海的潮汐之力与深渊的心脏。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.2", "§8每一次剑刃的划过都如同潮汐的涨落，跟随不可名状的节律而动。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.3", "§8在完美的节拍中攻击，涌动的浪潮将撕裂敌人的防线。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.4", "§8但若节奏混乱，失控的洋流亦会反噬武器本身，致其磨损破败。");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.shift_hint", "§7[按住 Shift 展示详细故事与磨损详情]");
            translationBuilder.add("jei.tuanzis_mod.tide_cleaver.description", tideCleaverJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.abyssal_rhythm", "深渊律动");
            String abyssalRhythmDesc = "【深渊律动附魔】\n" +
                    "一种可附魔于剑类武器的通用战斗型附魔。可以通过与潮汐力量产生共鸣造成额外的魔法伤害！\n\n" +
                    "§e附魔效果：§r\n" +
                    "1. §b深渊震击§r：每次用剑攻击命中目标时，必定触发一次深渊律动，对主目标造成额外魔法伤害。无内置冷却。\n" +
                    "2. §b伤害计算§r：\n" +
                    "   额外伤害 = 基础伤害 + 潮汐共鸣加成\n" +
                    "   §a基础伤害§r：根据等级而定 (I级0.1, II级0.2, III级0.25, IV级0.3)\n" +
                    "   §a潮汐共鸣加成§r：仅在持有潮汐充能层数（来自潮汐切割者）时生效，加成 = 0.05 × 附魔等级 × 当前层数。\n" +
                    "   在 5 层充能下，IV 级附魔的共鸣加成可额外提供 1.0 点伤害！\n\n" +
                    "§e获取方式：§r\n" +
                    "最高等级 IV 级。通用剑附魔，可与其它增伤附魔兼容。";
            translationBuilder.add("jei.tuanzis_mod.abyssal_rhythm.description", abyssalRhythmDesc);

            // 潮汐织靴翻译
            translationBuilder.add(ModItems.TIDAL_WEAVE_BOOTS, "潮汐织靴");
            translationBuilder.add("item.tuanzis_mod.tidal_weave_boots.tooltip", "由海晶砂与幻翼膜编织，流淌着海洋之心的脉动光晕。");
            translationBuilder.add("jei.tuanzis_mod.tidal_weave_boots.description", "【潮汐织靴】\n一双由海晶砂与幻翼膜编织的轻盈长靴，靴面流淌着海洋之心的脉动光晕。\n\n§e功能与效果：\n1. §b凌波微步：装备在靴子栏时，能如踩在陆地上一般在水面上自由行走、疾跑和跳跃。\n2. §b潜水切换：在水面行走时，按住潜行键（Shift）可主动沉入水中进行游泳.放开并游回水面后，会自动重新恢复在水面行走的能力。\n3. §b摔落免伤：从高空落下触及水面时，免受所有摔落伤害。");

            // 不死药水翻译
            translationBuilder.add("jei.tuanzis_mod.undying_potion.update_103", "【不死药水】\n赋予“不死”状态效果的药水，拥有普通与延长版变体。\n\n§e1.0.8-beta3 优化：§r\n普通饮用型、喷溅型与滞留型不死药水（含延长版）的最大堆叠上限已提升至 §a16§r。\n\n§e1.0.3 更新说明：§r\n现在“不死”状态效果仅对 §b玩家§r 以及 §b被玩家驯服的生物§r（如驯服后的狼、猫等）生效。对其它野生生物或敌对生物不再起作用，防止意外“保护”了敌人。");

            // 物品标签翻译
            translationBuilder.add("tag.item.tuanzis_mod.repairs_tidal_weave_boots", "潮汐织靴修补材料");
            translationBuilder.add(ModItems.WORLD_SCULPTORS_PEN, "塑世之笔");
            translationBuilder.add("tooltip.tuanzis_mod.world_sculptors_pen.mode", "当前填充模式: %s");
            translationBuilder.add("tuanzis_mod.mode.full_replace", "完全替换");
            translationBuilder.add("tuanzis_mod.mode.air_only", "填充空气");
            translationBuilder.add("tuanzis_mod.mode.semi_replace", "半替换");
            translationBuilder.add("tuanzis_mod.mode.replace_air_only", "仅替换空气");
            translationBuilder.add("message.tuanzis_mod.world_sculptors_pen.mode_toggled", "§6塑世之笔切换为: %s 模式");
            translationBuilder.add("jei.tuanzis_mod.world_sculptors_pen.description", "【塑世之笔】\n一支由下界合金笔尖与紫水晶笔杆制成的奢华书写工具，笔身缠绕着幽匿脉络般的墨线。\n\n§e功能机制：\n1. §b批量填充：手持本笔并右键点击方块表面记录起点。在 64 格最大直线距离及 2048 个方块体积范围内，右键点击另一位置，即可瞬间在长方体区域填充选定方块。\n2. §b选定填充方块：按住 Shift + 右键点击任意方块，即可将其设为填充类型（优先更换方块而非撤销），且自动记录方块的 face/facing 朝向，若为楼梯或半砖还会记录其 type、half、shape 状态。选中的方块将显示在笔贴图的右下角。\n3. §b智能消耗：填充方块直接从主背包以及主背包中的潜影盒、黄金口袋中扣除。若填充双半砖 (type=double) 则每个方块按 2 个半砖精确扣除。若方块数量不足或笔耐久不够，操作将取消并提示。在创造模式下跳过物品与耐久检查且不消耗任何方块与耐久。\n4. §b防刷撤销：在填充后 60 秒内，面对空气潜行 (Shift) + 右键可撤销本次填充。仅还原并退回区域内“当前依然匹配的方块”，返还对应的方块（双半砖精准返还 2 个）及扣除的笔耐久（创造模式填充不返还），防范刷取漏洞！\n5. §b耐久与维护：拥有 8192 点高耐久。不支持附魔。可在铁砧中以单个虚空墨锭为材料修复其 1000 点耐久。");
            translationBuilder.add(ModItems.VOID_INK_INGOT, "虚空墨锭");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.desc_line1", "一方由龙息凝华与回响粉末压制的深紫色墨锭，");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.desc_line2", "表面流淌着末影虚空般的涡纹，边缘泛着下界合金粉末的暗金微光。");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.desc_line3", "持之凑近塑世之笔，笔身会微微震颤，仿佛墨锭在呼唤它的笔锋。");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.incompatible", "墨不相容");
            translationBuilder.add("jei.tuanzis_mod.void_ink_ingot.description", "【虚空墨锭】\n一方由龙息凝华与回响粉末压制的深紫色墨锭，表面流淌着末影虚空般的涡纹，边缘泛着下界合金粉末的暗金微光。\n\n§e墨笔一体：§r\n虚空墨锭仅匹配塑世之笔的紫水晶笔尖与回响墨囊系统，对其他工具、武器、护甲均无修复效果。放入非塑世之笔的物品时，铁砧会显示“墨不相容”的暗红提示并阻止拿取。");

            // 彩色方块与油漆桶翻译
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_BLOCK, "彩色方块");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_SLAB, "彩色半砖");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_STAIRS, "彩色楼梯");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_BLOCK.asItem(), "彩色方块");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_SLAB.asItem(), "彩色半砖");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_STAIRS.asItem(), "彩色楼梯");
            translationBuilder.add(me.tuanzi.init.ModItems.PAINT_BUCKET, "油漆桶");

            // GUI 界面与操作提示翻译
            translationBuilder.add("gui.tuanzis_mod.paint_bucket.title", "油漆桶调色盘");
            translationBuilder.add("gui.tuanzis_mod.paint_bucket.confirm", "确认");
            translationBuilder.add("gui.tuanzis_mod.paint_bucket.cancel", "取消");
            translationBuilder.add("message.tuanzis_mod.paint_bucket.color_picked", "§a油漆桶已吸取颜色: §e%s");

            // JEI 信息页说明中文
            translationBuilder.add("jei.tuanzis_mod.color_block.description", "【彩色方块/半砖/楼梯】\n一类可由油漆桶染成各种自定义颜色的装饰性建材，表面纯净无任何边框杂质。\n\n§e核心机制：\n1. §b方块染色：把需要染色的彩色方块、半砖或楼梯与装有颜料的油漆桶一起放入合成栏即可完成染色。每染一个消耗 1 点油漆桶耐久。\n2. §b半砖叠加：允许将不同颜色的彩色半砖叠加放置为双半砖。其上下两个半砖将各自保留并独立渲染其原本染上的颜色，挖掘时亦会自动拆分掉落原本各自颜色的半砖物品。\n3. §b地图显示：彩色方块、楼梯和单半砖会在地图上直接显示其对应染色颜色。在叠加双半砖状态下，地图上会智能呈现§6顶部半砖§r的颜色。\n4. §b合成继承：使用带颜色的彩色方块来合成彩色楼梯（产出4个）或彩色半砖（产出6个）时，合成出来的楼梯或半砖将自动继承并融合（计算平均色）所有输入原料的颜色。");
            translationBuilder.add("jei.tuanzis_mod.paint_bucket.description", "【油漆桶】\n用于为彩色方块进行染色的实用工具。最大耐久度为 256 次。\n\n§e功能操作：\n1. §b打开调色盘：右键使用油漆桶，可打开客户端独占 of RGB 调色盘界面。拖动三个红/绿/蓝滑块可精确调节（0-255）颜料颜色，并有大方块实时预览。\n2. §b原版预设：提供 16 种原版染料色彩的快捷预设按钮，点击可一键快速换色。\n3. §b快速吸色：按住 Shift + 右键点击任意彩色方块（彩色方块、彩色半砖、彩色楼梯），可直接快速吸取该方块的当前颜色，并在操作栏实时显示色彩代码。\n4. §b确认与取消：点击“取消”或按 ESC 关闭可回退到打开界面前的初始颜色；点击“确认”将保存当前设置并播放染色音效。\n5. §b染色消耗：在合成栏内为彩色方块进行染色时，每次合成扣减 1 点油漆桶耐久并将其留在格内，当耐久降至 0 时会销毁消失。");

            // 16 色电梯中文翻译
            java.util.Map<net.minecraft.world.item.DyeColor, String> zhColorNames = java.util.Map.ofEntries(
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.WHITE, "白色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.ORANGE, "橙色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.MAGENTA, "品红色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.LIGHT_BLUE, "淡蓝色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.YELLOW, "黄色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.LIME, "黄绿色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.PINK, "粉红色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.GRAY, "灰色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.LIGHT_GRAY, "淡灰色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.CYAN, "青色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.PURPLE, "紫色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.BLUE, "蓝色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.BROWN, "棕色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.GREEN, "绿色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.RED, "红色"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.BLACK, "黑色")
            );
            for (var entry : me.tuanzi.init.ModBlocks.ELEVATORS_BY_COLOR.entrySet()) {
                String zhName = zhColorNames.get(entry.getKey()) + "电梯";
                translationBuilder.add(entry.getValue(), zhName);
                translationBuilder.add(entry.getValue().asItem(), zhName);
            }
            translationBuilder.add("message.tuanzis_mod.elevator.invalid_disguise", "该方块无法用作电梯伪装");
            translationBuilder.add("jei.tuanzis_mod.elevator.description", "【电梯（16色）】\n由 8 个铁块围绕 1 个末影珍珠合成的垂直传送装置，支持与原版羊毛一致的 16 种染料染色。\n\n§e核心机制：\n1. §b垂直传送：踩在电梯上时，按【跳跃键】向上传送至同一竖直列上最近的同色电梯；按【潜行键】向下传送至同一竖直列下最近的同色电梯。\n2. §b同色独立：仅在颜色相同的电梯之间互相传送，不同颜色互不干扰。\n3. §b冷却与安全：每次传送具有 1 秒（20 ticks）冷却，防止连续误触；会自动检查目标电梯上方 2 格空间，若被方块阻挡则自动跳过并继续寻找下一台同色电梯。\n4. §b外观伪装：手持任意方块对电梯【蹲下 + 右键】，可令电梯伪装成手持方块放置下去时的外观与朝向（不消耗手持方块）；【空手蹲下 + 右键】可清除伪装恢复原貌。\n5. §b挖掘属性：硬度为 4，需使用镐子挖掘并掉落自身。");

            // 彩色变化头颅中文翻译
            translationBuilder.add(ModItems.CHROMATIC_SKULL, "彩色变化头颅");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.title", "彩色变化头颅");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.instruction", "请输入正版玩家名称：");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.confirm", "确认");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.claim", "获取该头颅");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.preview_title", "头颅预览");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.unconfirmed", "待确认");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.cancel", "取消");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.hint", "玩家名称 (3-16字符)");
            translationBuilder.add("jei.tuanzis_mod.chromatic_skull.description", "【彩色变化头颅】\n一颗散发着斑斓色彩的神秘头颅，蕴含着连接跨界维度的灵魂印记。\n\n§e功能与用法：\n1. §b右键交互：手持彩色变化头颅右键点击，将呼出玩家名称输入面板。\n2. §b预览与确认：在输入框中输入任意正版 Minecraft 玩家名称并点击【确认】，右侧面板将加载并展示该正版头颅的皮肤预览，且按钮切换为【获取该头颅】。\n3. §b头颅获取：再次点击【获取该头颅】后，将消耗手中 1 个彩色变化头颅并获得对应玩家的正版皮肤头颅。\n4. §b取消退出：点击【取消】或按 Esc 键关闭面板，无事发生且不消耗头颅。\n5. §b获取方式：玩家被闪电苦力怕炸死时必定掉落。");

            // 智慧法典中文翻译
            translationBuilder.add(ModItems.CODEX_OF_ENCHANTING, "智慧法典");
            translationBuilder.add("item.tuanzis_mod.codex_of_enchanting.tooltip.line1", "放在副手使用");
            translationBuilder.add("item.tuanzis_mod.codex_of_enchanting.tooltip.line2", "打开附魔台时，新增刷新附魔按钮。");
            translationBuilder.add("item.tuanzis_mod.codex_of_enchanting.tooltip.line3", "点击后消耗 1 级经验与 1 个青金石即可重置附魔选项。");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.ready", "刷新附魔（消耗 1 级经验与 1 个青金石）");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.ready_creative", "刷新附魔（创造模式免消耗）");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.no_item", "请先放入可附魔的物品");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.no_exp", "经验不足（需要 1 级经验）");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.no_lapis", "缺少青金石（青金石槽需要 1 个青金石）");
            translationBuilder.add("jei.tuanzis_mod.codex_of_enchanting.description", "【智慧法典】\n一本蕴含古老奥术符文与附魔权柄的深蓝魔法典籍，由下界之星、龙息与青金石精炼铸成。\n\n§e核心功能：\n1. §b副手生效：将智慧法典放置在副手栏时，打开附魔台界面将在青金石槽正下方额外显示一个“刷新附魔”按钮（绿金循环箭头图标）。\n2. §b附魔刷新：在附魔台中放入待附魔物品后，点击刷新按钮在生存模式下消耗 §a1 级经验值§r 与 §91 个青金石§r（创造模式免消耗），即可随机生成全新的玩家附魔种子并当场刷新三个附魔选项与提示。\n3. §b状态校验：若槽位内无物品、物品不可附魔、经验不足 1 级或青金石槽无青金石时，按钮将自动处于禁用保护状态并提供对应悬浮提示，防止误触或消耗失败。");

            // 玻璃展示框中文翻译
            translationBuilder.add(ModItems.GLASS_ITEM_FRAME, "玻璃展示框");
            translationBuilder.add("entity.tuanzis_mod.glass_item_frame", "玻璃展示框");
            translationBuilder.add("jei.tuanzis_mod.glass_item_frame.description", "【玻璃展示框】\n融合了纯净透明玻璃特性的特殊物品展示框。\n\n§e核心特性：\n1. §b隐形展示：当展示框内放置有物品时，展示框边框自动变为完全透明并隐形，仅展示内部物品，呈现悬浮展示效果。\n2. §b空置显形：当展示框内未放置任何物品时，展示框恢复可见状态，便于玩家定位与放置物品。\n3. §b原版一致：具备原版物品展示框的所有特性，包括物品旋转、红石比较器信号输出、多向附着（墙面、地面、天花板）等。\n4. §b合成配方：4个物品展示框 + 1个玻璃 无序合成 4个玻璃展示框。");

            // 弩支持力量附魔 JEI 介绍
            translationBuilder.add("jei.tuanzis_mod.power_crossbow.description", "【弩 - 力量附魔机制】\n本模组扩展了原版附魔机制，使得弩现在也可以在生存模式下附魔【力量】（Power）附魔！\n\n§e核心机制：\n1. §b附魔方式：弩可以在附魔台中刷出力量 I~V 附魔，亦可在铁砧中使用力量附魔书进行附魔与合并。\n2. §b伤害结算：弩射出箭矢命中实体时，力量附魔的增伤效果为原版弓上力量附魔的一半。\n   - §7原版弓力量增伤公式：0.5 + 0.5 * 等级 点基础箭矢伤害（力量 I: +1.0，力量 V: +3.0）\n   - §6弩力量减半增伤公式：0.25 + 0.25 * 等级 点基础箭矢伤害\n   - 力量 I: +0.5 基础伤害\n   - 力量 II: +0.75 基础伤害\n   - 力量 III: +1.0 基础伤害\n   - 力量 IV: +1.25 基础伤害\n   - 力量 V: +1.5 基础伤害\n3. §b近战限制：力量附魔的增伤效果仅在发射箭矢命中时生效，直接手持弩进行近战攻击不会触发加成。");

            // 野太刀与缠皮长握柄中文翻译
            translationBuilder.add(ModItems.REINFORCED_LONG_HILT, "缠皮长握柄");
            translationBuilder.add(ModItems.WOODEN_NODACHI, "木野太刀");
            translationBuilder.add(ModItems.STONE_NODACHI, "石野太刀");
            translationBuilder.add(ModItems.IRON_NODACHI, "铁野太刀");
            translationBuilder.add(ModItems.GOLDEN_NODACHI, "金野太刀");
            translationBuilder.add(ModItems.DIAMOND_NODACHI, "钻石野太刀");
            translationBuilder.add(ModItems.NETHERITE_NODACHI, "下界合金野太刀");
            translationBuilder.add("entity.tuanzis_mod.crescent_aura", "顺劈气刃");

            // 野太刀悬浮提示 (Tooltip)
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.title", "【势·节奏连击】");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.rhythm_window", "✦ 节奏窗口：冷却满后指针扫入高亮区出刀累积势（攻速/伤害递增，满势斩出顺劈气刃）");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.sweet_spot", "✦ 刃尖甜点(>=2.2格)：造成 1.15 倍伤害并累积势（中段1.5~2.2格造成100%伤害）");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.root_penalty", "✦ 刀根贴脸(0~1.5格)：造成 85% 伤害(衰减15%)，无法累积势且击退大幅降低");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.sweep_evolution", "✦ 横扫形态：0~1层仅击退，2层150°顺劈伤害，3层顺劈气刃");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.penalty_info", "✦ 惩罚机制：挥空/超时(5s)立即清零全部势并陷入 0.5s 攻击脱力");

            // 野太刀与配件 JEI 说明
            translationBuilder.add("jei.tuanzis_mod.reinforced_long_hilt.description", "【缠皮长握柄】\n普通的木棍无法承受挥砍重长刀身产生的扭矩，必须合成专用握柄。\n\n§e合成配方：\n工作台中列式摆放：\n顶部：铁粒\n中部：烈焰棒\n底部：皮革");
            translationBuilder.add("jei.tuanzis_mod.nodachi.description", "【野太刀】\n超长攻击距离的大型双手武器，具备独特的“势·节奏连击”与“刀锋甜点区”机制。\n\n§e基础属性：\n- 基础攻击距离：3.6 格（相比常规武器 +0.6 格）。\n- 基础攻击速度：1.3。\n\n§e核心机制（势·节奏连击）：\n1. §b弧形节拍器与 QTE 节奏窗口§r：手持野太刀时准星下方显示左右匀速摆动的弧形节拍指针。指针摆动速度恒定（扫过高亮区不会加速），每摆动一圈速度会随机微调变更，且高亮节奏窗口随机占比总轨道的 20%~30%。当武器攻击冷却达到 100% 后指针扫过随机出现的高亮窗口时出刀，即可无缝衔接下一层：\n   - §a连击 1 层§r：攻速提升至 1.5，伤害 +1\n   - §e连击 2 层§r：攻速提升至 1.7，伤害 +2\n   - §6满层 (3层)§r：攻速提升至 1.9，挥出向正前方推进的【顺劈气刃】（内置 5 秒独立冷却，斩出时不脱力）。\n2. §b惩罚机制§r：挥空或超过 5 秒未造成伤害时，触发持续 0.5 秒的脱力软僵直（无法攻击），且“势”立即全部移除归零。\n\n§e刀锋甜点区 (Sweet Spot)：\n1. §a刃尖命中 (>= 2.2 格)§r：造成 1.15 倍伤害，成功累积“势”层数。\n2. §e中段命中 (1.5 ~ 2.2 格)§r：造成 100% 完整伤害，保持“势”层数。\n3. §c刀根贴脸 (0 ~ 1.5 格)§r：造成 85% 伤害（衰减 15%），无法积累“势”，且攻击击退大幅降低。\n\n§e横扫判定与形态变化：\n1. §70 ~ 1 层“势”§r：横扫范围为前方 120° 扇形、半径 2.8 格，仅击退杂兵，无横扫伤害。\n2. §e2 层“势”§r：横扫范围扩大至 150° 扇形、半径 3.4 格，对扇区内所有副目标造成 1 点顺劈伤害与击退。\n3. §63 层满势（顺劈气刃）§r：内置 5 秒冷却。普通挥砍斩出向正前方推进的气刃（速度 20 格/秒，贯穿 4 格，宽 2.5 格），造成武器 20% 纯物理伤害，并斩断沿途的蜘蛛网、竹子与草叶。\n\n§e合成与升级：\n1. 工作台 3x3 矩阵对角线贯穿合成基础 5 阶（左下为缠皮长握柄，中斜线及右上为对应矿物材料）。\n2. 下界合金版本使用锻造台将钻石野太刀升级。");

            // 野太刀专属附魔：回流 (Flow State) 与 绝式 (Finality)
            translationBuilder.add("enchantment.tuanzis_mod.flow_state", "回流");
            String flowStateJeiDesc = "【回流】\n" +
                    "野太刀专属附魔。最高等级 IV 级。稀有度：稀有 (Rare)。\n" +
                    "适用类型：野太刀。\n\n" +
                    "§e附魔效果：§r\n" +
                    "1. §b扩大完美节奏判定窗口§r：将准星弧形节拍器的完美节奏 QTE 窗口判定范围扩大 §a5% × 等级§r（I级 +5%，IV级 +20%）。\n" +
                    "2. §b延长攻击间隔时长§r：额外延长“势”判定超时的攻击间隔时长 §a0.5秒 × 等级§r（I级 +0.5秒，IV级 +2.0秒，总超时时间由 5.0秒 提升至 7.0秒）。\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.flow_state.description", flowStateJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.finality", "绝式");
            String finalityJeiDesc = "【绝式】\n" +
                    "野太刀专属宝藏型附魔。最高等级 I 级。稀有度：极度稀有 (Very Rare)。\n" +
                    "适用类型：野太刀。为宝藏型附魔（无法在附魔台中直接附出）。\n\n" +
                    "§e核心机制：§r\n" +
                    "1. §b蓄力释放 360° 全方位大回旋斩§r：当“势”达到满层（3 层）时，长按右键蓄力 §a0.8 秒§r 后松开，消耗全部“势”释放 360° 全方位大回旋斩。\n" +
                    "2. §b毁灭打击§r：对周围 §e4 格§r 内所有敌对目标造成等同于武器基础攻击力 §c180%§r 的毁灭打击（严格通过 DamageCalculator 计算）。\n" +
                    "3. §b强行击退§r：将周围 4 格内所有命中的敌对目标强行击退 §63 格§r 距离。\n" +
                    "4. §b脱力软僵直§r：释放大回旋斩后自身陷入持续 §c1.0 秒§r 的脱力软僵直状态（无法攻击）。\n\n" +
                    "§e获取途径：§r\n" +
                    "宝藏型附魔，仅可通过各类遗迹与地牢战利品宝箱、钓鱼或特定村民交易等途径获取附魔书。";
            translationBuilder.add("jei.tuanzis_mod.finality.description", finalityJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.double_jump", "二段跳");
            String doubleJumpJeiDesc = "【二段跳】\n" +
                    "靴子专属附魔。最高等级 I 级。稀有度：极度罕见 (Very Rare)。\n" +
                    "适用类型：靴子。无法在生存模式中通过常规途径获取（无法在附魔台、战利品宝箱、钓鱼或村民交易中获得，仅创造模式可获取）。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b空中二段跳跃§r：装备附有二段跳的靴子后，在空中再次按下跳跃键可进行一次额外的腾空起跳。\n" +
                    "2. §b药水与属性完美继承§r：跳跃高度与玩家地面正常起跳完全一致，完美享受跳跃提升 (Jump Boost) 药水效果与跳跃属性加成。\n" +
                    "3. §b空中摔落重置§r：二段跳成功释放时，将重置当前下落距离。落地后重新充能二段跳次数。";
            translationBuilder.add("jei.tuanzis_mod.double_jump.description", doubleJumpJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.extension", "延展");
            String extensionJeiDesc = "【延展】\n" +
                    "胸甲专属附魔。最高等级 V 级。稀有度：罕见 (Uncommon)。\n" +
                    "适用类型：胸甲。非宝藏附魔。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b方块触及距离延长§r：穿戴附有延展的胸甲时，延长玩家对方块的交互与挖掘触及距离（注意：仅对敲击与放置方块生效，不对生物生效）。\n" +
                    "2. §b数值公式§r：延长 §a0.75 + 0.3 × 等级§r 格触及距离（I级 +1.05格，II级 +1.35格，III级 +1.65格，IV级 +1.95格，V级 +2.25格）。\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、各类战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.extension.description", extensionJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.ranged_strike", "遥击");
            String rangedStrikeJeiDesc = "【遥击】\n" +
                    "胸甲专属宝藏附魔。最高等级 V 级。稀有度：稀有 (Rare)。\n" +
                    "适用类型：胸甲。为宝藏型附魔（无法在附魔台中直接附出）。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b生物触及距离延长§r：穿戴附有遥击的胸甲时，延长玩家对生物实体的攻击与交互触及距离（注意：仅对生物生效，不对破坏/放置方块生效）。\n" +
                    "2. §b数值公式§r：延长 §a0.5 + 0.25 × 等级§r 格生物触及距离（I级 +0.75格，II级 +1.00格，III级 +1.25格，IV级 +1.50格，V级 +1.75格）。\n\n" +
                    "§e获取途径：§r\n" +
                    "宝藏型附魔，仅可通过遗迹地牢战利品宝箱或钓鱼获取（无法通过村民交易获得）。";
            translationBuilder.add("jei.tuanzis_mod.ranged_strike.description", rangedStrikeJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.wayfarer", "旅者");
            String wayfarerJeiDesc = "【旅者】\n" +
                    "护腿专属附魔。最高等级 III 级。稀有度：罕见 (Uncommon)。\n" +
                    "适用部位：护腿。\n\n" +
                    "§e核心效果：§r\n" +
                    "免除部分探险中的伤害：\n" +
                    "1. §b鞘翅撞击伤害§r：免除 §a2 × 等级 + 2 × (等级 - 1)§r 点伤害（I级 2点，II级 6点，III级 10点）。\n" +
                    "2. §b仙人掌伤害§r：免除 §a2 × 等级§r 点伤害（I级 2点，II级 4点，III级 6点）。\n" +
                    "3. §b末影珍珠伤害§r：免除 §a2 × 等级§r 点伤害（I级 2点，II级 4点，III级 6点完全免除）。\n" +
                    "4. §b蜜蜂攻击伤害§r：免除 §a2 × 等级§r 点伤害（I级 2点，II级 4点，III级 6点）。\n" +
                    "5. §b蜜蜂毒素免疫§r：附魔等级大于 2 级（III级）时，完全免疫蜜蜂攻击所施加的中毒效果。\n" +
                    "6. §b摔落伤害§r：免除 §a1.5 × (等级 + 1)§r 点伤害（I级 3.0点，II级 4.5点，III级 6.0点）。\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、遗迹战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.wayfarer.description", wayfarerJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.step_up", "登阶");
            String stepUpJeiDesc = "【登阶】\n" +
                    "靴子专属附魔。最高等级 II 级。稀有度：罕见 (Uncommon)。\n" +
                    "适用部位：靴子。\n\n" +
                    "§e核心效果：§r\n" +
                    "无需跳跃即可直接走上更高地形（步高提升）：\n" +
                    "1. §bI级效果§r：最大步高拓展至 1.0 格，无需跳跃即可直接走上一整格高的完整方块。\n" +
                    "2. §bII级效果§r：最大步高拓展至 1.5 格，无需跳跃即可直接走上 1.5 格高的高度（如栅栏、墙壁等）。\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、遗迹战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.step_up.description", stepUpJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.satiation", "饱腹");
            String satiationJeiDesc = "【饱腹】\n" +
                    "胸甲专属宝藏附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：胸甲。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b移动/跳跃饥饿减耗§r：玩家移动、疾跑、跳跃产生的饥饿度消耗每级降低 8%（I级降低 8%，II级降低 16%，III级降低 24%）。\n" +
                    "2. §b非移动消耗不受影响§r：不降低挖掘方块、近战攻击、承受伤害等其它行为所产生的饥饿度消耗。\n\n" +
                    "§e获取途径：§r\n" +
                    "属于宝藏型附魔（无法在附魔台中直接附魔）：\n" +
                    "- 沙漠神殿战利品箱\n" +
                    "- 丛林神庙战利品箱\n" +
                    "- 埋藏宝藏战利品箱\n" +
                    "- 钓鱼宝藏\n" +
                    "- 大师级图书管理员村民交易";
            translationBuilder.add("jei.tuanzis_mod.satiation.description", satiationJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.bountiful_harvest", "丰获");
            String bountifulHarvestJeiDesc = "【丰获】\n" +
                    "锄头专属附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：锄。\n\n" +
                    "§e核心效果：§r\n" +
                    "手持该锄破坏成熟作物时触发：\n" +
                    "1. §b额外作物掉落§r：每级有 10% 概率额外掉落 1 个同类作物（I级 10%，II级 20%，III级 30%）。仅作用于小麦、胡萝卜、马铃薯、甜菜根。\n" +
                    "2. §b经验掉落§r：额外掉落 §a3 × 等级§r 点经验值（I级 3点，II级 6点，III级 9点）。\n" +
                    "3. §b联动特性§r：不自动补种；若锄头同时附有【经验亲和】，额外掉落的经验值将享受经验亲和的增幅！\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、遗迹战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.bountiful_harvest.description", bountifulHarvestJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.experience_affinity", "经验亲和");
            String experienceAffinityJeiDesc = "【经验亲和】\n" +
                    "工具/武器通用附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：斧、镐、锄。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b击杀/采矿经验增幅§r：手持附魔工具击杀生物或挖掘矿石所获得的经验值每级增加 8%（I级 +8%，II级 +16%，III级 +24%）。\n" +
                    "2. §b限制与联动§r：不作用于熔炉、交易、钓鱼等经验来源；附魔于锄头上时，可与【丰获】附魔联动，提高丰获产生的经验值！\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、遗迹战利品宝箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.experience_affinity.description", experienceAffinityJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.bounty_of_the_sea", "海之馈赠");
            String bountyOfTheSeaJeiDesc = "【海之馈赠】\n" +
                    "钓鱼竿专属附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：钓鱼竿。\n\n" +
                    "§e核心效果：§r\n" +
                    "钓到鱼时，每级有 12% 概率额外获得 1 条同种鱼（I级 12%，II级 24%，III级 36%）。\n" +
                    "额外鱼不受海之眷顾和渔汛影响，且不额外消耗鱼竿耐久度。\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、沉船战利品箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.bounty_of_the_sea.description", bountyOfTheSeaJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.snow_strider", "踏雪");
            String snowStriderJeiDesc = "【踏雪】\n" +
                    "靴子专属附魔。最高等级 III 级。稀有度：罕见 (Uncommon)。\n" +
                    "适用部位：靴子。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b冰雪移动加速§r：在雪块、细雪和冰面（普通冰、浮冰、蓝冰、霜冰）上移动速度每级提高 8%（I级 +8%，II级 +16%，III级 +24%）。\n" +
                    "2. §b细雪踏行§r：穿戴附有踏雪的靴子时，不会陷入细雪之中。\n\n" +
                    "§e获取途径：§r\n" +
                    "可在附魔台、雪屋战利品箱及村民交易中获得。";
            translationBuilder.add("jei.tuanzis_mod.snow_strider.description", snowStriderJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.void_anchor", "虚空锚");
            String voidAnchorJeiDesc = "【虚空锚】\n" +
                    "靴子专属宝藏附魔。最高等级 I 级。稀有度：极度罕见 (Very Rare)。\n" +
                    "适用部位：靴子。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "玩家坠入虚空并受到虚空伤害时，免除本次虚空伤害并立即传送回最近一次站立的安全地面。\n" +
                    "冷却时间：300 秒（5 分钟）。\n" +
                    "每次成功触发传送消耗 10 点靴子耐久度。\n\n" +
                    "§e获取途径：§r\n" +
                    "仅限战利品箱（如末地城战利品宝箱等）。";
            translationBuilder.add("jei.tuanzis_mod.void_anchor.description", voidAnchorJeiDesc);

            translationBuilder.add("enchantment.tuanzis_mod.trading_master", "交易大师");
            String tradingMasterJeiDesc = "【交易大师】\n" +
                    "头盔专属宝藏附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：头盔。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b村民交易折扣§r：村民交易所需物品数量每级降低 10%/20%/30%（I级 -10%，II级 -20%，III级 -30%，最低减少至 1 个）。\n" +
                    "2. §b交易经验增幅§r：交易获得的经验值每级增加 20%/40%/60%（I级 +20%，II级 +40%，III级 +60%）。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 村庄英雄奖励：每当玩家参与袭击并荣获村庄英雄称号时，必定获得一本【交易大师 I】附魔书！\n" +
                    "- 掠夺者前哨站及村庄战利品宝箱。";
            translationBuilder.add("jei.tuanzis_mod.trading_master.description", tradingMasterJeiDesc);

            translationBuilder.add("effect.tuanzis_mod.hong_hen", "鸿痕");

            // 增效 (Boost)
            translationBuilder.add("enchantment.tuanzis_mod.boost", "增效");
            String boostJeiDesc = "【增效】\n" +
                    "鞘翅专属附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：鞘翅。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b火箭加速延长§r：使用烟花火箭加速时，加速持续时间每级延长 15%/30%/45%。\n" +
                    "2. §b耐久损耗降低§r：鞘翅耐久消耗每级降低 10%/20%/30%。\n" +
                    "3. §b规则说明§r：不减少烟花火箭消耗数量。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 图书管理员村民交易；\n" +
                    "- 末地城战利品宝箱。";
            translationBuilder.add("jei.tuanzis_mod.boost.description", boostJeiDesc);

            // 回声定位 (Echolocation)
            translationBuilder.add("enchantment.tuanzis_mod.echolocation", "回声定位");
            String echolocationJeiDesc = "【回声定位】\n" +
                    "头盔专属宝藏附魔。最高等级 III 级。稀有度：极度罕见 (Very Rare)。\n" +
                    "适用部位：头盔。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b声呐脉冲§r：每 12/9/6 秒自动释放一次声呐脉冲，使半径 10/14/18 格内所有生物发光 5 秒。\n" +
                    "2. §b佩戴者专属§r：生物发光仅佩戴者个人可见，不影响其他玩家。\n" +
                    "3. §b潜行抑制§r：潜行时脉冲探测半径降低 50%。\n" +
                    "4. §b零耐久消耗§r：脉冲触发不消耗头盔耐久。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 远古城市战利品宝箱；\n" +
                    "- 要塞图书馆战利品宝箱；\n" +
                    "- 大师级图书管理员村民交易。";
            translationBuilder.add("jei.tuanzis_mod.echolocation.description", echolocationJeiDesc);

            // 抱朴 (Purity)
            translationBuilder.add("enchantment.tuanzis_mod.purity", "抱朴");
            String purityJeiDesc = "【抱朴】\n" +
                    "头盔专属附魔。最高等级 III 级。稀有度：罕见 (Uncommon)。\n" +
                    "适用部位：头盔。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "缩短进食时间，进食时间每级缩短 10%/20%/30%。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 图书管理员村民交易；\n" +
                    "- 村庄战利品宝箱。";
            translationBuilder.add("jei.tuanzis_mod.purity.description", purityJeiDesc);

            // 衔月 (Moon Embrace)
            translationBuilder.add("enchantment.tuanzis_mod.moon_embrace", "衔月");
            String moonEmbraceJeiDesc = "【衔月】\n" +
                    "头盔专属宝藏附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：头盔。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "夜晚且头顶无方块遮挡（露天）时，饥饿值≥14（7个鸡腿）每 8/6/4 秒恢复 1 点生命值。\n" +
                    "§c注意：不恢复饱和度，不提供伤害免疫，白天或处于室内/遮挡下方时不生效。§r\n\n" +
                    "§e获取途径：§r\n" +
                    "- 雪屋地下室战利品箱；\n" +
                    "- 埋藏的宝藏；\n" +
                    "- 大师级图书管理员村民交易。";
            translationBuilder.add("jei.tuanzis_mod.moon_embrace.description", moonEmbraceJeiDesc);

            // 听涛 (Wave Listener)
            translationBuilder.add("enchantment.tuanzis_mod.wave_listener", "听涛");
            String waveListenerJeiDesc = "【听涛】\n" +
                    "三叉戟专属附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：三叉戟。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b水雨增伤§r：在水中或雨中投掷三叉戟命中目标时，伤害每级提高 10%/20%/30%。\n" +
                    "2. §b水中破浪§r：三叉戟在水中的飞行速度每级提高 15%/30%/45%。\n" +
                    "3. §b近战排除§r：仅增加投掷伤害，不增加近战攻击伤害。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 图书管理员村民交易；\n" +
                    "- 海底废墟战利品箱。";
            translationBuilder.add("jei.tuanzis_mod.wave_listener.description", waveListenerJeiDesc);

            // 归鸿 (Returning Swan)
            translationBuilder.add("enchantment.tuanzis_mod.returning_swan", "归鸿");
            String returningSwanJeiDesc = "【归鸿】\n" +
                    "弩专属附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：弩。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b鸿痕标记§r：发射箭矢命中生物后，使目标获得对应附魔等级的“鸿痕”状态 3/5/7 秒（触发冷却：8/6/4 秒）。\n" +
                    "2. §b鸿痕效果§r：被标记的目标会散发深红色轮廓光芒，且受到玩家造成的任意伤害每级提高 3%/6%/9%。\n" +
                    "3. §b规则说明§r：不增加箭矢自身的基础伤害。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 图书管理员村民交易；\n" +
                    "- 掠夺者前哨站战利品箱。";
            translationBuilder.add("jei.tuanzis_mod.returning_swan.description", returningSwanJeiDesc);

            // 花间 (Among Flowers)
            translationBuilder.add("enchantment.tuanzis_mod.among_flowers", "花间");
            String amongFlowersJeiDesc = "【花间】\n" +
                    "护腿专属附魔。最高等级 III 级。稀有度：罕见 (Uncommon)。\n" +
                    "适用部位：护腿。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b百花迅捷§r：半径 4/6/8 格内存在花朵时，移动速度每级提高 5%/10%/15%。\n" +
                    "2. §b花香充饥§r：在花丛范围内且饥饿值≥14时，每 10/8/6 秒恢复 1 点饱和度。\n" +
                    "3. §b规则说明§r：不恢复生命值。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 图书管理员村民交易；\n" +
                    "- 村庄战利品宝箱。";
            translationBuilder.add("jei.tuanzis_mod.among_flowers.description", amongFlowersJeiDesc);

            // 石心 (Stone Heart)
            translationBuilder.add("enchantment.tuanzis_mod.stone_heart", "石心");
            String stoneHeartJeiDesc = "【石心】\n" +
                    "镐专属附魔。最高等级 III 级。稀有度：稀有 (Rare)。\n" +
                    "适用部位：镐。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b岩心萃萃§r：挖掘石头、深板岩、安山岩、闪长岩、花岗岩时，每级有 5%/10%/15% 概率掉落 1 个经验球（提供 1~3 点经验）。\n" +
                    "2. §b联动与保护§r：不额外消耗镐耐久度；不受时运附魔影响；可与【经验亲和】附魔强力联动增幅所获经验值。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 图书管理员村民交易；\n" +
                    "- 废弃矿井战利品宝箱。";
            translationBuilder.add("jei.tuanzis_mod.stone_heart.description", stoneHeartJeiDesc);

            // 通惠 (Tonghui)
            translationBuilder.add("enchantment.tuanzis_mod.tonghui", "通惠");
            String tonghuiJeiDesc = "【通惠】\n" +
                    "全物品通用附魔。最高等级 I 级。\n" +
                    "适用部位：任何物品。附魔类型：特殊。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b重置累积惩罚§r：在铁砧中附魔时，将该物品目前所积累的铁砧“累积惩罚”彻底重置为 0。\n" +
                    "2. §b附魔代价§r：附魔时固定需要 20 级的经验等级。\n" +
                    "3. §c防重复惩罚保护§r：当物品已拥有此附魔时，禁止再次附魔“通惠”（铁砧不输出），无法再次重置惩罚；但该物品后续仍可进行其他正常附魔或材料修复。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 无任何生存获取方式，仅可在创造模式物品栏中获取。";
            translationBuilder.add("jei.tuanzis_mod.tonghui.description", tonghuiJeiDesc);

            // 永恒 (Eternal)
            translationBuilder.add("enchantment.tuanzis_mod.eternal", "永恒");
            String eternalJeiDesc = "【永恒】\n" +
                    "耐久物品特殊附魔。最高等级 I 级（名称显示为红色加粗）。\n" +
                    "适用部位：任意有耐久的工具、武器、防具。附魔类型：特殊。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b无法破坏§r：附魔后，该物品立刻获得“无法破坏”（Unbreakable=true）属性，不再消耗耐久度。\n" +
                    "2. §c永久锁死附魔§r：获得“永恒”后，该物品将无法再次获得任何新附魔或升级现有附魔（例如 效率 III 无法升级为 效率 IV），且砂轮无法祛除。\n" +
                    "3. §b铁砧经验消耗§r：在铁砧中附魔时，固定需要 物品原有附魔数量 × 8 级经验（最低 8 级）。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 无任何生存模式获取途径（宝箱、村民交易、附魔台均不可获得），仅可在创造模式物品栏或通过指令获取。";
            translationBuilder.add("jei.tuanzis_mod.eternal.description", eternalJeiDesc);

            // 药理 (Pharmacology)
            translationBuilder.add("enchantment.tuanzis_mod.pharmacology", "药理");
            String pharmacologyJeiDesc = "【药理】\n" +
                    "头盔专属附魔。最高等级 III 级。\n" +
                    "适用部位：头盔。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b药效延展§r：饮用普通瓶装正面药水后，该药水提供的正面状态效果持续时间额外 ×1.08/1.16/1.24。\n" +
                    "2. §b判定规则§r：喷溅药水、滞留药水、药箭不触发；不改变状态效果等级。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台 25~30 级直接附魔；\n" +
                    "- 图书管理员村民交易。";
            translationBuilder.add("jei.tuanzis_mod.pharmacology.description", pharmacologyJeiDesc);

            // 休眠修复 (Dormant Repair)
            translationBuilder.add("enchantment.tuanzis_mod.dormant_repair", "休眠修复");
            String dormantRepairJeiDesc = "【休眠修复】\n" +
                    "装备与工具通用附魔。最高等级 III 级。\n" +
                    "适用部位：任意有耐久的工具、武器、防具。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b休眠自愈§r：物品在玩家背包、快捷栏或装备栏中连续 180/150/120 秒未消耗耐久时，恢复 1 点耐久；每件物品独立计时。\n" +
                    "2. §b消耗重置§r：挖掘、攻击、受伤、格挡等任何耐久消耗都会重置计时；耐久为 0 时不修复。\n" +
                    "3. §b无耗共存§r：不消耗经验；可与“经验修补”共存，但同一次耐久消耗后必须先经过上述未使用间隔才会触发休眠修复。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 远古城市、要塞、地牢、下界要塞宝箱；\n" +
                    "- 钓鱼宝藏极低概率；\n" +
                    "- 不进入附魔台与村民交易。";
            translationBuilder.add("jei.tuanzis_mod.dormant_repair.description", dormantRepairJeiDesc);

            // 牧养 (Husbandry)
            translationBuilder.add("enchantment.tuanzis_mod.husbandry", "牧养");
            String husbandryJeiDesc = "【牧养】\n" +
                    "护腿专属附魔。最高等级 III 级。\n" +
                    "适用部位：护腿。附魔类型：非宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b繁育速生§r：对动物使用繁殖食物时，繁殖冷却 -20%/40%/60%。\n" +
                    "2. §b雏兽润泽§r：半径 8 格内幼崽成长速度 +10%/20%/30%。\n" +
                    "3. §b适用范围§r：只对牛、羊、猪、鸡、兔、马、驴、骡、羊驼、山羊等可繁殖动物生效；不改变掉落物与经验。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台 15~25 级直接附魔；\n" +
                    "- 图书管理员村民交易。";
            translationBuilder.add("jei.tuanzis_mod.husbandry.description", husbandryJeiDesc);

            // 代谢 (Metabolism)
            translationBuilder.add("enchantment.tuanzis_mod.metabolism", "代谢");
            String metabolismJeiDesc = "【代谢】\n" +
                    "胸甲专属附魔。最高等级 III 级。\n" +
                    "适用部位：胸甲。附魔类型：宝藏。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b门槛下调§r：饥饿值 ≥14 时即可触发自然生命恢复。\n" +
                    "2. §b极速自愈§r：自然恢复间隔从原版约 4 秒缩短为 3.6/3.2/2.8 秒。\n" +
                    "3. §b规则与兼容§r：不恢复饱和度，不改变饥饿消耗，不与“衔月”的夜间额外回血冲突；两者可同时触发，但单次回血仍按各自判定独立结算。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 远古城市、要塞、地牢宝箱；\n" +
                    "- 不进入附魔台与村民交易。";
            translationBuilder.add("jei.tuanzis_mod.metabolism.description", metabolismJeiDesc);

            // 祥瑞 (Auspicious)
            translationBuilder.add("enchantment.tuanzis_mod.auspicious", "祥瑞");
            String auspiciousJeiDesc = "【祥瑞】\n" +
                    "头盔专属附魔。最高等级 IV 级，稀有度为少见（UNCOMMON）。\n" +
                    "适用部位：头盔。附魔类型：非宝藏（与“厄兆”互斥）。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §b幸运提升§r：佩戴头盔时，每级增加 §a+0.5§r 点玩家幸运值（IV 级提供 +2.0 幸运）。\n" +
                    "2. §b赌场联动§r：在赌场玩法中，每 1 点幸运可提升 §a0.25%§r 胜率（轮盘绿色按 1/18 缩放）。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 战利品宝箱与图书管理员村民交易。";
            translationBuilder.add("jei.tuanzis_mod.auspicious.description", auspiciousJeiDesc);

            // 厄兆 (Ill Omen)
            translationBuilder.add("enchantment.tuanzis_mod.ill_omen", "厄兆");
            String illOmenJeiDesc = "【厄兆】\n" +
                    "头盔专属诅咒附魔。最高等级 IV 级，稀有度为少见（UNCOMMON）。\n" +
                    "适用部位：头盔。附魔类型：诅咒（可在附魔台获得，与“祥瑞”互斥，砂轮不可祛除）。\n\n" +
                    "§e核心效果：§r\n" +
                    "1. §c幸运削减§r：佩戴头盔时，每级降低 §c0.5§r 点玩家幸运值（IV 级降低 2.0 幸运）。\n" +
                    "2. §c赌场联动§r：在赌场玩法中，每 1 点霉运（负幸运）会减少 §c0.25%§r 胜率（轮盘绿色按 1/18 缩放）。\n\n" +
                    "§e获取途径：§r\n" +
                    "- 附魔台直接附魔；\n" +
                    "- 战利品宝箱与图书管理员村民交易。";
            translationBuilder.add("jei.tuanzis_mod.ill_omen.description", illOmenJeiDesc);

            translationBuilder.add("entity.tuanzis_mod.cinder_sovereign", "日冕核心 · 烈焰统领");
            translationBuilder.add("entity.tuanzis_mod.cinder_shield_part", "日冕黑石重盾");
            translationBuilder.add("entity.tuanzis_mod.cinder_blaze_rod_part", "日冕烈焰棒");
            translationBuilder.add("entity.tuanzis_mod.cinder_fireball", "微型日冕火球");
            translationBuilder.add("entity.tuanzis_mod.cinder_meteor", "地狱熔岩陨石");
            translationBuilder.add(ModItems.CINDER_SOVEREIGN_SPAWN_EGG, "日冕核心 · 烈焰统领刷怪蛋");
            translationBuilder.add("item.tuanzis_mod.cinder_sovereign_spawn_egg.jei.description", "【日冕核心 · 烈焰统领】\\n诞生于下界极端日冕聚变反应中的恒星级烈焰构装领主。\\n\\n§e生物属性：§r\\n- 生命值：§c400§r | 护甲：§b12§r | 韧性：§b8§r\\n- 复合防护：环绕 §64 面悬浮黑石重盾§r 与 §e12 根日冕烈焰棒§r，提供高额减伤与弹道偏折（§a穿透附魔箭矢可无视盾牌减伤§r）。\\n- 自愈机制：常态每秒恢复 1 点生命值；脱战状态（索敌范围 64 格内无玩家且连续 10 秒未受损）激活§a疾速自愈§r，每秒恢复大幅跃升至 5 点（§c一旦有玩家进入索敌范围或受到攻击立即中断§r）。\\n- 技能节奏：每个技能结束后具有 §a2.0 秒公共冷却间隔§r，需等待 2 秒巡航后才可释放下一个技能，严禁无缝连招。\\n- 领域机制：在 48 格范围内产生§6日冕过热§r热浪，持续升温将导致脱水自燃。\\n\\n§6近战技能 · 炽核坠碾：§r贴脸连续 1.2 秒或处于正下方盲区时触发。前摇 1.6 秒预警收缩光圈，随后以 2.8 格/tick 超重力砸地造成 24 点贯穿伤害并强行碎盾瘫痪 6 秒；砸地后本体卡地僵直 3.0 秒，防御剥夺且受近战攻击必定暴击并享受 +30% 弱点增伤（若用重锤 Mace 高处下落重击砸中暴露核心，可直接打断硬直，额外扣除 35 点韧性并强制延长眩晕 1.5 秒）。\\n\\n§c二阶段暴怒：§r生命值低于 40% 时恢复完全的四面盾牌并化为高速切割利刃（二阶段盾牌不再提供免伤与护甲加成），并释放大范围贴地烈焰波。\\n\\n§7提示：使用右键可在空地或刷怪笼中召唤日冕核心 · 烈焰统领。§r");
            translationBuilder.add("subtitles.tuanzis_mod.music.cinder_sovereign_theme", "日冕核心 · 烈焰统领 战斗音乐");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.spawn", "日冕核心 · 烈焰统领 降临唤醒");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.pulse", "日冕核心 脉动");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.spot_target", "日冕核心 锁定目标");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.hurt_shield", "黑石重盾 抵挡伤害");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.hurt_core", "日冕核心 受创嘶鸣");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.deflect", "日冕烈焰棒 偏折投射物");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.dash", "日冕核心 推进机动");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.altitude_change", "日冕核心 垂直冲刺");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.phase2_overload", "日冕核心 二阶段超载");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.death", "日冕核心 湮灭解体");

            // 拾荒回廊
            translationBuilder.add("itemGroup.tuanzis_mod.scavenger_corridor_tab", "拾荒回廊");
            translationBuilder.add(ModItems.HALL_RETURN_BEACON, "归厅信标");
            translationBuilder.add(ModItems.ROOM_RETURN_BEACON, "归室信标");
            translationBuilder.add(ModItems.MARKET_RETURN_BEACON, "归市信标");
            translationBuilder.add("tooltip.tuanzis_mod.hall_return_beacon.desc1", "手掌大小的六棱柱微型传送塔，嵌有青蓝发光水晶。");
            translationBuilder.add("tooltip.tuanzis_mod.hall_return_beacon.desc2", "水晶内流淌着微缩传送裂隙，顶部悬浮旋转黄铜立方。");
            translationBuilder.add("tooltip.tuanzis_mod.hall_return_beacon.usage", "右键使用或按 [H] 键：瞬发接引回回廊中央大厅 (0, 64, 0)。");
            translationBuilder.add("tooltip.tuanzis_mod.room_return_beacon.desc1", "深色橡木与磨制安山岩拼接的门牌信标，嵌有暖琥珀门型水晶。");
            translationBuilder.add("tooltip.tuanzis_mod.room_return_beacon.desc2", "做旧铜边刻有微缩铭文，顶部悬浮旋转黄铜小钥匙。");
            translationBuilder.add("tooltip.tuanzis_mod.room_return_beacon.usage", "右键使用或按 [R] 键：瞬发接引回专属出生房间。");
            translationBuilder.add("tooltip.tuanzis_mod.market_return_beacon.desc1", "磨制深板岩与抛光云杉木拼接的八边形信标，嵌有翠绿天平水晶。");
            translationBuilder.add("tooltip.tuanzis_mod.market_return_beacon.desc2", "黄铜边框刻有货架与天平细纹，顶部悬浮旋转黄铜小钱币。");
            translationBuilder.add("tooltip.tuanzis_mod.market_return_beacon.usage", "右键使用或按 [M] 键：瞬发接引前往回廊集市 (5000, 64, -5000)。");
            translationBuilder.add("tooltip.tuanzis_mod.beacon.cooldown_tip", "仅限在拾荒回廊维度内生效，冷却时间 15 秒，不消耗物品。");
            translationBuilder.add("message.tuanzis_mod.beacon.wrong_dimension", "信标在当前维度失去空间共鸣，仅可在拾荒回廊内激活！");
            translationBuilder.add("message.tuanzis_mod.hall_beacon.success", "信标微光闪烁，已将你安全接引至中央大厅！");
            translationBuilder.add("message.tuanzis_mod.room_beacon.success", "门框微光展开，已将你接引回专属归所！");
            translationBuilder.add("message.tuanzis_mod.market_beacon.success", "金绿微光展开如摊位遮篷，已将你安全接引至回廊集市！");
            translationBuilder.add("key.tuanzis_mod.use_hall_beacon", "使用归厅信标");
            translationBuilder.add("key.tuanzis_mod.use_room_beacon", "使用归室信标");
            translationBuilder.add("key.tuanzis_mod.use_market_beacon", "使用归市信标");
            translationBuilder.add("jei.tuanzis_mod.hall_return_beacon.description", "【归厅信标】\n拾荒回廊专属便携传送道具，外观为六棱柱微型传送塔，嵌有青蓝发光水晶与悬浮黄铜立方。\n\n§e功能机制：\n1. §b中央大厅接引：在拾荒回廊维度内，右键使用或按快捷键 [H] 激活，瞬发传送至回廊中央大厅 (0, 64, 0)。\n2. §b独立专属槽位：进入拾荒回廊时自动装配于独立饰品栏，不占常规背包，在回廊内死亡不掉落。\n3. §b无消耗与冷却：使用不消耗任何材料，带 15 秒冷却时间。离开回廊后自动安全封存。");
            translationBuilder.add("jei.tuanzis_mod.room_return_beacon.description", "【归室信标】\n拾荒回廊专属便携传送道具，外观为深色橡木门牌信标，嵌有暖琥珀门型水晶与悬浮黄铜钥匙。\n\n§e功能机制：\n1. §b专属房间接引：在拾荒回廊维度内，右键使用或按快捷键 [R] 激活，瞬发传送至玩家专属出生房间平台。\n2. §b独立专属槽位：进入拾荒回廊时自动装配于独立饰品栏，不占常规背包，在回廊内死亡不掉落。\n3. §b无消耗与冷却：使用不消耗任何材料，带 15 秒冷却时间。离开回廊后自动安全封存。");
            translationBuilder.add("jei.tuanzis_mod.market_return_beacon.description", "【归市信标】\n拾荒回廊专属便携传送道具，外观为八边形扁盒信标，嵌有翠绿天平水晶与悬浮黄铜钱币。\n\n§e功能机制：\n1. §b集市商店接引：在拾荒回廊维度内，右键使用或按快捷键 [M] 激活，瞬发传送至回廊集市 (5000, 64, -5000)。\n2. §b独立专属槽位：进入拾荒回廊时自动装配于独立饰品栏，不占常规背包，在回廊内死亡不掉落。\n3. §b无消耗与冷却：使用不消耗任何材料，带 15 秒冷却时间。离开回廊后自动安全封存。");
            translationBuilder.add("message.tuanzis_mod.scavenger_corridor.no_sleep", "回廊空间扭曲，无法在此入眠与设置重生点");
            translationBuilder.add("container.tuanzis_mod.scavenger_enderchest", "拾荒保险箱 (9格)");
            translationBuilder.add("command.tuanzis_mod.corridor.already_in", "你已经身处拾荒回廊之中！");
            translationBuilder.add("command.tuanzis_mod.corridor.not_in", "你当前不在拾荒回廊中，无法离开！");
            translationBuilder.add("command.tuanzis_mod.corridor.enter_success", "已进入拾荒回廊！身上状态已备份，当前为冒险模式。");
            translationBuilder.add("command.tuanzis_mod.corridor.leave_success", "已安全离开拾荒回廊！原世界状态与物品已完全恢复。");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE, "黑匣子数据核心箱");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE.asItem(), "黑匣子数据核心箱");
            translationBuilder.add("container.tuanzis_mod.blackbox_core_case", "黑匣子数据核心箱");
            translationBuilder.add("jei.tuanzis_mod.blackbox_core_case.description", "【黑匣子数据核心箱】\n拾荒回廊中的高价值电子与情报类物资方块，外形为加固服务器机箱与航空黑匣子的结合体。\n\n§e外观与细节：\n1. §b精密合金箱体：主体为哑光黑色合金，四边包覆暗银色金属护角与青色光带，正面搭载六色状态指示灯与圆形解码接口。\n2. §b脉动数据天线：箱顶设有短粗天线，天线顶端悬浮着脉动的蓝色能量光点。\n3. §b环境反馈：靠近时可听见细微的硬盘转动与电流杂音，开启搜刮时喷发出青色数据流粒子。\n4. §b高容量储存：拥有 27 格独立高保密数据储存空间，可用于在回廊中安全存放核心情报物资。");

            // 拾荒回廊基地设施方块
            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_STASH_CABINET, "基地仓库柜");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_STASH_CABINET.asItem(), "基地仓库柜");
            translationBuilder.add("container.tuanzis_mod.base_stash_cabinet", "基地私人仓库");
            translationBuilder.add("jei.tuanzis_mod.base_stash_cabinet.description", "【基地仓库柜】\n位于拾荒回廊玩家专属基地的私人储物柜。\n\n§e功能机制：\n1. §b独立仓储：专属于玩家个人的安全空间，其他玩家无法打开。\n2. §b支持扩容：初始拥有 10 行（90格）空间，可在基地整备台最高扩容至 55 行。\n3. §b智能检索：支持按名称与类别筛选，并支持一键自动整理。");

            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_UPGRADE_STATION, "基地整备升级台");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_UPGRADE_STATION.asItem(), "基地整备升级台");
            translationBuilder.add("container.tuanzis_mod.base_upgrade_station", "基地整备升级台");
            translationBuilder.add("jei.tuanzis_mod.base_upgrade_station.description", "【基地整备升级台】\n位于拾荒回廊基地的单兵系统升级核心工作台。\n\n§e功能机制：\n1. §b单兵负重升级：消耗回廊搜刮物资将单兵负重系统从 1 级升至 8 级（负重与超负荷阈值各提升 35kg）。\n2. §b基地仓库扩容：消耗回廊搜刮物资将基地仓库从 10 行扩容至最高 55 行。\n3. §b材料安全扣除：升级时优先消耗身上背包与快捷栏物资，界面实时显示消耗进度。");

            // 拾荒回廊 6 阶搜刮物
            translationBuilder.add(ModItems.SCAVENGER_BANDAGE_ROLL, "战地加压绷带卷");
            translationBuilder.add("item.tuanzis_mod.scavenger_bandage_roll.lore", "战地急救必备加压止血绷带，质地轻盈。");
            translationBuilder.add("jei.tuanzis_mod.scavenger_bandage_roll.description", "【战地加压绷带卷】\n品质：普通 (COMMON)\n类别：医疗物资 | 占地：1x1 | 重量：0.20 kg | 标定价值：800 勘探金\n基础搜索时长：1.2 秒\n用于基地设施升级与战地基础止血。");

            translationBuilder.add(ModItems.STASIS_GEL_INJECTOR, "凝滞凝胶注射器");
            translationBuilder.add("item.tuanzis_mod.stasis_gel_injector.lore", "含高浓度微晶凝滞剂的医用注射器，能迅速稳定体征。");
            translationBuilder.add("jei.tuanzis_mod.stasis_gel_injector.description", "【凝滞凝胶注射器】\n品质：精良 (UNCOMMON)\n类别：医疗物资 | 占地：1x2 | 重量：0.45 kg | 标定价值：2400 勘探金\n基础搜索时长：1.6 秒\n用于基地系统升级与战地深度急救。");

            translationBuilder.add(ModItems.PHASE_RELAY_CHIP, "相位中继芯片");
            translationBuilder.add("item.tuanzis_mod.phase_relay_chip.lore", "精密超导芯片，表面刻有微米级相位跳跃走线。");
            translationBuilder.add("jei.tuanzis_mod.phase_relay_chip.description", "【相位中继芯片】\n品质：稀有 (RARE)\n类别：电子元件 | 占地：1x1 | 重量：0.30 kg | 标定价值：6800 勘探金\n基础搜索时长：2.0 秒\n用于高阶基地整备与数据传输。");

            translationBuilder.add(ModItems.HYDRAULIC_SERVO_ARM, "液压伺服机械臂");
            translationBuilder.add("item.tuanzis_mod.hydraulic_servo_arm.lore", "重型外骨骼液压驱动臂，输出扭矩极其惊人。");
            translationBuilder.add("jei.tuanzis_mod.hydraulic_servo_arm.description", "【液压伺服机械臂】\n品质：史诗 (EPIC)\n类别：工业部件 | 占地：2x2 | 重量：3.80 kg | 标定价值：19500 勘探金\n基础搜索时长：3.0 秒\n用于强化负重结构与仓储自动化构架。");

            translationBuilder.add(ModItems.SECTOR_07_CIPHER_CARD, "07区加密密钥卡");
            translationBuilder.add("item.tuanzis_mod.sector_07_cipher_card.lore", "军工级非对称量子加密卡，印有 07 实验区识别标记。");
            translationBuilder.add("jei.tuanzis_mod.sector_07_cipher_card.description", "【07区加密密钥卡】\n品质：传说 (LEGENDARY)\n类别：密钥卡 | 占地：1x1 | 重量：0.10 kg | 标定价值：65000 勘探金\n基础搜索时长：0.8 秒\n极高价值的机密解密卡，用于开启机密设施与高阶升级。");

            translationBuilder.add(ModItems.ABYSSAL_PRISM_CORE, "深渊棱镜核心");
            translationBuilder.add("item.tuanzis_mod.abyssal_prism_core.lore", "凝结深渊裂隙虚空能量的多面结晶，散发未知脉动。");
            translationBuilder.add("jei.tuanzis_mod.abyssal_prism_core.description", "【深渊棱镜核心】\n品质：神话 (MYTHIC)\n类别：深渊遗物 | 占地：2x3 | 重量：6.50 kg | 标定价值：320000 勘探金\n基础搜索时长：4.5 秒\n回廊深处的无价瑰宝，蕴含逆转维度的终极能量。");

            // 拾荒回廊 3 阶战术背囊
            translationBuilder.add(ModItems.FIELD_SLING_PACK, "野战斜挎包 (4x4)");
            translationBuilder.add("item.tuanzis_mod.field_sling_pack.lore", "轻便单肩斜挎背囊，内部提供 4x4 二维战术网格空间。");
            translationBuilder.add("jei.tuanzis_mod.field_sling_pack.description", "【野战斜挎包】\n品质：普通 (COMMON)\n类别：战术背囊 | 占地：2x2 | 自身重量：1.20 kg | 标定价值：3000 勘探金\n装备后在回廊战术界面展开 4x4 内部网格。");

            translationBuilder.add(ModItems.TACTICAL_ASSAULT_PACK, "战术突击背囊 (6x5)");
            translationBuilder.add("item.tuanzis_mod.tactical_assault_pack.lore", "军规级双肩战术背囊，内部提供 6x5 二维战术网格空间。");
            translationBuilder.add("jei.tuanzis_mod.tactical_assault_pack.description", "【战术突击背囊】\n品质：稀有 (RARE)\n类别：战术背囊 | 占地：3x3 | 自身重量：2.50 kg | 标定价值：15000 勘探金\n装备后在回廊战术界面展开 6x5 内部网格。");

            translationBuilder.add(ModItems.EXPEDITION_HEAVY_RIG, "远征重型携行具 (8x6)");
            translationBuilder.add("item.tuanzis_mod.expedition_heavy_rig.lore", "重型外骨骼支撑远征背囊，内部提供 8x6 超大二维战术网格空间。");
            translationBuilder.add("jei.tuanzis_mod.expedition_heavy_rig.description", "【远征重型携行具】\n品质：传说 (LEGENDARY)\n类别：战术背囊 | 占地：3x4 | 自身重量：4.50 kg | 标定价值：58000 勘探金\n装备后在回廊战术界面展开 8x6 内部网格。");

            // 拾荒回廊 4 阶黑匣安全箱
            translationBuilder.add(ModItems.PROTO_LOCKBOX_1X2, "原型黑匣保险舱 (1x2)");
            translationBuilder.add("item.tuanzis_mod.proto_lockbox_1x2.lore", "单兵基础数据黑匣，死亡不掉落，内部提供 1x2 保全空间。");
            translationBuilder.add("jei.tuanzis_mod.proto_lockbox_1x2.description", "【原型黑匣保险舱】\n品质：普通 (COMMON)\n类别：黑匣保险舱 | 占地：1x2 | 内部空间：1x2\n死亡绝对保全，舱内物资不掉落。");

            translationBuilder.add(ModItems.REINFORCED_SAFEBOX_2X2, "强化黑匣保险舱 (2x2)");
            translationBuilder.add("item.tuanzis_mod.reinforced_safebox_2x2.lore", "加固钛合金单兵保险舱，死亡不掉落，内部提供 2x2 保全空间。");
            translationBuilder.add("jei.tuanzis_mod.reinforced_safebox_2x2.description", "【强化黑匣保险舱】\n品质：稀有 (RARE)\n类别：黑匣保险舱 | 占地：2x2 | 内部空间：2x2\n死亡绝对保全，舱内物资不掉落。");

            translationBuilder.add(ModItems.CIPHER_SAFEBOX_2X3, "保密黑匣保险舱 (2x3)");
            translationBuilder.add("item.tuanzis_mod.cipher_safebox_2x3.lore", "量子加密军用保险舱，死亡不掉落，内部提供 2x3 保全空间。");
            translationBuilder.add("jei.tuanzis_mod.cipher_safebox_2x3.description", "【保密黑匣保险舱】\n品质：史诗 (EPIC)\n类别：黑匣保险舱 | 占地：2x3 | 内部空间：2x3\n死亡绝对保全，舱内物资不掉落。");

            translationBuilder.add(ModItems.AEGIS_CORE_VAULT_3X3, "宙斯盾核心保险舱 (3x3)");
            translationBuilder.add("item.tuanzis_mod.aegis_core_vault_3x3.lore", "终极防卫宙斯盾级保密金库，死亡不掉落，内部提供 3x3 超大保全空间。");
            translationBuilder.add("jei.tuanzis_mod.aegis_core_vault_3x3.description", "【宙斯盾核心保险舱】\n品质：神话 (MYTHIC)\n类别：黑匣保险舱 | 占地：3x3 | 内部空间：3x3\n死亡绝对保全，舱内物资不掉落。");

            // GUI 界面与状态翻译
            translationBuilder.add("container.tuanzis_mod.corridor_loadout", "回廊战术负重装备");
            translationBuilder.add("container.tuanzis_mod.scavenger_tactical", "回廊战术搜刮");
            translationBuilder.add("gui.tuanzis_mod.scavenger.backpack", "战术背囊");
            translationBuilder.add("gui.tuanzis_mod.scavenger.safebox", "黑匣保险舱 (死亡保全)");
            translationBuilder.add("gui.tuanzis_mod.scavenger.container", "搜刮目标");
            translationBuilder.add("gui.tuanzis_mod.scavenger.base_stash", "基地中央仓储");
            translationBuilder.add("gui.tuanzis_mod.scavenger.weight", "战术负重: %s / %s kg");
            translationBuilder.add("gui.tuanzis_mod.scavenger.overweight", "超重");
            translationBuilder.add("gui.tuanzis_mod.scavenger.overloaded", "严重超负荷 (禁止奔跑)");
            translationBuilder.add("gui.tuanzis_mod.scavenger.normal_weight", "负重正常");
            translationBuilder.add("gui.tuanzis_mod.scavenger.auto_sort", "自动整理");
            translationBuilder.add("gui.tuanzis_mod.scavenger.search_hint", "点击未搜刮物品加速搜索，右键/R键旋转");
            translationBuilder.add("gui.tuanzis_mod.scavenger.level", "等级 %s");
            translationBuilder.add("gui.tuanzis_mod.scavenger.upgrade", "升级");
            translationBuilder.add("gui.tuanzis_mod.scavenger.max_level", "已达到最高等级");
            translationBuilder.add("gui.tuanzis_mod.scavenger.materials_insufficient", "升级所需物资不足");
            translationBuilder.add("gui.tuanzis_mod.scavenger.weight_system", "单兵负重系统 (最高 8 级)");
            translationBuilder.add("gui.tuanzis_mod.scavenger.stash_system", "基地仓库扩容 (最高 10 级)");

            // 品质与类别
            translationBuilder.add("scavenger.rarity.tuanzis_mod.common", "普通");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.uncommon", "精良");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.rare", "稀有");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.epic", "史诗");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.legendary", "传说");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.mythic", "神话");
            translationBuilder.add("scavenger.category.tuanzis_mod.medical", "医疗物资");
            translationBuilder.add("scavenger.category.tuanzis_mod.electronics", "电子元件");
            translationBuilder.add("scavenger.category.tuanzis_mod.industrial", "工业部件");
            translationBuilder.add("scavenger.category.tuanzis_mod.keycard", "密钥卡");
            translationBuilder.add("scavenger.category.tuanzis_mod.provision", "生存补给");
            translationBuilder.add("scavenger.category.tuanzis_mod.tool", "战术工具");
            translationBuilder.add("scavenger.category.tuanzis_mod.relic", "深渊遗物");
            translationBuilder.add("scavenger.category.tuanzis_mod.backpack", "战术背囊");
            translationBuilder.add("scavenger.category.tuanzis_mod.safebox", "黑匣保险舱");
            translationBuilder.add("scavenger.category.tuanzis_mod.misc", "杂项物资");

            // Tooltip 属性行
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.size_and_weight", "占地尺寸: %s | 单件重量: %s");
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.calibrated_value", "标定基础价值: %s 勘探金");
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.backpack_capacity", "🎒 战术背囊网格: %s");
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.safebox_capacity", "🔒 黑匣保全网格: %s (死亡不掉落)");
            translationBuilder.add("gui.tuanzis_mod.scavenger_loadout", "拾荒回廊 · 角色战术整备");

            // 侦察战术背包 (4x5)
            translationBuilder.add(ModItems.SCOUT_TACTICAL_PACK, "侦察战术背包 (4x5)");
            translationBuilder.add("item.tuanzis_mod.scout_tactical_pack.lore", "中型双肩侦察背囊，内部提供 4x5 二维战术网格空间。");
            translationBuilder.add("jei.tuanzis_mod.scout_tactical_pack.description", "【侦察战术背包】\n品质：精良 (UNCOMMON)\n类别：战术背囊 | 占地：2x3 | 自身重量：1.80 kg | 标定价值：7500 勘探金\n装备后在回廊战术界面展开 4x5 内部网格。");

            // 黄金口袋
            translationBuilder.add(ModItems.GOLDEN_POCKET, "黄金口袋");
            translationBuilder.add("container.tuanzis_mod.golden_pocket", "黄金口袋");
            translationBuilder.add("jei.tuanzis_mod.golden_pocket.description", "黄金口袋是一个拥有 6×9（54格，即大箱子）超大便携存储空间的道具。\n手持右键即可随时随地打开。\n【防套娃机制】内部严禁放入黄金口袋、任何潜影盒以及空白蓝图/结构蓝图。\n【模组联动】原生深度联动“投影 (Litematica)”，投影界面的材料清单会自动统计并计入黄金口袋内装载的所有材料。");

            // 凋灵击杀与灵魂绑定获取
            translationBuilder.add("chat.tuanzis_mod.witherkills.actionbar", "已累计击杀凋灵：%s/%s");
            translationBuilder.add("chat.tuanzis_mod.witherkills.reward", "§6§l【成就达成】§e你已累计击杀 §b%s§e 只凋灵（玩家总体伤害占比≥90%%），已在身旁掉落 1 本§d《灵魂绑定》§e附魔书！");
            translationBuilder.add("commands.tuanzis_mod.witherkills.player_only", "该指令只能由玩家执行！");
            translationBuilder.add("commands.tuanzis_mod.witherkills.query.self", "§a当前已累计击杀凋灵（玩家总体伤害占比≥90%%）：§e%s§a 只。距离下一本灵魂绑定附魔书还差：§e%s§a 只。");
            translationBuilder.add("commands.tuanzis_mod.witherkills.query.other", "§a玩家 §b%s§a 当前已累计击杀凋灵：§e%s§a 只，距离下一本灵魂绑定附魔书还差：§e%s§a 只。");
            translationBuilder.add("commands.tuanzis_mod.witherkills.add.success", "§a已为玩家 §b%s§a 增加 §e%s§a 只凋灵击杀数，当前总数：§e%s§a 只。");
            translationBuilder.add("commands.tuanzis_mod.witherkills.set.success", "§a已将玩家 §b%s§a 的凋灵击杀数设置为：§e%s§a 只。");
            translationBuilder.add("commands.tuanzis_mod.witherkills.reset.success", "§a已重置玩家 §b%s§a 的凋灵击杀数为 0。");
            translationBuilder.add("jei.tuanzis_mod.soulbound.description", "【灵魂绑定】附魔书\n\n§e功能机制：\n死亡时附有此附魔的物品直接保留在背包中，不会掉落。\n无法通过普通附魔台获得。\n\n§b获取途径：\n1. §e监守者击杀掉落：单人对监守者造成超过 50% 伤害击杀时有 10%（每级抢夺 +2.5%）概率掉落。\n2. §e凋灵击杀累计奖励：玩家群体对凋灵造成的总伤害占比 ≥ 90% 且最后一击由玩家杀死凋灵时，为该击杀者累计有效击杀数。累计达到 1000 次（及后续每满 1000 次）时，将在击杀者身旁直接掉落 1 本《灵魂绑定》附魔书！\n- 可使用指令 §b/witherkills§e 查看个人当前击杀进度。");

            // 装饰性钱币系列
            for (CoinLangEntry entry : COIN_LANG_ENTRIES) {
                translationBuilder.add(entry.item(), entry.zhName());
                translationBuilder.add("jei.tuanzis_mod." + entry.idPath() + ".description",
                        "【" + entry.zhName() + "】\n装饰性纸币钱币物品，面额为 " + entry.zhDenom() + "。\n\n§e特性说明：\n1. §b纯装饰收集：最大堆叠 64，可用于建筑展示、服务器交易代币或趣味收藏。\n2. §b统一纸币风格：全套共 15 种面额（1分至 100000块），采用统一像素纸币样式并以不同配色区分面额。");
            }

            // 装饰性筹码系列
            for (ChipLangEntry entry : CHIP_LANG_ENTRIES) {
                translationBuilder.add(entry.block(), entry.zhName());
                translationBuilder.add(entry.block().asItem(), entry.zhName());
                translationBuilder.add("jei.tuanzis_mod." + entry.idPath() + ".description",
                        "【" + entry.zhName() + "】\n可摆放在地面上作为装饰的筹码道具，面额为 " + entry.zhDenom() + "。\n\n§e特性说明：\n1. §b立体堆叠摆放：右键放置在稳固表面后，继续使用同款筹码右键即可在同格内逐步叠放，最多堆叠 8 枚（1~4 枚呈单摞，5~8 枚呈双摞错落摆放）；破坏时精确掉落已堆叠的全部筹码。\n2. §b统一配色与互换：全套共 8 种面额（50块至 100000块），采用统一像素筹码样式并以专属配色区分；可在合成格中与对应面额钱币 1:1 自由互换。\n3. §b赌场下注：已默认纳入赌场可下注物品列表（#roulettecasino:bets），可直接用于所有赌场游戏机台下注。");
            }

            // MineVegas 赌场系统 JEI 说明
            translationBuilder.add("jei.tuanzis_mod.casino_guide.description", "【赌场指南】\n右键打开图文并茂的 3D 交互式赌场百科全书，内含全套 7 种赌场机器玩法、合成配方、荷官雇佣流程、装饰方块与「荷官之手」配置说明。");
            translationBuilder.add("jei.tuanzis_mod.roulette_table.description", "【赌场轮盘】\n2×2 多方块赌场机台。支持在红、黑、绿三色区域中任选一区下注，红/黑常规赔率 2 倍，绿色赔率 36 倍。支持使用矿物、矿物块以及本模组全套筹码下注。");
            translationBuilder.add("jei.tuanzis_mod.blackjack_table.description", "【二十一点桌】\n需要配合【荷官徽章】合成以赋予荷官形象。还原经典 Blackjack 规则，支持要牌（Hit）、停牌（Stand）与加倍（Double），首两张 21 点（Blackjack）享受 ×2.5 赔率。");
            translationBuilder.add("jei.tuanzis_mod.poker_table.description", "【扑克桌】\n需要配合【荷官徽章】合成（支持直接从二十一点桌改制并继承荷官外观）。进行玩家对荷官的简化德州扑克（Casino Hold'em），支持跟注与弃牌，最高皇家同花顺赔率 ×100。");
            translationBuilder.add("jei.tuanzis_mod.duck_derby.description", "【鸭子赛跑】\n4 只不同颜色赛鸭竞速的游戏机台，支持单人游玩或 10 秒倒计时多人组队同场下注。冠军获得 3 倍下注物品，亚军退还全部赌注。");
            translationBuilder.add("jei.tuanzis_mod.slot_machine.description", "【老虎机】\n双格高发光立体机台（相邻两台之间需保留 1 格空位）。投入赌注拉动拉杆即可转动三轴转轮，最高头奖可达多倍派彩。");
            translationBuilder.add("jei.tuanzis_mod.fortune_wheel.description", "【幸运转盘】\n3×3 立体转盘游戏机。投入赌注转动转盘，根据指针停靠扇区可获得 ×0 至 ×5 倍不等的回报。");
            translationBuilder.add("jei.tuanzis_mod.plinko.description", "【赌场弹珠台】\n3×3 立式弹珠台，每次投放 1~3 颗弹珠沿钉阵随机弹落至底部倍率槽（×0.25 至 ×8）。");
            translationBuilder.add("jei.tuanzis_mod.dealer_station.description", "【荷官柜台】\n村庄【荷官】职业工作站方块，村民认领后将转职为荷官，并固定提供【荷官雇佣卡】交易。");
            translationBuilder.add("jei.tuanzis_mod.croupier_hiring_card.description", "【荷官雇佣卡】\n对荷官村民（或兼容的 Easy NPC）右键使用即可完成雇佣并获得对应的【荷官徽章】，用于制作二十一点桌与扑克桌。");
            translationBuilder.add("jei.tuanzis_mod.croupier_badge.description", "【荷官徽章】\n记录了被雇佣荷官的外观身份数据，是合成【二十一点桌】和【扑克桌】的核心材料。");
            translationBuilder.add("jei.tuanzis_mod.croupier_hand.description", "【荷官之手】\n创造模式专属赌场管理道具。\n1. 对空气右键：配置整个赌场的可下注物品、派彩转换规则、各游戏胜率/偏向及生存模式破坏保护。\n2. 对机器右键：为单台机器设置独立下注白名单、独立派彩或自定义名称。\n3. 复制/粘贴：在界面点击复制后，潜行+右键其他机器可直接粘贴配置；潜行+对空气右键忘记副本。");
            translationBuilder.add("jei.tuanzis_mod.casino_speaker.description", "【赌场音箱】\n可贴墙、放地面或吊装在天花板的同步背景音乐音箱。右键开关播放，覆盖半径 48 格（12 格内全音量），多台音箱共享同一首曲目与时间轴，并在附近开启时自动静音原版背景音乐。");

            // 模组配置界面与指令翻译
            translationBuilder.add("gui.tuanzis_mod.config.title", "Tuanzi's Mod 配置");
            translationBuilder.add("gui.tuanzis_mod.config.enable_casino_recipes", "赌场核心合成与获取");
            translationBuilder.add("gui.tuanzis_mod.config.enable_casino_recipes.tooltip", "关闭后，生存模式下将无法合成赌场游戏机台、机械零件、荷官柜台及赌场指南，也无法通过荷官村民兑换雇佣卡。");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode", "背水创伤条 HUD 冲突位置");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode.tooltip", "当生命条上方区域与过热仪表盘等其他快捷栏 HUD 发生位置冲突时，选择创伤条的避让位置。");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode.above_conflict", "冲突 HUD 上方 2px");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode.right_center", "屏幕右侧中部");
            translationBuilder.add("gui.tuanzis_mod.config.overworld_max_build_height", "主世界最大建筑高度");
            translationBuilder.add("gui.tuanzis_mod.config.overworld_max_build_height.label", "主世界建筑高度上限 (%d ~ %d，对应最高 Y=height-1)：");
            translationBuilder.add("gui.tuanzis_mod.config.overworld_max_build_height.tooltip", "设置主世界建筑高度上界（范围 %d ~ %d）。例如 320 对应原版最高可放置 Y=319；2032 对应最高可放置 Y=2031。支持热加载生效。");
            translationBuilder.add("gui.tuanzis_mod.config.preset_vanilla", "原版 %d");
            translationBuilder.add("gui.tuanzis_mod.config.preset_max", "最大 %d");
            translationBuilder.add("gui.tuanzis_mod.config.casino_scope_note", "说明：关闭后仅禁用7种游戏机台、机械零件、荷官柜台、荷官雇佣卡交易与赌场指南；\n赌场座椅、电视、音箱、casinodeco装饰方块及筹码/钱币不受影响，已放置方块的挖掘掉落保持不变。");
            translationBuilder.add("gui.tuanzis_mod.config.remote_server_note", "当前处于远程服务器：此处的修改仅保存至本地配置文件，服务器配方受服务端配置与 /tuanzis_mod config 指令控制。");
            translationBuilder.add("gui.tuanzis_mod.config.save", "保存并应用");
            translationBuilder.add("commands.tuanzis_mod.config.status_on", "§a开启 (true)");
            translationBuilder.add("commands.tuanzis_mod.config.status_off", "§c关闭 (false)");
            translationBuilder.add("commands.tuanzis_mod.config.query_casino_recipes", "§7[Tuanzi's Mod] §f赌场核心合成与获取 (enableCasinoRecipes) 当前状态: %s");
            translationBuilder.add("commands.tuanzis_mod.config.set_casino_recipes", "§7[Tuanzi's Mod] §f已将赌场核心合成与获取 (enableCasinoRecipes) 设置为 %s§f，正在重载配方...");
            translationBuilder.add("commands.tuanzis_mod.config.query_trauma_hud_mode", "§7[Tuanzi's Mod] §f背水创伤条 HUD 冲突避让模式 (traumaHudConflictMode) 当前为: §b%s");
            translationBuilder.add("commands.tuanzis_mod.config.set_trauma_hud_mode", "§7[Tuanzi's Mod] §f已将背水创伤条 HUD 冲突避让模式设置为: §b%s");
            translationBuilder.add("commands.tuanzis_mod.config.query_overworld_max_build_height", "§7[Tuanzi's Mod] §f主世界建筑高度上限 (overworldMaxBuildHeight) 当前为: §b%s §7(最大可放置 Y=%s)");
            translationBuilder.add("commands.tuanzis_mod.config.set_overworld_max_build_height", "§7[Tuanzi's Mod] §f已将主世界建筑高度上限设置为: §b%s §7(最大可放置 Y=%s)§f，已同步并热加载生效。");
            translationBuilder.add("commands.tuanzis_mod.config.reloaded", "§7[Tuanzi's Mod] §f已从磁盘重载配置并同步状态 (enableCasinoRecipes: %s§f, overworldMaxBuildHeight: §b%s §7[最大 Y=%s]§f)。");

            // 画板与可打印画布系统中文翻译
            translationBuilder.add(me.tuanzi.init.ModBlocks.EASEL, "画板");
            translationBuilder.add(me.tuanzi.init.ModBlocks.EASEL.asItem(), "画板");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTER_3D, "3D 打印机");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTER_3D.asItem(), "3D 打印机");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COPIER, "复印机");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COPIER.asItem(), "复印机");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PAPER_SHREDDER, "碎纸机");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PAPER_SHREDDER.asItem(), "碎纸机");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTED_MODEL, "打印模型");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTED_MODEL.asItem(), "打印模型");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTED_MODEL_PART, "打印模型占位部件");
            translationBuilder.add(me.tuanzi.init.ModBlocks.CANVAS_BASE_BLOCK, "画布白色底面");
            translationBuilder.add(ModItems.CANVAS, "画布");
            translationBuilder.add(ModItems.PRINT_MATERIAL, "打印原料");

            translationBuilder.add("container.tuanzis_mod.easel", "画板");
            translationBuilder.add("container.tuanzis_mod.printer_3d", "3D 打印机");
            translationBuilder.add("container.tuanzis_mod.copier", "复印机");
            translationBuilder.add("container.tuanzis_mod.paper_shredder", "碎纸机");

            translationBuilder.add("canvas.tuanzis_mod.type.unset", "未选类型");
            translationBuilder.add("canvas.tuanzis_mod.type.2d", "2D 平面");
            translationBuilder.add("canvas.tuanzis_mod.type.3d", "3D 立体");
            translationBuilder.add("canvas.tuanzis_mod.permission.private", "私有");
            translationBuilder.add("canvas.tuanzis_mod.permission.team_edit", "队友可编辑");
            translationBuilder.add("canvas.tuanzis_mod.permission.public_read", "公开只读");
            translationBuilder.add("canvas.tuanzis_mod.permission.public_edit", "公开可编辑");

            translationBuilder.add("tooltip.tuanzis_mod.canvas.size", "尺寸: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.type", "类型: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.voxels", "非空体素数: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.permission", "访问权限: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.owner", "所有者: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.pending_upgrade", "§a已扩容，放入画板即可应用居中保留");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.corrupted", "§c数据损坏或版本不兼容（已开启只读保护）");
            translationBuilder.add("tooltip.tuanzis_mod.printed_model.scale", "打印占用: %s×%s×%s 格");

            translationBuilder.add("gui.tuanzis_mod.easel.select_2d", "设为 2D");
            translationBuilder.add("gui.tuanzis_mod.easel.select_3d", "设为 3D");
            translationBuilder.add("gui.tuanzis_mod.easel.enter_edit", "进入编辑");
            translationBuilder.add("gui.tuanzis_mod.easel.save", "保存画布");
            translationBuilder.add("gui.tuanzis_mod.easel.permission", "切换权限");
            translationBuilder.add("gui.tuanzis_mod.easel.reset", "重置");
            translationBuilder.add("gui.tuanzis_mod.easel.export", "导出");
            translationBuilder.add("gui.tuanzis_mod.easel.insert_hint", "请放入画布");
            translationBuilder.add("gui.tuanzis_mod.easel.info_line", "%s %s | 体素:%s");
            translationBuilder.add("gui.tuanzis_mod.easel.unsaved_draft", "§6有未提交编辑草稿");
            translationBuilder.add("gui.tuanzis_mod.easel.owner_short", "主人: %s");
            translationBuilder.add("gui.tuanzis_mod.easel.occupied", "编辑空间使用中");

            translationBuilder.add("gui.tuanzis_mod.printer.print_btn", "打印");
            translationBuilder.add("gui.tuanzis_mod.printer.cancel_btn", "取消");
            translationBuilder.add("gui.tuanzis_mod.printer.cost", "消耗原料: %s");
            translationBuilder.add("gui.tuanzis_mod.printer.voxels", "体素: %s / %s");
            translationBuilder.add("gui.tuanzis_mod.printer.status.ready", "就绪，可打印");
            translationBuilder.add("gui.tuanzis_mod.printer.status.no_canvas", "请放入画布与打印原料");
            translationBuilder.add("gui.tuanzis_mod.printer.status.unset_type", "请先在画板选择 2D/3D 类型");
            translationBuilder.add("gui.tuanzis_mod.printer.status.empty_canvas", "空白画布，无法打印");
            translationBuilder.add("gui.tuanzis_mod.printer.status.exceeds_limit", "超出单次打印体素上限！");
            translationBuilder.add("gui.tuanzis_mod.printer.status.no_material", "请先放入打印原料！");
            translationBuilder.add("gui.tuanzis_mod.printer.status.output_full", "输出槽已满！");
            translationBuilder.add("gui.tuanzis_mod.printer.status.corrupted", "画布数据损坏，无法打印");
            translationBuilder.add("gui.tuanzis_mod.printer.status.printing", "打印中: %s / %s");
            translationBuilder.add("gui.tuanzis_mod.printer.status.waiting_material", "等待补充原料: %s / %s");

            translationBuilder.add("gui.tuanzis_mod.copier.copy_btn", "复印");
            translationBuilder.add("gui.tuanzis_mod.copier.status.ready", "就绪，可复印");
            translationBuilder.add("gui.tuanzis_mod.copier.status.no_model", "请放入打印模型与打印原料");
            translationBuilder.add("gui.tuanzis_mod.copier.status.disabled", "服务器已禁用复印机");
            translationBuilder.add("gui.tuanzis_mod.copier.status.copying", "复印中: %s / %s");
            translationBuilder.add("gui.tuanzis_mod.copier.status.waiting_material", "等待补充原料: %s / %s");

            translationBuilder.add("gui.tuanzis_mod.paper_shredder.shred_btn", "损毁画布");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.confirm_btn", "确认损毁");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.cancel_btn", "取消");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.insert_hint", "请放入需要损毁的画布");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.refund_info", "返还: 纸×%s、白染料×1、线×1");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.no_block_refund_hint", "§c注：不返还画布内建筑消耗的材料！");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.not_owner", "仅画布主人本人可损毁此画布！");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.in_use", "画布正在编辑中，请先退出！");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.warn_title", "⚠ 二次确认：彻底损毁画布");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.warn_line1", "画布作品将永久清除且不可撤销！");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.warn_line2", "不返还画布内建筑消耗的材料！");

            translationBuilder.add("message.tuanzis_mod.canvas.no_sleep", "画布编辑空间内无法使用床铺。");
            translationBuilder.add("message.tuanzis_mod.canvas.already_in", "你已经处于画布编辑空间中！");
            translationBuilder.add("message.tuanzis_mod.canvas.not_in", "你当前不在画布编辑空间中！");
            translationBuilder.add("message.tuanzis_mod.canvas.no_canvas", "画板中未放入有效画布！");
            translationBuilder.add("message.tuanzis_mod.canvas.select_type_first", "请先在画板中选择 2D 或 3D 类型！");
            translationBuilder.add("message.tuanzis_mod.canvas.type_locked", "画布类型已锁定，无法更改！");
            translationBuilder.add("message.tuanzis_mod.canvas.3d_size_limit", "256 尺寸仅支持 2D 画布，3D 上限为 128！");
            translationBuilder.add("message.tuanzis_mod.canvas.dim_missing", "无法定位画布编辑空间维度！");
            translationBuilder.add("message.tuanzis_mod.canvas.quota_exceeded", "已达到单玩家画布创建数量上限 (%s)！");
            translationBuilder.add("message.tuanzis_mod.canvas.private_denied", "这是私有画布，你没有访问权限！");
            translationBuilder.add("message.tuanzis_mod.canvas.team_denied", "仅画布所有者或其队友可访问此画布！");
            translationBuilder.add("message.tuanzis_mod.canvas.public_disabled", "服务器当前禁止访问公开画布！");
            translationBuilder.add("message.tuanzis_mod.canvas.no_permission", "你没有权限进入该画布！");
            translationBuilder.add("message.tuanzis_mod.canvas.no_edit_permission", "你处于只读权限，无法保存或修改此画布！");
            translationBuilder.add("message.tuanzis_mod.canvas.only_owner_perm", "只有画布所有者或管理员可以修改权限！");
            translationBuilder.add("message.tuanzis_mod.canvas.only_owner_allow", "只有画布所有者或管理员可以授权协作者！");
            translationBuilder.add("message.tuanzis_mod.canvas.corrupted_readonly", "画布数据损坏或版本不兼容，已启用只读保护（可在画板导出或重置）！");
            translationBuilder.add("message.tuanzis_mod.canvas.entered_edit", "已进入画布编辑空间 (%s×%s×%s)。输入 /canvas exit 退出。");
            translationBuilder.add("message.tuanzis_mod.canvas.entered_readonly", "已以只读模式进入画布空间。输入 /canvas exit 退出。");
            translationBuilder.add("message.tuanzis_mod.canvas.entered_readonly_locked", "该画布正由他人编辑中，已自动切换为只读模式！");
            translationBuilder.add("message.tuanzis_mod.canvas.exited", "已退出画布空间并暂存编辑草稿，请回到画板点击「保存画布」正式写入。");
            translationBuilder.add("message.tuanzis_mod.canvas.forced_exit_easel_removed", "画板已被移除，已自动保存编辑草稿并将你传回原位置！");
            translationBuilder.add("message.tuanzis_mod.canvas.save_success", "已正式保存画布！（共 %s 个非空体素）");
            translationBuilder.add("message.tuanzis_mod.canvas.save_fail", "保存画布失败，请查看后台日志！");
            translationBuilder.add("message.tuanzis_mod.canvas.reset_success", "已重置画布为空白状态。");
            translationBuilder.add("message.tuanzis_mod.canvas.export_success", "已导出画布数据副本：%s");
            translationBuilder.add("message.tuanzis_mod.canvas.export_fail", "未找到可导出的画布文件！");
            translationBuilder.add("message.tuanzis_mod.canvas.readonly_action_denied", "只读模式下无法建造或破坏！");
            translationBuilder.add("message.tuanzis_mod.canvas.out_of_bounds", "超出画布边界！");
            translationBuilder.add("message.tuanzis_mod.canvas.block_forbidden", "画布空间内禁止放置容器（潜影盒除外）、红石机械或特殊系统方块！");
            translationBuilder.add("message.tuanzis_mod.canvas.exit_blocked_utility_remaining", "无法退出画布空间：仍有 %s 个临时施工工具（潜影盒/蓝图大炮/蓝图桌，首个位于 %s, %s, %s）未收走！");
            translationBuilder.add("message.tuanzis_mod.canvas.utility_auto_recovered", "已自动打包回收并退还画布空间内残留的 %s 项施工工具与物料。");
            translationBuilder.add("message.tuanzis_mod.canvas.utility_queued_return", "部分回收物品因背包已满已存入待返还队列，重新登录或清理背包后自动发放。");
            translationBuilder.add("message.tuanzis_mod.canvas.cannon_out_of_bounds_skipped", "【画布空间】蓝图中有 %s 个方块超出画布边界 [0..%s, 0..%s, 0..%s]（首个越界坐标：%s, %s, %s），已自动跳过。");
            translationBuilder.add("message.tuanzis_mod.canvas.cannon_forbidden_skipped", "【画布空间】蓝图中有 %s 个禁用方块与 %s 个实体受画布规则限制，已自动跳过。");
            translationBuilder.add("message.tuanzis_mod.canvas.border_on", "已开启画布边界可视化线框。");
            translationBuilder.add("message.tuanzis_mod.canvas.border_off", "已隐藏画布边界可视化线框。");
            translationBuilder.add("message.tuanzis_mod.canvas.noclip_on", "已开启临时穿墙观察模式（使用 /canvas noclip off 恢复）。");
            translationBuilder.add("message.tuanzis_mod.canvas.noclip_off", "已关闭穿墙观察模式。");
            translationBuilder.add("message.tuanzis_mod.canvas.base_cleared", "已清除画布系统白色底面。");
            translationBuilder.add("message.tuanzis_mod.canvas.base_restored", "已恢复画布系统白色底面。");
            translationBuilder.add("message.tuanzis_mod.canvas.granted_owner", "已临时授权 %s 协同编辑当前画布。");
            translationBuilder.add("message.tuanzis_mod.canvas.granted_target", "你已获准协同编辑当前画布！");
            translationBuilder.add("message.tuanzis_mod.canvas.revoked_owner", "已收回 %s 的协同编辑权限。");
            translationBuilder.add("message.tuanzis_mod.canvas.revoked_target", "你的协同编辑权限已被收回，已切换为只读。");
            translationBuilder.add("message.tuanzis_mod.canvas.mode_hot_creative", "配置热更新：已切换为画布创造模式（原背包已安全暂存）。");
            translationBuilder.add("message.tuanzis_mod.canvas.mode_hot_survival", "配置热更新：已切换为画布生存飞行模式（已还原原背包）。");
            translationBuilder.add("message.tuanzis_mod.canvas.pulled_back_to_bounds", "已离开有效编辑范围，已拉回画布中心！");
            translationBuilder.add("message.tuanzis_mod.easel.occupied_break_denied", "画布编辑空间内仍有玩家，禁止破坏该画板！");
            translationBuilder.add("message.tuanzis_mod.easel.occupied_action_denied", "画布空间有人编辑中，请先让其退出后再操作！");
            translationBuilder.add("message.tuanzis_mod.printer.print_success", "打印完成！消耗 %s 个打印原料。");
            translationBuilder.add("message.tuanzis_mod.printer.cancelled", "已取消打印，退还 %s 个打印原料。");
            translationBuilder.add("message.tuanzis_mod.printer.err_no_canvas", "请先放入画布！");
            translationBuilder.add("message.tuanzis_mod.printer.err_unset_type", "画布尚未选择 2D 或 3D 类型！");
            translationBuilder.add("message.tuanzis_mod.printer.err_empty_canvas", "空白画布无法打印！");
            translationBuilder.add("message.tuanzis_mod.printer.err_exceeds_limit", "非空体素数量超过配置上限，禁止打印！");
            translationBuilder.add("message.tuanzis_mod.printer.err_no_material", "打印原料数量不足！");
            translationBuilder.add("message.tuanzis_mod.printer.err_output_full", "输出槽已满，请先取出成品！");
            translationBuilder.add("message.tuanzis_mod.printer.err_corrupted", "画布数据损坏，无法打印！");
            translationBuilder.add("message.tuanzis_mod.printer.err_no_permission", "这是受保护的私有/他人画布，你无权打印！");
            translationBuilder.add("message.tuanzis_mod.copier.copy_success", "复制完成！消耗 %s 个打印原料。");
            translationBuilder.add("message.tuanzis_mod.copier.cancelled", "已取消复印，退还 %s 个打印原料。");
            translationBuilder.add("message.tuanzis_mod.copier.disabled", "服务器配置已禁用复印机！");
            translationBuilder.add("message.tuanzis_mod.copier.err_no_model", "请先放入要复制的打印模型！");
            translationBuilder.add("message.tuanzis_mod.copier.err_no_permission", "这是受保护的私有/他人模型，你无权复印！");
            translationBuilder.add("message.tuanzis_mod.copier.err_corrupted", "模型数据无效或损坏！");
            translationBuilder.add("message.tuanzis_mod.copier.err_output_full", "输出槽已满或无法继续堆叠！");
            translationBuilder.add("message.tuanzis_mod.copier.err_no_material", "打印原料不足！");
            translationBuilder.add("message.tuanzis_mod.canvas.void_returned", "你的画布掉入虚空，已自动传送回你身边！");
            translationBuilder.add("message.tuanzis_mod.canvas.void_returned_to_origin", "你的画布掉入虚空，已自动传送回你进入画布前的所在位置！");
            translationBuilder.add("message.tuanzis_mod.canvas.void_returned_offline", "已自动返还 %s 张在你离线期间掉入虚空的画布！");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.confirm_required", "请先进行二次确认后再执行损毁！");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.no_canvas", "请先放入需要损毁的画布！");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.not_owner", "无权损毁：只有画布主人本人才能损毁自己的画布！");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.in_use", "该画布正在编辑空间中使用，请先退出后再损毁！");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.success", "已彻底损毁画布！返还画布合成材料：纸×%s、白色染料×1、线×1（不包含画布内建筑材料）。");

            translationBuilder.add("jei.tuanzis_mod.easel.description", "【画板】\n放置后右键打开，用于放入【画布】并进入独立画布编辑空间进行创作。\n\n§e核心功能：\n1. 首次使用前选择 2D 平面（厚度1）或 3D 立体（最大 128³）类型。\n2. 每张画布拥有独立虚空空间与标准原点 (0, 0, 0)，玩家之间互不看到其他画布建筑；自带创造飞行与伤害免疫；边框开启时以蓝(X)/黄(Y)/红(Z)三色坐标轴标记原点方向。\n3. 支持 /canvas exit 退出、/canvas border 开关边界、/canvas noclip 临时穿墙、/canvas base clear|restore 清除或恢复白色底面。\n4. 退出时自动保存草稿，回到画板点击「保存画布」正式写入；所有者可设置访问权限。\n\n§e合成配方：§r上行中放纸；中行左中右为木板、纸、木板；下行木板、铁锭、木板。");
            translationBuilder.add("jei.tuanzis_mod.canvas.description", "【画布】\n记录画布空间作品的载体，支持 16/32/64/128/256 尺寸（3D 最大 128）。数据以压缩体素文件存放在游戏目录 painted/ 下，支持跨存档迁移。\n\n§e防损毁保护：\n画布免疫火焰、岩浆、仙人掌、爆炸等伤害，掉入虚空会自动传回画布主人身边；除使用【碎纸机】外无法被常规方式损毁（仅保留原版自然消失）。\n\n§e施工工具支持：\n独立画布空间及外围 8 格缓冲内支持临时放置潜影盒、蓝图大炮与蓝图桌辅助建造，保存与打印时自动忽略，退出画布前需先收走。\n\n§e合成与升级：\n1. 基础 16×16 画布：纸 + 白色染料 + 线（无序）。\n2. 扩容升级：外圈 8 张纸围绕中间画布，可逐级扩至 32/64/128/256（3D 到 128 止），旧作品自动居中保留。");
            translationBuilder.add("jei.tuanzis_mod.print_material.description", "【打印原料】\n用于 3D 打印机与复印机打印静态模型方块的消耗耗材。默认每 256 个非空体素消耗 1 个（随放大倍率同步递增）。\n\n§e合成配方：§r粘土球 + 树脂团 + 红染料 + 绿染料 + 蓝染料 + 墨囊（无序）。");
            translationBuilder.add("jei.tuanzis_mod.printer_3d.description", "【3D 打印机】\n输入已保存的【画布】与【打印原料】，可自选 1×（单格微缩）至多格放大倍率，预览消耗与体素上限后打印输出【打印模型】。\n\n§e超 64 原料分批投料：§r当需求原料超过 64 个时仍可立即启动打印，界面将显示实时进度条并持续消耗原料槽（支持漏斗自动补料），中途亦可随时取消并退还已投入原料。\n\n§e合成配方：§r上行 铁块、活塞、铁块；中行 红、绿、蓝染料；下行 铁块、红石、铁块。");
            translationBuilder.add("jei.tuanzis_mod.copier.description", "【复印机】\n输入【打印模型】母版与【打印原料】，在权限校验通过后保留母版并复制出一份相同数据的【打印模型】；当需求原料超过 64 个时支持进度条分批投料、漏斗补料与取消退料。\n\n§e合成配方：§r上行 玻璃×3；中行 红石、3D打印机、红石；下行 粘液球、纸、粘液球。");
            translationBuilder.add("jei.tuanzis_mod.paper_shredder.description", "【碎纸机】\n唯一可用于彻底损毁【画布】的机械设备。\n\n§e规则与安全机制：\n1. 严格权限：只有画布主人本人才能损毁自己的画布（未绑定主人的空白画布除外）。\n2. 二次确认：点击「损毁画布」后必须经过强警告二次确认才会生效。\n3. 材料返还：损毁后归档体素数据并释放画布创建名额，返还画布本身的合成材料（纸、白色染料、线），§c不会返还画布内建筑消耗的任何材料！\n\n§e合成配方：§r上行 铁锭、剪刀、铁锭；中行 铁锭、漏斗、铁锭；下行 石砖、红石、石砖。");
            translationBuilder.add("jei.tuanzis_mod.printed_model.description", "【打印模型】\n由 3D 打印机制作的可放置静态模型方块。支持分块静态网格烘焙与自动合并碰撞箱（2D 模型支持地面、贴墙、天花板放置，原点按左下至右上对齐）。空手蹲下右键已放置的模型（含多格占位块）可顺时针旋转 90°。破坏时仅掉落自身，不返还画布。");

            // 棋盘对战系统（五子棋、中国象棋、国际象棋）中文翻译
            translationBuilder.add(me.tuanzi.init.ModBlocks.GOMOKU, "五子棋");
            translationBuilder.add(me.tuanzi.init.ModBlocks.GOMOKU.asItem(), "五子棋");
            translationBuilder.add(me.tuanzi.init.ModBlocks.CCHESS, "中国象棋");
            translationBuilder.add(me.tuanzi.init.ModBlocks.CCHESS.asItem(), "中国象棋");
            translationBuilder.add(me.tuanzi.init.ModBlocks.WCHESS, "国际象棋");
            translationBuilder.add(me.tuanzi.init.ModBlocks.WCHESS.asItem(), "国际象棋");

            translationBuilder.add("subtitles.tuanzis_mod.block.board_game.piece", "棋子落下");
            translationBuilder.add("subtitles.tuanzis_mod.block.board_game.reset", "重置棋盘");

            translationBuilder.add("gui.tuanzis_mod.board_game.side.black", "黑方");
            translationBuilder.add("gui.tuanzis_mod.board_game.side.white", "白方");
            translationBuilder.add("gui.tuanzis_mod.board_game.side.red", "红方");
            translationBuilder.add("gui.tuanzis_mod.board_game.confirm_waiting", "确认并等待对手");
            translationBuilder.add("gui.tuanzis_mod.board_game.cancel_waiting", "取消");
            translationBuilder.add("gui.tuanzis_mod.board_game.auto_fill", "自动匹配");
            translationBuilder.add("gui.tuanzis_mod.board_game.accept_challenge", "确认应战并开局");
            translationBuilder.add("gui.tuanzis_mod.board_game.decline_challenge", "离开");
            translationBuilder.add("gui.tuanzis_mod.board_game.resign", "认输（赌注归对手）");
            translationBuilder.add("gui.tuanzis_mod.board_game.resign_confirm", "再次点击确认认输！");
            translationBuilder.add("gui.tuanzis_mod.board_game.offer_draw", "提议和棋");
            translationBuilder.add("gui.tuanzis_mod.board_game.accept_draw", "同意和棋（退还赌注）");
            translationBuilder.add("gui.tuanzis_mod.board_game.draw_sent", "已发送和棋请求，等待回应");
            translationBuilder.add("gui.tuanzis_mod.board_game.reject_draw", "拒绝和棋");
            translationBuilder.add("gui.tuanzis_mod.board_game.host_side_btn", "当前执子：%s（点击切换）");
            translationBuilder.add("gui.tuanzis_mod.board_game.friendly_hint", "当前为「友谊切磋」模式");
            translationBuilder.add("gui.tuanzis_mod.board_game.wager_slot_hint", "左侧放入任意物品可设赌注");
            translationBuilder.add("gui.tuanzis_mod.board_game.wager_selected", "赌注：%s ×%s");
            translationBuilder.add("gui.tuanzis_mod.board_game.your_side", "你的阵营：%s");
            translationBuilder.add("gui.tuanzis_mod.board_game.friendly_match", "友谊切磋（无任何赌注）");
            translationBuilder.add("gui.tuanzis_mod.board_game.host_wager_label", "房主赌注");
            translationBuilder.add("gui.tuanzis_mod.board_game.your_wager_label", "你的赌注");
            translationBuilder.add("gui.tuanzis_mod.board_game.wager_need_match", "请放入与房主完全一致的物品和数量");
            translationBuilder.add("gui.tuanzis_mod.board_game.match_actions_hint", "对局进行中，请选择操作：");

            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_title", "等待对手入座...");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_host", "房主：%s（执%s）");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_wager", "赌注：%s ×%s");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_friendly", "友谊切磋");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_join_hint", "空手右键棋盘加入对弈");
            translationBuilder.add("overlay.tuanzis_mod.board_game.playing_turn", "当前回合：%s（%s）");
            translationBuilder.add("overlay.tuanzis_mod.board_game.away_countdown", "⚠ %s 离座中！%s 秒后判负");
            translationBuilder.add("overlay.tuanzis_mod.board_game.draw_pending", "有未处理的和棋提议（点击棋盒查看）");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_win", "%s（%s）获胜！");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_full", "满盘和棋");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_stalemate", "逼和（无子可走）");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_move_limit", "自然限着判和");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_repeat", "长打/三次重复判和");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_agreed", "双方协议和棋");
            translationBuilder.add("overlay.tuanzis_mod.board_game.round_count", "⏹ 总回合：%s ⏹");
            translationBuilder.add("overlay.tuanzis_mod.board_game.wager_returned", "赌注已原样退还（%s ×%s）");
            translationBuilder.add("overlay.tuanzis_mod.board_game.wager_won", "胜者赢得全部赌注：%s ×%s");
            translationBuilder.add("overlay.tuanzis_mod.board_game.click_box_reset", "点击棋盒重置棋盘");

            translationBuilder.add("message.tuanzis_mod.board_game.reset_done", "棋盘已重置完毕。");
            translationBuilder.add("message.tuanzis_mod.board_game.finished_hint", "本局已结束，请点击棋盘旁的棋盒重置棋盘。");
            translationBuilder.add("message.tuanzis_mod.board_game.match_full", "当前棋局已满员，请等待本局结束。");
            translationBuilder.add("message.tuanzis_mod.board_game.returned_to_seat", "已回到座位，离座倒计时已取消。");
            translationBuilder.add("message.tuanzis_mod.board_game.not_your_turn", "现在不是你的回合！");
            translationBuilder.add("message.tuanzis_mod.board_game.waiting_with_wager", "已创建对局等待室，赌注：%s ×%s。起身离座将自动取消并退还赌注。");
            translationBuilder.add("message.tuanzis_mod.board_game.waiting_friendly", "已创建「友谊切磋」等待室，等待第二位玩家空手右键棋盘入座。");
            translationBuilder.add("message.tuanzis_mod.board_game.wager_refunded", "已取消等待，你的赌注物品已退还。");
            translationBuilder.add("message.tuanzis_mod.board_game.cannot_play_self", "不能自己和自己下棋，请等待另一位玩家应战！");
            translationBuilder.add("message.tuanzis_mod.board_game.host_offline", "房主已离开游戏，当前等待局已取消。");
            translationBuilder.add("message.tuanzis_mod.board_game.wager_mismatch", "你的赌注物品或数量与房主不一致！");
            translationBuilder.add("message.tuanzis_mod.board_game.match_started", "对局开始！先手：%s  VS  后手：%s");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_sent", "已向对手发出和棋提议。");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_received", "%s 向你提议和棋！请点击棋盒打开操作菜单回应。");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_already_sent", "你已发起过和棋请求，请等待对手回应。");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_rejected", "对手拒绝了你的和棋提议。");
            translationBuilder.add("message.tuanzis_mod.board_game.player_left_seat", "⚠ %s 已离开座位！请在 60 秒内空手右键棋盘重新入座，否则将自动判负。");
            translationBuilder.add("message.tuanzis_mod.board_game.not_enough_wager", "背包中没有足够的 %s（需要 ×%s）！");
            translationBuilder.add("message.tuanzis_mod.board_game.break_denied", "对局进行期间禁止破坏棋盘！请先通过认输或和棋结束对局。");
            translationBuilder.add("message.tuanzis_mod.board_game.result.win", "对局结束，恭喜 %s 获胜！");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_full", "对局结束：棋盘已满，双方和棋！");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_stalemate", "对局结束：无子可走逼和，双方和棋！");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_move_limit", "对局结束：达到自然限着步数，双方和棋！");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_repeat", "对局结束：触发长打或三次重复局面，双方和棋！");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_agreed", "对局结束：双方协议和棋，赌注已原样退还！");
            translationBuilder.add("message.tuanzis_mod.cchess.check", "将军！不能送将或忽略将军！");

            translationBuilder.add("jei.tuanzis_mod.gomoku.description", "【五子棋】\n双人 PVP 对弈棋盘（3×3 占地，黑先白后）。\n\n§e玩法与规则：\n1. 第 1 位玩家空手右键棋盘自动入座，可选择执黑/执白，并可放入任意物品作为赌注或留空进行「友谊切磋」。\n2. 等待时棋盘上方悬浮显示阵营与赌注信息；第 2 位玩家空手右键坐到对面核对等额赌注即可开局。\n3. 坐定后空手右键交叉点落子，横/竖/斜任意方向先连成五子者获胜并赢走全部赌注。\n4. 对局中点击棋盒可认输或提议和棋；中途离座超过 60 秒自动判负，对局期间棋盘受防破坏保护。\n\n§e合成配方：§r上行 黑色染料 + 钻石 + 白色染料；下行 3×任意木板。");
            translationBuilder.add("jei.tuanzis_mod.cchess.description", "【中国象棋】\n双人 PVP 对弈棋盘（3×3 占地，红先黑后）。\n\n§e玩法与规则：\n1. 第 1 位玩家空手右键入座选择执红/执黑并设置赌注或友谊切磋；第 2 位玩家空手右键应战。\n2. 遵循完整中国象棋规则（马踏日憋腿、象飞田塞眼、炮隔子打、将帅不得照面、禁止送将、将死/困毙判负、长打与 60 回合自然限着判和）。\n3. 点击棋盒可认输或协商和棋，对局结束后点击棋盒重置棋盘。\n\n§e合成配方：§r上行 黑色染料 + 钻石 + 红色染料；下行 3×任意木板。");
            translationBuilder.add("jei.tuanzis_mod.wchess.description", "【国际象棋】\n双人 PVP 对弈棋盘（3×3 占地，白先黑后）。\n\n§e玩法与规则：\n1. 第 1 位玩家空手右键入座选择执白/执黑并设置赌注或友谊切磋；第 2 位玩家空手右键应战。\n2. 遵循完整国际象棋规则（王车易位、吃过路兵、兵到底线自动升后、将死判胜、逼和/三次重复/50回合限着判和）。\n3. 点击棋盒可认输或协商和棋，对局结束后点击棋盒重置棋盘。\n\n§e合成配方：§r上行 黑色染料 + 绿宝石 + 白色染料；下行 3×任意木板。");

            // 赌场统计信息系统中文翻译
            translationBuilder.add("stat.tuanzis_mod.casinoButton", "赌场");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.all", "全部");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.roulette", "轮盘");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.blackjack", "21点");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.poker", "扑克");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.derby", "赛鸭");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.slots", "老虎机");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.wheel", "转盘");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.plinko", "弹珠台");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.scope.all", "全赌场汇总");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.summary.counts", "总局数: %s  |  §a胜: %s§r  |  §c负: %s§r  |  §e平: %s§r");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.summary.win_rate", "胜率: %s");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.section.machines", "各机器战绩（点击切换筛选）");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.section.items", "物品下注与净盈亏明细");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.machine_row.stats", "总:%s  §a胜:%s§r  §c负:%s§r  §e平:%s§r");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.item", "物品");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.bet", "下注");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.won", "净赢");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.lost", "净输");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.net", "净盈亏");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.empty", "暂无赌场游玩记录");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.player_only", "§c控制台执行时请指定目标玩家（/casino stats player <玩家>）！");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.invalid_machine", "§c未知的赌场机器类型：%s");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.header", "§6=== %s 的赌场统计 [%s] ===");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.empty", "§7暂无游玩记录。");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.summary", "§f总局数: §e%s §7| §a胜: %s §7| §c负: %s §7| §e平: %s §7| §b胜率: %s");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.machine_line", "  §7- §f%s§7: 总 %s (§a胜 %s §7/ §c负 %s §7/ §e平 %s§7)");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.items_header", "§e物品下注与净盈亏:");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.item_line", "  §7- §f%s§7: 下注 §e%s §7| 净赢 §a%s §7| 净输 §c%s §7| 净盈亏 %s");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.reset_done", "§a已重置 %s 的赌场统计 [%s]。");
        }
    }

    private static class TuanziEnglishLanguageProvider extends FabricLanguageProvider {
        protected TuanziEnglishLanguageProvider(net.fabricmc.fabric.api.datagen.v1.FabricPackOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
            super(dataOutput, "en_us", registryLookup);
        }

        @Override
        public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
            translationBuilder.add("itemGroup.tuanzis_mod.tuanzis_mod_tab", "Tuanzi's Mod");
            translationBuilder.add("enchantment.tuanzis_mod.soulbound", "Soulbound");
            translationBuilder.add("enchantment.tuanzis_mod.experience", "Experience");
            translationBuilder.add("enchantment.tuanzis_mod.smelting", "Smelting");
            translationBuilder.add(ModItems.RAINBOW_SPONGE, "Rainbow Sponge");
            translationBuilder.add(ModItems.YURIS_REVENGE, "Yuri's Revenge");
            translationBuilder.add(ModItems.IMMORTAL_TALISMAN, "Immortal Talisman");
            translationBuilder.add("item.tuanzis_mod.immortal_talisman.tooltip", "Retain all items and experience on death while in inventory.");
            translationBuilder.add(ModItems.BERSERK_CHARM, "Berserk Charm");
            translationBuilder.add("item.tuanzis_mod.berserk_charm.tooltip", "Place in off-hand to activate automatically when health falls below 30%. Grants Strength II and Speed II for 15 seconds, and consumes one charm.");
            translationBuilder.add(ModItems.WOLF_COMMAND, "Wolf Command");
            translationBuilder.add("item.tuanzis_mod.wolf_command.tooltip", "Equip in off-hand to grant tamed wolves bonus health, tearing attacks, and death protection.");
            translationBuilder.add(ModItems.CRAFTSMAN_CHARM, "Craftsman Charm");
            translationBuilder.add("item.tuanzis_mod.craftsman_charm.tooltip", "Right-click to open 3x3 crafting grid. Retains items inside on close.");
            translationBuilder.add("container.tuanzis_mod.craftsman_charm", "Craftsman Charm");
            translationBuilder.add("jei.tuanzis_mod.craftsman_charm.description", "【Craftsman Charm】\nA portable crafting table. Light brown wood texture with amethyst and obsidian trims.\n\n§eFeatures:\n1. §bPortable Crafting: Right-click to open a 3x3 crafting screen directly.\n2. §bBuffer Retention: Retains all grid items inside when closed instead of dropping them.\n3. §bInteraction Restriction: The Craftsman Charm cannot be placed inside its own buffer slots. It does not interact with automation devices.\n4. §bSafety Closing: If the item is moved away from the slot that opened the screen, the GUI will close automatically.");
            translationBuilder.add(ModItems.WARDEN_HEART, "Warden Heart");
            translationBuilder.add(ModItems.ECHO_BREAKER, "Echo Breaker");

            // Gacha items translations
            translationBuilder.add(ModItems.STAR_TRAVEL_CARD_PACK, "Star Travel Card Pack");
            translationBuilder.add(ModItems.STAR_TRAVEL_CARD_CHEST, "Star Travel Card Chest");
            translationBuilder.add(ModItems.SAKURA_FESTIVAL_CARD_PACK, "Sakura Festival Card Pack");
            translationBuilder.add(ModItems.SAKURA_FESTIVAL_CARD_CHEST, "Sakura Festival Card Chest");
            translationBuilder.add(ModItems.NATIONAL_DAY_CARD_PACK, "National Day Card Pack");
            translationBuilder.add(ModItems.NATIONAL_DAY_CARD_CHEST, "National Day Card Chest");
            translationBuilder.add(ModItems.HALLOWEEN_CARD_PACK, "Halloween Card Pack");
            translationBuilder.add(ModItems.HALLOWEEN_CARD_CHEST, "Halloween Card Chest");
            translationBuilder.add(ModItems.CHRISTMAS_CARD_PACK, "Christmas Card Pack");
            translationBuilder.add(ModItems.CHRISTMAS_CARD_CHEST, "Christmas Card Chest");
            translationBuilder.add(ModItems.NEW_YEAR_CARD_PACK, "New Year Card Pack");
            translationBuilder.add(ModItems.NEW_YEAR_CARD_CHEST, "New Year Card Chest");
            translationBuilder.add(ModItems.PRIME_MINISTER_CARD_PACK, "New Year Festival Card Pack");
            translationBuilder.add(ModItems.PRIME_MINISTER_CARD_CHEST, "New Year Festival Card Chest");
            translationBuilder.add("jei.tuanzis_mod.national_day_card_pack.description",
                    "【National Day Card Pack】\n" +
                            "Gacha voucher used for single rolls in the National Day Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §bSingle Roll§r: Right-click to consume 1 card pack and launch a firework rocket to roll 1 prize from the National Day limited pool.\n" +
                            "2. §bPool Preview§r: Sneak (Shift) + Right-click to open pool item preview and fate anchor configuration.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.national_day_card_chest.description",
                    "【National Day Card Chest】\n" +
                            "Gacha chest used for 10-fold rolls in the National Day Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §b10-Fold Rolls§r: Right-click to consume 1 chest, launching 10 firework rockets in a circle to roll 10 prizes consecutively!\n" +
                            "2. §b10-Fold Guarantee§r: Guaranteed at least 1 Rare or higher prize per 10-fold roll.\n" +
                            "3. §bPool Preview§r: Sneak (Shift) + Right-click to open pool details and fate anchor interface.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");

            translationBuilder.add("jei.tuanzis_mod.halloween_card_pack.description",
                    "【Halloween Card Pack】\n" +
                            "Gacha voucher used for single rolls in the Halloween Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §bSingle Roll§r: Right-click to consume 1 card pack and launch a firework rocket to roll 1 prize from the Halloween limited pool.\n" +
                            "2. §bPool Preview§r: Sneak (Shift) + Right-click to open pool item preview and fate anchor configuration.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.halloween_card_chest.description",
                    "【Halloween Card Chest】\n" +
                            "Gacha chest used for 10-fold rolls in the Halloween Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §b10-Fold Rolls§r: Right-click to consume 1 chest, launching 10 firework rockets in a circle to roll 10 prizes consecutively!\n" +
                            "2. §b10-Fold Guarantee§r: Guaranteed at least 1 Rare or higher prize per 10-fold roll.\n" +
                            "3. §bPool Preview§r: Sneak (Shift) + Right-click to open pool details and fate anchor interface.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");

            translationBuilder.add("jei.tuanzis_mod.christmas_card_pack.description",
                    "【Christmas Card Pack】\n" +
                            "Gacha voucher used for single rolls in the Christmas Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §bSingle Roll§r: Right-click to consume 1 card pack and launch a firework rocket to roll 1 prize from the Christmas limited pool.\n" +
                            "2. §bPool Preview§r: Sneak (Shift) + Right-click to open pool item preview and fate anchor configuration.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.christmas_card_chest.description",
                    "【Christmas Card Chest】\n" +
                            "Gacha chest used for 10-fold rolls in the Christmas Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §b10-Fold Rolls§r: Right-click to consume 1 chest, launching 10 firework rockets in a circle to roll 10 prizes consecutively!\n" +
                            "2. §b10-Fold Guarantee§r: Guaranteed at least 1 Rare or higher prize per 10-fold roll.\n" +
                            "3. §bPool Preview§r: Sneak (Shift) + Right-click to open pool details and fate anchor interface.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.new_year_card_pack.description",
                    "【New Year Card Pack】\n" +
                            "Gacha voucher used for single rolls in the New Year Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §bSingle Roll§r: Right-click to consume 1 card pack and launch a firework rocket to roll 1 prize from the New Year limited pool.\n" +
                            "2. §bPool Preview§r: Sneak (Shift) + Right-click to open pool item preview and fate anchor configuration.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.new_year_card_chest.description",
                    "【New Year Card Chest】\n" +
                            "Gacha chest used for 10-fold rolls in the New Year Festival limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §b10-Fold Rolls§r: Right-click to consume 1 chest, launching 10 firework rockets in a circle to roll 10 prizes consecutively!\n" +
                            "2. §b10-Fold Guarantee§r: Guaranteed at least 1 Rare or higher prize per 10-fold roll.\n" +
                            "3. §bPool Preview§r: Sneak (Shift) + Right-click to open pool details and fate anchor interface.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.prime_minister_card_pack.description",
                    "【New Year Festival Card Pack】\n" +
                            "Gacha voucher used for single rolls in the 2027 New Year Festival (Prime Minister themed) limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §bSingle Roll§r: Right-click to consume 1 card pack and launch a firework rocket to roll 1 prize from the 2027 New Year limited pool.\n" +
                            "2. §bPool Preview§r: Sneak (Shift) + Right-click to open pool item preview and fate anchor configuration.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");
            translationBuilder.add("jei.tuanzis_mod.prime_minister_card_chest.description",
                    "【New Year Festival Card Chest】\n" +
                            "Gacha chest used for 10-fold rolls in the 2027 New Year Festival (Prime Minister themed) limited pool.\n\n" +
                            "§eUsage:§r\n" +
                            "1. §b10-Fold Rolls§r: Right-click to consume 1 chest, launching 10 firework rockets in a circle to roll 10 prizes consecutively!\n" +
                            "2. §b10-Fold Guarantee§r: Guaranteed at least 1 Rare or higher prize per 10-fold roll.\n" +
                            "3. §bPool Preview§r: Sneak (Shift) + Right-click to open pool details and fate anchor interface.\n\n" +
                            "§ePity Mechanics:§r\n" +
                            "Shares pity with other limited pools. Guaranteed featured legendary within 90 rolls, and epic within 20 rolls!");

            // Blueprint system English translations
            translationBuilder.add(ModItems.COMPRESSED_BUILD_SLURRY, "Compressed Build Slurry");
            translationBuilder.add(ModItems.BLANK_BLUEPRINT, "Blank Blueprint");
            translationBuilder.add(ModItems.STRUCTURE_BLUEPRINT, "Structure Blueprint");
            translationBuilder.add(ModItems.LOGIC_CORE, "Logic Core");
            translationBuilder.add(ModItems.PLAYER_CONTROL_CORE, "Player Control Core");
            translationBuilder.add(ModItems.CREATIVE_CORE, "Creative Core");
            translationBuilder.add("tooltip.tuanzis_mod.creative_core.desc", "§eDebug Item§7: When detected in nearby chests by a Blueprint Cannon, prints without consuming materials or build slurry.");
            translationBuilder.add("tooltip.tuanzis_mod.creative_core.speed", "Firing Speed: %d shots per %d ticks");
            translationBuilder.add("tooltip.tuanzis_mod.creative_core.usage", "Right-click to configure firing speed");
            translationBuilder.add("gui.tuanzis_mod.creative_core.title", "Creative Core - Firing Speed");
            translationBuilder.add("gui.tuanzis_mod.creative_core.interval_label", "Interval (ticks)");
            translationBuilder.add("gui.tuanzis_mod.creative_core.shots_label", "Shots / Cycle");
            translationBuilder.add("gui.tuanzis_mod.creative_core.preview", "Current: Every %d ticks, fire %d time(s)");
            translationBuilder.add("gui.tuanzis_mod.creative_core.confirm", "Confirm");
            translationBuilder.add("gui.tuanzis_mod.creative_core.reset", "Reset");
            translationBuilder.add("gui.tuanzis_mod.creative_core.cancel", "Cancel");
            translationBuilder.add("message.tuanzis_mod.creative_core.configured", "Creative Core speed set: %d ticks / %d shot(s)");
            translationBuilder.add("jei.tuanzis_mod.logic_core.description", "【Logic Core】\nA critical control hardware component required to craft the Player Simulator.\n\nIt features a precise microchip circuit board enclosed in a steel casing with glowing redstone wires. Specially optimized for processing complex high-speed pulse logic calculations.");
            translationBuilder.add("jei.tuanzis_mod.player_control_core.description", "【Player Control Core】\nAn advanced bio-electronic computing core used to read and map player behavior patterns. Serves as the neural hub of the Player Simulator.\n\nFormed by a skull-shaped microchip integrated with external redstone circuitry, it maps and replicates various user interactions such as left-clicks, right-clicks, and charge-attacks.");
            translationBuilder.add("jei.tuanzis_mod.creative_core.description", "【Creative Core】\nA debug core item tailored for the Blueprint Construction System.\n\n§eMechanics:\nWhen a Blueprint Cannon detects a 【Creative Core】 inside any container (chests, barrels, or shulker boxes) within a 5-block radius, it unlocks infinite creative construction mode:\n1. §bIgnore Missing Materials: The Blueprint Cannon will continue printing without pausing even if required blocks or entity items are completely missing.\n2. §bZero Material & Fuel Consumption: Does not consume or deduct any building blocks, entity items, or Compressed Build Slurry (prints freely even with no fuel).\n3. §bCustom Firing Speed: Right-click while holding the Creative Core to open its configuration GUI and customize the Blueprint Cannon's firing rate (1~64 shots every 1~1200 ticks; default is 1 shot every 5 ticks).");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_CANNON, "Blueprint Cannon");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_CANNON.asItem(), "Blueprint Cannon");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_TABLE, "Blueprint Table");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLUEPRINT_TABLE.asItem(), "Blueprint Table");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR, "Player Simulator (WIP)");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR.asItem(), "Player Simulator (WIP)");

            translationBuilder.add("container.tuanzis_mod.blueprint_cannon", "Blueprint Cannon");
            translationBuilder.add("container.tuanzis_mod.blueprint_table", "Blueprint Table");
            translationBuilder.add("container.tuanzis_mod.player_simulator", "Player Simulator (WIP)");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_BREAKER, "Block Breaker");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_BREAKER.asItem(), "Block Breaker");
            translationBuilder.add("container.tuanzis_mod.block_breaker", "Block Breaker");
            translationBuilder.add("jei.tuanzis_mod.block_breaker.description", "【Block Breaker】\nA mid-game redstone automation block designed to replace manual mining while fully following realistic player breaking rules.\n\n§eMechanics:\n1. §bFaces & Orientations: Front face breaks 1 block ahead; back face serves as the redstone input; side/bottom faces output items to hoppers; top face accepts tools.\n2. §bSimulation Rules:\n   - Simulates player holding the tool slot item with real tick-by-tick mining speed and block crack animations, fully preserving Fortune, Silk Touch, etc.\n   - Consumes 1 tool durability on successful break (respects Unbreaking); no durability lost on failure.\n   - Drops enter the internal 9-slot buffer. Stops working if buffer is full.\n   - Unbreakable blocks (bedrock, barriers, command blocks) and blacklisted blocks are strictly immune.\n3. §bRedstone & Dual Modes:\n   - [Pulse Mode]: Triggered once per rising-edge pulse on the back.\n   - [Continuous Mode]: Automatically starts next excavation every 20 ticks (1s) cooldown while back redstone signal is maintained.\n4. §bShulker Box & Piston Properties:\n   - Breaking with a pickaxe preserves internal tool and buffer contents.\n   - Fully movable by regular and sticky pistons, seamlessly migrating internal state without item drops.\n5. §bComparator Output: 0 for no tool, 1~14 for buffer fill ratio, 15 for buffer full or error.");

            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_PLACER, "Block Placer");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLOCK_PLACER.asItem(), "Block Placer");
            translationBuilder.add("container.tuanzis_mod.block_placer", "Block Placer");
            translationBuilder.add("gui.tuanzis_mod.block_placer.filter_hint", "Filter");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.single", "Single");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.continuous", "Loop");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.latch", "Latch");
            translationBuilder.add("gui.tuanzis_mod.block_placer.mode.tooltip", "Switch redstone mode: Single (rising edge) / Loop (periodic retry) / Latch (2-tick reset cooldown)");
            translationBuilder.add("gui.tuanzis_mod.block_placer.interval", "Every %dt");
            translationBuilder.add("gui.tuanzis_mod.block_placer.interval.tooltip", "Switch continuous interval: 4 / 10 / 20 ticks (20 ticks = 1 sec)");
            translationBuilder.add("gui.tuanzis_mod.block_placer.sneak.on", "Sneak:On");
            translationBuilder.add("gui.tuanzis_mod.block_placer.sneak.off", "Sneak:Off");
            translationBuilder.add("gui.tuanzis_mod.block_placer.sneak.tooltip", "Toggle fake player sneaking state during placement");
            translationBuilder.add("gui.tuanzis_mod.block_placer.extract.on", "Out:On");
            translationBuilder.add("gui.tuanzis_mod.block_placer.extract.off", "Out:Off");
            translationBuilder.add("gui.tuanzis_mod.block_placer.extract.tooltip", "Toggle whether hoppers/pipes can extract items from the bottom face");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.ready", "§2Ready");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.success", "§2Placed");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.no_item", "§6No Items");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.filter_mismatch", "§6Filter Mismatch");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.target_blocked", "§cTarget Blocked");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.collision", "§cEntity Collision");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.protected", "§cProtected");
            translationBuilder.add("gui.tuanzis_mod.block_placer.status.cooldown", "§6Cooldown");
            translationBuilder.add("jei.tuanzis_mod.block_placer.description", "【Block Placer】\nA 6-way redstone machine that simulates a player placing BlockItems directly in front of its outlet.\n\n§eMechanics:\n1. §bFacing & Indicator Lamp: Faces the player when placed and places into the adjacent block in front. Front indicator lamp: Green = Ready/Success, Yellow = Empty/Filter Mismatch/Cooldown, Red = Blocked/Collision/Protected.\n2. §bRedstone & Modes: Accepts redstone signals from any of the 5 non-front faces.\n   - [Single]: Triggers once per rising edge.\n   - [Loop]: Triggers on rising edge and repeats every 4 / 10 / 20 ticks while powered.\n   - [Latch]: Triggers once and latches while powered; requires 2 ticks after signal loss before re-triggering.\n3. §bStorage, Filter & Hoppers: 1 dedicated filter slot (empty = allow all safe blocks) and 9 inventory slots (consumed left to right). Top/side input, toggleable bottom extraction, and comparator fill ratio output.\n4. §bSafety: Delegates orientation and collision to vanilla placement context; drops all contents on break.");

            // Ghost Control Panel GUI translations
            translationBuilder.add("gui.tuanzis_mod.ghost_control.title", "Ghost Control Panel");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.rotate", "Rotate");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.mirror", "Mirror");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.toggle", "Toggle Ghost");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.move_x", "X Offset");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.move_y", "Y Offset");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.move_z", "Z Offset");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.place_building", "Place Building");
            translationBuilder.add("gui.tuanzis_mod.ghost_control.place_building.tooltip", "Directly place the blueprint structure at the current ghost position (Creative + Admin only, keeps ghost)");
            translationBuilder.add("jei.tuanzis_mod.player_simulator.description", "【Player Simulator】\nAn advanced redstone block that simulates real player interactions. Features a player face on the front and redstone pipes on the sides.\n\n§eMechanics:\n1. §b3x3 Hotbar: Holds up to 9 items, acting as the simulated player's hotbar. Top/side input, bottom output.\n2. §bRedstone Pulse Trigger: Executes one non-empty slot operation per redstone rising-edge pulse in a round-robin manner.\n3. §bFake Player Simulation:\n   - §6Right-Click Priority: Performs block placing, bonemealing, bucketing, igniting (useOn), or using items like eating, drinking, drawing bows (use).\n   - §6Left-Click Attack & Mining: If right-click is invalid, attacks entities or mines block.\n4. §bBlock & Cooldown:\n   - Mining or drawing weapons (bow/trident/crossbow) will block and suspend the sequence, occupying actual game ticks. Additional redstone pulses are ignored during execution.\n   - Pointer increments to next slot upon action completion/timeout, and enters a 2-tick cooldown.");

            // Blueprint Cannon GUI buttons
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.start", "▶ Start");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.continue", "▶ Resume");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.pause", "⏸ Pause");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.terminate", "⏹ Stop");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.settings", "⚙ Settings");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.material_list", "List");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.mode_destroy", "Mode:Destroy");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.mode_drop", "Mode:Drop");

            // Material List GUI
            translationBuilder.add("gui.tuanzis_mod.material_list.title", "Material List");
            translationBuilder.add("gui.tuanzis_mod.material_list.toggle_view", "Toggle View");

            // Blueprint Table GUI buttons
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.search_hint", "Search files...");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.preview", "Preview");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.cancel_preview", "Clear Preview");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.import", "Import Blueprint");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.export", "Export Blueprint");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.parsing", "Parsing...");

            // Blueprint Table messages
            translationBuilder.add("message.tuanzis_mod.blueprint_table.preview_success", "Preview parsed successfully, ghost is ready.");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.parse_fail", "File parsing failed, please check the file format!");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.import_success", "Blueprint imported successfully!");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.export_success", "Blueprint exported to: %s");
            translationBuilder.add("message.tuanzis_mod.blueprint_table.export_fail", "Export failed, please check filesystem permissions!");

            translationBuilder.add("message.tuanzis_mod.blueprint.pos1_set", "Pos 1 set to: %s, %s, %s");
            translationBuilder.add("message.tuanzis_mod.blueprint.pos2_set", "Pos 2 set to: %s, %s, %s");
            translationBuilder.add("message.tuanzis_mod.blueprint.dim_mismatch", "Both coordinates must be in the same dimension!");
            translationBuilder.add("message.tuanzis_mod.blueprint.confirm_btn", "[Confirm Construction]");
            translationBuilder.add("message.tuanzis_mod.blueprint.confirm_prompt", "Region selected, click here");
            translationBuilder.add("message.tuanzis_mod.blueprint.cleared", "Cleared coordinates.");
            translationBuilder.add("message.tuanzis_mod.blueprint.invalid", "This blueprint contains no valid structure data!");
            translationBuilder.add("message.tuanzis_mod.blueprint.ghost_placed", "Ghost preview placed at base: %s, %s, %s");
            translationBuilder.add("message.tuanzis_mod.blueprint.ghost_cleared", "Cleared ghost preview.");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.size", "Size: %s x %s x %s");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.blocks", "Total Blocks: %s");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.ghost_active", "Ghost active at base: %s, %s, %s");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.empty", "Empty Structure Blueprint");

            // Keybindings English translations
            translationBuilder.add("key.tuanzis_mod.blueprint_toggle_ghost", "Show/Hide Ghost Preview");
            translationBuilder.add("key.tuanzis_mod.blueprint_open_controller", "Open Ghost Controller Panel");
            translationBuilder.add("key.tuanzis_mod.blueprint_rotate", "Rotate Ghost Preview");
            translationBuilder.add("key.tuanzis_mod.blueprint_mirror", "Mirror Ghost Preview");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_north", "Shift Ghost North");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_south", "Shift Ghost South");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_west", "Shift Ghost West");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_east", "Shift Ghost East");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_up", "Shift Ghost Up");
            translationBuilder.add("key.tuanzis_mod.blueprint_move_down", "Shift Ghost Down");

            // Blueprint Cannon & Table GUI translations
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.fuel_status", "Fuel: %d/64");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.no_blueprint", "No Blueprint");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.fuel_insufficient", "Insufficient Fuel!");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.block_missing", "Missing Blocks!");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.running", "Running");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.paused", "Paused");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.terminated", "Terminated");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.status_prefix", "Status: %s");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.destroy", "Destroy");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.drop", "Drop");
            translationBuilder.add("gui.tuanzis_mod.blueprint_cannon.backpack", "Backpack");

            translationBuilder.add("gui.tuanzis_mod.blueprint_table.import_btn", "Import");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.export_btn", "Export");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.preview_btn", "Preview");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.cancel_btn", "Cancel");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.title", "Blueprint Table");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.backpack", "Backpack");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.saved_blueprints", "Saved Blueprints");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.size_format", "Size: %s x %s x %s");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.total_blocks_format", "%d Blocks Total");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.refresh", "Refresh");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.open_folder_btn", "Folder");
            translationBuilder.add("gui.tuanzis_mod.blueprint_table.open_folder_tooltip", "Open blueprint folder (schematics)");

            // 3D Blueprint Inspector GUI
            translationBuilder.add("gui.tuanzis_mod.blueprint_inspector.title", "3D Blueprint Inspector");
            translationBuilder.add("gui.tuanzis_mod.inspector.search_hint", "Search block name or ID...");
            translationBuilder.add("gui.tuanzis_mod.inspector.project_world", "Project to World");
            translationBuilder.add("gui.tuanzis_mod.inspector.clear_ghost", "Clear Ghost");
            translationBuilder.add("gui.tuanzis_mod.inspector.back", "Back");
            translationBuilder.add("gui.tuanzis_mod.inspector.sort", "Sort");
            translationBuilder.add("gui.tuanzis_mod.inspector.mode_single", "Single Layer");
            translationBuilder.add("gui.tuanzis_mod.inspector.mode_all", "Cumulative");
            translationBuilder.add("gui.tuanzis_mod.inspector.block_list_title", "Block List (Double-click to Replace)");
            translationBuilder.add("gui.tuanzis_mod.inspector.list_item_hint", "Left-click to highlight | Double-click to replace block");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_title", "Replace Blueprint Block");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_confirm", "Confirm");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_recolor", "Change Color");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_cancel", "Cancel");
            translationBuilder.add("gui.tuanzis_mod.inspector.color_picker_title", "Select Replacement Color");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_select_hint", "Select target block");
            translationBuilder.add("gui.tuanzis_mod.inspector.replace_click_select", "Left-click to select this block");
            translationBuilder.add("gui.tuanzis_mod.inspector.tab_all_blocks", "All Blocks");
            translationBuilder.add("gui.tuanzis_mod.inspector.special_air", "Air (Clear Block)");
            translationBuilder.add("gui.tuanzis_mod.inspector.special_water_source", "Water (Source)");
            translationBuilder.add("gui.tuanzis_mod.inspector.special_lava_source", "Lava (Source)");

            // Entity capture Tooltip
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.entities", "Contains Entities (Count: %s):");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.entity_entry", "  - %s [Relative: %.1f, %.1f, %.1f]");
            translationBuilder.add("tooltip.tuanzis_mod.blueprint.entities_more", "  ... and %s more entities (Hold Shift to show all)");

            translationBuilder.add("message.tuanzis_mod.blueprint.not_holding", "Must hold a blank blueprint!");
            translationBuilder.add("message.tuanzis_mod.blueprint.no_points", "No coordinates set yet!");
            translationBuilder.add("message.tuanzis_mod.blueprint.incomplete_points", "Incomplete coordinates! Set both corners before confirming.");
            translationBuilder.add("message.tuanzis_mod.blueprint.too_large", "Selected region too large! Volume limit is 262,144 blocks.");
            translationBuilder.add("message.tuanzis_mod.blueprint.record_success", "Successfully recorded %s x %s x %s region to structure blueprint!");
            translationBuilder.add("message.tuanzis_mod.blueprint.direct_placed", "Placed blueprint structure directly at ghost position (%s blocks, %s entities).");
            translationBuilder.add("message.tuanzis_mod.blueprint.no_permission", "Only Creative mode server administrators can perform this action!");
            translationBuilder.add("message.tuanzis_mod.blueprint.no_active_ghost", "No active blueprint ghost found!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_invalid", "Invalid block replacement request!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_same_block", "Target block is the same as the source block!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_same_color", "Target block has the same color as the source block!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_multiblock_to_single", "Cannot replace multi-block [%s] with single block [%s]!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_single_to_multiblock", "Cannot replace single block [%s] with multi-block [%s]!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_multiblock_mismatch", "Multi-block [%s] and [%s] have incompatible parts and cannot be replaced!");
            translationBuilder.add("message.tuanzis_mod.blueprint.replace_success", "Replaced [%s] with [%s] in blueprint (%s blocks replaced)");

            translationBuilder.add("jei.tuanzis_mod.compressed_build_slurry.description", "【Compressed Build Slurry】\nHigh-energy fuel used to power the Blueprint Cannon. Each slurry provides durability for placing or breaking 64 blocks.\n\n§eCrafting Recipe (Yields 3):§r\nShaped: Row 1 = Gunpowder x3; Row 2 = Gunpowder, Lava Bucket, Gunpowder; Row 3 = Lava Bucket, Gunpowder, Lava Bucket (returns empty buckets).");
            translationBuilder.add("jei.tuanzis_mod.blank_blueprint.description", "【Blank Blueprint】\nUsed to record existing structures in the world.\n\n§eUsage:\n1. Hold and right-click two corner blocks.\n2. Click §e[Confirm Construction]§r in chat to compile the region. Consumes one Blank Blueprint.\n3. Shift + Right-click air to clear selected corners.\n\n§eCrafting Recipe (Yields 1):§r\nShaped: Row 1 = Paper x3; Row 2 = Light Blue Dye, Paper, Light Blue Dye; Row 3 = Stick in center.");
            translationBuilder.add("jei.tuanzis_mod.structure_blueprint.description", "【Structure Blueprint】\nContains the recorded three-dimensional block layouts.\n\n§eUsage:\n1. Right-click ground to place a 0.4 alpha transparent ghost preview. Right-click again to clear.\n2. Press V to toggle visibility. Press G to open the offset controller.\n3. Shortcut keys: R to rotate, F to mirror. Ctrl + Arrows to shift offset, PageUp/PageDown to adjust height.\n4. Creative Admin Direct Place: When in Creative mode as a server admin, the Ghost Controller Panel provides a \"Place Building\" button to place the structure directly at the ghost position.");
            translationBuilder.add("jei.tuanzis_mod.blueprint_cannon.description", "【Blueprint Cannon】\nAn automated block placing machine that automatically builds a structure based on a Blueprint.\n\n§eUsage:\n1. Place down the cannon, insert a recorded Structure Blueprint.\n2. Put Compressed Build Slurry into the fuel slot. The cannon processes at 5 ticks/block. Free in creative mode.\n3. The cannon scans chests, barrels, and shulkers within 5 blocks recursively (up to 3 levels deep) to consume items.\n4. GUI provides options to start, pause, terminate, toggle block destruction, and toggle exact NBT checks.\n5. Can be temporarily placed inside Canvas Space (including an 8-block outer buffer) to auto-build within Canvas bounds while skipping and warning about out-of-bounds or restricted targets; collect it before exiting.");
            translationBuilder.add("jei.tuanzis_mod.blueprint_table.description", "【Blueprint Table】\nControls import/export between external files and blueprints.\n\n§eUsage:\n1. Export: Place a recorded Structure Blueprint in the left slot and click export. Outputs a `.litematic` file in `schematics/` (matching Litematica).\n2. Import: Put `.litematic` or `.schem` files in `schematics/`. Insert a Blank Blueprint in the right slot, click import to write data.\n3. Open Folder: Click the Folder button on the right side of the GUI to quickly open the `schematics/` directory.\n4. 3D Preview: Inspect the structure in full 3D from the Blueprint Inspector.\n5. Canvas Space Support: Can be temporarily placed inside Canvas Space (including an 8-block outer buffer) without saving into voxels; collect it before exiting.\n\n§eCrafting Recipe (Yields 1):§r\nShaped: Row 1 = Brush, Blank Blueprint, Book and Quill; Rows 2 & 3 = Any Planks on left and right sides (center empty).");

            // Rift Scar English translations
            translationBuilder.add(ModItems.RIFT_SCAR, "Fractured Void Scar");
            translationBuilder.add("item.tuanzis_mod.rift_scar.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.rift_scar.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.1", "Appearance: §aIntangible");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.2", "Appearance: §eRipple");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.3", "Appearance: §6Corrosion");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.4", "Appearance: §cDecaying");
            translationBuilder.add("item.tuanzis_mod.rift_scar.status.5", "Appearance: §4Echo");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.1", "§7Freshly drawn from the void, the edge is intangible and flawless.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.2", "§7Void ripples emerge on the spine, making the cutting path slightly sluggish.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.3", "§7Cracks spread like a spiderweb, and the blade is translucent purple.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.4", "§7Structure fluctuates violently, shedding fine void dust with every slash.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.desc.5", "§7Almost completely transparent, leaving only a shadow outline that dissipates at a touch.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.1", "§8In the rift of nothingness at the outer edge of the End, an End Knight fused");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.2", "§8their own shadow with shattered dragon breath fragments to forge this blade.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.3", "§8It senses the lack of armor on enemies, and once the target is defenseless,");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.4", "§8the blade pierces reality to directly tear the soul.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.lore.5", "§8It is said the void echo within the sword craves every perfect cut.");
            translationBuilder.add("item.tuanzis_mod.rift_scar.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.rift_scar.description", "A void sword forged by an End Knight. Comes with +0.25 Sweeping Damage Ratio. Deals 175% damage when the target has 0 armor. Random wear appearance on birth.\n\n§eRepair & Maintenance:§r\nCan be repaired in an anvil using §bEcho Shards§r.");

            // Bee Sting Echo translations
            translationBuilder.add(ModItems.BEE_STING_ECHO, "Bee Sting Echo");
            translationBuilder.add(ModStatusEffects.BEE_POISON.value(), "Bee Poison");
            translationBuilder.add(ModStatusEffects.BEE_POISON_COOLDOWN.value(), "Bee Poison Cooldown");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.1", "Appearance: §aFirst Vibration");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.2", "Appearance: §eSlight Fatigue");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.3", "Appearance: §6Worn Scratches");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.4", "Appearance: §cDecaying Buzz");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.status.5", "Appearance: §4Echoing Empty Hive");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.1", "§7The blade is as thin as a cicada's wing, showing a translucent amber-gold color with a dense hexagonal grid pattern. Gold trail left in midair.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.2", "§7Amber-gold fades to opaque honey color. Hexagonal blade pattern has some breaks, guard wing has radial cracks.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.3", "§7The blade shows a matte old-honey color, overall dim. The blade edge has tiny jagged notches, one guard wing is perforated.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.4", "§7Opaque dark brown color. The blade surface is full of weathered pores. Blade patterns completely disappear, replaced by unordered cracks.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.desc.5", "§7The blade is charred black, covered in blue-purple burn stains. The blade is full of holes, and the guard is just charred frames.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.1", "§8In the legend of a forgotten bee-whisperer, this blade was forged from the queen bee's last stinger.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.2", "§8When the hive fell and the colony died, the queen injected her unspent sting into a piece of common iron.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.3", "§8Every wielder feels a slight constant vibration in their palm—not the sword shaking, but it following the ancient rhythm.");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.lore.4", "§8It drags opponents into a rhythm of endless pain in high-speed clashes, until they find too many wounds to bandage.");
            translationBuilder.add("death.attack.tuanzis_mod.bee_sting_explosion", "%s was destroyed by detonating bee poison");
            translationBuilder.add("death.attack.tuanzis_mod.bee_sting_explosion.player", "%s was terminated by the detonated bee poison in a battle with %s");
            translationBuilder.add("item.tuanzis_mod.bee_sting_echo.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.bee_sting_echo.description", "A thin blade forged from the queen bee's last stinger. Extremely fast attack speed and poison accumulation.\n\n§eRepair & Maintenance:§r\nCan be repaired in an anvil using §bHoneycomb Blocks§r.");

            // Void Resonance translations
            translationBuilder.add("enchantment.tuanzis_mod.void_resonance", "Void Resonance");
            translationBuilder.add("jei.tuanzis_mod.void_resonance.description", "Void Resonance: Max Level V. When attacking a target with 0 armor, increases attack damage by (0.8 * level) * (attack speed / base weapon damage). Works identically on all weapons. Exclusive with other normalization enchantments.");

            // Steel Barrier & Steel Shield Gift translations
            translationBuilder.add(ModItems.STEEL_BARRIER, "Steel Barrier");
            translationBuilder.add(ModStatusEffects.STEEL_SHIELD.value(), "Steel Shield");
            translationBuilder.add("enchantment.tuanzis_mod.steel_shield_gift", "Gift of the Shield");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.1", "Appearance: §aPristine Forged");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.2", "Appearance: §eFirst Battle");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.3", "Appearance: §6Spreading Cracks");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.4", "Appearance: §cMottled Rampart");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.status.5", "Appearance: §4Near Ruined Shield");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.1", "§7The blade is clean and reflective, with steel shield runes flowing constantly, radiating a sturdy metallic luster.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.2", "§7The edge is slightly rolled, and the protection inscription glows with hot forged cyan light.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.3", "§7Fine hairline cracks appear on the guard, and the steel shield inside the spine hums softly.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.4", "§7Mottled and scarred blade, full of cracks, each recording the guard's unyielding spirit.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.desc.5", "§7Runes flicker and fracture, and the steel shield phantom is thin as a wing, about to fade.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.1", "§8The remnant sword of the last wall defender. Though he fell, his will remains.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.2", "§8A smith forged the knight's soul and his broken shield into the blade spine.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.3", "§8When swinging it, a phantom steel shield wraps the wielder, impenetrable.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.lore.4", "§8Just like back then, he stood as a shield, never retreating a single step.");
            translationBuilder.add("item.tuanzis_mod.steel_barrier.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.steel_barrier.description", "The sword of the last wall defender. Every hit grants a stacking Steel Shield effect (max 5 layers), each layer giving +2 armor. On expiration, layers decay one by one every 5 seconds.");
            translationBuilder.add("jei.tuanzis_mod.steel_shield_gift.description", "Gift of the Shield: Max Level IV. Grants +0.5 armor per level. When wielder's armor exceeds 20, each point of overflow armor increases attack damage by 0.0625/0.125/0.1875/0.25 point.");

            // Star Rift Blade & Gap Verdict translations
            translationBuilder.add(ModItems.STAR_RIFT_BLADE, "Star Rift Blade");
            translationBuilder.add(ModStatusEffects.STAR_RIFT.value(), "Star Rift");
            translationBuilder.add(ModStatusEffects.GAP_VERDICT_COOLDOWN.value(), "Gap Verdict Cooldown");
            translationBuilder.add("enchantment.tuanzis_mod.gap_verdict", "Gap Verdict");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.1", "Appearance: §aStarlight Bloom");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.2", "Appearance: §eDeviated Traces");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.3", "Appearance: §6Mottled Gaps");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.4", "Appearance: §cPeeling Stardust");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.status.5", "Appearance: §4Fading Embers");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.1", "§7The blade edge is intact, the star rift clear and radiant.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.2", "§7Fine hairline scratches spread along the rift.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.3", "§7The rift flickers intermittently with frayed fuzzy edges.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.4", "§7The spine is eroded, stardust flakes continuously flaking off.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.desc.5", "§7The rift is nearly closed, leaving only a faint shimmer.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.1", "§8Forged from fallen star shards and an old stargazer blade,");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.2", "§8sealing an unclosable stellar rift within its spine.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.3", "§8Its first strike only leaves a crack; the second slice cuts along the rift.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.lore.4", "§8Only continuous pressure on a single prey tears the rift open; against multiple targets, it is merely a decent light blade.");
            translationBuilder.add("item.tuanzis_mod.star_rift_blade.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.star_rift_blade.description", "Star Rift Blade: Base damage 7.0, speed 1.6. First hit applies Star Rift for 4s without bonus damage. Successive hits on rifted targets deal +20% base damage (1.4) and refresh duration.");
            translationBuilder.add("jei.tuanzis_mod.gap_verdict.description", "Gap Verdict: Max Level IV. When hitting targets without Star Rift, applies it for 4s (4s cooldown). When hitting rifted targets: +5%*lvl speed and +2%*lvl damage if rift is from weapon; +0.75%*lvl if from other sources. Halved if weapon speed > 1.6 or damage > 7.0.");

            // Earth Pile Hammer & Pervading Vibration translations
            translationBuilder.add(ModItems.EARTH_PILE_HAMMER, "Earth Pile Hammer");
            translationBuilder.add(ModStatusEffects.EARTH_PULSE_SLOW.value(), "Earth Pulse Slow");
            translationBuilder.add(ModStatusEffects.EARTH_ECHO.value(), "Earth Echo");
            translationBuilder.add(ModStatusEffects.PERVADING_VIBRATION.value(), "Pervading Vibration");
            translationBuilder.add("enchantment.tuanzis_mod.pervading_vibration", "Pervading Vibration");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.1", "Appearance: §aPristine Astral Inlay");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.2", "Appearance: §eMicro-fractured Base");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.3", "Appearance: §6Leyline Instability");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.4", "Appearance: §cExposed Core");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.status.5", "Appearance: §4Dying Aftershock");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.1", "§7Intact stellar pattern with a clear, resonant impact tone.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.2", "§7Hairline cracks around edges, slightly muffled aftershocks.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.3", "§7Darkened core with chaotic harmonic noise in shockwaves.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.4", "§7Outer shell peeled off, throwing sparks upon impact.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.desc.5", "§7Cracks tear through the entire head; each swing feels like the last.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.lore.1", "§8Forged from fragments of a stellar core and blackstone foundation.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.lore.2", "§8It favors patience over rapid strikes, demanding the wielder await the earth's echo and strike when cooldown is full.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.lore.3", "§8Each strike drives tremors into bedrock; even as the core is laid bare, aftershocks answer those who stand their ground.");
            translationBuilder.add("item.tuanzis_mod.earth_pile_hammer.shift_hint", "§7[Hold Shift for details & lore]");

            String earthPileHammerJeiDescEn = "Earth Pile Hammer: Base damage 16.0, attack speed 0.8.\n\nPile Smash: Attacks with cooldown >= 80% deal 100% damage and trigger a 2.5-block radius shockwave dealing 35% damage to up to 3 nearby enemies and slowing them by 20% for 1.5s (10% for bosses). Attacks with cooldown < 80% deal only 65% damage and inflict Slowness I on the user for 0.5s.\n\nEarth Echo: Remaining still for 2s after a Pile Smash grants +10% cooldown recovery speed for the next attack (latched for 5s, consumed upon next swing).\n\nRepair with Crying Obsidian in an anvil.";
            translationBuilder.add("jei.tuanzis_mod.earth_pile_hammer.description", earthPileHammerJeiDescEn);

            String pervadingVibrationJeiDescEn = "Pervading Vibration: Max Level V. Normalized exclusive enchantment. When attacking with cooldown >= 80%, grants 5 stacks of Pervading Vibration for 4s and applies full bonus immediately. Attacks with cooldown < 80% apply prior stacks, then add 1 stack (max 5) for 4s. Each stack grants +0.24 * Level attack damage. For weapons with attack speed > 1.0, each stack is only 17.5% effective.";
            translationBuilder.add("jei.tuanzis_mod.pervading_vibration.description", pervadingVibrationJeiDescEn);

            // Scully Shard & Resonance Pulse translations
            translationBuilder.add(ModItems.SCULLY_SHARD, "Scully Shard");
            translationBuilder.add(ModStatusEffects.RESONANCE.value(), "Resonance");
            translationBuilder.add("enchantment.tuanzis_mod.resonance_pulse", "Resonance Pulse");
            translationBuilder.add("item.tuanzis_mod.scully_shard.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.scully_shard.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.1", "Appearance: §aPristine Echo");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.2", "Appearance: §eFaint Resonance");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.3", "Appearance: §6Pulsing Fracture");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.4", "Appearance: §cDecaying Wail");
            translationBuilder.add("item.tuanzis_mod.scully_shard.status.5", "Appearance: §4Silent Remnant");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.1", "§7The blade is as clear as deep-space crystal, with a slow-flowing cyan nebula mist inside. Crystallized echo fragments on the guard glow softly with white-blue pulses.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.2", "§7Fine silver hairline cracks appear on the transparent blade, slightly dimming its luster. The nebula flows faster and irregularly. Tiny dark spots appear on the guard fragments.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.3", "§7Internal cracks interweave into a web. Dark purple turbulence mixes into the cyan mist. Guard pulses are dim, irregular, and briefly turn off.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.4", "§7The blade is cloudy and black, with only small teal cracks still glowing. Guard fragments are broken at the edges, and corrosion spreads like mold.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.desc.5", "§7The blade is almost entirely covered by dark fissures, with only thread-like glow lines left. The guard is heavily ruined, and its glow has vanished.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.1", "§8Forged from deep sculk core fragments and crystallized echo remnants found in the deep dark.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.2", "§8It captures and amplifies micro-vibrations in the air, creating an indelible resonance with the target's soul.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.3", "§8When the resonance breaks, the pent-up sonic waves tear through enemy defenses in a sudden supersonic burst.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.lore.4", "§8However, the sculk energy ruthlessly corrodes the blade, leaving only a silent remnant.");
            translationBuilder.add("item.tuanzis_mod.scully_shard.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.scully_shard.description", "A sculk-energy blade from the deep dark. Deals extra armor-penetrating sonic damage to resonated targets. Even when worn down to a Silent Remnant (Stage V), it remains fully functional without breaking.");
            translationBuilder.add("jei.tuanzis_mod.resonance_pulse.description", "Enchantment for swords. Grants a chance to apply Resonance on hit, and triggers a sonic boom dealing armor-penetrating damage to nearby enemies when attacking a resonated target.");

            String tideCleaverJeiDescEn = "【Tide Cleaver】\nAn exotic weapon condensed with ocean energy, featuring a unique \"Tide Beat\" passive and wear mechanism.\n\n" +
                    "§eTide Beat:§r\n" +
                    "1. §bOn-Beat Window§r: Attack cooldown is between §a80% and 100%§r, or within §e0.2 seconds (4 ticks)§r after fully charged. Attacking during this window is an \"On-Beat Attack\", granting 1 layer of Tide Charge (up to 5), each layer providing §a+2% Melee Damage§r.\n" +
                    "2. §bOff-Beat Attack§r: Attacking when cooldown is below §c80%§r reduces damage by §c15%§r and loses 1 layer of charge.\n" +
                    "3. §bNormal Attack§r: Attacking more than 0.2 seconds after fully charged has no damage modifier and does not change charge layers.\n\n" +
                    "§ePassive Effects:§r\n" +
                    "1. §bTide Erosion§r: When holding §a>= 2 layers§r of charge, melee attacks apply Tide Erosion to the target for 2 seconds, dealing §c1 magic damage per second§r.\n" +
                    "2. §bSurging Burst§r: Upon reaching 5 layers of charge, the next On-Beat Attack deals §c3.0 armor-penetrating magic damage§r, resetting charge to 1. Cooldown: §e7 seconds§r.\n\n" +
                    "§eRepair & Maintenance:§r\n" +
                    "Can be repaired with the §bHeart of the Sea§r in an anvil.";
            translationBuilder.add(ModItems.TIDE_CLEAVER, "Tide Cleaver");
            translationBuilder.add(ModStatusEffects.TIDE_EROSION.value(), "Tide Erosion");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.1", "Appearance: §aBlade of Eternal Waves");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.2", "Appearance: §eBay Aftermath");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.3", "Appearance: §6Reef Undercurrent");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.4", "Appearance: §cLow Tide Fissure");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.status.5", "Appearance: §4Dead Heart of Dried Tide");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.1", "§7The blade exhibits a perfect gradient from deep-sea cobalt to shallow-sea teal, with shifting pearlescent luster. The Heart of the Sea in the guard is full and clear, liquid energy waxing and waning smoothly. No scratches on the blade.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.2", "§7Tiny signs of wear appear at the blade edge. The gradient color softens and pearlescence decreases. The Heart of the Sea is still full, but tiny dark ripple marks appear occasionally.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.3", "§7Visible scratches appear on the blade, and the edge is slightly rolled. The overall tone shifts to gray-blue, eroded by undercurrents. Flocculent turbidity appears inside the Heart of the Sea, disrupting energy flow.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.4", "§7Fissures expand on the blade, with chipped edges. The gradient coat peels off significantly, exposing dark metal underneath. The Heart of the Sea surface cracks, and energy leaks as faint sparks.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.desc.5", "§7Severe structural fractures across the blade, held together only by residual magic. The Heart of the Sea is completely dim, almost static, leaving only a tiny spark of light.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.1", "§8Condenses the tide power under full moon and the heart of the abyss.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.2", "§8Every swing flows like the tide, following an unspeakable rhythm.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.3", "§8Attack in perfect beat, and the surging waves will breach enemy lines.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.lore.4", "§8But if the rhythm breaks, the out-of-control currents will backlash and ruin the blade.");
            translationBuilder.add("item.tuanzis_mod.tide_cleaver.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.tide_cleaver.description", tideCleaverJeiDescEn);

            // Pulse Resonance Sword English translations
            String pulseResonanceSwordDescEn = "[Pulse Resonance Sword]\n" +
                    "A mechanical relic forged in the deepest ruins of the Redstone Institute by a forgotten mechanist using brass gears and pulse coils. The blade was not designed to cut, but to conduct.\n\n" +
                    "§eAttributes:§r\n" +
                    "1. §aBase Attack Damage§r: 6.\n" +
                    "2. §aAttack Speed§r: 2.5.\n" +
                    "3. §aBase DPS§r: 6 × 2.5 = 15.0.\n\n" +
                    "§ePulse Charging Passive:§r\n" +
                    "1. Each successful melee attack automatically adds 1 stack of \"Pulse\" to the internal capacitor (cannot accumulate capacitor pulses when attack charge is < 80%).\n" +
                    "2. Upon reaching 3 stacks, the next attack unleashes an additional §cPulse Shock§r dealing 50% base attack damage (3 extra damage) to the primary target, resetting pulse stacks to 0.\n" +
                    "3. Provides a rhythmic, rapid-strike burst combat cadence.\n\n" +
                    "§eWear & Appearance Mechanics:§r\n" +
                    "Wear value (0-1) is permanently determined upon creation. Features five appearance tiers (Coil Calibrated, Capacitor Leaking, Gear Lagging, Insulation Damaged, Core Meltdown) with dynamic smooth gradient rendering and pitch-shifting sound effects.\n\n" +
                    "§eRepair & Maintenance:§r\n" +
                    "Can be repaired in an anvil using §bAmethyst Blocks§r.";
            translationBuilder.add(ModItems.PULSE_RESONANCE_SWORD, "Pulse Resonance Sword");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.wear", "Wear Value: %s");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.unidentified", "§7[Unidentified Wear]");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.pulse_info", "§bInternal Capacitor Pulse: %s §7/ 3");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.1", "Appearance: §aCoil Calibrated");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.2", "Appearance: §eCapacitor Leaking");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.3", "Appearance: §6Gear Lagging");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.4", "Appearance: §cInsulation Damaged");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.status.5", "Appearance: §4Core Meltdown");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.1", "§7Capacitor charge and discharge are perfectly synchronized with zero noise. Pristine brass gears mesh smoothly, and pulse coils pulse with pure cyan arc.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.2", "§7Minor scratches on casing, occasional pulse interference. Brass luster slightly faded with subtle harmonic noise.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.3", "§7Transmission mechanism experiences slight lag, introducing a noticeable delay when striking. Oxidized brass with intermittent energy surges.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.4", "§7Frequent current leakage with crackling sounds around the blade. Stripped insulation and exposed coils throwing chaotic sparks.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.desc.5", "§7Disordered pulses, overheated coils, on the verge of permanent shutdown. Charred frame with glowing red-hot meltdown core.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.1", "§8Forged in the deepest ruins of the Redstone Institute by a forgotten mechanist, using brass gears and pulse coils.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.2", "§8The blade was not made to cut, but to conduct. Every strike charges its internal capacitor.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.3", "§8After three strikes, the overloaded current erupts into a lethal electric arc.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.lore.4", "§8The rhythmic whir of machinery is the immortal spark of lost technology.");
            translationBuilder.add("item.tuanzis_mod.pulse_resonance_sword.shift_hint", "§7[Hold Shift for details & lore]");
            translationBuilder.add("jei.tuanzis_mod.pulse_resonance_sword.description", pulseResonanceSwordDescEn);

            // Overload Protocol English translations
            translationBuilder.add("enchantment.tuanzis_mod.overload_protocol", "Overload Protocol");
            String overloadProtocolJeiDescEn = "[Overload Protocol Enchantment]\n" +
                    "Max Level V. A Normalization Combat Enchantment applicable to melee weapons and tools.\n\n" +
                    "§eMechanics:§r\n" +
                    "1. Attacks have a §b(5% + 5% × Level)§r chance to stack 1 \"Pulse\" layer on the weapon (identical to the Pulse Resonance Sword, max 3 stacks; cannot accumulate capacitor pulses when attack charge is < 80%; when applied to the Pulse Resonance Sword, removes the chance-based pulse gain and retains guaranteed 1-stack gain).\n" +
                    "2. Upon reaching 3 stacks, the next melee attack deals extra §cElectric Shock Damage§r: base fixed damage equal to §eBase Weapon Damage × (10% + 5% × Level)§r plus §a+0.85 damage per level§r (stacks with the intrinsic +3.0 electric damage if equipped on the Pulse Resonance Sword), resetting pulse stacks to 0.\n" +
                    "3. Effective on all weapons and tools, not bound to any specific weapon, and not restricted by combat environment.\n\n" +
                    "§eExclusion:§r\n" +
                    "Mutually exclusive with other Normalization enchantments.";
            translationBuilder.add("jei.tuanzis_mod.overload_protocol.description", overloadProtocolJeiDescEn);

            // Ancient Scroll - Blood Leech English translations
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_blood_leech", "Ancient Scroll - Blood Leech");
            String bloodLeechJeiDescEn = "[Ancient Scroll - Blood Leech]\n" +
                    "A forbidden blood-forging art preserved in ancient tomes. Max Level IV. Applicable to: Swords, Axes.\n\n" +
                    "§eCore Effect:§r\n" +
                    "When dealing melee damage, restores health based on the final damage dealt:\n" +
                    "§aHeal Amount = Damage Dealt × (5% + 5% × Level)§r\n" +
                    "- §bLevel I§r: Restores §a10%§r of damage dealt\n" +
                    "- §bLevel II§r: Restores §a15%§r of damage dealt\n" +
                    "- §bLevel III§r: Restores §a20%§r of damage dealt\n" +
                    "- §bLevel IV§r: Restores §a25%§r of damage dealt\n\n" +
                    "§eAcquisition & Ancient Scroll Rules:§r\n" +
                    "1. §bEnchanting Table Only§r: Ancient Scroll enchantments can only appear in the Enchanting Table. Cannot be obtained via villager trades, loot chests, or mob spawns.\n" +
                    "2. §bLevel 30 Requirement§r: Strictly requires an enchanting table level of §630 or higher§r (Slot 3 with 15 bookshelves) to appear.\n" +
                    "3. §bInitial Level Cap§r: Only §eLevel I§r can ever be rolled directly from the Enchanting Table.\n" +
                    "4. §bAnvil Upgrades§r: Higher tiers (up to Level IV) must be combined and upgraded using an Anvil.";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_blood_leech.description", bloodLeechJeiDescEn);

            // Ancient Scroll - Metal Cleaver English translations
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_metal_cutter", "Ancient Scroll - Metal Cleaver");
            String metalCutterJeiDescEn = "[Ancient Scroll - Metal Cleaver]\n" +
                    "An ancient martial art etched in forgotten tomes that cleaves through solid plate. Max Level IV. Applicable to: Swords, Axes.\n\n" +
                    "§eCore Effect:§r\n" +
                    "Melee damage ignores §c(10 + 5 × Level)%§r of target's armor value:\n" +
                    "- §bLevel I§r: Ignores §c15%§r of armor value\n" +
                    "- §bLevel II§r: Ignores §c20%§r of armor value\n" +
                    "- §bLevel III§r: Ignores §c25%§r of armor value\n" +
                    "- §bLevel IV§r: Ignores §c30%§r of armor value\n\n" +
                    "§eAcquisition & Ancient Scroll Rules:§r\n" +
                    "1. §bEnchanting Table Only§r: Ancient Scroll enchantments can only appear in the Enchanting Table. Cannot be obtained via villager trades, loot chests, or mob spawns.\n" +
                    "2. §bLevel 30 Requirement§r: Strictly requires an enchanting table level of §630 or higher§r (Slot 3 with 15 bookshelves) to appear.\n" +
                    "3. §bInitial Level Cap§r: Only §eLevel I§r can ever be rolled directly from the Enchanting Table.\n" +
                    "4. §bAnvil Upgrades§r: Higher tiers (up to Level IV) must be combined and upgraded using an Anvil.";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_metal_cutter.description", metalCutterJeiDescEn);

            // Ancient Scroll - Hide Piercer English translations
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_leather_piercer", "Ancient Scroll - Hide Piercer");
            String leatherPiercerJeiDescEn = "[Ancient Scroll - Hide Piercer]\n" +
                    "An ancient marksmanship doctrine recorded in archaic scrolls that pierces heavy armor. Max Level IV. Applicable to: Bows, Crossbows.\n\n" +
                    "§eCore Effect:§r\n" +
                    "Ranged projectile damage ignores §c(10 + 5 × Level)%§r of target's armor value:\n" +
                    "- §bLevel I§r: Ignores §c15%§r of armor value\n" +
                    "- §bLevel II§r: Ignores §c20%§r of armor value\n" +
                    "- §bLevel III§r: Ignores §c25%§r of armor value\n" +
                    "- §bLevel IV§r: Ignores §c30%§r of armor value\n\n" +
                    "§eAcquisition & Ancient Scroll Rules:§r\n" +
                    "1. §bEnchanting Table Only§r: Ancient Scroll enchantments can only appear in the Enchanting Table. Cannot be obtained via villager trades, loot chests, or mob spawns.\n" +
                    "2. §bLevel 30 Requirement§r: Strictly requires an enchanting table level of §630 or higher§r (Slot 3 with 15 bookshelves) to appear.\n" +
                    "3. §bInitial Level Cap§r: Only §eLevel I§r can ever be rolled directly from the Enchanting Table.\n" +
                    "4. §bAnvil Upgrades§r: Higher tiers (up to Level IV) must be combined and upgraded using an Anvil.";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_leather_piercer.description", leatherPiercerJeiDescEn);

            // Weather Enchantments: Rain Blade
            translationBuilder.add("enchantment.tuanzis_mod.rain_blade", "Rain Blade");
            String rainBladeJeiDescEn = "[Rain Blade]\n" +
                    "A blade enchantment that channels the deep torrential power of Xuanming. Max Level V. Applicable to: Swords, Axes.\n" +
                    "Mutually exclusive with Frost Blade, Thunder Blade, and Sun Blade.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bRain Empowerment§r: When present in rainy weather, increases attacks by §a+(Level × 1.15 + 1)§r bonus base damage:\n" +
                    "   - §bLevel I§r: §a+2.15§r bonus base damage\n" +
                    "   - §bLevel II§r: §a+3.30§r bonus base damage\n" +
                    "   - §bLevel III§r: §a+4.45§r bonus base damage\n" +
                    "   - §bLevel IV§r: §a+5.60§r bonus base damage\n" +
                    "   - §bLevel V§r: §a+6.75§r bonus base damage\n" +
                    "2. §cDry Penalty§r: When not in rainy weather, decreases base damage by §c-(0.1625 × (6 - Level))§r:\n" +
                    "   - §bLevel I§r: §c-0.8125§r base damage reduction\n" +
                    "   - §bLevel II§r: §c-0.6500§r base damage reduction\n" +
                    "   - §bLevel III§r: §c-0.4875§r base damage reduction\n" +
                    "   - §bLevel IV§r: §c-0.3250§r base damage reduction\n" +
                    "   - §bLevel V§r: §c-0.1625§r base damage reduction\n\n" +
                    "§eAcquisition:§r\n" +
                    "Can be obtained from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.rain_blade.description", rainBladeJeiDescEn);

            // Weather Enchantments: Frost Blade
            translationBuilder.add("enchantment.tuanzis_mod.frost_blade", "Frost Blade");
            String frostBladeJeiDescEn = "[Frost Blade]\n" +
                    "A blade enchantment that channels the bitter chill of Qingnu. Max Level V. Applicable to: Swords, Axes.\n" +
                    "Mutually exclusive with Rain Blade, Thunder Blade, and Sun Blade.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bSnow Empowerment§r: When present in snowy weather, increases attacks by §a+(Level × 1.15 + 1)§r bonus base damage:\n" +
                    "   - §bLevel I§r: §a+2.15§r bonus base damage\n" +
                    "   - §bLevel II§r: §a+3.30§r bonus base damage\n" +
                    "   - §bLevel III§r: §a+4.45§r bonus base damage\n" +
                    "   - §bLevel IV§r: §a+5.60§r bonus base damage\n" +
                    "   - §bLevel V§r: §a+6.75§r bonus base damage\n" +
                    "2. §cThaw Penalty§r: When not in snowy weather, decreases base damage by §c-(0.1625 × (6 - Level))§r:\n" +
                    "   - §bLevel I§r: §c-0.8125§r base damage reduction\n" +
                    "   - §bLevel II§r: §c-0.6500§r base damage reduction\n" +
                    "   - §bLevel III§r: §c-0.4875§r base damage reduction\n" +
                    "   - §bLevel IV§r: §c-0.3250§r base damage reduction\n" +
                    "   - §bLevel V§r: §c-0.1625§r base damage reduction\n\n" +
                    "§eAcquisition:§r\n" +
                    "Can be obtained from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.frost_blade.description", frostBladeJeiDescEn);

            // Weather Enchantments: Thunder Blade
            translationBuilder.add("enchantment.tuanzis_mod.thunder_blade", "Thunder Blade");
            String thunderBladeJeiDescEn = "[Thunder Blade]\n" +
                    "A blade enchantment that channels the roaring wrath of Thunder God. Max Level V. Applicable to: Swords, Axes.\n" +
                    "Mutually exclusive with Rain Blade, Frost Blade, and Sun Blade.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bThunder Empowerment§r: When present in thunderstorm or thundersnow weather, increases attacks by §a+(Level × 1.45 + 1)§r bonus base damage:\n" +
                    "   - §bLevel I§r: §a+2.45§r bonus base damage\n" +
                    "   - §bLevel II§r: §a+3.90§r bonus base damage\n" +
                    "   - §bLevel III§r: §a+5.35§r bonus base damage\n" +
                    "   - §bLevel IV§r: §a+6.80§r bonus base damage\n" +
                    "   - §bLevel V§r: §a+8.25§r bonus base damage\n" +
                    "2. §cCalm Penalty§r: When not in thunderstorm/thundersnow weather, decreases base damage by §c-(0.1825 × (6 - Level))§r:\n" +
                    "   - §bLevel I§r: §c-0.9125§r base damage reduction\n" +
                    "   - §bLevel II§r: §c-0.7300§r base damage reduction\n" +
                    "   - §bLevel III§r: §c-0.5475§r base damage reduction\n" +
                    "   - §bLevel IV§r: §c-0.3650§r base damage reduction\n" +
                    "   - §bLevel V§r: §c-0.1825§r base damage reduction\n\n" +
                    "§eAcquisition:§r\n" +
                    "Can be obtained from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.thunder_blade.description", thunderBladeJeiDescEn);

            // Weather Enchantments: Sun Blade
            translationBuilder.add("enchantment.tuanzis_mod.sun_blade", "Sun Blade");
            String sunBladeJeiDescEn = "[Sun Blade]\n" +
                    "A blade enchantment that channels the blazing radiance of the Golden Crow Sun. Max Level V. Applicable to: Swords, Axes.\n" +
                    "Mutually exclusive with Rain Blade, Frost Blade, and Thunder Blade.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bSun Empowerment§r: When present in clear weather (including dry biomes, the Nether, and the End), increases attacks by §a+(Level × 1.15 + 1)§r bonus base damage:\n" +
                    "   - §bLevel I§r: §a+2.15§r bonus base damage\n" +
                    "   - §bLevel II§r: §a+3.30§r bonus base damage\n" +
                    "   - §bLevel III§r: §a+4.45§r bonus base damage\n" +
                    "   - §bLevel IV§r: §a+5.60§r bonus base damage\n" +
                    "   - §bLevel V§r: §a+6.75§r bonus base damage\n" +
                    "2. §cStorm Penalty§r: When not in clear weather (in rain or snow), decreases base damage by §c-(0.1625 × (6 - Level))§r:\n" +
                    "   - §bLevel I§r: §c-0.8125§r base damage reduction\n" +
                    "   - §bLevel II§r: §c-0.6500§r base damage reduction\n" +
                    "   - §bLevel III§r: §c-0.4875§r base damage reduction\n" +
                    "   - §bLevel IV§r: §c-0.3250§r base damage reduction\n" +
                    "   - §bLevel V§r: §c-0.1625§r base damage reduction\n\n" +
                    "§eAcquisition:§r\n" +
                    "Can be obtained from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.sun_blade.description", sunBladeJeiDescEn);

            // Day Blade & Night Blade English translations
            translationBuilder.add("enchantment.tuanzis_mod.day_blade", "Day Blade");
            String dayBladeJeiDescEn = "[Day Blade]\n" +
                    "A blade enchantment that channels the radiant solar power of Xihe. Max Level V. Applicable to: Swords, Axes.\n" +
                    "Mutually exclusive with Night Blade.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bSolar Empowerment§r: When present in daytime (0 - 12000 ticks in dimensions with day-night cycle), increases base damage by §a+(Level × 0.675 + 0.2)§r:\n" +
                    "   - §bLevel I§r: §a+0.875§r bonus base damage\n" +
                    "   - §bLevel II§r: §a+1.550§r bonus base damage\n" +
                    "   - §bLevel III§r: §a+2.225§r bonus base damage\n" +
                    "   - §bLevel IV§r: §a+2.900§r bonus base damage\n" +
                    "   - §bLevel V§r: §a+3.575§r bonus base damage\n" +
                    "2. §7Non-Daytime State§r: When not in daytime (night or dimensions without day-night cycle), weapons deal normal damage without bonus.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Rare enchantment, obtainable from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.day_blade.description", dayBladeJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.night_blade", "Night Blade");
            String nightBladeJeiDescEn = "[Night Blade]\n" +
                    "A blade enchantment that channels the mysterious lunar grace of Wangshu. Max Level V. Applicable to: Swords, Axes.\n" +
                    "Mutually exclusive with Day Blade.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bLunar Empowerment§r: When present in nighttime (12000 - 24000 ticks in dimensions with day-night cycle), increases base damage by §a+(Level × 0.675 + 0.2)§r:\n" +
                    "   - §bLevel I§r: §a+0.875§r bonus base damage\n" +
                    "   - §bLevel II§r: §a+1.550§r bonus base damage\n" +
                    "   - §bLevel III§r: §a+2.225§r bonus base damage\n" +
                    "   - §bLevel IV§r: §a+2.900§r bonus base damage\n" +
                    "   - §bLevel V§r: §a+3.575§r bonus base damage\n" +
                    "2. §7Non-Nighttime State§r: When not in nighttime (day or dimensions without day-night cycle), weapons deal normal damage without bonus.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Rare enchantment, obtainable from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.night_blade.description", nightBladeJeiDescEn);

            // Ranger Reload
            translationBuilder.add("enchantment.tuanzis_mod.ranger_reload", "Ranger's Quick Reload");
            String rangerReloadJeiDescEn = "[Ranger's Quick Reload]\n" +
                    "A specialized marksman enchantment for crossbows that grants fluid agility and swift maneuvers. Max Level I. Applicable to: Crossbows.\n" +
                    "Fully compatible and coexistent with all crossbow enchantments (including Quick Charge, Multishot, Piercing, etc.).\n\n" +
                    "§eCore Mechanics:§r\n" +
                    "1. §bPenalty Removed§r: Completely eliminates the movement slowdown penalty while loading the crossbow (restoring full 100% movement speed). Players can move and sprint freely while loading.\n" +
                    "2. §bSprint Speed Boost Window§r: For §a2.5 seconds§r after loading completes, the player gains an explosive §eSpeed II§r sprint boost (+40% movement speed) and dynamically activates sprint.\n" +
                    "3. §bContinuous Sprinting§r: Firing the crossbow within this 2.5s window will §anever interrupt sprinting state§r, empowering seamless hit-and-run mobile archery tactics.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Rare enchantment, obtainable from Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.ranger_reload.description", rangerReloadJeiDescEn);

            // Ancient Scroll - Reserved Chamber
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_reserved_chamber", "Ancient Scroll - Reserved Chamber");
            String reservedChamberJeiDescEn = "[Ancient Scroll - Reserved Chamber]\n" +
                    "A forgotten crossbow chamber technique recorded in the ancient scrolls. Max Level IV. Applicable to: Crossbows.\n" +
                    "Mutually exclusive with Quick Charge, Multishot, and Ranger's Quick Reload.\n\n" +
                    "§eCore Mechanics:§r\n" +
                    "1. §bBurst Continuous Fire§r: Load once to fire continuously §a(Level + 1) times§r (2 shots at Lv.I, 3 at Lv.II, 4 at Lv.III, 5 at Lv.IV) without reloading between shots.\n" +
                    "2. §bSubsequent Shot Falloff§r: The first arrow deals full (100%) damage. Every subsequent arrow deals reduced damage by §c(60 - 10 × Level)%§r:\n" +
                    "   - §bLevel I§r: Subsequent damage reduced by §c50%§r\n" +
                    "   - §bLevel II§r: Subsequent damage reduced by §c40%§r\n" +
                    "   - §bLevel III§r: Subsequent damage reduced by §c30%§r\n" +
                    "   - §bLevel IV§r: Subsequent damage reduced by §c20%§r\n" +
                    "   (Subsequent ammo is intangible, and damage falloff is unified through DamageCalculator)\n" +
                    "3. §bExtended Charge Time§r: Loading requires additional chamber preparation, increasing pull time by §e(1 + 0.25 × Level) seconds§r (+1.25s at Lv.I, +2.00s at Lv.IV).\n\n" +
                    "§eAcquisition & Ancient Scroll Rules:§r\n" +
                    "1. §bEnchanting Table Only§r: Ancient scrolls can only naturally generate in Enchanting Tables, not from villager trades or loot chests.\n" +
                    "2. §bLevel Requirement§r: Requires Enchanting Table Level §630 or above§r (Tier 3 with 15 bookshelves) to appear.\n" +
                    "3. §bInitial Level Cap§r: Only §eLevel 1§r can be obtained directly from Enchanting Tables.\n" +
                    "4. §bAnvil Upgrades§r: Must be upgraded up to Level IV by combining items or books on an anvil.";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_reserved_chamber.description", reservedChamberJeiDescEn);

            // Ancient Scroll - Standing Firm English translations
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_standing_firm", "Ancient Scroll - Standing Firm");
            String standingFirmJeiDescEn = "[Ancient Scroll - Standing Firm]\n" +
                    "An archaic defensive secret inscribed in ancient scrolls. Max Level V. Applicable to: Chestplates.\n\n" +
                    "§eCore Effect:§r\n" +
                    "When receiving lethal damage, has a §a(Level × 20%)§r chance to trigger protective evaluation (precedes Totem of Undying and Potions of Undying):\n" +
                    "- §bLevel I§r: §a20%§r trigger chance\n" +
                    "- §bLevel II§r: §a40%§r trigger chance\n" +
                    "- §bLevel III§r: §a60%§r trigger chance\n" +
                    "- §bLevel IV§r: §a80%§r trigger chance\n" +
                    "- §bLevel V§r: §a100%§r trigger chance\n\n" +
                    "§eExperience Cost & Survival Rules:§r\n" +
                    "1. §bLethal Excess Damage x§r: If the player has 10 HP and receives 20 damage, surviving with 1 HP incurs 9 damage and negates 11 excess damage (x = 11).\n" +
                    "2. §bExperience Cost E(x, y)§r: If total current experience points > E(x, y), consumes E experience points to nullify excess lethal damage, leaving the player with 1.0 HP alongside temporary invulnerability frames and custom visual/auditory effects.\n" +
                    "3. §bPriority§r: If evaluation fails or experience is insufficient, original damage proceeds to normal Totem of Undying or death processing.\n\n" +
                    "§eAcquisition & Ancient Scroll Rules:§r\n" +
                    "1. §bEnchanting Table Only§r: Ancient scrolls can only naturally generate in Enchanting Tables, not from villager trades or loot chests.\n" +
                    "2. §bLevel Requirement§r: Requires Enchanting Table Level §630 or above§r (Tier 3 with 15 bookshelves) to appear.\n" +
                    "3. §bInitial Level Cap§r: Only §eLevel 1§r can be obtained directly from Enchanting Tables.\n" +
                    "4. §bAnvil Upgrades§r: Must be upgraded up to Level V by combining items or books on an anvil.";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_standing_firm.description", standingFirmJeiDescEn);
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.advanced_header", "§d[Ancient Scroll - Standing Firm]§r");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.block_chance", "§7- Cheat-Death Chance: §a%s%%");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.block_damage", "§7- Max Blockable Lethal Damage: §e+%s HP");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_standing_firm.insufficient_xp", "§7- Max Blockable Lethal Damage: §c0.0 HP (Insufficient XP)");

            // Ancient Scroll - Seasoned
            translationBuilder.add("enchantment.tuanzis_mod.ancient_scroll_seasoned", "Ancient Scroll - Seasoned");
            String seasonedJeiDescEn = "[Ancient Scroll - Seasoned]\n" +
                    "An ancient scroll art of harvesting essence. Max Level: IV. Applicable to: Helmets only.\n\n" +
                    "§eCore Effect:§r\n" +
                    "When absorbing experience orbs, significantly boosts the amount of experience received:\n" +
                    "§7Boost formula: §a5% × Level + max(0, Level - 3) × 5%§r\n" +
                    "- §bLevel I§r: +§a5.0%§r experience gained\n" +
                    "- §bLevel II§r: +§a10.0%§r experience gained\n" +
                    "- §bLevel III§r: +§a15.0%§r experience gained\n" +
                    "- §bLevel IV§r: +§a25.0%§r experience gained\n\n" +
                    "§eCalculation Rules:§r\n" +
                    "1. §bActual Experience Formula§r: Base XP × (1 + 5% × Level + max(0, Level - 3) × 5%).\n" +
                    "   For example, absorbing an orb with 5 XP at Level IV yields 5 × (1 + 25%) = 6.25 XP.\n" +
                    "2. §bExpectation-Preserving Rounding§r: Fractional XP increments use stochastic rounding to preserve long-term mathematical expectations without rounding-down loss on small orbs.\n" +
                    "3. §bUniversal Benefit§r: Boosted XP fully applies to both Mending gear repairs and direct player experience bar growth.\n\n" +
                    "§eAcquisition & Ancient Scroll Rules:§r\n" +
                    "1. §bEnchanting Table Only§r: Ancient scrolls can only naturally generate in Enchanting Tables, not from villager trades or loot chests.\n" +
                    "2. §bLevel Requirement§r: Requires Enchanting Table Level §630 or above§r (Tier 3 with 15 bookshelves) to appear.\n" +
                    "3. §bInitial Level Cap§r: Only §eLevel 1§r can be obtained directly from Enchanting Tables.\n" +
                    "4. §bAnvil Upgrades§r: Must be upgraded up to Level IV by combining items or books on an anvil.";
            translationBuilder.add("jei.tuanzis_mod.ancient_scroll_seasoned.description", seasonedJeiDescEn);
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_seasoned.advanced_header", "§d[Ancient Scroll - Seasoned]§r");
            translationBuilder.add("tooltip.tuanzis_mod.ancient_scroll_seasoned.boost", "§7- Absorbed XP Boost: §a+%s%%");

            translationBuilder.add(ModStatusEffects.FLIGHT.value(), "Flight");
            translationBuilder.add(ModStatusEffects.UNDYING.value(), "Undying");
            translationBuilder.add(ModStatusEffects.TEARING.value(), "Tearing");
            translationBuilder.add("death.attack.tuanzis_mod.tearing", "%s bled to death from torn wounds");
            translationBuilder.add(ModItems.SCARECROW, "Scarecrow");
            translationBuilder.add(ModItems.DECOY_TOTEM, "Decoy Totem");
            translationBuilder.add("entity.tuanzis_mod.decoy", "Decoy Phantom");

            translationBuilder.add("jei.tuanzis_mod.smelting.description", "[Smelting Enchantment]\nSkip the hassle of returning home to use a furnace. When mining blocks that can be smelted, it directly drops the smelted result.\n\n§eFeatures:§r\n1. §bAuto-Smelt§r: Directly drops products when mining ores, logs, or other smeltable blocks.\n2. §bFull Compatibility§r: Perfectly compatible with §bFortune§r, allowing for increased drops.\n\n§eConstraints & Penalties:§r\n1. §bMutual Exclusion§r: Incompatible with §bSilk Touch§r.\n2. §bDurability Cost§r: Each smeltable block mined consumes §c1§r extra durability (total 2).\n\n§7Acquisition: Cannot be obtained from the enchantment table. A \"Treasure Enchantment\" found only in Nether Fortress/Desert Temple chests or through high-level Librarian trades (rare, 40-64 emeralds).");

            // Potion Translations
            translationBuilder.add("item.minecraft.potion.effect.flight", "Potion of Flight");
            translationBuilder.add("item.minecraft.splash_potion.effect.flight", "Splash Potion of Flight");
            translationBuilder.add("item.minecraft.lingering_potion.effect.flight", "Lingering Potion of Flight");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.flight", "Arrow of Flight");
            translationBuilder.add("item.minecraft.potion.effect.long_flight", "Potion of Flight (Extended)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_flight", "Splash Potion of Flight (Extended)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_flight", "Lingering Potion of Flight (Extended)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_flight", "Arrow of Flight (Extended)");

            translationBuilder.add("item.minecraft.potion.effect.undying", "Potion of Undying");
            translationBuilder.add("item.minecraft.splash_potion.effect.undying", "Splash Potion of Undying");
            translationBuilder.add("item.minecraft.lingering_potion.effect.undying", "Lingering Potion of Undying");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.undying", "Arrow of Undying");
            translationBuilder.add("item.minecraft.potion.effect.long_undying", "Potion of Undying (Extended)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_undying", "Splash Potion of Undying (Extended)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_undying", "Lingering Potion of Undying (Extended)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_undying", "Arrow of Undying (Extended)");
            translationBuilder.add("message.tuanzis_mod.flight_expiring", "§cWarning: Flight effect expires in %d seconds!§r");

            String spongeDesc = "[Rainbow Sponge: Advanced Customization Guide]\n" +
                    "The sponge acts as a 'Command Card'. Program it via Anvil naming, then merge with an item to apply styles.\n\n" +
                    "§n1. Programming Syntax (Naming)§r\n" +
                    "1. §bHex Colors§r: '#RRGGBB' (e.g. #FF5555). [Cost: 8]\n" +
                    "2. §bVanilla Styles§r: '&L' (e.g. &l Bold, &o Italic). [Cost: +4 per code]\n" +
                    "3. §bSplitting System§r: Use ',' (e.g. &c,&b). Styles apply char-by-char. [Cost: +2 per ',']\n" +
                    "4. §bSmart Gradient§r: '&qN#Start-#End'. N=Length. End optional. Smooth shift. [Cost: 8 per char]\n" +
                    "§7Note: Gradient codes (&q) show plain text; others show real color as demo.§r\n\n" +
                    "§n2. Applying Styles (Merging)§r\n" +
                    "1. §eNormal/Style Merge§r: 32 base + (Styles*16 + Commas*8).\n" +
                    "2. §eGradient Merge§r: 32 per character.\n" +
                    "3. §eReset Styles§r: Merge '&r' sponge to clear item's custom colors. [Cost: 16]";
            translationBuilder.add("jei.tuanzis_mod.rainbow_sponge.description", spongeDesc);

            translationBuilder.add("item.tuanzis_mod.yuris_revenge.jei.description", "[Yuri's Revenge]\nA tool imbued with mysterious power, capable of shattering indestructible bedrock at unprecedented speeds.\n\n§eFeatures:§r\n1. §bBedrock Breaker§r: The only tool that can mine and drop bedrock.\n2. §bExtreme Speed§r: Amazing destruction speed when facing bedrock.\n\n§7Note: It is nearly useless against any block other than bedrock.§r");
            translationBuilder.add("jei.tuanzis_mod.immortal_talisman.description", "[Immortal Talisman]\nA life-saving artifact. As long as it's in your inventory, death is no longer the end.\n\n§eEffects:§r\n1. §bKeep Inventory§r: Retain all items, armor, and experience upon death.\n2. §bSelf-Sacrifice§r: One talisman is consumed each time it saves you.\n\n§cWarning: If all talismans are consumed, death protection will fail!§r");
            translationBuilder.add("jei.tuanzis_mod.berserk_charm.description", "[Berserk Charm]\nA special charm that unleashes potential power under extreme conditions.\n\n§eTrigger Conditions:§r\n1. Must be equipped in the §boff-hand§r.\n2. Player health falls below §c30%§r.\n\n§eActivation Effects:§r\n1. Consumes §e1§r charm.\n2. Grants §6Strength II§r and §bSpeed II§r for 15 seconds.\n3. Enters a §e15-second cooldown§r to prevent multiple charms from being consumed rapidly if health remains low.");
            translationBuilder.add("jei.tuanzis_mod.compatibility.infinity_mending", "[Enchantment Compatibility]\n§bInfinity§r and §bMending§r are now compatible and can be applied to the same bow simultaneously.");
            translationBuilder.add("item.minecraft.warden_spawn_egg.jei.description", "[Warden]\nAn extremely dangerous creature that typically lurks within the Ancient Cities of the Deep Dark.\n\n§eReward Boost:§r\n1. §bXP Increase§r: Now drops §a275§r experience points when killed by a player or a tamed wolf (was 5).\n2. §bRare Drop§r: If a player deals more than §c50%§r of its max health as damage, it has a §a10%§r chance to drop a §6Soulbound§r enchanted book (affected by Looting, +2.5% per level).\n\n§7Tip: Even with the increased reward, it remains highly dangerous. Prepare thoroughly before engaging.§r");

            translationBuilder.add("jei.tuanzis_mod.experience.description", "[Experience Enchantment]\nIncreases the experience points gained from killing mobs.\n\n§eEffects:§r\n1. §bXP Boost§r: Each level increases experience gain by §a25%§r (rounded up).\n2. §bCondition§r: Only effective when killing mobs with the enchanted weapon in the main hand.\n3. §bScope§r: Effective against all mobs except players.\n\n§7Note: Max level is 4. Level 30 enchantment table can yield up to level 3. Level 4 requires anvil merging or special loot.§r");
            translationBuilder.add("jei.tuanzis_mod.warden_heart.description", "[Warden Heart]\nA core material obtained from defeating the Warden, containing its resilient life force and sonic energy.\n\n§eAcquisition:§r\n1. §bRare Drop:§r Defeating a Warden has a §a25%§r chance to drop it (affected by Looting, +10% probability per level).\n\n§eUsage:§r\n1. §bCrafting Ingredient:§r Combine with 3 §bEcho Shards§r and 1 §bStick§r to craft the powerful defensive weapon — §6Echo Breaker§r.\n2. §bEquipment Repair:§r Can be used to repair the §6Echo Breaker§r in an anvil.");
            translationBuilder.add("jei.tuanzis_mod.echo_breaker.description", "[Echo Breaker]\nAn ultimate defensive weapon forged using a Warden Heart and Echo Shards. It holds the mysterious power to resist and even deflect sonic damage.\n\n§ePassive Effects:§r\n1. §bSonic Absorption:§r Effective only when held in the main hand. Automatically §areduces Sonic Boom damage by 30%§r.\n\n§eActive Effects (Right-click):§r\n1. §bRestrictions:§r Right-click block can only be used when the §coffhand is empty§r.\n2. §bPerfect Block:§r Right-click to block for §e0.5 seconds§r. During blocking, grants §a100% immunity to Sonic Boom damage§r.\n3. §bSonic Deflection:§r Blocking a Sonic Boom perfectly deflects the sound wave back to its source, dealing §c15 true damage§r and applying §9strong knockback§r.\n4. §bDurability Cost:§r Each successful block consumes an extra §c3 durability points§r.\n5. §bCooldown Mechanics:§r Triggers a §c5.0-second§r cooldown on §cfailure§r (no damage blocked); triggers an §a8.0-second§r cooldown on §asuccess§r (perfectly deflected).\n\n§eRepair & Maintenance:§r\nCan be repaired in an anvil using a §bWarden Heart§r.");
            translationBuilder.add("enchantment.tuanzis_mod.chain_mining", "Chain Mining");
            translationBuilder.add("enchantment.tuanzis_mod.blood_rage", "Blood Rage");
            translationBuilder.add("enchantment.tuanzis_mod.berserker", "Berserker");
            translationBuilder.add("enchantment.tuanzis_mod.buzzing_rhythm", "Buzzing Rhythm");
            translationBuilder.add("effect.tuanzis_mod.blood_rage", "Blood Rage");
            translationBuilder.add("effect.tuanzis_mod.buzzing_rhythm", "Rhythm");
            translationBuilder.add("death.attack.tuanzis_mod.blood_rage_feedback", "%s died of Blood Rage backlash");
            translationBuilder.add("key.tuanzis_mod.chain_mining", "Chain Mining Activation");
            translationBuilder.add("key.category.tuanzis_mod", "Tuanzi's Mod");
            translationBuilder.add("key.category.minecraft.tuanzis_mod", "Tuanzi's Mod");
            translationBuilder.add("key.category.tuanzis_mod.tuanzis_mod", "Tuanzi's Mod");

            String chainDescEn = "[Chain Mining Enchantment]\n" +
                    "Hold the activation key while mining a block to instantly mine surrounding connected blocks of the same type.\n\n" +
                    "§eFeatures:§r\n" +
                    "1. §bVein Mining§r: Break a block to automatically break connected identical blocks and drop items normally.\n" +
                    "2. §bMining Limits§r: Level I mines up to 16 blocks, Level II up to 32, Level III up to 48, Level IV up to 64.\n\n" +
                    "§eConstraints & Penalties:§r\n" +
                    "1. §bDurability Cost§r: Each mined block consumes tool durability normally. If the tool breaks during chain mining, the chain will immediately and safely stop.\n" +
                    "2. §bHunger Cost§r: Each extra block mined adds §c0.25§r exhaustion. The exhaustion is accumulated and applied instantly to deduct your saturation and food level.\n\n" +
                    "§7Acquisition: Currently unavailable in survival mode; obtain via Creative Mode only.§r";
            translationBuilder.add("jei.tuanzis_mod.chain_mining.description", chainDescEn);

            String bloodRageDescEn = "[Blood Rage Enchantment]\n" +
                    "Turn battle frenzy into sheer destructive power. A truly double-edged sword.\n\n" +
                    "§eFeatures:§r\n" +
                    "1. §bKill Outbreak§r: Killing any mob grants \"Blood Rage\" buff for §e7 seconds§r.\n" +
                    "2. §bDamage Surge§r: During Blood Rage, player's attack damage is boosted by §a40%§r (multiplicative).\n\n" +
                    "§eCost & Backlash:§r\n" +
                    "1. §bDefense Collapse§r: During Blood Rage, all incoming damage is increased by §c30%§r (multiplicative).\n" +
                    "2. §bFateful Backlash§r: If no mobs are killed within 7 seconds to refresh the timer, natural expiration inflicts §c2 damage (1 heart)§r that bypasses armor and Protection enchantments.\n" +
                    "3. §bExclusion§r: Mutually exclusive with §bFire Aspect§r, but perfectly compatible with §bSharpness§r, §bSmite§r, and §bBane of Arthropods§r.\n\n" +
                    "§7Acquisition: Max level I. Obtainable via Enchanting Table, random loot, or Villager trades.§r";
            String berserkerDescEn = "[Berserker Enchantment]\n" +
                    "Convert your near-death crisis into a devastating counter-attack.\n\n" +
                    "§eFeatures:§r\n" +
                    "1. §bDesperate Rage§r: When wearing the enchanted chestplate, melee attack damage is boosted based on the proportion of lost health. For every 10% max health lost, melee damage increases by §a5% (Level I)§r or §a8% (Level II)§r. The boost reaches its cap when health falls below §c5%§r.\n" +
                    "2. §bReal-time Adjustment§r: When health is restored by healing, the damage bonus decreases in real-time.\n\n" +
                    "§eCost & Penalties:§r\n" +
                    "1. §bArmor Collapse§r: As a penalty, the chestplate's base armor value is reduced by §c35% (Level I)§r or §c30% (Level II)§r (meaning the chestplate still retains 65% or 70% of its base armor value. For example, a Diamond Chestplate with 8 base armor will only lose 2 points under Level II, still providing 6 armor points, instead of being reduced to only 30%).\n" +
                    "2. §bExclusion§r: Mutually exclusive with all protection enchantments including §bProtection§r, §bFire Protection§r, §bBlast Protection§r, §bProjectile Protection§r, and §bFeather Falling§r.\n\n" +
                    "§7Acquisition: Max level II. Obtainable via Enchanting Table (rare), random loot, or Villager trades.§r";
            translationBuilder.add("jei.tuanzis_mod.blood_rage.description", bloodRageDescEn);
            translationBuilder.add("jei.tuanzis_mod.berserker.description", berserkerDescEn);

            translationBuilder.add("hud.tuanzis_mod.chain_mining.active", "Chain Mining §aActive");
            translationBuilder.add("jei.tuanzis_mod.scarecrow.description", "[Scarecrow]\nA decorative item, also serving as the core component to craft the advanced defensive item — §bDecoy Totem§r.\n\n§eAcquisition:§r\n1. §bShapeless Crafting§r: Crafted using 1 Hay Block, 1 Stick, and 1 Carved Pumpkin.");
            translationBuilder.add("jei.tuanzis_mod.decoy_totem.description", "[Decoy Totem]\nAn extremely powerful strategic defense tool. Perfect for drawing enemy attention, creating safe windows for combat or escape.\n\n§eEffects & Mechanics:§r\n1. §bPhantom Spawn§r: Generates a player phantom lasting §e15 seconds§r, drawing agro from all mobs within §a10 blocks§r.\n2. §bPerfect Disguise§r: The phantom looks exactly like the player (skin, armor, and held items).\n3. §bData Inheritance§r: Inherits player's health and armor value at the moment of spawn.\n4. §bLifelike Behavior§r: Randomly walks, runs, and jumps. Upon taking damage, it instantly panics and sprints away with big jumps, fleeing the damage source!\n5. §bShatter Revenge§r: Drops nothing on death but shatters with a clay pot sound. It enrages mobs within §a10 blocks§r, granting them §cSpeed II§r for §e10 seconds§r.\n\n§eAcquisition:§r\n1. §bShaped Crafting§r: Top [Empty, Sculk Vein, Empty], Middle [Phantom Membrane, Scarecrow, Phantom Membrane], Bottom [Glowstone, Redstone, Glowstone].\n\n§7Note: Spawning triggers a §c15-second§r item cooldown.");

            // Trial Dummy English Translations
            translationBuilder.add(me.tuanzi.init.ModItems.TRIAL_DUMMY, "Trial Dummy");
            translationBuilder.add("entity.tuanzis_mod.trial_dummy", "Trial Dummy");
            translationBuilder.add("jei.tuanzis_mod.trial_dummy.description", "[Trial Dummy]\nA highly specialized helper tool used for testing damage output and DPS.\n\n§eRules:§r\n1. §bPlacement§r: Right-click to place on a solid block.\n2. §bRecovery§r: Shift + Right-click with empty hand to recover. Consumes 1 durability. Drop rate on zero durability: 0-2 sticks and 1 hay block. All worn armors safely drop on recovery!\n3. §bInvulnerability & Armor Inheritance§r: Immune to all environment damages (except Creative Player instant break). Right-click with any armor/weapon to swap and dress it. The dummy inherits all armor values, toughness, protection enchantments, and active effects to simulate a 100% real combat defense!\n4. §bWeapon & Projectile Protection§r: Attacking doesn't consume weapon durability or arrows.\n5. §bDPS Testing§r: Floating damage indicators, action bar real-time stats (Total Damage | DPS). Auto-archive on 4s idle. Right-click with empty hand to print ultra-detailed statistics in chat!");
            translationBuilder.add("hud.tuanzis_mod.trial_dummy.actionbar", "⚔ Total Damage: %s | DPS: %s");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.reset", "§c[Trial Dummy] Session ended. DPS stats archived and reset.");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.no_tests", "§6[Trial Dummy] No testing data found. Strike the dummy to start.");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.title_active", "============ §aTrial Dummy Stats (Active)§r ============");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.title_archive", "============ §6Trial Dummy Stats (Archived)§r ============");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.total_damage", "▶ Total Outgoing Damage: §e%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.max_damage", "▶ Maximum Single Strike: §e%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.hits", "▶ Valid Hits Count: §e%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.dps", "▶ Average DPS: §c%s§r");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.duration", "▶ Session Duration: §a%s§r seconds");
            translationBuilder.add("message.tuanzis_mod.trial_dummy.stats.footer", "================================================");

            // Villager Cage English Translations
            translationBuilder.add(ModItems.VILLAGER_CAGE, "Villager Cage");
            translationBuilder.add("item.tuanzis_mod.villager_cage.tooltip.empty", "§7Empty Cage");
            translationBuilder.add("item.tuanzis_mod.villager_cage.tooltip.filled", "§bContains: %s - %s (Level %d)");
            translationBuilder.add("message.tuanzis_mod.villager_cage.need_solid", "§cRequires a solid block surface to release the villager!");
            translationBuilder.add("message.tuanzis_mod.villager_cage.golem_aggro", "§cNearby protecting Iron Golems are now hostile!");
            translationBuilder.add("jei.tuanzis_mod.villager_cage.description",
                    "[Villager Cage]\nA mystical imprisonment device that seals a villager inside for cross-dimensional transport.\n\n" +
                            "§eCatching a Villager:§r\n" +
                            "1. Hold the cage in your §bmain hand§r and §bright-click a villager§r to capture it. Plays a soul sand sound with Ender particles.\n" +
                            "2. All villager data (profession/level/trades/name) is fully saved. The cage is §cdestroyed after use§r (one-time item).\n" +
                            "3. §cWarning§r: If an Iron Golem is actively protecting the villager, capturing it will make all Golems within §c16 blocks§r hostile!\n\n" +
                            "§eReleasing a Villager:§r\n" +
                            "1. §bSneak + Right-click§r a solid block surface to release. The villager spawns above the block with all data intact.\n" +
                            "2. The cage is consumed on release. If the target location has no solid ground or no space, release is denied with a message.\n" +
                            "3. An empty cage does nothing when sneaking and right-clicking.\n\n" +
                            "§eSpecial Notes:§r\n" +
                            "1. §bCross-dimensional transport§r: Villager data is stored in the item; release in any dimension.\n" +
                            "2. Trade lock state is preserved, but bed and job site bindings are cleared (must re-establish).\n\n" +
                            "§eCrafting:§r\nIron Ingot, Emerald Block, Iron Ingot\nIron Ingot, Soul Sand, Iron Ingot\nIron Ingot, Iron Ingot, Iron Ingot");

            // Soul Merchant Station English Translations
            translationBuilder.add(me.tuanzi.init.ModBlocks.SOUL_MERCHANT_STATION, "Soul Merchant Station");
            translationBuilder.add(me.tuanzi.init.ModBlocks.SOUL_MERCHANT_STATION.asItem(), "Soul Merchant Station");
            translationBuilder.add("item.tuanzis_mod.soul_merchant_station.tooltip", "Right-click to place. Import a villager for AI-free high-TPS trading.");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.imported", "§aVillager successfully imported!");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.no_villager", "§cNo villager currently residing in this station!");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.already_has_villager", "§cThis station already has a resident villager!");
            translationBuilder.add("message.tuanzis_mod.soul_merchant_station.extracted", "§aVillager successfully repackaged into the cage!");
            translationBuilder.add("jei.tuanzis_mod.soul_merchant_station.description",
                    "[Soul Merchant Station]\nA revolutionary AI-free, non-entity villager trading device. Highly optimizes server FPS/TPS while fully retains vanilla trading.\n\n" +
                            "§eFeatures:§r\n" +
                            "1. §bVillager Import§r: Right-click with a filled §bVillager Cage§r to import the villager. Consumes the cage, displaying a 3D rotating profession icon inside the cage.\n" +
                            "2. §bVillager Export§r: Sneak + Right-click with an §cempty Villager Cage§r to securely package the villager back, keeping the station intact.\n" +
                            "3. §bAI-Free Trading§r: Right-clicking opens the standard trading GUI. Experience, leveling, and trade locks are fully functional. The villager is 100% safe from harm.\n" +
                            "4. §bAuto-Restock§r: At dawn or waking up, if a matching, §bunoccupied job site block§r is adjacent (6 directions) to the station, locked trades will automatically restock.\n" +
                            "5. §bNaming Support§r: Use a §bName Tag§r on the station to rename it; the name appears at the top of the trading GUI.\n" +
                            "6. §bBlast Immunity§r: The block is completely immune to blast damages, offering permanent safety to the villager.");

            // Travelers Notebook English Translations
            translationBuilder.add(ModItems.TRAVELERS_NOTEBOOK, "Traveler's Notebook");
            translationBuilder.add(ModItems.TELEPORTATION_PAPER, "Teleportation Paper");
            translationBuilder.add(ModItems.SIGNPOST_RUNE, "Signpost Rune");

            translationBuilder.add("item.tuanzis_mod.travelers_notebook.tooltip.energy", "⏣ Energy: %d/%d");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.unbound", "§8[Unbound]§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.bind_hint", "§7Shift+Right-click to bind current location§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.bound", "§a[Bound]§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.dimension", "§7Dimension: %s§r");
            translationBuilder.add("item.tuanzis_mod.signpost_rune.tooltip.coords", "§7Coords: X: %s, Y: %s, Z: %s§r");

            translationBuilder.add("message.tuanzis_mod.signpost_rune.bound", "§aLocation successfully bound!§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.insufficient_energy", "§cTraveler's Notebook: Insufficient Energy§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.interrupted", "§cTeleportation Interrupted§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.starting", "§dChannelling teleportation... Stand still for 3 seconds§r");
            translationBuilder.add("message.tuanzis_mod.travelers_notebook.cooldown", "§cCooldown... %.1f seconds remaining§r");

            translationBuilder.add("container.tuanzis_mod.travelers_notebook", "Traveler's Notebook Storage");

            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.teleport", "Teleport");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.energy_status", "⏣ Energy: %d/64");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.empty_slots", "Please put bound Signpost Runes inside the storage to mark destinations.");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.select_hint", "Select a bound Signpost Rune on the left to begin teleportation.");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.dim_label", "Dimension: %s");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.energy_cost", "Energy Cost: %d");
            translationBuilder.add("gui.tuanzis_mod.travelers_notebook.no_energy_warning", "Out of Energy");

            // Dimension translations
            translationBuilder.add("dimension.minecraft.overworld", "Overworld");
            translationBuilder.add("dimension.minecraft.the_nether", "The Nether");
            translationBuilder.add("dimension.minecraft.the_end", "The End");

            translationBuilder.add("jei.tuanzis_mod.travelers_notebook.description", "[Traveler's Notebook]\nA notebook woven from void energy that allows players to teleport across coordinates.\n\n§eUsage:§r\n1. §bRight-click§r: Open book-style teleport interface. Select a bound rune and press teleport.\n2. §bSneak + Right-click§r: Open internal storage (3x9, 27 slots).\n\n§eCharging & Storage:§r\n1. The very first slot (Slot 0) is reserved for §eFuel§r. Place §bTeleportation Paper§r inside; it automatically consumes them on GUI close to charge the notebook. 1 paper = 1 energy point, cap 64.\n2. The remaining 26 slots only accept bound §bSignpost Runes§r.\n3. The notebook cannot be enchanted or repaired.\n\n§eTeleport Rules:§r\n1. §bIntra-dimension§r teleport costs §a1§r energy. §bCross-dimension§r teleport costs §a2§r energy.\n2. Teleportation requires §e3s channelling§r. Taking damage or moving will cancel the teleport.\n3. Intradimension cooldown is 3s. Crossdimension cooldown is 5s.\n\n§cWarning:§r\nIf the notebook entity is destroyed in the world (e.g. lava, fire, explosion), all stored contents will drop!");
            translationBuilder.add("jei.tuanzis_mod.teleportation_paper.description", "[Teleportation Paper]\nA parchment infused with faint Ender energy.\n\n§eUsage:§r\nUsed solely as fuel. Place it in the fuel slot (Slot 0) of the §bTraveler's Notebook§r storage; it will be consumed to charge the notebook when the GUI is closed.");
            translationBuilder.add("jei.tuanzis_mod.signpost_rune.description", "[Signpost Rune]\nA runic slate used to lock and store dimensional coordinate data.\n\n§eUsage:§r\n1. §bBinding Locations§r: Right-click while holding it anywhere in the world to bind the current location and dimension. Plays a ringing chime sound.\n2. §bCustom Naming§r: You can rename bound runes in an §bAnvil§r. The custom name will be displayed in the §bTraveler's Notebook§r destination list.\n\n§7Note: Runes are non-stackable. Only bound runes can be placed in the notebook's destination slots.");

            // Potion Translations
            translationBuilder.add("item.minecraft.potion.effect.adrenaline", "Potion of Adrenaline");
            translationBuilder.add("item.minecraft.splash_potion.effect.adrenaline", "Splash Potion of Adrenaline");
            translationBuilder.add("item.minecraft.lingering_potion.effect.adrenaline", "Lingering Potion of Adrenaline");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.adrenaline", "Arrow of Adrenaline");

            translationBuilder.add("item.minecraft.potion.effect.adrenaline_ii", "Potion of Adrenaline II");
            translationBuilder.add("item.minecraft.splash_potion.effect.adrenaline_ii", "Splash Potion of Adrenaline II");
            translationBuilder.add("item.minecraft.lingering_potion.effect.adrenaline_ii", "Lingering Potion of Adrenaline II");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.adrenaline_ii", "Arrow of Adrenaline II");

            translationBuilder.add("item.minecraft.potion.effect.long_adrenaline", "Potion of Adrenaline (Extended)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_adrenaline", "Splash Potion of Adrenaline (Extended)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_adrenaline", "Lingering Potion of Adrenaline (Extended)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_adrenaline", "Arrow of Adrenaline (Extended)");

            translationBuilder.add("jei.tuanzis_mod.adrenaline_potion.description", "[Potion of Adrenaline]\nA powerful potion that instantly unleashes potential, boosting attack speed and movement speed at the cost of a severe overdraw backlash.\n\n§eDrink Effects:§r\n1. §bExtreme Boost:§r Attack Speed is increased by §a15% * Level§r, and Movement Speed is increased by §a7.5% * Level§r.\n2. §bDurability:§r Normal version lasts 45 seconds, Strong (II) version lasts 30 seconds, and Extended version lasts 1 min 30 seconds.\n\n§eOverdraw & Penalties:§r\n1. §bMilk Immunity:§r The overdraw effect §ecannot be cleared by milk§r. If it remains when the Adrenaline buff ends, the overdraw side effects are triggered.\n2. §bSide Effects:§r Grants §c30 seconds of Weakness I + Mining Fatigue I§r per overdraw level.\n3. §bStacking Rule:§r Drinking while overdrawn §6stacks both the overdraw level and its duration§r. Each additional drink raises the overdraw level by 1 (max level IV), and the final side effect duration stacks linearly (30s for Level I, 60s for II, 90s for III, 120s for IV).");

            // Purifying & Desperate Stand Potion Translations
            translationBuilder.add(ModStatusEffects.PURIFYING_PULSE.value(), "Purifying Pulse");
            translationBuilder.add(ModStatusEffects.DESPERATE_STAND.value(), "Desperate Stand");

            translationBuilder.add("item.minecraft.potion.effect.purifying", "Potion of Purifying");
            translationBuilder.add("item.minecraft.splash_potion.effect.purifying", "Splash Potion of Purifying");
            translationBuilder.add("item.minecraft.lingering_potion.effect.purifying", "Lingering Potion of Purifying");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.purifying", "Arrow of Purifying");

            translationBuilder.add("item.minecraft.potion.effect.long_purifying", "Potion of Purifying (Extended)");
            translationBuilder.add("item.minecraft.splash_potion.effect.long_purifying", "Splash Potion of Purifying (Extended)");
            translationBuilder.add("item.minecraft.lingering_potion.effect.long_purifying", "Lingering Potion of Purifying (Extended)");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.long_purifying", "Arrow of Purifying (Extended)");

            translationBuilder.add("item.minecraft.potion.effect.desperate_stand", "Potion of Desperate Stand");
            translationBuilder.add("item.minecraft.splash_potion.effect.desperate_stand", "Splash Potion of Desperate Stand");
            translationBuilder.add("item.minecraft.lingering_potion.effect.desperate_stand", "Lingering Potion of Desperate Stand");
            translationBuilder.add("item.minecraft.tipped_arrow.effect.desperate_stand", "Arrow of Desperate Stand");

            translationBuilder.add("death.attack.tuanzis_mod.desperate_stand", "%1$s succumbed to deferred trauma after Desperate Stand");
            translationBuilder.add("death.attack.tuanzis_mod.desperate_stand.player", "%1$s succumbed to deferred trauma from Desperate Stand while fighting %2$s");
            translationBuilder.add("hud.tuanzis_mod.trauma_bar", "Trauma %s | %ss");

            translationBuilder.add("jei.tuanzis_mod.purifying_potion.description", "[Potion of Purifying]\nA cleansing potion that continuously purges harmful effects while preserving beneficial buffs.\n\n§eStatus Effect - Purifying Pulse:§r\n1. §bInstant Cleanse:§r Immediately removes all §amilk-clearable harmful status effects§r upon application while keeping beneficial and neutral effects.\n2. §bPeriodic Purge:§r Normal lasts 45s, Extended lasts 90s. Automatically removes 1 active harmful effect every §e5 seconds§r.\n3. §bDebuff Reduction:§r Newly acquired milk-clearable harmful effects have their duration reduced by §a-50%§r while active.\n4. §cRestrictions:§r Cannot remove Adrenaline Overdraw or non-effect mechanics such as Boss Overheat gauges.");
            translationBuilder.add("jei.tuanzis_mod.desperate_stand_potion.description", "[Potion of Desperate Stand]\nA high-risk combat potion that defers incoming damage as Trauma and lets you pay off the debt through kills (30s, no extended variant).\n\n§eStatus Effect - Desperate Stand:§r\n1. §bDamage Deferral:§r Incoming damage is not deducted immediately; instead, it accumulates as §fTrauma§r.\n2. §bKill Reduction:§r Each hostile mob killed reduces Trauma by §a10% of the mob's max health§r.\n3. §bMelee Boost:§r Deals §a+10% melee damage§r while active.\n4. §bFinal Settlement:§r 1 tick after the effect ends (even if cleared early), remaining Trauma > 0 deals equal §ctrue damage§r (bypasses armor, resistance, and absorption; can be lethal, though Totems/Undying still trigger).\n5. §bTrauma HUD:§r Displays white heart containers and countdown above the health bar, configurable when overlapping other hotbar HUDs.");

            String wolfCommandDescEn = "[Wolf Command]\n" +
                    "A charm that bestows infinite power and vitality to tamed wolves.\n\n" +
                    "§eEquipped Effects (Must be in off-hand):§r\n" +
                    "1. §bHealth Boost§r: All your tamed wolves gain an extra §a+4§r max health.\n" +
                    "2. §bTearing Claws§r: Wolves' attacks have a §a15%§r chance to inflict the §cTearing§r status effect for 8 seconds. If the target is already torn, refreshes the duration and increases the effect level by 1 (up to level 4).\n" +
                    "3. §bUndying Battle-will§r: Tamed wolves will not die upon taking fatal damage. Instead, they enter a §e5-second invulnerable rage mode§r (attack frequency doubled, movement and attack damage boosted), and then collapse while consuming 1 durability point of the charm.\n\n" +
                    "§eDowned State:§r\n" +
                    "The downed wolf cannot move, cannot attack, is immune to all environmental/normal damage, and cannot be leashed. Feed it §eRotten Flesh 10 times§r to fully revive it with full health!\n\n" +
                    "§eStatus Effect - Tearing:§r\n" +
                    "Ticks every 0.5s (10 ticks). If the entity moves during this tick, it takes §c0.5 * Level§r magic damage; otherwise, nothing happens.\n\n" +
                    "§cNote: The charm cannot be repaired. Maximum durability is 3, maximum stack size is 1.§r";
            translationBuilder.add("jei.tuanzis_mod.wolf_command.description", wolfCommandDescEn);

            String seekingArrowDescEn = "[Seeking Arrow Enchantment]\n" +
                    "A treasure-grade enchantment exclusively for Crossbows. Imbues fired arrows with unique projectile self-correction capabilities.\n\n" +
                    "§eEffects:§r\n" +
                    "1. §bTarget Highlighting§r: While holding a loaded Seeking Arrow crossbow, the targeted living entity glows brightly (glowing outline is visible only to the shooter in client-side).\n" +
                    "2. §bTrajectory Correction§r: Once fired, after 0.5 seconds (10 ticks), the arrow performs a one-time trajectory self-correction (up to 30 degrees) towards either the highlighted entity or the target coordinates. Prioritizes entities!\n\n" +
                    "§eConstraints \u0026 Restrictions:§r\n" +
                    "1. §bOne-time Correction§r: Each arrow corrects its trajectory exactly once; it cannot perform large sweeping turns in mid-air.\n" +
                    "2. §bMovement Prediction§r: Features movement prediction logic based on the target's current velocity (extrapolating its position 0.5 seconds later), but does not track acceleration or change in direction (if the target changes direction after correction, the arrow will still miss).\n" +
                    "3. §bMutual Exclusion§r: Incompatible with §bMultishot§r.\n\n" +
                    "§7Acquisition: A \"Treasure Enchantment\". Cannot be obtained via the Enchanting Table or Librarian trades. Found only in loot chests in dungeons or fortresses.";
            translationBuilder.add("jei.tuanzis_mod.seeking_arrow.description", seekingArrowDescEn);
            translationBuilder.add("enchantment.tuanzis_mod.seeking_arrow", "Seeking Arrow");

            // Shuriken and Nether Stew English translations
            translationBuilder.add(ModItems.SHURIKEN, "Shuriken");
            translationBuilder.add(ModStatusEffects.SHURIKEN_STUCK.value(), "Shuriken Stuck");

            String shurikenDescEn = "[Shuriken]\n" +
                    "A lightweight and extremely fast ranged throwing weapon.\n\n" +
                    "§eSpecial Throwing:§r\n" +
                    "1. §bRapid Normal Throw§r: Deals 4 damage. Flying speed is 1.5 times that of an arrow without any gravity drop. Single right-click has a 0.2s throwing cooldown.\n" +
                    "2. §bSneak Fan-Out Burst§r: Hold Sneak (Shift) + Right-click to consume 3 shurikens and launch 3 shurikens in a forward fan arc. Each shuriken calculates damage independently. Triggers a 0.6s overall cooldown after the burst.\n\n" +
                    "§eShuriken Stuck Status Effect:§r\n" +
                    "1. §bMovement Penalty§r: Hits have a 20% chance to apply the \"Shuriken Stuck\" debuff. Each stuck shuriken reduces movement speed by -10%, stacking up to 3 times (max -30% speed).\n" +
                    "2. §bDuration Refresh§r: Hitting the target again refreshes the duration of all currently stuck shurikens back to 8 seconds.\n" +
                    "3. §bItem Drop§r: If not refreshed within 8s, stuck shurikens automatically detach and drop at the target's feet as collectible items.\n" +
                    "4. §bPVP Counterplay§r: When a player is stuck, taking damage has a 15% chance, and swinging a weapon has a 10% chance to shake off 1 shuriken prematurely.";
            translationBuilder.add("jei.tuanzis_mod.shuriken.description", shurikenDescEn);

            translationBuilder.add(ModItems.NETHER_STEW, "Nether Stew");
            translationBuilder.add(ModStatusEffects.HELL_FIRE.value(), "Hell Fire");
            translationBuilder.add(ModStatusEffects.BLAZING_HUNGER.value(), "Blazing Hunger");
            translationBuilder.add(ModStatusEffects.HYDROPHOBIA.value(), "Hydrophobia");
            translationBuilder.add("death.attack.tuanzis_mod.hydrophobia", "%s was vaporized by water");

            String netherStewDescEn = "[Nether Stew]\n" +
                    "A demonic, spicy stew distilled from Hellfire crimson and warped funguses. Stackable up to 64, returns an empty bowl after eating. Consuming grants the player three double-edged status effects lasting 1 min 30 seconds:\n\n" +
                    "§ePositive Effect - Hell Fire:§r\n" +
                    "1. Grants complete immunity to fire and lava damage.\n" +
                    "2. Melee attacks have a 60% chance to ignite the target for 2s.\n" +
                    "3. Dealing melee damage to burning targets gains a flat +1 damage bonus.\n\n" +
                    "§cNegative Effect 1 - Blazing Hunger:§r\n" +
                    "Doubles the depletion speed of the player's hunger and saturation.\n\n" +
                    "§cNegative Effect 2 - Hydrophobia:§r\n" +
                    "1. Makes the player extremely afraid of water. Takes 2 damage per 1s while in water or rain.\n" +
                    "2. This damage is true damage, ignoring all armor, and cannot be mitigated by any resistance or absorption effects!";
            translationBuilder.add("jei.tuanzis_mod.nether_stew.description", netherStewDescEn);

            // Execute and Chain Pain English translations
            translationBuilder.add("enchantment.tuanzis_mod.execute", "Execute");
            translationBuilder.add("death.attack.tuanzis_mod.execute_backlash", "%s died from the bloodlust backlash");
            String executeDescEn = "[Execute Enchantment]\n" +
                    "A powerful combat enchantment applicable to Swords and Axes. Unleash chaotic bloodlust to execute low-health targets!\n\n" +
                    "§eEffects:§r\n" +
                    "Triggers when the target's current health percentage falls below a specified threshold, providing a massive multiplier to your melee damage!\n" +
                    "1. §aLevel I§r: Triggers below §e15%§r health, deals §a+25%§r melee damage.\n" +
                    "2. §aLevel II§r: Triggers below §e25%§r health, deals §a+50%§r melee damage.\n" +
                    "3. §aLevel III§r: Triggers below §e35%§r health, deals §a+75%§r melee damage.\n\n" +
                    "§cBacklash Penalty - Bloodlust Backlash:§r\n" +
                    "1. Each time the execute damage boost is triggered, you will instantly take:\n" +
                    "   §cLevel * 1 point of true damage (Level I: 1, Level II: 2, Level III: 3)§r.\n" +
                    "2. This backlash is true damage, ignoring all armor, and cannot be mitigated by any resistance or absorption effects! Highly lethal!\n\n" +
                    "§eExclusion \u0026 Limits:§r\n" +
                    "Mutually exclusive with §bSharpness§r, §bSmite§r, and §bBane of Arthropods§r.";
            translationBuilder.add("jei.tuanzis_mod.execute.description", executeDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.chain_pain", "Chain Pain");
            translationBuilder.add("death.attack.tuanzis_mod.chain_pain", "%s was crushed by the overflow pain shockwave");
            String chainPainDescEn = "[Chain Pain Enchantment]\n" +
                    "A rare, treasure-grade combat enchantment exclusively for Axes. Directs the excess pain from a kill into a devastating shockwave chaining to nearby enemies!\n\n" +
                    "§eEffects:§r\n" +
                    "Killing any target with this Axe calculates the overflow damage (final blow damage minus target's health prior to the blow), dealing §c50%§r of this excess damage to all other enemies within §a5 blocks§r.\n" +
                    "1. Chaining automatically targets up to §e5 entities§r, sorted and damaged from nearest to furthest.\n" +
                    "2. Ideal for sweeping groups of monsters instantly after executing a single target.\n\n" +
                    "§eConstraints \u0026 Restrictions:§r\n" +
                    "1. §bNo Recursion§r: Chained splash damage will never trigger the chain pain effect recursively.\n" +
                    "2. §bTreasure Hunt§r: Cannot be obtained via the Enchanting Table or Librarian trades. Found only in loot chests in dungeons or fortresses.\n" +
                    "3. §bExclusion§r: Mutually exclusive with §bSilk Touch§r.";
            translationBuilder.add("jei.tuanzis_mod.chain_pain.description", chainPainDescEn);

            String buzzingRhythmDescEn = "[Buzzing Rhythm Enchantment]\n" +
                    "A rare combat enchantment applicable to Swords. Drastically boosts attack damage through rhythmic consecutive hits!\n\n" +
                    "§eEffects:§r\n" +
                    "1. §bRhythm Boost§r: When attacking a target with \"Bee Poison\" or \"Bee Poison Cooldown\" consecutively with this enchanted weapon, gains one stack of \"Rhythm\" per hit, lasting for 3 seconds, up to 1 + level (max 5) stacks. Each stack grants a §a+3%§r bonus to attack damage (max +15% attack damage).\n" +
                    "2. §bExpiration§r: If no hit is scored on the same target within 3 seconds, the stacks instantly clear.\n" +
                    "3. §bReach Distance§r: Each level increases your entity interaction reach distance by §b0.0625 blocks§r (max 0.25 blocks).\n\n" +
                    "§eExclusion \u0026 Limits:§r\n" +
                    "Mutually exclusive with §bSweeping Edge§r, §bFire Aspect§r, and §bKnockback§r.";
            translationBuilder.add("jei.tuanzis_mod.buzzing_rhythm.description", buzzingRhythmDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.abyssal_rhythm", "Abyssal Rhythm");
            String abyssalRhythmDescEn = "[Abyssal Rhythm Enchantment]\n" +
                    "A general combat enchantment applicable to Swords. Resonates with tide energy to deal extra magic damage!\n\n" +
                    "§eEffects:§r\n" +
                    "1. §bAbyssal Strike§r: Each melee attack hit on a target with an enchanted sword triggers Abyssal Rhythm, dealing extra magic damage to the primary target. No cooldown.\n" +
                    "2. §bDamage Calculations§r:\n" +
                    "   Extra Damage = Base Damage + Tide Resonance Bonus\n" +
                    "   §aBase Damage§r: Based on Level (0.1 for I, 0.2 for II, 0.25 for III, 0.3 for IV).\n" +
                    "   §aTide Resonance Bonus§r: Active only when holding Tide Charge layers (from Tide Cleaver). Bonus = 0.05 × Level × current layers.\n" +
                    "   At 5 layers, the resonance bonus for Level IV provides an extra 1.0 damage!\n\n" +
                    "§eAcquisition:§r\n" +
                    "Max Level IV. General sword enchantment, compatible with other damage enchantments.";
            translationBuilder.add("jei.tuanzis_mod.abyssal_rhythm.description", abyssalRhythmDescEn);

            // Tidal Weave Boots translations
            translationBuilder.add(ModItems.TIDAL_WEAVE_BOOTS, "Tidal Weave Boots");
            translationBuilder.add("item.tuanzis_mod.tidal_weave_boots.tooltip", "Woven from prismarine crystals and phantom membranes, flowing with the pulsing aura of the heart of the sea.");
            translationBuilder.add("jei.tuanzis_mod.tidal_weave_boots.description", "[Tidal Weave Boots]\nA pair of lightweight boots woven from prismarine crystals and phantom membranes. The surface flows with a pulsing aura of the heart of the sea.\n\n§eEffects & Mechanics:\n1. §bWater Walking: Walk, sprint, and jump freely on the surface of water as if it were a solid block when equipped in the feet slot.\n2. §bDiving Toggle: Press the sneak key (Shift) while walking on water to submerge into swimming. Release and swim back to the surface to automatically resume water walking.\n3. §bFall Damage Mitigation: Immune to all fall damage when falling onto the surface of water.");

            // Undying Potion translations
            translationBuilder.add("jei.tuanzis_mod.undying_potion.update_103", "[Undying Potion]\nPotions granting the \"Undying\" status effect, available in normal and extended variants.\n\n§e1.0.8-beta3 Optimization:§r\nMax stack size of normal, splash, and lingering Potions of Undying (including extended variants) is increased to §a16§r.\n\n§e1.0.3 Update Notes:§r\nThe \"Undying\" status effect now only applies to §bPlayers§r and §bTamed Mobs§r (e.g., tamed wolves, cats). It no longer works on wild or hostile mobs, preventing accidental protection of enemies.");

            // Item Tag translations
            translationBuilder.add("tag.item.tuanzis_mod.repairs_tidal_weave_boots", "Tidal Weave Boots Repair Materials");
            translationBuilder.add(ModItems.WORLD_SCULPTORS_PEN, "World Sculptor's Pen");
            translationBuilder.add("tooltip.tuanzis_mod.world_sculptors_pen.mode", "Current Fill Mode: %s");
            translationBuilder.add("tuanzis_mod.mode.full_replace", "Full Replace");
            translationBuilder.add("tuanzis_mod.mode.air_only", "Air Only");
            translationBuilder.add("tuanzis_mod.mode.semi_replace", "Semi Replace");
            translationBuilder.add("tuanzis_mod.mode.replace_air_only", "Replace Air Only");
            translationBuilder.add("message.tuanzis_mod.world_sculptors_pen.mode_toggled", "§6World Sculptor's Pen toggled to: %s Mode");
            translationBuilder.add("jei.tuanzis_mod.world_sculptors_pen.description", "[World Sculptor's Pen]\nA luxury writing tool made of a netherite nib and an amethyst barrel, wrapped with glowing sculk-like fluorescent ink lines.\n\n§eMechanics:\n1. §bBatch Fill: Right-click a block to record start point. Right-click another block within 64 blocks distance and 2048 blocks volume to instantly fill the region.\n2. §bSelect Block Type: Sneak (Shift) + Right-click a block to select it (prioritizes selecting/changing block over undo). Accurately records block face/facing, and stores type, half, shape states for stairs and slabs. The selected block is rendered at the bottom-right of the pen's texture.\n3. §bSmart Consumption: Blocks are deducted from your inventory, shulker boxes, and golden pockets. Double slabs (type=double) strictly consume 2 slab items each. Cancelled if materials or durability are insufficient. Creative mode skips item and durability checks with zero consumption.\n4. §bAnti-Dupe Undo: Sneak (Shift) + Right-click in the air within 60 seconds to undo. Only returns blocks (2 items per double slab) and durability for blocks that are currently unchanged (creative fills grant no refunds).\n5. §bDurability & Repair: Has 8192 durability. Cannot be enchanted. Repaired by 1000 durability per Void Ink Ingot in an anvil.");
            translationBuilder.add(ModItems.VOID_INK_INGOT, "Void Ink Ingot");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.desc_line1", "A deep purple ink ingot pressed from condensed dragon's breath and echo shards,");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.desc_line2", "with eddying patterns like the End void flowing on its surface, and dark gold glints of netherite scrap on the edges.");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.desc_line3", "Holding it close to the World Sculptor's Pen makes the pen tremble slightly, as if the ingot is calling out to its nib.");
            translationBuilder.add("tooltip.tuanzis_mod.void_ink_ingot.incompatible", "Ink Incompatible");
            translationBuilder.add("jei.tuanzis_mod.void_ink_ingot.description", "[Void Ink Ingot]\n" +
                    "A deep purple ink ingot pressed from condensed dragon's breath and echo shards, with eddying patterns like the End void flowing on its surface, and dark gold glints of netherite scrap on the edges.\n\n" +
                    "§eInk-Pen Affinity:§r\n" +
                    "The Void Ink Ingot only matches the amethyst nib and echo ink sac system of the World Sculptor's Pen. It has no repair effect on other tools, weapons, or armor. Placing other items will display a dark red \"Ink Incompatible\" warning in the anvil output slot and prevent pick-up.");

            // Color Blocks & Paint Bucket translations
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_BLOCK, "Color Block");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_SLAB, "Color Slab");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_STAIRS, "Color Stairs");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_BLOCK.asItem(), "Color Block");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_SLAB.asItem(), "Color Slab");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COLOR_STAIRS.asItem(), "Color Stairs");
            translationBuilder.add(me.tuanzi.init.ModItems.PAINT_BUCKET, "Paint Bucket");

            // GUI Translations & Action Messages
            translationBuilder.add("gui.tuanzis_mod.paint_bucket.title", "Paint Bucket Palette");
            translationBuilder.add("gui.tuanzis_mod.paint_bucket.confirm", "Confirm");
            translationBuilder.add("gui.tuanzis_mod.paint_bucket.cancel", "Cancel");
            translationBuilder.add("message.tuanzis_mod.paint_bucket.color_picked", "§aPaint Bucket color picked: §e%s");

            // JEI Description English
            translationBuilder.add("jei.tuanzis_mod.color_block.description", "[Color Block/Slab/Stairs]\nDecorative blocks that can be dyed into custom colors using a Paint Bucket. The surface is pure with no borders or impurities.\n\n§eMechanics:\n1. §bBlock Dyeing: Place a Color Block, Slab, or Stairs in the crafting grid together with a Paint Bucket containing pigment to dye it. Each dyeing action consumes 1 durability from the Paint Bucket.\n2. §bSlab Stacking: Allows stacking Color Slabs of different colors into a double slab. Each half preserves and renders its own color. Mining them splits them back into their respective colored items.\n3. §bMap Display: Colored blocks, stairs, and single slabs render their actual color on maps. Double slabs intelligently display the color of the §6top slab§r on the map.\n4. §bCrafting Inheritance: Crafting Color Stairs (yields 4) or Color Slabs (yields 6) using colored blocks will automatically inherit and blend (average color) the colors of all inputs.");
            translationBuilder.add("jei.tuanzis_mod.paint_bucket.description", "[Paint Bucket]\nA utility tool used for dyeing Color Blocks. Has a maximum durability of 256 uses.\n\n§eUsage:\n1. §bOpen Palette: Right-click the Paint Bucket to open the client-side RGB palette GUI. Drag Red/Green/Blue sliders to adjust color (0-255) with real-time preview.\n2. §bVanilla Presets: Offers 16 quick preset buttons matching vanilla dyes.\n3. §bQuick Color Picking: Hold Shift and right-click any Color Block series (Color Block, Color Slab, Color Stairs) to immediately pick its current color with actionbar notification.\n4. §bConfirm & Cancel: Click Cancel or press ESC to roll back to the previous color. Click Confirm to save changes and play a dyeing sound.\n5. §bCrafting Consumption: Remains in the crafting grid and loses 1 durability per block dyed. Destroyed when durability drops to 0.");

            // 16-Color Elevator English translations
            java.util.Map<net.minecraft.world.item.DyeColor, String> enColorNames = java.util.Map.ofEntries(
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.WHITE, "White"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.ORANGE, "Orange"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.MAGENTA, "Magenta"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.LIGHT_BLUE, "Light Blue"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.YELLOW, "Yellow"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.LIME, "Lime"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.PINK, "Pink"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.GRAY, "Gray"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.LIGHT_GRAY, "Light Gray"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.CYAN, "Cyan"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.PURPLE, "Purple"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.BLUE, "Blue"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.BROWN, "Brown"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.GREEN, "Green"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.RED, "Red"),
                    java.util.Map.entry(net.minecraft.world.item.DyeColor.BLACK, "Black")
            );
            for (var entry : me.tuanzi.init.ModBlocks.ELEVATORS_BY_COLOR.entrySet()) {
                String enName = enColorNames.get(entry.getKey()) + " Elevator";
                translationBuilder.add(entry.getValue(), enName);
                translationBuilder.add(entry.getValue().asItem(), enName);
            }
            translationBuilder.add("message.tuanzis_mod.elevator.invalid_disguise", "This block cannot be used as an elevator disguise");
            translationBuilder.add("jei.tuanzis_mod.elevator.description", "[Elevator (16 Colors)]\nA vertical teleportation block crafted from 8 Iron Blocks surrounding 1 Ender Pearl, available in all 16 vanilla wool colors.\n\n§eMechanics:\n1. §bVertical Teleport: Stand on an elevator and press [Jump] to teleport up to the nearest same-colored elevator in the column, or press [Sneak] to teleport down.\n2. §bColor-Matched Shafts: Elevators only link with elevators of the same color.\n3. §bCooldown & Safety: Features a 1-second (20 ticks) cooldown between teleports. Checks for 2 blocks of headroom above the destination elevator; obstructed destinations are skipped automatically.\n4. §bBlock Disguise: Hold any block and [Sneak + Right-Click] an elevator to disguise it with the exact placed appearance and orientation (does not consume the held block). [Empty-hand Sneak + Right-Click] clears the disguise.\n5. §bMining: Hardness 4, requires a pickaxe to mine and drop.");

            // Chromatic Skull translations
            translationBuilder.add(ModItems.CHROMATIC_SKULL, "Chromatic Skull");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.title", "Chromatic Skull");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.instruction", "Enter player username:");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.confirm", "Confirm");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.claim", "Claim Skull");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.preview_title", "Preview");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.unconfirmed", "Unconfirmed");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.cancel", "Cancel");
            translationBuilder.add("gui.tuanzis_mod.chromatic_skull.hint", "Username (3-16 chars)");
            translationBuilder.add("jei.tuanzis_mod.chromatic_skull.description", "[Chromatic Skull]\nA mysterious skull glowing with shifting rainbow colors, bearing the spiritual imprint connecting across dimensions.\n\n§eFeatures & Usage:\n1. §bRight-Click Interaction: Right-click holding the Chromatic Skull to open the player name input panel.\n2. §bPreview & Confirmation: Type any official Minecraft player username and click [Confirm]. The right panel will load and display a preview of the player skull, and the button will switch to [Claim Skull].\n3. §bSkull Acquisition: Click [Claim Skull] to consume 1 Chromatic Skull from your hand and receive the player's skull with their official skin.\n4. §bCancel Action: Click [Cancel] or press Esc to close the panel with no effect or item consumption.\n5. §bAcquisition: Guaranteed drop when a player is killed by a charged creeper.");

            // Codex of Enchanting translations
            translationBuilder.add(ModItems.CODEX_OF_ENCHANTING, "Codex of Enchanting");
            translationBuilder.add("item.tuanzis_mod.codex_of_enchanting.tooltip.line1", "Hold in offhand to use");
            translationBuilder.add("item.tuanzis_mod.codex_of_enchanting.tooltip.line2", "Adds a refresh button when opening enchanting table.");
            translationBuilder.add("item.tuanzis_mod.codex_of_enchanting.tooltip.line3", "Click to reroll enchanting options for 1 exp level & 1 lapis lazuli.");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.ready", "Reroll Enchantments (Cost: 1 Level & 1 Lapis Lazuli)");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.ready_creative", "Reroll Enchantments (Free in Creative)");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.no_item", "Place an enchantable item first");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.no_exp", "Not enough experience (Requires Level 1)");
            translationBuilder.add("gui.tuanzis_mod.enchantment.refresh.no_lapis", "Not enough lapis lazuli (Requires 1 Lapis in slot)");
            translationBuilder.add("jei.tuanzis_mod.codex_of_enchanting.description", "[Codex of Enchanting]\nA deep blue magical tome inscribed with ancient arcane runes, forged from a Nether Star, Dragon's Breath, and Lapis Lazuli.\n\n§eCore Mechanics:\n1. §bOffhand Activation: Place the Codex in your offhand. When opening an Enchanting Table, an additional 'Reroll Enchantments' button (with a green-gold circular arrow icon) appears directly beneath the lapis lazuli slot.\n2. §bEnchantment Reroll: With an enchantable item placed in the table, clicking the button in Survival mode consumes §a1 experience level§r and §91 Lapis Lazuli§r from the lapis slot (free in Creative mode) to generate a new player enchantment seed and immediately refresh all three enchantment options.\n3. §bSafety Checks: If the slot has no enchantable item, lacks the required experience level, or lacks lapis lazuli in the slot, the button is automatically disabled with an informative tooltip to prevent accidental waste.");

            // Glass Item Frame English translations
            translationBuilder.add(ModItems.GLASS_ITEM_FRAME, "Glass Item Frame");
            translationBuilder.add("entity.tuanzis_mod.glass_item_frame", "Glass Item Frame");
            translationBuilder.add("jei.tuanzis_mod.glass_item_frame.description", "[Glass Item Frame]\nA special item frame imbued with the clarity and transparency of pure glass.\n\n§eCore Features:\n1. §bInvisible Display: When an item is placed inside the frame, the frame border automatically becomes completely transparent and invisible, leaving only the item floating cleanly.\n2. §bEmpty Visibility: When the frame is empty, it remains visible so players can easily locate and interact with it.\n3. §bVanilla Parity: Behaves identically to vanilla item frames in all other aspects, including 8-direction item rotation, redstone comparator output, and placement on walls, floors, or ceilings.\n4. §bCrafting: 4 Item Frames + 1 Glass (Shapeless) = 4 Glass Item Frames.");

            // Crossbow Power Enchantment JEI Description
            translationBuilder.add("jei.tuanzis_mod.power_crossbow.description", "[Crossbow - Power Enchantment]\nThis mod extends vanilla enchanting mechanics, allowing Crossbows to receive the Power enchantment in Survival mode!\n\n§eCore Mechanics:\n1. §bEnchanting: Crossbows can roll Power I~V directly from the Enchanting Table, or be enchanted via Anvil using Power Enchanted Books.\n2. §bDamage Scaling: When firing arrows that hit an entity, the Power bonus is halved compared to a regular Bow.\n   - §7Vanilla Bow Power bonus: 0.5 + 0.5 * level base arrow damage (Power I: +1.0, Power V: +3.0)\n   - §6Crossbow Power bonus: 0.25 + 0.25 * level base arrow damage\n   - Power I: +0.5 base damage\n   - Power II: +0.75 base damage\n   - Power III: +1.0 base damage\n   - Power IV: +1.25 base damage\n   - Power V: +1.5 base damage\n3. §bRanged Only: The bonus applies strictly to projectile arrow hits, and will not trigger when performing melee hits with a crossbow.");

            // Nodachi & Reinforced Long Hilt English translations
            translationBuilder.add(ModItems.REINFORCED_LONG_HILT, "Reinforced Long Hilt");
            translationBuilder.add(ModItems.WOODEN_NODACHI, "Wooden Nodachi");
            translationBuilder.add(ModItems.STONE_NODACHI, "Stone Nodachi");
            translationBuilder.add(ModItems.IRON_NODACHI, "Iron Nodachi");
            translationBuilder.add(ModItems.GOLDEN_NODACHI, "Golden Nodachi");
            translationBuilder.add(ModItems.DIAMOND_NODACHI, "Diamond Nodachi");
            translationBuilder.add(ModItems.NETHERITE_NODACHI, "Netherite Nodachi");
            translationBuilder.add("entity.tuanzis_mod.crescent_aura", "Crescent Aura");

            // Nodachi Tooltips
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.title", "[Momentum Rhythm Combo]");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.rhythm_window", "✦ Rhythm Window: Strike as needle sweeps highlighted zone at full cooldown to build momentum (speeds up, boosts damage, unleashes Cleave Aura at max)");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.sweet_spot", "✦ Sweet Spot (>=2.2 blocks): Deals 1.15x damage and builds momentum (1.5~2.2 blocks deals 100% damage)");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.root_penalty", "✦ Close Hilt (0~1.5 blocks): Deals 85% damage (15% penalty), cannot build momentum & reduced knockback");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.sweep_evolution", "✦ Sweep Evolution: 0~1 tier knockback, 2 tiers 150° cleave damage, 3 tiers Cleave Aura");
            translationBuilder.add("tooltip.tuanzis_mod.nodachi.penalty_info", "✦ Penalty: Miss or timeout (5s) resets all momentum and causes 0.5s exhaustion weakness");

            // Nodachi & Hilt JEI Descriptions
            translationBuilder.add("jei.tuanzis_mod.reinforced_long_hilt.description", "[Reinforced Long Hilt]\nOrdinary sticks cannot withstand the torque generated by swinging a massive heavy blade. A specialized reinforced hilt is required.\n\n§eRecipe:\nCrafted vertically in a crafting table:\nTop: Iron Nugget\nMiddle: Blaze Rod\nBottom: Leather");
            translationBuilder.add("jei.tuanzis_mod.nodachi.description", "[Nodachi]\nA long-reach two-handed weapon featuring unique Momentum Rhythm Combo and Sweet Spot mechanics.\n\n§eBase Stats:\n- Attack Reach: 3.6 blocks (+0.6 blocks over standard weapons).\n- Attack Speed: Base 1.3.\n\n§eCore Mechanics (Momentum Combo):\n1. §bArc Metronome & QTE Rhythm Window§r: An arc metronome HUD is displayed below the crosshair, swinging at a constant speed that shifts each full cycle. The highlighted rhythm window covers a randomized 20%~30% of the track. Once attack cooldown reaches 100%, striking as the needle sweeps through the highlight chains into the next tier seamlessly:\n   - §aCombo Tier 1§r: Attack speed increases to 1.5, Damage +1\n   - §eCombo Tier 2§r: Attack speed increases to 1.7, Damage +2\n   - §6Max Tier (Tier 3)§r: Attack speed reaches 1.9, regular swings unleash a piercing Cleave Aura (has 5s internal cooldown, does not cause exhaustion).\n2. §bPenalty§r: Missing an attack or failing to land a hit within 5 seconds resets all Momentum to 0 and inflicts 0.5s of exhaustion weakness (cannot attack).\n\n§eSweet Spot Mechanics:\n1. §aBlade Tip (>= 2.2 blocks)§r: Deals 1.15x damage and accumulates Momentum.\n2. §eMiddle Blade (1.5 ~ 2.2 blocks)§r: Deals 100% damage and maintains Momentum.\n3. §cClose Hilt (0 ~ 1.5 blocks)§r: Deals 85% damage (15% penalty), cannot build Momentum, and knockback drastically reduced.\n\n§eSweeping Attack Variations:\n1. §70 ~ 1 Momentum§r: Sweeps in a 120° cone with 2.8-block radius, knocking back mobs without sweep damage.\n2. §e2 Momentum§r: Expands to 150° cone with 3.4-block radius, dealing 1 cleave damage to secondary targets.\n3. §63 Momentum (Cleave Aura)§r: Unleashes forward-flying aura (20 blocks/s, 4 blocks pierce, 2.5 blocks wide) with 5s internal cooldown, dealing 20% weapon damage and cleaving cobwebs, bamboo, and foliage.\n\n§eCrafting & Upgrade:\n1. Craft basic 5 tiers diagonally across a 3x3 crafting grid (Reinforced Long Hilt at bottom-left, mineral materials across the diagonal and top-right).\n2. Upgrade Diamond Nodachi to Netherite Nodachi at a Smithing Table.");

            // Nodachi Enchantments: Flow State & Finality
            translationBuilder.add("enchantment.tuanzis_mod.flow_state", "Flow State");
            String flowStateJeiDescEn = "[Flow State]\n" +
                    "Exclusive enchantment for Nodachi. Max Level: IV. Rarity: Rare.\n" +
                    "Applicable to: Nodachi.\n\n" +
                    "§eEffects:§r\n" +
                    "1. §bExpanded Rhythm Window§r: Expands the arc metronome QTE perfect rhythm window by §a5% × level§r (+5% at Lv.I, +20% at Lv.IV).\n" +
                    "2. §bExtended Attack Interval§r: Extends the allowed attack interval before Momentum resets by §a0.5s × level§r (+0.5s at Lv.I, +2.0s at Lv.IV, increasing timeout from 5.0s up to 7.0s).\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, Dungeon/Loot Chests, and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.flow_state.description", flowStateJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.finality", "Finality");
            String finalityJeiDescEn = "[Finality]\n" +
                    "Exclusive treasure enchantment for Nodachi. Max Level: I. Rarity: Very Rare.\n" +
                    "Applicable to: Nodachi. Treasure enchantment (cannot be obtained directly from Enchanting Tables).\n\n" +
                    "§eCore Mechanics:§r\n" +
                    "1. §b360° Full Spin Slash§r: When at max tier of Momentum (Tier 3), hold Right-Click to charge for §a0.8 seconds§r and release to consume all Momentum and unleash a 360° full spin slash.\n" +
                    "2. §bDevastating Strike§r: Deals §c180%§r of weapon base attack damage as physical damage to all hostile targets within §e4 blocks§r (calculated strictly via DamageCalculator).\n" +
                    "3. §bForceful Knockback§r: Forcefully knocks back hit hostile targets by §63 blocks§r.\n" +
                    "4. §bExhaustion Weakness§r: Enters §c1.0 second§r of exhaustion weakness after release (cannot attack).\n\n" +
                    "§eAcquisition:§r\n" +
                    "Treasure enchantment, obtainable exclusively from structure/dungeon loot chests, fishing, or villager trading.";
            translationBuilder.add("jei.tuanzis_mod.finality.description", finalityJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.double_jump", "Double Jump");
            String doubleJumpJeiDescEn = "[Double Jump]\n" +
                    "Boots exclusive enchantment. Max Level: I. Rarity: Very Rare.\n" +
                    "Applicable to: Boots. Cannot be obtained in survival mode through standard means (unavailable via Enchanting Tables, loot chests, fishing, or trading; obtainable only in Creative Mode).\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bMid-air Double Jump§r: While wearing enchanted boots, pressing the jump key in mid-air performs an additional leap.\n" +
                    "2. §bFull Stat & Potion Scaling§r: Jump height mirrors standard ground jump height and fully benefits from Jump Boost potion effects.\n" +
                    "3. §bFall Distance Reset§r: Resets fall distance upon execution. Recharged once touching ground.";
            translationBuilder.add("jei.tuanzis_mod.double_jump.description", doubleJumpJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.extension", "Extension");
            String extensionJeiDescEn = "[Extension]\n" +
                    "Chestplate exclusive enchantment. Max Level: V. Rarity: Uncommon.\n" +
                    "Applicable to: Chestplate. Non-treasure enchantment.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bBlock Reach Extension§r: While wearing enchanted chestplate, extends the player's reach distance when interacting with and breaking blocks (does not affect entities).\n" +
                    "2. §bReach Formula§r: Extends block reach by §a0.75 + 0.3 × level§r blocks (+1.05 at Lv.I, +1.35 at Lv.II, +1.65 at Lv.III, +1.95 at Lv.IV, +2.25 at Lv.V).\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, dungeon/loot chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.extension.description", extensionJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.ranged_strike", "Ranged Strike");
            String rangedStrikeJeiDescEn = "[Ranged Strike]\n" +
                    "Chestplate exclusive treasure enchantment. Max Level: V. Rarity: Rare.\n" +
                    "Applicable to: Chestplate. Treasure enchantment (cannot be obtained directly from Enchanting Tables).\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bEntity Reach Extension§r: While wearing enchanted chestplate, extends attack and interaction reach against entities (does not affect blocks).\n" +
                    "2. §bReach Formula§r: Extends entity reach by §a0.5 + 0.25 × level§r blocks (+0.75 at Lv.I, +1.00 at Lv.II, +1.25 at Lv.III, +1.50 at Lv.IV, +1.75 at Lv.V).\n\n" +
                    "§eAcquisition:§r\n" +
                    "Treasure enchantment, obtainable from dungeon/structure loot chests or fishing (cannot be obtained from villager trades).";
            translationBuilder.add("jei.tuanzis_mod.ranged_strike.description", rangedStrikeJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.wayfarer", "Wayfarer");
            String wayfarerJeiDescEn = "[Wayfarer]\n" +
                    "Leggings exclusive enchantment. Max Level: III. Rarity: Uncommon.\n" +
                    "Applicable to: Leggings.\n\n" +
                    "§eCore Effects:§r\n" +
                    "Mitigates adventure-related damage:\n" +
                    "1. §bKinetic / Elytra Wall Impact§r: Mitigates §a2 × level + 2 × (level - 1)§r damage (Lv.I: 2, Lv.II: 6, Lv.III: 10).\n" +
                    "2. §bCactus Damage§r: Mitigates §a2 × level§r damage (Lv.I: 2, Lv.II: 4, Lv.III: 6).\n" +
                    "3. §bEnder Pearl Damage§r: Mitigates §a2 × level§r damage (Lv.I: 2, Lv.II: 4, Lv.III: 6).\n" +
                    "4. §bBee Sting Damage§r: Mitigates §a2 × level§r damage (Lv.I: 2, Lv.II: 4, Lv.III: 6).\n" +
                    "5. §bBee Poison Immunity§r: When level > 2 (Lv.III), immune to poison applied by bee attacks.\n" +
                    "6. §bFall Damage§r: Mitigates §a1.5 × (level + 1)§r damage (Lv.I: 3.0, Lv.II: 4.5, Lv.III: 6.0).\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, dungeon/structure loot chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.wayfarer.description", wayfarerJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.step_up", "Step Up");
            String stepUpJeiDescEn = "[Step Up]\n" +
                    "Boots exclusive enchantment. Max Level: II. Rarity: Uncommon.\n" +
                    "Applicable to: Boots.\n\n" +
                    "§eCore Effects:§r\n" +
                    "Walk up higher obstacles without jumping (increases step height):\n" +
                    "1. §bLevel I§r: Maximum step height expands to 1.0 block, walking up full 1-block obstacles without jumping.\n" +
                    "2. §bLevel II§r: Maximum step height expands to 1.5 blocks, walking up 1.5-block obstacles (such as fences) without jumping.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, dungeon/structure loot chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.step_up.description", stepUpJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.satiation", "Satiation");
            String satiationJeiDescEn = "[Satiation]\n" +
                    "Chestplate exclusive treasure enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Chestplate. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bMovement Exhaustion Reduction§r: Exhaustion caused by moving, sprinting, and jumping is reduced by 8% per level (Lv.I: 8%, Lv.II: 16%, Lv.III: 24%).\n" +
                    "2. §bUnchanged Actions§r: Does not reduce exhaustion from mining blocks, attacking, or taking damage.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Treasure enchantment (cannot be obtained directly from Enchanting Tables):\n" +
                    "- Desert Pyramid chests\n" +
                    "- Jungle Temple chests\n" +
                    "- Buried Treasure chests\n" +
                    "- Fishing treasure\n" +
                    "- Master-level Librarian villager trade";
            translationBuilder.add("jei.tuanzis_mod.satiation.description", satiationJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.bountiful_harvest", "Bountiful Harvest");
            String bountifulHarvestJeiDescEn = "[Bountiful Harvest]\n" +
                    "Hoe exclusive enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Hoe.\n\n" +
                    "§eCore Effects:§r\n" +
                    "Triggers when harvesting mature crops with this hoe:\n" +
                    "1. §bExtra Crop Drop§r: Each level grants a 10% chance to drop 1 extra crop of the same type (Lv.I: 10%, Lv.II: 20%, Lv.III: 30%). Only applies to wheat, carrots, potatoes, and beetroot.\n" +
                    "2. §bExperience Drop§r: Drops §a3 × level§r extra experience points (Lv.I: 3, Lv.II: 6, Lv.III: 9).\n" +
                    "3. §bSynergy§r: Does not replant automatically; if the hoe also has [Experience Affinity], the extra XP benefits from Experience Affinity's bonus!\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, dungeon/structure loot chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.bountiful_harvest.description", bountifulHarvestJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.experience_affinity", "Experience Affinity");
            String experienceAffinityJeiDescEn = "[Experience Affinity]\n" +
                    "Tool/weapon enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Axe, Pickaxe, Hoe.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bMob & Ore XP Boost§r: Experience gained from killing mobs or mining ores is increased by 8% per level (Lv.I: +8%, Lv.II: +16%, Lv.III: +24%).\n" +
                    "2. §bRestrictions & Synergy§r: Does not affect furnace, trading, or fishing XP; when applied to a hoe, synergies with [Bountiful Harvest] to boost crop XP!\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, dungeon/structure loot chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.experience_affinity.description", experienceAffinityJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.bounty_of_the_sea", "Bounty of the Sea");
            String bountyOfTheSeaJeiDescEn = "[Bounty of the Sea]\n" +
                    "Fishing Rod exclusive enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Fishing Rod.\n\n" +
                    "§eCore Effects:§r\n" +
                    "When catching a fish, each level has a 12% chance to obtain 1 extra fish of the same kind (Lv.I: 12%, Lv.II: 24%, Lv.III: 36%).\n" +
                    "The extra fish is unaffected by Luck of the Sea or Lure, and does not consume extra durability.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, shipwreck chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.bounty_of_the_sea.description", bountyOfTheSeaJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.snow_strider", "Snow Strider");
            String snowStriderJeiDescEn = "[Snow Strider]\n" +
                    "Boots exclusive enchantment. Max Level: III. Rarity: Uncommon.\n" +
                    "Applicable to: Boots.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bSnow & Ice Speed Boost§r: Movement speed on snow blocks, powder snow, and ice (ice, packed ice, blue ice, frosted ice) is increased by 8% per level (Lv.I: +8%, Lv.II: +16%, Lv.III: +24%).\n" +
                    "2. §bPowder Snow Walking§r: Prevents sinking into powder snow.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Available via Enchanting Tables, igloo chests, and villager trades.";
            translationBuilder.add("jei.tuanzis_mod.snow_strider.description", snowStriderJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.void_anchor", "Void Anchor");
            String voidAnchorJeiDescEn = "[Void Anchor]\n" +
                    "Boots exclusive treasure enchantment. Max Level: I. Rarity: Very Rare.\n" +
                    "Applicable to: Boots. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "When falling into the void and taking void damage, negates the damage and immediately teleports back to the last safe ground stood on.\n" +
                    "Cooldown: 300 seconds (5 minutes).\n" +
                    "Each trigger consumes 10 durability from the boots.\n\n" +
                    "§eAcquisition:§r\n" +
                    "Loot chests only (such as End City treasure chests).";
            translationBuilder.add("jei.tuanzis_mod.void_anchor.description", voidAnchorJeiDescEn);

            translationBuilder.add("enchantment.tuanzis_mod.trading_master", "Trading Master");
            String tradingMasterJeiDescEn = "[Trading Master]\n" +
                    "Helmet exclusive treasure enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Helmet. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bVillager Trade Discount§r: Item cost required for villager trades reduced by 10%/20%/30% per level (minimum reduced to 1).\n" +
                    "2. §bTrade XP Boost§r: Experience gained from trading increased by 20%/40%/60% per level.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Hero of the Village Reward: Guaranteed to receive a [Trading Master I] enchanted book upon completing a raid and becoming Hero of the Village!\n" +
                    "- Pillager Outpost and Village loot chests.";
            translationBuilder.add("jei.tuanzis_mod.trading_master.description", tradingMasterJeiDescEn);

            translationBuilder.add("effect.tuanzis_mod.hong_hen", "Swan Mark");

            // 增效 (Boost)
            translationBuilder.add("enchantment.tuanzis_mod.boost", "Boost");
            String boostJeiDescEn = "[Boost]\n" +
                    "Elytra exclusive enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Elytra. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bRocket Duration Extension§r: When boosting with firework rockets, boost duration is extended by 15%/30%/45% per level.\n" +
                    "2. §bDurability Conservation§r: Elytra durability consumption is reduced by 10%/20%/30% per level.\n" +
                    "3. §bRules§r: Does not reduce firework rocket item consumption.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Librarian villager trades;\n" +
                    "- End City loot chests.";
            translationBuilder.add("jei.tuanzis_mod.boost.description", boostJeiDescEn);

            // 回声定位 (Echolocation)
            translationBuilder.add("enchantment.tuanzis_mod.echolocation", "Echolocation");
            String echolocationJeiDescEn = "[Echolocation]\n" +
                    "Helmet exclusive treasure enchantment. Max Level: III. Rarity: Very Rare.\n" +
                    "Applicable to: Helmet. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bSonar Pulse§r: Emits a sonar pulse every 12/9/6 seconds, making all mobs within 10/14/18 blocks glow for 5 seconds.\n" +
                    "2. §bWearer-Only Visibility§r: The glowing outline is visible only to the wearer.\n" +
                    "3. §bCrouch Dampening§r: Pulse detection radius is reduced by 50% while sneaking.\n" +
                    "4. §bDurability Free§r: Consumes no durability.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Ancient City loot chests;\n" +
                    "- Stronghold Library loot chests;\n" +
                    "- Master Librarian villager trades.";
            translationBuilder.add("jei.tuanzis_mod.echolocation.description", echolocationJeiDescEn);

            // 抱朴 (Purity)
            translationBuilder.add("enchantment.tuanzis_mod.purity", "Purity");
            String purityJeiDescEn = "[Purity]\n" +
                    "Helmet exclusive enchantment. Max Level: III. Rarity: Uncommon.\n" +
                    "Applicable to: Helmet. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "Shortens eating duration by 10%/20%/30% per level.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Librarian villager trades;\n" +
                    "- Village loot chests.";
            translationBuilder.add("jei.tuanzis_mod.purity.description", purityJeiDescEn);

            // 衔月 (Moon Embrace)
            translationBuilder.add("enchantment.tuanzis_mod.moon_embrace", "Moon Embrace");
            String moonEmbraceJeiDescEn = "[Moon Embrace]\n" +
                    "Helmet exclusive treasure enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Helmet. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "At night with no obstruction above (open sky), heals 1 HP every 8/6/4 seconds when hunger level is at least 14.\n" +
                    "§cNote: Does not restore saturation, grant damage invulnerability, or trigger during the day or indoors.§r\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Igloo basement loot chests;\n" +
                    "- Buried Treasure;\n" +
                    "- Master Librarian villager trades.";
            translationBuilder.add("jei.tuanzis_mod.moon_embrace.description", moonEmbraceJeiDescEn);

            // 听涛 (Wave Listener)
            translationBuilder.add("enchantment.tuanzis_mod.wave_listener", "Wave Listener");
            String waveListenerJeiDescEn = "[Wave Listener]\n" +
                    "Trident exclusive enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Trident. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bWater & Rain Damage Boost§r: When thrown in water or rain, damage is increased by 10%/20%/30% per level.\n" +
                    "2. §bWater Flight Speed§r: Flight velocity in water is increased by 15%/30%/45% per level.\n" +
                    "3. §bExclusion§r: Increases thrown damage only; does not increase melee attack damage.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Librarian villager trades;\n" +
                    "- Underwater Ruins loot chests.";
            translationBuilder.add("jei.tuanzis_mod.wave_listener.description", waveListenerJeiDescEn);

            // 归鸿 (Returning Swan)
            translationBuilder.add("enchantment.tuanzis_mod.returning_swan", "Returning Swan");
            String returningSwanJeiDescEn = "[Returning Swan]\n" +
                    "Crossbow exclusive enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Crossbow. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bSwan Mark§r: Hitting an entity with an arrow inflicts the \"Swan Mark\" status effect corresponding to the enchantment level for 3/5/7 seconds (Cooldown: 8/6/4 seconds).\n" +
                    "2. §bMark Effects§r: Marked targets glow red and take 3%/6%/9% increased damage per level from players.\n" +
                    "3. §bRules§r: Does not increase base arrow damage.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Librarian villager trades;\n" +
                    "- Pillager Outpost loot chests.";
            translationBuilder.add("jei.tuanzis_mod.returning_swan.description", returningSwanJeiDescEn);

            // 花间 (Among Flowers)
            translationBuilder.add("enchantment.tuanzis_mod.among_flowers", "Among Flowers");
            String amongFlowersJeiDescEn = "[Among Flowers]\n" +
                    "Leggings exclusive enchantment. Max Level: III. Rarity: Uncommon.\n" +
                    "Applicable to: Leggings. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bFloral Swiftness§r: When flowers exist within 4/6/8 blocks, movement speed is increased by 5%/10%/15% per level.\n" +
                    "2. §bScent Satiation§r: Restores 1 saturation every 10/8/6 seconds when within flower range and hunger level >= 14.\n" +
                    "3. §bRules§r: Does not restore health.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Librarian villager trades;\n" +
                    "- Village loot chests.";
            translationBuilder.add("jei.tuanzis_mod.among_flowers.description", amongFlowersJeiDescEn);

            // 石心 (Stone Heart)
            translationBuilder.add("enchantment.tuanzis_mod.stone_heart", "Stone Heart");
            String stoneHeartJeiDescEn = "[Stone Heart]\n" +
                    "Pickaxe exclusive enchantment. Max Level: III. Rarity: Rare.\n" +
                    "Applicable to: Pickaxe. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bMineral Essence§r: Mining stone, deepslate, andesite, diorite, or granite has a 5%/10%/15% chance per level to drop 1 XP orb (1-3 XP).\n" +
                    "2. §bSynergy & Protection§r: Consumes no extra durability; unaffected by Fortune; synergizes with Experience Affinity for enhanced XP gain.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Librarian villager trades;\n" +
                    "- Abandoned Mineshaft loot chests.";
            translationBuilder.add("jei.tuanzis_mod.stone_heart.description", stoneHeartJeiDescEn);

            // 通惠 (Tonghui)
            translationBuilder.add("enchantment.tuanzis_mod.tonghui", "Tonghui");
            String tonghuiJeiDescEn = "[Tonghui]\n" +
                    "Universal enchantment. Max Level: I.\n" +
                    "Applicable to: Any item. Type: Special.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bReset Prior Work Penalty§r: When combined on an anvil, completely resets the item's accumulated anvil 'Prior Work Penalty' to 0.\n" +
                    "2. §bEnchantment Cost§r: Requires a fixed 20 experience levels when enchanted on an anvil.\n" +
                    "3. §cSingle Reset Constraint§r: Items already bearing Tonghui cannot have Tonghui applied again (anvil produces no output); however, other normal enchantments or repair operations remain fully functional.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- No survival acquisition method; creative inventory only.";
            translationBuilder.add("jei.tuanzis_mod.tonghui.description", tonghuiJeiDescEn);

            // 永恒 (Eternal)
            translationBuilder.add("enchantment.tuanzis_mod.eternal", "Eternal");
            String eternalJeiDescEn = "[Eternal]\n" +
                    "Special durability-item enchantment. Max Level: I (displayed in bold red).\n" +
                    "Applicable to: Any damageable tool, weapon, or armor. Type: Special.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bUnbreakable§r: Immediately grants the 'Unbreakable' attribute (Unbreakable=true), preventing all durability loss.\n" +
                    "2. §cEnchantment Lock§r: Once applied, the item can never receive any new enchantments or upgrade existing enchantments (e.g., Efficiency III -> Efficiency IV), and cannot be removed by a Grindstone.\n" +
                    "3. §bAnvil Cost§r: Requires a fixed experience cost of (existing enchantment count × 8) levels (minimum 8 levels) when applied on an anvil.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- No survival acquisition method (unavailable from loot chests, villager trades, or enchanting tables); creative inventory or commands only.";
            translationBuilder.add("jei.tuanzis_mod.eternal.description", eternalJeiDescEn);

            // 药理 (Pharmacology)
            translationBuilder.add("enchantment.tuanzis_mod.pharmacology", "Pharmacology");
            String pharmacologyJeiDescEn = "[Pharmacology]\n" +
                    "Helmet enchantment. Max Level: III.\n" +
                    "Applicable to: Helmet. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bPotion Extension§r: After drinking a regular beneficial bottled potion, the duration of beneficial status effects granted is increased by ×1.08/1.16/1.24.\n" +
                    "2. §bMechanics§r: Splash potions, lingering potions, and tipped arrows do not trigger this effect; effect amplifier remains unchanged.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table (level 25~30);\n" +
                    "- Librarian villager trades.";
            translationBuilder.add("jei.tuanzis_mod.pharmacology.description", pharmacologyJeiDescEn);

            // 休眠修复 (Dormant Repair)
            translationBuilder.add("enchantment.tuanzis_mod.dormant_repair", "Dormant Repair");
            String dormantRepairJeiDescEn = "[Dormant Repair]\n" +
                    "Equipment & tool enchantment. Max Level: III.\n" +
                    "Applicable to: Any damageable tool, weapon, or armor. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bDormant Regeneration§r: When resting continuously in player inventory, hotbar, or equipment slots without consuming durability for 180/150/120 seconds, restores 1 durability point. Each item tracks time independently.\n" +
                    "2. §bUsage Reset§r: Any durability loss (mining, attacking, taking damage, blocking) resets the timer; will not repair items with 0 durability.\n" +
                    "3. §bZero-Cost Coexistence§r: Consumes no experience; coexists with Mending, but the item must remain unused for the required duration following any durability loss to trigger repair.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Ancient City, Stronghold, Dungeon, Nether Fortress chests;\n" +
                    "- Extremely rare fishing treasure;\n" +
                    "- Excluded from Enchanting Tables and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.dormant_repair.description", dormantRepairJeiDescEn);

            // 牧养 (Husbandry)
            translationBuilder.add("enchantment.tuanzis_mod.husbandry", "Husbandry");
            String husbandryJeiDescEn = "[Husbandry]\n" +
                    "Leggings enchantment. Max Level: III.\n" +
                    "Applicable to: Leggings. Type: Non-treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bBreeding Acceleration§r: When feeding breeding food to animals, breeding cooldown is reduced by 20%/40%/60%.\n" +
                    "2. §bGrowth Nurturing§r: Baby animal growth rate within 8 blocks is boosted by +10%/20%/30%.\n" +
                    "3. §bApplicable Scope§r: Only affects breedable animals (Cows, Sheep, Pigs, Chickens, Rabbits, Horses, Donkeys, Mules, Llamas, Goats); drops and XP remain unchanged.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table (level 15~25);\n" +
                    "- Librarian villager trades.";
            translationBuilder.add("jei.tuanzis_mod.husbandry.description", husbandryJeiDescEn);

            // 代谢 (Metabolism)
            translationBuilder.add("enchantment.tuanzis_mod.metabolism", "Metabolism");
            String metabolismJeiDescEn = "[Metabolism]\n" +
                    "Chestplate enchantment. Max Level: III.\n" +
                    "Applicable to: Chestplate. Type: Treasure.\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bLower Threshold§r: Triggers natural health regeneration whenever hunger is ≥14.\n" +
                    "2. §bAccelerated Regen§r: Reduces natural regeneration interval from vanilla ~4.0s to 3.6/3.2/2.8 seconds.\n" +
                    "3. §bRules & Compatibility§r: Does not restore saturation, does not alter food exhaustion, and does not conflict with Moon Embrace nighttime regeneration; both can trigger concurrently with independent checks.\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Ancient City, Stronghold, Dungeon chests;\n" +
                    "- Excluded from Enchanting Tables and Villager Trades.";
            translationBuilder.add("jei.tuanzis_mod.metabolism.description", metabolismJeiDescEn);

            // 祥瑞 (Auspicious)
            translationBuilder.add("enchantment.tuanzis_mod.auspicious", "Auspicious");
            String auspiciousJeiDescEn = "[Auspicious]\n" +
                    "Helmet enchantment. Max Level: IV. Rarity: Uncommon.\n" +
                    "Applicable to: Helmet. Type: Non-treasure (mutually exclusive with Ill Omen).\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §bLuck Boost§r: While worn on the head, increases player Luck by §a+0.5§r per level (+2.0 at Level IV).\n" +
                    "2. §bCasino Synergy§r: Each point of Luck increases Casino win rate by §a+0.25%§r (Roulette Green scales by 1/18).\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Loot chests and Librarian villager trades.";
            translationBuilder.add("jei.tuanzis_mod.auspicious.description", auspiciousJeiDescEn);

            // 厄兆 (Ill Omen)
            translationBuilder.add("enchantment.tuanzis_mod.ill_omen", "Ill Omen");
            String illOmenJeiDescEn = "[Ill Omen]\n" +
                    "Helmet curse enchantment. Max Level: IV. Rarity: Uncommon.\n" +
                    "Applicable to: Helmet. Type: Curse (available in Enchanting Tables, mutually exclusive with Auspicious, cannot be removed by Grindstones).\n\n" +
                    "§eCore Effects:§r\n" +
                    "1. §cLuck Penalty§r: While worn on the head, reduces player Luck by §c-0.5§r per level (-2.0 at Level IV).\n" +
                    "2. §cCasino Synergy§r: Each point of negative Luck decreases Casino win rate by §c-0.25%§r (Roulette Green scales by 1/18).\n\n" +
                    "§eAcquisition:§r\n" +
                    "- Enchanting Table;\n" +
                    "- Loot chests and Librarian villager trades.";
            translationBuilder.add("jei.tuanzis_mod.ill_omen.description", illOmenJeiDescEn);

            translationBuilder.add("entity.tuanzis_mod.cinder_sovereign", "The Cinder Sovereign");
            translationBuilder.add("entity.tuanzis_mod.cinder_shield_part", "Corona Blackstone Shield");
            translationBuilder.add("entity.tuanzis_mod.cinder_blaze_rod_part", "Corona Blaze Rod");
            translationBuilder.add("entity.tuanzis_mod.cinder_fireball", "Micro Corona Fireball");
            translationBuilder.add("entity.tuanzis_mod.cinder_meteor", "Cataclysmic Lava Meteor");
            translationBuilder.add(ModItems.CINDER_SOVEREIGN_SPAWN_EGG, "The Cinder Sovereign Spawn Egg");
            translationBuilder.add("item.tuanzis_mod.cinder_sovereign_spawn_egg.jei.description", "[The Cinder Sovereign]\\nA stellar blaze construct lord born from extreme coronal fusion reactions within the Nether.\\n\\n§eBoss Attributes:§r\\n- Health: §c400§r | Armor: §b12§r | Toughness: §b8§r\\n- Composite Defenses: Shielded by §64 Floating Blackstone Shields§r and §e12 Coronal Blaze Rods§r offering immense damage reduction and projectile deflection (§aPiercing arrows bypass shield damage reduction§r).\\n- Regeneration: Passively recovers 1 HP/s; surges to §a5 HP/s§r out of combat (no players within 64-block follow range and unattacked for 10s; §cinterrupted immediately if any player enters follow range or damage is taken§r).\\n- Combat Pacing: Enforces a strict §a2.0s global skill interval§r upon completing each skill, ensuring tactical cruise kiting and preventing back-to-back skill chaining.\\n- Arena Mechanic: Generates a 48-block §6Corona Overheat§r field, causing dehydration and spontaneous combustion at max heat.\\n\\n§6Melee Skill - Crucible Piledriver:§r Triggers when a player hugs horizontally (<4.0 blocks) for 1.2s or stays underneath (<2.0 horizontal, <4.5 vertical). After 1.6s telegraph with shrinking ground ring, slams down at 2.8 blocks/tick dealing 24 direct damage and disabling shields for 6.0s. Followed by a 3.0s ground recovery window where defenses are stripped and all melee hits guarantee critical strikes with +30% vulnerability (Mace smash from high fall interrupts recovery, strips 35 toughness, and extends stun by 1.5s).\\n\\n§cPhase 2 Enrage:§r Under 40% HP, restores all 4 shields and transforms them into high-speed spinning cutting blades (Phase 2 shields no longer grant damage mitigation or armor bonus) with ground flame wave sweeps.\\n\\n§7Tip: Right-click to spawn The Cinder Sovereign on ground or set into a spawner.§r");
            translationBuilder.add("subtitles.tuanzis_mod.music.cinder_sovereign_theme", "The Cinder Sovereign Battle Theme");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.spawn", "The Cinder Sovereign awakens");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.pulse", "The Cinder Sovereign pulses");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.spot_target", "The Cinder Sovereign targets player");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.hurt_shield", "Blackstone Shield absorbs hit");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.hurt_core", "The Cinder Sovereign core hisses");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.deflect", "Corona Blaze Rod deflects projectile");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.dash", "The Cinder Sovereign dashes");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.altitude_change", "The Cinder Sovereign dives");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.phase2_overload", "The Cinder Sovereign overloads");
            translationBuilder.add("subtitles.tuanzis_mod.entity.cinder_sovereign.death", "The Cinder Sovereign dissipates");

            // Scavenger Corridor
            translationBuilder.add("itemGroup.tuanzis_mod.scavenger_corridor_tab", "Scavenger Corridor");
            translationBuilder.add(ModItems.HALL_RETURN_BEACON, "Hall Return Beacon");
            translationBuilder.add(ModItems.ROOM_RETURN_BEACON, "Room Return Beacon");
            translationBuilder.add(ModItems.MARKET_RETURN_BEACON, "Market Return Beacon");
            translationBuilder.add("tooltip.tuanzis_mod.hall_return_beacon.desc1", "A palm-sized hexagonal miniature beacon tower with a glowing cyan crystal.");
            translationBuilder.add("tooltip.tuanzis_mod.hall_return_beacon.desc2", "Flowing spatial rift filaments within, orbiting brass cubes overhead.");
            translationBuilder.add("tooltip.tuanzis_mod.hall_return_beacon.usage", "Right-click or press [H]: Instantly teleports to the Central Hall (0, 64, 0).");
            translationBuilder.add("tooltip.tuanzis_mod.room_return_beacon.desc1", "A plaque-like beacon carved from dark oak and andesite with an amber door-shaped crystal.");
            translationBuilder.add("tooltip.tuanzis_mod.room_return_beacon.desc2", "Weathered brass borders with runes and an orbiting brass key overhead.");
            translationBuilder.add("tooltip.tuanzis_mod.room_return_beacon.usage", "Right-click or press [R]: Instantly teleports to your personal spawn room.");
            translationBuilder.add("tooltip.tuanzis_mod.market_return_beacon.desc1", "An octagonal beacon crafted of polished deepslate and spruce with an emerald scale crystal.");
            translationBuilder.add("tooltip.tuanzis_mod.market_return_beacon.desc2", "Weathered brass borders engraved with shelves and scales, an orbiting brass coin overhead.");
            translationBuilder.add("tooltip.tuanzis_mod.market_return_beacon.usage", "Right-click or press [M]: Instantly teleports to the Corridor Market (5000, 64, -5000).");
            translationBuilder.add("tooltip.tuanzis_mod.beacon.cooldown_tip", "Only functions within Scavenger Corridor. 15s cooldown. Not consumed on use.");
            translationBuilder.add("message.tuanzis_mod.beacon.wrong_dimension", "The beacon loses resonance in this dimension! It can only be activated in Scavenger Corridor.");
            translationBuilder.add("message.tuanzis_mod.hall_beacon.success", "Beacon flashes with light, safely guiding you to the Central Hall!");
            translationBuilder.add("message.tuanzis_mod.room_beacon.success", "A radiant gateway opens, guiding you home to your personal sanctuary!");
            translationBuilder.add("message.tuanzis_mod.market_beacon.success", "A golden-green canopy of light unfolds, safely guiding you to the Corridor Market!");
            translationBuilder.add("key.tuanzis_mod.use_hall_beacon", "Use Hall Return Beacon");
            translationBuilder.add("key.tuanzis_mod.use_room_beacon", "Use Room Return Beacon");
            translationBuilder.add("key.tuanzis_mod.use_market_beacon", "Use Market Return Beacon");
            translationBuilder.add("jei.tuanzis_mod.hall_return_beacon.description", "【Hall Return Beacon】\nExclusive teleportation item for the Scavenger Corridor. Hexagonal tower beacon with a glowing cyan crystal.\n\n§eMechanics:\n1. §bCentral Hall Return: Inside Scavenger Corridor, right-click or press [H] to instantly teleport to the Central Hall (0, 64, 0).\n2. §bDedicated Slot: Automatically equipped in dedicated accessory slots upon entering corridor. Does not occupy normal inventory and never drops on death.\n3. §bNo Consumption & Cooldown: Infinite uses with a 15-second cooldown. Safely sealed when leaving the corridor.");
            translationBuilder.add("jei.tuanzis_mod.room_return_beacon.description", "【Room Return Beacon】\nExclusive teleportation item for the Scavenger Corridor. Plaque beacon with an amber doorway crystal.\n\n§eMechanics:\n1. §bPersonal Room Return: Inside Scavenger Corridor, right-click or press [R] to instantly teleport to your personal spawn platform.\n2. §bDedicated Slot: Automatically equipped in dedicated accessory slots upon entering corridor. Does not occupy normal inventory and never drops on death.\n3. §bNo Consumption & Cooldown: Infinite uses with a 15-second cooldown. Safely sealed when leaving the corridor.");
            translationBuilder.add("jei.tuanzis_mod.market_return_beacon.description", "【Market Return Beacon】\nExclusive teleportation item for the Scavenger Corridor. Octagonal box beacon with an emerald scale crystal and an orbiting brass coin.\n\n§eMechanics:\n1. §bCorridor Market Return: Inside Scavenger Corridor, right-click or press [M] to instantly teleport to the Corridor Market (5000, 64, -5000).\n2. §bDedicated Slot: Automatically equipped in dedicated accessory slots upon entering corridor. Does not occupy normal inventory and never drops on death.\n3. §bNo Consumption & Cooldown: Infinite uses with a 15-second cooldown. Safely sealed when leaving the corridor.");
            translationBuilder.add("message.tuanzis_mod.scavenger_corridor.no_sleep", "Space is warped here, you cannot sleep or set a spawn point in the corridor.");
            translationBuilder.add("container.tuanzis_mod.scavenger_enderchest", "Scavenger Safe (9 Slots)");
            translationBuilder.add("command.tuanzis_mod.corridor.already_in", "You are already in the Scavenger Corridor!");
            translationBuilder.add("command.tuanzis_mod.corridor.not_in", "You are not in the Scavenger Corridor!");
            translationBuilder.add("command.tuanzis_mod.corridor.enter_success", "Entered Scavenger Corridor! Previous state saved, mode set to Adventure.");
            translationBuilder.add("command.tuanzis_mod.corridor.leave_success", "Left Scavenger Corridor! Previous inventory and state fully restored.");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE, "Black Box Data Core Case");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE.asItem(), "Black Box Data Core Case");
            translationBuilder.add("container.tuanzis_mod.blackbox_core_case", "Black Box Data Core Case");
            translationBuilder.add("jei.tuanzis_mod.blackbox_core_case.description", "【Black Box Data Core Case】\nA high-value electronic and intelligence supply container in the Scavenger Corridor, combining reinforced server chassis with a flight black box.\n\n§eAppearance & Features:\n1. §bPrecision Alloy Chassis: Matte black alloy casing with dark silver corner reinforcements, cyan light strips, status indicator LEDs, and a circular decode port.\n2. §bData Antenna: Short antenna on top with a floating, gently pulsating blue energy dot.\n3. §bAmbient Feedback: Emits subtle hard drive spinning and electrical hum when nearby, and bursts with cyan data particles upon opening.\n4. §bHigh Capacity: Contains 27 secure slots for storing high-priority intelligence and electronic loot.");

            // Base Facility Blocks
            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_STASH_CABINET, "Base Stash Cabinet");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_STASH_CABINET.asItem(), "Base Stash Cabinet");
            translationBuilder.add("container.tuanzis_mod.base_stash_cabinet", "Base Personal Stash");
            translationBuilder.add("jei.tuanzis_mod.base_stash_cabinet.description", "【Base Stash Cabinet】\nA secure storage locker located in the player's private base in Scavenger Corridor.\n\n§eMechanics:\n1. §bPrivate Storage: Bound strictly to owner; unauthorized players cannot open.\n2. §bExpandable: Starts with 10 rows (90 slots), expandable up to 55 rows via the Upgrade Station.\n3. §bSmart Organization: Supports category/name filter and one-click auto sort.");

            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_UPGRADE_STATION, "Base Upgrade Station");
            translationBuilder.add(me.tuanzi.init.ModBlocks.BASE_UPGRADE_STATION.asItem(), "Base Upgrade Station");
            translationBuilder.add("container.tuanzis_mod.base_upgrade_station", "Base Upgrade Station");
            translationBuilder.add("jei.tuanzis_mod.base_upgrade_station.description", "【Base Upgrade Station】\nCentral facility in the player's base for system modifications and upgrades.\n\n§eMechanics:\n1. §bWeight Capacity: Upgrade individual soldier carry limits from Lv.1 to Lv.8 (+35kg each for overweight & overloaded thresholds).\n2. §bStash Expansion: Upgrade personal base stash from 10 rows to up to 55 rows.\n3. §bDirect Material Consumption: Safely draws required materials from player inventory.");

            // 6 Loot items
            translationBuilder.add(ModItems.SCAVENGER_BANDAGE_ROLL, "Field Pressure Bandage Roll");
            translationBuilder.add("item.tuanzis_mod.scavenger_bandage_roll.lore", "Lightweight compression bandage essential for battlefield triage.");
            translationBuilder.add("jei.tuanzis_mod.scavenger_bandage_roll.description", "【Field Pressure Bandage Roll】\nRarity: COMMON | Category: MEDICAL\nSize: 1x1 | Weight: 0.20 kg | Value: 800 Credits\nSearch Time: 1.2s\nUsed for emergency healing and base facility maintenance.");

            translationBuilder.add(ModItems.STASIS_GEL_INJECTOR, "Stasis Gel Injector");
            translationBuilder.add("item.tuanzis_mod.stasis_gel_injector.lore", "Medical injector charged with crystalline stasis compound.");
            translationBuilder.add("jei.tuanzis_mod.stasis_gel_injector.description", "【Stasis Gel Injector】\nRarity: UNCOMMON | Category: MEDICAL\nSize: 1x2 | Weight: 0.45 kg | Value: 2400 Credits\nSearch Time: 1.6s\nUsed for vital organ stabilization and base upgrades.");

            translationBuilder.add(ModItems.PHASE_RELAY_CHIP, "Phase Relay Chip");
            translationBuilder.add("item.tuanzis_mod.phase_relay_chip.lore", "Superconducting semiconductor etched with micro-phase logic paths.");
            translationBuilder.add("jei.tuanzis_mod.phase_relay_chip.description", "【Phase Relay Chip】\nRarity: RARE | Category: ELECTRONICS\nSize: 1x1 | Weight: 0.30 kg | Value: 6800 Credits\nSearch Time: 2.0s\nHigh-speed computational core used for advanced facility overhauls.");

            translationBuilder.add(ModItems.HYDRAULIC_SERVO_ARM, "Hydraulic Servo Arm");
            translationBuilder.add("item.tuanzis_mod.hydraulic_servo_arm.lore", "Industrial-grade powered exoskeleton actuator capable of massive torque.");
            translationBuilder.add("jei.tuanzis_mod.hydraulic_servo_arm.description", "【Hydraulic Servo Arm】\nRarity: EPIC | Category: INDUSTRIAL\nSize: 2x2 | Weight: 3.80 kg | Value: 19500 Credits\nSearch Time: 3.0s\nHeavy-duty reinforcement component for tactical weight systems.");

            translationBuilder.add(ModItems.SECTOR_07_CIPHER_CARD, "Sector-07 Cipher Card");
            translationBuilder.add("item.tuanzis_mod.sector_07_cipher_card.lore", "Quantum-encrypted military clearance card stamped with Sector 07 insignia.");
            translationBuilder.add("jei.tuanzis_mod.sector_07_cipher_card.description", "【Sector-07 Cipher Card】\nRarity: LEGENDARY | Category: KEYCARD\nSize: 1x1 | Weight: 0.10 kg | Value: 65000 Credits\nSearch Time: 0.8s\nHigh-value keycard utilized for top-tier system unlocks.");

            translationBuilder.add(ModItems.ABYSSAL_PRISM_CORE, "Abyssal Prism Core");
            translationBuilder.add("item.tuanzis_mod.abyssal_prism_core.lore", "Pulsating crystalline artifact harvesting void energy from dimension rifts.");
            translationBuilder.add("jei.tuanzis_mod.abyssal_prism_core.description", "【Abyssal Prism Core】\nRarity: MYTHIC | Category: RELIC\nSize: 2x3 | Weight: 6.50 kg | Value: 320000 Credits\nSearch Time: 4.5s\nPriceless mythic relic from the deepest corridors, bending spatial limits.");

            // 3 Backpacks
            translationBuilder.add(ModItems.FIELD_SLING_PACK, "Field Sling Pack (4x4)");
            translationBuilder.add("item.tuanzis_mod.field_sling_pack.lore", "Lightweight single-strap tactical pack providing a 4x4 inner grid.");
            translationBuilder.add("jei.tuanzis_mod.field_sling_pack.description", "【Field Sling Pack】\nRarity: COMMON | Category: BACKPACK\nSize: 2x2 | Weight: 1.20 kg | Value: 3000 Credits\nExpands tactical inventory by 4x4 slots when equipped.");

            translationBuilder.add(ModItems.TACTICAL_ASSAULT_PACK, "Tactical Assault Pack (6x5)");
            translationBuilder.add("item.tuanzis_mod.tactical_assault_pack.lore", "Military double-strap tactical pack providing a 6x5 inner grid.");
            translationBuilder.add("jei.tuanzis_mod.tactical_assault_pack.description", "【Tactical Assault Pack】\nRarity: RARE | Category: BACKPACK\nSize: 3x3 | Weight: 2.50 kg | Value: 15000 Credits\nExpands tactical inventory by 6x5 slots when equipped.");

            translationBuilder.add(ModItems.EXPEDITION_HEAVY_RIG, "Expedition Heavy Rig (8x6)");
            translationBuilder.add("item.tuanzis_mod.expedition_heavy_rig.lore", "Exoskeleton-assisted expedition rig providing a massive 8x6 inner grid.");
            translationBuilder.add("jei.tuanzis_mod.expedition_heavy_rig.description", "【Expedition Heavy Rig】\nRarity: LEGENDARY | Category: BACKPACK\nSize: 3x4 | Weight: 4.50 kg | Value: 58000 Credits\nExpands tactical inventory by 8x6 slots when equipped.");

            // 4 Safeboxes
            translationBuilder.add(ModItems.PROTO_LOCKBOX_1X2, "Proto Lockbox (1x2)");
            translationBuilder.add("item.tuanzis_mod.proto_lockbox_1x2.lore", "Basic tactical black box with guaranteed death retention. 1x2 inner space.");
            translationBuilder.add("jei.tuanzis_mod.proto_lockbox_1x2.description", "【Proto Lockbox】\nRarity: COMMON | Category: SAFEBOX\nSize: 1x2 | Inner: 1x2\nGuaranteed protection upon death; contained items never drop.");

            translationBuilder.add(ModItems.REINFORCED_SAFEBOX_2X2, "Reinforced Safebox (2x2)");
            translationBuilder.add("item.tuanzis_mod.reinforced_safebox_2x2.lore", "Hardened titanium safebox with guaranteed death retention. 2x2 inner space.");
            translationBuilder.add("jei.tuanzis_mod.reinforced_safebox_2x2.description", "【Reinforced Safebox】\nRarity: RARE | Category: SAFEBOX\nSize: 2x2 | Inner: 2x2\nGuaranteed protection upon death; contained items never drop.");

            translationBuilder.add(ModItems.CIPHER_SAFEBOX_2X3, "Cipher Safebox (2x3)");
            translationBuilder.add("item.tuanzis_mod.cipher_safebox_2x3.lore", "Quantum-shielded safebox with guaranteed death retention. 2x3 inner space.");
            translationBuilder.add("jei.tuanzis_mod.cipher_safebox_2x3.description", "【Cipher Safebox】\nRarity: EPIC | Category: SAFEBOX\nSize: 2x3 | Inner: 2x3\nGuaranteed protection upon death; contained items never drop.");

            translationBuilder.add(ModItems.AEGIS_CORE_VAULT_3X3, "Aegis Core Vault (3x3)");
            translationBuilder.add("item.tuanzis_mod.aegis_core_vault_3x3.lore", "Mythic Aegis tactical vault with guaranteed death retention. 3x3 inner space.");
            translationBuilder.add("jei.tuanzis_mod.aegis_core_vault_3x3.description", "【Aegis Core Vault】\nRarity: MYTHIC | Category: SAFEBOX\nSize: 3x3 | Inner: 3x3\nGuaranteed protection upon death; contained items never drop.");

            // GUI & States
            translationBuilder.add("container.tuanzis_mod.corridor_loadout", "Corridor Tactical Loadout");
            translationBuilder.add("container.tuanzis_mod.scavenger_tactical", "Corridor Tactical Scavenge");
            translationBuilder.add("gui.tuanzis_mod.scavenger.backpack", "Tactical Backpack");
            translationBuilder.add("gui.tuanzis_mod.scavenger.safebox", "Safebox (Death Protected)");
            translationBuilder.add("gui.tuanzis_mod.scavenger.container", "Scavenge Target");
            translationBuilder.add("gui.tuanzis_mod.scavenger.base_stash", "Base Central Stash");
            translationBuilder.add("gui.tuanzis_mod.scavenger.weight", "Weight: %s / %s kg");
            translationBuilder.add("gui.tuanzis_mod.scavenger.overweight", "OVERWEIGHT");
            translationBuilder.add("gui.tuanzis_mod.scavenger.overloaded", "OVERLOADED (Sprinting Forbidden)");
            translationBuilder.add("gui.tuanzis_mod.scavenger.normal_weight", "Normal Weight");
            translationBuilder.add("gui.tuanzis_mod.scavenger.auto_sort", "Auto Sort");
            translationBuilder.add("gui.tuanzis_mod.scavenger.search_hint", "Click undiscovered item to focus search, R to rotate");
            translationBuilder.add("gui.tuanzis_mod.scavenger.level", "Level %s");
            translationBuilder.add("gui.tuanzis_mod.scavenger.upgrade", "Upgrade");
            translationBuilder.add("gui.tuanzis_mod.scavenger.max_level", "Max Level Reached");
            translationBuilder.add("gui.tuanzis_mod.scavenger.materials_insufficient", "Insufficient Materials");
            translationBuilder.add("gui.tuanzis_mod.scavenger.weight_system", "Weight System (Max Lv.8)");
            translationBuilder.add("gui.tuanzis_mod.scavenger.stash_system", "Base Stash Expansion (Max Lv.10)");

            // Rarity & Categories
            translationBuilder.add("scavenger.rarity.tuanzis_mod.common", "Common");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.uncommon", "Uncommon");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.rare", "Rare");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.epic", "Epic");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.legendary", "Legendary");
            translationBuilder.add("scavenger.rarity.tuanzis_mod.mythic", "Mythic");
            translationBuilder.add("scavenger.category.tuanzis_mod.medical", "Medical Supplies");
            translationBuilder.add("scavenger.category.tuanzis_mod.electronics", "Electronics");
            translationBuilder.add("scavenger.category.tuanzis_mod.industrial", "Industrial Parts");
            translationBuilder.add("scavenger.category.tuanzis_mod.keycard", "Keycard");
            translationBuilder.add("scavenger.category.tuanzis_mod.provision", "Provisions");
            translationBuilder.add("scavenger.category.tuanzis_mod.tool", "Tactical Tool");
            translationBuilder.add("scavenger.category.tuanzis_mod.relic", "Abyssal Relic");
            translationBuilder.add("scavenger.category.tuanzis_mod.backpack", "Tactical Backpack");
            translationBuilder.add("scavenger.category.tuanzis_mod.safebox", "Safebox");
            translationBuilder.add("scavenger.category.tuanzis_mod.misc", "Miscellaneous");

            // Tooltip attribute lines
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.size_and_weight", "Grid Size: %s | Weight: %s");
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.calibrated_value", "Calibrated Value: %s Gold");
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.backpack_capacity", "🎒 Backpack Storage: %s");
            translationBuilder.add("tooltip.tuanzis_mod.scavenger.safebox_capacity", "🔒 Safebox Storage: %s (Protected)");
            translationBuilder.add("gui.tuanzis_mod.scavenger_loadout", "Scavenger Corridor Tactical Loadout");

            // Scout Tactical Backpack (4x5)
            translationBuilder.add(ModItems.SCOUT_TACTICAL_PACK, "Scout Tactical Backpack (4x5)");
            translationBuilder.add("item.tuanzis_mod.scout_tactical_pack.lore", "Medium reconnaissance backpack providing 4x5 tactical grid storage.");
            translationBuilder.add("jei.tuanzis_mod.scout_tactical_pack.description", "【Scout Tactical Backpack】\nRarity: UNCOMMON\nCategory: Tactical Backpack | Size: 2x3 | Weight: 1.80 kg | Value: 7,500 Gold\nExpands a 4x5 internal tactical grid when equipped in Scavenger Corridor.");

            // Golden Pocket
            translationBuilder.add(ModItems.GOLDEN_POCKET, "Golden Pocket");
            translationBuilder.add("container.tuanzis_mod.golden_pocket", "Golden Pocket");
            translationBuilder.add("jei.tuanzis_mod.golden_pocket.description", "A portable storage item with a massive 6x9 (54 slots) capacity.\nRight-click while holding to open anytime.\n[Anti-Nesting] Cannot store other Golden Pockets, Shulker Boxes, or Blank/Structure Blueprints inside.\n[Litematica Integration] Fully integrated with Litematica, allowing the Material List to accurately recognize and tally items inside.");

            // Wither kills & Soulbound acquisition
            translationBuilder.add("chat.tuanzis_mod.witherkills.actionbar", "Wither Kills Progress: %s/%s");
            translationBuilder.add("chat.tuanzis_mod.witherkills.reward", "§6§l[Achievement] §eYou have slain §b%s§e Withers (player total damage share >= 90%%)! Dropped 1 §d[Soulbound]§e Enchanted Book near you!");
            translationBuilder.add("commands.tuanzis_mod.witherkills.player_only", "This command can only be executed by a player!");
            translationBuilder.add("commands.tuanzis_mod.witherkills.query.self", "§aTotal Withers slain (player total damage share >= 90%%): §e%s§a. Kills until next Soulbound book: §e%s§a.");
            translationBuilder.add("commands.tuanzis_mod.witherkills.query.other", "§aPlayer §b%s§a total Withers slain: §e%s§a, kills until next Soulbound book: §e%s§a.");
            translationBuilder.add("commands.tuanzis_mod.witherkills.add.success", "§aAdded §e%s§a Wither kills to player §b%s§a. Current total: §e%s§a.");
            translationBuilder.add("commands.tuanzis_mod.witherkills.set.success", "§aSet Wither kills of player §b%s§a to: §e%s§a.");
            translationBuilder.add("commands.tuanzis_mod.witherkills.reset.success", "§aReset Wither kills of player §b%s§a to 0.");
            translationBuilder.add("jei.tuanzis_mod.soulbound.description", "【Soulbound】Enchanted Book\n\n§eMechanics:\nItems with this enchantment remain in your inventory upon death and are not dropped.\nCannot be obtained through normal Enchanting Tables.\n\n§bAcquisition Methods:\n1. §eWarden Drop: 10% base chance (+2.5% per Looting level) when dealing >50% damage to a Warden and slaying it.\n2. §eWither Slaying Milestone: When total player damage accounts for >=90% of a Wither's total damage taken and a player lands the final blow, kill progress increments for that killer. Reaching 1,000 kills (and every 1,000 kills thereafter) drops 1 Soulbound enchanted book beside the killer!\n- Use command §b/witherkills§e to view your current progress.");

            // Decorative Coins Series
            for (CoinLangEntry entry : COIN_LANG_ENTRIES) {
                translationBuilder.add(entry.item(), entry.enName());
                translationBuilder.add("jei.tuanzis_mod." + entry.idPath() + ".description",
                        "[" + entry.enName() + "]\nA decorative banknote currency item with a face value of " + entry.enDenom() + ".\n\n§eDetails:\n1. §bDecorative Collectible: Stacks up to 64; ideal for display, server economy tokens, or collection.\n2. §bUnified Banknote Style: Part of a 15-denomination series (1 Fen to 100000 Yuan) sharing a consistent pixel-art banknote design with distinct color themes.");
            }

            // Decorative Chips Series
            for (ChipLangEntry entry : CHIP_LANG_ENTRIES) {
                translationBuilder.add(entry.block(), entry.enName());
                translationBuilder.add(entry.block().asItem(), entry.enName());
                translationBuilder.add("jei.tuanzis_mod." + entry.idPath() + ".description",
                        "[" + entry.enName() + "]\nA placeable decorative casino chip with a face value of " + entry.enDenom() + ".\n\n§eDetails:\n1. §bStackable Display: Right-click on a solid surface to place, and right-click again with the same chip to stack up to 8 chips in one block (single stack for 1-4, dual stacks for 5-8). Breaking drops the exact stacked count.\n2. §bUnified Style & Exchange: Part of an 8-denomination series (50 to 100000 Yuan) with consistent pixel-art styling and distinct color themes; freely 1:1 craft-exchangeable with the matching denomination banknote.\n3. §bCasino Betting: Included in #roulettecasino:bets by default and can be wagered directly on all casino machines.");
            }

            // MineVegas Casino JEI Descriptions
            translationBuilder.add("jei.tuanzis_mod.casino_guide.description", "[Casino Guide]\nRight-click to open an interactive 3D illustrated guide covering all 7 casino machines, recipes, croupier hiring, decorative blocks, and the Croupier's Hand.");
            translationBuilder.add("jei.tuanzis_mod.roulette_table.description", "[Roulette Table]\nA 2x2 casino table. Bet on Red, Black (2x), or Green (36x). Accepts ores/blocks in #roulettecasino:bets as well as all Tuanzi's Mod chips.");
            translationBuilder.add("jei.tuanzis_mod.blackjack_table.description", "[Blackjack Table]\nCrafted with a Croupier Badge to assign the dealer's appearance. Classic Blackjack with Hit, Stand, Double Down, and 2.5x Blackjack payouts.");
            translationBuilder.add("jei.tuanzis_mod.poker_table.description", "[Poker Table]\nCrafted with a Croupier Badge (or upgraded from a Blackjack Table while keeping its dealer). Plays Casino Hold'em against the dealer with payouts up to 100x for a Royal Flush.");
            translationBuilder.add("jei.tuanzis_mod.duck_derby.description", "[Duck Derby]\n4-lane racing machine supporting both solo play and 10-second multiplayer group races. 1st place pays 3x; 2nd place returns your bet.");
            translationBuilder.add("jei.tuanzis_mod.slot_machine.description", "[Slot Machine]\n2-block tall illuminated machine (leave 1 block spacing between adjacent machines). Place a bet and pull the lever to spin 3 reels.");
            translationBuilder.add("jei.tuanzis_mod.fortune_wheel.description", "[Fortune Wheel]\n3x3 spinning wheel machine with sectors paying from 0x up to 5x.");
            translationBuilder.add("jei.tuanzis_mod.plinko.description", "[Plinko]\n3x3 vertical pegboard game. Drop 1 to 3 balls per round into pockets paying 0.25x to 8x.");
            translationBuilder.add("jei.tuanzis_mod.dealer_station.description", "[Dealer Station]\nJob site block for the Croupier villager profession, which offers Croupier Hiring Cards.");
            translationBuilder.add("jei.tuanzis_mod.croupier_hiring_card.description", "[Croupier Hiring Card]\nRight-click a Croupier villager (or compatible Easy NPC) to hire them and receive a Croupier Badge for crafting Blackjack and Poker tables.");
            translationBuilder.add("jei.tuanzis_mod.croupier_badge.description", "[Croupier Badge]\nStores a hired croupier's appearance and is used as the core ingredient for Blackjack and Poker tables.");
            translationBuilder.add("jei.tuanzis_mod.croupier_hand.description", "[Croupier's Hand]\nCreative-only casino configuration tool. Right-click air for global casino rules (bets, payouts, odds/bias, survival break protection); right-click a machine for per-machine overrides; copy and sneak+right-click to paste settings.");
            translationBuilder.add("jei.tuanzis_mod.casino_speaker.description", "[Casino Speaker]\nMountable on floors, walls, or ceilings. Right-click to toggle synchronized casino lounge music across a 48-block range while muting vanilla background music.");

            // Mod Config Screen & Command Translations
            translationBuilder.add("gui.tuanzis_mod.config.title", "Tuanzi's Mod Configuration");
            translationBuilder.add("gui.tuanzis_mod.config.enable_casino_recipes", "Casino Core Recipes & Acquisition");
            translationBuilder.add("gui.tuanzis_mod.config.enable_casino_recipes.tooltip", "When disabled, casino game machines, mechanisms, dealer stations, and casino guides cannot be crafted in survival, and croupier hiring card villager trades are disabled.");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode", "Trauma Bar HUD Conflict Placement");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode.tooltip", "Choose where to place the Desperate Stand Trauma Bar when it overlaps with another hotbar HUD such as the Heat Gauge.");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode.above_conflict", "2px Above Conflicting HUD");
            translationBuilder.add("gui.tuanzis_mod.config.trauma_hud_conflict_mode.right_center", "Right Middle of Screen");
            translationBuilder.add("gui.tuanzis_mod.config.overworld_max_build_height", "Overworld Max Build Height");
            translationBuilder.add("gui.tuanzis_mod.config.overworld_max_build_height.label", "Overworld Build Height Limit (%d ~ %d, max Y = height - 1):");
            translationBuilder.add("gui.tuanzis_mod.config.overworld_max_build_height.tooltip", "Set the Overworld build height upper bound (%d ~ %d). For example, 320 allows building up to Y=319 (vanilla), and 2032 allows up to Y=2031. Supports hot-reload.");
            translationBuilder.add("gui.tuanzis_mod.config.preset_vanilla", "Min %d");
            translationBuilder.add("gui.tuanzis_mod.config.preset_max", "Max %d");
            translationBuilder.add("gui.tuanzis_mod.config.casino_scope_note", "Note: Disabling only affects the 7 game machines, their mechanisms, dealer station, croupier hiring card trade, and casino guide. Chairs, TVs, speakers, casinodeco decor blocks, and chips/coins remain unaffected, and placed blocks still drop normally.");
            translationBuilder.add("gui.tuanzis_mod.config.remote_server_note", "Connected to a remote server: changes here only affect local config. Server recipes follow server config and /tuanzis_mod config.");
            translationBuilder.add("gui.tuanzis_mod.config.save", "Save & Apply");
            translationBuilder.add("commands.tuanzis_mod.config.status_on", "§aON (true)");
            translationBuilder.add("commands.tuanzis_mod.config.status_off", "§cOFF (false)");
            translationBuilder.add("commands.tuanzis_mod.config.query_casino_recipes", "§7[Tuanzi's Mod] §fCasino Core Recipes & Acquisition (enableCasinoRecipes): %s");
            translationBuilder.add("commands.tuanzis_mod.config.set_casino_recipes", "§7[Tuanzi's Mod] §fSet enableCasinoRecipes to %s§f, reloading recipes...");
            translationBuilder.add("commands.tuanzis_mod.config.query_trauma_hud_mode", "§7[Tuanzi's Mod] §fTrauma Bar HUD Conflict Placement (traumaHudConflictMode): §b%s");
            translationBuilder.add("commands.tuanzis_mod.config.set_trauma_hud_mode", "§7[Tuanzi's Mod] §fSet traumaHudConflictMode to: §b%s");
            translationBuilder.add("commands.tuanzis_mod.config.query_overworld_max_build_height", "§7[Tuanzi's Mod] §fOverworld Max Build Height (overworldMaxBuildHeight): §b%s §7(max placeable Y=%s)");
            translationBuilder.add("commands.tuanzis_mod.config.set_overworld_max_build_height", "§7[Tuanzi's Mod] §fSet overworldMaxBuildHeight to §b%s §7(max placeable Y=%s)§f, synced and hot-reloaded.");
            translationBuilder.add("commands.tuanzis_mod.config.reloaded", "§7[Tuanzi's Mod] §fReloaded config from disk and synced settings (enableCasinoRecipes: %s§f, overworldMaxBuildHeight: §b%s §7[max Y=%s]§f).");

            // Easel & Printable Canvas System English Translations
            translationBuilder.add(me.tuanzi.init.ModBlocks.EASEL, "Easel");
            translationBuilder.add(me.tuanzi.init.ModBlocks.EASEL.asItem(), "Easel");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTER_3D, "3D Printer");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTER_3D.asItem(), "3D Printer");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COPIER, "Copier");
            translationBuilder.add(me.tuanzi.init.ModBlocks.COPIER.asItem(), "Copier");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PAPER_SHREDDER, "Paper Shredder");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PAPER_SHREDDER.asItem(), "Paper Shredder");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTED_MODEL, "Printed Model");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTED_MODEL.asItem(), "Printed Model");
            translationBuilder.add(me.tuanzi.init.ModBlocks.PRINTED_MODEL_PART, "Printed Model Part");
            translationBuilder.add(me.tuanzi.init.ModBlocks.CANVAS_BASE_BLOCK, "Canvas White Base");
            translationBuilder.add(ModItems.CANVAS, "Canvas");
            translationBuilder.add(ModItems.PRINT_MATERIAL, "Print Material");

            translationBuilder.add("container.tuanzis_mod.easel", "Easel");
            translationBuilder.add("container.tuanzis_mod.printer_3d", "3D Printer");
            translationBuilder.add("container.tuanzis_mod.copier", "Copier");
            translationBuilder.add("container.tuanzis_mod.paper_shredder", "Paper Shredder");

            translationBuilder.add("canvas.tuanzis_mod.type.unset", "Unset");
            translationBuilder.add("canvas.tuanzis_mod.type.2d", "2D Flat");
            translationBuilder.add("canvas.tuanzis_mod.type.3d", "3D Voxel");
            translationBuilder.add("canvas.tuanzis_mod.permission.private", "Private");
            translationBuilder.add("canvas.tuanzis_mod.permission.team_edit", "Team Edit");
            translationBuilder.add("canvas.tuanzis_mod.permission.public_read", "Public Read");
            translationBuilder.add("canvas.tuanzis_mod.permission.public_edit", "Public Edit");

            translationBuilder.add("tooltip.tuanzis_mod.canvas.size", "Size: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.type", "Type: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.voxels", "Non-Empty Voxels: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.permission", "Permission: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.owner", "Owner: %s");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.pending_upgrade", "§aUpgraded - place in Easel to center-expand data");
            translationBuilder.add("tooltip.tuanzis_mod.canvas.corrupted", "§cCorrupted or incompatible version (Read-Only)");
            translationBuilder.add("tooltip.tuanzis_mod.printed_model.scale", "Footprint: %s×%s×%s blocks");

            translationBuilder.add("gui.tuanzis_mod.easel.select_2d", "Set 2D");
            translationBuilder.add("gui.tuanzis_mod.easel.select_3d", "Set 3D");
            translationBuilder.add("gui.tuanzis_mod.easel.enter_edit", "Enter Space");
            translationBuilder.add("gui.tuanzis_mod.easel.save", "Save Canvas");
            translationBuilder.add("gui.tuanzis_mod.easel.permission", "Permission");
            translationBuilder.add("gui.tuanzis_mod.easel.reset", "Reset");
            translationBuilder.add("gui.tuanzis_mod.easel.export", "Export");
            translationBuilder.add("gui.tuanzis_mod.easel.insert_hint", "Insert a Canvas");
            translationBuilder.add("gui.tuanzis_mod.easel.info_line", "%s %s | Voxels:%s");
            translationBuilder.add("gui.tuanzis_mod.easel.unsaved_draft", "§6Unsaved draft pending");
            translationBuilder.add("gui.tuanzis_mod.easel.owner_short", "Owner: %s");
            translationBuilder.add("gui.tuanzis_mod.easel.occupied", "Space occupied");

            translationBuilder.add("gui.tuanzis_mod.printer.print_btn", "Print");
            translationBuilder.add("gui.tuanzis_mod.printer.cancel_btn", "Cancel");
            translationBuilder.add("gui.tuanzis_mod.printer.cost", "Material Cost: %s");
            translationBuilder.add("gui.tuanzis_mod.printer.voxels", "Voxels: %s / %s");
            translationBuilder.add("gui.tuanzis_mod.printer.status.ready", "Ready to print");
            translationBuilder.add("gui.tuanzis_mod.printer.status.no_canvas", "Insert Canvas & Material");
            translationBuilder.add("gui.tuanzis_mod.printer.status.unset_type", "Select 2D or 3D in Easel first");
            translationBuilder.add("gui.tuanzis_mod.printer.status.empty_canvas", "Canvas is empty");
            translationBuilder.add("gui.tuanzis_mod.printer.status.exceeds_limit", "Exceeds print voxel limit!");
            translationBuilder.add("gui.tuanzis_mod.printer.status.no_material", "Insert print material!");
            translationBuilder.add("gui.tuanzis_mod.printer.status.output_full", "Output slot is full!");
            translationBuilder.add("gui.tuanzis_mod.printer.status.corrupted", "Canvas data corrupted");
            translationBuilder.add("gui.tuanzis_mod.printer.status.printing", "Printing: %s / %s");
            translationBuilder.add("gui.tuanzis_mod.printer.status.waiting_material", "Waiting for material: %s / %s");

            translationBuilder.add("gui.tuanzis_mod.copier.copy_btn", "Copy");
            translationBuilder.add("gui.tuanzis_mod.copier.status.ready", "Ready to copy");
            translationBuilder.add("gui.tuanzis_mod.copier.status.no_model", "Insert Model & Material");
            translationBuilder.add("gui.tuanzis_mod.copier.status.disabled", "Copying disabled by server");
            translationBuilder.add("gui.tuanzis_mod.copier.status.copying", "Copying: %s / %s");
            translationBuilder.add("gui.tuanzis_mod.copier.status.waiting_material", "Waiting for material: %s / %s");

            translationBuilder.add("gui.tuanzis_mod.paper_shredder.shred_btn", "Shred");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.confirm_btn", "Confirm");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.cancel_btn", "Cancel");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.insert_hint", "Insert Canvas to shred");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.refund_info", "Refund: Paper×%s, White Dye×1, String×1");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.no_block_refund_hint", "§cNote: Does NOT refund blocks inside Canvas");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.not_owner", "Only the Canvas owner can shred this!");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.in_use", "Canvas is currently being edited!");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.warn_title", "⚠ Confirm Permanent Shred");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.warn_line1", "Canvas data will be permanently lost!");
            translationBuilder.add("gui.tuanzis_mod.paper_shredder.warn_line2", "No build blocks inside will be refunded!");

            translationBuilder.add("message.tuanzis_mod.canvas.no_sleep", "You cannot sleep in the Canvas Space.");
            translationBuilder.add("message.tuanzis_mod.canvas.already_in", "You are already inside a Canvas Space!");
            translationBuilder.add("message.tuanzis_mod.canvas.not_in", "You are not inside a Canvas Space!");
            translationBuilder.add("message.tuanzis_mod.canvas.no_canvas", "No valid Canvas in the Easel!");
            translationBuilder.add("message.tuanzis_mod.canvas.select_type_first", "Please select 2D or 3D in the Easel first!");
            translationBuilder.add("message.tuanzis_mod.canvas.type_locked", "Canvas type is already locked!");
            translationBuilder.add("message.tuanzis_mod.canvas.3d_size_limit", "Size 256 only supports 2D Canvas (3D max is 128)!");
            translationBuilder.add("message.tuanzis_mod.canvas.dim_missing", "Canvas Space dimension could not be found!");
            translationBuilder.add("message.tuanzis_mod.canvas.quota_exceeded", "Reached per-player canvas limit (%s)!");
            translationBuilder.add("message.tuanzis_mod.canvas.private_denied", "This Canvas is private!");
            translationBuilder.add("message.tuanzis_mod.canvas.team_denied", "Only the owner or teammates can access this Canvas!");
            translationBuilder.add("message.tuanzis_mod.canvas.public_disabled", "Public canvases are disabled by server configuration!");
            translationBuilder.add("message.tuanzis_mod.canvas.no_permission", "You do not have permission to enter this Canvas!");
            translationBuilder.add("message.tuanzis_mod.canvas.no_edit_permission", "Read-only access: cannot save or edit this Canvas!");
            translationBuilder.add("message.tuanzis_mod.canvas.only_owner_perm", "Only the owner or OP can change permissions!");
            translationBuilder.add("message.tuanzis_mod.canvas.only_owner_allow", "Only the owner or OP can grant collaborator access!");
            translationBuilder.add("message.tuanzis_mod.canvas.corrupted_readonly", "Canvas data is corrupted/incompatible; opened in read-only protection!");
            translationBuilder.add("message.tuanzis_mod.canvas.entered_edit", "Entered Canvas Space (%s×%s×%s). Run /canvas exit to leave.");
            translationBuilder.add("message.tuanzis_mod.canvas.entered_readonly", "Entered Canvas Space in read-only mode. Run /canvas exit to leave.");
            translationBuilder.add("message.tuanzis_mod.canvas.entered_readonly_locked", "Canvas is currently edited by someone else; switched to read-only mode!");
            translationBuilder.add("message.tuanzis_mod.canvas.exited", "Exited Canvas Space and saved draft. Click 'Save Canvas' on the Easel to commit.");
            translationBuilder.add("message.tuanzis_mod.canvas.forced_exit_easel_removed", "Easel was removed; draft saved and returned to your previous position!");
            translationBuilder.add("message.tuanzis_mod.canvas.save_success", "Canvas saved! (%s non-empty voxels)");
            translationBuilder.add("message.tuanzis_mod.canvas.save_fail", "Failed to save Canvas; check server logs!");
            translationBuilder.add("message.tuanzis_mod.canvas.reset_success", "Canvas reset to empty.");
            translationBuilder.add("message.tuanzis_mod.canvas.export_success", "Exported Canvas backup: %s");
            translationBuilder.add("message.tuanzis_mod.canvas.export_fail", "No Canvas file found to export!");
            translationBuilder.add("message.tuanzis_mod.canvas.readonly_action_denied", "Cannot place or break blocks in read-only mode!");
            translationBuilder.add("message.tuanzis_mod.canvas.out_of_bounds", "Out of Canvas bounds!");
            translationBuilder.add("message.tuanzis_mod.canvas.block_forbidden", "Containers (except Shulker Boxes), redstone machines, and restricted blocks are forbidden in Canvas Space!");
            translationBuilder.add("message.tuanzis_mod.canvas.exit_blocked_utility_remaining", "Cannot leave Canvas Space: %s temporary utility block(s) still remain (first at %s, %s, %s)!");
            translationBuilder.add("message.tuanzis_mod.canvas.utility_auto_recovered", "Automatically packed and returned %s remaining utility item(s) from Canvas Space.");
            translationBuilder.add("message.tuanzis_mod.canvas.utility_queued_return", "Overflow recovered items were added to your pending return queue and will be delivered when inventory space is available.");
            translationBuilder.add("message.tuanzis_mod.canvas.cannon_out_of_bounds_skipped", "[Canvas Space] Skipped %s blueprint block(s) outside Canvas bounds [0..%s, 0..%s, 0..%s] (first at %s, %s, %s).");
            translationBuilder.add("message.tuanzis_mod.canvas.cannon_forbidden_skipped", "[Canvas Space] Skipped %s restricted block(s) and %s entity(ies) disallowed by Canvas Space rules.");
            translationBuilder.add("message.tuanzis_mod.canvas.border_on", "Canvas boundary wireframe enabled.");
            translationBuilder.add("message.tuanzis_mod.canvas.border_off", "Canvas boundary wireframe hidden.");
            translationBuilder.add("message.tuanzis_mod.canvas.noclip_on", "Temporary spectator noclip enabled (/canvas noclip off to exit).");
            translationBuilder.add("message.tuanzis_mod.canvas.noclip_off", "Spectator noclip disabled.");
            translationBuilder.add("message.tuanzis_mod.canvas.base_cleared", "Cleared system white canvas base.");
            translationBuilder.add("message.tuanzis_mod.canvas.base_restored", "Restored system white canvas base.");
            translationBuilder.add("message.tuanzis_mod.canvas.granted_owner", "Granted co-edit access to %s.");
            translationBuilder.add("message.tuanzis_mod.canvas.granted_target", "You have been granted co-edit access to this Canvas!");
            translationBuilder.add("message.tuanzis_mod.canvas.revoked_owner", "Revoked co-edit access from %s.");
            translationBuilder.add("message.tuanzis_mod.canvas.revoked_target", "Your co-edit access was revoked; switched to read-only.");
            translationBuilder.add("message.tuanzis_mod.canvas.mode_hot_creative", "Config hot-reloaded: switched to Canvas Creative Mode (survival inventory safely stored).");
            translationBuilder.add("message.tuanzis_mod.canvas.mode_hot_survival", "Config hot-reloaded: switched to Canvas Survival Flight Mode (inventory restored).");
            translationBuilder.add("message.tuanzis_mod.canvas.pulled_back_to_bounds", "Moved outside allowed area; pulled back to Canvas center!");
            translationBuilder.add("message.tuanzis_mod.easel.occupied_break_denied", "Cannot break Easel while players are inside its Canvas Space!");
            translationBuilder.add("message.tuanzis_mod.easel.occupied_action_denied", "Wait for players to exit the Canvas Space first!");
            translationBuilder.add("message.tuanzis_mod.printer.print_success", "Printed model! Consumed %s Print Material.");
            translationBuilder.add("message.tuanzis_mod.printer.cancelled", "Printing cancelled; refunded %s Print Material.");
            translationBuilder.add("message.tuanzis_mod.printer.err_no_canvas", "Insert a Canvas first!");
            translationBuilder.add("message.tuanzis_mod.printer.err_unset_type", "Select 2D or 3D type on the Easel first!");
            translationBuilder.add("message.tuanzis_mod.printer.err_empty_canvas", "Cannot print an empty Canvas!");
            translationBuilder.add("message.tuanzis_mod.printer.err_exceeds_limit", "Non-empty voxel count exceeds server limit!");
            translationBuilder.add("message.tuanzis_mod.printer.err_no_material", "Insufficient Print Material!");
            translationBuilder.add("message.tuanzis_mod.printer.err_output_full", "Output slot is full!");
            translationBuilder.add("message.tuanzis_mod.printer.err_corrupted", "Canvas data is corrupted!");
            translationBuilder.add("message.tuanzis_mod.printer.err_no_permission", "You do not have permission to print this canvas!");
            translationBuilder.add("message.tuanzis_mod.copier.copy_success", "Copied model! Consumed %s Print Material.");
            translationBuilder.add("message.tuanzis_mod.copier.cancelled", "Copying cancelled; refunded %s Print Material.");
            translationBuilder.add("message.tuanzis_mod.copier.disabled", "Copier is disabled by server configuration!");
            translationBuilder.add("message.tuanzis_mod.copier.err_no_model", "Insert a Printed Model to copy!");
            translationBuilder.add("message.tuanzis_mod.copier.err_no_permission", "You do not have permission to copy this model!");
            translationBuilder.add("message.tuanzis_mod.copier.err_corrupted", "Model data is invalid or corrupted!");
            translationBuilder.add("message.tuanzis_mod.copier.err_output_full", "Output slot is full or incompatible!");
            translationBuilder.add("message.tuanzis_mod.copier.err_no_material", "Insufficient Print Material!");
            translationBuilder.add("message.tuanzis_mod.canvas.void_returned", "Your Canvas fell into the void and was teleported back to you!");
            translationBuilder.add("message.tuanzis_mod.canvas.void_returned_to_origin", "Your Canvas fell into the void and was returned to your pre-Canvas location!");
            translationBuilder.add("message.tuanzis_mod.canvas.void_returned_offline", "Automatically returned %s Canvas(es) rescued from the void while you were offline!");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.confirm_required", "Please confirm shredding in the second prompt first!");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.no_canvas", "Insert a Canvas to shred first!");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.not_owner", "Permission denied: Only the Canvas owner can shred their own Canvas!");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.in_use", "This Canvas is currently open in Canvas Space; exit first!");
            translationBuilder.add("message.tuanzis_mod.paper_shredder.success", "Canvas permanently shredded! Refunded crafting materials: Paper×%s, White Dye×1, String×1 (excluding built blocks).");

            translationBuilder.add("jei.tuanzis_mod.easel.description", "[Easel]\nPlace and right-click to insert a Canvas and enter its isolated Canvas Space for building.\n\n§eFeatures:\n1. Choose 2D Flat (thickness 1) or 3D Voxel (up to 128³) before first edit.\n2. Every Canvas has its own isolated void dimension with standard origin (0, 0, 0), so players never see other builds. Borders highlight X (Blue), Y (Yellow), and Z (Red) axes from (0, 0, 0).\n3. Supports /canvas exit, /canvas border, /canvas noclip, and /canvas base clear|restore.\n4. Exiting saves a draft automatically; click 'Save Canvas' on the Easel to commit.");
            translationBuilder.add("jei.tuanzis_mod.canvas.description", "[Canvas]\nStores creative works across sizes 16/32/64/128/256 (3D max 128). Voxel data is stored in compressed files under painted/ for effortless cross-world transfer.\n\n§eDamage Protection:\nImmune to fire, lava, cactus, explosions, and void drops (automatically returns to its owner). Can only be destroyed via the Paper Shredder (or vanilla despawn).\n\n§eUtility Block Support:\nShulker Boxes, Blueprint Cannons, and Blueprint Tables can be temporarily placed inside Canvas Space (including an 8-block outer buffer) to assist building; they are excluded from saved voxels and must be collected before leaving.\n\n§eCrafting & Upgrade:\n1. 16×16 Canvas: Paper + White Dye + String.\n2. Upgrade: Surround a Canvas with 8 Paper to expand 16→32→64→128→256 (3D stops at 128), centering existing voxels automatically.");
            translationBuilder.add("jei.tuanzis_mod.print_material.description", "[Print Material]\nConsumable feedstock for the 3D Printer and Copier (default 1 per 256 non-empty voxels, scaled by print size).\n\n§eRecipe:§r Clay Ball + Resin Clump + Red/Green/Blue Dye + Ink Sac.");
            translationBuilder.add("jei.tuanzis_mod.printer_3d.description", "[3D Printer]\nTakes a saved Canvas and Print Material, lets you choose 1× miniature or multi-block scale, previews cost and limits, and prints a Printed Model.\n\n§eBatch Feeding (>64 Cost):§r Even when material cost exceeds 64, you can start printing with a live progress bar, feed material batches or hoppers continuously, and cancel anytime to refund consumed material.");
            translationBuilder.add("jei.tuanzis_mod.copier.description", "[Copier]\nTakes a Printed Model master and Print Material to produce an exact duplicate while preserving voxel data and checking permissions; supports >64 batch feeding, hopper input, progress bar, and cancel refund.");
            translationBuilder.add("jei.tuanzis_mod.paper_shredder.description", "[Paper Shredder]\nThe only machine capable of permanently destroying a Canvas.\n\n§eRules & Safety:\n1. Strict Ownership: Only the Canvas owner can shred their own Canvas (blank unowned Canvases have no owner restriction).\n2. Two-Step Confirmation: Clicking 'Shred' prompts a prominent confirmation warning.\n3. Material Refund: Archives voxel data, frees the owner's Canvas quota slot, and refunds the Canvas's own crafting materials (Paper, White Dye, String)—§cNEVER refunds blocks placed inside the Canvas!\n\n§eRecipe:§r Top: Iron Ingot, Shears, Iron Ingot; Middle: Iron Ingot, Hopper, Iron Ingot; Bottom: Stone Bricks, Redstone, Stone Bricks.");
            translationBuilder.add("jei.tuanzis_mod.printed_model.description", "[Printed Model]\nStatic baked mesh decorative block printed from a Canvas, with greedy-merged collision boxes (2D supports floor, wall, and ceiling mounting with bottom-left to top-right origin alignment). Sneak + empty-hand right-click any placed model to rotate it 90° clockwise. Breaking drops only itself, never the Canvas.");

            // Board Games (Gomoku, Chinese Chess, Chess) English translations
            translationBuilder.add(me.tuanzi.init.ModBlocks.GOMOKU, "Gomoku Board");
            translationBuilder.add(me.tuanzi.init.ModBlocks.GOMOKU.asItem(), "Gomoku Board");
            translationBuilder.add(me.tuanzi.init.ModBlocks.CCHESS, "Chinese Chess Board");
            translationBuilder.add(me.tuanzi.init.ModBlocks.CCHESS.asItem(), "Chinese Chess Board");
            translationBuilder.add(me.tuanzi.init.ModBlocks.WCHESS, "Chess Board");
            translationBuilder.add(me.tuanzi.init.ModBlocks.WCHESS.asItem(), "Chess Board");

            translationBuilder.add("subtitles.tuanzis_mod.block.board_game.piece", "Chess piece placed");
            translationBuilder.add("subtitles.tuanzis_mod.block.board_game.reset", "Board reset");

            translationBuilder.add("gui.tuanzis_mod.board_game.side.black", "Black");
            translationBuilder.add("gui.tuanzis_mod.board_game.side.white", "White");
            translationBuilder.add("gui.tuanzis_mod.board_game.side.red", "Red");
            translationBuilder.add("gui.tuanzis_mod.board_game.confirm_waiting", "Confirm & Wait");
            translationBuilder.add("gui.tuanzis_mod.board_game.cancel_waiting", "Cancel");
            translationBuilder.add("gui.tuanzis_mod.board_game.auto_fill", "Auto-Match");
            translationBuilder.add("gui.tuanzis_mod.board_game.accept_challenge", "Accept & Start");
            translationBuilder.add("gui.tuanzis_mod.board_game.decline_challenge", "Leave");
            translationBuilder.add("gui.tuanzis_mod.board_game.resign", "Resign (Forfeit Wager)");
            translationBuilder.add("gui.tuanzis_mod.board_game.resign_confirm", "Click again to Resign!");
            translationBuilder.add("gui.tuanzis_mod.board_game.offer_draw", "Offer Draw");
            translationBuilder.add("gui.tuanzis_mod.board_game.accept_draw", "Accept Draw (Refund)");
            translationBuilder.add("gui.tuanzis_mod.board_game.draw_sent", "Draw Offer Sent");
            translationBuilder.add("gui.tuanzis_mod.board_game.reject_draw", "Decline Draw");
            translationBuilder.add("gui.tuanzis_mod.board_game.host_side_btn", "Side: %s (Click to Switch)");
            translationBuilder.add("gui.tuanzis_mod.board_game.friendly_hint", "Friendly Match Mode");
            translationBuilder.add("gui.tuanzis_mod.board_game.wager_slot_hint", "Put any item left to wager");
            translationBuilder.add("gui.tuanzis_mod.board_game.wager_selected", "Wager: %s ×%s");
            translationBuilder.add("gui.tuanzis_mod.board_game.your_side", "Your Side: %s");
            translationBuilder.add("gui.tuanzis_mod.board_game.friendly_match", "Friendly Match (No Wager)");
            translationBuilder.add("gui.tuanzis_mod.board_game.host_wager_label", "Host Wager");
            translationBuilder.add("gui.tuanzis_mod.board_game.your_wager_label", "Your Wager");
            translationBuilder.add("gui.tuanzis_mod.board_game.wager_need_match", "Insert exact matching item and count");
            translationBuilder.add("gui.tuanzis_mod.board_game.match_actions_hint", "Match in progress. Choose an action:");

            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_title", "Waiting for Opponent...");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_host", "Host: %s (%s)");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_wager", "Wager: %s ×%s");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_friendly", "Friendly Match");
            translationBuilder.add("overlay.tuanzis_mod.board_game.waiting_join_hint", "Empty-hand Right-Click to Join");
            translationBuilder.add("overlay.tuanzis_mod.board_game.playing_turn", "Turn: %s (%s)");
            translationBuilder.add("overlay.tuanzis_mod.board_game.away_countdown", "⚠ %s away! Forfeit in %ss");
            translationBuilder.add("overlay.tuanzis_mod.board_game.draw_pending", "Draw offered (click piece box)");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_win", "%s (%s) Wins!");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_full", "Draw - Board Full");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_stalemate", "Draw - Stalemate");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_move_limit", "Draw - Move Limit");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_repeat", "Draw - Repetition");
            translationBuilder.add("overlay.tuanzis_mod.board_game.result_draw.draw_agreed", "Draw by Agreement");
            translationBuilder.add("overlay.tuanzis_mod.board_game.round_count", "⏹ Turns: %s ⏹");
            translationBuilder.add("overlay.tuanzis_mod.board_game.wager_returned", "Wagers Returned (%s ×%s)");
            translationBuilder.add("overlay.tuanzis_mod.board_game.wager_won", "Winner Claims: %s ×%s");
            translationBuilder.add("overlay.tuanzis_mod.board_game.click_box_reset", "Click piece box to reset");

            translationBuilder.add("message.tuanzis_mod.board_game.reset_done", "Board has been reset.");
            translationBuilder.add("message.tuanzis_mod.board_game.finished_hint", "Match finished! Click the piece box to reset the board.");
            translationBuilder.add("message.tuanzis_mod.board_game.match_full", "This board already has two players.");
            translationBuilder.add("message.tuanzis_mod.board_game.returned_to_seat", "Returned to seat; away countdown cleared.");
            translationBuilder.add("message.tuanzis_mod.board_game.not_your_turn", "It is not your turn!");
            translationBuilder.add("message.tuanzis_mod.board_game.waiting_with_wager", "Waiting lobby created with wager: %s ×%s. Leaving your seat cancels and refunds.");
            translationBuilder.add("message.tuanzis_mod.board_game.waiting_friendly", "Friendly match lobby created. Waiting for another player to right-click with an empty hand.");
            translationBuilder.add("message.tuanzis_mod.board_game.wager_refunded", "Waiting cancelled; your wager has been refunded.");
            translationBuilder.add("message.tuanzis_mod.board_game.cannot_play_self", "You cannot play against yourself!");
            translationBuilder.add("message.tuanzis_mod.board_game.host_offline", "Host is no longer available; waiting room cancelled.");
            translationBuilder.add("message.tuanzis_mod.board_game.wager_mismatch", "Your wager does not match the host's item and count!");
            translationBuilder.add("message.tuanzis_mod.board_game.match_started", "Match started! First: %s  VS  Second: %s");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_sent", "Draw offer sent to your opponent.");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_received", "%s offered a draw! Click the piece box to respond.");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_already_sent", "You already offered a draw.");
            translationBuilder.add("message.tuanzis_mod.board_game.draw_offer_rejected", "Your opponent declined the draw offer.");
            translationBuilder.add("message.tuanzis_mod.board_game.player_left_seat", "⚠ %s left their seat! Return within 60s or forfeit automatically.");
            translationBuilder.add("message.tuanzis_mod.board_game.not_enough_wager", "Not enough %s in your inventory (need ×%s)!");
            translationBuilder.add("message.tuanzis_mod.board_game.break_denied", "Cannot break the board during an active match! Resign or agree to a draw first.");
            translationBuilder.add("message.tuanzis_mod.board_game.result.win", "Game over! %s wins!");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_full", "Game over: Draw (board is full)!");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_stalemate", "Game over: Draw by stalemate!");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_move_limit", "Game over: Draw by move limit!");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_repeat", "Game over: Draw by repetition!");
            translationBuilder.add("message.tuanzis_mod.board_game.result.draw.draw_agreed", "Game over: Draw by agreement; wagers refunded!");
            translationBuilder.add("message.tuanzis_mod.cchess.check", "Check! You cannot leave your king in check!");

            translationBuilder.add("jei.tuanzis_mod.gomoku.description", "[Gomoku Board]\nTwo-player PVP 3×3 board game (Black first, White second).\n\n§eGameplay & Rules:\n1. First player empty-hand right-clicks to sit, pick Black/White, and optionally wager any item or leave empty for Friendly Match.\n2. Floating text displays side & wager (or Friendly Match) while waiting. Second player right-clicks to sit opposite and match the wager.\n3. Right-click intersections to place stones; first to connect 5 wins all wagered items.\n4. Click the stone box to resign or offer a draw; leaving seat for 60s forfeits automatically.\n\n§eRecipe:§r Top: Black Dye, Diamond, White Dye; Bottom: 3× Planks.");
            translationBuilder.add("jei.tuanzis_mod.cchess.description", "[Chinese Chess Board]\nTwo-player PVP 3×3 board game (Red first, Black second).\n\n§eGameplay & Rules:\n1. Host sits to choose Red/Black and wager/Friendly Match; challenger sits opposite to confirm.\n2. Full Xiangqi rules enforced (blocked horse/elephant, cannon screen, flying-general ban, checkmate/stalemate, perpetual check & 60-move draw).\n3. Click the piece box to resign/draw or reset after game over.\n\n§eRecipe:§r Top: Black Dye, Diamond, Red Dye; Bottom: 3× Planks.");
            translationBuilder.add("jei.tuanzis_mod.wchess.description", "[Chess Board]\nTwo-player PVP 3×3 board game (White first, Black second).\n\n§eGameplay & Rules:\n1. Host sits to choose White/Black and wager/Friendly Match; challenger sits opposite to confirm.\n2. Full Chess rules enforced (castling, en passant, auto-queen promotion, checkmate, stalemate, threefold repetition & 50-move rule).\n3. Click the piece box to resign/draw or reset after game over.\n\n§eRecipe:§r Top: Black Dye, Emerald, White Dye; Bottom: 3× Planks.");

            // Casino Statistics System English Translations
            translationBuilder.add("stat.tuanzis_mod.casinoButton", "Casino");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.all", "All");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.roulette", "Roulette");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.blackjack", "21");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.poker", "Poker");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.derby", "Derby");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.slots", "Slots");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.wheel", "Wheel");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.filter.plinko", "Plinko");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.scope.all", "All Casino Machines");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.summary.counts", "Played: %s  |  §aWins: %s§r  |  §cLosses: %s§r  |  §ePushes: %s§r");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.summary.win_rate", "Win Rate: %s");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.section.machines", "Machine Breakdown (Click to filter)");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.section.items", "Item Wager & Net Profit Breakdown");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.machine_row.stats", "Total:%s  §aW:%s§r  §cL:%s§r  §eP:%s§r");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.item", "Item");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.bet", "Bet");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.won", "Won");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.lost", "Lost");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.col.net", "Net");
            translationBuilder.add("gui.tuanzis_mod.casino_stats.empty", "No casino games played yet.");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.player_only", "§cSpecify a target player from the console (/casino stats player <player>)!");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.invalid_machine", "§cUnknown casino machine type: %s");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.header", "§6=== %s's Casino Stats [%s] ===");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.empty", "§7No casino records found.");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.summary", "§fPlayed: §e%s §7| §aWins: %s §7| §cLosses: %s §7| §ePushes: %s §7| §bWin Rate: %s");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.machine_line", "  §7- §f%s§7: Played %s (§aW %s §7/ §cL %s §7/ §eP %s§7)");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.items_header", "§eItem Wagers & Net Profit:");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.item_line", "  §7- §f%s§7: Bet §e%s §7| Won §a%s §7| Lost §c%s §7| Net %s");
            translationBuilder.add("commands.tuanzis_mod.casino_stats.reset_done", "§aReset %s's casino stats [%s].");
        }
    }
}

