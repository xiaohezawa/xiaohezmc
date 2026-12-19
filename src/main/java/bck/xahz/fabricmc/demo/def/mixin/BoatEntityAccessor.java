package bck.xahz.fabricmc.demo.def.mixin;

import net.minecraft.entity.vehicle.BoatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 拿到原版船私有字段 {@code ticksUnderwater}（水下 tick 计数，到 60 就会把乘客全踢下去）。 */
@Mixin(BoatEntity.class)
public interface BoatEntityAccessor {
    @Accessor("ticksUnderwater")
    void xiaohez$setTicksUnderwater(float ticks);
}
