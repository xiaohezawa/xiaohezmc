package bck.xahz.fabricmc.demo.def.block;

import bck.xahz.fabricmc.demo.def.block.entity.SausageTableBlockEntity;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 香肠制作台：熔炉式可交互方块，继承原版 {@link AbstractFurnaceBlock}。
 *
 * <p>这样一来「朝向、点燃状态、比较器输出、被拆掉时掉内容物、右键开界面」全部由原版逻辑承担，
 * 只需要覆写三处：方块实体类型、开哪个界面、以及 ticker。
 */
public class SausageTableBlock extends AbstractFurnaceBlock {
    public SausageTableBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SausageTableBlockEntity(pos, state);
    }

    @Override
    protected void openScreen(World world, BlockPos pos, PlayerEntity player) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof SausageTableBlockEntity table) {
            player.openHandledScreen(table);
        }
    }

    /**
     * 原版熔炉的 ticker 由各自方块类在自己的 {@code getTicker} 里用
     * {@code checkType(传入类型, 自己的方块实体类型, tick方法)} 返回，
     * 只认自己的方块实体类型。这里不覆写的话方块实体永远不会 tick，放进生肉也不会开始烤。
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return checkType(type, ModBlocks.SAUSAGE_TABLE_ENTITY, SausageTableBlockEntity::tick);
    }

    /** 右键先响一声村民工作音效（这也是职业方块），再走原版开界面的流程。 */
    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        world.playSound(null, pos, SoundEvents.ENTITY_VILLAGER_WORK_BUTCHER, SoundCategory.BLOCKS, 1.0F, 1.0F);
        return super.onUse(state, world, pos, player, hand, hit);
    }
}
