package bck.xahz.fabricmc.demo.def.funny;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.condition.LootConditionType;
import net.minecraft.loot.context.LootContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.JsonSerializer;

/**
 * 「这一箱要不要额外给一件真货」的战利品条件。
 *
 * <p>战利品表整体是启动时构建一次、之后不再重建的，所以权重、概率这类写进构建过程的东西
 * 改了配置也要重载才生效。这个条件把「百分比」留到每次开箱时才读取，因此
 * {@code /xhz config funny real_loot_weight} 改完马上生效。</p>
 */
public final class RealLootCondition implements LootCondition {
    public static final RealLootCondition INSTANCE = new RealLootCondition();
    public static final Builder BUILDER = RealLootCondition::new;

    private static final JsonSerializer<RealLootCondition> SERIALIZER = new JsonSerializer<>() {
        @Override
        public void toJson(JsonObject json, RealLootCondition object, JsonSerializationContext context) {
            // 无参数
        }

        @Override
        public RealLootCondition fromJson(JsonObject json, JsonDeserializationContext context) {
            return INSTANCE;
        }
    };

    private static LootConditionType type;

    private RealLootCondition() {
    }

    public static void register() {
        type = Registry.register(Registries.LOOT_CONDITION_TYPE, XiaohezMod.id("real_loot_chance"),
                new LootConditionType(SERIALIZER));
    }

    @Override
    public LootConditionType getType() {
        return type;
    }

    @Override
    public boolean test(LootContext context) {
        int percent = XiaohezConfig.funny().realLootWeight;
        return percent > 0 && context.getRandom().nextInt(100) < percent;
    }
}
