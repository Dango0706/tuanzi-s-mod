package me.tuanzi.datagen;

import me.tuanzi.init.ModItems;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.concurrent.CompletableFuture;

public class ModModelProvider extends FabricModelProvider {
    private static final net.minecraft.client.data.models.model.ModelTemplate TINTED_CUBE_ALL = new net.minecraft.client.data.models.model.ModelTemplate(
            java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/tinted_cube_all")),
            java.util.Optional.empty(),
            TextureSlot.ALL
    );
    private static final net.minecraft.client.data.models.model.ModelTemplate TINTED_SLAB_BOTTOM = new net.minecraft.client.data.models.model.ModelTemplate(
            java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/tinted_slab")),
            java.util.Optional.empty(),
            TextureSlot.BOTTOM, TextureSlot.TOP, TextureSlot.SIDE
    );
    private static final net.minecraft.client.data.models.model.ModelTemplate TINTED_SLAB_TOP = new net.minecraft.client.data.models.model.ModelTemplate(
            java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/tinted_slab_top")),
            java.util.Optional.of("_top"),
            TextureSlot.BOTTOM, TextureSlot.TOP, TextureSlot.SIDE
    );
    private static final net.minecraft.client.data.models.model.ModelTemplate TINTED_STAIRS_STRAIGHT = new net.minecraft.client.data.models.model.ModelTemplate(
            java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/tinted_stairs")),
            java.util.Optional.empty(),
            TextureSlot.BOTTOM, TextureSlot.TOP, TextureSlot.SIDE
    );
    private static final net.minecraft.client.data.models.model.ModelTemplate TINTED_STAIRS_INNER = new net.minecraft.client.data.models.model.ModelTemplate(
            java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/tinted_inner_stairs")),
            java.util.Optional.of("_inner"),
            TextureSlot.BOTTOM, TextureSlot.TOP, TextureSlot.SIDE
    );
    private static final net.minecraft.client.data.models.model.ModelTemplate TINTED_STAIRS_OUTER = new net.minecraft.client.data.models.model.ModelTemplate(
            java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/tinted_outer_stairs")),
            java.util.Optional.of("_outer"),
            TextureSlot.BOTTOM, TextureSlot.TOP, TextureSlot.SIDE
    );

    public ModModelProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
        // 使用代理拦截模式动态在方块模型生成阶段注入带有幽蓝半透明力场屏障的 3D 实体模型
        java.util.function.Function<String, com.google.gson.JsonObject> readModelJson = (filename) -> {
            try {
                java.io.File rootDir = new java.io.File(".").getAbsoluteFile();
                java.io.File srcDir = null;
                for (int i = 0; i < 5; i++) {
                    java.io.File check = new java.io.File(rootDir, "src/main/resources");
                    if (check.exists() && check.isDirectory()) {
                        srcDir = check;
                        break;
                    }
                    rootDir = rootDir.getParentFile();
                    if (rootDir == null) break;
                }
                if (srcDir != null) {
                    java.io.File file = new java.io.File(srcDir, "assets/tuanzis_mod/models/block/" + filename);
                    if (file.exists()) {
                        try (java.io.FileReader reader = new java.io.FileReader(file)) {
                            return com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return null;
        };

        java.util.function.BiConsumer<net.minecraft.resources.Identifier, net.minecraft.client.data.models.model.ModelInstance> decoratedOutput =
                (id, modelInstance) -> {
                    String path = id.getPath();
                    if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/soul_merchant_station")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("soul_merchant_station.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            obj.addProperty("render_type", "minecraft:translucent");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/blueprint_cannon")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("blueprint_cannon.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/blueprint_table")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("blueprint_table.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/blackbox_core_case")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("blackbox_core_case.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/base_stash_cabinet")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("base_stash_cabinet.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/base_upgrade_station")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("base_upgrade_station.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/easel")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("easel.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/printer_3d")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("printer_3d.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/copier")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("copier.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("block/paper_shredder")) {
                        net.minecraft.client.data.models.model.ModelInstance customInstance = () -> {
                            com.google.gson.JsonObject obj = readModelJson.apply("paper_shredder.json");
                            if (obj == null) obj = new com.google.gson.JsonObject();
                            obj.addProperty("parent", "minecraft:block/block");
                            return obj;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customInstance);
                    } else if (id.getNamespace().equals("tuanzis_mod") &&
                            (path.equals("item/soul_merchant_station") ||
                                    path.equals("item/blueprint_cannon") ||
                                    path.equals("item/blueprint_table") ||
                                    path.equals("item/base_stash_cabinet") ||
                                    path.equals("item/base_upgrade_station") ||
                                    path.equals("item/easel") ||
                                    path.equals("item/printer_3d") ||
                                    path.equals("item/copier") ||
                                    path.equals("item/paper_shredder"))) {
                        net.minecraft.client.data.models.model.ModelInstance customItemInstance = () -> {
                            com.google.gson.JsonObject modelJson = new com.google.gson.JsonObject();
                            String parentName = "tuanzis_mod:" + path.replace("item/", "block/");
                            modelJson.addProperty("parent", parentName);

                            com.google.gson.JsonObject displayJson = new com.google.gson.JsonObject();

                            // thirdperson_righthand
                            com.google.gson.JsonObject thirdpersonRight = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot1 = new com.google.gson.JsonArray();
                            rot1.add(75);
                            rot1.add(45);
                            rot1.add(0);
                            thirdpersonRight.add("rotation", rot1);
                            com.google.gson.JsonArray trans1 = new com.google.gson.JsonArray();
                            trans1.add(0);
                            trans1.add(1.5);
                            trans1.add(0);
                            thirdpersonRight.add("translation", trans1);
                            com.google.gson.JsonArray scale1 = new com.google.gson.JsonArray();
                            scale1.add(0.25);
                            scale1.add(0.25);
                            scale1.add(0.25);
                            thirdpersonRight.add("scale", scale1);
                            displayJson.add("thirdperson_righthand", thirdpersonRight);

                            // thirdperson_lefthand
                            com.google.gson.JsonObject thirdpersonLeft = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot2 = new com.google.gson.JsonArray();
                            rot2.add(75);
                            rot2.add(45);
                            rot2.add(0);
                            thirdpersonLeft.add("rotation", rot2);
                            com.google.gson.JsonArray trans2 = new com.google.gson.JsonArray();
                            trans2.add(0);
                            trans2.add(1.5);
                            trans2.add(0);
                            thirdpersonLeft.add("translation", trans2);
                            com.google.gson.JsonArray scale2 = new com.google.gson.JsonArray();
                            scale2.add(0.25);
                            scale2.add(0.25);
                            scale2.add(0.25);
                            thirdpersonLeft.add("scale", scale2);
                            displayJson.add("thirdperson_lefthand", thirdpersonLeft);

                            // firstperson_righthand
                            com.google.gson.JsonObject firstpersonRight = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot3 = new com.google.gson.JsonArray();
                            rot3.add(0);
                            rot3.add(45);
                            rot3.add(0);
                            firstpersonRight.add("rotation", rot3);
                            com.google.gson.JsonArray trans3 = new com.google.gson.JsonArray();
                            trans3.add(1.13);
                            trans3.add(1.2);
                            trans3.add(1.13);
                            firstpersonRight.add("translation", trans3);
                            com.google.gson.JsonArray scale3 = new com.google.gson.JsonArray();
                            scale3.add(0.25);
                            scale3.add(0.25);
                            scale3.add(0.25);
                            firstpersonRight.add("scale", scale3);
                            displayJson.add("firstperson_righthand", firstpersonRight);

                            // firstperson_lefthand
                            com.google.gson.JsonObject firstpersonLeft = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot4 = new com.google.gson.JsonArray();
                            rot4.add(0);
                            rot4.add(225);
                            rot4.add(0);
                            firstpersonLeft.add("rotation", rot4);
                            com.google.gson.JsonArray trans4 = new com.google.gson.JsonArray();
                            trans4.add(1.13);
                            trans4.add(1.2);
                            trans4.add(1.13);
                            firstpersonLeft.add("translation", trans4);
                            com.google.gson.JsonArray scale4 = new com.google.gson.JsonArray();
                            scale4.add(0.25);
                            scale4.add(0.25);
                            scale4.add(0.25);
                            firstpersonLeft.add("scale", scale4);
                            displayJson.add("firstperson_lefthand", firstpersonLeft);

                            // ground
                            com.google.gson.JsonObject ground = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot5 = new com.google.gson.JsonArray();
                            rot5.add(0);
                            rot5.add(0);
                            rot5.add(0);
                            ground.add("rotation", rot5);
                            com.google.gson.JsonArray trans5 = new com.google.gson.JsonArray();
                            trans5.add(0);
                            trans5.add(3);
                            trans5.add(0);
                            ground.add("translation", trans5);
                            com.google.gson.JsonArray scale5 = new com.google.gson.JsonArray();
                            scale5.add(0.2);
                            scale5.add(0.2);
                            scale5.add(0.2);
                            ground.add("scale", scale5);
                            displayJson.add("ground", ground);

                            // gui
                            com.google.gson.JsonObject gui = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot6 = new com.google.gson.JsonArray();
                            rot6.add(30);
                            rot6.add(225);
                            rot6.add(0);
                            gui.add("rotation", rot6);
                            com.google.gson.JsonArray trans6Arr = new com.google.gson.JsonArray();
                            trans6Arr.add(0);
                            trans6Arr.add(-1.0);
                            trans6Arr.add(0);
                            gui.add("translation", trans6Arr);
                            com.google.gson.JsonArray scale6 = new com.google.gson.JsonArray();
                            scale6.add(0.55);
                            scale6.add(0.55);
                            scale6.add(0.55);
                            gui.add("scale", scale6);
                            displayJson.add("gui", gui);

                            // fixed
                            com.google.gson.JsonObject fixed = new com.google.gson.JsonObject();
                            com.google.gson.JsonArray rot7 = new com.google.gson.JsonArray();
                            rot7.add(0);
                            rot7.add(0);
                            rot7.add(0);
                            fixed.add("rotation", rot7);
                            com.google.gson.JsonArray trans7 = new com.google.gson.JsonArray();
                            trans7.add(0);
                            trans7.add(0);
                            trans7.add(0);
                            fixed.add("translation", trans7);
                            com.google.gson.JsonArray scale7 = new com.google.gson.JsonArray();
                            scale7.add(0.4);
                            scale7.add(0.4);
                            scale7.add(0.4);
                            fixed.add("scale", scale7);
                            displayJson.add("fixed", fixed);

                            modelJson.add("display", displayJson);
                            return modelJson;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, customItemInstance);

                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("item/paint_bucket")) {
                        net.minecraft.client.data.models.model.ModelInstance bucketInstance = () -> {
                            com.google.gson.JsonObject modelJson = new com.google.gson.JsonObject();
                            modelJson.addProperty("parent", "minecraft:item/generated");

                            com.google.gson.JsonObject textures = new com.google.gson.JsonObject();
                            textures.addProperty("layer0", "tuanzis_mod:item/paint_bucket_under");
                            textures.addProperty("layer1", "tuanzis_mod:item/paint_bucket_over");
                            modelJson.add("textures", textures);

                            com.google.gson.JsonArray tints = new com.google.gson.JsonArray();

                            com.google.gson.JsonObject tint0 = new com.google.gson.JsonObject();
                            tint0.addProperty("type", "minecraft:constant");
                            tint0.addProperty("value", -1);
                            tints.add(tint0);

                            com.google.gson.JsonObject tint1 = new com.google.gson.JsonObject();
                            tint1.addProperty("type", "minecraft:dye");
                            tint1.addProperty("default", -1);
                            tints.add(tint1);

                            modelJson.add("tints", tints);
                            return modelJson;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, bucketInstance);


                    } else if (id.getNamespace().equals("tuanzis_mod") && path.equals("item/paint_bucket")) {
                        net.minecraft.client.data.models.model.ModelInstance bucketInstance = () -> {
                            com.google.gson.JsonObject modelJson = new com.google.gson.JsonObject();
                            modelJson.addProperty("parent", "minecraft:item/generated");

                            com.google.gson.JsonObject textures = new com.google.gson.JsonObject();
                            textures.addProperty("layer0", "tuanzis_mod:item/paint_bucket_under");
                            textures.addProperty("layer1", "tuanzis_mod:item/paint_bucket_over");
                            modelJson.add("textures", textures);

                            com.google.gson.JsonArray tints = new com.google.gson.JsonArray();

                            com.google.gson.JsonObject tint0 = new com.google.gson.JsonObject();
                            tint0.addProperty("type", "minecraft:constant");
                            tint0.addProperty("value", -1);
                            tints.add(tint0);

                            com.google.gson.JsonObject tint1 = new com.google.gson.JsonObject();
                            tint1.addProperty("type", "minecraft:dye");
                            tint1.addProperty("default", -1);
                            tints.add(tint1);

                            modelJson.add("tints", tints);
                            return modelJson;
                        };
                        blockStateModelGenerator.modelOutput.accept(id, bucketInstance);
                    } else {
                        blockStateModelGenerator.modelOutput.accept(id, modelInstance);
                    }
                };

        // 创建临时生成器代理原本 of 输出
        BlockModelGenerators temporaryGenerator = new BlockModelGenerators(
                blockStateModelGenerator.blockStateOutput,
                blockStateModelGenerator.itemModelOutput,
                decoratedOutput
        );

        // 调用生成器以生成标准的方块状态和拦截后的完美 3D 立体模型
        temporaryGenerator.createTrivialCube(me.tuanzi.init.ModBlocks.SOUL_MERCHANT_STATION);

        // 显式触发生成包含完美手持 display 的 item 物品模型 JSON
        decoratedOutput.accept(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/soul_merchant_station"),
                () -> new com.google.gson.JsonObject()
        );
        decoratedOutput.accept(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/blueprint_cannon"),
                () -> new com.google.gson.JsonObject()
        );
        decoratedOutput.accept(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/blueprint_table"),
                () -> new com.google.gson.JsonObject()
        );
        decoratedOutput.accept(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/base_stash_cabinet"),
                () -> new com.google.gson.JsonObject()
        );
        decoratedOutput.accept(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/base_upgrade_station"),
                () -> new com.google.gson.JsonObject()
        );

        // 自动生成蓝图大炮与蓝图桌的简单 blockstate 并关联自定义拦截模型
        temporaryGenerator.createTrivialCube(me.tuanzi.init.ModBlocks.BLUEPRINT_CANNON);
        temporaryGenerator.createTrivialCube(me.tuanzi.init.ModBlocks.BLUEPRINT_TABLE);
        temporaryGenerator.createTrivialCube(me.tuanzi.init.ModBlocks.BASE_STASH_CABINET);
        temporaryGenerator.createTrivialCube(me.tuanzi.init.ModBlocks.BASE_UPGRADE_STATION);

        blockStateModelGenerator.createParticleOnlyBlock(me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE, me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE);

        // 画板、3D打印机、复印机与碎纸机（四向朝向 + 自定义低多边形方块/物品模型）
        for (net.minecraft.world.level.block.Block canvasMachine : new net.minecraft.world.level.block.Block[]{
                me.tuanzi.init.ModBlocks.EASEL,
                me.tuanzi.init.ModBlocks.PRINTER_3D,
                me.tuanzi.init.ModBlocks.COPIER,
                me.tuanzi.init.ModBlocks.PAPER_SHREDDER
        }) {
            net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(canvasMachine);
            String path = id.getPath();
            decoratedOutput.accept(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/" + path), com.google.gson.JsonObject::new);
            decoratedOutput.accept(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/" + path), com.google.gson.JsonObject::new);
            MultiVariant machineVariant = BlockModelGenerators.plainVariant(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/" + path));
            blockStateModelGenerator.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(canvasMachine).with(
                            PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING)
                                    .select(Direction.NORTH, machineVariant)
                                    .select(Direction.EAST, machineVariant.with(BlockModelGenerators.Y_ROT_90))
                                    .select(Direction.SOUTH, machineVariant.with(BlockModelGenerators.Y_ROT_180))
                                    .select(Direction.WEST, machineVariant.with(BlockModelGenerators.Y_ROT_270))
                    )
            );
        }

        // 画布空间白色系统底面方块
        blockStateModelGenerator.createTrivialCube(me.tuanzi.init.ModBlocks.CANVAS_BASE_BLOCK);
        // 打印模型主方块与占位方块（仅粒子模型，实体渲染由 BlockEntityRenderer 接管）
        blockStateModelGenerator.createParticleOnlyBlock(me.tuanzi.init.ModBlocks.PRINTED_MODEL, me.tuanzi.init.ModBlocks.CANVAS_BASE_BLOCK);
        blockStateModelGenerator.createParticleOnlyBlock(me.tuanzi.init.ModBlocks.PRINTED_MODEL_PART, me.tuanzi.init.ModBlocks.CANVAS_BASE_BLOCK);

        // 棋盘系统方块（仅粒子模型，3D 棋盘与棋子由 Bedrock BlockEntityRenderer 接管）
        blockStateModelGenerator.createParticleOnlyBlock(me.tuanzi.init.ModBlocks.GOMOKU, net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        blockStateModelGenerator.createParticleOnlyBlock(me.tuanzi.init.ModBlocks.CCHESS, net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        blockStateModelGenerator.createParticleOnlyBlock(me.tuanzi.init.ModBlocks.WCHESS, net.minecraft.world.level.block.Blocks.OAK_PLANKS);

        // 自动生成玩家模拟器的方向性方块模型和状态
        TextureMapping simulatorHorizontalTextures = new TextureMapping()
                .put(TextureSlot.TOP, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "block/furnace_top")))
                .put(TextureSlot.BOTTOM, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "block/furnace_top")))
                .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/player_simulator_side")))
                .put(TextureSlot.FRONT, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/player_simulator_front")));

        TextureMapping simulatorVerticalTextures = new TextureMapping()
                .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/player_simulator_side")))
                .put(TextureSlot.FRONT, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "block/dispenser_front_vertical")));

        MultiVariant horizontalModel = BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.create(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR, simulatorHorizontalTextures, blockStateModelGenerator.modelOutput));
        MultiVariant verticalModel = BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ORIENTABLE_VERTICAL.create(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR, simulatorVerticalTextures, blockStateModelGenerator.modelOutput));

        blockStateModelGenerator.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR)
                        .with(
                                PropertyDispatch.initial(BlockStateProperties.FACING)
                                        .select(Direction.DOWN, verticalModel.with(BlockModelGenerators.X_ROT_180))
                                        .select(Direction.UP, verticalModel)
                                        .select(Direction.NORTH, horizontalModel)
                                        .select(Direction.EAST, horizontalModel.with(BlockModelGenerators.Y_ROT_90))
                                        .select(Direction.SOUTH, horizontalModel.with(BlockModelGenerators.Y_ROT_180))
                                        .select(Direction.WEST, horizontalModel.with(BlockModelGenerators.Y_ROT_270))
                        )
        );
        blockStateModelGenerator.registerSimpleItemModel(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR, net.minecraft.client.data.models.model.ModelLocationUtils.getModelLocation(me.tuanzi.init.ModBlocks.PLAYER_SIMULATOR));

        // 自动生成方块破坏器的方向性方块模型和状态
        TextureMapping breakerHorizontalTextures = new TextureMapping()
                .put(TextureSlot.TOP, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_breaker_top")))
                .put(TextureSlot.BOTTOM, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_breaker_bottom")))
                .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_breaker_side")))
                .put(TextureSlot.FRONT, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_breaker_front")));

        TextureMapping breakerVerticalTextures = new TextureMapping()
                .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_breaker_side")))
                .put(TextureSlot.FRONT, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_breaker_front_vertical")));

        MultiVariant breakerHorizontalModel = BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.create(me.tuanzi.init.ModBlocks.BLOCK_BREAKER, breakerHorizontalTextures, blockStateModelGenerator.modelOutput));
        MultiVariant breakerVerticalModel = BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ORIENTABLE_VERTICAL.create(me.tuanzi.init.ModBlocks.BLOCK_BREAKER, breakerVerticalTextures, blockStateModelGenerator.modelOutput));

        blockStateModelGenerator.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(me.tuanzi.init.ModBlocks.BLOCK_BREAKER)
                        .with(
                                PropertyDispatch.initial(BlockStateProperties.FACING)
                                        .select(Direction.DOWN, breakerVerticalModel.with(BlockModelGenerators.X_ROT_180))
                                        .select(Direction.UP, breakerVerticalModel)
                                        .select(Direction.NORTH, breakerHorizontalModel)
                                        .select(Direction.EAST, breakerHorizontalModel.with(BlockModelGenerators.Y_ROT_90))
                                        .select(Direction.SOUTH, breakerHorizontalModel.with(BlockModelGenerators.Y_ROT_180))
                                        .select(Direction.WEST, breakerHorizontalModel.with(BlockModelGenerators.Y_ROT_270))
                        )
        );
        blockStateModelGenerator.registerSimpleItemModel(me.tuanzi.init.ModBlocks.BLOCK_BREAKER, net.minecraft.client.data.models.model.ModelLocationUtils.getModelLocation(me.tuanzi.init.ModBlocks.BLOCK_BREAKER));

        // 自动生成方块放置器的六向 x 三色状态灯方块模型和状态
        var placerDispatch = PropertyDispatch.initial(BlockStateProperties.FACING, me.tuanzi.block.BlockPlacerBlock.LAMP_STATE);
        net.minecraft.resources.Identifier placerDefaultModelId = null;
        for (me.tuanzi.block.PlacerLampState lamp : me.tuanzi.block.PlacerLampState.values()) {
            String lampName = lamp.getSerializedName();
            TextureMapping hTex = new TextureMapping()
                    .put(TextureSlot.TOP, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_placer_top")))
                    .put(TextureSlot.BOTTOM, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_placer_bottom")))
                    .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_placer_side")))
                    .put(TextureSlot.FRONT, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_placer_front_" + lampName)));
            TextureMapping vTex = new TextureMapping()
                    .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_placer_side")))
                    .put(TextureSlot.FRONT, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/block_placer_front_vertical_" + lampName)));

            net.minecraft.resources.Identifier hId = ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.createWithSuffix(
                    me.tuanzi.init.ModBlocks.BLOCK_PLACER, "_" + lampName, hTex, blockStateModelGenerator.modelOutput);
            net.minecraft.resources.Identifier vId = ModelTemplates.CUBE_ORIENTABLE_VERTICAL.createWithSuffix(
                    me.tuanzi.init.ModBlocks.BLOCK_PLACER, "_vertical_" + lampName, vTex, blockStateModelGenerator.modelOutput);
            if (lamp == me.tuanzi.block.PlacerLampState.GREEN) {
                placerDefaultModelId = hId;
            }
            MultiVariant hVariant = BlockModelGenerators.plainVariant(hId);
            MultiVariant vVariant = BlockModelGenerators.plainVariant(vId);
            placerDispatch
                    .select(Direction.DOWN, lamp, vVariant.with(BlockModelGenerators.X_ROT_180))
                    .select(Direction.UP, lamp, vVariant)
                    .select(Direction.NORTH, lamp, hVariant)
                    .select(Direction.EAST, lamp, hVariant.with(BlockModelGenerators.Y_ROT_90))
                    .select(Direction.SOUTH, lamp, hVariant.with(BlockModelGenerators.Y_ROT_180))
                    .select(Direction.WEST, lamp, hVariant.with(BlockModelGenerators.Y_ROT_270));
        }
        blockStateModelGenerator.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(me.tuanzi.init.ModBlocks.BLOCK_PLACER).with(placerDispatch)
        );
        blockStateModelGenerator.registerSimpleItemModel(me.tuanzi.init.ModBlocks.BLOCK_PLACER, placerDefaultModelId);

        // 自动生成彩色方块、半砖、楼梯的模型与状态 (使用自定义带 tintindex 的模型基底)
        net.minecraft.resources.Identifier blockModelId = TINTED_CUBE_ALL.create(me.tuanzi.init.ModBlocks.COLOR_BLOCK, TextureMapping.cube(me.tuanzi.init.ModBlocks.COLOR_BLOCK), blockStateModelGenerator.modelOutput);
        MultiVariant blockVariant = BlockModelGenerators.plainVariant(blockModelId);

        // 注册半砖
        net.minecraft.resources.Identifier slabBottomId = TINTED_SLAB_BOTTOM.create(me.tuanzi.init.ModBlocks.COLOR_SLAB, TextureMapping.cube(me.tuanzi.init.ModBlocks.COLOR_BLOCK), blockStateModelGenerator.modelOutput);
        net.minecraft.resources.Identifier slabTopId = TINTED_SLAB_TOP.create(me.tuanzi.init.ModBlocks.COLOR_SLAB, TextureMapping.cube(me.tuanzi.init.ModBlocks.COLOR_BLOCK), blockStateModelGenerator.modelOutput);
        blockStateModelGenerator.blockStateOutput.accept(
                BlockModelGenerators.createSlab(
                        me.tuanzi.init.ModBlocks.COLOR_SLAB,
                        BlockModelGenerators.plainVariant(slabBottomId),
                        BlockModelGenerators.plainVariant(slabTopId),
                        BlockModelGenerators.plainVariant(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/color_slab_double"))
                )
        );

        // 注册楼梯
        net.minecraft.resources.Identifier stairsStraightId = TINTED_STAIRS_STRAIGHT.create(me.tuanzi.init.ModBlocks.COLOR_STAIRS, TextureMapping.cube(me.tuanzi.init.ModBlocks.COLOR_BLOCK), blockStateModelGenerator.modelOutput);
        net.minecraft.resources.Identifier stairsInnerId = TINTED_STAIRS_INNER.create(me.tuanzi.init.ModBlocks.COLOR_STAIRS, TextureMapping.cube(me.tuanzi.init.ModBlocks.COLOR_BLOCK), blockStateModelGenerator.modelOutput);
        net.minecraft.resources.Identifier stairsOuterId = TINTED_STAIRS_OUTER.create(me.tuanzi.init.ModBlocks.COLOR_STAIRS, TextureMapping.cube(me.tuanzi.init.ModBlocks.COLOR_BLOCK), blockStateModelGenerator.modelOutput);
        blockStateModelGenerator.blockStateOutput.accept(
                BlockModelGenerators.createStairs(
                        me.tuanzi.init.ModBlocks.COLOR_STAIRS,
                        BlockModelGenerators.plainVariant(stairsInnerId),
                        BlockModelGenerators.plainVariant(stairsStraightId),
                        BlockModelGenerators.plainVariant(stairsOuterId)
                )
        );

        // 注册彩色方块的 BlockState
        blockStateModelGenerator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(me.tuanzi.init.ModBlocks.COLOR_BLOCK, blockVariant));

        // 注册 16 种颜色电梯方块的共享着色方块模型与 BlockState
        net.minecraft.resources.Identifier elevatorModelId = TINTED_CUBE_ALL.create(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/elevator"),
                new TextureMapping().put(
                        TextureSlot.ALL,
                        new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/elevator"))
                ),
                blockStateModelGenerator.modelOutput
        );
        MultiVariant elevatorVariant = BlockModelGenerators.plainVariant(elevatorModelId);
        for (net.minecraft.world.level.block.Block elevator : me.tuanzi.init.ModBlocks.ELEVATORS) {
            blockStateModelGenerator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(elevator, elevatorVariant));
        }

        // 显式触发生成油漆桶物品模型 JSON（由代理拦截覆写为双层 tints 局部着色）
        decoratedOutput.accept(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/paint_bucket"),
                () -> new com.google.gson.JsonObject()
        );

        // 自动生成装饰性筹码系列（1~8 枚堆叠 x 4 朝向）方块模型、BlockState 与扁平物品模型
        net.minecraft.client.data.models.model.ModelTemplate[] chipTemplates = new net.minecraft.client.data.models.model.ModelTemplate[me.tuanzi.block.ChipBlock.MAX_CHIPS];
        for (int i = 0; i < me.tuanzi.block.ChipBlock.MAX_CHIPS; i++) {
            int count = i + 1;
            chipTemplates[i] = new net.minecraft.client.data.models.model.ModelTemplate(
                    java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/chip_stack_" + count)),
                    java.util.Optional.of("_" + count),
                    TextureSlot.TOP, TextureSlot.SIDE
            );
        }
        for (net.minecraft.world.level.block.Block chip : me.tuanzi.init.ModBlocks.CHIPS) {
            net.minecraft.resources.Identifier chipId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(chip);
            String chipPath = chipId.getPath();
            TextureMapping chipTex = new TextureMapping()
                    .put(TextureSlot.TOP, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/" + chipPath + "_top")))
                    .put(TextureSlot.SIDE, new Material(net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/" + chipPath + "_side")));

            var chipDispatch = PropertyDispatch.initial(me.tuanzi.block.ChipBlock.CHIPS, me.tuanzi.block.ChipBlock.FACING);
            for (int count = 1; count <= me.tuanzi.block.ChipBlock.MAX_CHIPS; count++) {
                net.minecraft.resources.Identifier variantModelId = chipTemplates[count - 1].create(chip, chipTex, blockStateModelGenerator.modelOutput);
                MultiVariant variant = BlockModelGenerators.plainVariant(variantModelId);
                chipDispatch
                        .select(count, Direction.NORTH, variant)
                        .select(count, Direction.EAST, variant.with(BlockModelGenerators.Y_ROT_90))
                        .select(count, Direction.SOUTH, variant.with(BlockModelGenerators.Y_ROT_180))
                        .select(count, Direction.WEST, variant.with(BlockModelGenerators.Y_ROT_270));
            }
            blockStateModelGenerator.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(chip).with(chipDispatch)
            );
            blockStateModelGenerator.registerSimpleFlatItemModel(chip.asItem());
        }
    }

    @Override
    public void generateItemModels(ItemModelGenerators itemModelGenerator) {
        // 使用 Datagen 自动生成 trial_dummy 物品模型 JSON 文件
        itemModelGenerator.generateFlatItem(ModItems.TRIAL_DUMMY, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CINDER_SOVEREIGN_SPAWN_EGG, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.TRAVELERS_NOTEBOOK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CRAFTSMAN_CHARM, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.TELEPORTATION_PAPER, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.SIGNPOST_RUNE, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.BERSERK_CHARM, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.WOLF_COMMAND, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.SHURIKEN, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.NETHER_STEW, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.LOGIC_CORE, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.PLAYER_CONTROL_CORE, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CREATIVE_CORE, ModelTemplates.FLAT_ITEM);

        // 抽卡包/箱模型生成
        itemModelGenerator.generateFlatItem(ModItems.STAR_TRAVEL_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.STAR_TRAVEL_CARD_CHEST, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.SAKURA_FESTIVAL_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.SAKURA_FESTIVAL_CARD_CHEST, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.NATIONAL_DAY_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.NATIONAL_DAY_CARD_CHEST, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.HALLOWEEN_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.HALLOWEEN_CARD_CHEST, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CHRISTMAS_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CHRISTMAS_CARD_CHEST, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.NEW_YEAR_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.NEW_YEAR_CARD_CHEST, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.PRIME_MINISTER_CARD_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.PRIME_MINISTER_CARD_CHEST, ModelTemplates.FLAT_ITEM);

        // 潮汐织靴物品模型生成
        itemModelGenerator.generateFlatItem(ModItems.TIDAL_WEAVE_BOOTS, ModelTemplates.FLAT_ITEM);

        // 塑世之笔物品模型生成
        itemModelGenerator.generateFlatItem(ModItems.WORLD_SCULPTORS_PEN, ModelTemplates.FLAT_ITEM);

        // 虚空墨锭物品模型生成
        itemModelGenerator.generateFlatItem(ModItems.VOID_INK_INGOT, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.GOLDEN_POCKET, ModelTemplates.FLAT_ITEM);

        // 装饰性钱币系列扁平模型生成
        for (var coin : ModItems.COINS) {
            itemModelGenerator.generateFlatItem(coin, ModelTemplates.FLAT_ITEM);
        }

        // 蓝图系统物品扁平模型生成
        itemModelGenerator.generateFlatItem(ModItems.COMPRESSED_BUILD_SLURRY, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.BLANK_BLUEPRINT, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.STRUCTURE_BLUEPRINT, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CHROMATIC_SKULL, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CODEX_OF_ENCHANTING, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.GLASS_ITEM_FRAME, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CANVAS, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.PRINT_MATERIAL, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(me.tuanzi.init.ModBlocks.PRINTED_MODEL.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(me.tuanzi.init.ModBlocks.GOMOKU.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(me.tuanzi.init.ModBlocks.CCHESS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(me.tuanzi.init.ModBlocks.WCHESS.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.HALL_RETURN_BEACON, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(me.tuanzi.init.ModBlocks.BLACKBOX_CORE_CASE.asItem(), ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.ROOM_RETURN_BEACON, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.MARKET_RETURN_BEACON, ModelTemplates.FLAT_ITEM);

        // 拾荒回廊 6 阶搜刮物扁平模型
        itemModelGenerator.generateFlatItem(ModItems.SCAVENGER_BANDAGE_ROLL, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.STASIS_GEL_INJECTOR, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.PHASE_RELAY_CHIP, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.HYDRAULIC_SERVO_ARM, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.SECTOR_07_CIPHER_CARD, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.ABYSSAL_PRISM_CORE, ModelTemplates.FLAT_ITEM);

        // 拾荒回廊 4 阶战术背囊扁平模型
        itemModelGenerator.generateFlatItem(ModItems.FIELD_SLING_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.SCOUT_TACTICAL_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.TACTICAL_ASSAULT_PACK, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.EXPEDITION_HEAVY_RIG, ModelTemplates.FLAT_ITEM);

        // 拾荒回廊 4 阶黑匣安全箱扁平模型
        itemModelGenerator.generateFlatItem(ModItems.PROTO_LOCKBOX_1X2, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.REINFORCED_SAFEBOX_2X2, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.CIPHER_SAFEBOX_2X3, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.AEGIS_CORE_VAULT_3X3, ModelTemplates.FLAT_ITEM);

        // 缠皮长握柄与连击斩马刀系列模型生成
        itemModelGenerator.generateFlatItem(ModItems.REINFORCED_LONG_HILT, ModelTemplates.FLAT_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.WOODEN_NODACHI, ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.STONE_NODACHI, ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.IRON_NODACHI, ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.GOLDEN_NODACHI, ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.DIAMOND_NODACHI, ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModelGenerator.generateFlatItem(ModItems.NETHERITE_NODACHI, ModelTemplates.FLAT_HANDHELD_ITEM);

        // 注册油漆桶带有双层 tints (常色+染色) 的物品配置
        itemModelGenerator.itemModelOutput.accept(
                ModItems.PAINT_BUCKET,
                net.minecraft.client.data.models.model.ItemModelUtils.tintedModel(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "item/paint_bucket"),
                        net.minecraft.client.data.models.model.ItemModelUtils.constantTint(-1),
                        new net.minecraft.client.color.item.Dye(-1)
                )
        );

        // 注册彩色方块、半砖、楼梯带有染色 tints 的物品配置
        itemModelGenerator.itemModelOutput.accept(
                me.tuanzi.init.ModBlocks.COLOR_BLOCK.asItem(),
                net.minecraft.client.data.models.model.ItemModelUtils.tintedModel(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/color_block"),
                        new net.minecraft.client.color.item.Dye(-1)
                )
        );
        itemModelGenerator.itemModelOutput.accept(
                me.tuanzi.init.ModBlocks.COLOR_SLAB.asItem(),
                net.minecraft.client.data.models.model.ItemModelUtils.tintedModel(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/color_slab"),
                        new net.minecraft.client.color.item.Dye(-1)
                )
        );
        itemModelGenerator.itemModelOutput.accept(
                me.tuanzi.init.ModBlocks.COLOR_STAIRS.asItem(),
                net.minecraft.client.data.models.model.ItemModelUtils.tintedModel(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/color_stairs"),
                        new net.minecraft.client.color.item.Dye(-1)
                )
        );

        // 注册 16 种颜色电梯的染色物品模型
        net.minecraft.resources.Identifier elevatorBlockModelId = net.minecraft.resources.Identifier.fromNamespaceAndPath("tuanzis_mod", "block/elevator");
        for (var entry : me.tuanzi.init.ModBlocks.ELEVATORS_BY_COLOR.entrySet()) {
            itemModelGenerator.itemModelOutput.accept(
                    entry.getValue().asItem(),
                    net.minecraft.client.data.models.model.ItemModelUtils.tintedModel(
                            elevatorBlockModelId,
                            net.minecraft.client.data.models.model.ItemModelUtils.constantTint(
                                    net.minecraft.util.ARGB.opaque(net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(entry.getKey()))
                            )
                    )
            );
        }
    }
}
