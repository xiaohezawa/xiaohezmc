package bck.xahz.fabricmc.demo.def.wand;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 法杖上「已解锁法术」的读写：NBT 里的 Spells 列表，每条是 {Slot,Spell,Level,Xp}。
 *
 * <p>老存档里经验键叫 {@code Uses}，读的时候兼容一下，写回去统一用 {@code Xp}。</p>
 */
public final class WandSpells {
    public static final int SLOT_COUNT = 7;

    private static final String KEY = "Spells";
    private static final String K_SLOT = "Slot";
    private static final String K_SPELL = "Spell";
    private static final String K_LEVEL = "Level";
    private static final String K_XP = "Xp";
    private static final String K_USES = "Uses";

    /** 一条法术记录：槽位、法术、等级、当前经验、升下一级要多少。 */
    public record Entry(int slot, Spell spell, int level, int xp) {
        public int xpToNext() {
            return this.level >= this.spell.maxLevel() ? 0 : this.spell.levelUpXp(this.level);
        }
    }

    private WandSpells() {
    }

    public static List<Entry> read(ItemStack stack) {
        List<Entry> list = new ArrayList<>();
        if (stack == null || stack.isEmpty()) {
            return list;
        }
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) {
            return list;
        }
        NbtList spells = nbt.getList(KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < spells.size(); i++) {
            NbtCompound c = spells.getCompound(i);
            Spell spell = ModSpells.get(c.getString(K_SPELL));
            if (spell == null) {
                continue;
            }
            int slot = c.getInt(K_SLOT);
            if (slot < 0 || slot >= SLOT_COUNT) {
                continue;
            }
            int xp = c.contains(K_XP) ? c.getInt(K_XP) : c.getInt(K_USES);
            list.add(new Entry(slot, spell, Math.max(1, c.getInt(K_LEVEL)), Math.max(0, xp)));
        }
        return list;
    }

    public static Optional<Entry> entry(ItemStack stack, int slot) {
        return read(stack).stream().filter(e -> e.slot() == slot).findFirst();
    }

    public static boolean hasAnySpell(ItemStack stack) {
        return !read(stack).isEmpty();
    }

    public static boolean knows(ItemStack stack, Spell spell) {
        return read(stack).stream().anyMatch(e -> e.spell() == spell);
    }

    /** 这根法杖上某个法术的等级，没有就是 0。 */
    public static int levelOf(ItemStack stack, Spell spell) {
        return read(stack).stream().filter(e -> e.spell() == spell).mapToInt(Entry::level).findFirst().orElse(0);
    }

    /** 这根法杖上某个法术的经验，没有就是 0。 */
    public static int xpOf(ItemStack stack, Spell spell) {
        return read(stack).stream().filter(e -> e.spell() == spell).mapToInt(Entry::xp).findFirst().orElse(0);
    }

    /** 写进第一个空槽位：已经会了或槽位满了返回 false。 */
    public static boolean learn(ItemStack stack, Spell spell) {
        if (knows(stack, spell)) {
            return false;
        }
        List<Entry> list = read(stack);
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            final int candidate = slot;
            if (list.stream().noneMatch(e -> e.slot() == candidate)) {
                list.add(new Entry(slot, spell, 1, 0));
                write(stack, list);
                return true;
            }
        }
        return false;
    }

    /** 加经验，够了就升级（可能一次连升），返回记录后的等级（找不到该槽位返回 0）。 */
    public static int addXp(ItemStack stack, int slot, int amount) {
        List<Entry> list = read(stack);
        for (int i = 0; i < list.size(); i++) {
            Entry e = list.get(i);
            if (e.slot() != slot) {
                continue;
            }
            int level = e.level();
            int xp = e.xp() + amount;
            while (level < e.spell().maxLevel()) {
                int need = e.spell().levelUpXp(level);
                if (xp < need) {
                    break;
                }
                xp -= need;
                level++;
            }
            if (level >= e.spell().maxLevel()) {
                xp = 0;
            }
            list.set(i, new Entry(e.slot(), e.spell(), level, xp));
            write(stack, list);
            return level;
        }
        return 0;
    }

    public static void write(ItemStack stack, List<Entry> list) {
        NbtList spells = new NbtList();
        for (Entry e : list) {
            NbtCompound c = new NbtCompound();
            c.putInt(K_SLOT, e.slot());
            c.putString(K_SPELL, e.spell().path());
            c.putInt(K_LEVEL, e.level());
            c.putInt(K_XP, e.xp());
            spells.add(c);
        }
        stack.getOrCreateNbt().put(KEY, spells);
    }
}
