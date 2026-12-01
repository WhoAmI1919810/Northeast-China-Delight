package com.gunmu.northeast_china_delight.block;

import com.gunmu.northeast_china_delight.advancement.ModAdvancements;
import com.gunmu.northeast_china_delight.crafting.VatRecipes;
import com.gunmu.northeast_china_delight.fluid.ModFluids;
import com.gunmu.northeast_china_delight.item.ModItems;
import com.gunmu.northeast_china_delight.ModTags;
import com.gunmu.northeast_china_delight.NortheastChinaDelight;
import com.gunmu.northeast_china_delight.util.DdIds;
import com.gunmu.northeast_china_delight.util.DdNbt;
//? if <1.20.2 {
/*import net.minecraft.advancements.Advancement;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
*///?} else {
import net.minecraft.advancements.AdvancementHolder;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
//? if <1.20.2 {
/*import net.minecraftforge.fluids.FluidStack;
*///?} else {
import net.neoforged.neoforge.fluids.FluidStack;
//?}
//? if <1.20.2 {
/*import net.minecraftforge.fluids.capability.IFluidHandler;
*///?} else {
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
//?}
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.phys.Vec3;

/**
 * 大缸里的东西：内容物（蔬菜/肉/盐/酱块）、压着的石头、蒙着的羊毛地毯、剩余酱量。内容物按放入顺序记录，所以「一层肉一层盐」这种层叠关系会被保留下来。大酱 / 酱油按 mB 记
 * 账（1 份 = 250 mB），这样既能用碗、瓶取，也能被流体管道抽走。
 */
public class VatBlockEntity extends BlockEntity implements IFluidHandler {

    private final VatItemHandler itemHandler = new VatItemHandler(this);

    //? if <1.20.2 {
    /*// 1.20.1（Forge）靠 ICapabilityProvider + LazyOptional 暴露流体与物品能力；
    // 1.20.2 起换成在 RegisterCapabilitiesEvent 里注册（见 NortheastChinaDelight）。
    private final LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(() -> this);
    private final LazyOptional<IItemHandler> itemHandlerCap = LazyOptional.of(() -> this.itemHandler);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return fluidHandler.cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandlerCap.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidHandler.invalidate();
        itemHandlerCap.invalidate();
    }
    *///?}

    public VatItemHandler itemHandler() {
        return this.itemHandler;
    }

    public static final int MAX_ENTRIES = 12;

    private final NonNullList<ItemStack> contents = NonNullList.withSize(MAX_ENTRIES, ItemStack.EMPTY);
    private ItemStack press = ItemStack.EMPTY;
    private ItemStack cover = ItemStack.EMPTY;
    private int pasteMb;
    private int soySauceMb;
    private int vinegarMb;
    private int whiteVinegarMb;
    private int fishSauceMb;
    private int shrimpPasteMb;
    private int kvassMb;
    /**
     * 缸里的输入流体（清水、酸引水或数据包自定义的任意非清水输入流体）。
     *
     * <p>物理上一口大缸同时只能装一种输入液体，统一用一个槽位记账以彻底杜绝混液；
     * 清水与酸引水同步映射到方块状态 {@link Vat#WATER_LEVEL}（一层 = 1000 mB，最多 3 层）以沿用原水面模型，
     * 其它自定义输入流体由渲染器直接按流体贴图画液面。</p>
     */
    @Nullable
    private Fluid inputFluid;
    private int inputMb;
    private VatRecipes.Kind kind = VatRecipes.Kind.NONE;
    @Nullable
    private String recipeId;
    /**
     * 缸里的成品液体。配方里写什么流体，这里就存什么流体，不再按液体种类各记一个字段。
     * 清水和酸引水不在这里：它们决定水位，单独记在 {@link #waterMb} 和 {@link #sourWaterMb}。
     */
    @Nullable
    private Fluid brewedFluid;
    private int brewedMb;

    public VatBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VAT.get(), pos, state);
    }

    public VatRecipes.Kind kind() {
        return this.kind;
    }

    @Nullable
    public String recipeId() {
        return this.recipeId;
    }

    /** 缸里成品液体的种类；还没酿出东西、或者成品是酸引水（记在水位上）时返回 null */
    @Nullable
    public Fluid brewedFluid() {
        return this.brewedFluid;
    }

    public int brewedMb() {
        return this.brewedMb;
    }

    public boolean isFermented() {
        return this.getBlockState().getValue(Vat.FERMENTED);
    }

    public boolean hasMissingUnfinishedRecipe() {
        return this.recipeId != null && !isFermented() && VatRecipes.recipeOf(this) == null;
    }

    /**
     * 缸里还有没取完的成品液体（不含酸引水）。
     *
     * <p>成品液体可能来自新字段 {@link #brewedFluid}/{@link #brewedMb}，也可能来自旧存档的
     * 分液体字段。所有"能不能接下一道工序"的判断都必须走这里，否则只看旧字段时会漏掉新酿好的
     * 酱油 / 醋，玩家就能在成品还没取完时继续投料或加水，把这一缸液体卡在取不出来的状态。
     */
    public boolean hasBottledProduct() {
        return this.brewedMb > 0 || this.pasteMb > 0 || this.soySauceMb > 0 || this.vinegarMb > 0
                || this.whiteVinegarMb > 0 || this.fishSauceMb > 0
                || this.shrimpPasteMb > 0 || this.kvassMb > 0;
    }

    public boolean isEmpty() {
        // 只用盐不算「有东西」：盐已经被吸收了，不该挡住加水或继续操作
        return this.kind == VatRecipes.Kind.NONE && !this.hasProductLiquid()
                && this.count(stack -> !stack.is(ModTags.FOODS_SALT)) == 0;
    }

    public int rawFishCount() {
        return count(VatRecipes::isRawFish);
    }

    public int shrimpCount() {
        return countOf(ModItems.SHRIMP.get());
    }

    public int soybeanCount() {
        return countOf(ModItems.SOYBEAN.get());
    }

    public int cornKernelCount() {
        return countOf(ModItems.CORN_SEEDS.get());
    }

    public int chiliSauceCount() {
        return countOf(ModItems.CHILI_SAUCE.get());
    }

    public int seasoningCount() {
        return countOf(ModItems.FISH_SAUCE.get()) + countOf(ModItems.SHRIMP_PASTE.get());
    }

    public int residueCount() {
        return countOf(ModItems.SOY_RESIDUE.get());
    }

    public int vinegarGrainCount() {
        return count(VatRecipes::isVinegarGrain);
    }

    public boolean hasProductLiquid() {
        return this.hasBottledProduct() || this.nonWaterInputMb() > 0;
    }

    /**
     * 缸里是否还有上一道已完成工序尚未取走的成品液体。
     * 管道输入与原地连锁切态都以它为准：为 true 时管道严格处于「成品态（只出不进）」，
     * 不受未发酵或已进入下一道备料态的输入流体干扰。
     */
    public boolean hasFinishedProductLiquid() {
        if (!this.isFermented()) {
            return false;
        }
        Fluid product = VatRecipes.productOf(this);
        return product != null && this.productMb(product) > 0;
    }

    /**
     * 盐是不是已经溶在水里。
     *
     * 泡菜 / 大酱 / 酱油都是「水里加盐」的流程，发酵完成后水被吸收（水位归零），
     * 但盐不该再变回物品，所以这里主要看流程类型；另外只要缸里当下还有液体
     * （例如腊肉缸里误加了水），盐也一律按溶解处理。
     */
    public boolean isSaltDissolved() {
        if (this.getBlockState().getValue(Vat.WATER_LEVEL) > 0 || this.inputMb > 0) {
            return true;
        }
        return this.kind == VatRecipes.Kind.PICKLE
                || this.kind == VatRecipes.Kind.PASTE
                || this.kind == VatRecipes.Kind.SOY_SAUCE;
    }

    public List<ItemStack> contents() {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack stack : this.contents) {
            if (stack.isEmpty()) {
                continue;
            }
            if (this.isSaltDissolved() && stack.is(ModTags.FOODS_SALT)) {
                continue;
            }
            list.add(stack);
        }
        return list;
    }

    public int count(Predicate<ItemStack> filter) {
        int n = 0;
        for (ItemStack stack : this.contents) {
            if (!stack.isEmpty() && filter.test(stack)) {
                n++;
            }
        }
        return n;
    }

    public List<ItemStack> contentSnapshot() {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack stack : this.contents) {
            if (!stack.isEmpty()) {
                list.add(stack.copyWithCount(1));
            }
        }
        return list;
    }

    public int countOf(Item item) {
        return count(stack -> stack.is(item));
    }

    public int vegetableCount() {
        return count(VatRecipes::isPickleIngredient);
    }

    public int meatCount() {
        return count(stack -> stack.is(ModTags.FOODS_RAW_PORK));
    }

    public boolean isPressed() {
        return !this.press.isEmpty();
    }

    public ItemStack press() {
        return this.press;
    }

    public boolean isCovered() {
        return !this.cover.isEmpty();
    }

    public boolean isClothCover() {
        return !this.cover.isEmpty() && Vat.isClothRug(this.cover);
    }

    public ItemStack cover() {
        return this.cover;
    }

    public int paste() {
        return this.pasteMb() / VatRecipes.SERVING_MB;
    }

    public int pasteMb() {
        return this.effectiveProductMb(ModFluids.soyPasteSource(), this.pasteMb);
    }

    public int soySauce() {
        return this.soySauceMb() / VatRecipes.SERVING_MB;
    }

    public int soySauceMb() {
        return this.effectiveProductMb(ModFluids.soySauceSource(), this.soySauceMb);
    }

    public int vinegar() {
        return this.vinegarMb() / VatRecipes.SERVING_MB;
    }

    public int vinegarMb() {
        return this.effectiveProductMb(ModFluids.vinegarSource(), this.vinegarMb);
    }

    public int sourWater() {
        return this.sourWaterMb() / VatRecipes.SERVING_MB;
    }

    public int sourWaterMb() {
        return this.inputMb(ModFluids.sourWaterSource());
    }

    public int whiteVinegar() {
        return this.whiteVinegarMb() / VatRecipes.SERVING_MB;
    }

    public int whiteVinegarMb() {
        return this.effectiveProductMb(ModFluids.whiteVinegarSource(), this.whiteVinegarMb);
    }

    public int fishSauce() {
        return this.fishSauceMb() / VatRecipes.SERVING_MB;
    }

    public int fishSauceMb() {
        return this.effectiveProductMb(ModFluids.fishSauceSource(), this.fishSauceMb);
    }

    public int shrimpPaste() {
        return this.shrimpPasteMb() / VatRecipes.SERVING_MB;
    }

    public int shrimpPasteMb() {
        return this.effectiveProductMb(ModFluids.shrimpPasteSource(), this.shrimpPasteMb);
    }

    public int kvass() {
        return this.kvassMb() / VatRecipes.SERVING_MB;
    }

    public int kvassMb() {
        return this.effectiveProductMb(ModFluids.kvassSource(), this.kvassMb);
    }

    public void setKind(VatRecipes.Kind kind) {
        this.kind = kind;
        this.recipeId = null;
        this.brewedFluid = null;
        this.brewedMb = 0;
        this.sync();
    }

    public void setRecipe(com.gunmu.northeast_china_delight.crafting.VatRecipe recipe) {
        this.kind = recipe.kind();
        this.recipeId = recipe.id();
        this.brewedFluid = recipe.productFluid();
        this.brewedMb = 0;
        this.sync();
    }

    /** 解除"正在做哪条配方"的绑定，但保留内容物和液体；进度失配时用它把缸退回可重新选配方的状态。 */
    public void clearRecipeBinding() {
        if (this.recipeId != null) {
            this.recipeId = null;
            this.sync();
        }
    }

    /**
     * 没做完就揭开封口：解除配方绑定，加工类型也退回「还没开工」。只解绑的话 kind 还会让旧配方优先，
     * 大酱补了小麦照样酿成大酱。配方匹配已直接读取 {@link #inputFluid} / {@link #inputMb}，不再硬编码切回 PICKLE。
     */
    public void releaseUnfinishedRecipe() {
        this.recipeId = null;
        this.kind = VatRecipes.Kind.NONE;
        if (this.brewedMb <= 0) {
            this.brewedFluid = null;
        }
        this.sync();
    }

    /**
     * 通用连锁切态：把上一道工序产出的成品液体转入输入流体槽，清空成品槽与旧配方绑定，
     * 使大缸从「成品态（只出）」切入下游配方的「备料态（只进）」。
     */
    public void beginChainedFollowUp(Fluid fluid, int mb) {
        this.brewedFluid = null;
        this.brewedMb = 0;
        this.pasteMb = 0;
        this.soySauceMb = 0;
        this.vinegarMb = 0;
        this.whiteVinegarMb = 0;
        this.fishSauceMb = 0;
        this.shrimpPasteMb = 0;
        this.kvassMb = 0;
        int clamped = Math.min(VatRecipes.CAPACITY_MB, Math.max(0, mb));
        this.inputFluid = clamped > 0 ? fluid : null;
        this.inputMb = clamped;
        this.kind = VatRecipes.Kind.NONE;
        this.recipeId = null;
        this.refreshLiquidLevel();
        this.sync();
    }

    /**
     * 液体被取走之后调用（容器、调料瓶、管道都走这里）：酱渣、泡菜这些固体还在就保持「做完了」，
     * 等玩家空手逐份取；固体和液体都没了就整缸复位，下一次投料直接开新的一缸。
     */
    public void resetIfDrained() {
        if (this.level != null && !this.level.isClientSide
                && this.contents().isEmpty() && !this.hasProductLiquid()) {
            Vat.reset(this.level, this.worldPosition, this.getBlockState(), this);
        }
    }

    public boolean addContent(ItemStack stack) {
        for (int i = 0; i < MAX_ENTRIES; i++) {
            if (this.contents.get(i).isEmpty()) {
                this.contents.set(i, stack.copyWithCount(1));
                this.sync();
                return true;
            }
        }
        return false;
    }

    public boolean removeOneMatching(Predicate<ItemStack> filter) {
        for (int i = 0; i < MAX_ENTRIES; i++) {
            ItemStack stack = this.contents.get(i);
            if (!stack.isEmpty() && filter.test(stack)) {
                this.contents.set(i, ItemStack.EMPTY);
                this.sync();
                return true;
            }
        }
        return false;
    }

    public boolean replaceOneMatching(Predicate<ItemStack> filter, ItemStack replacement) {
        for (int i = 0; i < MAX_ENTRIES; i++) {
            ItemStack stack = this.contents.get(i);
            if (!stack.isEmpty() && filter.test(stack)) {
                this.contents.set(i, replacement.copyWithCount(1));
                this.sync();
                return true;
            }
        }
        return false;
    }

    public void setPress(ItemStack stack) {
        this.press = stack.copyWithCount(1);
        this.sync();
    }

    public ItemStack takePress() {
        ItemStack stack = this.press;
        this.press = ItemStack.EMPTY;
        this.sync();
        return stack;
    }

    public void setCover(ItemStack stack) {
        this.cover = stack.copyWithCount(1);
        this.sync();
    }

    public ItemStack takeCover() {
        ItemStack stack = this.cover;
        this.cover = ItemStack.EMPTY;
        this.sync();
        return stack;
    }

    @Nullable
    public Fluid inputFluid() {
        return this.inputMb > 0 ? this.inputFluid : null;
    }

    public int inputMb() {
        return this.inputFluid != null && this.inputMb > 0 ? this.inputMb : 0;
    }

    public int inputMb(@Nullable Fluid fluid) {
        return fluid != null && this.inputFluid != null && this.inputMb > 0
                && this.inputFluid.isSame(fluid) ? this.inputMb : 0;
    }

    /** 非清水的输入流体（酸引水或数据包自定义的任意输入流体）；清水或空槽返回 null。 */
    @Nullable
    public Fluid nonWaterInputFluid() {
        return this.inputFluid != null && this.inputMb > 0 && !this.inputFluid.isSame(Fluids.WATER)
                ? this.inputFluid : null;
    }

    public int nonWaterInputMb() {
        return this.nonWaterInputFluid() != null ? this.inputMb : 0;
    }

    /** 清水与酸引水继续沿用方块状态里的 WATER_LEVEL 液面模型，其它自定义流体由 BER 直接绘制。 */
    public boolean usesWaterLevelModel() {
        return this.inputFluid != null && this.inputMb > 0
                && (this.inputFluid.isSame(Fluids.WATER)
                || this.inputFluid.isSame(ModFluids.sourWaterSource()));
    }

    public void setInputFluid(@Nullable Fluid fluid, int mb) {
        int amount = Math.max(0, mb);
        if (fluid == null || amount <= 0 || fluid.isSame(Fluids.EMPTY)) {
            this.inputFluid = null;
            this.inputMb = 0;
        } else {
            this.inputFluid = fluid;
            this.inputMb = amount;
        }
        this.refreshLiquidLevel();
        this.sync();
    }

    public void addInputFluid(Fluid fluid, int mb) {
        if (fluid == null || mb <= 0 || fluid.isSame(Fluids.EMPTY)) {
            return;
        }
        if (this.inputMb > 0 && this.inputFluid != null && !this.inputFluid.isSame(fluid)) {
            return;
        }
        this.inputFluid = fluid;
        this.inputMb += mb;
        this.refreshLiquidLevel();
        this.sync();
    }

    public boolean takeInputServing(Fluid fluid) {
        int have = this.inputMb(fluid);
        if (have < VatRecipes.SERVING_MB) {
            return false;
        }
        this.setInputFluid(fluid, have - VatRecipes.SERVING_MB);
        return true;
    }

    public void setSourWaterMb(int mb) {
        int amount = Math.max(0, mb);
        if (amount > 0) {
            this.setInputFluid(ModFluids.sourWaterSource(), amount);
        } else if (this.inputFluid != null && this.inputFluid.isSame(ModFluids.sourWaterSource())) {
            this.setInputFluid(null, 0);
        }
    }

    public void addSourWater(int mb) {
        this.addInputFluid(ModFluids.sourWaterSource(), mb);
    }

    public int waterMb() {
        return this.inputMb(Fluids.WATER);
    }

    public int waterLayers() {
        return this.waterMb() / VatRecipes.WATER_MB_PER_LEVEL;
    }

    public void setWaterMb(int mb) {
        int amount = Math.max(0, mb);
        if (amount > 0) {
            this.setInputFluid(Fluids.WATER, amount);
        } else if (this.inputFluid != null && this.inputFluid.isSame(Fluids.WATER)) {
            this.setInputFluid(null, 0);
        }
    }

    public void addWater(int mb) {
        this.addInputFluid(Fluids.WATER, mb);
    }

    /**
     * 往缸里加成品液体。酸引水仍记在输入槽以沿用 WATER_LEVEL 水面渲染与旧存档口径；
     * 其它成品液体写入 {@link #brewedFluid}/{@link #brewedMb}，并清掉残留冲突输入液，保证缸内始终只有一种流体。
     */
    public void addProduct(Fluid fluid, int mb) {
        if (mb <= 0 || fluid == null) {
            return;
        }
        if (fluid.isSame(ModFluids.sourWaterSource())) {
            if (this.inputFluid != null && !this.inputFluid.isSame(fluid)) {
                this.inputFluid = fluid;
                this.inputMb = mb;
            } else {
                this.inputFluid = fluid;
                this.inputMb += mb;
            }
            this.refreshLiquidLevel();
            this.sync();
            return;
        }
        if (this.brewedFluid != null && !this.brewedFluid.isSame(fluid)) {
            return;
        }
        if (this.inputMb > 0) {
            this.inputFluid = null;
            this.inputMb = 0;
            this.refreshLiquidLevel();
        }
        this.brewedFluid = fluid;
        this.brewedMb += mb;
        // 旧字段只用于读旧存档，运行时统一以 brewedFluid / brewedMb 为准，
        // 否则同一缸液体会被两套记账同时算到。
        this.clearLegacyProductMb(fluid);
        this.sync();
    }

    public int productMb(Fluid fluid) {
        if (fluid == null) {
            return 0;
        }
        if (fluid.isSame(Fluids.WATER)) {
            return this.waterMb();
        }
        if (fluid.isSame(ModFluids.sourWaterSource())) {
            return this.sourWaterMb();
        }
        return this.effectiveProductMb(fluid, this.legacyProductMb(fluid));
    }

    public void setProductMb(Fluid fluid, int mb) {
        if (fluid == null) {
            return;
        }
        int amount = Math.max(0, mb);
        if (fluid.isSame(Fluids.WATER)) {
            this.setWaterMb(amount);
            return;
        }
        if (fluid.isSame(ModFluids.sourWaterSource())) {
            this.setSourWaterMb(amount);
            return;
        }
        if (amount == 0) {
            if (this.brewedFluid != null && this.brewedFluid.isSame(fluid)) {
                this.brewedFluid = null;
                this.brewedMb = 0;
            }
            this.clearLegacyProductMb(fluid);
        } else {
            this.brewedFluid = fluid;
            this.brewedMb = amount;
            this.clearLegacyProductMb(fluid);
        }
        this.sync();
    }

    /** 旧存档把每种成品液体分开记账；这里按流体读取对应的旧字段。 */
    private int legacyProductMb(Fluid fluid) {
        if (fluid.isSame(ModFluids.soyPasteSource())) {
            return this.pasteMb;
        }
        if (fluid.isSame(ModFluids.soySauceSource())) {
            return this.soySauceMb;
        }
        if (fluid.isSame(ModFluids.vinegarSource())) {
            return this.vinegarMb;
        }
        if (fluid.isSame(ModFluids.whiteVinegarSource())) {
            return this.whiteVinegarMb;
        }
        if (fluid.isSame(ModFluids.fishSauceSource())) {
            return this.fishSauceMb;
        }
        if (fluid.isSame(ModFluids.shrimpPasteSource())) {
            return this.shrimpPasteMb;
        }
        if (fluid.isSame(ModFluids.kvassSource())) {
            return this.kvassMb;
        }
        return 0;
    }

    /** 读取成品量时兼容旧字段：新字段已经记了同一种液体，就以新字段为准。 */
    private int effectiveProductMb(Fluid fluid, int legacy) {
        int brewed = this.brewedFluid != null && this.brewedFluid.isSame(fluid) ? this.brewedMb : 0;
        return Math.max(legacy, brewed);
    }

    private void clearLegacyProductMb(Fluid fluid) {
        if (fluid.isSame(ModFluids.soyPasteSource())) {
            this.pasteMb = 0;
        } else if (fluid.isSame(ModFluids.soySauceSource())) {
            this.soySauceMb = 0;
        } else if (fluid.isSame(ModFluids.vinegarSource())) {
            this.vinegarMb = 0;
        } else if (fluid.isSame(ModFluids.whiteVinegarSource())) {
            this.whiteVinegarMb = 0;
        } else if (fluid.isSame(ModFluids.fishSauceSource())) {
            this.fishSauceMb = 0;
        } else if (fluid.isSame(ModFluids.shrimpPasteSource())) {
            this.shrimpPasteMb = 0;
        } else if (fluid.isSame(ModFluids.kvassSource())) {
            this.kvassMb = 0;
        }
    }

    /**
     * 用容器取走一整份（{@link VatRecipes#SERVING_MB} mB）成品液体；不足一整份时拒绝取走，
     * 防止残留极少流体被容器灌成满碗/满瓶导致无限刷液体。
     */
    public boolean takeOneServing(Fluid fluid) {
        int have = this.productMb(fluid);
        if (have < VatRecipes.SERVING_MB) {
            return false;
        }
        this.setProductMb(fluid, have - VatRecipes.SERVING_MB);
        return true;
    }

    public int drainProduct(int want) {
        Fluid fluid = VatRecipes.productOf(this);
        if (want <= 0 || fluid == null) {
            return 0;
        }
        int moved = Math.min(want, this.productMb(fluid));
        if (moved > 0) {
            this.setProductMb(fluid, this.productMb(fluid) - moved);
        }
        return moved;
    }

    /**
     * 把「清水 / 酸引水」折算成方块状态里的水位（一层 = 1000 mB，最多 3 层）。
     *
     * <p>水位只是显示值：缸体模型的水面和群系水色看它；其它自定义输入流体由 BER 直接画液面。
     * 配方判定一律走 {@link #waterLayers()}（只有清水）与 {@link #inputFluid()} / {@link #inputMb()}，不会混淆。</p>
     */
    private void refreshLiquidLevel() {
        if (this.level == null) {
            return;
        }
        BlockState state = this.getBlockState();
        int modelMb = this.usesWaterLevelModel() ? this.inputMb : 0;
        int level = Math.min(ModBlockStateProperties.VAT_MAX_WATER,
                (int) Math.ceil(modelMb / (double) VatRecipes.WATER_MB_PER_LEVEL));
        if (state.getValue(Vat.WATER_LEVEL) != level) {
            this.level.setBlock(this.worldPosition, state.setValue(Vat.WATER_LEVEL, level), Block.UPDATE_CLIENTS);
        }
    }

    public void finishBrewing() {
        for (int i = 0; i < MAX_ENTRIES; i++) {
            ItemStack stack = this.contents.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.SOY_PASTE_CHUNK.get())) {
                this.contents.set(i, new ItemStack(VatRecipes.residue()));
            } else if (stack.is(ModTags.FOODS_SALT) || stack.is(ModTags.CROPS_WHEAT)) {
                this.contents.set(i, ItemStack.EMPTY);
            }
        }
        this.sync();
    }

    public void clearContents() {
        // 逐个置空：既避免 clear() 留下 null 槽位，也保证客户端拿到的是一份干净的数据
        for (int i = 0; i < MAX_ENTRIES; i++) {
            this.contents.set(i, ItemStack.EMPTY);
        }
        this.kind = VatRecipes.Kind.NONE;
        this.recipeId = null;
        this.brewedFluid = null;
        this.brewedMb = 0;
        this.pasteMb = 0;
        this.soySauceMb = 0;
        this.vinegarMb = 0;
        this.whiteVinegarMb = 0;
        this.fishSauceMb = 0;
        this.shrimpPasteMb = 0;
        this.kvassMb = 0;
        this.inputFluid = null;
        this.inputMb = 0;
        this.sync();
    }

    public void sync() {
        this.setChanged();
        if (this.level instanceof net.minecraft.server.level.ServerLevel server) {
            server.getChunkSource().blockChanged(this.worldPosition);
            server.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
            // 成品液体的存量变了，旁边的红石比较器要重新读
            server.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
        }
    }

    /** 缸里现在能被抽走 / 装瓶的成品液体。没发酵完、盖着盖子、或者没有液体时返回 null */
    private Fluid productFluid() {
        if (!this.getBlockState().getValue(Vat.FERMENTED) || this.isCovered()) {
            return null;
        }
        Fluid product = VatRecipes.productOf(this);
        return product != null && this.productMb(product) > 0 ? product : null;
    }

    private int productAmount() {
        Fluid product = VatRecipes.productOf(this);
        return product == null ? 0 : this.productMb(product);
    }

    /**
     * 红石比较器读发酵进度：还没开始是 0，做完是 15，中间按进度线性涨。
     * 进度本身是 0 到 {@link Vat#MAX_PROGRESS}，这里折成比较器的 0 到 15。
     * 只要开始了就至少给 1，避免「正在发酵但信号还是 0」。
     */
    public int comparatorOutput() {
        int progress = this.getBlockState().getValue(Vat.PROGRESS);
        if (progress <= 0) {
            return 0;
        }
        if (progress >= Vat.MAX_PROGRESS) {
            return 15;
        }
        return net.minecraft.util.Mth.clamp(progress * 15 / Vat.MAX_PROGRESS, 1, 14);
    }

    /**
     * 三态管道门禁：返回在当前状态下允许往缸里灌入 {@code fluid} 的最高目标总量（mB）。
     *
     * <ul>
     *   <li>成品态（已完成且仍有未取走成品液）：严格只出不进，返回 0；</li>
     *   <li>锁闭态（压缸石锁住 / 正在发酵中 / 已删配方保护态）：双禁，返回 0；</li>
     *   <li>备料态（未发酵未开工未压石，或已完成且成品液已抽空待二次发酵）：按当前配方表推导允许上限。</li>
     * </ul>
     */
    private int maxFillMb(@Nullable Fluid fluid) {
        if (fluid == null || this.level == null || this.isPressed() || this.hasMissingUnfinishedRecipe()) {
            return 0;
        }
        BlockState state = this.getBlockState();
        if (!state.getValue(Vat.FERMENTED) && (this.recipeId != null || state.getValue(Vat.PROGRESS) > 0)) {
            return 0;
        }
        if (this.hasFinishedProductLiquid()) {
            return 0;
        }
        return com.gunmu.northeast_china_delight.crafting.VatBrewing.maxFluidInputMb(this, fluid);
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        Fluid fluid = productFluid();
        if (fluid != null) {
            return new FluidStack(fluid, productAmount());
        }
        // 已完成且盖着布的成品缸保持对管道隐藏，与旧行为一致
        if (this.hasFinishedProductLiquid()) {
            return FluidStack.EMPTY;
        }
        if (this.inputFluid != null && this.inputMb > 0) {
            return new FluidStack(this.inputFluid, this.inputMb);
        }
        return FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return VatRecipes.CAPACITY_MB;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return !stack.isEmpty() && this.maxFillMb(stack.getFluid()) > 0;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || resource.getAmount() <= 0 || this.level == null) {
            return 0;
        }
        Fluid fluid = resource.getFluid();
        int cap = this.maxFillMb(fluid);
        if (cap <= this.inputMb) {
            return 0;
        }
        int room = cap - this.inputMb;
        // 清水在 1000 mB 整层边界截断，单层配方凑齐 1000 mB 瞬间切入发酵锁闭态，避免多灌零头
        if (fluid.isSame(Fluids.WATER)) {
            int nextLayer = ((this.inputMb / VatRecipes.WATER_MB_PER_LEVEL) + 1) * VatRecipes.WATER_MB_PER_LEVEL;
            room = Math.min(room, Math.min(cap, nextLayer) - this.inputMb);
        }
        int accepted = Math.min(resource.getAmount(), room);
        if (accepted <= 0) {
            return 0;
        }
        if (action.execute()) {
            if (!this.level.isClientSide) {
                Vat.resetStalledProgress(this.level, this.worldPosition, this.getBlockState(), this);
                // 已完成但无成品液（例如纯固体产物或已抽空）转灌非清水自定义流体时，切回未发酵备料态，
                // 保证 productFluid() 严格为 null，不与上一道配方的产物类型产生歧义。
                if (this.isFermented() && !fluid.isSame(Fluids.WATER)) {
                    BlockState cur = this.getBlockState();
                    this.kind = VatRecipes.Kind.NONE;
                    this.recipeId = null;
                    this.level.setBlock(this.worldPosition,
                            cur.setValue(Vat.FERMENTED, false).setValue(Vat.PROGRESS, 0), 3);
                }
            }
            this.addInputFluid(fluid, accepted);
            if (!this.level.isClientSide && this.getBlockState().getBlock() instanceof Vat vatBlock) {
                Vat.refreshSalted(this.level, this.worldPosition, this);
                vatBlock.tryStart(this.level, this.worldPosition, this);
            }
        }
        return accepted;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        Fluid fluid = productFluid();
        //? if <1.20.2 {
        /*if (fluid == null || resource.isEmpty() || resource.getFluid() != fluid) {
        *///?} else {
        if (fluid == null || resource.isEmpty() || !resource.is(fluid)) {
        //?}
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        Fluid fluid = productFluid();
        int available = productAmount();
        if (fluid == null || maxDrain <= 0 || available <= 0) {
            return FluidStack.EMPTY;
        }
        int drained = Math.min(maxDrain, available);
        if (action.execute()) {
            this.setProductMb(fluid, this.productMb(fluid) - drained);
            this.sync();
            awardPumpSeasoning();
            // 抽空后和用容器取空一样：酱渣、泡菜还在就不能把缸退回「没做完」，否则空手取不出来
            this.resetIfDrained();
        }
        return new FluidStack(fluid, drained);
    }

    private void awardPumpSeasoning() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        //? if <1.20.2 {
        /*Advancement advancement = serverLevel.getServer().getAdvancements().getAdvancement(
                DdIds.of(NortheastChinaDelight.MODID, "pump_seasoning"));
        *///?} else {
        AdvancementHolder advancement = serverLevel.getServer().getAdvancements().get(
                DdIds.of(NortheastChinaDelight.MODID, "pump_seasoning"));
        //?}
        Vec3 center = Vec3.atCenterOf(this.worldPosition);
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(center) <= 32 * 32) {
                ModAdvancements.award(player, ModAdvancements.VAT_FLUID, "brew");
                if (advancement != null) {
                    player.getAdvancements().award(advancement, "pump");
                }
            }
        }
    }

    @Override
    //? if <1.20.5 {
    /*protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.saveVatData(tag, null);
    }*/
    //?} else {
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.saveVatData(tag, registries);
    }
    //?}

    /** 存档主体（两个版本共用）；1.20.1 没有注册表参数，传 null 即可 */
    private void saveVatData(CompoundTag tag, @Nullable HolderLookup.Provider registries) {
        DdNbt.saveAllItems(tag, this.contents, true, registries);
        // 注意：空的 ItemStack 不能存档，必须判空
        if (!this.press.isEmpty()) {
            tag.put("press", DdNbt.saveItem(this.press, registries));
        }
        if (!this.cover.isEmpty()) {
            tag.put("cover", DdNbt.saveItem(this.cover, registries));
        }
        tag.putInt("paste_mb", this.pasteMb);
        tag.putInt("soy_sauce_mb", this.soySauceMb);
        tag.putInt("vinegar_mb", this.vinegarMb);
        tag.putInt("sour_water_mb", this.sourWaterMb());
        tag.putInt("white_vinegar_mb", this.whiteVinegarMb);
        tag.putInt("fish_sauce_mb", this.fishSauceMb);
        tag.putInt("shrimp_paste_mb", this.shrimpPasteMb);
        tag.putInt("kvass_mb", this.kvassMb);
        tag.putInt("water_mb", this.waterMb());
        if (this.inputFluid != null && this.inputMb > 0
                && !this.inputFluid.isSame(Fluids.WATER)
                && !this.inputFluid.isSame(ModFluids.sourWaterSource())) {
            tag.putString("input_fluid", BuiltInRegistries.FLUID.getKey(this.inputFluid).toString());
            tag.putInt("input_mb", this.inputMb);
        }
        tag.putString("kind", this.kind.name());
        if (this.recipeId != null) {
            tag.putString("recipe_id", this.recipeId);
        }
        if (this.brewedFluid != null) {
            tag.putString("brewed_fluid", BuiltInRegistries.FLUID.getKey(this.brewedFluid).toString());
            tag.putInt("brewed_mb", this.brewedMb);
        }
    }

    @Override
    //? if <1.20.5 {
    /*public void load(CompoundTag tag) {
        super.load(tag);
        this.loadVatData(tag, null);
    }*/
    //?} else {
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.loadVatData(tag, registries);
    }
    //?}

    /** 读档主体（两个版本共用） */
    private void loadVatData(CompoundTag tag, @Nullable HolderLookup.Provider registries) {
        boolean clientSide = this.level != null && this.level.isClientSide;
        int prevTint = clientSide ? this.clientTintSignature() : 0;
        // 关键：loadAllItems 只会覆盖 NBT 里存在的槽位，不会清空原有数据。
        // 不先清空的话，被取走的物品会残留在客户端那份数据里，表现为「取出了但模型不消失」。
        for (int i = 0; i < MAX_ENTRIES; i++) {
            this.contents.set(i, ItemStack.EMPTY);
        }
        DdNbt.loadAllItems(tag, this.contents, registries);
        // 必须先判空：空的 CompoundTag 会被当成一次「解析失败的物品」并刷一条错误日志
        this.press = tag.contains("press")
                ? DdNbt.parseItem(tag.getCompound("press"), registries)
                : ItemStack.EMPTY;
        this.cover = tag.contains("cover")
                ? DdNbt.parseItem(tag.getCompound("cover"), registries)
                : ItemStack.EMPTY;
        // 旧存档里可能记着已经删掉的加工类型（比如早已废弃的「水面团」DOUGH）：
        // 认不出来就当成空缸，绝不因为一条老数据把存档读崩
        this.kind = parseKind(tag.getString("kind"));
        this.recipeId = tag.contains("recipe_id") ? tag.getString("recipe_id") : null;
        this.brewedFluid = null;
        this.brewedMb = 0;
        if (tag.contains("brewed_fluid")) {
            // 新存档：成品液体直接记流体 id 和 mB
            BuiltInRegistries.FLUID.getOptional(DdIds.parse(tag.getString("brewed_fluid")))
                    .ifPresent(fluid -> this.brewedFluid = fluid);
            this.brewedMb = Math.max(0, tag.getInt("brewed_mb"));
        } else if (tag.contains("brewed_product")) {
            // 旧存档：记的是枚举名（"SOY_SAUCE" 这种），翻译成流体。
            // 酸引水不进成品槽，它的量在 sour_water_mb 里
            try {
                this.brewedFluid = com.gunmu.northeast_china_delight.crafting.VatRecipe.Fluid
                        .valueOf(tag.getString("brewed_product")).resolve();
            } catch (IllegalArgumentException ignored) {
                this.brewedFluid = null;
            }
        }

        // 旧存档里存的是份数（paste / soy_sauce），换算成 mB；
        // 更旧的存档没有 soy_sauce 字段：已经在酿酱油的缸按满缸 10 瓶补上，避免卡住取不出来。
        if (tag.contains("paste_mb")) {
            this.pasteMb = tag.getInt("paste_mb");
        } else {
            this.pasteMb = Math.max(0, tag.getInt("paste")) * VatRecipes.SERVING_MB;
        }
        if (tag.contains("soy_sauce_mb")) {
            this.soySauceMb = tag.getInt("soy_sauce_mb");
        } else {
            int legacy = tag.contains("soy_sauce")
                    ? tag.getInt("soy_sauce")
                    : (this.kind == VatRecipes.Kind.SOY_SAUCE ? VatRecipes.SOY_SAUCE_SERVINGS : 0);
            this.soySauceMb = Math.max(0, legacy) * VatRecipes.SERVING_MB;
        }
        this.vinegarMb = Math.max(0, tag.getInt("vinegar_mb"));
        this.whiteVinegarMb = Math.max(0, tag.getInt("white_vinegar_mb"));
        this.fishSauceMb = Math.max(0, tag.getInt("fish_sauce_mb"));
        this.shrimpPasteMb = Math.max(0, tag.getInt("shrimp_paste_mb"));
        this.kvassMb = Math.max(0, tag.getInt("kvass_mb"));
        this.inputFluid = null;
        this.inputMb = 0;
        if (tag.contains("input_fluid")) {
            int loadedInputMb = Math.max(0, tag.getInt("input_mb"));
            if (loadedInputMb > 0) {
                BuiltInRegistries.FLUID.getOptional(DdIds.parse(tag.getString("input_fluid")))
                        .ifPresent(fluid -> {
                            if (!fluid.isSame(Fluids.EMPTY)) {
                                this.inputFluid = fluid;
                                this.inputMb = loadedInputMb;
                            }
                        });
            }
        }
        int loadedSour = Math.max(0, tag.getInt("sour_water_mb"));
        int loadedWater;
        if (tag.contains("water_mb")) {
            loadedWater = Math.max(0, tag.getInt("water_mb"));
        } else if (this.level != null && this.inputFluid == null) {
            // 旧存档没有 water_mb：那时水位字段既代表清水也代表酸引水。
            // 缸里有酸引水就说明那层水已经转化过（清水记 0），否则按水位补成清水。
            int level = this.getBlockState().getValue(Vat.WATER_LEVEL);
            loadedWater = loadedSour > 0 ? 0 : level * VatRecipes.WATER_MB_PER_LEVEL;
        } else {
            loadedWater = 0;
        }
        if (this.inputFluid == null) {
            if (loadedSour > 0) {
                this.inputFluid = ModFluids.sourWaterSource();
                this.inputMb = loadedSour;
            } else if (loadedWater > 0) {
                this.inputFluid = Fluids.WATER;
                this.inputMb = loadedWater;
            }
        }
        // 兼容一种历史状态：酿好的大酱被加了小麦，kind 变成了酱油、份数却还记在大酱里，
        // 结果这缸酱看起来是空的。这里把它救成同等份数的酱油。
        boolean serverSide = !(this.level != null && this.level.isClientSide);
        if (serverSide && this.kind == VatRecipes.Kind.SOY_SAUCE && this.soySauceMb <= 0 && this.pasteMb > 0) {
            this.soySauceMb = this.pasteMb;
            this.pasteMb = 0;
        }
        // 兼容旧存档：本次更新前酿好的大缸里还是酱块，这里补一次「酱块变酱渣」
        if (serverSide && this.level != null
                && this.getBlockState().getValue(Vat.FERMENTED)
                && (this.kind == VatRecipes.Kind.PASTE || this.kind == VatRecipes.Kind.SOY_SAUCE)
                && this.countOf(ModItems.SOY_PASTE_CHUNK.get()) > 0) {
            this.finishBrewing();
        }
        this.migrateLegacyProductAccounting();
        if (clientSide && prevTint != this.clientTintSignature()) {
            BlockState state = this.level.getBlockState(this.worldPosition);
            this.level.sendBlockUpdated(this.worldPosition, state, state,
                    Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
    }

    /**
     * 决定方块液面着色的客户端状态签名（酸引水有无 + 缸内物品列表）。
     * 客户端收到方块实体同步包后若该签名变化，主动触发区块重绘，避免 BlockUpdate 先于 BlockEntityData 到达导致液面误染清水色。
     */
    private int clientTintSignature() {
        int hash = this.sourWaterMb() > 0 ? 1 : 0;
        for (int i = 0; i < MAX_ENTRIES; i++) {
            ItemStack stack = this.contents.get(i);
            hash = 31 * hash + (stack.isEmpty() ? 0 : Item.getId(stack.getItem()));
        }
        return hash;
    }

    /**
     * 把旧存档里按液体种类分开的字段并到统一成品槽。
     *
     * <p>旧版本只在 {@code brewed_product} 里记了液体种类，份数却还在 {@code soy_sauce_mb} 这类
     * 字段里；迁移时如果不把份数带过来，缸会显示"有成品"但任何容器都取不出，正好是最难自救的卡死状态。
     */
    private void migrateLegacyProductAccounting() {
        if (this.brewedMb <= 0) {
            Fluid fluid = this.brewedFluid;
            int amount = fluid == null ? 0 : this.legacyProductMb(fluid);
            if (amount <= 0) {
                fluid = this.firstLegacyProductFluid();
                amount = fluid == null ? 0 : this.legacyProductMb(fluid);
            }
            if (fluid != null && amount > 0) {
                this.brewedFluid = fluid;
                this.brewedMb = amount;
            } else {
                this.brewedFluid = null;
                this.brewedMb = 0;
            }
        }
        // 运行时只保留一套记账，避免存档里新旧字段各有一份而被重复计算。
        this.pasteMb = 0;
        this.soySauceMb = 0;
        this.vinegarMb = 0;
        this.whiteVinegarMb = 0;
        this.fishSauceMb = 0;
        this.shrimpPasteMb = 0;
        this.kvassMb = 0;
    }

    @Nullable
    private Fluid firstLegacyProductFluid() {
        if (this.pasteMb > 0) {
            return ModFluids.soyPasteSource();
        }
        if (this.soySauceMb > 0) {
            return ModFluids.soySauceSource();
        }
        if (this.vinegarMb > 0) {
            return ModFluids.vinegarSource();
        }
        if (this.whiteVinegarMb > 0) {
            return ModFluids.whiteVinegarSource();
        }
        if (this.fishSauceMb > 0) {
            return ModFluids.fishSauceSource();
        }
        if (this.shrimpPasteMb > 0) {
            return ModFluids.shrimpPasteSource();
        }
        if (this.kvassMb > 0) {
            return ModFluids.kvassSource();
        }
        return null;
    }

    @Override
    //? if <1.20.5 {
    /*public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }*/
    //?} else {
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }
    //?}

    /** 把存档里的加工类型名字转回枚举，认不出来（旧版本删掉的类型）就当空缸 */
    private static VatRecipes.Kind parseKind(String name) {
        for (VatRecipes.Kind kind : VatRecipes.Kind.values()) {
            if (kind.name().equals(name)) {
                return kind;
            }
        }
        return VatRecipes.Kind.NONE;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
