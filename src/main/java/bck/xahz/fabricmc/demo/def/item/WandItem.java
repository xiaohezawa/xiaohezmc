package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.entity.damage.DamageSource;
import bck.xahz.fabricmc.demo.def.enchantment.MagicWard;
import bck.xahz.fabricmc.demo.def.damage.WandDamageSource;
import bck.xahz.fabricmc.demo.def.wand.WandMaterial;
import bck.xahz.fabricmc.demo.def.wand.WandSpells;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

import java.util.List;

/**
 * 施法杖：耐久与普攻伤害看材质，法术存在物品 NBT 里（见 WandSpells）。
 *
 * <p>左键普攻沿用 Fruit 那一套：先清掉无敌帧，再用无视护甲的 magic 伤害源打一下。
 * 注意别把面板攻击力写成 0 或负数，那样原版 damage() 会直接返回 false（肉棒剑踩过的坑）。</p>
 */
public class WandItem extends Item {
    private final WandMaterial material;

    public WandItem(WandMaterial material, Settings settings) {
        super(settings.maxDamage(material.durability()));
        this.material = material;
    }

    public WandMaterial getMaterial() {
        return this.material;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.timeUntilRegen = 0;
        DamageSource source = WandDamageSource.of(attacker);
        float dealt = MagicWard.reduce(target, source, this.material.attackDamage());
        if (dealt > 0.0F) {
            target.damage(source, dealt);
        }
        return true;
    }

    /** 蓄力时借用原版拉弓的抬手姿势（举高＋后拉），释放时客户端再 swing 一下。 */
    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return WandSpells.hasAnySpell(stack);
    }

    /**
     * 悬停显示已装备的法术：槽位号 + 法术名 + 等级。
     *
     * <p>这不是「物品描述」那种装饰文案，而是唯一的法术信息渠道（法术槽按键只有数字），
     * 所以 5.2.0 统一删 tooltip 的时候不该把它一起删掉，这里恢复。
     * 前置没满足的法术显示成「？？？」，和魔法书一样不剧透。</p>
     */
    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        List<WandSpells.Entry> entries = WandSpells.read(stack);
        if (entries.isEmpty()) {
            tooltip.add(Text.translatable("item.xiaohez.wand.tooltip.empty").formatted(Formatting.DARK_GRAY));
            return;
        }
        entries.sort(java.util.Comparator.comparingInt(WandSpells.Entry::slot));
        tooltip.add(Text.translatable("item.xiaohez.wand.tooltip.header").formatted(Formatting.GRAY));
        for (WandSpells.Entry entry : entries) {
            boolean unlocked = entry.spell().isUnlocked(stack);
            MutableText line = Text.literal("  " + (entry.slot() + 1) + ". ").formatted(Formatting.DARK_GRAY);
            line.append((unlocked ? entry.spell().name() : entry.spell().hiddenName())
                    .copy().formatted(unlocked ? Formatting.AQUA : Formatting.DARK_PURPLE));
            line.append(Text.literal("  Lv." + entry.level()).formatted(Formatting.GRAY));
            tooltip.add(line);
        }
    }

}
