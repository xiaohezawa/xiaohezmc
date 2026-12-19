package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * 下界合金肠：8 个下界合金锭 + 1 个烤肠合成，继承 {@link SausageItem}。
 *
 * <p>保留食用的长按动画，但吃一次只消耗 1 点耐久（物品有 64 点耐久，也就是能吃 64 次），
 * 不会像普通食物那样一次吃掉一整叠。每次食用给一次瞬间治疗，外加六种 90 秒的二级 buff。</p>
 */
public class NetheriteSausageItem extends SausageItem {
    /** 能吃 64 次，对应 64 点耐久。 */
    public static final int MAX_USES = 64;

    /** buff 时长：90 秒。 */
    private static final int BUFF_TICKS = 90 * 20;

    /** 瞬发效果的时长固定 1 tick，做成「没有持续时间」。 */
    private static final int INSTANT_TICKS = 1;

    public static final FoodComponent NETHERITE_SAUSAGE_FOOD = new FoodComponent.Builder()
            .hunger(6)
            .saturationModifier(SAUSAGE_SATURATION)
            .meat()
            .alwaysEdible()
            .build();

    public NetheriteSausageItem(Settings settings) {
        super(settings);
    }

    /** 固定名字，不带等级后缀。 */
    @Override
    public Text getName(ItemStack stack) {
        return Text.translatable(this.getTranslationKey());
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (world.isClient()) {
            return stack;
        }
        if (!(user instanceof PlayerEntity player)) {
            return stack;
        }

        // 用副本走原版吃食物的结算，这样原 stack 不会被减掉一整根。
        player.eatFood(world, stack.copy());

        give(player, StatusEffects.INSTANT_HEALTH, INSTANT_TICKS, 0);
        give(player, StatusEffects.RESISTANCE, BUFF_TICKS, 1);
        give(player, StatusEffects.STRENGTH, BUFF_TICKS, 1);
        give(player, StatusEffects.REGENERATION, BUFF_TICKS, 1);
        give(player, StatusEffects.SPEED, BUFF_TICKS, 1);
        give(player, StatusEffects.JUMP_BOOST, BUFF_TICKS, 1);
        give(player, StatusEffects.FIRE_RESISTANCE, BUFF_TICKS, 0);

        int used = stack.getDamage() + 1;
        if (used >= MAX_USES) {
            // 吃满了，这根就没了。
            return ItemStack.EMPTY;
        }
        stack.setDamage(used);
        return stack;
    }

    private static void give(PlayerEntity player, StatusEffect effect, int ticks, int amplifier) {
        player.addStatusEffect(new StatusEffectInstance(effect, ticks, amplifier));
    }

}
