package bck.xahz.fabricmc.demo.def.block;

import bck.xahz.fabricmc.demo.def.block.entity.CheckerBlockEntity;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 验证台：模型借原版砂轮，右键开一个只有一格槽的界面，槽里放施法杖、
 * 点旁边那个勾就能打开这根法杖的「技能树」。
 */
public class CheckerBlock extends BlockWithEntity {
    public CheckerBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CheckerBlockEntity(pos, state);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof CheckerBlockEntity checker) {
            player.openHandledScreen(checker);
        }
        return ActionResult.success(world.isClient);
    }

    /** 挖掉的时候把槽里的法杖吐出来，别吞东西。 */
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world instanceof ServerWorld serverWorld
                && serverWorld.getBlockEntity(pos) instanceof CheckerBlockEntity checker) {
            ItemStack stack = checker.getStack(0);
            if (!stack.isEmpty()) {
                world.spawnEntity(new ItemEntity(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack.copy()));
                checker.setStack(0, ItemStack.EMPTY);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
