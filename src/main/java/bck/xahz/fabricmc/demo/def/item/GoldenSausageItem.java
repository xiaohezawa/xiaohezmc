package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;

/**
 * 金烤肠：8 个金粒 + 任意等级烤肠合成，继承 {@link SausageItem}。
 *
 * <p>固定回 5 点饱食度（不随熟练度变），等级延续原料烤肠；吃完按熟练度从对应的效果池里
 * 随机抽一个效果。效果池是需求里给的那张表，0~5 级一共六池。</p>
 */
public class GoldenSausageItem extends SausageItem {
    /** 固定 5 点饱食度。 */
    public static final FoodComponent GOLDEN_SAUSAGE_FOOD = new FoodComponent.Builder()
            .hunger(5)
            .saturationModifier(SAUSAGE_SATURATION)
            .meat()
            .alwaysEdible()
            .build();

    /** 各熟练度的效果池（时长单位 tick，20 tick = 1 秒）。 */
    private static final Map<Integer, List<StatusEffectInstance>> POOLS = Map.of(
            0, List.of(
                    seconds(StatusEffects.SLOWNESS, 5, 0),
                    seconds(StatusEffects.POISON, 5, 0),
                    seconds(StatusEffects.WEAKNESS, 10, 0),
                    seconds(StatusEffects.HUNGER, 10, 0),
                    seconds(StatusEffects.BLINDNESS, 5, 0),
                    seconds(StatusEffects.REGENERATION, 5, 0)),
            1, List.of(
                    seconds(StatusEffects.SLOWNESS, 5, 0),
                    seconds(StatusEffects.BLINDNESS, 5, 0),
                    seconds(StatusEffects.WEAKNESS, 5, 0),
                    seconds(StatusEffects.HUNGER, 5, 0),
                    seconds(StatusEffects.REGENERATION, 5, 0),
                    seconds(StatusEffects.FIRE_RESISTANCE, 5, 0)),
            2, List.of(
                    seconds(StatusEffects.SLOWNESS, 5, 0),
                    seconds(StatusEffects.BLINDNESS, 3, 0),
                    seconds(StatusEffects.WEAKNESS, 3, 0),
                    seconds(StatusEffects.REGENERATION, 10, 0),
                    seconds(StatusEffects.FIRE_RESISTANCE, 15, 0)),
            3, List.of(
                    seconds(StatusEffects.SLOWNESS, 3, 0),
                    seconds(StatusEffects.BLINDNESS, 3, 0),
                    seconds(StatusEffects.REGENERATION, 10, 0),
                    seconds(StatusEffects.FIRE_RESISTANCE, 20, 0)),
            4, List.of(
                    seconds(StatusEffects.REGENERATION, 20, 0),
                    seconds(StatusEffects.FIRE_RESISTANCE, 30, 0),
                    seconds(StatusEffects.RESISTANCE, 60, 0),
                    seconds(StatusEffects.SPEED, 30, 0)),
            5, List.of(
                    seconds(StatusEffects.REGENERATION, 30, 0),
                    seconds(StatusEffects.FIRE_RESISTANCE, 60, 0),
                    seconds(StatusEffects.RESISTANCE, 60, 0),
                    seconds(StatusEffects.SPEED, 60, 1),
                    seconds(StatusEffects.STRENGTH, 60, 1)));

    public GoldenSausageItem(Settings settings) {
        super(settings);
    }

    private static StatusEffectInstance seconds(net.minecraft.entity.effect.StatusEffect effect, int seconds, int amplifier) {
        return new StatusEffectInstance(effect, seconds * 20, amplifier);
    }

    /** 这个熟练度能抽到的效果池。 */
    public static List<StatusEffectInstance> poolFor(int proficiency) {
        return POOLS.get(clamp(proficiency));
    }

    /** 固定名字，等级只体现在悬浮说明里。 */
    @Override
    public Text getName(ItemStack stack) {
        return Text.translatable(this.getTranslationKey());
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        int proficiency = getProficiency(stack);
        // 走原版吃食物结算（不经过 SausageItem，避免再补一次分级饱食度）。
        ItemStack result = user.eatFood(world, stack);

        if (!world.isClient()) {
            List<StatusEffectInstance> pool = poolFor(proficiency);
            StatusEffectInstance picked = pool.get(world.getRandom().nextInt(pool.size()));
            user.addStatusEffect(new StatusEffectInstance(picked));
        }
        return result;
    }

    private static boolean userIsCreativeOnly() {
        return false;
    }
}
