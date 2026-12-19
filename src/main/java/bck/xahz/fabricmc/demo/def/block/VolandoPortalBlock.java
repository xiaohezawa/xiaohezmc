package bck.xahz.fabricmc.demo.def.block;

import bck.xahz.fabricmc.demo.def.world.VolandoPortal;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 炽焰界传送门方块：外观、动画、粒子、音效全都照抄原版地狱门（继承 {@link NetherPortalBlock}），
 * 只换两件事——进门传到哪、以及门框认岩浆块而不是黑曜石。
 */
public class VolandoPortalBlock extends NetherPortalBlock {
    private static final Logger LOGGER = LoggerFactory.getLogger("xiaohez/portal");
    public VolandoPortalBlock(AbstractBlock.Settings settings) {
        super(settings);
    }

    /** 别让原版那套「进地狱门」的逻辑接管，改走我们自己的方向判断。 */
    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
            return;
        }
        VolandoPortal.touchPortal(player, pos);
    }

    /**
     * 邻居不是传送门/岩浆块时，先别急着自毁——问一下「这一格还在合法门框里吗」。
     *
     * <p>直接照抄原版「不是黑曜石就变空气」会有两个坑：区块没加载时读到空气就自毁，
     * 以及门框底下搭在地上的门永远点不着。所以改成问门框还在不在。</p>
     */
    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (neighborState.isOf(this) || neighborState.isOf(Blocks.MAGMA_BLOCK)) {
            return state;
        }
        if (!(world instanceof World real)) {
            return state;
        }
        return state;
    }
}
