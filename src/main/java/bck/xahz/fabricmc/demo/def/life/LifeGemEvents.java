package bck.xahz.fabricmc.demo.def.life;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import java.util.HashSet;
import java.util.Set;

/**
 * 生命宝石的结算中心：最大生命、捡到时的瞬时治疗、击杀掉落、首次进服发放。
 *
 * <p>规则：背包里每有 1 个宝石，最大生命 +1 点，2 点保底；初始给 18 个，
 * 也就是 2 + 18 = 20 点满血。宝石掉光只剩 2 点，不会一复活就死。</p>
 *
 * <p><b>这里的做法是「每 tick 重新数一遍背包、和当前状态对不上就直接改写」</b>，
 * 完全不依赖任何一次性的捡起 / 丢出事件。原版没有可以安全继承的稳定方案（ItemEntity 的
 * 拾取、背包拖动、死亡掉落、快捷栏交换、界面里的光标堆叠都会绕过大部分事件），
 * 所以宁可每 tick 冗余重算一次，也要保证「背包里几个宝石，最大生命就是几点」这件事永远成立。
 * 另外每 5 秒还会无条件重写一次属性修饰符，防止别的东西把它清掉之后状态漂掉。</p>
 */
public final class LifeGemEvents {
    /** 最大生命保底：2 点（1 颗心）。 */
    public static final int BASE_MAX_HEALTH = 2;

    /** 新玩家初始发放的宝石数量：18 个，正好 2 + 18 = 20 点满血。 */
    public static final int INITIAL_GEMS = 18;

    /** 发放标记，写在玩家命令标签里，跟着存档走。 */
    public static final String GIVEN_TAG = "xhz_life_gem_given";

    /** 玩家原版基础最大生命。 */
    private static final double VANILLA_PLAYER_HEALTH = 20.0D;

    /** 属性修饰符的固定 UUID，保证同一玩家始终只有一个。 */
    private static final UUID MODIFIER_ID = UUID.fromString("6f6c1f4a-3b2c-4a6a-9c1e-1f2b3c4d5e6f");

    /** 每多少 tick 无条件重写一次属性修饰符（冗余自愈）。 */
    private static final int FORCE_REAPPLY_INTERVAL = 100;

    /** 普通生物基础掉落率 10%。 */
    private static final double DROP_CHANCE = 0.10D;

    /** 每级抢夺的额外掉落率 5%。 */
    private static final double DROP_CHANCE_PER_LOOTING_LEVEL = 0.05D;

    /** 上次看到的宝石数量（只用来识别「刚捡到」，用来补一次瞬时治疗）。 */
    private static final Map<UUID, Integer> LAST_COUNT = new HashMap<>();

    /** 被「死而不生」挡下本次发放的玩家。 */
    private static final Set<UUID> DEATHLESS_PROTECTED = new HashSet<>();

    private LifeGemEvents() {
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                tickPlayer(player);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(LifeGemEvents::onDeath);
        ServerLivingEntityEvents.AFTER_DEATH.register(LifeGemEvents::onPlayerDeathConsumeDeathless);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> onPlayerRespawn(newPlayer));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> grantInitialGems(handler.getPlayer()));
    }

    /** 清掉缓存，避免服务器换了存档还拿着旧数据。 */
    public static void clearCache() {
        LAST_COUNT.clear();
    }

    /** 每 tick 的权威结算：先数清楚，再和实际生效的值对齐。 */
    private static void tickPlayer(ServerPlayerEntity player) {
        int count = countGems(player);
        double wantedBonus = BASE_MAX_HEALTH + count - VANILLA_PLAYER_HEALTH;
        double currentBonus = currentBonus(player);

        boolean force = player.age % FORCE_REAPPLY_INTERVAL == 0;
        if (force || Math.abs(currentBonus - wantedBonus) > 0.0001D) {
            applyMaxHealthBonus(player, wantedBonus);
            clampHealth(player);
            if (Math.abs(currentBonus - wantedBonus) > 0.0001D) {
                XiaohezMod.LOGGER.info("life gem bonus for {}: {} -> {} (gems in inventory: {})",
                        player.getName().getString(), currentBonus, wantedBonus, count);
            }
        }

        Integer lastCount = LAST_COUNT.put(player.getUuid(), count);
        if (lastCount != null && count > lastCount) {
            // 刚捡到宝石：补一次瞬时治疗（瞬发，没有持续时间）。
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INSTANT_HEALTH, 1, 0));
        }
    }

    /**
     * 数一遍玩家身上的宝石：主背包、快捷栏、护甲槽、副手，外加界面里鼠标正拖着的那一叠。
     *
     * <p>只数「玩家的东西」，刻意不去看当前打开容器里的箱子内容，免得站箱子旁边数错。</p>
     */
    public static int countGems(PlayerEntity player) {
        int total = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isOf(ModItems.LIFE_GEM)) {
                total += stack.getCount();
            }
        }
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        if (!cursor.isEmpty() && cursor.isOf(ModItems.LIFE_GEM)) {
            total += cursor.getCount();
        }
        return total;
    }

    /** 当前实际生效的加成值（没有修饰符就是 0）。 */
    private static double currentBonus(ServerPlayerEntity player) {
        EntityAttributeInstance instance = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (instance == null) {
            return 0.0D;
        }
        EntityAttributeModifier modifier = instance.getModifier(MODIFIER_ID);
        return modifier == null ? 0.0D : modifier.getValue();
    }

    /** 把加成写成属性修饰符；加成是 0 就干脆不加。 */
    private static void applyMaxHealthBonus(ServerPlayerEntity player, double bonus) {
        EntityAttributeInstance instance = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (instance == null) {
            return;
        }
        instance.removeModifier(MODIFIER_ID);
        if (bonus != 0.0D) {
            instance.addPersistentModifier(new EntityAttributeModifier(
                    MODIFIER_ID, "xiaohez:life_gems", bonus, EntityAttributeModifier.Operation.ADDITION));
        }
    }

    /** 上限掉下去之后把多出来的血收掉，否则会出现「20 血上限只有 2 点」这种看得见的错位。 */
    private static void clampHealth(ServerPlayerEntity player) {
        float max = player.getMaxHealth();
        if (player.getHealth() > max) {
            player.setHealth(max);
        }
    }

    private static void grantInitialGems(ServerPlayerEntity player) {
        if (player.getCommandTags().contains(GIVEN_TAG)) {
            return;
        }
        player.getInventory().insertStack(new ItemStack(ModItems.LIFE_GEM, INITIAL_GEMS));
        player.addCommandTag(GIVEN_TAG);
        LAST_COUNT.put(player.getUuid(), countGems(player));
        XiaohezMod.LOGGER.info("granted {} life gems to {}", INITIAL_GEMS, player.getName().getString());
    }

    /** 击杀普通生物时按概率掉一个宝石；Boss 与玩家都不掉。 */
    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (entity.getWorld().isClient()) {
            return;
        }
        if (entity instanceof PlayerEntity) {
            return;
        }
        if (entity instanceof EnderDragonEntity || entity instanceof WitherEntity) {
            return;
        }
        if (!(source.getAttacker() instanceof ServerPlayerEntity killer)) {
            return;
        }
        int looting = EnchantmentHelper.getLevel(Enchantments.LOOTING, killer.getMainHandStack());
        double chance = DROP_CHANCE + DROP_CHANCE_PER_LOOTING_LEVEL * looting;
        if (entity.getRandom().nextDouble() < chance) {
            entity.dropStack(new ItemStack(ModItems.LIFE_GEM));
        }
    }

    /** 死而不生：死亡时若身上带该效果，消耗掉这一次并标记为免发。 */
    private static void onPlayerDeathConsumeDeathless(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayerEntity player)) {
            return;
        }
        if (player.hasStatusEffect(ModEffects.DEATHLESS)) {
            player.removeStatusEffect(ModEffects.DEATHLESS);
            DEATHLESS_PROTECTED.add(player.getUuid());
        } else {
            DEATHLESS_PROTECTED.remove(player.getUuid());
        }
    }

    /** 复活后结算：死亡时自动发放配置数量的生命之石，被「死而不生」挡下的那次不发。 */
    private static void onPlayerRespawn(ServerPlayerEntity player) {
        if (DEATHLESS_PROTECTED.remove(player.getUuid())) {
            return;
        }
        int grant = XiaohezConfig.magic().deathLifeGemGrant;
        if (grant > 0) {
            player.getInventory().insertStack(new ItemStack(ModItems.LIFE_GEM, grant));
        }
    }
}
