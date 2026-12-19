package bck.xahz.fabricmc.demo.def.village;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.VillagerProfession;

import java.util.List;

/**
 * 村民互市：闲逛的村民有概率被另一个村民吸引，两人停下来，
 * 买家丢出几颗绿宝石，卖家丢出一件符合自己职业的货物。
 *
 * <p>继承原版 {@link Goal}，只实现「什么时候开始、怎么演、什么时候结束」，不碰原版逻辑。</p>
 */
public class VillagerBarterGoal extends Goal {
    /** 寻找交易对象的半径。 */
    private static final double PARTNER_RANGE = 8.0D;

    /** 买家丢出的绿宝石数量范围。 */
    private static final int MIN_EMERALDS = 1;
    private static final int MAX_EMERALDS = 5;

    private final VillagerEntity buyer;
    private VillagerEntity seller;
    private int ticksLeft;
    private boolean paid;

    public VillagerBarterGoal(VillagerEntity buyer) {
        this.buyer = buyer;
    }

    @Override
    public boolean canStart() {
        VillagerBarter.tickCooldowns();

        if (VillagerBarter.isBusyOrScared(buyer) || VillagerBarter.isOnCooldown(buyer)) {
            return false;
        }
        // 闲逛：正在走路或者有别的急事就不打扰。
        if (buyer.getNavigation().isFollowingPath() || buyer.isSleeping()) {
            return false;
        }
        if (buyer.getRandom().nextFloat() > VillagerBarter.ATTRACT_CHANCE) {
            return false;
        }

        Box box = buyer.getBoundingBox().expand(PARTNER_RANGE);
        List<VillagerEntity> candidates = buyer.getWorld().getEntitiesByClass(VillagerEntity.class, box,
                other -> other != buyer
                        && other.isAlive()
                        && !other.isSleeping()
                        && !VillagerBarter.isBusyOrScared(other)
                        && !VillagerBarter.isNitwit(other)
                        && hasGoods(other));
        if (candidates.isEmpty()) {
            return false;
        }
        seller = candidates.get(buyer.getRandom().nextInt(candidates.size()));
        return true;
    }

    @Override
    public void start() {
        ticksLeft = VillagerBarter.TRADE_TICKS;
        paid = false;
        buyer.getNavigation().stop();
        seller.getNavigation().stop();
        buyer.getLookControl().lookAt(seller, 30.0F, 30.0F);
        seller.getLookControl().lookAt(buyer, 30.0F, 30.0F);
    }

    @Override
    public boolean shouldContinue() {
        return ticksLeft > 0
                && seller != null
                && seller.isAlive()
                && !VillagerBarter.isBusyOrScared(buyer);
    }

    @Override
    public void tick() {
        ticksLeft--;
        if (seller == null) {
            return;
        }
        buyer.getNavigation().stop();
        seller.getNavigation().stop();
        buyer.getLookControl().lookAt(seller, 30.0F, 30.0F);
        seller.getLookControl().lookAt(buyer, 30.0F, 30.0F);
        if (!paid && ticksLeft <= VillagerBarter.TRADE_TICKS - 20) {
            paid = true;
            tossEmeralds();
            tossGoods();
        }
    }

    @Override
    public void stop() {
        if (buyer != null) {
            VillagerBarter.setCooldown(buyer);
        }
        seller = null;
    }

    /** 买家丢绿宝石。 */
    private void tossEmeralds() {
        int amount = MIN_EMERALDS + buyer.getRandom().nextInt(MAX_EMERALDS - MIN_EMERALDS + 1);
        toss(buyer, new ItemStack(Items.EMERALD, amount));
    }

    /** 卖家丢一件自己职业的货物。 */
    private void tossGoods() {
        ItemStack goods = pickProfessionGoods(seller);
        if (!goods.isEmpty()) {
            toss(seller, goods);
        }
    }

    /** 从这名村民职业的交易表里随机挑一件他本来就会卖的货物。 */
    public static ItemStack pickProfessionGoods(VillagerEntity villager) {
        VillagerProfession profession = villager.getVillagerData().getProfession();
        Int2ObjectMap<TradeOffers.Factory[]> tiers = TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(profession);
        if (tiers == null || tiers.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int level = Math.max(1, Math.min(5, villager.getVillagerData().getLevel()));
        TradeOffers.Factory[] pool = tiers.get(level);
        if (pool == null || pool.length == 0) {
            return ItemStack.EMPTY;
        }
        TradeOffers.Factory factory = pool[villager.getRandom().nextInt(pool.length)];
        TradeOffer offer = factory.create(villager, villager.getRandom());
        if (offer == null) {
            return ItemStack.EMPTY;
        }
        ItemStack sell = offer.getSellItem().copy();
        sell.setCount(1);
        return sell;
    }

    private static boolean hasGoods(VillagerEntity villager) {
        return !pickProfessionGoods(villager).isEmpty();
    }

    /** 往对方的方向丢东西。 */
    private static void toss(VillagerEntity from, ItemStack stack) {
        if (from.getWorld() instanceof ServerWorld world) {
            ItemEntity item = new ItemEntity(world,
                    from.getX(), from.getY() + 1.2D, from.getZ(), stack);
            Vec3d facing = from.getRotationVec(1.0F);
            item.setVelocity(facing.x * 0.2D, 0.25D, facing.z * 0.2D);
            item.setPickupDelay(20);
            world.spawnEntity(item);
        }
    }
}
