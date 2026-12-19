package bck.xahz.fabricmc.demo.def.entity;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 「被玩家驯服」的生物标记，由 {@link bck.xahz.fabricmc.demo.def.mixin.MobEntityMixin} 实装。
 *
 * <p>状态直接存进实体 NBT（{@code XiaohezTamed} / {@code XiaohezOwner}），所以重启服务器、
 * 切换区块之后仍然记得主人是谁，不依赖任何静态缓存。</p>
 */
public interface TamedMob {
    /** 是否已经被驯服。 */
    boolean xiaohez$isTamed();

    /** 主人的 UUID，未驯服时为 null。 */
    @Nullable
    UUID xiaohez$getOwnerUuid();

    /** 这个实体是不是 {@code entity} 的。 */
    boolean xiaohez$isOwnedBy(@Nullable Object entity);

    /** 记下主人并进入已驯服状态。 */
    void xiaohez$setTamed(@Nullable UUID owner);
}
