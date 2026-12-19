package bck.xahz.fabricmc.demo.def.village;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.mixin.MobEntityAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 村民互市的登记与公共判定。
 *
 * <p>村民本身的 AI 是原版实体，模组没法给它继承一个子类，所以这里用 accessor mixin
 * 拿到 {@code goalSelector}，再往里面挂一个 {@link VillagerBarterGoal}。</p>
 *
 * <p>规则：傻子村民只能当买家；买家被吸引后有冷却，卖家用不限；村民在逃跑（附近有僵尸）
 * 或者夜里回家时不会被吸引。</p>
 */
public final class VillagerBarter {
    /** 买家冷却时长：15 秒。 */
    public static final int BUYER_COOLDOWN_TICKS = 15 * 20;

    /** 判定「附近有僵尸，正在逃跑」的半径。 */
    private static final double ZOMBIE_SCARE_RANGE = 8.0D;

    /** 触发概率：每次 AI 试跑有 1/4 概率真的被吸引。 */
    public static final float ATTRACT_CHANCE = 0.25F;

    /** 一次互市最多持续多久（tick）。 */
    public static final int TRADE_TICKS = 60;

    /** 买家冷却表（内存表，服务器重启即清空，不影响存档）。 */
    private static final Map<UUID, Integer> BUYER_COOLDOWN = new HashMap<>();

    private VillagerBarter() {
    }

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof VillagerEntity villager && !world.isClient()) {
                ((MobEntityAccessor) villager).xiaohez$getGoalSelector()
                        .add(6, new VillagerBarterGoal(villager));
            }
        });
    }

    /** 冷却递减，由 goal 每次运行时推动。 */
    public static void tickCooldowns() {
        if (BUYER_COOLDOWN.isEmpty()) {
            return;
        }
        BUYER_COOLDOWN.replaceAll((uuid, ticks) -> ticks - 1);
        BUYER_COOLDOWN.values().removeIf(ticks -> ticks <= 0);
    }

    public static boolean isOnCooldown(VillagerEntity villager) {
        return BUYER_COOLDOWN.getOrDefault(villager.getUuid(), 0) > 0;
    }

    public static void setCooldown(VillagerEntity villager) {
        BUYER_COOLDOWN.put(villager.getUuid(), BUYER_COOLDOWN_TICKS);
    }

    /** 村民是不是在「忙」：夜里要回家，附近有僵尸要逃跑，被打扰时也不参与。 */
    public static boolean isBusyOrScared(VillagerEntity villager) {
        if (villager.getWorld().isNight()) {
            return true;
        }
        Box box = villager.getBoundingBox().expand(ZOMBIE_SCARE_RANGE);
        return !villager.getWorld().getEntitiesByClass(ZombieEntity.class, box, zombie -> zombie.isAlive()).isEmpty();
    }

    /** 傻子不能当卖家。 */
    public static boolean isNitwit(VillagerEntity villager) {
        return villager.getVillagerData().getProfession() == net.minecraft.village.VillagerProfession.NITWIT
                || villager.getVillagerData().getProfession() == net.minecraft.village.VillagerProfession.NONE;
    }
}
