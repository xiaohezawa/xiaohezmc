package bck.xahz.fabricmc.demo.def.entity;

import bck.xahz.fabricmc.demo.def.item.ModItems;
import bck.xahz.fabricmc.demo.def.mixin.BoatEntityAccessor;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.Item;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 「桨借石」船：整条船是石头做的，所以它不会浮着——放水里会一路沉到底；
 * 但石头不怕烧，所以它能在岩浆上正常开（岩浆对它来说就是「水面」）。
 *
 * <p>机制全部继承原版 {@link BoatEntity}（划桨、动画、上下船、碰撞），只动四处：</p>
 * <ol>
 *   <li>原版船「一碰到水面就被摆回水面上」的那一步（{@code updateVelocity} 里的 setPosition）
 *       由 {@code BoatEntityMixin} 对这只船跳过，于是重力真的把它往下带；
 *       但进水以外的流体（岩浆）不跳过，这样它才能像木船一样骑在岩浆液面上。</li>
 *   <li>光靠原版浮力还不够：船停在液面上时浮力约 0.046、重力 0.04，净浮力是往上的，
 *       所以 {@link #tick()} 里再持续给一点向下的加速度，石头船才会真的沉下去。</li>
 *   <li>原版船潜在水下 60 tick 会把乘客全踢下去，这里每 tick 把
 *       {@code ticksUnderwater} 归零，潜多久都不踢人——「坐在上面不会窒息」的一半在这里，
 *       另一半是 {@code WaterproofEvents} 每 tick 把氧气补满。</li>
 *   <li>石头不怕岩浆：{@link #isFireImmune()} 恒为 true，岩浆烧不掉它也伤不了它。
 *       船上的乘客由 {@code EntityMixin} 一起保住。</li>
 * </ol>
 *
 * <p>水下视野更清晰是客户端的事，见 {@code BackgroundRendererMixin}。
 * 岩浆里能当船开，靠的是 {@code BoatEntityMixin} 把「岩浆」当成「水」来判定浮力与液面。</p>
 */
public class DriedStoneBoatEntity extends BoatEntity {
    /** 泡在水里时每 tick 额外获得的向下加速度（格/tick²）。
     *  必须大于原版液面上的净浮力（约 0.006），否则船会一直浮在表面。 */
    private static final double SINK_ACCEL = 0.08D;

    /** 下沉速度上限（格/tick），约 4 格/秒。不设上限的话原版衰减会把它叠到几十格每秒。 */
    private static final double MAX_SINK_SPEED = 0.20D;

    public DriedStoneBoatEntity(EntityType<? extends BoatEntity> type, World world) {
        super(type, world);
    }

    @Override
    public void tick() {
        BoatEntityAccessor accessor = (BoatEntityAccessor) (Object) this;
        accessor.xiaohez$setTicksUnderwater(0.0F);
        super.tick();
        accessor.xiaohez$setTicksUnderwater(0.0F);

        // 石头比水重：泡在水里就一直往下压，压到整条船没入水中，之后原版的 UNDER_WATER 分支会接着往下带。
        // 岩浆里不压——岩浆上要像木船一样浮着开。
        if (!this.isInLava() && this.isTouchingWater()) {
            Vec3d velocity = this.getVelocity();
            if (velocity.y > -MAX_SINK_SPEED) {
                this.setVelocity(velocity.x, Math.max(velocity.y - SINK_ACCEL, -MAX_SINK_SPEED), velocity.z);
            }
        }
    }

    /** 石头不怕岩浆：岩浆既点不着它也烧不坏它。 */
    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public Item asItem() {
        return ModItems.DRIED_STONE_BOAT;
    }
}