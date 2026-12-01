package com.gunmu.northeast_china_delight.crafting;

import com.gunmu.northeast_china_delight.block.VatBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大缸配方注册表的自检（新增配方时防踩坑）。声明式配方的代价是"写错了不会报错"：份数算不出来、JEI 一页装不下、两个格子收同一种东西……这些在代码里都是合法写法，只有玩到才发
 * 现。
 */
public final class VatRecipeValidator {

    private VatRecipeValidator() {
    }

    public static final int MAX_SLOTS_PER_LAYER = 4;
    public static final int MAX_ROWS = 5;

    /** 跑一遍全部规则，返回问题清单（空 = 全过） */
    public static List<String> check(List<VatRecipe> recipes) {
        return check(recipes, false);
    }

    public static List<String> check(List<VatRecipe> recipes, boolean allowMissingKinds) {
        List<String> problems = new ArrayList<>();
        Map<VatRecipes.Kind, String> kinds = new LinkedHashMap<>();
        List<ItemStack> everyItem = allItems();
        for (VatRecipe recipe : recipes) {
            checkKindUnique(recipe, kinds, problems);
            checkNumbers(recipe, problems);
            checkJeiCapacity(recipe, problems);
            checkFillable(recipe, problems);
            checkDisplayedCounts(recipe, problems);
            checkOverlappingSlots(recipe, everyItem, problems);
        }
        if (!allowMissingKinds) {
            for (VatRecipes.Kind kind : VatRecipes.Kind.values()) {
                if (kind != VatRecipes.Kind.NONE && !kinds.containsKey(kind)) {
                    problems.add("Kind." + kind + " 没有任何配方：大缸永远不会进入这个状态");
                }
            }
        }
        return problems;
    }

    private static void checkKindUnique(VatRecipe recipe, Map<VatRecipes.Kind, String> kinds, List<String> problems) {
        if (recipe.kind() == VatRecipes.Kind.NONE) {
            problems.add("配方 " + recipe.id() + " 用的是 Kind.NONE：空缸不是一个配方，取货规则会认不出来");
            return;
        }
        String other = kinds.putIfAbsent(recipe.kind(), recipe.id());
        if (other != null) {
            problems.add("WARN Kind." + recipe.kind() + " 同时被配方 " + other + " 和 " + recipe.id()
                    + " 使用：旧存档按 Kind 回退时选 priority 高的配方");
        }
    }

    private static void checkNumbers(VatRecipe recipe, List<String> problems) {
        if (recipe.slots().isEmpty()) {
            problems.add("配方 " + recipe.id() + " 一个投料格都没有");
        }
        if (recipe.seconds() <= 0) {
            problems.add("配方 " + recipe.id() + " 的时长不是正数：" + recipe.seconds());
        }
        if (recipe.liquid().waterMin() > recipe.liquid().waterMax()) {
            problems.add("配方 " + recipe.id() + " 的水位区间反了："
                    + recipe.liquid().waterMin() + " ~ " + recipe.liquid().waterMax());
        }
        if (recipe.liquid().requiresInputFluid()
                && (recipe.liquid().waterMax() > 0 || recipe.liquid().inputMb() <= 0
                || recipe.liquid().inputMbMax() < recipe.liquid().inputMb()
                || recipe.liquid().inputMbMax() > VatRecipes.CAPACITY_MB)) {
            problems.add("配方 " + recipe.id() + " 的输入流体配置不合法（不能同时要求清水，且用量不能超过 "
                    + VatRecipes.CAPACITY_MB + " mB）");
        }
        int[] blank = new int[recipe.slots().size()];
        for (int i = 0; i < recipe.slots().size(); i++) {
            VatRecipe.Slot slot = recipe.slots().get(i);
            if (slot.fate() == VatRecipe.Fate.CONVERT && slot.product() == null) {
                problems.add("配方 " + recipe.id() + " 第 " + i + " 格是 CONVERT（完成时变成另一样东西）却没写产物");
            }
            for (int level : levelsOf(recipe)) {
                VatRecipe.Bounds bounds = slot.bounds().get(new VatRecipe.AssumedCounts(level, blank, recipe));
                if (bounds.min() > bounds.max()) {
                    problems.add("配方 " + recipe.id() + " 第 " + i + " 格在 " + level + " 层水时下限大于上限："
                            + bounds.min() + " > " + bounds.max());
                }
            }
        }
    }

    private static void checkJeiCapacity(VatRecipe recipe, List<String> problems) {
        int seasoning = 0;
        int primary = 0;
        for (VatRecipe.Slot slot : recipe.slots()) {
            if (slot.layer() == VatRecipe.Layer.SEASONING) {
                seasoning++;
            } else {
                primary++;
            }
        }
        if (seasoning > MAX_SLOTS_PER_LAYER || primary > MAX_SLOTS_PER_LAYER) {
            problems.add("配方 " + recipe.id() + " 的投料格太多（配料 " + seasoning + " / 食材 " + primary
                    + "）：JEI 一层最多画 " + MAX_SLOTS_PER_LAYER + " 格，再多会数组越界");
        }
        int rows = (recipe.seal() == VatRecipe.Seal.NONE ? 0 : 1)
                + layerRows(seasoning) + layerRows(primary)
                + (recipe.liquid().waterMin() > 0 || recipe.liquid().requiresInputFluid() ? 1 : 0);
        if (rows > MAX_ROWS) {
            problems.add("配方 " + recipe.id() + " 在 JEI 里要占 " + rows + " 行，超过一页的 "
                    + MAX_ROWS + " 行（把分类画布加大，或者拆配方）");
        }
    }

    /** 一缸装得下：各格上限之和 ≤ MAX_ENTRIES，否则放满了也凑不齐 */
    private static void checkFillable(VatRecipe recipe, List<String> problems) {
        for (int level : levelsOf(recipe)) {
            int[] counts = recipe.displayedCounts(level);
            long lowest = 0;
            long highest = 0;
            for (int i = 0; i < recipe.slots().size(); i++) {
                lowest += Math.max(1, recipe.slots().get(i).bounds()
                        .get(new VatRecipe.AssumedCounts(level, counts, recipe)).min());
                VatRecipe.Bounds bounds = recipe.slots().get(i).bounds()
                        .get(new VatRecipe.AssumedCounts(level, counts, recipe));
                highest += bounds.max() == Integer.MAX_VALUE ? bounds.min() : bounds.max();
            }
            if (lowest > VatBlockEntity.MAX_ENTRIES || highest > VatBlockEntity.MAX_ENTRIES) {
                problems.add("配方 " + recipe.id() + " 在 " + level + " 层水时最多要放 " + highest
                        + " 份料（至少 " + lowest + "），超过大缸能装的 "
                        + VatBlockEntity.MAX_ENTRIES + " 份");
            }
        }
    }

    /** JEI 上写的份数必须真的能开工（"盐数 = 肉数"这类跨格规则就是靠这条兜住的） */
    private static void checkDisplayedCounts(VatRecipe recipe, List<String> problems) {
        VatRecipe.Liquid liquid = recipe.liquid();
        for (int level : levelsOf(recipe)) {
            int[] counts = recipe.displayedCounts(level);
            boolean layeredInput = liquid.waterMin() <= 0 && liquid.isLayeredInputFluid();
            VatRecipe.Counts view = VatRecipe.assumedCounts(layeredInput ? 0 : level, level, counts, recipe);
            int inputMb = layeredInput ? level * VatRecipes.WATER_MB_PER_LEVEL : liquid.inputMb();
            if (!recipe.materialsReady(view, liquid.inputFluid(), inputMb)) {
                problems.add("配方 " + recipe.id() + " 在 " + level + " 层液体时按规则算出来的份数是 "
                        + Arrays.toString(counts) + "，照这个数投料开不了工（JEI 上会写错份数）");
            }
        }
    }

    private static void checkOverlappingSlots(VatRecipe recipe, List<ItemStack> everyItem, List<String> problems) {
        List<VatRecipe.Slot> slots = recipe.slots();
        for (int i = 0; i < slots.size(); i++) {
            for (int j = i + 1; j < slots.size(); j++) {
                for (ItemStack stack : everyItem) {
                    if (slots.get(i).matcher().test(stack) && slots.get(j).matcher().test(stack)) {
                        problems.add("WARN 配方 " + recipe.id() + " 的第 " + i + " 格和第 " + j + " 格都收 "
                                + BuiltInRegistries.ITEM.getKey(stack.getItem())
                                + "：投料只会落进前面那一格，完成后也只会按那一格的去向处理");
                        break;
                    }
                }
            }
        }
    }

    private static int[] levelsOf(VatRecipe recipe) {
        VatRecipe.Liquid liquid = recipe.liquid();
        if (liquid.waterMin() > 0) {
            return levelRange(liquid.waterMin(), liquid.waterMax());
        }
        if (liquid.isLayeredInputFluid()) {
            return levelRange(liquid.inputMinLayers(), liquid.inputMaxLayers());
        }
        return new int[] { 0 };
    }

    private static int[] levelRange(int min, int max) {
        int count = Math.max(1, max - min + 1);
        int[] levels = new int[count];
        for (int i = 0; i < count; i++) {
            levels[i] = min + i;
        }
        return levels;
    }

    private static int layerRows(int slots) {
        return slots <= 0 ? 0 : (slots + 1) / 2;
    }

    private static List<ItemStack> allItems() {
        List<ItemStack> list = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR) {
                list.add(new ItemStack(item));
            }
        }
        return list;
    }
}
