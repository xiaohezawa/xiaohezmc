package bck.xahz.fabricmc.demo.def.mixin;

import bck.xahz.fabricmc.demo.def.entity.TamedMob;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 给所有生物加一份「被驯服」的存档字段（{@link TamedMob}）。
 *
 * <p>只加两个 NBT 键、并且只有被驯服过的生物才写，所以对没参与这套玩法的生物没有任何行为影响。
 * 真正用到它的是末影人（见 {@code enderman.EndermanTaming}）。</p>
 */
@Mixin(MobEntity.class)
public abstract class MobEntityMixin implements TamedMob {
    @Unique
    private static final String XIAOHEZ_TAMED_KEY = "XiaohezTamed";
    @Unique
    private static final String XIAOHEZ_OWNER_KEY = "XiaohezOwner";

    @Unique
    private boolean xiaohez$tamed;

    @Unique
    @Nullable
    private UUID xiaohez$owner;

    @Override
    public boolean xiaohez$isTamed() {
        return xiaohez$tamed;
    }

    @Override
    @Nullable
    public UUID xiaohez$getOwnerUuid() {
        return xiaohez$owner;
    }

    @Override
    public boolean xiaohez$isOwnedBy(@Nullable Object entity) {
        return xiaohez$tamed && xiaohez$owner != null && entity instanceof Entity other
                && xiaohez$owner.equals(other.getUuid());
    }

    @Override
    public void xiaohez$setTamed(@Nullable UUID owner) {
        xiaohez$tamed = true;
        xiaohez$owner = owner;
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void xiaohez$writeTamed(NbtCompound nbt, CallbackInfo ci) {
        if (!xiaohez$tamed) {
            return;
        }
        nbt.putBoolean(XIAOHEZ_TAMED_KEY, true);
        if (xiaohez$owner != null) {
            nbt.putUuid(XIAOHEZ_OWNER_KEY, xiaohez$owner);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void xiaohez$readTamed(NbtCompound nbt, CallbackInfo ci) {
        if (!nbt.getBoolean(XIAOHEZ_TAMED_KEY)) {
            return;
        }
        xiaohez$tamed = true;
        if (nbt.containsUuid(XIAOHEZ_OWNER_KEY)) {
            xiaohez$owner = nbt.getUuid(XIAOHEZ_OWNER_KEY);
        }
    }

    /** 末影人被驯服后，连「把主人设成攻击目标」这一步都不允许发生。 */
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void xiaohez$blockOwnerAsTarget(@Nullable LivingEntity target, CallbackInfo ci) {
        if (target != null && xiaohez$isOwnedBy(target)) {
            ci.cancel();
        }
    }
}
