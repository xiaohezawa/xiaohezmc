package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * 圆石套的任意一件。行为全部沿用原版 {@link ArmorItem}，
 * 这里只多做两件事：标记类型（{@code WaterproofEvents} 靠它判断防水）与提示文案。
 */
public class StoneArmorItem extends ArmorItem {
    public StoneArmorItem(ArmorMaterial material, ArmorItem.Type type, Settings settings) {
        super(material, type, settings);
    }

}
