package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 末地香肠：1 个烤肠 + 8 个末影珍珠，在香肠制作台合成，继承 {@link SausageItem}。
 *
 * <p>饱食度与熟练度分级那块全部沿用父类（基础 4 点 + 熟练度补的饱食度、4/5 级的生命回复与抗性），
 * 这里只加「末地味」：吃完有一次末影人式的随机传送，外加 90 秒夜视、20 秒抗性提升 II 与
 * 20 秒缓慢坠落。传送只在找得到安全落点时发生（脚下有方块、上面两格空气），
 * 找不到就只给 buff，不会把人扔进末地的虚空里。</p>
 */
public class EndSausageItem extends SausageItem {
    /** 固定 6 点饱食度，和末地合金肠一档。 */
    public static final FoodComponent END_SAUSAGE_FOOD = new FoodComponent.Builder()
            .hunger(6)
            .saturationModifier(SAUSAGE_SATURATION)
            .meat()
            .alwaysEdible()
            .build();

    /** 夜视 90 秒。 */
    private static final int NIGHT_VISION_TICKS = 90 * 20;

    /** 抗性提升与缓慢坠落各 20 秒。 */
    private static final int BUFF_TICKS = 20 * 20;

    /** 随机传送的最近、最远距离。 */
    private static final double MIN_TELEPORT = 4.0D;
    private static final double MAX_TELEPORT = 8.0D;

    /** 找落点的最大尝试次数。 */
    private static final int TELEPORT_TRIES = 24;

    /** 落点允许的纵向搜索范围。 */
    private static final int LANDING_SEARCH = 4;

    public EndSausageItem(Settings settings) {
        super(settings);
    }

    /** 固定名字，不带熟练度后缀。 */
    @Override
    public Text getName(ItemStack stack) {
        return Text.translatable(this.getTranslationKey());
    }

    /** 末地物品，一直带附魔光效。 */
    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        // 先走父类：原版进食结算 + 熟练度补的饱食度 + 4/5 级的生命回复与抗性。
        ItemStack result = super.finishUsing(stack, world, user);
        if (world.isClient() || !(user instanceof ServerPlayerEntity player)) {
            return result;
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, BUFF_TICKS, 1));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, BUFF_TICKS, 0));
        tryEnderTeleport(player);
        return result;
    }

    /** 随机方向 4~8 格，找到安全落点就传送；全都找不到就什么都不做（buff 照旧）。 */
    private static void tryEnderTeleport(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        for (int attempt = 0; attempt < TELEPORT_TRIES; attempt++) {
            double angle = world.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = MIN_TELEPORT + world.getRandom().nextDouble() * (MAX_TELEPORT - MIN_TELEPORT);
            double x = player.getX() + Math.cos(angle) * distance;
            double z = player.getZ() + Math.sin(angle) * distance;
            Vec3d landing = findLanding(world, x, player.getY(), z);
            if (landing == null) {
                continue;
            }
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
            player.teleport(world, landing.x, landing.y, landing.z, player.getYaw(), player.getPitch());
            player.fallDistance = 0.0F;
            world.playSound(null, landing.x, landing.y, landing.z,
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
            return;
        }
    }

    /** 从当前位置上下各找 4 格，返回第一个「脚下有方块、头和脚都是空气」的站立点。 */
    private static Vec3d findLanding(ServerWorld world, double x, double y, double z) {
        BlockPos center = BlockPos.ofFloored(x, y, z);
        for (int offset = 0; offset <= LANDING_SEARCH; offset++) {
            for (int sign = 1; sign >= -1; sign -= 2) {
                if (offset == 0 && sign < 0) {
                    continue;
                }
                BlockPos feet = center.up(offset * sign);
                if (!world.getBlockState(feet).isAir() || !world.getBlockState(feet.up()).isAir()) {
                    continue;
                }
                if (world.getBlockState(feet.down()).isAir()) {
                    continue;
                }
                return new Vec3d(x, feet.getY(), z);
            }
        }
        return null;
    }
}