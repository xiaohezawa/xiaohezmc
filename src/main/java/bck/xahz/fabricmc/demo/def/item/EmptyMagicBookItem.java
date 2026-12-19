package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** 空魔法书：带附魔光效的书，做魔法书的原材料，本身不带法术。 */
public class EmptyMagicBookItem extends Item {
    public EmptyMagicBookItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
