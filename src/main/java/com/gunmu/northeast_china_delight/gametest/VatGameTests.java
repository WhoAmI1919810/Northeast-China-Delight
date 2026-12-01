package com.gunmu.northeast_china_delight.gametest;

import com.gunmu.northeast_china_delight.block.ModBlocks;
import com.gunmu.northeast_china_delight.block.VatBlockEntity;
import com.gunmu.northeast_china_delight.compat.jei.VatJeiRecipe;
import com.gunmu.northeast_china_delight.compat.jei.VatJeiRecipes;
import com.gunmu.northeast_china_delight.crafting.VatBrewing;
import com.gunmu.northeast_china_delight.crafting.ModVatRecipes;
import com.gunmu.northeast_china_delight.crafting.VatDataRecipe;
import com.gunmu.northeast_china_delight.crafting.VatRecipe;
import com.gunmu.northeast_china_delight.crafting.VatRecipes;
import com.gunmu.northeast_china_delight.crafting.VatRecipeValidator;
import com.gunmu.northeast_china_delight.fluid.ModFluids;
import com.gunmu.northeast_china_delight.item.ModItems;
import com.gunmu.northeast_china_delight.item.SeasoningBottleItem;
import com.gunmu.northeast_china_delight.NortheastChinaDelight;
import com.gunmu.northeast_china_delight.util.DdIds;
import com.gunmu.northeast_china_delight.block.Vat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
//? if <1.20.2 {
import net.minecraftforge.gametest.GameTestHolder;
//?} else {
/*import net.neoforged.neoforge.gametest.GameTestHolder;
*///?}
//? if <1.20.2 {
import net.minecraftforge.gametest.PrefixGameTestTemplate;
//?} else {
/*import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
*///?}
//? if <1.20.2 {
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
//?} else {
/*import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
*///?}

import java.util.List;
import java.util.ArrayList;

/**
 * 大缸的自动化回归（跑法：{@code gradlew runGameTestServer}）。
 */
@GameTestHolder(NortheastChinaDelight.MODID)
@PrefixGameTestTemplate(false)
public final class VatGameTests {

    private VatGameTests() {
    }

    private static Player mockPlayer(GameTestHelper helper, GameType gameType) {
        //? if <1.20.5 {
        return gameType == GameType.CREATIVE ? helper.makeMockPlayer() : helper.makeMockSurvivalPlayer();
        //?} else {
        /*return helper.makeMockPlayer(gameType);
        *///?}
    }

    private static final BlockPos AT = new BlockPos(1, 1, 1);

    @GameTest(template = "empty")
    public static void vatFinishedBeanSproutsCanBeTakenWithEmptyHand(GameTestHelper helper) {
        assertFinishedItemCanBeTaken(helper, VatRecipes.Kind.BEAN_SPROUTS, ModItems.BEAN_SPROUTS.get());
    }

    @GameTest(template = "empty")
    public static void vatFinishedSourCornCanBeTakenWithEmptyHand(GameTestHelper helper) {
        assertFinishedItemCanBeTaken(helper, VatRecipes.Kind.SOUR_CORN, ModItems.SOUR_CORN_KERNELS.get());
    }

    @GameTest(template = "empty")
    public static void vatFinishedSourCabbageCanBeTakenWithEmptyHand(GameTestHelper helper) {
        assertFinishedItemCanBeTaken(helper, VatRecipes.Kind.PICKLE, ModItems.SOUR_CABBAGE.get());
    }

    @GameTest(template = "empty")
    public static void vatFinishedCoverComesOffBeforeCollecting(GameTestHelper helper) {
        Item rug = clothRug();
        if (rug == null) {
            helper.fail("Missing canvas rug for vat collection test");
        }
        VatBlockEntity vat = finishedVat(helper, VatRecipes.Kind.BEAN_SPROUTS);
        vat.addContent(new ItemStack(ModItems.BEAN_SPROUTS.get()));
        vat.setCover(new ItemStack(rug));
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, ItemStack.EMPTY);
        if (vat.isCovered() || player.getInventory().countItem(rug) != 1
                || vat.countOf(ModItems.BEAN_SPROUTS.get()) != 1) {
            helper.fail("First finished-vat click should return the rug before collecting food");
        }
        click(helper, player, ItemStack.EMPTY);
        if (vat.countOf(ModItems.BEAN_SPROUTS.get()) != 0
                || player.getInventory().countItem(ModItems.BEAN_SPROUTS.get()) != 1) {
            helper.fail("Finished food should be collectible after removing the rug");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatFinishedSoyResidueCanBeTakenBeforeLiquid(GameTestHelper helper) {
        VatBlockEntity vat = finishedVat(helper, VatRecipes.Kind.PASTE);
        vat.addContent(new ItemStack(ModItems.SOY_RESIDUE.get()));
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.soyPasteSource(), VatRecipes.SERVING_MB);
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, ItemStack.EMPTY);
        if (vat.countOf(ModItems.SOY_RESIDUE.get()) != 0
                || player.getInventory().countItem(ModItems.SOY_RESIDUE.get()) != 1
                || vat.productMb(com.gunmu.northeast_china_delight.fluid.ModFluids.soyPasteSource()) != VatRecipes.SERVING_MB) {
            helper.fail("Solid residue should be collectible without draining the liquid first");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatFinishedPicklesCanBeTakenBeforeSourWater(GameTestHelper helper) {
        Item cabbage = ModItems.NAPA_CABBAGE.get();
        VatBlockEntity vat = finishedVat(helper, VatRecipes.Kind.PICKLE);
        vat.addContent(new ItemStack(cabbage));
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.sourWaterSource(), VatRecipes.WATER_MB_PER_LEVEL);
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, ItemStack.EMPTY);
        if (vat.countOf(cabbage) != 0 || player.getInventory().countItem(ModItems.SOUR_CABBAGE.get()) != 1
                || vat.productMb(com.gunmu.northeast_china_delight.fluid.ModFluids.sourWaterSource()) != VatRecipes.WATER_MB_PER_LEVEL) {
            helper.fail("Finished cabbage should convert on collection without losing the sour water");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatFinishedKvassRequiresBottle(GameTestHelper helper) {
        VatBlockEntity vat = finishedVat(helper, VatRecipes.Kind.KVASS);
        int amount = VatRecipes.KVASS_SERVINGS * VatRecipes.SERVING_MB;
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.kvassSource(), amount);
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, ItemStack.EMPTY);
        click(helper, player, new ItemStack(Items.BOWL));
        if (vat.productMb(com.gunmu.northeast_china_delight.fluid.ModFluids.kvassSource()) != amount) {
            helper.fail("An empty hand or bowl must not collect kvass");
        }
        click(helper, player, new ItemStack(Items.GLASS_BOTTLE));
        if (player.getInventory().countItem(ModItems.KVASS.get()) != 1
                || vat.productMb(com.gunmu.northeast_china_delight.fluid.ModFluids.kvassSource()) != amount - VatRecipes.SERVING_MB) {
            helper.fail("A glass bottle should collect exactly one serving of kvass");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatKvassJeiUsesLiquidAndBottle(GameTestHelper helper) {
        VatRecipe recipe = VatRecipes.recipeOf(VatRecipes.Kind.KVASS, helper.getLevel());
        VatJeiRecipe.State state = VatJeiRecipes.pagesFor(recipe).get(0).first();
        if (!state.hasResultFluid() || state.resultFluid() != ModFluids.KVASS.get()
                || state.resultFluidMb() != recipe.productMbFor(VatRecipes.KVASS_WATER_LEVEL)
                || state.hasResultItem() || state.collectionContainers().size() != 1
                || !state.collectionContainers().get(0).is(Items.GLASS_BOTTLE)) {
            helper.fail("KVASS JEI must show the liquid output and a separate collection bottle");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatJeiCollectionContainersFollowProducts(GameTestHelper helper) {
        for (VatRecipe recipe : VatRecipes.all(helper.getLevel())) {
            List<VatJeiRecipe> pages = VatJeiRecipes.pagesFor(recipe);
            if (pages.isEmpty()) {
                if (VatJeiRecipes.hasRequiredInputs(recipe)) {
                    helper.fail("配方 " + recipe.id() + " 输入齐全却没有 JEI 页面");
                }
                continue;
            }
            net.minecraft.world.level.material.Fluid product = recipe.liquid().product();
            if (product == null && recipe.liquid().requiresInputFluid()
                    && recipe.liquid().inputAfter() == VatRecipe.LiquidAfter.KEEP) {
                product = recipe.liquid().inputFluid();
            }
            VatRecipes.Serving serving = product == null ? null : VatRecipes.servingOf(product);
            for (VatJeiRecipe page : pages) {
                for (VatJeiRecipe.State state : page.states()) {
                    if (serving == null && !state.collectionContainers().isEmpty()
                            || serving != null && (state.collectionContainers().size() != 1
                            || !state.collectionContainers().get(0).is(serving.container()))) {
                        helper.fail("JEI collection container differs from gameplay: " + recipe.id());
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatCustomLiteralVerbSurvivesNetworkAndJei(GameTestHelper helper) {
        for (String value : List.of("\"催芽\"", "{\"text\":\"催芽\"}")) {
            JsonObject config = verbTestConfig();
            config.add("verb", JsonParser.parseString(value));
            VatRecipe recipe = roundTripVerbRecipe(helper, config);
            if (recipe == null || !recipe.verb().getString().equals("催芽")
                    || !VatJeiRecipes.pagesFor(recipe).get(0).first().verb().getString().equals("催芽")) {
                helper.fail("Custom vat verb must survive network sync, ID binding and JEI generation");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatCustomTranslatedVerbSurvivesNetworkAndJei(GameTestHelper helper) {
        JsonObject config = verbTestConfig();
        String key = "test.vat.custom_verb";
        JsonObject verb = new JsonObject();
        verb.addProperty("translate", key);
        config.add("verb", verb);
        VatRecipe recipe = roundTripVerbRecipe(helper, config);
        if (recipe == null || !(recipe.verb().getContents() instanceof TranslatableContents contents)
                || !contents.getKey().equals(key)
                || !(VatJeiRecipes.pagesFor(recipe).get(0).first().verb().getContents()
                instanceof TranslatableContents displayed) || !displayed.getKey().equals(key)) {
            helper.fail("Translated vat verbs must remain translatable after sync and JEI generation");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatLegacyRecipesGetDefaultVerbs(GameTestHelper helper) {
        VatRecipe recipe = roundTripVerbRecipe(helper, verbTestConfig());
        if (recipe == null || !(recipe.verb().getContents() instanceof TranslatableContents contents)
                || !contents.getKey().equals("process.northeast_china_delight.vat.sprouting")) {
            helper.fail("Legacy vat recipes without a verb should keep a suitable default action");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatInvalidVerbsAreRejected(GameTestHelper helper) {
        for (String value : List.of("\"\"", "\"   \"", "null", "5", "[]", "{}",
                "{\"text\":\"x\",\"translate\":\"y\"}", "{\"text\":\"\"}", "{\"translate\":\"\"}")) {
            JsonObject config = verbTestConfig();
            config.add("verb", JsonParser.parseString(value));
            try {
                com.gunmu.northeast_china_delight.crafting.VatRecipeJson.decode(null, config);
            } catch (JsonParseException expected) {
                continue;
            }
            helper.fail("Invalid vat verb should be rejected: " + value);
        }
        helper.succeed();
    }

    private static JsonObject verbTestConfig() {
        return JsonParser.parseString("""
                {"kind":"BEAN_SPROUTS","seal":"NONE","seconds":30,"liquid":{},
                 "slots":[{"ingredient":{"item":"minecraft:wheat"},"fate":"CONVERT",
                   "bounds":{"type":"exact","count":1},"result":"northeast_china_delight:bean_sprouts"}]}
                """).getAsJsonObject();
    }

    private static VatRecipe roundTripVerbRecipe(GameTestHelper helper, JsonObject config) {
        ResourceLocation id = DdIds.of(NortheastChinaDelight.MODID, "vat/verb_sync_test");
        JsonObject json = new JsonObject();
        json.addProperty("type", NortheastChinaDelight.MODID + ":vat");
        json.add("config", config);
        //? if <1.20.5 {
        VatDataRecipe source = ModVatRecipes.SERIALIZER.get().fromJson(id, json);
        net.minecraft.network.FriendlyByteBuf buffer = new net.minecraft.network.FriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer());
        try {
            ModVatRecipes.SERIALIZER.get().toNetwork(buffer, source);
            return ModVatRecipes.SERIALIZER.get().fromNetwork(id, buffer).rule(id);
        } finally {
            buffer.release();
        }
        //?} else {
        /*VatDataRecipe source = ModVatRecipes.SERIALIZER.get().codec().codec()
                .parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        net.minecraft.network.RegistryFriendlyByteBuf buffer = new net.minecraft.network.RegistryFriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            ModVatRecipes.SERIALIZER.get().streamCodec().encode(buffer, source);
            return ModVatRecipes.SERIALIZER.get().streamCodec().decode(buffer).rule(id);
        } finally {
            buffer.release();
        }
        *///?}
    }

    private static VatBlockEntity finishedVat(GameTestHelper helper, VatRecipes.Kind kind) {
        VatRecipe recipe = VatRecipes.recipeOf(kind, helper.getLevel());
        if (recipe == null) {
            helper.fail("Missing vat recipe: " + kind);
        }
        VatBlockEntity vat = placeVat(helper);
        vat.setRecipe(recipe);
        helper.getLevel().setBlock(vat.getBlockPos(), vat.getBlockState().setValue(Vat.FERMENTED, true), 3);
        return vat;
    }

    private static void assertFinishedItemCanBeTaken(GameTestHelper helper, VatRecipes.Kind kind, Item product) {
        VatBlockEntity vat = finishedVat(helper, kind);
        vat.addContent(new ItemStack(product));
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, ItemStack.EMPTY);
        if (vat.countOf(product) != 0 || player.getInventory().countItem(product) != 1) {
            helper.fail("Empty-hand right-click must collect finished " + BuiltInRegistries.ITEM.getKey(product)
                    + " rather than report progress");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatPickleProducesThreeBucketsOfSourWater(GameTestHelper helper) {
        VatRecipe recipe = VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, helper.getLevel());
        if (recipe == null || recipe.liquid().product() != com.gunmu.northeast_china_delight.fluid.ModFluids.sourWaterSource()
                || recipe.productMbFor(3) != 3 * VatRecipes.WATER_MB_PER_LEVEL) {
            helper.fail("Missing or invalid sour water recipe: " + VatRecipes.Kind.PICKLE);
        }
        VatBlockEntity vat = placeVat(helper);
        vat.setRecipe(recipe);
        if (vat.getTankCapacity(0) != VatRecipes.SOUR_WATER_MB) {
            helper.fail("Sour water tank is smaller than the pickle recipe output");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatSpicyPickleNeedsNoLiquid(GameTestHelper helper) {
        VatRecipe recipe = VatRecipes.recipeOf(VatRecipes.Kind.SPICY_PICKLE, helper.getLevel());
        if (recipe == null || recipe.liquid().waterMax() != 0 || recipe.liquid().sourWaterMb() != 0
                || recipe.liquid().product() != null || recipe.liquid().servingContainer() != null
                || recipe.secondsFor(0) != 60) {
            helper.fail("辣白菜应为无水、无酸引水、无液体容器、60 秒基准的配方");
        }
        for (VatJeiRecipe page : VatJeiRecipes.pagesFor(recipe)) {
            for (VatJeiRecipe.State state : page.states()) {
                if (state.hasLiquid() || state.hasResultFluid() || !state.collectionContainers().isEmpty()) {
                    helper.fail("辣白菜的 JEI 页面不应显示液体或取液容器");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatPickleCanBeMade(GameTestHelper helper) {
        assertPickleCanBeMade(helper, false);
    }

    @GameTest(template = "empty")
    public static void vatSpicyPickleCanBeMade(GameTestHelper helper) {
        assertPickleCanBeMade(helper, true);
    }

    @GameTest(template = "empty")
    public static void vatSpicyPickleSupportsFourCabbages(GameTestHelper helper) {
        assertSpicyPickleBatch(helper, 4, 2);
    }

    @GameTest(template = "empty")
    public static void vatSpicyPickleSupportsSixCabbages(GameTestHelper helper) {
        assertSpicyPickleBatch(helper, 6, 3);
    }

    @GameTest(template = "empty")
    public static void vatSpicyPickleUsesOnlyItsFamilyTag(GameTestHelper helper) {
        VatRecipe recipe = VatRecipes.recipeOf(VatRecipes.Kind.SPICY_PICKLE, helper.getLevel());
        if (recipe == null || !recipe.accepts(0, new ItemStack(ModItems.NAPA_CABBAGE.get()))) {
            helper.fail("辣味泡菜族没有接受大白菜");
        }
        for (Item item : List.of(ModItems.CUCUMBER.get(), Items.CARROT, ModItems.GREEN_RADISH.get())) {
            if (recipe.accepts(0, new ItemStack(item))) {
                helper.fail("辣味泡菜族不应接受普通泡菜原料：" + BuiltInRegistries.ITEM.getKey(item));
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatMappedConverterSurvivesNetwork(GameTestHelper helper) {
        JsonObject config = JsonParser.parseString("""
                {"kind":"SPICY_PICKLE","seal":"PRESS","seconds":1,"liquid":{},
                 "slots":[{"ingredient":{"tag":"northeast_china_delight:spicy_pickle_ingredients"},
                   "fate":"KEEP","bounds":{"type":"exact","count":1},
                   "converter":{"type":"mapped","entries":[
                     {"ingredient":{"tag":"c:crops/napa_cabbage"},
                      "result":"northeast_china_delight:spicy_cabbage"}]}}]}
                """).getAsJsonObject();
        VatRecipe recipe = roundTripVerbRecipe(helper, config);
        if (recipe == null || recipe.slots().get(0).converter() == null) {
            helper.fail("映射换算没有通过配方同步");
        }
        VatRecipe.Converter converter = recipe.slots().get(0).converter();
        if (!converter.apply(new ItemStack(ModItems.NAPA_CABBAGE.get()))
                .is(ModItems.SPICY_CABBAGE.get())) {
            helper.fail("大白菜没有按映射转成辣白菜");
        }
        ItemStack cucumber = new ItemStack(ModItems.CUCUMBER.get());
        if (!converter.apply(cucumber).is(cucumber.getItem())) {
            helper.fail("未命中映射的输入应原样返还");
        }
        helper.succeed();
    }

    private static void assertPickleCanBeMade(GameTestHelper helper, boolean spicy) {
        VatBlockEntity vat = placeVat(helper);
        if (!spicy) {
            vat.addWater(VatRecipes.WATER_MB_PER_LEVEL);
        }
        for (int i = 0; i < 2; i++) {
            vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        }
        vat.addContent(new ItemStack(ModItems.SALT.get()));
        if (spicy) {
            vat.addContent(new ItemStack(ModItems.CHILI_SAUCE.get()));
            vat.addContent(new ItemStack(ModItems.FISH_SAUCE.get()));
        }
        vat.setPress(new ItemStack(Items.STONE));

        VatRecipes.Kind expectedKind = spicy ? VatRecipes.Kind.SPICY_PICKLE : VatRecipes.Kind.PICKLE;
        VatRecipe recipe = VatBrewing.ready(vat);
        if (recipe == null || recipe.kind() != expectedKind) {
            helper.fail((spicy ? "辣白菜" : "酸菜") + "配方没有正确认出，实际 "
                    + (recipe == null ? "null" : recipe.kind()));
        }
        VatBrewing.complete(helper.getLevel(), helper.absolutePos(AT), vat, recipe);
        ItemStack result = VatBrewing.takeOne(vat, new ArrayList<>());
        Item expected = spicy ? ModItems.SPICY_CABBAGE.get() : ModItems.SOUR_CABBAGE.get();
        boolean liquidOk = spicy ? vat.sourWaterMb() == 0 && vat.waterLayers() == 0
                : vat.sourWaterMb() >= VatRecipes.WATER_MB_PER_LEVEL;
        if (!result.is(expected) || !liquidOk) {
            helper.fail((spicy ? "辣白菜" : "酸菜") + "制作/取出失败，结果 "
                    + BuiltInRegistries.ITEM.getKey(result.getItem()));
        }
        helper.succeed();
    }

    private static void assertSpicyPickleBatch(GameTestHelper helper, int cabbages, int salt) {
        VatBlockEntity vat = placeVat(helper);
        for (int i = 0; i < cabbages; i++) {
            vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        }
        for (int i = 0; i < salt; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.addContent(new ItemStack(ModItems.CHILI_SAUCE.get()));
        vat.setPress(new ItemStack(Items.STONE));

        VatRecipe recipe = VatBrewing.ready(vat);
        if (recipe == null || recipe.kind() != VatRecipes.Kind.SPICY_PICKLE) {
            helper.fail("辣白菜 " + cabbages + " 棵批次没有正确认配方");
        }
        VatBrewing.complete(helper.getLevel(), helper.absolutePos(AT), vat, recipe);

        int produced = 0;
        for (int i = 0; i < cabbages; i++) {
            ItemStack result = VatBrewing.takeOne(vat, new ArrayList<>());
            if (!result.is(ModItems.SPICY_CABBAGE.get())) {
                helper.fail("辣白菜 " + cabbages + " 棵批次取出失败，结果 "
                        + BuiltInRegistries.ITEM.getKey(result.getItem()));
            }
            produced += result.getCount();
        }
        if (produced != cabbages || vat.waterLayers() != 0 || vat.sourWaterMb() != 0) {
            helper.fail("辣白菜 " + cabbages + " 棵批次应产出 " + cabbages + " 个且无液体，实际 "
                    + produced + " 个");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatDisabledRecipeReturnsItsIngredients(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        vat.setRecipe(VatRecipe.of(VatRecipes.Kind.SPICY_PICKLE,
                "northeast_china_delight:vat/disabled_for_test").build());
        vat.addContent(new ItemStack(ModItems.CHILI_SAUCE.get()));
        List<ItemStack> refunds = new ArrayList<>();
        ItemStack taken = VatBrewing.takeOne(vat, refunds);
        if (!taken.is(ModItems.CHILI_SAUCE.get()) || !refunds.isEmpty()) {
            helper.fail("Disabled vat recipe should return raw inputs rather than absorb them");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatDisabledRecipeCanBeEmptiedWithoutBreaking(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        vat.setRecipe(VatRecipe.of(VatRecipes.Kind.SPICY_PICKLE,
                "northeast_china_delight:vat/disabled_for_test").build());
        vat.addContent(new ItemStack(ModItems.CHILI_SAUCE.get()));
        helper.getLevel().setBlock(vat.getBlockPos(), vat.getBlockState().setValue(Vat.PROGRESS, 1), 3);
        click(helper, player, ItemStack.EMPTY);
        if (vat.countOf(ModItems.CHILI_SAUCE.get()) != 0 || vat.recipeId() != null) {
            helper.fail("An unfinished disabled vat recipe must return its inputs on an empty-hand click");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatDisabledRecipeStopsBeforeFirstTick(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        vat.addWater(3 * VatRecipes.WATER_MB_PER_LEVEL);
        for (int index = 0; index < VatRecipes.PASTE_CHUNKS; index++) {
            vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        }
        for (int index = 0; index < VatRecipes.PASTE_SALT; index++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setCover(new ItemStack(Items.WHITE_CARPET));
        vat.setRecipe(VatRecipe.of(VatRecipes.Kind.PASTE,
                "northeast_china_delight:vat/disabled_for_test").build());
        if (vat.getBlockState().getValue(Vat.PROGRESS) != 0 || VatBrewing.ready(vat) != null
                || VatBrewing.current(vat) != null
                || VatBrewing.forInsert(vat, new ItemStack(Items.WHEAT)) != null
                || VatBrewing.sealRecipe(vat, new ItemStack(Items.WHITE_CARPET)) != null) {
            helper.fail("Disabled vat recipe must not switch to another recipe before the first tick");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatDisabledRecipeRejectsNewLiquids(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        vat.setRecipe(VatRecipe.of(VatRecipes.Kind.PICKLE,
                "northeast_china_delight:vat/disabled_for_test").build());
        if (!vat.hasMissingUnfinishedRecipe()) {
            helper.fail("Disabled vat recipe should not accept water or sour water");
        }
        vat.setKind(VatRecipes.Kind.PICKLE);
        if (vat.hasMissingUnfinishedRecipe()) {
            helper.fail("Unbound vat should still accept water or sour water");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatDisabledRecipeKeepsItsFinishedFluid(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        helper.getLevel().setBlock(vat.getBlockPos(), vat.getBlockState().setValue(Vat.FERMENTED, true), 3);
        vat.setRecipe(VatRecipe.of(VatRecipes.Kind.VINEGAR,
                "northeast_china_delight:vat/disabled_for_test")
                .product(com.gunmu.northeast_china_delight.fluid.ModFluids.whiteVinegarSource(), VatRecipes.SERVING_MB, false).build());
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.whiteVinegarSource(), VatRecipes.SERVING_MB);
        if (vat.getFluidInTank(0).getFluid() != ModFluids.whiteVinegarSource()) {
            helper.fail("Disabled vat recipe should keep its brewed fluid accessible");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatRecipesPassSelfCheck(GameTestHelper helper) {
        List<String> problems = VatRecipeValidator.check(VatRecipes.all(helper.getLevel()), true);
        if (!problems.isEmpty()) {
            helper.fail("配方自检没过：" + problems);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatDataPackIdsOverrideAndDisable(GameTestHelper helper) {
        ResourceLocation id = DdIds.of(NortheastChinaDelight.MODID, "vat/bean_sprouts");
        //? if <1.20.5 {
        VatDataRecipe source = (VatDataRecipe) helper.getLevel().getRecipeManager().byKey(id)
                .orElseThrow();
        //?} else {
        /*VatDataRecipe source = (VatDataRecipe) helper.getLevel().getRecipeManager().byKey(id)
                .orElseThrow().value();
        *///?}
        JsonObject override = JsonParser.parseString("""
                {"type":"northeast_china_delight:vat", "config":{
                  "kind":"BEAN_SPROUTS", "priority":20, "seal":"CLOTH", "seconds":7,
                  "liquid":{"water_min":1,"water_max":1,"water_after":"CLEAR"},
                  "slots":[{"ingredient":{"item":"northeast_china_delight:soybean"},
                    "bounds":{"type":"exact","count":1},"fate":"CONVERT",
                    "result":"northeast_china_delight:bean_sprouts"}]
                }}
                """).getAsJsonObject();
        //? if <1.20.5 {
        VatDataRecipe changed = ModVatRecipes.SERIALIZER.get().fromJson(id, override);
        //?} else {
        /*VatDataRecipe changed = ModVatRecipes.SERIALIZER.get().codec()
                .codec().parse(com.mojang.serialization.JsonOps.INSTANCE, override).getOrThrow();
        *///?}
        if (source.rule(id) == null || source.rule(id).seconds() != VatRecipes.BEAN_SPROUTS_SECONDS
                || !source.rule(id).id().equals(id.toString())
                || changed.rule(id) == null || changed.rule(id).seconds() != 7) {
            helper.fail("数据包大缸配方的路径应成为稳定 ID");
        }
        JsonObject disabled = override.deepCopy();
        disabled.getAsJsonObject("config").addProperty("disabled", true);
        //? if <1.20.5 {
        VatDataRecipe removed = ModVatRecipes.SERIALIZER.get().fromJson(id, disabled);
        //?} else {
        /*VatDataRecipe removed = ModVatRecipes.SERIALIZER.get().codec()
                .codec().parse(com.mojang.serialization.JsonOps.INSTANCE, disabled).getOrThrow();
        *///?}
        if (removed.rule(id) != null) {
            helper.fail("被数据包禁用的大缸配方不应继续提供规则");
        }
        helper.succeed();
    }

    /** 展示的份数必须满足配方本身：咸腊肉半份盐，咸鱼与鱼等量 */
    @GameTest(template = "empty")
    public static void vatJeiCountsMatchRecipe(GameTestHelper helper) {
        checkVatJeiCounts(helper, VatRecipes.Kind.MEAT, "咸腊肉", 6, 3);
        checkVatJeiCounts(helper, VatRecipes.Kind.SALTED_FISH, "咸鱼", 3, 3);
        helper.succeed();
    }

    private static void checkVatJeiCounts(GameTestHelper helper, VatRecipes.Kind kind, String name,
                                          int expectedMain, int expectedSalt) {
        VatRecipe recipe = VatRecipes.recipeOf(kind, helper.getLevel());
        if (recipe == null) {
            helper.fail("缺少大缸配方：" + kind);
        }
        int[] counts = recipe.displayedCounts(0);
        if (counts.length != 2 || counts[0] != expectedMain || counts[1] != expectedSalt) {
            helper.fail(name + "展示的份数不对（主料 " + counts[0] + " / 盐 " + counts[1]
                    + "，期望 " + expectedMain + " / " + expectedSalt + "）");
        }
    }

    @GameTest(template = "empty")
    public static void vatJeiPagesAreGenerated(GameTestHelper helper) {
        int displayed = 0;
        for (VatRecipe recipe : VatRecipes.all(helper.getLevel())) {
            List<VatJeiRecipe> pages = VatJeiRecipes.pagesFor(recipe);
            if (pages.isEmpty()) {
                if (VatJeiRecipes.hasRequiredInputs(recipe)) {
                    helper.fail("配方 " + recipe.id() + " 输入齐全却在 JEI 里一页都没有");
                }
                continue;
            }
            displayed += pages.size();
            for (VatJeiRecipe page : pages) {
                for (VatJeiRecipe.State state : page.states()) {
                    if (state.results().isEmpty() && !state.hasResultFluid()) {
                        helper.fail("配方 " + recipe.id() + " 有一页什么都不产（投料画了、产物没画）");
                    }
                }
            }
            checkPageFollowsIngredient(helper, recipe, pages, VatRecipes.Kind.MEAT);
            checkPageFollowsIngredient(helper, recipe, pages, VatRecipes.Kind.SALTED_FISH);
        }
        if (displayed <= 0) {
            helper.fail("大缸 JEI 页面总数为 0");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vatJeiPicklePagesKeepAllIngredients(GameTestHelper helper) {
        VatRecipe pickle = VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, helper.getLevel());
        VatRecipe spicyPickle = VatRecipes.recipeOf(VatRecipes.Kind.SPICY_PICKLE, helper.getLevel());
        VatJeiRecipe sourPage = pageProducing(VatJeiRecipes.pagesFor(pickle), ModItems.SOUR_CABBAGE.get());
        VatJeiRecipe spicyPage = pageProducing(VatJeiRecipes.pagesFor(spicyPickle), ModItems.SPICY_CABBAGE.get());
        if (sourPage == null || spicyPage == null) {
            helper.fail("JEI 缺少酸菜或辣白菜页面");
        }
        for (VatJeiRecipe.State state : sourPage.states()) {
            if (state.primary().size() != 1 || state.seasoning().size() != 1) {
                helper.fail("酸菜的 JEI 页面丢了盐格：主料 " + state.primary().size()
                        + " / 调味 " + state.seasoning().size());
            }
        }
        for (VatJeiRecipe.State state : spicyPage.states()) {
            if (state.primary().size() != 1 || state.seasoning().size() != 3) {
                helper.fail("辣白菜的 JEI 页面丢了盐、辣椒酱或鱼露/虾酱格：主料 "
                        + state.primary().size() + " / 调味 " + state.seasoning().size());
            }
        }
        if (sourPage.id().equals(spicyPage.id())) {
            helper.fail("酸菜和辣白菜的 JEI 页面 ID 不能相同");
        }
        helper.succeed();
    }

    @Nullable
    private static VatJeiRecipe pageProducing(List<VatJeiRecipe> pages, Item item) {
        for (VatJeiRecipe page : pages) {
            for (VatJeiRecipe.State state : page.states()) {
                if (state.results().stream().anyMatch(stack -> stack.is(item))) {
                    return page;
                }
            }
        }
        return null;
    }

    /** 抽查 JEI 页面：主料格与盐格的份数必须和配方计算出的展示份数一致 */
    private static void checkPageFollowsIngredient(GameTestHelper helper, VatRecipe recipe,
                                                   List<VatJeiRecipe> pages, VatRecipes.Kind kind) {
        if (recipe.kind() != kind) {
            return;
        }
        int[] expected = recipe.displayedCounts(0);
        for (VatJeiRecipe page : pages) {
            for (VatJeiRecipe.State state : page.states()) {
                int main = shownCount(state.primary());
                int salt = shownCount(state.seasoning());
                if (main != expected[0] || salt != expected[1]) {
                    helper.fail("配方 " + recipe.id() + " 的 JEI 页面份数(" + main + " / " + salt
                            + ") 和配方展示份数(" + expected[0] + " / " + expected[1] + ") 不一样");
                }
            }
        }
    }

    private static int shownCount(List<List<ItemStack>> layer) {
        if (layer.isEmpty() || layer.get(0).isEmpty()) {
            return -1;
        }
        return layer.get(0).get(0).getCount();
    }

    @GameTest(template = "empty")
    public static void finishedPasteCanBrewVinegar(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);

        vat.addWater(3 * VatRecipes.WATER_MB_PER_LEVEL);
        for (int i = 0; i < VatRecipes.PASTE_CHUNKS; i++) {
            vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        }
        for (int i = 0; i < VatRecipes.PASTE_SALT; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setKind(VatRecipes.Kind.PASTE);
        vat.setCover(new ItemStack(Items.WHITE_CARPET));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.PASTE, level));
        if (vat.residueCount() != VatRecipes.RESIDUE_COUNT) {
            helper.fail("大酱酿完缸里应该有 " + VatRecipes.RESIDUE_COUNT + " 份酱渣，实际 " + vat.residueCount());
        }
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.soyPasteSource(), 0);
        vat.takeCover();

        if (VatBrewing.forInsert(vat, new ItemStack(ModItems.CORN_SEEDS.get())) == null) {
            helper.fail("酿完大酱的缸加不进谷物：二次发酵被 forInsert 挡掉了");
        }

        // 醋要一缸水：3 层，一桶一层
        for (int i = 0; i < 3; i++) {
            click(helper, player, new ItemStack(Items.WATER_BUCKET));
        }
        for (int i = 0; i < VatRecipes.VINEGAR_GRAIN_COUNT; i++) {
            click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        }
        Item cloth = clothRug();
        if (cloth == null) {
            helper.succeed();
            return;
        }
        click(helper, player, new ItemStack(cloth));

        if (!vat.isCovered() || !vat.cover().is(cloth)) {
            helper.fail("酱渣缸没有接收粗布毯");
        }
        VatRecipe vinegarRecipe = VatBrewing.ready(vat);
        if (vinegarRecipe == null || vinegarRecipe.kind() != VatRecipes.Kind.VINEGAR
                || vat.kind() != VatRecipes.Kind.VINEGAR) {
            helper.fail("酱渣 + 谷物 + 水 + 粗布毯没有开工（配方也没认出来）");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soySauceResidueRequiresGrainBeforeCloth(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);

        vat.addWater(3 * VatRecipes.WATER_MB_PER_LEVEL);
        for (int i = 0; i < VatRecipes.PASTE_CHUNKS; i++) {
            vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        }
        for (int i = 0; i < VatRecipes.PASTE_SALT; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.addContent(new ItemStack(Items.WHEAT));
        vat.setKind(VatRecipes.Kind.SOY_SAUCE);
        vat.setCover(new ItemStack(Items.WHITE_CARPET));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.SOY_SAUCE, level));
        if (vat.residueCount() != VatRecipes.RESIDUE_COUNT) {
            helper.fail("酱油酿完酱渣数量不对");
        }
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.soySauceSource(), 0);
        vat.takeCover();
        for (int i = 0; i < 3; i++) {
            click(helper, player, new ItemStack(Items.WATER_BUCKET));
        }
        if (vat.waterLayers() != 3) {
            helper.fail("酱油酱渣缸未能续满三层水");
        }
        for (int i = 0; i < VatRecipes.VINEGAR_GRAIN_COUNT - 1; i++) {
            click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        }
        Item cloth = clothRug();
        if (cloth == null) {
            helper.succeed();
            return;
        }
        click(helper, player, new ItemStack(cloth));
        if (vat.isCovered()) {
            helper.fail("谷物未齐时，不应盖上醋的粗布毯");
        }

        click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        click(helper, player, new ItemStack(cloth));
        VatRecipe vinegarRecipe = VatBrewing.ready(vat);
        if (!vat.isCovered() || !vat.cover().is(cloth) || vat.kind() != VatRecipes.Kind.VINEGAR
                || vinegarRecipe == null || vinegarRecipe.kind() != VatRecipes.Kind.VINEGAR) {
            helper.fail("酱油酱渣补齐谷物后应盖粗布毯并开始酿醋");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soySauceResidueStaysForNextRecipe(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        finishSoySauce(helper, level, pos, vat);
        vat.takeCover();

        click(helper, player, new ItemStack(Items.WATER_BUCKET));
        if (vat.waterLayers() != 0 || vat.soySauceMb() == 0 || vat.residueCount() != VatRecipes.RESIDUE_COUNT) {
            helper.fail("酱油没取完时不应续水，也不应拿走酱渣");
        }
        vat.setProductMb(com.gunmu.northeast_china_delight.fluid.ModFluids.soySauceSource(), VatRecipes.SERVING_MB);
        click(helper, player, new ItemStack(Items.GLASS_BOTTLE));
        click(helper, player, new ItemStack(Items.GLASS_BOTTLE));
        click(helper, player, new ItemStack(Items.DIRT));
        if (vat.soySauceMb() != 0 || vat.residueCount() != VatRecipes.RESIDUE_COUNT) {
            helper.fail("酱油取完后，玻璃瓶或无关物品右键不应拿走酱渣");
        }

        click(helper, player, ItemStack.EMPTY);
        if (vat.residueCount() != VatRecipes.RESIDUE_COUNT - 1) {
            helper.fail("空手仍应能逐份取出酱渣");
        }
        vat.addContent(new ItemStack(ModItems.SOY_RESIDUE.get()));
        for (int i = 0; i < 3; i++) {
            click(helper, player, new ItemStack(Items.WATER_BUCKET));
        }
        for (int i = 0; i < VatRecipes.VINEGAR_GRAIN_COUNT; i++) {
            click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        }
        Item cloth = clothRug();
        if (cloth == null) {
            helper.succeed();
            return;
        }
        click(helper, player, new ItemStack(cloth));
        VatRecipe vinegar = VatBrewing.ready(vat);
        if (vat.residueCount() != VatRecipes.RESIDUE_COUNT || !vat.isCovered()
                || vinegar == null || vinegar.kind() != VatRecipes.Kind.VINEGAR
                || vat.kind() != VatRecipes.Kind.VINEGAR) {
            helper.fail("酱渣留在缸里时，加水、加谷物并盖粗布毯后应开始酿醋");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void finishedProductBlocksFollowUpUntilDrained(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        finishSoySauce(helper, level, pos, vat);
        vat.takeCover();

        if (vat.brewedMb() <= 0 || !vat.hasBottledProduct()) {
            helper.fail("酱油完成后应记录在新成品槽里");
        }
        if (VatBrewing.forInsert(vat, new ItemStack(ModItems.CORN_SEEDS.get())) != null
                || VatBrewing.ready(vat) != null) {
            helper.fail("成品液体没取完时不应接下一条配方");
        }
        click(helper, player, new ItemStack(Items.WATER_BUCKET));
        if (vat.waterLayers() != 0) {
            helper.fail("成品液体没取完时不应继续加水");
        }
        Item cloth = clothRug();
        if (cloth != null) {
            click(helper, player, new ItemStack(cloth));
            if (vat.isCovered()) {
                helper.fail("成品液体没取完时不应封口开始下一道工序");
            }
        }

        vat.setProductMb(ModFluids.soySauceSource(), 0);
        if (VatBrewing.forInsert(vat, new ItemStack(ModItems.CORN_SEEDS.get())) == null) {
            helper.fail("成品取完后酱渣应能接上醋的配方");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void processingVatRejectsWaterBeyondRecipeLimit(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        Item cloth = clothRug();
        if (cloth == null) {
            helper.succeed();
            return;
        }

        vat.addContent(new ItemStack(ModItems.SOYBEAN.get()));
        click(helper, player, new ItemStack(Items.WATER_BUCKET));
        click(helper, player, new ItemStack(cloth));
        VatRecipe recipe = VatBrewing.ready(vat);
        if (recipe == null || vat.recipeId() == null || vat.waterLayers() != 1) {
            helper.fail("豆芽应在一层水 + 粗布毯后开工");
        }

        click(helper, player, new ItemStack(Items.WATER_BUCKET));
        if (vat.waterLayers() != 1 || VatBrewing.ready(vat) == null) {
            helper.fail("豆芽只允许一层水，开工后第二桶水必须被拒绝");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stalledProgressReturnsToZeroOnInteraction(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        Item cloth = clothRug();
        if (cloth == null) {
            helper.succeed();
            return;
        }

        vat.addContent(new ItemStack(ModItems.SOYBEAN.get()));
        vat.setKind(VatRecipes.Kind.BEAN_SPROUTS);
        vat.setCover(new ItemStack(cloth));
        vat.addWater(2 * VatRecipes.WATER_MB_PER_LEVEL);
        level.setBlock(pos, level.getBlockState(pos).setValue(Vat.PROGRESS, 5), 3);
        if (VatBrewing.ready(vat) != null) {
            helper.fail("测试状态应超过豆芽的一层水上限");
        }

        click(helper, player, ItemStack.EMPTY);
        if (level.getBlockState(pos).getValue(Vat.PROGRESS) != 0 || vat.recipeId() != null) {
            helper.fail("配方失配后，空手右键应把进度退回 0 并解除旧配方绑定");
        }
        helper.succeed();
    }

    private static void finishSoySauce(GameTestHelper helper, ServerLevel level, BlockPos pos, VatBlockEntity vat) {
        vat.addWater(3 * VatRecipes.WATER_MB_PER_LEVEL);
        for (int i = 0; i < VatRecipes.PASTE_CHUNKS; i++) {
            vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        }
        for (int i = 0; i < VatRecipes.PASTE_SALT; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.addContent(new ItemStack(Items.WHEAT));
        vat.setKind(VatRecipes.Kind.SOY_SAUCE);
        vat.setCover(new ItemStack(Items.WHITE_CARPET));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.SOY_SAUCE, level));
        if (vat.residueCount() != VatRecipes.RESIDUE_COUNT || vat.soySauceMb() <= 0) {
            helper.fail("酱油完成状态不对");
        }
    }

    @GameTest(template = "empty")
    public static void pickleSourWaterCanBrewWhiteVinegar(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);

        vat.addWater(3 * VatRecipes.WATER_MB_PER_LEVEL);
        for (int i = 0; i < 6; i++) {
            vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        }
        for (int i = 0; i < 3; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setKind(VatRecipes.Kind.PICKLE);
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level));
        if (vat.sourWaterMb() < VatRecipes.SOUR_WATER_MB) {
            helper.fail("泡菜腌完应该有酸引水，实际 " + vat.sourWaterMb() + " mB");
        }
        for (int i = 0; i < 6; i++) {
            VatBrewing.takeOne(vat, new java.util.ArrayList<>());
        }
        if (!vat.contents().isEmpty()) {
            helper.fail("菜没取干净，还剩 " + vat.contents().size() + " 份");
        }

        if (VatBrewing.forInsert(vat, new ItemStack(ModItems.CORN_SEEDS.get())) == null) {
            helper.fail("泡菜缸里的酸引水加不进谷物：二次发酵被挡掉了");
        }

        for (int i = 0; i < VatRecipes.VINEGAR_GRAIN_COUNT; i++) {
            click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        }
        Item cloth = clothRug();
        if (cloth == null) {
            helper.succeed();
            return;
        }
        click(helper, player, new ItemStack(cloth));

        if (VatBrewing.ready(vat) == null) {
            helper.fail("酸引水 + 谷物 + 粗布毯没有开工（配方也没认出来）");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    /** 先盖地毯、后倒水：倒完水就该开工（以前加水分支不会触发开工） */
    @GameTest(template = "empty")
    public static void waterAfterSealingStartsBrew(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);

        for (int i = 0; i < VatRecipes.PASTE_CHUNKS; i++) {
            vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        }
        for (int i = 0; i < VatRecipes.PASTE_SALT; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setKind(VatRecipes.Kind.PASTE);
        click(helper, player, new ItemStack(Items.WHITE_CARPET));
        if (!vat.isCovered()) {
            helper.fail("羊毛地毯没能盖到缸上");
        }
        for (int i = 0; i < 3; i++) {
            click(helper, player, new ItemStack(Items.WATER_BUCKET));
        }
        if (vat.waterLayers() != 3) {
            helper.fail("三桶水应该正好三层，实际 " + vat.waterLayers() + " 层");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coverComesBackBeforeFermented(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        vat.setKind(VatRecipes.Kind.PASTE);
        vat.setCover(new ItemStack(Items.WHITE_CARPET));

        click(helper, player, ItemStack.EMPTY);
        if (vat.isCovered()) {
            helper.fail("没发酵的缸取不回盖布");
        }
        helper.succeed();
    }

    /** 管道抽空酸引水后，腌好的菜还得能空手取出来（以前抽空会把缸退回「没做完」，菜就困在缸里） */
    @GameTest(template = "empty")
    public static void pumpDrainKeepsFinishedPicklesCollectible(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        vat.addWater(VatRecipes.WATER_MB_PER_LEVEL);
        for (int i = 0; i < 2; i++) {
            vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        }
        vat.addContent(new ItemStack(ModItems.SALT.get()));
        vat.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level));

        if (vat.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).isEmpty() || vat.sourWaterMb() != 0) {
            helper.fail("管道应能把酸引水抽空");
        }
        if (!vat.isFermented() || vat.recipeId() == null) {
            helper.fail("抽空酸引水后缸里还有菜，应保持做完的状态");
        }
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        for (int i = 0; i < 3; i++) {
            click(helper, player, ItemStack.EMPTY);
        }
        if (player.getInventory().countItem(ModItems.SOUR_CABBAGE.get()) != 2
                || vat.kind() != VatRecipes.Kind.NONE) {
            helper.fail("抽空酸引水后应能先取下石头、再取出两颗酸菜，取完缸复位"
                    + "（酸菜=" + player.getInventory().countItem(ModItems.SOUR_CABBAGE.get())
                    + " 大白菜=" + player.getInventory().countItem(ModItems.NAPA_CABBAGE.get())
                    + " kind=" + vat.kind()
                    + " press=" + vat.press()
                    + " contents=" + vat.contentSnapshot() + "）");
        }
        helper.succeed();
    }

    /** 只出液体的配方被管道抽空后整缸复位：压缸石拿得回来，下一缸换别的配方也能直接投料 */
    @GameTest(template = "empty")
    public static void pumpDrainResetsEmptiedVat(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        finishFishSauce(level, pos, vat);
        vat.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (vat.kind() != VatRecipes.Kind.NONE || vat.recipeId() != null
                || vat.isFermented() || vat.hasProductLiquid()) {
            helper.fail("鱼露被抽空后大缸应整缸复位");
        }
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, ItemStack.EMPTY);
        if (vat.isPressed() || player.getInventory().countItem(Items.STONE) != 1) {
            helper.fail("复位后的空缸，空手右键应能取回压缸石");
        }
        if (VatBrewing.forInsert(vat, new ItemStack(ModItems.SOY_PASTE_CHUNK.get())) == null) {
            helper.fail("复位后的空缸应能投别的配方的料");
        }
        helper.succeed();
    }

    /** 用瓶子取完最后一份就复位：下一次右键直接投料，不用先空点一下 */
    @GameTest(template = "empty")
    public static void bottlingLastServingResetsVat(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        finishFishSauce(level, pos, vat);
        vat.takePress();
        click(helper, player, new ItemStack(Items.GLASS_BOTTLE));
        if (vat.hasProductLiquid() || vat.isFermented() || vat.kind() != VatRecipes.Kind.NONE) {
            helper.fail("鱼露装完最后一瓶，大缸应复位");
        }
        click(helper, player, new ItemStack(Items.COD));
        if (vat.rawFishCount() != 1) {
            helper.fail("复位后第一次右键就该把鱼放进缸里");
        }
        helper.succeed();
    }

    /** 没做完就揭开封口：要能补料改做别的配方（大酱补小麦改酿酱油） */
    @GameTest(template = "empty")
    public static void unsealingUnfinishedVatReleasesRecipe(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.CREATIVE);
        VatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        vat.addWater(3 * VatRecipes.WATER_MB_PER_LEVEL);
        for (int i = 0; i < VatRecipes.PASTE_CHUNKS; i++) {
            vat.addContent(new ItemStack(ModItems.SOY_PASTE_CHUNK.get()));
        }
        for (int i = 0; i < VatRecipes.PASTE_SALT; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        click(helper, player, new ItemStack(Items.WHITE_CARPET));
        VatRecipe paste = VatRecipes.recipeOf(VatRecipes.Kind.PASTE, level);
        if (paste == null || !paste.id().equals(vat.recipeId())) {
            helper.fail("大酱料齐盖上地毯应该开工");
        }

        player.setShiftKeyDown(true);
        click(helper, player, ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        if (vat.isCovered() || vat.recipeId() != null || level.getBlockState(pos).getValue(Vat.PROGRESS) != 0) {
            helper.fail("没做完就揭开地毯，应清零进度并解除大酱的绑定");
        }
        click(helper, player, new ItemStack(Items.WHEAT));
        if (vat.countOf(Items.WHEAT) != 1) {
            helper.fail("揭开地毯后应能补进小麦");
        }
        click(helper, player, new ItemStack(Items.WHITE_CARPET));
        VatRecipe recipe = VatBrewing.ready(vat);
        if (recipe == null || recipe.kind() != VatRecipes.Kind.SOY_SAUCE || vat.kind() != VatRecipes.Kind.SOY_SAUCE) {
            helper.fail("补了小麦再盖上地毯应改酿酱油");
        }
        assertScheduled(helper, level, pos);
        helper.succeed();
    }

    /** 没开工的缸被拆掉（这里用非玩家的方式）：主料原样掉出来，只有盐算化进缸里 */
    @GameTest(template = "empty")
    public static void removingUnstartedVatDropsMainIngredients(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        for (int i = 0; i < VatRecipes.FISH_SAUCE_FISH; i++) {
            vat.addContent(new ItemStack(Items.COD));
        }
        for (int i = 0; i < 2; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        helper.destroyBlock(AT);
        helper.assertItemEntityCountIs(Items.COD, AT, 2.0, VatRecipes.FISH_SAUCE_FISH);
        helper.assertItemEntityNotPresent(ModItems.SALT.get(), AT, 2.0);
        helper.succeed();
    }

    /** 还没开工的缸里倒进去的酸引水，能再用玻璃瓶装回来；装空了缸就复位 */
    @GameTest(template = "empty")
    public static void pouredSourWaterCanBeBottledBack(GameTestHelper helper) {
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        VatBlockEntity vat = placeVat(helper);
        click(helper, player, new ItemStack(ModItems.SOUR_WATER.get()));
        if (vat.sourWaterMb() != VatRecipes.SERVING_MB) {
            helper.fail("空缸应能倒进一瓶酸引水");
        }
        click(helper, player, new ItemStack(Items.GLASS_BOTTLE));
        if (vat.sourWaterMb() != 0 || player.getInventory().countItem(ModItems.SOUR_WATER.get()) != 1
                || vat.kind() != VatRecipes.Kind.NONE) {
            helper.fail("没开工的缸里的酸引水应能用玻璃瓶装回来，装空后缸复位");
        }
        helper.succeed();
    }

    private static void finishFishSauce(ServerLevel level, BlockPos pos, VatBlockEntity vat) {
        for (int i = 0; i < VatRecipes.FISH_SAUCE_FISH; i++) {
            vat.addContent(new ItemStack(Items.COD));
        }
        for (int i = 0; i < VatRecipes.FISH_SAUCE_SALT; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.FISH_SAUCE, level));
    }

    @GameTest(template = "empty")
    public static void vatCollisionStaysOpenUntilProductionStarts(GameTestHelper helper) {
        placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        BlockState idle = level.getBlockState(pos);
        if (idle.getCollisionShape(level, pos).max(Direction.Axis.Y, 0.5, 0.5) > 0.2) {
            helper.fail("没开工的大缸碰撞箱应该留出缸口");
        }
        BlockState brewing = idle.setValue(Vat.PROGRESS, 1);
        if (brewing.getCollisionShape(level, pos).max(Direction.Axis.Y, 0.5, 0.5) < 0.99) {
            helper.fail("制作开始后大缸碰撞箱应该封上");
        }
        BlockState done = idle.setValue(Vat.FERMENTED, true);
        if (done.getCollisionShape(level, pos).max(Direction.Axis.Y, 0.5, 0.5) < 0.99) {
            helper.fail("制作完成后大缸碰撞箱应该封上");
        }
        helper.succeed();
    }

    /** 大缸储量口径统一为 3000 mB（空缸、清水、成品一致） */
    @GameTest(template = "empty")
    public static void vatTankCapacityIsAlwaysThreeBuckets(GameTestHelper helper) {
        VatBlockEntity vat = placeVat(helper);
        if (vat.getTankCapacity(0) != VatRecipes.CAPACITY_MB) {
            helper.fail("空大缸储量应为 3000 mB，实际 " + vat.getTankCapacity(0));
        }
        VatRecipe paste = VatRecipes.recipeOf(VatRecipes.Kind.PASTE, helper.getLevel());
        vat.setRecipe(paste);
        if (vat.getTankCapacity(0) != VatRecipes.CAPACITY_MB) {
            helper.fail("成品大缸储量应统一为 3000 mB，实际 " + vat.getTankCapacity(0));
        }
        helper.succeed();
    }

    /** 三态管道 + 按内容物限流 + 整层边界截断 + 手动水桶补满钳位 */
    @GameTest(template = "empty")
    public static void vatPipeWaterFillRespectsRecipeLimitsAndThreeStateMutex(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatBlockEntity vat = placeVat(helper);

        // 干腌料（生猪肉）不允许管道灌水
        vat.addContent(new ItemStack(Items.PORKCHOP));
        if (vat.isFluidValid(0, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 100))
                || vat.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 100),
                IFluidHandler.FluidAction.EXECUTE) != 0) {
            helper.fail("干腌缸（生猪肉）不应接受管道灌水");
        }
        vat.clearContents();

        // 豆芽（water_max=1）先盖粗布毯再小流量（64 mB/tick）泵水：必须在 1000 mB 整层边界精准截断并开工锁闭
        Item cloth = clothRug();
        if (cloth != null) {
            vat.addContent(new ItemStack(ModItems.SOYBEAN.get()));
            vat.setCover(new ItemStack(cloth));
            int totalFilled = 0;
            for (int tick = 0; tick < 30; tick++) {
                int moved = vat.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 64),
                        IFluidHandler.FluidAction.EXECUTE);
                totalFilled += moved;
                // 备料态与发酵锁闭态均严禁 drain
                if (!vat.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty()) {
                    helper.fail("未发酵大缸不应允许管道抽液（tick=" + tick + "）");
                }
            }
            if (totalFilled != 1000 || vat.waterMb() != 1000 || vat.recipeId() == null) {
                helper.fail("豆芽缸应精准灌满 1000 mB 后开工停泵，实际 total=" + totalFilled
                        + " waterMb=" + vat.waterMb() + " recipe=" + vat.recipeId());
            }
            assertScheduled(helper, level, pos);
            if (vat.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 100),
                    IFluidHandler.FluidAction.EXECUTE) != 0) {
                helper.fail("发酵中的豆芽缸必须锁闭禁灌");
            }
        }

        // 压着压缸石的大缸必须拒绝管道灌液
        Vat.reset(level, pos, level.getBlockState(pos), vat);
        vat.takeCover();
        vat.setPress(new ItemStack(Items.STONE));
        if (vat.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500),
                IFluidHandler.FluidAction.EXECUTE) != 0) {
            helper.fail("压着压缸石的大缸不应允许管道灌水");
        }
        vat.takePress();

        // 通过加载器方块能力（管道实际入口）验证侧向灌水与手动水桶补零头钳位到 3000 mB
        IFluidHandler capHandler;
        //? if <1.20.2 {
        capHandler = vat.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                Direction.NORTH).orElse(null);
        //?} else {
        /*capHandler = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                pos, Direction.NORTH);
        *///?}
        if (capHandler == null) {
            helper.fail("大缸侧面必须暴露方块流体能力");
        }
        capHandler.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000),
                IFluidHandler.FluidAction.EXECUTE);
        capHandler.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000),
                IFluidHandler.FluidAction.EXECUTE);
        capHandler.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 450),
                IFluidHandler.FluidAction.EXECUTE);
        if (vat.waterMb() != 2450 || capHandler.getFluidInTank(0).getAmount() != 2450) {
            helper.fail("小流量灌水后应准确记录 2450 mB，实际 " + vat.waterMb());
        }
        Player player = mockPlayer(helper, GameType.SURVIVAL);
        click(helper, player, new ItemStack(Items.WATER_BUCKET));
        if (vat.waterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("2450 mB 缸再倒一桶水应钳位补满至 3000 mB，实际 " + vat.waterMb());
        }
        helper.succeed();
    }

    /** 流水线双缸：缸 A 腌泡菜（成品态只出酸引水）→ 泵 → 缸 B 攒酸引水（备料态只进不出）→ 酿白醋 → 抽空复位 */
    @GameTest(template = "empty")
    public static void vatPipelinePickleSourWaterToWhiteVinegar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos posA = helper.absolutePos(AT);
        BlockPos relB = AT.east(2);
        BlockPos posB = helper.absolutePos(relB);
        helper.setBlock(AT, ModBlocks.VAT.get());
        helper.setBlock(relB, ModBlocks.VAT.get());
        VatBlockEntity vatA = (VatBlockEntity) helper.getBlockEntity(AT);
        VatBlockEntity vatB = (VatBlockEntity) helper.getBlockEntity(relB);

        // 缸 A 完成 1 层泡菜（产出 1000 mB 酸引水）
        vatA.addWater(VatRecipes.WATER_MB_PER_LEVEL);
        vatA.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        vatA.addContent(new ItemStack(ModItems.SALT.get()));
        vatA.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, posA, vatA, VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level));

        // 缸 A 处于成品态：只出不进
        if (vatA.fill(new FluidStack(ModFluids.sourWaterSource(), 250),
                IFluidHandler.FluidAction.EXECUTE) != 0) {
            helper.fail("成品泡菜缸在未投下游料前不应允许管道灌入酸引水");
        }
        FluidStack pulled = vatA.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        if (pulled.getAmount() != 1000 || !pulled.getFluid().isSame(ModFluids.sourWaterSource())) {
            helper.fail("流水线应能从缸 A 抽出 1000 mB 酸引水");
        }

        // 缸 B 处于备料态：只进不出，攒满 3000 mB
        int in1 = vatB.fill(pulled, IFluidHandler.FluidAction.EXECUTE);
        int in2 = vatB.fill(new FluidStack(ModFluids.sourWaterSource(), 2500),
                IFluidHandler.FluidAction.EXECUTE);
        if (in1 != 1000 || in2 != 2000 || vatB.sourWaterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("缸 B 应精准收满 3000 mB 酸引水，实际 in1=" + in1 + " in2=" + in2
                    + " total=" + vatB.sourWaterMb());
        }
        if (!vatB.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty()) {
            helper.fail("缸 B 在白醋备料态严禁抽走未发酵的酸引水");
        }

        // 缸 B 投谷物 + 粗布毯进入白醋发酵锁闭态，完成后产出白醋并可抽空复位
        for (int i = 0; i < VatRecipes.VINEGAR_GRAIN_COUNT; i++) {
            vatB.addContent(new ItemStack(ModItems.CORN_SEEDS.get()));
        }
        Item cloth = clothRug();
        if (cloth != null) {
            vatB.setCover(new ItemStack(cloth));
            VatBrewing.complete(level, posB, vatB, VatRecipes.recipeOf(VatRecipes.Kind.WHITE_VINEGAR, level));
            // 盖着布的成品白醋缸处于锁闭态（双禁）
            if (!vatB.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty()
                    || vatB.fill(new FluidStack(ModFluids.sourWaterSource(), 250),
                    IFluidHandler.FluidAction.EXECUTE) != 0) {
                helper.fail("盖着布的成品白醋缸必须双禁");
            }
            vatB.takeCover();
            // 揭布后切成品态：只出白醋不进酸引水
            if (vatB.fill(new FluidStack(ModFluids.sourWaterSource(), 250),
                    IFluidHandler.FluidAction.EXECUTE) != 0) {
                helper.fail("白醋成品态不应允许灌入酸引水");
            }
            FluidStack vinegar = vatB.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
            if (vinegar.getAmount() != VatRecipes.WHITE_VINEGAR_SERVINGS * VatRecipes.SERVING_MB
                    || !vinegar.getFluid().isSame(ModFluids.whiteVinegarSource())) {
                helper.fail("应能抽出 2500 mB 白醋，实际 " + vinegar.getAmount());
            }
            if (vatB.isFermented() || vatB.kind() != VatRecipes.Kind.NONE) {
                helper.fail("白醋抽空后缸 B 应复位回空缸备料态");
            }
            if (vatB.fill(new FluidStack(ModFluids.sourWaterSource(), 500),
                    IFluidHandler.FluidAction.EXECUTE) != 500) {
                helper.fail("复位后的缸 B 应可立即接下一轮酸引水");
            }
        }
        helper.succeed();
    }

    /** 单缸原地连锁切态：1 层泡菜取菜后投入谷物立刻切出成品态（禁抽、开灌）并由管道补满 3000 mB 酿白醋 */
    @GameTest(template = "empty")
    public static void vatInPlaceChainedFollowUpSwitchesStateOnInsert(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatBlockEntity vat = placeVat(helper);
        Player player = mockPlayer(helper, GameType.CREATIVE);

        vat.addWater(VatRecipes.WATER_MB_PER_LEVEL);
        vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        vat.addContent(new ItemStack(ModItems.SALT.get()));
        vat.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level));
        vat.takePress();
        VatBrewing.takeOne(vat, new ArrayList<>());

        // 投谷物前是成品态：可抽不可灌
        if (vat.drain(1000, IFluidHandler.FluidAction.SIMULATE).getAmount() != 1000
                || vat.fill(new FluidStack(ModFluids.sourWaterSource(), 500),
                IFluidHandler.FluidAction.EXECUTE) != 0) {
            helper.fail("投谷物前 1 层泡菜缸应处于成品态（只出不进）");
        }

        // 投入第 1 份谷物即显式切入白醋备料态：立刻禁抽、开放管道补液
        click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        if (vat.isFermented() || !vat.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty()) {
            helper.fail("投入谷物后应立刻退出成品态并锁定出液管道");
        }
        int topped = vat.fill(new FluidStack(ModFluids.sourWaterSource(), 3000),
                IFluidHandler.FluidAction.EXECUTE);
        if (topped != 2000 || vat.sourWaterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("切入备料态后管道应补齐剩余 2000 mB 酸引水，实际补了 " + topped);
        }
        click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        click(helper, player, new ItemStack(ModItems.CORN_SEEDS.get()));
        Item cloth = clothRug();
        if (cloth != null) {
            click(helper, player, new ItemStack(cloth));
            assertScheduled(helper, level, pos);
        }
        helper.succeed();
    }

    /** 酱油剩酱渣二次发酵：抽空酱油前禁灌清水，抽空后管道可续满 3000 mB 清水酿醋 */
    @GameTest(template = "empty")
    public static void vatSoyResidueFollowUpAcceptsPipeWaterOnlyAfterDrained(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatBlockEntity vat = placeVat(helper);
        finishSoySauce(helper, level, pos, vat);
        vat.takeCover();

        if (vat.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000),
                IFluidHandler.FluidAction.EXECUTE) != 0) {
            helper.fail("酱油未抽空时管道不应允许续水");
        }
        FluidStack drained = vat.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() <= 0 || vat.hasFinishedProductLiquid()) {
            helper.fail("酱油应能被管道抽空");
        }
        int filled = 0;
        for (int i = 0; i < 4; i++) {
            filled += vat.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000),
                    IFluidHandler.FluidAction.EXECUTE);
        }
        if (filled != VatRecipes.CAPACITY_MB || vat.waterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("酱油抽空剩酱渣后，管道应能续满 3000 mB 清水，实际 " + filled);
        }
        helper.succeed();
    }

    /** 数据驱动通用输入流体 JSON 解码、网络同步、JEI 与自定义流体 NBT 存档往返 */
    @GameTest(template = "empty")
    public static void vatCustomInputFluidSchemaAndNbtRoundTrip(GameTestHelper helper) {
        JsonObject config = JsonParser.parseString("""
                {"kind":"WHITE_VINEGAR","seal":"CLOTH","seconds":30,
                 "liquid":{"input_fluid":"northeast_china_delight:soy_sauce","input_mb":1500,
                   "input_after":"DRAIN_REQUIRED","product":"northeast_china_delight:vinegar","product_mb":1500},
                 "slots":[{"ingredient":{"item":"minecraft:sugar"},
                   "bounds":{"type":"exact","count":1},"fate":"CONSUME"}]}
                """).getAsJsonObject();
        VatRecipe recipe = roundTripVerbRecipe(helper, config);
        if (recipe == null || !recipe.liquid().requiresInputFluid()
                || !recipe.liquid().inputFluid().isSame(ModFluids.soySauceSource())
                || recipe.liquid().inputMb() != 1500
                || recipe.liquid().sourWaterMb() != 0) {
            helper.fail("自定义 input_fluid 配方应正确解码、同步且不误判为酸引水");
        }
        VatJeiRecipe.State jeiState = VatJeiRecipes.pagesFor(recipe).get(0).first();
        if (!jeiState.hasLiquid() || !jeiState.liquid().isSame(ModFluids.soySauceSource())
                || jeiState.liquidMb() != 1500) {
            helper.fail("JEI 应自动展示自定义 input_fluid 及其用量");
        }
        for (String invalid : List.of(
                """
                {"kind":"WHITE_VINEGAR","seal":"CLOTH","seconds":30,
                 "liquid":{"water_min":1,"water_max":1,"input_fluid":"northeast_china_delight:soy_sauce","input_mb":1000},
                 "slots":[{"ingredient":{"item":"minecraft:sugar"},"bounds":{"type":"exact","count":1},"fate":"CONSUME"}]}
                """,
                """
                {"kind":"WHITE_VINEGAR","seal":"CLOTH","seconds":30,
                 "liquid":{"input_fluid":"minecraft:water","input_mb":1000},
                 "slots":[{"ingredient":{"item":"minecraft:sugar"},"bounds":{"type":"exact","count":1},"fate":"CONSUME"}]}
                """,
                """
                {"kind":"WHITE_VINEGAR","seal":"CLOTH","seconds":30,
                 "liquid":{"input_fluid":"northeast_china_delight:soy_sauce","input_mb":1000,"sour_water_mb":1000},
                 "slots":[{"ingredient":{"item":"minecraft:sugar"},"bounds":{"type":"exact","count":1},"fate":"CONSUME"}]}
                """)) {
            try {
                com.gunmu.northeast_china_delight.crafting.VatRecipeJson.decode(
                        null, JsonParser.parseString(invalid).getAsJsonObject());
            } catch (JsonParseException expected) {
                continue;
            }
            helper.fail("非法的 input_fluid 配方组合应被拒绝");
        }

        // 自定义输入流体 NBT 存档往返
        VatBlockEntity vat = placeVat(helper);
        vat.setInputFluid(ModFluids.soySauceSource(), 1500);
        //? if <1.20.5 {
        net.minecraft.nbt.CompoundTag tag = vat.saveWithoutMetadata();
        vat.clearContents();
        vat.load(tag);
        //?} else {
        /*net.minecraft.nbt.CompoundTag tag = vat.saveWithoutMetadata(helper.getLevel().registryAccess());
        vat.clearContents();
        vat.loadWithComponents(tag, helper.getLevel().registryAccess());
        *///?}
        if (vat.nonWaterInputFluid() == null || !vat.nonWaterInputFluid().isSame(ModFluids.soySauceSource())
                || vat.inputMb() != 1500 || vat.waterMb() != 0 || vat.sourWaterMb() != 0) {
            helper.fail("自定义输入流体应完整经过 NBT 存档往返");
        }

        // 自定义连锁成品切态与完成结算（soy_sauce → vinegar，不写死酸引水）
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        vat.clearContents();
        vat.addProduct(ModFluids.soySauceSource(), 1500);
        level.setBlock(pos, level.getBlockState(pos).setValue(Vat.FERMENTED, true), 3);
        vat.beginChainedFollowUp(ModFluids.soySauceSource(), 1500);
        level.setBlock(pos, level.getBlockState(pos).setValue(Vat.FERMENTED, false).setValue(Vat.PROGRESS, 0), 3);
        vat.addContent(new ItemStack(Items.SUGAR));
        VatBrewing.complete(level, pos, vat, recipe);
        if (vat.inputMb() != 0 || vat.productMb(ModFluids.vinegarSource()) != 1500
                || !vat.hasFinishedProductLiquid()) {
            helper.fail("自定义输入流体配方完成后应消耗输入液并产出 1500 mB 目标液体");
        }
        FluidStack out = vat.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (out.getAmount() != 1500 || !out.getFluid().isSame(ModFluids.vinegarSource())
                || vat.isFermented() || vat.kind() != VatRecipes.Kind.NONE) {
            helper.fail("自定义连锁产物抽空后大缸应完整复位");
        }
        helper.succeed();
    }

    /** 三态物品能力（漏斗 / 动力臂）：料齐前拒压缸石、料齐收石开工、发酵态双禁、产物态先取石再取成品 */
    @GameTest(template = "empty")
    public static void vatItemHandlerAutoInsertSealWaitAndExtractCycle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatBlockEntity vat = placeVat(helper);
        helper.setBlock(AT.north(), net.minecraft.world.level.block.Blocks.CHEST);
        net.minecraft.world.level.block.entity.ChestBlockEntity chest =
                (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(AT.north());

        IItemHandler upHandler = itemHandlerAt(level, pos, Direction.UP);
        IItemHandler downHandler = itemHandlerAt(level, pos, Direction.DOWN);
        if (upHandler == null || downHandler == null) {
            helper.fail("大缸必须在上方（动力臂）和下方（漏斗）暴露 IItemHandler");
        }
        if (!downHandler.getStackInSlot(0).isEmpty() || !downHandler.extractItem(0, 1, false).isEmpty()) {
            helper.fail("投料态不应允许提取任何物品");
        }
        if (upHandler.insertItem(0, new ItemStack(Items.STONE), false).isEmpty() || vat.isPressed()) {
            helper.fail("料未配齐前自动化投料应拒绝压缸石，避免提前锁缸");
        }

        // 投水桶（空桶返还相邻箱子）、白菜、盐
        if (!upHandler.insertItem(0, new ItemStack(Items.WATER_BUCKET), false).isEmpty()
                || vat.waterMb() != VatRecipes.WATER_MB_PER_LEVEL) {
            helper.fail("投料态应接收水桶并注入 1000 mB 清水");
        }
        if (chest.countItem(Items.BUCKET) != 1) {
            helper.fail("水桶自动投料后空桶应返还至相邻箱子，实际 " + chest.countItem(Items.BUCKET));
        }
        if (!upHandler.insertItem(0, new ItemStack(ModItems.NAPA_CABBAGE.get()), false).isEmpty()
                || !upHandler.insertItem(0, new ItemStack(ModItems.SALT.get()), false).isEmpty()) {
            helper.fail("投料态应接收白菜与盐");
        }

        // 料齐后投入 2 个石头：只收 1 个并立即开工切入发酵态
        ItemStack leftStones = upHandler.insertItem(0, new ItemStack(Items.STONE, 2), false);
        if (leftStones.getCount() != 1 || !vat.isPressed()) {
            helper.fail("料齐后应只接收 1 块压缸石，实际剩余 " + leftStones.getCount());
        }
        assertScheduled(helper, level, pos);

        // 发酵态双禁
        if (upHandler.insertItem(0, new ItemStack(ModItems.NAPA_CABBAGE.get()), false).isEmpty()
                || !downHandler.getStackInSlot(0).isEmpty()
                || !downHandler.extractItem(0, 1, false).isEmpty()) {
            helper.fail("发酵态必须同时禁止投料与取物");
        }

        // 完成切入产物态：先取压缸石、再取酸白菜；期间禁止投料
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level));
        if (upHandler.insertItem(0, new ItemStack(ModItems.CORN_SEEDS.get()), false).isEmpty()) {
            helper.fail("产物态尚未取走压缸石与成品前应禁止投料");
        }
        if (!downHandler.getStackInSlot(0).is(Items.STONE)) {
            helper.fail("产物态槽位预览应优先返回压缸石");
        }
        ItemStack outStone = downHandler.extractItem(0, 64, false);
        if (!outStone.is(Items.STONE) || outStone.getCount() != 1 || vat.isPressed()) {
            helper.fail("产物态应优先取出 1 块压缸石");
        }
        if (!downHandler.getStackInSlot(0).is(ModItems.SOUR_CABBAGE.get())) {
            helper.fail("取走压缸石后槽位预览应返回酸白菜");
        }
        ItemStack outPickle = downHandler.extractItem(0, 64, false);
        if (!outPickle.is(ModItems.SOUR_CABBAGE.get()) || outPickle.getCount() != 1
                || !vat.contents().isEmpty() || !vat.isFermented()) {
            helper.fail("取出酸白菜后缸里留酸引水应保持产物态待抽液或接下游");
        }
        helper.succeed();
    }

    /** 产物态取走地毯立即解锁管道抽液；纯液体产物被管道先抽空后空缸仍可取出残留压缸石 */
    @GameTest(template = "empty")
    public static void vatItemHandlerCoverRemovalUnlocksPipeAndLeftoverPressExtract(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatBlockEntity vat = placeVat(helper);
        IItemHandler handler = itemHandlerAt(level, pos, Direction.UP);
        if (handler == null) {
            helper.fail("大缸未暴露 IItemHandler");
        }

        // 1. 酱油成品缸盖着地毯：取地毯解锁抽液，随后取空酱渣 + 抽空酱油后自动复位
        finishSoySauce(helper, level, pos, vat);
        if (!vat.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty()) {
            helper.fail("盖着地毯的成品酱油缸应先锁住流体抽取");
        }
        ItemStack cover = handler.extractItem(0, 1, false);
        if (!cover.is(Items.WHITE_CARPET) || vat.isCovered()) {
            helper.fail("产物态应优先取出蒙缸地毯");
        }
        FluidStack drained = vat.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() <= 0 || !drained.getFluid().isSame(ModFluids.soySauceSource())) {
            helper.fail("取出地毯后管道应立刻可以抽出酱油");
        }
        for (int i = 0; i < VatRecipes.RESIDUE_COUNT; i++) {
            ItemStack residue = handler.extractItem(0, 1, false);
            if (!residue.is(ModItems.SOY_RESIDUE.get())) {
                helper.fail("应逐个取出酱渣，第 " + (i + 1) + " 次实际 " + residue);
            }
        }
        if (vat.isFermented() || vat.kind() != VatRecipes.Kind.NONE) {
            helper.fail("酱油与酱渣全部取空后大缸应自动复位");
        }

        // 2. 鱼露成品缸被管道先抽空后只剩压缸石：空缸仍应允许取出残留压缸石防卡死
        for (int i = 0; i < 3; i++) {
            vat.addContent(new ItemStack(Items.COD));
        }
        for (int i = 0; i < 6; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.FISH_SAUCE, level));
        FluidStack fishSauce = vat.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (fishSauce.getAmount() <= 0 || vat.isFermented() || !vat.isPressed()) {
            helper.fail("鱼露被管道抽空后应复位为带残留压缸石的空缸");
        }
        if (handler.insertItem(0, new ItemStack(ModItems.SALT.get()), false).isEmpty()) {
            helper.fail("带残留压缸石的空缸不应接收新投料");
        }
        if (!handler.getStackInSlot(0).is(Items.STONE)
                || !handler.extractItem(0, 1, false).is(Items.STONE) || vat.isPressed()) {
            helper.fail("带残留压缸石的空缸必须允许自动化取出压缸石以防卡死");
        }
        helper.succeed();
    }

    /** 调料流体严禁管道投放 + 容器返还投料（辣椒酱/鱼露瓶）+ 酸引水残留原地切入白醋投料态 */
    @GameTest(template = "empty")
    public static void vatItemHandlerChainedSourWaterFollowUpAndSeasoningFluidBlocked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatBlockEntity vat = placeVat(helper);
        helper.setBlock(AT.north(), net.minecraft.world.level.block.Blocks.CHEST);
        net.minecraft.world.level.block.entity.ChestBlockEntity chest =
                (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(AT.north());
        IItemHandler handler = itemHandlerAt(level, pos, Direction.UP);
        if (handler == null) {
            helper.fail("大缸未暴露 IItemHandler");
        }

        // 1. 调料流体严禁通过管道灌入大缸
        for (net.minecraft.world.level.material.Fluid seasoningFluid : List.of(
                ModFluids.fishSauceSource(), ModFluids.shrimpPasteSource(),
                ModFluids.chiliSauceSource(), ModFluids.soySauceSource())) {
            if (vat.fill(new FluidStack(seasoningFluid, 250), IFluidHandler.FluidAction.EXECUTE) != 0) {
                helper.fail("调料流体严禁通过流体管道投放入缸: " + seasoningFluid);
            }
        }

        // 2. 辣白菜自动化投料：辣椒酱返还空碗、鱼露瓶返还余量瓶、不足一份拒收、干腌拒收水桶
        if (!handler.insertItem(0, new ItemStack(ModItems.NAPA_CABBAGE.get()), false).isEmpty()
                || !handler.insertItem(0, new ItemStack(ModItems.SALT.get()), false).isEmpty()
                || !handler.insertItem(0, new ItemStack(ModItems.CHILI_SAUCE.get()), false).isEmpty()) {
            helper.fail("辣白菜干腌原料与辣椒酱应可通过物品能力投入");
        }
        if (chest.countItem(Items.BOWL) != 1) {
            helper.fail("辣椒酱自动投料后空碗应返还至相邻箱子");
        }
        if (handler.insertItem(0, new ItemStack(Items.WATER_BUCKET), false).isEmpty()) {
            helper.fail("缸内已有干腌辣白菜原料时不应接收水桶");
        }
        ItemStack underDosed = new ItemStack(ModItems.FISH_SAUCE.get());
        underDosed.setDamageValue(SeasoningBottleItem.CAPACITY_MB - 20);
        if (handler.insertItem(0, underDosed, false).isEmpty()) {
            helper.fail("不足一份（50 mB）的鱼露瓶应被拒绝");
        }
        if (!handler.insertItem(0, new ItemStack(ModItems.FISH_SAUCE.get()), false).isEmpty()) {
            helper.fail("满瓶鱼露应可按一份自动投入辣白菜缸");
        }
        boolean foundPartialBottle = false;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack s = chest.getItem(i);
            if (s.is(ModItems.FISH_SAUCE.get())
                    && SeasoningBottleItem.remainingMb(s) == SeasoningBottleItem.CAPACITY_MB - SeasoningBottleItem.DOSE_MB) {
                foundPartialBottle = true;
                break;
            }
        }
        if (!foundPartialBottle) {
            helper.fail("鱼露瓶自动投料后应返还扣去一份的剩余鱼露瓶到相邻箱子");
        }

        // 3. 泡菜取完压缸石与酸白菜后留 1000 mB 酸引水 → 投入谷物原地切入投料态并续酸引水瓶酿白醋
        Vat.reset(level, pos, level.getBlockState(pos), vat);
        vat.addWater(VatRecipes.WATER_MB_PER_LEVEL);
        vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        vat.addContent(new ItemStack(ModItems.SALT.get()));
        vat.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, pos, vat, VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level));
        handler.extractItem(0, 1, false);
        handler.extractItem(0, 1, false);
        if (handler.insertItem(0, new ItemStack(Items.PORKCHOP), false).isEmpty()) {
            helper.fail("留有酸引水的产物态不应接收无关的生猪排");
        }
        if (!handler.insertItem(0, new ItemStack(ModItems.CORN_SEEDS.get()), false).isEmpty()
                || vat.isFermented() || vat.sourWaterMb() != VatRecipes.WATER_MB_PER_LEVEL) {
            helper.fail("投入下游谷物应原地切入投料态并保留 1000 mB 酸引水");
        }
        if (!handler.insertItem(0, new ItemStack(ModItems.SOUR_WATER.get()), false).isEmpty()
                || vat.sourWaterMb() != VatRecipes.WATER_MB_PER_LEVEL + VatRecipes.SERVING_MB
                || chest.countItem(Items.GLASS_BOTTLE) != 1) {
            helper.fail("切入白醋投料态后应可自动投入酸引水瓶并返还空玻璃瓶");
        }
        vat.setSourWaterMb(VatRecipes.CAPACITY_MB);
        handler.insertItem(0, new ItemStack(ModItems.CORN_SEEDS.get()), false);
        handler.insertItem(0, new ItemStack(ModItems.CORN_SEEDS.get()), false);
        Item cloth = clothRug();
        if (cloth != null) {
            if (!handler.insertItem(0, new ItemStack(cloth), false).isEmpty() || !vat.isCovered()) {
                helper.fail("白醋料齐后应自动接收粗布毯开工");
            }
            assertScheduled(helper, level, pos);
        }
        helper.succeed();
    }

    /** 酸引水免盐腌泡菜：覆盖全部五类泡菜、不加盐、按层耗时为盐水腌制的 60%、不消耗酸引水并支持母水原地无限续腌 */
    @GameTest(template = "empty")
    public static void vatSourWaterPicklingNoSaltFasterAndPreservesMotherLiquid(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        VatRecipe brinePickle = VatRecipes.recipeOf(VatRecipes.Kind.PICKLE, level);
        VatRecipe sourPickle = VatRecipes.recipeOf(VatRecipes.Kind.SOUR_WATER_PICKLE, level);
        if (brinePickle == null || sourPickle == null) {
            helper.fail("缺少盐水泡菜或酸引水泡菜配方");
        }
        if (sourPickle.seconds() != VatRecipes.SOUR_WATER_PICKLE_SECONDS_PER_LAYER
                || !sourPickle.secondsPerLayer()
                || sourPickle.liquid().sourWaterMb() != VatRecipes.WATER_MB_PER_LEVEL
                || sourPickle.liquid().inputMbMax() != VatRecipes.CAPACITY_MB
                || sourPickle.liquid().inputAfter() != VatRecipe.LiquidAfter.KEEP) {
            helper.fail("酸引水泡菜配方基础参数不符预期");
        }

        // 1. 校验 1/2/3 层耗时严格为盐水泡菜的 60%（36s / 72s / 108s vs 60s / 120s / 180s）
        VatBlockEntity vat = placeVat(helper);
        for (int layers = 1; layers <= 3; layers++) {
            vat.clearContents();
            vat.setWaterMb(layers * VatRecipes.WATER_MB_PER_LEVEL);
            int brineStep = VatBrewing.stepTicks(brinePickle, vat);
            vat.clearContents();
            vat.setSourWaterMb(layers * VatRecipes.WATER_MB_PER_LEVEL);
            int sourStep = VatBrewing.stepTicks(sourPickle, vat);
            if (sourStep * 5 != brineStep * 3) {
                helper.fail(layers + " 层酸引水泡菜耗时应严格为盐水泡菜的 60%，实际 sour="
                        + sourStep + " brine=" + brineStep);
            }
        }

        // 2. 先完成一轮 3 层盐水泡菜得到 3000 mB 酸引水；未取走成品前不可原地续腌
        Vat.reset(level, pos, level.getBlockState(pos), vat);
        vat.setWaterMb(VatRecipes.CAPACITY_MB);
        vat.addContent(new ItemStack(ModItems.NAPA_CABBAGE.get()));
        for (int i = 0; i < 3; i++) {
            vat.addContent(new ItemStack(ModItems.SALT.get()));
        }
        vat.setPress(new ItemStack(Items.STONE));
        VatBrewing.complete(level, pos, vat, brinePickle);
        vat.takePress();
        if (VatBrewing.forInsert(vat, new ItemStack(ModItems.CUCUMBER.get())) != null) {
            helper.fail("成品酸菜尚未取出前，不应允许直接投入新菜覆盖成品");
        }
        if (!VatBrewing.takeOne(vat, new ArrayList<>()).is(ModItems.SOUR_CABBAGE.get())) {
            helper.fail("应先取出第一轮盐水腌制的酸白菜");
        }

        // 3. 第二轮：用 3000 mB 酸引水免盐混腌全部五类泡菜（6 份），拒收盐、完工不消耗酸引水
        IItemHandler handler = itemHandlerAt(level, pos, Direction.UP);
        if (handler == null) {
            helper.fail("大缸未暴露 IItemHandler");
        }
        if (handler.insertItem(0, new ItemStack(ModItems.SALT.get()), false).isEmpty()) {
            helper.fail("酸引水泡菜无需加盐，不应接收盐");
        }
        List<Item> inputs = List.of(
                ModItems.NAPA_CABBAGE.get(),
                ModItems.SNOW_MUSTARD.get(),
                ModItems.CUCUMBER.get(),
                Items.CARROT,
                ModItems.GREEN_RADISH.get(),
                ModItems.CUCUMBER.get());
        for (Item item : inputs) {
            if (!handler.insertItem(0, new ItemStack(item), false).isEmpty()) {
                helper.fail("3000 mB 酸引水应可接收泡菜蔬菜：" + item);
            }
        }
        if (vat.isFermented() || vat.sourWaterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("投入首份蔬菜后应原地切入投料态并保留 3000 mB 酸引水");
        }
        if (handler.insertItem(0, new ItemStack(ModItems.SALT.get()), false).isEmpty()) {
            helper.fail("酸引水投料态不应接收盐");
        }
        if (handler.insertItem(0, new ItemStack(ModItems.NAPA_CABBAGE.get()), false).isEmpty()) {
            helper.fail("3 层酸引水最多装 6 份泡菜蔬菜，第 7 份应被拒绝");
        }
        if (!handler.insertItem(0, new ItemStack(Items.STONE), false).isEmpty() || !vat.isPressed()) {
            helper.fail("酸引水泡菜免盐凑齐蔬菜后应可自动压石开工");
        }
        assertScheduled(helper, level, pos);
        VatBrewing.complete(level, pos, vat, sourPickle);
        if (vat.sourWaterMb() != VatRecipes.CAPACITY_MB || !vat.hasFinishedProductLiquid()) {
            helper.fail("酸引水泡菜完成后绝不能消耗酸引水，实际剩余 " + vat.sourWaterMb());
        }
        if (!handler.extractItem(0, 1, false).is(Items.STONE)) {
            helper.fail("应先取出压缸石");
        }
        List<Item> expectedOutputs = List.of(
                ModItems.SOUR_CABBAGE.get(),
                ModItems.PICKLED_SNOW_MUSTARD.get(),
                ModItems.PICKLED_CUCUMBER.get(),
                ModItems.PICKLED_CARROT.get(),
                ModItems.PICKLED_GREEN_RADISH.get(),
                ModItems.PICKLED_CUCUMBER.get());
        for (Item expected : expectedOutputs) {
            ItemStack out = handler.extractItem(0, 1, false);
            if (!out.is(expected)) {
                helper.fail("酸引水腌制成品不符：期望 " + expected + "，实际 " + out);
            }
        }
        if (!vat.isFermented() || vat.sourWaterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("取空成品后酸引水母液应完整留在缸中");
        }

        // 4. 第三轮：酸引水泡菜完成后（同配方）原地继续续腌，验证无限复用
        if (!handler.insertItem(0, new ItemStack(ModItems.GREEN_RADISH.get()), false).isEmpty()
                || vat.isFermented() || vat.sourWaterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("老坛酸引水应支持同配方原地无限续腌");
        }
        if (!handler.insertItem(0, new ItemStack(Items.STONE), false).isEmpty()) {
            helper.fail("第三轮续腌免盐投料后应可立即压石开工");
        }
        VatBrewing.complete(level, pos, vat, sourPickle);
        if (vat.sourWaterMb() != VatRecipes.CAPACITY_MB) {
            helper.fail("第三轮续腌完成后酸引水仍应保持 3000 mB，实际 " + vat.sourWaterMb());
        }

        // 5. JEI 页面校验：5 页（五类泡菜），每页 3 档（1/2/3 层），免盐，输出保留等量酸引水
        List<VatJeiRecipe> pages = VatJeiRecipes.pagesFor(sourPickle);
        if (pages.size() != 5) {
            helper.fail("酸引水泡菜 JEI 应拆出 5 页，实际 " + pages.size());
        }
        for (VatJeiRecipe page : pages) {
            if (page.states().size() != 3) {
                helper.fail("酸引水泡菜 JEI 每页应有 3 档液层，实际 " + page.states().size());
            }
            for (int i = 0; i < 3; i++) {
                int layers = i + 1;
                VatJeiRecipe.State s = page.states().get(i);
                if (!s.seasoning().isEmpty()
                        || s.liquid() == null || !s.liquid().isSame(ModFluids.sourWaterSource())
                        || s.liquidMb() != (long) layers * VatRecipes.WATER_MB_PER_LEVEL
                        || s.resultFluid() == null || !s.resultFluid().isSame(ModFluids.sourWaterSource())
                        || s.resultFluidMb() != s.liquidMb()
                        || s.seconds() != layers * VatRecipes.SOUR_WATER_PICKLE_SECONDS_PER_LEVEL) {
                    helper.fail("酸引水泡菜 JEI 第 " + layers + " 层展示数据错误：" + page.id());
                }
            }
        }
        helper.succeed();
    }

    @Nullable
    private static IItemHandler itemHandlerAt(ServerLevel level, BlockPos pos, Direction side) {
        //? if <1.20.2 {
        net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
        return be == null ? null : be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
        //?} else {
        /*return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        *///?}
    }

    private static VatBlockEntity placeVat(GameTestHelper helper) {
        helper.setBlock(AT, ModBlocks.VAT.get());
        return (VatBlockEntity) helper.getBlockEntity(AT);
    }

    private static void click(GameTestHelper helper, Player player, ItemStack stack) {
        // 每次空手点击都换一个空快捷栏槽：拾取物会优先进入当前选中槽，
        // 连续点击同一个槽会把上一轮捡到的东西覆盖掉，这不是大缸的行为。
        for (int slot = 8; slot >= 0; slot--) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                player.getInventory().selected = slot;
                break;
            }
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(AT, player);
    }

    private static void assertScheduled(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        if (!level.getBlockTicks().hasScheduledTick(pos, ModBlocks.VAT.get())) {
            helper.fail("条件齐了但没排上工序：这一缸不会自己往下走");
        }
    }

    private static Item clothRug() {
        Item rug = BuiltInRegistries.ITEM.get(
                DdIds.of("farmersdelight", "canvas_rug"));
        return rug == Items.AIR ? null : rug;
    }
}
