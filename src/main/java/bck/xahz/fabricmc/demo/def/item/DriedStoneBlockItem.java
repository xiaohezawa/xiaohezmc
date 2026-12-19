package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.block.Block;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * 脱水石块的方块物品形态。除了提示文案外和普通 {@link BlockItem} 完全一样，
 * 挖掘掉落由战利品表控制（不用精准采集只掉圆石）。
 */
public class DriedStoneBlockItem extends BlockItem {
    public DriedStoneBlockItem(Block block, Settings settings) {
        super(block, settings);
    }

}
