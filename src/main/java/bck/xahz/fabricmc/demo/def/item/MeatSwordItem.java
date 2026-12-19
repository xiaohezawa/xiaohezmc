package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.enchantment.MagicWard;
import bck.xahz.fabricmc.demo.def.damage.MeatSwordDamageSource;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * 肉棒剑：两个烤肠竖排 + 一根木棍，继承原版 {@link SwordItem}。
 *
 * <p>等级 = 两个烤肠熟练度之和（0~10）。伤害为等级 × 3，而且走护甲穿透的伤害源，
 * 所以护甲挡不住；耐久为等级 × 1000；锋利、耐久、经验修补这些剑适用的附魔都能正常用。</p>
 */
public class MeatSwordItem extends SwordItem {
    /** 等级上限 10，所以耐久上限写成 10 × 1000。 */
    public static final int MAX_DAMAGE = 10000;

    /** 每级耐久。 */
    public static final int DURABILITY_PER_LEVEL = 1000;

    /** 每级伤害。 */
    public static final int DAMAGE_PER_LEVEL = 3;

    /** 等级 NBT 键。 */
    public static final String LEVEL_KEY = "xiaohez:sword_level";

    public static final int MAX_LEVEL = 10;

    /**
     * 材质自带的攻击力给 0，于是近战面板伤害 = 玩家基础 1 点 + 0 = 1 点。
     *
     * <p>这里不能给负数：给 -1 时玩家面板攻击力会变成 0，原版
     * {@code target.damage(...)} 打 0 伤害会返回 false，连带 {@code postHit} 压根不被调用，
     * 结果就是「剑看着有伤害、实际打不到任何生物」。真正的大头仍然是
     * {@link #postHit} 里那一下护甲穿透伤害。</p>
     */
    public static final ToolMaterial MEAT_MATERIAL = new ToolMaterial() {
        @Override
        public int getDurability() {
            return MAX_DAMAGE;
        }

        @Override
        public float getMiningSpeedMultiplier() {
            return 1.0F;
        }

        @Override
        public float getAttackDamage() {
            return 0.0F;
        }

        @Override
        public int getMiningLevel() {
            return 0;
        }

        @Override
        public int getEnchantability() {
            return 22;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.ofItems(ModItems.SAUSAGE);
        }
    };

    public MeatSwordItem(Settings settings) {
        super(MEAT_MATERIAL, 0, -2.4F, settings);
    }

    public static int getLevel(ItemStack stack) {
        if (stack.getNbt() == null) {
            return 0;
        }
        return Math.max(0, Math.min(MAX_LEVEL, stack.getNbt().getInt(LEVEL_KEY)));
    }

    public static ItemStack withLevel(ItemStack stack, int level) {
        stack.getOrCreateNbt().putInt(LEVEL_KEY, Math.max(0, Math.min(MAX_LEVEL, level)));
        return stack;
    }

    /** 这把剑的有效耐久上限。 */
    public static int durabilityFor(ItemStack stack) {
        return Math.max(1, getLevel(stack) * DURABILITY_PER_LEVEL);
    }

    @Override
    public Text getName(ItemStack stack) {
        int level = getLevel(stack);
        if (level <= 0) {
            return Text.translatable(this.getTranslationKey());
        }
        return Text.translatable(this.getTranslationKey() + ".graded", level);
    }

    /**
     * 原版按 10000 上限扣耐久（因此耐久、经验修补这些附魔都能正常工作），
     * 这里在每次命中后按比例检查「等级 × 1000」的有效上限，超了就消耗掉这把剑。
     */
    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.postHit(stack, target, attacker);
        if (attacker.getWorld().isClient()) {
            return result;
        }
        int level = getLevel(stack);
        if (level > 0 && attacker instanceof ServerPlayerEntity serverPlayer) {
            MeatSwordDamageSource source = new MeatSwordDamageSource(
                    serverPlayer.getDamageSources().magic().getTypeRegistryEntry(), serverPlayer);
            // 同一 tick 里原版刚结算过一次近战，目标正处在 20 tick 无敌帧里，
            // 不清掉的话这一下附加伤害会被原版直接吞掉。
            target.timeUntilRegen = 0;
            float dealt = MagicWard.reduce(target, source, level * (float) DAMAGE_PER_LEVEL);
            if (dealt > 0.0F) {
                target.damage(source, dealt);
            }
        }
        if (stack.getDamage() >= durabilityFor(stack)) {
            stack.decrement(1);
            if (attacker instanceof PlayerEntity player) {
                player.getInventory().markDirty();
            }
        }
        return result;
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return stack.getDamage() > 0;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return Math.round(13.0F - (float) stack.getDamage() * 13.0F / (float) durabilityFor(stack));
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        float ratio = Math.max(0.0F, 1.0F - (float) stack.getDamage() / (float) durabilityFor(stack));
        return net.minecraft.util.math.MathHelper.hsvToRgb(ratio / 3.0F, 1.0F, 1.0F);
    }

}
