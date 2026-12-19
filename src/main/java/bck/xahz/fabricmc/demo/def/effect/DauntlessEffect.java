package bck.xahz.fabricmc.demo.def.effect;

import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「无畏」（{@code xiaohez:dauntless}）：重生药水带来的护身效果，持续 30 秒。
 *
 * <p>效果期间：</p>
 * <ul>
 *   <li>移动速度加快（{@value #SPEED_BONUS} 倍总速度的加成，走属性修饰符）；</li>
 *   <li>受到**致命一击**时免于死亡：把玩家送回「获得效果时所在的位置」，给 1 秒缓慢与失明，
 *       然后回满血（由 {@code DauntlessEvents} 里的原版死亡拦截 + 这里的延迟回血完成）。</li>
 * </ul>
 *
 * <p>液体颜色取原版隐身药水那个近乎纯白的 {@code #F6F6F6}，所以瓶子看起来就是那瓶"白色药水"。</p>
 */
public class DauntlessEffect extends StatusEffect {
    /** 药水瓶液体颜色。 */
    public static final int COLOR = 0xF6F6F6;

    /** 移动速度加成（原版迅捷 I 是 0.2）。 */
    public static final double SPEED_BONUS = 0.2D;

    /** 属性修饰符用的固定 UUID，和其他效果不冲突。 */
    private static final String SPEED_MODIFIER_ID = "7b1f4c2e-9a35-4b71-8e0d-2f6a5c4b3d19";

    /** 免死后那段「缓慢 + 失明」的时长：1 秒。 */
    public static final int AFTERMATH_TICKS = 20;

    /** 玩家 → 获得效果时的落脚点。 */
    private static final Map<UUID, SafeSpot> SAFE_SPOTS = new ConcurrentHashMap<>();

    /** 玩家 → 该回满血的世界时间。 */
    private static final Map<UUID, Long> HEAL_AT = new ConcurrentHashMap<>();

    public DauntlessEffect() {
        super(StatusEffectCategory.BENEFICIAL, COLOR);
        this.addAttributeModifier(
                EntityAttributes.GENERIC_MOVEMENT_SPEED,
                SPEED_MODIFIER_ID,
                SPEED_BONUS,
                EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /** 记下「使用药水时所在的位置」，免死时把人送回这里。 */
    @Override
    public void onApplied(LivingEntity entity, AttributeContainer attributes, int amplifier) {
        super.onApplied(entity, attributes, amplifier);
        if (entity instanceof ServerPlayerEntity player) {
            SAFE_SPOTS.put(player.getUuid(), SafeSpot.of(player));
            // 第一次用上重生药水就发进度。
            ModAdvancements.grant(player, "fire_again", "code");
        }
    }

    @Override
    public void onRemoved(LivingEntity entity, AttributeContainer attributes, int amplifier) {
        super.onRemoved(entity, attributes, amplifier);
        if (entity instanceof ServerPlayerEntity player) {
            SAFE_SPOTS.remove(player.getUuid());
        }
    }

    /** 致命一击时被 {@code DauntlessEvents} 调用；返回 true 表示这次免死生效。 */
    public static boolean rescue(ServerPlayerEntity player) {
        SafeSpot spot = SAFE_SPOTS.get(player.getUuid());
        MinecraftServer server = player.getServer();
        if (spot != null && server != null) {
            ServerWorld target = server.getWorld(spot.dimension());
            if (target != null) {
                player.teleport(target, spot.x(), spot.y(), spot.z(), spot.yaw(), spot.pitch());
            }
        }

        // 先保住 1 点血，等 1 秒的「缓慢 + 失明」过去再回满。
        if (player.getHealth() < 1.0F) {
            player.setHealth(1.0F);
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, AFTERMATH_TICKS, 1, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, AFTERMATH_TICKS, 0, false, false, true));
        HEAL_AT.put(player.getUuid(), player.getServerWorld().getTime() + AFTERMATH_TICKS);

        player.sendMessage(Text.translatable("message.xiaohez.dauntless.saved"), false);
        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    /** 每 tick 检查有没有到点该回满血的玩家。 */
    public static void tickHeal(MinecraftServer server) {
        if (HEAL_AT.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Long> entry : HEAL_AT.entrySet()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) {
                HEAL_AT.remove(entry.getKey());
                continue;
            }
            if (player.getServerWorld().getTime() >= entry.getValue()) {
                player.setHealth(player.getMaxHealth());
                HEAL_AT.remove(entry.getKey());
            }
        }
    }

    /** 一个「落脚点」：维度 + 坐标 + 朝向。 */
    public record SafeSpot(RegistryKey<World> dimension, double x, double y, double z, float yaw, float pitch) {
        static SafeSpot of(ServerPlayerEntity player) {
            return new SafeSpot(player.getWorld().getRegistryKey(),
                    player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
        }
    }
}
