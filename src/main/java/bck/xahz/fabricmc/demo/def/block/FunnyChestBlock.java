package bck.xahz.fabricmc.demo.def.block;

import bck.xahz.fabricmc.demo.def.block.entity.FunnyChestBlockEntity;
import net.minecraft.block.AbstractBlock.Settings;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 整蛊模式的宝箱：外观和原版箱子一样，打开以后里面全是「泥土」。
 *
 * <p>只是把箱子的方块实体换成自己的，界面、开盖动画、掉落内容都沿用原版。</p>
 */
public class FunnyChestBlock extends ChestBlock {
    public FunnyChestBlock(Settings settings) {
        super(settings, () -> ModBlocks.FUNNY_CHEST_ENTITY);
    }

    /** 原版 {@link ChestBlock#getTicker} 写死了 {@code BlockEntityType.CHEST}，这里换成自己的类型，开盖动画才动。 */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (!world.isClient || type != ModBlocks.FUNNY_CHEST_ENTITY) {
            return null;
        }
        return (tickWorld, tickPos, tickState, tickEntity) ->
                ChestBlockEntity.clientTick(tickWorld, tickPos, tickState, (ChestBlockEntity) tickEntity);
    }

    @Override
    public FunnyChestBlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new FunnyChestBlockEntity(pos, state);
    }
}
