package bck.xahz.fabricmc.demo.def.enderman;

import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;
import bck.xahz.fabricmc.demo.def.entity.TamedMob;
import bck.xahz.fabricmc.demo.def.item.EndSausageItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 末影人驯服：右键喂末地香肠或紫颂果，有概率把它变成「末地宝宝」。
 *
 * <p>驯服之后这只末影人：</p>
 * <ul>
 *   <li>不会自然刷掉（{@code setPersistent()}，等于原版命名牌那种永久保留）；</li>
 *   <li>玩家盯着它眼睛也不会再仇恨主人（{@code MobEntity#setTarget} 被 mixin 拦住，
 *       外加每 10 tick 兜底清一次目标与怒气）；</li>
 *   <li>主人打谁它就去打谁，半径 32 格内的都来帮忙，和驯服的狼一个意思；</li>
 *   <li>生命上限提到 100，喂食即回血（紫颂果 10 点、末地香肠 20 点）；</li>
 *   <li>不跟着玩家走，玩家走远它就待在原地，回来照样帮忙。</li>
 * </ul>
 *
 * <p>驯服概率固定 30%，喂一次消耗一个物品（创造模式不消耗）。</p>
 */
public final class EndermanTaming {
    /** 驯服后的生命上限。 */
    public static final int TAMED_MAX_HEALTH = 100;

    /** 每次喂食的驯服概率（百分比）。 */
    public static final int TAME_CHANCE_PERCENT = 30;

    /** 紫颂果回血量。 */
    private static final float HEAL_CHORUS_FRUIT = 10.0F;

    /** 末地香肠回血量。 */
    private static final float HEAL_END_SAUSAGE = 20.0F;

    /** 主人打怪时，这个半径内的末影人会来帮忙。 */
    private static final double HELP_RADIUS = 32.0D;

    /** 兜底检查的间隔（tick）。 */
    private static final int CHECK_INTERVAL = 10;

    private EndermanTaming() {
    }

    public static void init() {
        UseEntityCallback.EVENT.register(EndermanTaming::onUseEntity);
        AttackEntityCallback.EVENT.register(EndermanTaming::onAttackEntity);
        ServerTickEvents.END_WORLD_TICK.register(EndermanTaming::onWorldTick);
    }

    /** 右键喂食。 */
    private static ActionResult onUseEntity(PlayerEntity player, World world, Hand hand, Entity entity,
                                            net.minecraft.util.hit.EntityHitResult hitResult) {
        if (hand != Hand.MAIN_HAND || !(entity instanceof EndermanEntity enderman)) {
            return ActionResult.PASS;
        }
        ItemStack stack = player.getStackInHand(hand);
        float heal = healAmount(stack);
        if (heal <= 0.0F) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            // 客户端只回 SUCCESS 让手臂有摆动，真正的结算在服务端。
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld serverWorld) || !(entity instanceof TamedMob tamed)) {
            return ActionResult.PASS;
        }

        boolean owned = tamed.xiaohez$isOwnedBy(player);
        enderman.heal(heal);
        serverWorld.spawnParticles(ParticleTypes.PORTAL,
                enderman.getX(), enderman.getBodyY(0.5D), enderman.getZ(), 16, 0.4D, 0.6D, 0.4D, 0.0D);
        serverWorld.playSound(null, enderman.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_AMBIENT,
                SoundCategory.NEUTRAL, 1.0F, 1.4F);
        if (!player.getAbilities().creativeMode) {
            stack.decrement(1);
        }

        // 已驯服（别人家的）只回血，不再重新认主。
        if (tamed.xiaohez$isTamed()) {
            if (!owned) {
                player.sendMessage(net.minecraft.text.Text.translatable("message.xiaohez.enderman.other_owner"), true);
            }
            return ActionResult.SUCCESS;
        }

        if (enderman.getRandom().nextInt(100) < TAME_CHANCE_PERCENT) {
            tame(serverWorld, enderman, (ServerPlayerEntity) player);
        } else {
            serverWorld.spawnParticles(ParticleTypes.SMOKE,
                    enderman.getX(), enderman.getBodyY(0.5D), enderman.getZ(), 6, 0.3D, 0.4D, 0.3D, 0.0D);
        }
        return ActionResult.SUCCESS;
    }

    /** 真正驯服那一刻的结算。 */
    private static void tame(ServerWorld world, EndermanEntity enderman, ServerPlayerEntity player) {
        if (!(enderman instanceof TamedMob tamed)) {
            return;
        }
        tamed.xiaohez$setTamed(player.getUuid());
        enderman.setPersistent();
        enderman.setTarget(null);
        // 1.20.1 的末影人没有 setAngry(boolean)，怒气是「盯着谁」的那个 UUID 字段，置空即可。
        enderman.setAngryAt(null);
        EntityAttributeInstance health = enderman.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(TAMED_MAX_HEALTH);
        }
        enderman.setHealth(TAMED_MAX_HEALTH);
        world.spawnParticles(ParticleTypes.HEART,
                enderman.getX(), enderman.getBodyY(0.5D), enderman.getZ(), 8, 0.5D, 0.5D, 0.5D, 0.0D);
        world.playSound(null, enderman.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                SoundCategory.NEUTRAL, 1.0F, 0.8F);
        player.sendMessage(net.minecraft.text.Text.translatable("message.xiaohez.enderman.tamed"), false);
        ModAdvancements.grant(player, "end_baby", "code");
    }

    /** 主人打怪，附近的末影宝宝跟着上。 */
    private static ActionResult onAttackEntity(PlayerEntity player, World world, Hand hand, Entity entity,
                                               net.minecraft.util.hit.EntityHitResult hitResult) {
        if (world.isClient || hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (!(entity instanceof LivingEntity target) || target == player) {
            return ActionResult.PASS;
        }
        for (EndermanEntity enderman : world.getEntitiesByClass(EndermanEntity.class,
                player.getBoundingBox().expand(HELP_RADIUS),
                e -> e instanceof TamedMob tamed && tamed.xiaohez$isOwnedBy(player))) {
            LivingEntity current = enderman.getTarget();
            if (current == null || !current.isAlive()) {
                enderman.setTarget(target);
            }
        }
        return ActionResult.PASS;
    }

    /** 兜底：每 10 tick 把驯服状态的关键属性重新对齐一次（存档载入后也走这条）。 */
    private static void onWorldTick(ServerWorld world) {
        if (world.getTime() % CHECK_INTERVAL != 0L) {
            return;
        }
        for (Entity entity : world.iterateEntities()) {
            if (!(entity instanceof EndermanEntity enderman)
                    || !(entity instanceof TamedMob tamed)
                    || !tamed.xiaohez$isTamed()) {
                continue;
            }
            enderman.setPersistent();
            EntityAttributeInstance health = enderman.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (health != null && health.getBaseValue() < TAMED_MAX_HEALTH) {
                health.setBaseValue(TAMED_MAX_HEALTH);
            }
            LivingEntity target = enderman.getTarget();
            if (target != null && tamed.xiaohez$isOwnedBy(target)) {
                enderman.setTarget(null);
            }
            UUID angryAt = enderman.getAngryAt();
            if (angryAt != null && angryAt.equals(tamed.xiaohez$getOwnerUuid())) {
                enderman.setAngryAt(null);
            }
        }
    }

    /** 这个物品能回多少血；不能喂就返回 0。 */
    private static float healAmount(ItemStack stack) {
        if (stack.getItem() instanceof EndSausageItem) {
            return HEAL_END_SAUSAGE;
        }
        if (stack.isOf(Items.CHORUS_FRUIT)) {
            return HEAL_CHORUS_FRUIT;
        }
        return 0.0F;
    }
}
