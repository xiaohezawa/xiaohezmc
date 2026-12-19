package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/**
 * 香肠：可食用物品，继承原版 {@link Item}。
 *
 * <p>除了「吃一根要多久」，这个类还负责「制作熟练度」：只保留一个物品 id，
 * 熟练度存在物品 NBT 的 {@value #PROFICIENCY_KEY} 键里（0~5），名称、附魔光效和悬浮说明
 * 都按这个数值覆写。0 级是玩家自己用香肠制作台手搓的，1~5 级来自村民等级递增的交易。</p>
 *
 * <p>熟练度越高越顶饱，4、5 级还额外给 buff：
 * 0~3 级分别回 4 / 6 / 8 / 10 点饱食度，4、5 级沿用 10 点，再各加 20 秒生命回复与
 * 20 秒抗性提升 II（按「在上一级基础上增加」理解，所以 4 级 20 秒、5 级 40 秒）。
 * 基础那份饱食度仍由原版 {@link FoodComponent} 结算，多出来的部分在本类的
 * {@link #finishUsing} 里补。</p>
 */
public class SausageItem extends Item {
    /** 吃一根香肠需要 80 tick，即 4 秒。 */
    public static final int EAT_TICKS = 80;

    /** 熟练度 NBT 键。 */
    public static final String PROFICIENCY_KEY = "xiaohez:proficiency";

    public static final int MIN_PROFICIENCY = 0;
    public static final int MAX_PROFICIENCY = 5;

    /** 达到这个熟练度开始带附魔光效。 */
    public static final int GLINT_FROM_PROFICIENCY = 3;

    /** 0 级（基础）饱食度：4 点，界面上就是 2 个鸡腿图标。 */
    public static final int BASE_HUNGER = 4;

    /** 饱和度系数，沿用原版熟肉一档的 0.6，多补的饱食度也用同一个系数。 */
    public static final float SAUSAGE_SATURATION = 0.6F;

    /** 基础那份food component，0~5 级都一样，多出来的饱食度在 finishUsing 里补。 */
    public static final FoodComponent SAUSAGE_FOOD = new FoodComponent.Builder()
            .hunger(BASE_HUNGER)
            .saturationModifier(SAUSAGE_SATURATION)
            .meat()
            .alwaysEdible()
            .build();

    /** 各熟练度合计要回多少点饱食度（下标即熟练度）。 */
    private static final int[] HUNGER_BY_PROFICIENCY = {4, 6, 8, 10, 10, 10};

    /** 4 级和 5 级额外给的 buff 时长：每级 20 秒。 */
    private static final int BUFF_TICKS_PER_TIER = 20 * 20;

    /** 生命回复 I。 */
    private static final int REGENERATION_AMPLIFIER = 0;

    /** 抗性提升 II。 */
    private static final int RESISTANCE_AMPLIFIER = 1;

    public SausageItem(Settings settings) {
        super(settings);
    }

    /** 读熟练度，越界值一律夹在 0~5。 */
    public static int getProficiency(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        int raw = nbt == null ? MIN_PROFICIENCY : nbt.getInt(PROFICIENCY_KEY);
        return clamp(raw);
    }

    /** 写熟练度，同样夹在 0~5，返回值方便链式调用。 */
    public static ItemStack withProficiency(ItemStack stack, int proficiency) {
        stack.getOrCreateNbt().putInt(PROFICIENCY_KEY, clamp(proficiency));
        return stack;
    }

    public static int clamp(int proficiency) {
        return Math.max(MIN_PROFICIENCY, Math.min(MAX_PROFICIENCY, proficiency));
    }

    /** 这个熟练度的香肠一共回多少点饱食度。 */
    public static int hungerFor(int proficiency) {
        return HUNGER_BY_PROFICIENCY[clamp(proficiency)];
    }

    /** 除了原版那 4 点之外还要补多少点饱食度。 */
    public static int extraHungerFor(int proficiency) {
        return hungerFor(proficiency) - BASE_HUNGER;
    }

    /** 这个熟练度吃下去给的 buff 时长（tick），0~3 级为 0。 */
    public static int buffTicksFor(int proficiency) {
        int clamped = clamp(proficiency);
        if (clamped < 4) {
            return 0;
        }
        // 4 级 1 档，5 级 2 档（在 4 级基础上再加 20 秒）。
        return BUFF_TICKS_PER_TIER * (clamped - 3);
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return EAT_TICKS;
    }

    /**
     * 原版 {@code Item.use} 在「创造模式」或者「饱食度已满」时会拒绝开始进食
     * （{@code PlayerEntity.canConsume} 直接返回 false），表现就是「这根香肠不能吃」。
     * 香肠是这套玩法的主食，这里直接把原版允许进食时的那两个动作（抬手 + consume）
     * 无条件做掉，吃完的结算仍然照旧走 {@link #finishUsing}。
     */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    /** 0 级就叫「香肠」，1~5 级显示成「N 级香肠」。 */
    @Override
    public Text getName(ItemStack stack) {
        int proficiency = getProficiency(stack);
        if (proficiency <= MIN_PROFICIENCY) {
            return Text.translatable(this.getTranslationKey());
        }
        return Text.translatable(this.getTranslationKey() + ".graded", proficiency);
    }

    /** 3 级及以上带附魔光效。 */
    @Override
    public boolean hasGlint(ItemStack stack) {
        return getProficiency(stack) >= GLINT_FROM_PROFICIENCY || super.hasGlint(stack);
    }

    /**
     * 吃的过程照旧走原版（基础饱食度、饱和度、统计、音效），吃完再按熟练度补上
     * 多出来的饱食度和 4、5 级的 buff。
     */
    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        int proficiency = getProficiency(stack);
        ItemStack result = super.finishUsing(stack, world, user);

        if (world.isClient()) {
            return result;
        }

        int extraHunger = extraHungerFor(proficiency);
        int buffTicks = buffTicksFor(proficiency);

        if (user instanceof PlayerEntity player) {
            if (extraHunger > 0) {
                player.getHungerManager().add(extraHunger, SAUSAGE_SATURATION);
            }
            if (buffTicks > 0) {
                player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.REGENERATION, buffTicks, REGENERATION_AMPLIFIER));
                player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.RESISTANCE, buffTicks, RESISTANCE_AMPLIFIER));
            }
        }

        return result;
    }

}
