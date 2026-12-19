package bck.xahz.fabricmc.demo.def.enchantment;

import bck.xahz.fabricmc.demo.def.damage.FruitDamageSource;
import bck.xahz.fabricmc.demo.def.damage.MeatSwordDamageSource;
import bck.xahz.fabricmc.demo.def.damage.QuakePalmDamageSource;
import bck.xahz.fabricmc.demo.def.damage.WandDamageSource;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/**
 * 「祛魔」附魔的结算。
 *
 * <p>模组自己造的伤害（Fruit、热带水果、肉棒剑、施法杖普攻、老吴撼地掌）命中前先过这里：
 * 抵挡值 = 穿戴者身上每件盔甲按其祛魔等级能挡的点数之和（默认 1 级 50、5 级 500），
 * 每次命中最多挡这么多点，剩下的才真正结算。全部挡下时返回 0，调用方直接不结算。</p>
 */
public final class MagicWard {
    private MagicWard() {
    }

    /** 是不是「模组魔法伤害」。只认模组自建的伤害来源，原版魔法（瞬间伤害药水等）不受影响。 */
    public static boolean isWardable(DamageSource source) {
        return source instanceof FruitDamageSource
                || source instanceof MeatSwordDamageSource
                || source instanceof QuakePalmDamageSource
                || source instanceof WandDamageSource;
    }

    /** 身上所有盔甲加起来能挡多少点。 */
    public static int total(LivingEntity entity) {
        int sum = 0;
        int[] table = MagicWardEnchantment.BLOCK_PER_LEVEL;
        for (ItemStack stack : entity.getArmorItems()) {
            int level = EnchantmentHelper.getLevel(ModEnchantments.MAGIC_WARD, stack);
            if (level > 0) {
                sum += table[Math.min(level, table.length - 1)];
            }
        }
        return sum;
    }

    /** 结算前先扣抵挡值；返回 0 表示这次全挡下了。 */
    public static float reduce(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0.0F || !isWardable(source)) {
            return amount;
        }
        int ward = total(target);
        if (ward <= 0) {
            return amount;
        }
        float blocked = Math.min(ward, amount);
        float left = Math.max(0.0F, amount - blocked);
        target.getWorld().playSound(null, target.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK,
                SoundCategory.PLAYERS, 0.7F, 1.4F);
        if (target instanceof ServerPlayerEntity player) {
            player.sendMessage(left <= 0.0F
                    ? Text.translatable("message.xiaohez.ward.blocked", (int) blocked)
                    : Text.translatable("message.xiaohez.ward.absorbed", (int) blocked, (int) left), true);
        }
        return left;
    }
}
