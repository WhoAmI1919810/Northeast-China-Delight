package com.gunmu.northeast_china_delight.block;

import com.gunmu.northeast_china_delight.advancement.ModAdvancements;
import com.gunmu.northeast_china_delight.crafting.VatBrewing;
import com.gunmu.northeast_china_delight.crafting.VatRecipe;
import com.gunmu.northeast_china_delight.crafting.VatRecipes;
import com.gunmu.northeast_china_delight.item.ModItems;
import com.gunmu.northeast_china_delight.item.SeasoningBottleItem;
import com.gunmu.northeast_china_delight.NortheastChinaDelight;
import com.gunmu.northeast_china_delight.util.DdIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if >=1.20.5 {
import net.minecraft.world.ItemInteractionResult;
//?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if <1.20.2 {
/*import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
*///?} else {
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
//?}
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 大缸。内容物、压缸石和蒙缸地毯存放在 {@link VatBlockEntity} 中，并按实际物品渲染在缸内。
 * 本类只处理交互流程，配方规则见 {@link VatRecipes}。
 */
public class Vat extends Block implements EntityBlock {

    public static final IntegerProperty WATER_LEVEL = ModBlockStateProperties.WATER_LEVEL;
    public static final BooleanProperty FERMENTED = ModBlockStateProperties.VAT_FERMENTED;
    public static final BooleanProperty SALTED = ModBlockStateProperties.VAT_SALTED;
    public static final IntegerProperty PROGRESS = ModBlockStateProperties.VAT_PROGRESS;
    public static final int MAX_PROGRESS = ModBlockStateProperties.VAT_MAX_PROGRESS;

    public static final TagKey<Block> PRESS_STONES = TagKey.create(Registries.BLOCK,
            DdIds.of(NortheastChinaDelight.MODID, "vat_press_stones"));

    public Vat(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(WATER_LEVEL, 0)
                .setValue(FERMENTED, false)
                .setValue(SALTED, false)
                .setValue(PROGRESS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATER_LEVEL, FERMENTED, SALTED, PROGRESS);
    }

    /** 比较器输出发酵进度：没开始 0，做完 15，中间按进度涨 */
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof VatBlockEntity vat ? vat.comparatorOutput() : 0;
    }

    /** 和堆肥桶空缸一致：底厚 2 像素，四壁厚 2 像素，缸口挖到顶。 */
    private static final VoxelShape OPEN_SHAPE = Shapes.join(
            Shapes.block(),
            Block.box(2.0, 2.0, 2.0, 14.0, 16.0, 14.0),
            BooleanOp.ONLY_FIRST);

    private static boolean productionStarted(BlockState state) {
        return state.getValue(FERMENTED) || state.getValue(PROGRESS) > 0;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return productionStarted(state) ? Shapes.block() : OPEN_SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return this.defaultBlockState();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new VatBlockEntity(pos, state);
    }

    @Nullable
    private static VatBlockEntity vatAt(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof VatBlockEntity vat ? vat : null;
    }

    /** 手里拿的是不是可以压缸的石头类方块（必须是完整方块：台阶/墙/栅栏这种不算）。封口判定在 VatBrewing，这里是 public */
    public static boolean isPressStone(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock().defaultBlockState().is(PRESS_STONES)
                && blockItem.getBlock().defaultBlockState().isSolid();
    }

    public static boolean isClothRug(ItemStack stack) {
        return stack.is(BuiltInRegistries.ITEM.get(
                DdIds.of("farmersdelight", "canvas_rug")));
    }

    /**
     * 能不能把瓶装酸引水倒进这个缸。
     *
     * <p>未发酵时直接走数据驱动的 {@link VatBrewing#maxFluidInputMb}（不写死 kind）；
     * 已完成泡菜缸仍保留手工倒瓶补满的便利，但不允许混液或超过 {@link VatRecipes#CAPACITY_MB}。</p>
     */
    private static int manualSourWaterRoom(VatBlockEntity vat, BlockState state) {
        if (vat.hasMissingUnfinishedRecipe() || vat.hasBottledProduct()) {
            return 0;
        }
        net.minecraft.world.level.material.Fluid sourWater =
                com.gunmu.northeast_china_delight.fluid.ModFluids.sourWaterSource();
        if (vat.inputMb() > 0 && vat.inputFluid() != null && !vat.inputFluid().isSame(sourWater)) {
            return 0;
        }
        int have = vat.sourWaterMb();
        if (have >= VatRecipes.CAPACITY_MB) {
            return 0;
        }
        if (vat.isFermented()) {
            return have > 0 ? Math.min(VatRecipes.SERVING_MB, VatRecipes.CAPACITY_MB - have) : 0;
        }
        if (vat.recipeId() != null || state.getValue(PROGRESS) > 0) {
            return 0;
        }
        int cap = VatBrewing.maxFluidInputMb(vat, sourWater);
        return cap > have ? Math.min(VatRecipes.SERVING_MB, cap - have) : 0;
    }

    public static boolean hasEnoughSalt(VatBlockEntity vat) {
        VatRecipe recipe = VatBrewing.current(vat);
        if (recipe == null) {
            return false;
        }
        VatRecipe.Counts counts = VatBrewing.counts(vat, null);
        ItemStack salt = new ItemStack(ModItems.SALT.get());
        for (int i = 0; i < recipe.slots().size(); i++) {
            if (!recipe.accepts(i, salt)) {
                continue;
            }
            int need = recipe.boundsOf(i, counts).min();
            return need > 0 && counts.count(recipe.slots().get(i).matcher()) >= need;
        }
        return false;
    }

    static void refreshSalted(Level level, BlockPos pos, VatBlockEntity vat) {
        BlockState state = level.getBlockState(pos);
        boolean salted = hasEnoughSalt(vat);
        if (state.getValue(SALTED) != salted) {
            level.setBlock(pos, state.setValue(SALTED, salted), 3);
        }
    }

    /**
     * 条件齐了就开始计时。
     *
     * <p>"条件齐了"这句话现在完全由 {@link VatBrewing#ready} 按配方表判断：
     * 材料配齐、液体对得上、封口物也对。这里只负责把缸标成这条配方、然后排一次 tick。
     * 创造大缸子类会覆盖这个方法，把「排 tick」换成「当场完成」。</p>
     *
     * @return 这一缸现在是不是在做（刚开工、本来就在做，或者创造大缸当场做完）
     */
    protected boolean tryStart(Level level, BlockPos pos, VatBlockEntity vat) {
        BlockState state = level.getBlockState(pos);
        boolean fermented = state.getValue(FERMENTED);
        if (!fermented && state.getValue(PROGRESS) > 0) {
            if (VatBrewing.ready(vat) != null) {
                return true;
            }
            // 配方被数据包删掉时保留绑定和进度，交给空手右键的「返还原料」流程处理。
            if (vat.hasMissingUnfinishedRecipe()) {
                return false;
            }
            // 进度已经跑起来、配方却因数据包改动或误操作不再匹配：把进度退回 0，
            // 否则 tryStart 永远因为 progress > 0 提前返回，这一缸就再也没有开工机会。
            level.setBlock(pos, state.setValue(PROGRESS, 0), 3);
            vat.clearRecipeBinding();
            state = level.getBlockState(pos);
        }
        VatRecipe recipe = VatBrewing.ready(vat);
        if (recipe == null) {
            return false;
        }
        if (fermented) {
            promoteChainedFluidIfNeeded(vat, recipe);
            level.setBlock(pos, state.setValue(FERMENTED, false).setValue(PROGRESS, 0), 3);
        }
        vat.setRecipe(recipe);
        level.scheduleTick(pos, level.getBlockState(pos).getBlock(), VatBrewing.stepTicks(recipe, vat));
        return true;
    }

    /** 若已完成缸的成品流体正好是下游配方的输入流体，将其转入输入槽以供下一道工序消耗。 */
    static void promoteChainedFluidIfNeeded(VatBlockEntity vat, VatRecipe recipe) {
        if (!vat.hasFinishedProductLiquid()) {
            return;
        }
        net.minecraft.world.level.material.Fluid chained = VatRecipes.productOf(vat);
        int chainedMb = chained == null ? 0 : vat.productMb(chained);
        if (chained != null && chainedMb > 0 && recipe.liquid().acceptsInputFluid(chained)) {
            vat.beginChainedFollowUp(chained, chainedMb);
        }
    }

    /**
     * 压水井往缸里注一层水，规则同水桶右键；只在服务端调用，声音由压水井播放。
     */
    public boolean pumpWater(BlockState state, Level level, BlockPos pos) {
        VatBlockEntity vat = vatAt(level, pos);
        if (vat == null || level.isClientSide) {
            return false;
        }
        resetStalledProgress(level, pos, state, vat);
        int add = manualWaterAddMb(vat);
        if (vat.isPressed() || add <= 0) {
            return false;
        }
        vat.addWater(add);
        refreshSalted(level, pos, vat);
        tryStart(level, pos, vat);
        return true;
    }

    private static int manualWaterCapMb(VatBlockEntity vat) {
        if (vat.hasMissingUnfinishedRecipe() || vat.nonWaterInputMb() > 0) {
            return 0;
        }
        if (!vat.isFermented() && (vat.recipeId() != null
                || vat.getBlockState().getValue(PROGRESS) > 0)) {
            // 已经开始计时的配方可能只要 0~1 层水（冻梨、豆芽等）。这时再倒水会超过
            // water_max，ready() 返回 null，而 tick 又不会继续排程 —— 正是最典型的卡死路径。
            VatRecipe recipe = VatRecipes.recipeOf(vat);
            return recipe == null ? 0 : recipe.liquid().waterMax() * VatRecipes.WATER_MB_PER_LEVEL;
        }
        if (vat.isFermented()) {
            return VatBrewing.maxFluidInputMb(vat, net.minecraft.world.level.material.Fluids.WATER);
        }
        return VatRecipes.CAPACITY_MB;
    }

    private static int manualWaterAddMb(VatBlockEntity vat) {
        int cap = manualWaterCapMb(vat);
        int have = vat.waterMb();
        if (have >= cap) {
            return 0;
        }
        return Math.min(VatRecipes.WATER_MB_PER_LEVEL, cap - have);
    }

    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.addItem(stack)) {
            player.drop(stack, false);
        }
    }

    public static void reset(Level level, BlockPos pos, BlockState state, VatBlockEntity vat) {
        vat.clearContents();
        level.setBlock(pos, state
                .setValue(WATER_LEVEL, 0)
                .setValue(FERMENTED, false)
                .setValue(SALTED, false)
                .setValue(PROGRESS, 0), 3);
    }

    @Override
    //? if <1.20.5 {
    /*public @NotNull InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult itemResult = vatUseItem(stack, state, level, pos, player, hand, hit);
        if (itemResult != InteractionResult.PASS || hand != InteractionHand.MAIN_HAND) {
            return itemResult;
        }
        // 1.21.1 里这是两个方法：useItemOn 答「交给默认交互」时才轮到「空手右键」这一套
        return vatUseWithdrawn(state, level, pos, player, hit);
    }*/
    //?} else {
    protected @NotNull ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = vatUseItem(stack, state, level, pos, player, hand, hit);
        return result == InteractionResult.PASS
                ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    //?}

    /** 拿着东西右键大缸（两个版本共用的实现，由上面的壳子翻译返回值） */
    private @NotNull InteractionResult vatUseItem(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
        VatBlockEntity vat = vatAt(level, pos);
        if (vat == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            resetStalledProgress(level, pos, state, vat);
            state = level.getBlockState(pos);
        }

        if (player.isSecondaryUseActive() && (vat.isPressed() || vat.isCovered())) {
            return takeSeal(level, pos, state, vat, player);
        }

        // 压着石头时是「锁住」状态：不能往里放任何东西，必须先取出石头。
        // 例外：手里拿玻璃瓶 / 调料瓶时，右键是往外取液体，不算"往缸里加东西"，
        // 不该被压缸石挡住 —— 泡菜腌好后石头还压在缸上，酸引水就是要能这样装走的。
        if (vat.isPressed() && !isBottleTake(stack)) {
            if (!level.isClientSide && !stack.isEmpty()) {
                hint(player, "message.northeast_china_delight.vat.locked_by_press");
            }
            return InteractionResult.PASS;
        }

        if (stack.isEmpty() && vat.hasMissingUnfinishedRecipe()) {
            return returnRemovedRecipe(level, pos, state, vat, player);
        }

        // 水桶和水盆都注一层水（最多补齐到允许上限，避免管道灌了半层后倒桶溢出），并返还空容器。
        boolean waterBasin = stack.is(ModItems.WATER_BASIN.get());
        int waterAdd = (stack.is(Items.WATER_BUCKET) || waterBasin) ? manualWaterAddMb(vat) : 0;
        if (waterAdd > 0) {
            if (!level.isClientSide) {
                vat.addWater(waterAdd);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    ItemStack empty = new ItemStack(waterBasin ? ModItems.LARGE_BASIN.get() : Items.BUCKET);
                    if (!player.addItem(empty)) {
                        player.drop(empty, false);
                    }
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                refreshSalted(level, pos, vat);
                // 水也是配方的一部分：先放料、后倒水（或者先盖好盖布再倒水）时，
                // 这一下同样要让条件齐了的配方开工，否则缸会一直停在"材料没配齐"
                tryStart(level, pos, vat);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 客户端不做预测改动，所有判定与修改都在服务端执行。
        if (level.isClientSide) {
            if (keepLeftovers(vat, stack)) {
                return InteractionResult.sidedSuccess(true);
            }
            return InteractionResult.PASS;
        }

        if (stack.isEmpty()) {
            return InteractionResult.PASS;
        }

        int sourWaterAdd = stack.is(ModItems.SOUR_WATER.get()) ? manualSourWaterRoom(vat, state) : 0;
        if (sourWaterAdd > 0) {
            vat.addSourWater(sourWaterAdd);
            consume(player, stack);
            give(player, new ItemStack(Items.GLASS_BOTTLE));
            playFill(level, pos);
            tryStart(level, pos, vat);
            syncTo(player, vat);
            return InteractionResult.sidedSuccess(false);
        }

        if (SeasoningBottleItem.isBottle(stack) && vat.isFermented()) {
            if (SeasoningBottleItem.isFull(stack)) {
                hint(player, "message.northeast_china_delight.vat.bottle_full");
                return InteractionResult.sidedSuccess(false);
            }
            if (VatRecipes.bottleFor(vat) != stack.getItem()) {
                hint(player, "message.northeast_china_delight.vat.bottle_mismatch");
                return InteractionResult.sidedSuccess(false);
            }
            int moved = vat.drainProduct(SeasoningBottleItem.usedMb(stack));
            if (moved <= 0) {
                hint(player, "message.northeast_china_delight.vat.bottle_empty");
                return InteractionResult.sidedSuccess(false);
            }
            SeasoningBottleItem.refill(stack, moved);
            if (player instanceof ServerPlayer serverPlayer) {
                ModAdvancements.award(serverPlayer, ModAdvancements.VAT_FLUID, "brew");
            }
            playFill(level, pos);
            vat.resetIfDrained();
            return InteractionResult.sidedSuccess(false);
        }

        boolean fermentedFluid = vat.isFermented() && vat.hasProductLiquid();
        ItemStack filled = VatBrewing.fillContainer(vat, stack);
        if (filled != null) {
            boolean bowl = stack.is(Items.BOWL);
            consume(player, stack);
            give(player, filled);
            if (fermentedFluid && player instanceof ServerPlayer serverPlayer) {
                ModAdvancements.award(serverPlayer, ModAdvancements.VAT_FLUID, "brew");
            }
            level.playSound(null, pos, bowl
                    ? SoundEvents.HONEY_BLOCK_SLIDE : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            // 取完最后一份就复位，下一次投料不用先空点一下
            vat.resetIfDrained();
            return InteractionResult.sidedSuccess(false);
        }

        VatRecipe forInsert = VatBrewing.forInsert(vat, stack);
        if (forInsert != null && insert(level, pos, vat, player, stack, forInsert, hand)) {
            return InteractionResult.sidedSuccess(false);
        }

        if (seal(level, pos, vat, player, stack)) {
            return InteractionResult.sidedSuccess(false);
        }
        if (keepLeftovers(vat, stack)) {
            return InteractionResult.sidedSuccess(false);
        }
        return InteractionResult.PASS;
    }

    /** 已完成的缸里还有下一道工序可能要用的东西时，拿错物品不能顺势把它们取出。 */
    private static boolean keepLeftovers(VatBlockEntity vat, ItemStack stack) {
        return !stack.isEmpty() && vat.isFermented()
                && (!vat.contents().isEmpty() || vat.hasProductLiquid());
    }

    private boolean insert(Level level, BlockPos pos, VatBlockEntity vat, Player player,
                                  ItemStack stack, VatRecipe recipe, InteractionHand hand) {
        int slot = recipe.findSlotFor(stack, VatBrewing.counts(vat, null));
        if (slot < 0) {
            return false;
        }
        // 投料阶段不认领 kind：此时材料未必配齐（先放盐的缸会暂时像鱼露）。
        // kind 只由 tryStart→ready 在材料+封口真正凑齐时设置，避免中途误认后翻不回来。
        VatRecipe.Slot recipeSlot = recipe.slots().get(slot);
        if (recipeSlot.perDose() && SeasoningBottleItem.isBottle(stack) && !SeasoningBottleItem.hasPortion(stack)) {
            // 不足完整一份的瓶装调料不能按一份入缸，避免把瓶底余量吞掉
            return false;
        }
        // 通用原地连锁切态：已完成缸里装着上一道成品液 F，且玩家投入了以 F 为 input_fluid 的下游配方原料。
        // 立刻把 F 转入输入槽并清除 FERMENTED，管道随即从「成品态（只出）」切入「备料态（只进）」。
        if (vat.hasFinishedProductLiquid()) {
            net.minecraft.world.level.material.Fluid chained = VatRecipes.productOf(vat);
            int chainedMb = chained == null ? 0 : vat.productMb(chained);
            if (chained != null && chainedMb > 0 && recipe.liquid().acceptsInputFluid(chained)) {
                vat.beginChainedFollowUp(chained, chainedMb);
                BlockState current = level.getBlockState(pos);
                level.setBlock(pos, current.setValue(FERMENTED, false).setValue(PROGRESS, 0), 3);
            }
        }
        vat.addContent(stack);
        if (recipeSlot.perDose() && SeasoningBottleItem.isBottle(stack)) {
            // 带余量的瓶装调料（鱼露、虾酱）：缸里只记一份剂量，
            // 瓶子扣一份之后直接放回玩家手里（不走 give，避免跳到别的格子）；
            // 正好用空就变成空玻璃瓶
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, SeasoningBottleItem.use(stack, SeasoningBottleItem.DOSE_MB));
            }
            consume(player, stack);
        } else {
            Item refund = recipeSlot.refund();
            if (refund != null && !player.getAbilities().instabuild) {
                give(player, new ItemStack(refund));
            }
            consume(player, stack);
        }
        playFill(level, pos);
        refreshSalted(level, pos, vat);
        tryStart(level, pos, vat);
        return true;
    }

    private boolean seal(Level level, BlockPos pos, VatBlockEntity vat, Player player, ItemStack stack) {
        if (vat.isEmpty()) {
            return false;
        }
        VatRecipe recipe = VatBrewing.sealRecipe(vat, stack);
        if (recipe == null) {
            return false;
        }
        boolean press = recipe.seal() == VatRecipe.Seal.PRESS;
        if (press ? vat.isPressed() : vat.isCovered()) {
            return false;
        }
        if (press) {
            vat.setPress(stack);
        } else {
            vat.setCover(stack);
        }
        consume(player, stack);
        playFill(level, pos);
        // 创造大缸当场做完后 ready() 已经是 null，所以看 tryStart 的结果，不再看 ready()
        if (!tryStart(level, pos, vat)) {
            hint(player, VatBrewing.onlyNeedsSnowyBiome(vat)
                    ? "message.northeast_china_delight.vat.needs_snowy_biome"
                    : "message.northeast_china_delight.vat.materials_not_ready");
        }
        return true;
    }

    private static @NotNull InteractionResult takeSeal(Level level, BlockPos pos, BlockState state,
                                                      VatBlockEntity vat, Player player) {
        if (vat.isPressed()) {
            if (!level.isClientSide) {
                give(player, vat.takePress());
                interrupt(level, pos, state, vat);
                level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (vat.isCovered()) {
            if (!level.isClientSide) {
                give(player, vat.takeCover());
                interrupt(level, pos, state, vat);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    /**
     * 没做完就揭开封口：进度清零，并放开配方绑定。揭盖多半是要补料或改做别的，
     * 还锁在原配方上的话，大酱补不进小麦、咸鱼加不成鱼露。配方被数据包删掉时保留绑定，空手右键才能退回原料。
     */
    private static void interrupt(Level level, BlockPos pos, BlockState state, VatBlockEntity vat) {
        if (state.getValue(FERMENTED)) {
            return;
        }
        level.setBlock(pos, state.setValue(PROGRESS, 0), 3);
        if (!vat.hasMissingUnfinishedRecipe()) {
            vat.releaseUnfinishedRecipe();
        }
    }

    private static void showProgress(Player player, Level level, BlockPos pos, BlockState state, VatBlockEntity vat) {
        if (state.getValue(FERMENTED)) {
            return;
        }
        VatRecipe recipe = VatRecipes.recipeOf(vat);
        if (recipe == null && vat.recipeId() == null) {
            recipe = VatBrewing.current(vat);
        }
        if (recipe == null || vat.kind() == VatRecipes.Kind.NONE) {
            return;
        }
        int progress = state.getValue(PROGRESS);
        int total = Vat.MAX_PROGRESS;
        int percent = Math.min(100, progress * 100 / total);
        int stepTicks = VatBrewing.stepTicks(recipe, vat);
        int remainTicks = (total - progress) * stepTicks;
        long seconds = remainTicks / 20L;
        if (seconds >= 60) {
            player.displayClientMessage(Component.translatable(
                    recipe.hintKey(),
                    recipe.verb(), percent, seconds / 60, seconds % 60), true);
        } else {
            player.displayClientMessage(Component.translatable(
                    recipe.hintSecondsKey(),
                    recipe.verb(), percent, seconds), true);
        }
    }

    /** 空手右键：取回石头/地毯、取出成品、逐个取泡菜 */
    //? if >=1.20.5 {
    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                        Player player, BlockHitResult hit) {
        return vatUseWithdrawn(state, level, pos, player, hit);
    }
    //?}

    /** 空手右键：取回石头/地毯、取出成品、逐个取泡菜（两个版本共用） */
    private @NotNull InteractionResult vatUseWithdrawn(BlockState state, Level level, BlockPos pos,
                                                       Player player, BlockHitResult hit) {
        VatBlockEntity vat = vatAt(level, pos);
        // 取空后复位的缸可能还压着石头 / 盖着布，空缸也得让玩家把封口物拿回去
        if (vat == null || (vat.isEmpty() && !vat.isPressed() && !vat.isCovered())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            resetStalledProgress(level, pos, state, vat);
            state = level.getBlockState(pos);
        }

        if (player.isSecondaryUseActive() && (vat.isPressed() || vat.isCovered())) {
            if (!level.isClientSide) {
                if (vat.isPressed()) {
                    give(player, vat.takePress());
                    level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    give(player, vat.takeCover());
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                }
                interrupt(level, pos, state, vat);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (vat.hasMissingUnfinishedRecipe()) {
            return returnRemovedRecipe(level, pos, state, vat, player);
        }

        // 还没开工就盖上的布/石头，普通空手右键即可取回；
        // 已经开工的缸仍然只显示进度，避免误触把计时清零（要中断请 Shift 右键）。
        if (!state.getValue(FERMENTED) && state.getValue(PROGRESS) == 0 && vat.recipeId() == null
                && (vat.isPressed() || vat.isCovered())) {
            return takeSeal(level, pos, state, vat, player);
        }

        if (!state.getValue(FERMENTED)) {
            if (!level.isClientSide) {
                showProgress(player, level, pos, state, vat);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (vat.isPressed() || vat.isCovered()) {
            if (!level.isClientSide) {
                if (vat.isPressed()) {
                    give(player, vat.takePress());
                    level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    give(player, vat.takeCover());
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!level.isClientSide) {
            List<ItemStack> refunds = new ArrayList<>();
            ItemStack taken = VatBrewing.takeOne(vat, refunds);
            for (ItemStack refund : refunds) {
                give(player, refund);
            }
            if (!taken.isEmpty()) {
                give(player, taken);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.4F);
            } else if (vat.hasProductLiquid()) {
                showContainerHint(player, vat);
            }
            if (vat.contents().isEmpty() && !vat.hasProductLiquid()) {
                reset(level, pos, state, vat);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static InteractionResult returnRemovedRecipe(Level level, BlockPos pos, BlockState state,
                                                         VatBlockEntity vat, Player player) {
        if (!level.isClientSide) {
            give(player, vat.takePress());
            give(player, vat.takeCover());
            for (ItemStack content : vat.contentSnapshot()) {
                give(player, content);
            }
            reset(level, pos, state, vat);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        VatBlockEntity vat = vatAt(level, pos);
        if (vat == null || vat.kind() == VatRecipes.Kind.NONE || state.getValue(FERMENTED)) {
            return;
        }

        VatRecipe recipe = VatBrewing.ready(vat);
        if (recipe == null) {
            // 没有合法配方时不能停在 PROGRESS > 0 或旧绑定上：那会让 tryStart 永远提前返回。
            // 但"配方被删掉"要保留原状态（resetStalledProgress 不动它），玩家空手右键才能把所有原料拿回来。
            if (vat.hasMissingUnfinishedRecipe()) {
                return;
            }
            resetStalledProgress(level, pos, state, vat);
            // 解绑后要是另一条配方已经齐了，接着开工，不用等玩家再点一下
            tryStart(level, pos, vat);
            return;
        }

        int progress = state.getValue(PROGRESS) + 1;
        if (progress >= MAX_PROGRESS) {
            VatBrewing.complete(level, pos, vat, recipe);
        } else {
            // UPDATE_CLIENTS 只同步客户端，比较器要的邻居更新得单独加
            level.setBlock(pos, state.setValue(PROGRESS, progress),
                    Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
            level.scheduleTick(pos, this, VatBrewing.stepTicks(recipe, vat));
        }
    }

    @Override
    //? if <1.20.2 {
    /*public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    *///?} else {
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    //?}
        VatBlockEntity vat = vatAt(level, pos);
        if (!level.isClientSide && vat != null) {
            // 封口物直接还给玩家；缸里的东西在 onRemove 里掉落，爆炸、指令拆掉时也一样
            give(player, vat.takePress());
            give(player, vat.takeCover());
        }
        //? if <1.20.2 {
        /*super.playerWillDestroy(level, pos, state, player);
        *///?} else {
        return super.playerWillDestroy(level, pos, state, player);
        //?}
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            VatBlockEntity vat = vatAt(level, pos);
            if (vat != null) {
                for (ItemStack content : vat.contents()) {
                    if (!isAbsorbedSeasoning(vat, content)) {
                        popResource(level, pos, content.copy());
                    }
                }
                // 玩家拆缸时封口物已经在 playerWillDestroy 里还回去了，这里只剩别的拆法
                if (vat.isPressed()) {
                    popResource(level, pos, vat.press().copy());
                }
                if (vat.isCovered()) {
                    popResource(level, pos, vat.cover().copy());
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /**
     * 这份内容物是不是"投进去就已经溶进缸里"的调料：盐在任何配方里都是调料；
     * 这缸所走配方里 ABSORB / CONSUME 的调料格（辣椒酱、鱼露、虾酱、小麦、谷物…）也已经被大缸吸收，不该在破坏时掉出来。
     * 生鱼、虾、面包、酱渣这些主料没做完前还是原样，拆缸照常掉出。还没绑定配方的缸按它眼下最像的那条配方（{@link VatBrewing#current}）算。
     */
    private static boolean isAbsorbedSeasoning(VatBlockEntity vat, ItemStack stack) {
        if (VatRecipes.isSalt(stack)) {
            return true;
        }
        VatRecipe recipe = vat.recipeId() != null ? VatRecipes.recipeOf(vat) : VatBrewing.current(vat);
        if (recipe == null) {
            return false;
        }
        for (VatRecipe.Slot slot : recipe.slots()) {
            if (slot.layer() == VatRecipe.Layer.SEASONING
                    && slot.fate() != VatRecipe.Fate.KEEP && slot.fate() != VatRecipe.Fate.CONVERT
                    && slot.matcher().test(stack)) {
                return true;
            }
        }
        return false;
    }

    private static void consume(Player player, ItemStack stack) {
        consume(player, stack, true);
    }

    private static void consume(Player player, ItemStack stack, boolean shrink) {
        if (shrink && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    private static void playFill(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** 在右键交互返回前抢先同步方块实体数据包，避免 handleUseItemOn 先发 BlockUpdate 导致客户端液面按旧数据闪染清水色。 */
    private static void syncTo(Player player, VatBlockEntity vat) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            var packet = vat.getUpdatePacket();
            if (packet != null) {
                serverPlayer.connection.send(packet);
            }
        }
    }

    private static void hint(Player player, String translationKey) {
        player.displayClientMessage(Component.translatable(translationKey), true);
    }

    private static void showContainerHint(Player player, VatBlockEntity vat) {
        VatRecipes.Serving serving = VatRecipes.servingOf(vat);
        if (serving != null) {
            player.displayClientMessage(Component.translatable(
                    "message.northeast_china_delight.vat.take_with_container",
                    new ItemStack(serving.container()).getHoverName()), true);
        }
    }

    /**
     * 没做完的缸已经计了进度、或者绑着配方，却没有任何配方能匹配时，退回未开工状态并解除旧绑定，
     * 保证玩家还能补料、重新封口开工。只绑定没计进度的情况（封口后第一次 tick 前就被打断、旧版本管道抽空留下的缸）也算。
     */
    static void resetStalledProgress(Level level, BlockPos pos, BlockState state, VatBlockEntity vat) {
        if (state.getValue(FERMENTED) || (state.getValue(PROGRESS) == 0 && vat.recipeId() == null)
                || vat.hasMissingUnfinishedRecipe() || VatBrewing.ready(vat) != null) {
            return;
        }
        if (state.getValue(PROGRESS) > 0) {
            level.setBlock(pos, state.setValue(PROGRESS, 0),
                    Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
        }
        vat.clearRecipeBinding();
    }

    /**
     * 手里拿着空玻璃瓶右键大缸 = 往外装液体，不算往缸里加东西 ——
     * 即使缸上压着石头（泡菜腌好之后石头还留在缸上）也照样生效，酸引水就是这么装走的。
     *
     * <p>注意这里故意不收"用过的调料瓶 / 酸引水瓶"：那种瓶子点上去走的是"往缸里倒"，
     * 压着石头时应该继续被挡住。
     */
    private static boolean isBottleTake(ItemStack stack) {
        return stack.is(Items.GLASS_BOTTLE);
    }

    private static boolean isProcessing(BlockState state, VatBlockEntity vat) {
        return !state.getValue(FERMENTED) && (vat.recipeId() != null || state.getValue(PROGRESS) > 0);
    }

    private static boolean isEmptyWithLeftoverSeal(BlockState state, VatBlockEntity vat) {
        return !state.getValue(FERMENTED)
                && state.getValue(PROGRESS) == 0
                && vat.recipeId() == null
                && (vat.isPressed() || vat.isCovered())
                && vat.contentSnapshot().isEmpty()
                && !vat.hasProductLiquid()
                && vat.inputMb() <= 0;
    }

    private static boolean isStalledProgress(BlockState state, VatBlockEntity vat) {
        return !state.getValue(FERMENTED)
                && (state.getValue(PROGRESS) > 0 || vat.recipeId() != null)
                && !vat.hasMissingUnfinishedRecipe()
                && VatBrewing.ready(vat) == null;
    }

    /**
     * 自动化投料（原版漏斗 / 机械动力动力臂 / 溜槽 / 漏斗口）。
     *
     * <ul>
     *   <li>投料态：接收水桶/水盆、酸引水瓶、配方原料/调料与封口物（仅当所有非封口条件已齐、放上即可立刻开工时才收封口物）；</li>
     *   <li>发酵态：禁止投料；</li>
     *   <li>产物态：封口物或固体成品尚未取空时禁止投料；均已取空且残留可接下游配方的成品液（如酸引水）时，
     *       开放下游原料或对应补液瓶并原地切入投料态。</li>
     * </ul>
     */
    public static boolean autoInsert(@Nullable Level level, BlockPos pos, VatBlockEntity vat,
                                     ItemStack stack, boolean simulate) {
        if (level == null || level.isClientSide || stack.isEmpty()
                || vat.hasMissingUnfinishedRecipe() || vat.isPressed()) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof Vat vatBlock)) {
            return false;
        }
        if (simulate) {
            if (isProcessing(state, vat) && !isStalledProgress(state, vat)) {
                return false;
            }
        } else {
            resetStalledProgress(level, pos, state, vat);
            state = level.getBlockState(pos);
            if (isProcessing(state, vat)) {
                return false;
            }
        }
        if (isEmptyWithLeftoverSeal(state, vat)) {
            return false;
        }

        boolean fermented = state.getValue(FERMENTED);
        if (fermented) {
            if (vat.isCovered() || !vat.contents().isEmpty()
                    || !VatBrewing.peekTakeOne(vat).isEmpty()
                    || !VatBrewing.hasChainedFluidFollowUp(vat)) {
                return false;
            }
        }

        // 1. 水桶 / 水盆（仅投料态、不混液，并受配方感知的清水上限约束）
        boolean waterBasin = stack.is(ModItems.WATER_BASIN.get());
        if (!fermented && (stack.is(Items.WATER_BUCKET) || waterBasin)) {
            if (vat.nonWaterInputMb() > 0) {
                return false;
            }
            int cap = VatBrewing.maxFluidInputMb(vat, net.minecraft.world.level.material.Fluids.WATER);
            int have = vat.waterMb();
            int add = cap > have ? Math.min(VatRecipes.WATER_MB_PER_LEVEL, cap - have) : 0;
            if (add <= 0) {
                return false;
            }
            if (!simulate) {
                vat.addWater(add);
                outputRefund(level, pos, new ItemStack(waterBasin ? ModItems.LARGE_BASIN.get() : Items.BUCKET));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                refreshSalted(level, pos, vat);
                vatBlock.tryStart(level, pos, vat);
            }
            return true;
        }

        // 2. 瓶装酸引水（投料态按配方上限补液；产物态残留酸引水且已取完固体时原地切入投料态继续补满）
        if (stack.is(ModItems.SOUR_WATER.get())) {
            net.minecraft.world.level.material.Fluid sourWater =
                    com.gunmu.northeast_china_delight.fluid.ModFluids.sourWaterSource();
            int have = vat.sourWaterMb();
            int cap;
            if (fermented) {
                cap = VatBrewing.maxChainedFluidTargetMb(vat, sourWater);
            } else {
                if (vat.inputMb() > 0 && vat.inputFluid() != null && !vat.inputFluid().isSame(sourWater)) {
                    return false;
                }
                cap = VatBrewing.maxFluidInputMb(vat, sourWater);
            }
            int add = cap > have ? Math.min(VatRecipes.SERVING_MB, cap - have) : 0;
            if (add <= 0) {
                return false;
            }
            if (!simulate) {
                if (fermented) {
                    vat.beginChainedFollowUp(sourWater, have);
                    level.setBlock(pos, state.setValue(FERMENTED, false).setValue(PROGRESS, 0), 3);
                }
                vat.addSourWater(add);
                outputRefund(level, pos, new ItemStack(Items.GLASS_BOTTLE));
                playFill(level, pos);
                vatBlock.tryStart(level, pos, vat);
            }
            return true;
        }

        // 3. 配方固体原料 / 调料（支持辣椒酱返还空碗、瓶装鱼露/虾酱按份扣减并返还剩余瓶或空瓶）
        VatRecipe forInsert = VatBrewing.forAutoInsert(vat, stack);
        if (forInsert != null) {
            int slot = forInsert.findSlotFor(stack, VatBrewing.counts(vat, null));
            if (slot >= 0) {
                VatRecipe.Slot recipeSlot = forInsert.slots().get(slot);
                if (recipeSlot.perDose() && SeasoningBottleItem.isBottle(stack)
                        && !SeasoningBottleItem.hasPortion(stack)) {
                    return false;
                }
                if (!simulate) {
                    if (vat.hasFinishedProductLiquid()) {
                        net.minecraft.world.level.material.Fluid chained = VatRecipes.productOf(vat);
                        int chainedMb = chained == null ? 0 : vat.productMb(chained);
                        if (chained != null && chainedMb > 0 && forInsert.liquid().acceptsInputFluid(chained)) {
                            vat.beginChainedFollowUp(chained, chainedMb);
                            BlockState current = level.getBlockState(pos);
                            level.setBlock(pos, current.setValue(FERMENTED, false).setValue(PROGRESS, 0), 3);
                        }
                    }
                    vat.addContent(stack);
                    if (recipeSlot.perDose() && SeasoningBottleItem.isBottle(stack)) {
                        outputRefund(level, pos, SeasoningBottleItem.consumePortion(stack));
                    } else if (recipeSlot.refund() != null) {
                        outputRefund(level, pos, new ItemStack(recipeSlot.refund()));
                    }
                    playFill(level, pos);
                    refreshSalted(level, pos, vat);
                    vatBlock.tryStart(level, pos, vat);
                }
                return true;
            }
        }

        // 4. 封口物（压缸石 / 雪块 / 羊毛地毯 / 粗布毯）：仅当所有非封口条件均已齐备、放上即开工时才接收
        if (!vat.isPressed() && !vat.isCovered()) {
            VatRecipe sealRecipe = VatBrewing.autoSealRecipe(vat, stack);
            if (sealRecipe != null) {
                if (!simulate) {
                    if (vat.hasFinishedProductLiquid()) {
                        promoteChainedFluidIfNeeded(vat, sealRecipe);
                        BlockState current = level.getBlockState(pos);
                        level.setBlock(pos, current.setValue(FERMENTED, false).setValue(PROGRESS, 0), 3);
                    }
                    if (sealRecipe.seal() == VatRecipe.Seal.PRESS) {
                        vat.setPress(stack);
                    } else {
                        vat.setCover(stack);
                    }
                    playFill(level, pos);
                    vatBlock.tryStart(level, pos, vat);
                }
                return true;
            }
        }

        return false;
    }

    /**
     * 自动化取物（原版漏斗 / 机械动力动力臂 / 溜槽 / 漏斗口）。
     *
     * <p>仅在产物态或纯液体抽空后仅剩封口物的空缸允许提取；投料态与发酵态一律返回空堆。
     * 提取优先级：先压缸石/雪块，再地毯/粗布毯，最后逐个取出固体成品；全取空且无残留成品液时自动复位。</p>
     */
    public static ItemStack autoExtract(@Nullable Level level, BlockPos pos, VatBlockEntity vat, boolean simulate) {
        if (level == null || level.isClientSide || vat.hasMissingUnfinishedRecipe()) {
            return ItemStack.EMPTY;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof Vat)) {
            return ItemStack.EMPTY;
        }
        boolean fermented = state.getValue(FERMENTED);
        boolean leftoverSeal = !fermented && isEmptyWithLeftoverSeal(state, vat);
        if (!fermented && !leftoverSeal) {
            return ItemStack.EMPTY;
        }

        if (vat.isPressed()) {
            if (simulate) {
                return vat.press().copyWithCount(1);
            }
            ItemStack stone = vat.takePress();
            level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (fermented && !vat.isCovered() && vat.contents().isEmpty() && !vat.hasProductLiquid()) {
                reset(level, pos, state, vat);
            }
            return stone;
        }

        if (vat.isCovered()) {
            if (simulate) {
                return vat.cover().copyWithCount(1);
            }
            ItemStack cover = vat.takeCover();
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (fermented && vat.contents().isEmpty() && !vat.hasProductLiquid()) {
                reset(level, pos, state, vat);
            }
            return cover;
        }

        if (!fermented) {
            return ItemStack.EMPTY;
        }

        if (simulate) {
            return VatBrewing.peekTakeOne(vat);
        }

        List<ItemStack> refunds = new ArrayList<>();
        ItemStack taken = VatBrewing.takeOne(vat, refunds);
        for (ItemStack refund : refunds) {
            outputRefund(level, pos, refund);
        }
        if (!taken.isEmpty()) {
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        if (vat.contents().isEmpty() && !vat.hasProductLiquid()) {
            reset(level, pos, state, vat);
        }
        return taken;
    }

    private static final Direction[] REFUND_SIDES = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.DOWN
    };

    /**
     * 自动化投料/取物返还的容器（空桶、空盆、空碗、剩余调料瓶、空玻璃瓶）：
     * 优先送入相邻非大缸库存（北、东、南、西、下；跳过上方与指向本缸的侧面漏斗以防回流堵塞），
     * 送不进再从缸口上方弹出。
     */
    private static void outputRefund(Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty() || level.isClientSide) {
            return;
        }
        ItemStack left = stack.copy();
        for (Direction side : REFUND_SIDES) {
            BlockPos target = pos.relative(side);
            BlockState targetState = level.getBlockState(target);
            if (targetState.getBlock() instanceof Vat) {
                continue;
            }
            if (targetState.getBlock() instanceof HopperBlock
                    && targetState.getValue(HopperBlock.FACING) == side.getOpposite()) {
                continue;
            }
            IItemHandler handler = itemHandlerAt(level, target, side.getOpposite());
            if (handler == null) {
                continue;
            }
            for (int slot = 0; slot < handler.getSlots() && !left.isEmpty(); slot++) {
                left = handler.insertItem(slot, left, false);
            }
            if (left.isEmpty()) {
                return;
            }
        }
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, left);
        item.setDeltaMovement(0.0D, 0.15D, 0.0D);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    @Nullable
    private static IItemHandler itemHandlerAt(Level level, BlockPos pos, Direction side) {
        //? if <1.20.2 {
        /*BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity == null ? null
                : blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
        *///?} else {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        //?}
    }
}
