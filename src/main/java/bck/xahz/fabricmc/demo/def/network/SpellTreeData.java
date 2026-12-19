package bck.xahz.fabricmc.demo.def.network;

import bck.xahz.fabricmc.demo.def.wand.ModSpells;
import bck.xahz.fabricmc.demo.def.wand.Spell;
import bck.xahz.fabricmc.demo.def.wand.WandSpells;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.List;

/** 技能树要显示的全部数据：一根法杖上每个法术的等级、经验，以及解锁/未解锁状态。 */
public final class SpellTreeData {
    /** 一个法术节点。known=false 表示这根法杖上还没有它（名字显示成「？？？」）。 */
    public record Entry(String path, boolean known, int level, int xp, int needXp, int maxLevel,
                        boolean hasPrereq, String prereqPath, int prereqLevel, boolean unlocked) {
    }

    public final String wandItemId;
    public final List<Entry> entries;

    public SpellTreeData(String wandItemId, List<Entry> entries) {
        this.wandItemId = wandItemId;
        this.entries = entries;
    }

    public static SpellTreeData of(ItemStack wand) {
        List<WandSpells.Entry> learned = WandSpells.read(wand);
        List<Entry> list = new ArrayList<>();
        for (Spell spell : ModSpells.all()) {
            WandSpells.Entry found = learned.stream().filter(e -> e.spell() == spell).findFirst().orElse(null);
            boolean known = found != null;
            list.add(new Entry(
                    spell.path(),
                    known,
                    known ? found.level() : 0,
                    known ? found.xp() : 0,
                    known ? found.xpToNext() : spell.levelUpXp(1),
                    spell.maxLevel(),
                    spell.hasPrerequisite(),
                    spell.prerequisite() == null ? "" : spell.prerequisite().path(),
                    spell.prerequisiteLevel(),
                    spell.isUnlocked(wand)));
        }
        String id = wand.isEmpty() ? "minecraft:air" : Registries.ITEM.getId(wand.getItem()).toString();
        return new SpellTreeData(id, list);
    }

    public void write(PacketByteBuf buf) {
        buf.writeString(this.wandItemId);
        buf.writeVarInt(this.entries.size());
        for (Entry e : this.entries) {
            buf.writeString(e.path());
            buf.writeBoolean(e.known());
            buf.writeVarInt(e.level());
            buf.writeVarInt(e.xp());
            buf.writeVarInt(e.needXp());
            buf.writeVarInt(e.maxLevel());
            buf.writeBoolean(e.hasPrereq());
            buf.writeString(e.prereqPath());
            buf.writeVarInt(e.prereqLevel());
            buf.writeBoolean(e.unlocked());
        }
    }

    public static SpellTreeData read(PacketByteBuf buf) {
        String wand = buf.readString();
        int size = buf.readVarInt();
        List<Entry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(new Entry(buf.readString(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readString(),
                    buf.readVarInt(), buf.readBoolean()));
        }
        return new SpellTreeData(wand, list);
    }
}
