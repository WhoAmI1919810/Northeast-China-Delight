package com.gunmu.northeast_china_delight.block;

import net.minecraft.world.item.ItemStack;
//? if <1.20.2 {
/*import net.minecraftforge.items.IItemHandler;
*///?} else {
import net.neoforged.neoforge.items.IItemHandler;
//?}

/**
 * 大缸的三态物品能力（原版漏斗 / 机械动力动力臂 / 溜槽 / 漏斗口共用）。
 *
 * <ul>
 *   <li>投料态（未发酵、未开工、未压缸石）：只进不出，收水桶/水盆、酸引水瓶、配方原料/调料与封口物（仅料齐可立刻开工时收封口物），
 *       容器返还物送入相邻非大缸库存或从缸口弹出；</li>
 *   <li>发酵态（已开工未完成）：双禁；</li>
 *   <li>产物态（已完成）：只出不进，优先取出封口物（压缸石 / 雪块 / 地毯 / 粗布毯），再逐个取出固体成品；
 *       取完固体后无残留成品液则复位回空缸，留有可接下游配方的成品液（如酸引水）则开放下游原料原地切入投料态。
 *       若流体管道在取出压缸石前已将纯液体产物抽空，空缸仍允许取出残留封口物以防卡死。</li>
 * </ul>
 */
public final class VatItemHandler implements IItemHandler {

    private final VatBlockEntity vat;

    public VatItemHandler(VatBlockEntity vat) {
        this.vat = vat;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot != 0) {
            return ItemStack.EMPTY;
        }
        return Vat.autoExtract(this.vat.getLevel(), this.vat.getBlockPos(), this.vat, true);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty()) {
            return stack;
        }
        if (!Vat.autoInsert(this.vat.getLevel(), this.vat.getBlockPos(), this.vat, stack, simulate)) {
            return stack;
        }
        return stack.getCount() <= 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != 0 || amount <= 0) {
            return ItemStack.EMPTY;
        }
        return Vat.autoExtract(this.vat.getLevel(), this.vat.getBlockPos(), this.vat, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && !stack.isEmpty()
                && Vat.autoInsert(this.vat.getLevel(), this.vat.getBlockPos(), this.vat, stack, true);
    }
}
