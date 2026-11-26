package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import bck.xahz.fabricmc.demo.def.entity.QiEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/**
 * A spawn-egg-like item that places a {@link QiEntity} when used on a block.
 */
public class QiItem extends Item {
    public QiItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        BlockPos clickedPos = context.getBlockPos();
        BlockPos spawnPos = clickedPos.offset(context.getSide());

        QiEntity entity = ModEntities.QI.create(world);
        if (entity == null) {
            return ActionResult.FAIL;
        }

        entity.refreshPositionAndAngles(
                spawnPos.getX() + 0.5D,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5D,
                0.0F,
                0.0F
        );

        // Set up mob data (attributes, health) like a spawn egg does, and make
        // the entity persistent so it never despawns.
        entity.initialize(
                (ServerWorld) world,
                ((ServerWorld) world).getLocalDifficulty(spawnPos),
                SpawnReason.SPAWN_EGG,
                null,
                null
        );
        entity.setPersistent();

        if (!world.spawnEntity(entity)) {
            return ActionResult.FAIL;
        }

        world.emitGameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, clickedPos);
        world.playSound(
                null,
                spawnPos,
                SoundEvents.BLOCK_METAL_PLACE,
                SoundCategory.BLOCKS,
                1.0F,
                1.0F
        );

        PlayerEntity player = context.getPlayer();
        if (player == null || !player.isCreative()) {
            context.getStack().decrement(1);
        }

        return ActionResult.SUCCESS;
    }
}
