package bck.xahz.fabricmc.demo.def.wand;

import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;

import bck.xahz.fabricmc.demo.def.item.WandItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/**
 * 施法的服务端入口：校验槽位、前置与魔力 → 扣魔力 → 放法术 → 记一次经验（可能升级）→ 扣 1 点耐久。
 * 客户端只负责「按了哪一键」和蓄力计时，能不能放由这里说了算。
 */
public final class WandCasting {
    private static final int COOLDOWN_TICKS = 5;

    private WandCasting() {
    }

    public static void cast(ServerPlayerEntity player, int slotIndex) {
        Hand hand = Hand.MAIN_HAND;
        ItemStack wand = player.getMainHandStack();
        if (!(wand.getItem() instanceof WandItem)) {
            wand = player.getOffHandStack();
            hand = Hand.OFF_HAND;
            if (!(wand.getItem() instanceof WandItem)) {
                return;
            }
        }
        final Hand breakHand = hand;
        if (player.getItemCooldownManager().isCoolingDown(wand.getItem())) {
            return;
        }
        WandSpells.Entry entry = WandSpells.entry(wand, slotIndex).orElse(null);
        if (entry == null) {
            player.sendMessage(Text.translatable("message.xiaohez.wand.empty", slotIndex + 1), true);
            return;
        }
        Spell spell = entry.spell();
        int level = Math.min(entry.level(), spell.maxLevel());
        // 前置法术没练够 = 看不懂：书能装到法杖上，但放不出来。
        if (!spell.isUnlocked(wand)) {
            player.sendMessage(Text.translatable("message.xiaohez.wand.locked"), true);
            return;
        }
        int cost = spell.manaCost(player, wand, level);
        if (!spell.canCast(player, wand, level)) {
            player.sendMessage(Text.translatable("message.xiaohez.wand.cannot", spell.name()), true);
            return;
        }
        if (!ManaManager.has(player, cost)) {
            player.sendMessage(Text.translatable("message.xiaohez.wand.no_mana", cost, ManaManager.get(player)), true);
            return;
        }
        ManaManager.spend(player, cost);
        spell.cast(player, wand, slotIndex, level);
        // 第一次真的放出法术（左键普攻走的是另一条路，不会到这儿）。
        ModAdvancements.grant(player, "spell_cast", "code");
        SpellXp.markCast(player, slotIndex);
        int newLevel = WandSpells.addXp(wand, slotIndex, SpellXp.CAST_XP);
        if (newLevel > entry.level()) {
            SpellXp.announceLevelUp(player, spell, newLevel);
        }
        wand.damage(1, player, entity -> entity.sendToolBreakStatus(breakHand));
        player.getItemCooldownManager().set(wand.getItem(), COOLDOWN_TICKS);
    }
}
