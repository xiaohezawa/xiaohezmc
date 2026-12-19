package bck.xahz.fabricmc.demo.def.village;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import com.google.common.collect.ImmutableSet;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;

/**
 * 自定义村民职业「肉棒阿姨」以及它的工作站点「香肠台」。
 *
 * <p>三块内容都用原版已有的类拼出来：
 * <ul>
 *   <li>工作站点类型直接用原版 record {@link PointOfInterestType}；</li>
 *   <li>职业用原版 record {@link VillagerProfession} 的公开构造器，贴上「可认领工作站点」判据
 *       {@link VillagerProfession#IS_ACQUIRABLE_JOB_SITE}；</li>
 *   <li>交易用自己实现的 {@link net.minecraft.village.TradeOffers.Factory} 填进原版交易表
 *       （见 {@link MeatStickAuntTrades}）。</li>
 * </ul>
 *
 * <p>要注意的一处原版细节：方块状态到 POI 类型的对应关系存在 {@link PointOfInterestTypes} 的私有静态表里，
 * 这张表在类初始化时就建好了，模组后来注册的 POI 不会自动进去，所以必须补上映射，
 * 否则服务器不认香肠台是工作站点。
 */
public final class ModVillagers {
    /** 香肠台对应的 POI 类型 id。 */
    public static final RegistryKey<PointOfInterestType> SAUSAGE_TABLE_POI =
            RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, XiaohezMod.id("sausage_table"));

    /** 肉棒阿姨：只在香肠台就职，工作音效借用原版屠夫。 */
    public static final VillagerProfession MEAT_STICK_AUNT = new VillagerProfession(
            "meat_stick_aunt",
            entry -> entry.matchesKey(SAUSAGE_TABLE_POI),
            VillagerProfession.IS_ACQUIRABLE_JOB_SITE,
            ImmutableSet.of(),
            ImmutableSet.of(),
            SoundEvents.ENTITY_VILLAGER_WORK_BUTCHER);

    private ModVillagers() {
    }

    public static void init() {
        ImmutableSet<BlockState> states = ImmutableSet.copyOf(ModBlocks.SAUSAGE_TABLE.getStateManager().getStates());
        Registry.register(Registries.POINT_OF_INTEREST_TYPE, SAUSAGE_TABLE_POI, new PointOfInterestType(states, 1, 1));
        bindPoiStates(Registries.POINT_OF_INTEREST_TYPE.entryOf(SAUSAGE_TABLE_POI), states);

        Registry.register(Registries.VILLAGER_PROFESSION, XiaohezMod.id("meat_stick_aunt"), MEAT_STICK_AUNT);
        MeatStickAuntTrades.register(MEAT_STICK_AUNT);
        XiaohezMod.LOGGER.info("Registered villager profession xiaohez:meat_stick_aunt with work station xiaohez:sausage_table.");
    }

    /**
     * 把「香肠台的方块状态 -> 香肠台 POI」补进原版 POI 映射表。
     * 找字段时按类型（Map）而不是按名字找，这样不需要关心混淆名。
     */
    private static void bindPoiStates(RegistryEntry<PointOfInterestType> entry, ImmutableSet<BlockState> states) {
        try {
            Field target = null;
            for (Field field : PointOfInterestTypes.class.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType())) {
                    target = field;
                    break;
                }
            }
            if (target == null) {
                throw new IllegalStateException("在 PointOfInterestTypes 里找不到 POI 映射表");
            }
            target.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<BlockState, RegistryEntry<PointOfInterestType>> map =
                    (Map<BlockState, RegistryEntry<PointOfInterestType>>) target.get(null);
            for (BlockState state : states) {
                map.put(state, entry);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("注册香肠台工作站点失败", e);
        }
    }
}
