package bck.xahz.fabricmc.demo.def.funny;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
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
 * 一个「只有整蛊模式开着才成立」的战利品条件。
 *
 * <p>整蛊箱子池是提前挂在战利品表上的，但每次开箱都会重新判定这个条件，
 * 所以关掉整蛊模式时它与不存在完全等价，不会影响正常掉落。</p>
 */
public final class FunnyLootCondition implements LootCondition {
    public static final FunnyLootCondition INSTANCE = new FunnyLootCondition();
    public static final Builder BUILDER = FunnyLootCondition::new;

    private static final JsonSerializer<FunnyLootCondition> SERIALIZER = new JsonSerializer<>() {
        @Override
        public void toJson(JsonObject json, FunnyLootCondition object, JsonSerializationContext context) {
            // 无参数
        }

        @Override
        public FunnyLootCondition fromJson(JsonObject json, JsonDeserializationContext context) {
            return INSTANCE;
        }
    };

    private static LootConditionType type;

    private FunnyLootCondition() {
    }

    public static void register() {
        type = Registry.register(Registries.LOOT_CONDITION_TYPE, XiaohezMod.id("funny_on"),
                new LootConditionType(SERIALIZER));
    }

    @Override
    public LootConditionType getType() {
        return type;
    }

    @Override
    public boolean test(LootContext context) {
        return FunnyMode.isOn();
    }
}
