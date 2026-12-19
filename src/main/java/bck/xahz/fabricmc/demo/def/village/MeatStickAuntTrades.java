package bck.xahz.fabricmc.demo.def.village;

import bck.xahz.fabricmc.demo.def.item.ModItems;
import bck.xahz.fabricmc.demo.def.item.SausageItem;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.VillagerProfession;

/**
 * 肉棒阿姨的交易表。
 *
 * <p>原版把每个职业的交易放进 {@link TradeOffers#PROFESSION_TO_LEVELED_TRADE}（键是职业，
 * 值是「等级 -> 交易工厂数组」），并且 {@code VillagerEntity#fillRecipes} 每级只会从这个数组里
 * 随机挑 2 个。原版的 {@code SellItemFactory} 是包私有类，模组用不了，所以这里自己实现公开接口
 * {@link TradeOffers.Factory}：一是价格可以按区间随机，二是可以把候选数组压成两个元素，
 * 让「香肠」这个特色交易必定出现，三是卖出的香肠带「和村民等级一致」的制作熟练度。
 */
public final class MeatStickAuntTrades {
    /** 特色交易的香肠价格区间（绿宝石）。 */
    private static final int SAUSAGE_MIN_PRICE = 2;
    private static final int SAUSAGE_MAX_PRICE = 4;

    private MeatStickAuntTrades() {
    }

    public static void register(VillagerProfession profession) {
        // 一级就有两个位置：第一个固定卖香肠（价格 2~4 个绿宝石），
        // 第二个在糖 / 水瓶 / 生鸡肉 / 收购生鸡肉里随机出一种，这样五级下来杂货种类也够看。
        TradeOffers.Factory[] trades = {
                new SellSausage(SAUSAGE_MIN_PRICE, SAUSAGE_MAX_PRICE, 12, 2),
                new RandomOf(
                        new SellToPlayer(new ItemStack(Items.SUGAR, 3), 1, 1, 16, 1),
                        new SellToPlayer(PotionUtil.setPotion(new ItemStack(Items.POTION), Potions.WATER), 1, 1, 16, 1),
                        new SellToPlayer(new ItemStack(Items.CHICKEN, 2), 1, 1, 16, 1),
                        new BuyFromPlayer(Items.CHICKEN, 3, 16, 2))
        };
        Int2ObjectMap<TradeOffers.Factory[]> byLevel = new Int2ObjectOpenHashMap<>();
        for (int level = 1; level <= 5; level++) {
            byLevel.put(level, trades);
        }
        TradeOffers.PROFESSION_TO_LEVELED_TRADE.put(profession, byLevel);
    }

    /** 卖香肠：卖出的那根熟练度跟村民等级一致（1 级村民给 1 级香肠……5 级给 5 级香肠）。 */
    private record SellSausage(int minPrice, int maxPrice, int maxUses, int experience) implements TradeOffers.Factory {
        @Override
        public TradeOffer create(Entity entity, Random random) {
            int price = this.minPrice >= this.maxPrice
                    ? this.minPrice
                    : this.minPrice + random.nextInt(this.maxPrice - this.minPrice + 1);
            int level = entity instanceof VillagerEntity villager ? villager.getVillagerData().getLevel() : 1;
            ItemStack sausage = SausageItem.withProficiency(new ItemStack(ModItems.SAUSAGE), level);
            return new TradeOffer(
                    new ItemStack(Items.EMERALD, price),
                    sausage,
                    this.maxUses,
                    this.experience,
                    0.05F);
        }
    }

    /** 村民卖东西给玩家，价格在 [minPrice, maxPrice] 之间随机。 */
    private record SellToPlayer(ItemStack sellStack, int minPrice, int maxPrice, int maxUses, int experience)
            implements TradeOffers.Factory {
        @Override
        public TradeOffer create(Entity entity, Random random) {
            int price = this.minPrice >= this.maxPrice
                    ? this.minPrice
                    : this.minPrice + random.nextInt(this.maxPrice - this.minPrice + 1);
            return new TradeOffer(
                    new ItemStack(Items.EMERALD, price),
                    this.sellStack.copy(),
                    this.maxUses,
                    this.experience,
                    0.05F);
        }
    }

    /** 玩家拿 {@code count} 个物品换 1 个绿宝石。 */
    private record BuyFromPlayer(Item item, int count, int maxUses, int experience) implements TradeOffers.Factory {
        @Override
        public TradeOffer create(Entity entity, Random random) {
            return new TradeOffer(
                    new ItemStack(this.item, this.count),
                    new ItemStack(Items.EMERALD),
                    this.maxUses,
                    this.experience,
                    0.05F);
        }
    }

    /** 从若干个候选交易里随机选一个，让同一个交易位每次开出来的杂货不一样。 */
    private static final class RandomOf implements TradeOffers.Factory {
        private final TradeOffers.Factory[] candidates;

        RandomOf(TradeOffers.Factory... candidates) {
            this.candidates = candidates;
        }

        @Override
        public TradeOffer create(Entity entity, Random random) {
            return this.candidates[random.nextInt(this.candidates.length)].create(entity, random);
        }
    }
}
