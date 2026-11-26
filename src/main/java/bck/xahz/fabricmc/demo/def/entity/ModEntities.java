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

    private ModEntities() {
    }

    public static void init() {
        Registry.register(Registries.ENTITY_TYPE, XiaohezMod.id("qi"), QI);
        FabricDefaultAttributeRegistry.register(QI, QiEntity.createQiAttributes());
    }
}
