package bck.xahz.fabricmc.demo.def.block.entity;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.item.MagicBookItem;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import bck.xahz.fabricmc.demo.def.item.WandItem;
import bck.xahz.fabricmc.demo.def.screen.WandTableScreenHandler;
import bck.xahz.fabricmc.demo.def.wand.Spell;
import bck.xahz.fabricmc.demo.def.wand.WandSpells;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;

/**
 * 施法台的方块实体：0 号放法杖、1 号放生命宝石、2 号放魔法书，3 号是产物预览。
 * 取出产物时才真正消耗材料（见 WandTableScreenHandler）。
 */
public class WandTableBlockEntity extends BlockEntity implements Inventory, ExtendedScreenHandlerFactory {
    public static final int SLOT_WAND = 0;
    public static final int SLOT_GEM = 1;
    public static final int SLOT_BOOK = 2;
    public static final int SLOT_OUTPUT = 3;
    public static final int SIZE = 4;

    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);

    public WandTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.WAND_TABLE_ENTITY, pos, state);
    }

    /** 材料齐全、而且这根法杖还没这个法术、还有空槽位。 */
    public boolean canCombine() {
        ItemStack wand = this.items.get(SLOT_WAND);
        if (!(wand.getItem() instanceof WandItem)) {
            return false;
        }
        if (!this.items.get(SLOT_GEM).isOf(ModItems.LIFE_GEM)) {
            return false;
        }
        Spell spell = MagicBookItem.spellOf(this.items.get(SLOT_BOOK));
        if (spell == null || WandSpells.knows(wand, spell)) {
            return false;
        }
        return WandSpells.read(wand).size() < WandSpells.SLOT_COUNT;
    }

    /** 产物：一根解锁了新法术的法杖（材料会在取出时扣掉）。 */
    public ItemStack craftResult() {
        if (!this.canCombine()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = this.items.get(SLOT_WAND).copy();
        WandSpells.learn(result, MagicBookItem.spellOf(this.items.get(SLOT_BOOK)));
        return result;
    }

    public void consumeInputs() {
        this.items.get(SLOT_WAND).decrement(1);
        this.items.get(SLOT_GEM).decrement(1);
        this.items.get(SLOT_BOOK).decrement(1);
        this.markDirty();
    }

    /** 只有服务端算产物，客户端靠槽位同步。 */
    public boolean isServerSide() {
        return this.world != null && !this.world.isClient;
    }

    @Override
    public int size() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getStack(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack removed = Inventories.splitStack(this.items, slot, amount);
        if (!removed.isEmpty()) {
            this.markDirty();
        }
        return removed;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(this.items, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxCountPerStack()) {
            stack.setCount(this.getMaxCountPerStack());
        }
        this.markDirty();
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_WAND -> stack.getItem() instanceof WandItem;
            case SLOT_GEM -> stack.isOf(ModItems.LIFE_GEM);
            case SLOT_BOOK -> MagicBookItem.spellOf(stack) != null;
            default -> false;
        };
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        if (this.world == null || this.world.getBlockEntity(this.pos) != this) {
            return false;
        }
        return player.squaredDistanceTo(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clear() {
        this.items.clear();
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("container.xiaohez.wand_table");
    }

    @Override
    public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) {
        buf.writeBlockPos(this.pos);
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new WandTableScreenHandler(syncId, playerInventory, this);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        Inventories.readNbt(nbt, this.items);
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        Inventories.writeNbt(nbt, this.items);
    }
}
