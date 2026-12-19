package bck.xahz.fabricmc.demo.def.world;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** 记下哪些人来过炽焰界：第一次来才补书，之后只补地面。存在主世界存档里，重启不丢。 */
public class VolandoVisits extends PersistentState {
    private static final String ID = "xiaohez_volando_visits";
    private static final String KEY = "Visited";

    private final Set<UUID> visited = new HashSet<>();

    public static VolandoVisits get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
                .getOrCreate(VolandoVisits::fromNbt, VolandoVisits::new, ID);
    }

    private static VolandoVisits fromNbt(NbtCompound nbt) {
        VolandoVisits state = new VolandoVisits();
        NbtList list = nbt.getList(KEY, NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            try {
                state.visited.add(UUID.fromString(list.getString(i)));
            } catch (IllegalArgumentException ignored) {
                // 坏数据就跳过，不影响别人
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (UUID uuid : visited) {
            list.add(NbtString.of(uuid.toString()));
        }
        nbt.put(KEY, list);
        return nbt;
    }

    public boolean has(UUID uuid) {
        return visited.contains(uuid);
    }

    public void mark(UUID uuid) {
        if (visited.add(uuid)) {
            markDirty();
        }
    }
}
