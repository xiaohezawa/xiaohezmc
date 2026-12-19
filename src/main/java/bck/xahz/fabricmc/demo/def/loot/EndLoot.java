package bck.xahz.fabricmc.demo.def.loot;

import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.entry.LootPoolEntry;
import net.minecraft.loot.function.SetNbtLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;

/**
 * 末地专属掉落：末地城宝箱里多两本末地法术的魔法书。
 *
 * <p>没有走「整份覆盖原版 loot table」那套（那样会把末地城原有的战利品挤掉），
 * 而是用 Fabric 的 {@link LootTableEvents#MODIFY} 往 {@code minecraft:chests/end_city_treasure}
 * 里追加一个独立池子：50% 概率滚一次，滚中就在两本书里挑一本。
 * 这样书只在末地城出现，原版战利品一件不少。</p>
 */
public final class EndLoot {
    /** 末地城宝箱的原版 id。 */
    private static final Identifier END_CITY_TREASURE = new Identifier("minecraft", "chests/end_city_treasure");

    /** 这个池子出现一次的概率。 */
    private static final float CHANCE = 0.5F;

    private EndLoot() {
    }

    /** 和配方 JSON 里写的 NBT 完全一致：{Spell:"<path>",Level:1}。 */
    private static NbtCompound bookNbt(String spell) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Spell", spell);
        nbt.putInt("Level", 1);
        return nbt;
    }

    public static void init() {
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
            // 只改原版自带的表，数据包自带的同名表不碰。
            if (!source.isBuiltin() || !END_CITY_TREASURE.equals(id)) {
                return;
            }
            LootPool.Builder pool = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1.0F))
                    .conditionally(RandomChanceLootCondition.builder(CHANCE));
            pool.with(bookEntry("enderstep"));
            pool.with(bookEntry("voidgaze"));
            tableBuilder.pool(pool);
        });
    }

    /** 一本指定法术的魔法书，权重与其它稀有魔法书一致。 */
    private static LootPoolEntry.Builder<?> bookEntry(String spell) {
        return ItemEntry.builder(ModItems.MAGIC_BOOK)
                .weight(1)
                .apply(SetNbtLootFunction.builder(bookNbt(spell)));
    }
}