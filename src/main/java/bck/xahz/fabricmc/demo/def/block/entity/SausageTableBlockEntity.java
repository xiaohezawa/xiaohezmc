package bck.xahz.fabricmc.demo.def.block.entity;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.recipe.ModRecipes;
import bck.xahz.fabricmc.demo.def.screen.SausageTableScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/**
 * 香肠制作台的方块实体，继承原版 {@link AbstractFurnaceBlockEntity}。
 *
 * <p>燃料判定、燃烧计时、按配方匹配、成品槽堆叠判断这些全部沿用原版的「熔炉配方」逻辑，
 * 只把配方类型换成本模组的 {@code xiaohez:sausage_making}，并把 0 号原料槽限成 7 种生肉。
 */
public class SausageTableBlockEntity extends AbstractFurnaceBlockEntity implements ExtendedScreenHandlerFactory {
    /** 能放进香肠制作台的生肉。 */
    public static final Set<Item> RAW_MEATS = Set.of(
            Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON);

    public SausageTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SAUSAGE_TABLE_ENTITY, pos, state, ModRecipes.SAUSAGE_MAKING);
    }

    /** 生肉判定，界面里的槽也用这一份，保证服务端与客户端一致。 */
    public static boolean isRawMeat(ItemStack stack) {
        return RAW_MEATS.contains(stack.getItem());
    }

    @Override
    protected Text getContainerName() {
        return Text.translatable("container.xiaohez.sausage_table");
    }

    @Override
    protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
        return new SausageTableScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    /** 原版这里按配方匹配原料；覆写成只认生肉，铁矿石之类放进燃料槽以外的地方都不收。 */
    @Override
    public boolean isValid(int slot, ItemStack stack) {
        if (slot == INPUT_SLOT_INDEX) {
            return isRawMeat(stack);
        }
        return super.isValid(slot, stack);
    }

    /** 告诉客户端打开的是哪个方块实体（界面本身沿用原版熔炉布局）。 */
    @Override
    public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) {
        buf.writeBlockPos(this.pos);
    }
}
