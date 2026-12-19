package bck.xahz.fabricmc.demo.def.wand;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;

import bck.xahz.fabricmc.demo.def.network.ModPackets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 玩家魔力：服务端权威，变化后同步给客户端显示。
 * 上限与回复间隔都读配置（magic.mana_max / magic.mana_regen_ticks），
 * {@code /xhz config magic mana_max 200} 这类改动立刻生效。
 */
public final class ManaManager {
    /** 魔力上限。 */
    public static int max() {
        return XiaohezConfig.magic().manaMax;
    }

    /** 每隔多少 tick 回 1 点。 */
    public static int regenIntervalTicks() {
        return XiaohezConfig.magic().manaRegenTicks;
    }

    private static final Map<UUID, Integer> MANA = new ConcurrentHashMap<>();
    private static int counter;

    private ManaManager() {
    }

    public static int get(ServerPlayerEntity player) {
        return MANA.getOrDefault(player.getUuid(), max());
    }

    public static boolean has(ServerPlayerEntity player, int cost) {
        return get(player) >= cost;
    }

    public static void spend(ServerPlayerEntity player, int cost) {
        set(player, get(player) - cost);
    }

    public static void set(ServerPlayerEntity player, int value) {
        int clamped = Math.max(0, Math.min(max(), value));
        MANA.put(player.getUuid(), clamped);
        ModPackets.sendMana(player, clamped);
    }

    public static void forget(ServerPlayerEntity player) {
        MANA.remove(player.getUuid());
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++counter < regenIntervalTicks()) {
                return;
            }
            counter = 0;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                int current = get(player);
                if (current < max()) {
                    int gain = 1;
                    if (player.hasStatusEffect(bck.xahz.fabricmc.demo.def.effect.ModEffects.SPELL_POWER)) {
                        gain += XiaohezConfig.magic().spellPowerManaBonus;
                    }
                    set(player, current + gain);
                }
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> set(handler.getPlayer(), max()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forget(handler.getPlayer()));
    }
}
