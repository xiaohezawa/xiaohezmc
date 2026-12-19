package bck.xahz.fabricmc.demo.def.screen;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.item.WandItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;

/**
 * 验证台界面：正中间一格（只收施法杖），下面按原版排布放玩家背包。
 *
 * <p>槽位坐标是写死的常量，客户端画背景时也用同一组，所以自己画的素色面板和槽永远对得上。</p>
 */
public class CheckerScreenHandler extends ScreenHandler {
    /** 中间那一格在界面里的左上角（面板内坐标）。 */
    public static final int WAND_X = 79;
    public static final int WAND_Y = 40;

    private final Inventory inventory;
    private final BlockPos pos;

    public CheckerScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, BlockPos pos) {
        super(ModBlocks.CHECKER_SCREEN_HANDLER, syncId);
        this.inventory = inventory;
        this.pos = pos;
        this.addSlot(new Slot(inventory, 0, WAND_X, WAND_Y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.getItem() instanceof WandItem;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public static CheckerScreenHandler fromBuf(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Object blockEntity = playerInventory.player.getWorld().getBlockEntity(pos);
        return new CheckerScreenHandler(syncId, playerInventory,
                blockEntity instanceof Inventory found ? found : new SimpleInventory(1), pos);
    }

    /** 中间槽里的那根法杖（可能为空栈）。 */
    public ItemStack wandStack() {
        return this.inventory.getStack(0);
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!this.insertItem(stack, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.insertItem(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }

    /** 关界面时把还留在格子里的法杖还回背包（放不下就掉在脚边），跟工作台一个待遇。 */
    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (player.getWorld().isClient) {
            return;
        }
        ItemStack stack = this.inventory.getStack(0);
        if (stack.isEmpty()) {
            return;
        }
        ItemStack leftover = stack.copy();
        this.inventory.setStack(0, ItemStack.EMPTY);
        if (!player.getInventory().insertStack(leftover)) {
            player.dropItem(leftover, false);
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }
}
