package bck.xahz.fabricmc.demo.def.wand;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** 一个法术。等级 n 的法术每次消耗 n × {@link #baseMana()} 点魔力（个别法术自己算，见 {@link #manaCost}）。 */
public interface Spell {
    String path();

    int baseMana();

    int maxLevel();

    /** 是否需要蓄力 2 秒。 */
    boolean charged();

    void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level);

    /** 前置条件（例如献祭要有生命宝石）。不满足则法术作废、魔力不扣。 */
    default boolean canCast(ServerPlayerEntity caster, ItemStack wand, int level) {
        return true;
    }

    /** 从 level 升到 level+1 需要的经验值。 */
    default int levelUpXp(int level) {
        return 100 * level;
    }

    /** 前置法术；null 表示没有前置，拿到就能用。 */
    default Spell prerequisite() {
        return null;
    }

    /** 前置法术需要练到几级。 */
    default int prerequisiteLevel() {
        return 2;
    }

    default boolean hasPrerequisite() {
        return this.prerequisite() != null;
    }

    /** 这根法杖上这个法术能不能用：前置没练够就是「看不懂」。 */
    default boolean isUnlocked(ItemStack wand) {
        Spell pre = this.prerequisite();
        return pre == null || WandSpells.levelOf(wand, pre) >= this.prerequisiteLevel();
    }

    /** 这一次施法花多少魔力，默认等级×基础值；末影闪现按实际传送距离算，会覆盖这个。 */
    default int manaCost(ServerPlayerEntity caster, ItemStack wand, int level) {
        return this.baseMana() * level;
    }

    default Identifier id() {
        return XiaohezMod.id(this.path());
    }

    default Text name() {
        return Text.translatable("spell.xiaohez." + this.path());
    }

    /** 未解锁时给人看的名字。 */
    default Text hiddenName() {
        return Text.translatable("spell.xiaohez.unknown");
    }
}
