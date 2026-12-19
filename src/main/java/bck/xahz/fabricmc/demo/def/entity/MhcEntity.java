package bck.xahz.fabricmc.demo.def.entity;

import bck.xahz.fabricmc.demo.def.effect.HeatingEffect;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 风扇断电器扔出去之后的那个投掷物，继承原版 {@link ThrownItemEntity}。
 *
 * <p>砸到玩家：全服广播「X的风扇被关掉了！」一次，并给ta挂上「闷热」——
 * 热到最后一下就会「X的风扇被Y关掉了」（死亡提示由 {@code xiaohez:heating} 伤害类型给出，
 * 会写上是谁关的）。</p>
 */
public class MhcEntity extends ThrownItemEntity {
    /** 砸中后给的「闷热」时长：30 秒。 */
    public static final int HEATING_DURATION_TICKS = 20 * 30;

    public MhcEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public MhcEntity(EntityType<? extends ThrownItemEntity> entityType, LivingEntity owner, World world) {
        super(entityType, owner, world);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.MHC;
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        if (this.getWorld().isClient()) {
            return;
        }
        if (!(entityHitResult.getEntity() instanceof ServerPlayerEntity target)) {
            return;
        }
        if (!(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        // 全服广播，一次。
        serverWorld.getServer().getPlayerManager().broadcast(
                Text.translatable("message.xiaohez.mhc.hit", target.getDisplayName()), false);

        // 记下是谁关的，好让死亡提示能写出人名。
        Entity owner = this.getOwner();
        if (owner instanceof ServerPlayerEntity thrower) {
            UUID playerId = thrower.getUuid();
            HeatingEffect.SOURCES.put(target.getUuid(), playerId);
        }
        target.addStatusEffect(new StatusEffectInstance(
                ModEffects.HEATING, HEATING_DURATION_TICKS, 0, false, true, true));
    }
}
