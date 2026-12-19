package bck.xahz.fabricmc.demo.def.entity;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    /**
     * A 0.5-block cube, close to the size of a small magma cube (0.52 blocks).
     */
    public static final EntityType<QiEntity> QI = FabricEntityTypeBuilder
            .create(SpawnGroup.MISC, QiEntity::new)
            .dimensions(EntityDimensions.fixed(0.5F, 0.5F))
            .build();

    /** 风扇断电器的投掷物：小方块尺寸，扔出去砸人。 */
    public static final EntityType<MhcEntity> MHC = FabricEntityTypeBuilder
            .<MhcEntity>create(SpawnGroup.MISC, (type, world) -> new MhcEntity(type, world))
            .dimensions(EntityDimensions.fixed(0.25F, 0.25F))
            .build();

    /** 「桨借石」船：1.375 x 0.5625 与原版船同尺寸，跟踪距离也对齐。 */
    public static final EntityType<DriedStoneBoatEntity> DRIED_STONE_BOAT = FabricEntityTypeBuilder
            .<DriedStoneBoatEntity>create(SpawnGroup.MISC, (type, world) -> new DriedStoneBoatEntity(type, world))
            .dimensions(EntityDimensions.changing(1.375F, 0.5625F))
            .trackRangeBlocks(10)
            .build();

    private ModEntities() {
    }

    public static void init() {
        Registry.register(Registries.ENTITY_TYPE, XiaohezMod.id("qi"), QI);
        Registry.register(Registries.ENTITY_TYPE, XiaohezMod.id("mhc"), MHC);
        Registry.register(Registries.ENTITY_TYPE, XiaohezMod.id("dried_stone_boat"), DRIED_STONE_BOAT);
        FabricDefaultAttributeRegistry.register(QI, QiEntity.createQiAttributes());
    }
}
