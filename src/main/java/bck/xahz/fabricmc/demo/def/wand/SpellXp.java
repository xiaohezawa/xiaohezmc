package bck.xahz.fabricmc.demo.def.wand;

import bck.xahz.fabricmc.demo.def.item.WandItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 法术经验：施放给一点，用法术打死生物给一大笔。
 *
 * <p>「这一下是这个法术打死的」没法从伤害源精确追，所以用简化规则：记下最近一次施放的槽位，
 * 5 秒内由这名玩家打死生物就算在这个法术头上——实战里足够准，也不用给每种伤害单独建类型。</p>
 */
public final class SpellXp {
    /** 每次施放给的经验。 */
    public static final int CAST_XP = 5;
    /** 用法术打死一个生物给的经验。 */
    public static final int KILL_XP = 25;
    /** 击杀经验的有效窗口（tick）：5 秒。 */
    private static final long KILL_WINDOW = 100L;

    private record LastCast(int slot, long tick) {
    }

    private static final Map<UUID, LastCast> LAST = new ConcurrentHashMap<>();

    private SpellXp() {
    }

    public static void markCast(ServerPlayerEntity player, int slot) {
        LAST.put(player.getUuid(), new LastCast(slot, player.getWorld().getTime()));
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity player) {
                awardKill(player, entity);
            }
        });
    }

    private static void awardKill(ServerPlayerEntity player, LivingEntity victim) {
        LastCast last = LAST.get(player.getUuid());
        if (last == null || player.getWorld().getTime() - last.tick() > KILL_WINDOW) {
            return;
        }
        ItemStack wand = wandOf(player);
        if (wand == null) {
            return;
        }
        WandSpells.Entry entry = WandSpells.entry(wand, last.slot()).orElse(null);
        if (entry == null) {
            return;
        }
        int before = entry.level();
        int after = WandSpells.addXp(wand, last.slot(), KILL_XP);
        if (after > before) {
            announceLevelUp(player, entry.spell(), after);
        }
    }

    private static ItemStack wandOf(ServerPlayerEntity player) {
        for (Hand hand : new Hand[]{Hand.MAIN_HAND, Hand.OFF_HAND}) {
            ItemStack stack = player.getStackInHand(hand);
            if (stack.getItem() instanceof WandItem) {
                return stack;
            }
        }
        return null;
    }

    /** 升级提示 + 原版升级音效，施法与击杀两条路都走这里。 */
    public static void announceLevelUp(ServerPlayerEntity player, Spell spell, int newLevel) {
        player.sendMessage(Text.translatable("message.xiaohez.wand.levelup", spell.name(), newLevel), false);
        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
    }
}
