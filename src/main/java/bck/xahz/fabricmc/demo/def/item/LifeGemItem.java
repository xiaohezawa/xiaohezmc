package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * 生命宝石：可堆叠 64 的普通物品，继承原版 {@link Item}。
 *
 * <p>它本身不做任何事，作用全在背包数量上：带在身上时每个宝石给玩家 +1 点最大生命，
 * 具体结算见 {@link bck.xahz.fabricmc.demo.def.life.LifeGemEvents}。</p>
 */
public class LifeGemItem extends Item {
    public static final String TOOLTIP_KEY = "item.xiaohez.life_gem.tooltip";

    public LifeGemItem(Settings settings) {
        super(settings);
    }

}
