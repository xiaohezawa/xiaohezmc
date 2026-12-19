package bck.xahz.fabricmc.demo.def.screen;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.block.entity.SausageTableBlockEntity;
import bck.xahz.fabricmc.demo.def.recipe.ModRecipes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.minecraft.screen.AbstractFurnaceScreenHandler;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.slot.Slot;

/**
 * 香肠制作台的界面容器，继承原版 {@link AbstractFurnaceScreenHandler}。
 *
 * <p>布局照抄熔炉：0 号原料槽、1 号燃料槽、2 号成品槽，加玩家背包。唯一改动是把 0 号槽
 * 换成只收生肉的槽。
 */
public class SausageTableScreenHandler extends AbstractFurnaceScreenHandler {
    /** 客户端侧构造器（界面由服务端下发时调用）。 */
    public SausageTableScreenHandler(int syncId, PlayerInventory playerInventory) {
        super(ModBlocks.SAUSAGE_TABLE_SCREEN_HANDLER, ModRecipes.SAUSAGE_MAKING, RecipeBookCategory.FURNACE,
                syncId, playerInventory);
        restrictInputSlot();
    }

    /** 服务端侧构造器。 */
    public SausageTableScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate propertyDelegate) {
        super(ModBlocks.SAUSAGE_TABLE_SCREEN_HANDLER, ModRecipes.SAUSAGE_MAKING, RecipeBookCategory.FURNACE,
                syncId, playerInventory, inventory, propertyDelegate);
        restrictInputSlot();
    }

    /** 把原版的 0 号原料槽换成只收生肉的槽，位置和其他槽一律照旧。 */
    private void restrictInputSlot() {
        Slot original = this.slots.get(0);
        this.slots.set(0, new Slot(original.inventory, original.getIndex(), original.x, original.y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return SausageTableBlockEntity.isRawMeat(stack);
            }
        });
    }
}
