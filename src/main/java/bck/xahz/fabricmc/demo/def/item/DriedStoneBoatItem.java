package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.entity.DriedStoneBoatEntity;
import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BoatItem;
import net.minecraft.item.ItemStack;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.List;

/**
 * 「桨借石」船的物品形态。
 *
 * <p>继承原版 {@link BoatItem} 是为了拿到同样的右键放置距离、视线判定与统计；
 * 但原版 {@code createEntity} 是 private 且写死 {@code new BoatEntity(...)}，
 * 没有可以覆写的钩子，所以这里只能把 {@code use} 的放置流程写一遍（约 30 行），
 * 唯一的不同是最后生成 {@link DriedStoneBoatEntity} 而不是原版船。</p>
 */
public class DriedStoneBoatItem extends BoatItem {
    public DriedStoneBoatItem(Settings settings) {
        // 船舱类型只是原版内部用来选贴图的，我们的实体与渲染器都不看它。
        super(false, BoatEntity.Type.OAK, settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        BlockHitResult hit = raycast(world, user, RaycastContext.FluidHandling.ANY);
        if (hit.getType() == HitResult.Type.MISS) {
            return TypedActionResult.pass(stack);
        }
        Vec3d rotation = user.getRotationVec(1.0F);
        List<Entity> others = world.getOtherEntities(user,
                user.getBoundingBox().stretch(rotation.multiply(5.0D)).expand(1.0D),
                EntityPredicates.EXCEPT_SPECTATOR.and(Entity::isCollidable));
        for (Entity other : others) {
            if (other.getBoundingBox().expand(other.getTargetingMargin()).contains(user.getEyePos())) {
                return TypedActionResult.pass(stack);
            }
        }
        if (hit.getType() != HitResult.Type.BLOCK) {
            return TypedActionResult.pass(stack);
        }
        EntityType<DriedStoneBoatEntity> type = ModEntities.DRIED_STONE_BOAT;
        DriedStoneBoatEntity boat = new DriedStoneBoatEntity(type, world);
        boat.refreshPositionAndAngles(hit.getPos().x, hit.getPos().y, hit.getPos().z, user.getYaw(), 0.0F);
        if (!world.isSpaceEmpty(boat, boat.getBoundingBox())) {
            return TypedActionResult.fail(stack);
        }
        if (!world.isClient()) {
            world.spawnEntity(boat);
            world.emitGameEvent(user, GameEvent.ENTITY_PLACE, hit.getPos());
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }
        user.incrementStat(Stats.USED.getOrCreateStat(this));
        return TypedActionResult.success(stack, world.isClient());
    }

}
