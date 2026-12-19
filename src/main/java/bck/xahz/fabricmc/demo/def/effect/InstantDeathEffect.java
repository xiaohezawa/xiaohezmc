package bck.xahz.fabricmc.demo.def.effect;

import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;
import bck.xahz.fabricmc.demo.def.potion.ModPotions;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.advancement.Advancement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.InstantStatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「瞬间死亡」效果。
 *
 * <p>照原版的瞬间伤害效果（{@code InstantDamageStatusEffect}）写：继承原版的
 * {@link InstantStatusEffect}，只把「造成多少伤害」改成「必定致死」，并且一律使用原版
 * 的 magic 伤害源，所以死亡提示和原版瞬间伤害药水一模一样，就是
 * <b>「XXX 被魔法击败了」</b>（{@code death.attack.magic}）。</p>
 *
 * <p>颜色直接取原版瞬间伤害效果的颜色，于是药水瓶的液体颜色跟原版瞬间伤害药水完全一致
 * （药水瓶的外观颜色由效果颜色算出来，见 {@code PotionUtil.getColor}）。</p>
 */
public class InstantDeathEffect extends InstantStatusEffect {
    /** 必死伤害：大到任何生命值、吸收、抗性都扛不住。 */
    private static final float LETHAL_DAMAGE = Float.MAX_VALUE;

    /** 「他紫砂了」给多少秒再生（II 级）。 */
    private static final int REGENERATION_TICKS = 20 * 20;

    /** 自己用药后的宽限时间：这几秒内自己身上的瞬间死亡不再补刀。 */
    private static final long SELF_USE_WINDOW_TICKS = 40L;

    /**
     * 滞留药水那条路径要长得多：药水云会在原地持续一两分钟，
     * 而 {@code applyUpdateEffect} 拿不到「云是谁扔的」，只能按「最近自己用过药水」兜底。
     */
    private static final long LINGERING_WINDOW_TICKS = 20L * 40L;

    /** 玩家 → 最近一次「自己使用瞬间死亡药水」的到期世界时间。 */
    private static final Map<UUID, Long> SELF_USE_UNTIL = new ConcurrentHashMap<>();

    /** 玩家 → 最近一次已经被免死处理过的世界时间，避免同一次用药反复发再生与进度。 */
    private static final Map<UUID, Long> SELF_RESCUED_AT = new ConcurrentHashMap<>();

    /** 原版「狂乱的鸡尾酒」（获得所有效果）。 */
    private static final Identifier ALL_EFFECTS = new Identifier("minecraft", "nether/all_effects");

    /** 注册「玩家使用了瞬间死亡药水」的监听（用来判断是不是自己用的）。 */
    public static void init() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if ((stack.isOf(Items.POTION) || stack.isOf(Items.SPLASH_POTION) || stack.isOf(Items.LINGERING_POTION))
                    && ModPotions.INSTANT_DEATH == PotionUtil.getPotion(stack)
                    && player instanceof ServerPlayerEntity serverPlayer) {
                long window = stack.isOf(Items.LINGERING_POTION)
                        ? LINGERING_WINDOW_TICKS : SELF_USE_WINDOW_TICKS;
                SELF_USE_UNTIL.put(serverPlayer.getUuid(),
                        serverPlayer.getServerWorld().getTime() + window);
            }
            return TypedActionResult.pass(stack);
        });
    }

    public InstantDeathEffect() {
        super(StatusEffectCategory.HARMFUL, StatusEffects.INSTANT_DAMAGE.getColor());
    }

    /** 喝下普通药水时生效（效果实例在下一 tick 结算）。 */
    @Override
    public void applyUpdateEffect(LivingEntity entity, int amplifier) {
        // 自己喝 / 自己扔的喷溅药水会先走一次 applyInstantEffect（见下）把免死处理掉，
        // 这里再兜一次是为了滞留药水云：云的每一跳都只走到这个方法，拿不到投掷者是谁。
        if (entity instanceof ServerPlayerEntity player && isSelfUseWindow(player)) {
            rescueIfNeeded(player);
            return;
        }
        entity.damage(entity.getDamageSources().magic(), LETHAL_DAMAGE);
    }

    /** 喷溅药水命中 / 滞留药水云生效时调用。 */
    @Override
    public void applyInstantEffect(Entity source, Entity attacker, LivingEntity target, int amplifier, double proximity) {
        if (target instanceof ServerPlayerEntity player && isSelfInflicted(player, source, attacker)) {
            selfRescue(player);
            return;
        }
        // 不加攻击者，死亡信息才是原版那句「被魔法击败了」。
        target.damage(target.getDamageSources().magic(), LETHAL_DAMAGE);
    }

    /**
     * 判断这次瞬间死亡是不是「玩家对自己用的」。
     *
     * <p>自己喝：原版 {@code PotionItem.finishUsing} 传进来的 source 与 attacker 都是饮用者本人；
     * 自己扔的喷溅药水：source 是药水瓶实体、attacker 是投掷者；滞留药水云同理。</p>
     */
    private static boolean isSelfInflicted(ServerPlayerEntity player, Entity source, Entity attacker) {
        if (attacker == player || source == player) {
            return true;
        }
        // 防御：两条信息都拿不到时（例如某些第三方路径），按「最近自己用过药水」判断。
        return source == null && attacker == null && isSelfUseWindow(player);
    }

    /** 同一次自用只在第一次处理（发再生、发进度、发提示），之后每跳静默跳过。 */
    private static void rescueIfNeeded(ServerPlayerEntity player) {
        long now = player.getServerWorld().getTime();
        Long last = SELF_RESCUED_AT.get(player.getUuid());
        if (last != null && now - last <= LINGERING_WINDOW_TICKS) {
            return;
        }
        selfRescue(player);
    }

    private static boolean isSelfUseWindow(ServerPlayerEntity player) {
        Long until = SELF_USE_UNTIL.get(player.getUuid());
        return until != null && player.getServerWorld().getTime() <= until;
    }

    /**
     * 自己对自己用瞬间死亡药水：不死，改成获得再生，并发出进度。
     *
     * <p>「他紫砂了」在第一次自用时给；如果玩家已经拿过原版「狂乱的鸡尾酒」
     * （即获得过所有状态效果），同时点亮隐藏成就「狂乱的…鸩酒？」。</p>
     */
    private static void selfRescue(ServerPlayerEntity player) {
        SELF_RESCUED_AT.put(player.getUuid(), player.getServerWorld().getTime());
        if (player.getHealth() < 1.0F) {
            player.setHealth(1.0F);
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,
                REGENERATION_TICKS, 1, false, true, true));
        player.sendMessage(Text.translatable("message.xiaohez.instant_death.saved"), false);

        ModAdvancements.grant(player, "instant_death_self", "code");
        if (hasAllEffectsAdvancement(player)) {
            ModAdvancements.grant(player, "chaotic_poison", "code");
        }
    }

    /** 玩家是否已经拿到原版「狂乱的鸡尾酒」。 */
    private static boolean hasAllEffectsAdvancement(ServerPlayerEntity player) {
        if (player.getServer() == null) {
            return false;
        }
        Advancement advancement = player.getServer().getAdvancementLoader().get(ALL_EFFECTS);
        return advancement != null && player.getAdvancementTracker().getProgress(advancement).isDone();
    }
}
