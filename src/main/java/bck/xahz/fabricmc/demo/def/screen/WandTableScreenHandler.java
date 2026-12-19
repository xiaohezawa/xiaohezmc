package bck.xahz.fabricmc.demo.def.screen;

import net.minecraft.server.network.ServerPlayerEntity;

import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.block.entity.WandTableBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/**
 * 施法台界面：左边三格（法杖、生命宝石、魔法书）→ 右边一格产物。
 * 产物只是预览，真正扣材料发生在取出的那一刻；取出时播原版砂轮音效。
 */
public class WandTableScreenHandler extends ScreenHandler {
    private final Inventory inventory;
    private final WandTableBlockEntity table;
    private final boolean serverSide;

    public WandTableScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(ModBlocks.WAND_TABLE_SCREEN_HANDLER, syncId);
        this.inventory = inventory;
        this.table = inventory instanceof WandTableBlockEntity entity ? entity : null;
        this.serverSide = this.table != null && this.table.isServerSide();

        // 槽位坐标照抄原版锻造台界面：三个输入槽横排 8 / 26 / 44（y=48），成品槽 98（y=48）。
        this.addSlot(new Slot(inventory, WandTableBlockEntity.SLOT_WAND, 8, 48));
        this.addSlot(new Slot(inventory, WandTableBlockEntity.SLOT_GEM, 26, 48));
        this.addSlot(new Slot(inventory, WandTableBlockEntity.SLOT_BOOK, 44, 48));
        this.addSlot(new Slot(inventory, WandTableBlockEntity.SLOT_OUTPUT, 98, 48) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return false;
            }

            @Override
            public void onTakeItem(PlayerEntity player, ItemStack stack) {
                consume(player);
                super.onTakeItem(player, stack);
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
        updateOutput();
    }

    /** 客户端从方块位置找回方块实体；找不到就给个空容器，界面照常显示。 */
    public static WandTableScreenHandler fromBuf(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Object blockEntity = playerInventory.player.getWorld().getBlockEntity(pos);
        return new WandTableScreenHandler(syncId, playerInventory,
                blockEntity instanceof Inventory found ? found : new SimpleInventory(WandTableBlockEntity.SIZE));
    }

    private void consume(PlayerEntity player) {
        if (this.table == null || !this.serverSide || !this.table.canCombine()) {
            return;
        }
        this.table.consumeInputs();
        // 第一次在施法台把法术装进法杖，发「施法」进度。
        if (player instanceof ServerPlayerEntity serverPlayer) {
            ModAdvancements.grant(serverPlayer, "cast_spell", "code");
        }
        player.getWorld().playSound(null, this.table.getPos(),
                SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    private void updateOutput() {
        if (!this.serverSide || this.table == null) {
            return;
        }
        ItemStack result = this.table.craftResult();
        ItemStack current = this.inventory.getStack(WandTableBlockEntity.SLOT_OUTPUT);
        if (!ItemStack.areEqual(current, result)) {
            this.inventory.setStack(WandTableBlockEntity.SLOT_OUTPUT, result);
        }
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        super.onSlotClick(slotIndex, button, actionType, player);
        updateOutput();
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index == WandTableBlockEntity.SLOT_OUTPUT) {
            if (!this.insertItem(stack, 4, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickTransfer(stack, original);
        } else if (index < 4) {
            if (!this.insertItem(stack, 4, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.insertItem(stack, 0, 3, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }

    /** 关界面时把三个输入槽里没拿走的东西还回背包（放不下就掉在脚边）；产物槽只是预览，不参与。 */
    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (player.getWorld().isClient) {
            return;
        }
        int[] slots = {WandTableBlockEntity.SLOT_WAND, WandTableBlockEntity.SLOT_GEM, WandTableBlockEntity.SLOT_BOOK};
        for (int slot : slots) {
            ItemStack stack = this.inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack leftover = stack.copy();
            this.inventory.setStack(slot, ItemStack.EMPTY);
            if (!player.getInventory().insertStack(leftover)) {
                player.dropItem(leftover, false);
            }
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }
}
