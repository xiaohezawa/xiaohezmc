package bck.xahz.fabricmc.demo.def.mixin;

import bck.xahz.fabricmc.demo.def.entity.DriedStoneBoatEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 「桨借石」船的两条流体规则。原版这些判定全部写死在 {@link BoatEntity} 里，没有一个可覆写的钩子，
 * 所以只能在字节码层面按「是不是这只船」分流，原版木船一个字节都不受影响。
 *
 * <h2>一、让石头船真的会沉（水）</h2>
 * <p>原版 {@code updateVelocity} 里有一句：船刚从空中落到水面时，把它直接摆到水面上
 * （{@code setPosition(x, 水面高度 - 船高 + 0.101, z)}）并把竖直速度清零。就是这一句让木船永远浮着。
 * 石头船跳过它，重力就能把船压到水面以下。但岩浆不跳过——岩浆上要像木船一样骑在液面上开。</p>
 *
 * <h2>二、让石头船能在岩浆上开</h2>
 * <p>原版船的浮力、液面高度、水下判定到处都写死 {@code FluidTags.WATER}：
 * {@code checkBoatInWater}、{@code getWaterHeightBelow}、{@code getUnderWaterLocation}
 * 三个方法里都有一句 {@code fluidState.isIn(FluidTags.WATER)}。这里把它改成：
 * 对这只船来说，岩浆也算水。于是岩浆会像水一样给出液面高度与浮力，
 * 船就能正常浮在岩浆表面、正常划、正常转。</p>
 *
 * <p>注意 {@code method} 里必须逐个点名方法：只改这三个流体判定，别的 {@code isIn} 调用
 * （例如岩浆伤害相关）保持原样。</p>
 */
@Mixin(BoatEntity.class)
public abstract class BoatEntityMixin {
    @Redirect(
            method = "updateVelocity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/vehicle/BoatEntity;setPosition(DDD)V"))
    private void xiaohez$skipSurfaceClamp(BoatEntity boat, double x, double y, double z) {
        // 石头船在水里不吸附到水面（要沉）；在岩浆里照原版吸附到液面（要能开）。
        if (!(boat instanceof DriedStoneBoatEntity) || boat.isInLava()) {
            boat.setPosition(x, y, z);
        }
    }

    @Redirect(
            method = {
                    "checkBoatInWater",
                    "getWaterHeightBelow",
                    "getUnderWaterLocation"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/fluid/FluidState;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
    private boolean xiaohez$lavaCountsAsWater(FluidState state, TagKey<Fluid> tag) {
        // 这里不能像上面那样把船当成第一个参数接进来：被重定向的 isIn 调用是打在局部变量（FluidState）上的，
        // 不是打在 this 上，所以 Mixin 只允许 (FluidState, TagKey) 这个签名。this 直接从 mixin 本体拿。
        if ((Object) this instanceof DriedStoneBoatEntity && tag == FluidTags.WATER && state.isIn(FluidTags.LAVA)) {
            return true;
        }
        return state.isIn(tag);
    }
}