package bck.xahz.fabricmc.demo.def.block.entity;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.util.math.BlockPos;

/** 宝箱的方块实体：27 格，和原版箱子一样。 */
public class FunnyChestBlockEntity extends ChestBlockEntity {
    public FunnyChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FUNNY_CHEST_ENTITY, pos, state);
    }
}
