package bck.xahz.fabricmc.demo.def.mixin;

import bck.xahz.fabricmc.demo.def.entity.DriedStoneBoatEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 坐在「桨借石」船上的人不会被岩浆点着。
 *
 * <p>石头船能在岩浆上开，但玩家的碰撞箱比船高，坐在上面时下半身本来就在岩浆里：
 * 原版 {@code Entity.baseTick} 每 tick 都会对「在岩浆里的实体」调
 * {@link Entity#setOnFireFromLava()}，而它做两件事——{@code setOnFireFor(15)} 和
 * <b>每次 4 点岩浆伤害</b>。光把火焰 tick 清零是不够的（伤害已经结算了），
 * 所以这里在 {@code HEAD} 直接取消：只要乘客正坐在石头船上，这次点火与伤害都不发生。</p>
 *
 * <p>判定放在乘客身上而不是船上，是因为船自己的 {@code isFireImmune()} 管不到乘客；
 * 反过来只认「载具是石头船」这一条，不需要玩家真的泡在岩浆里，逻辑单一、不会误伤别的情况。</p>
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "setOnFireFromLava", at = @At("HEAD"), cancellable = true)
    private void xiaohez$stoneBoatRiderIsLavaProof(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.getVehicle() instanceof DriedStoneBoatEntity) {
            ci.cancel();
        }
    }
}
