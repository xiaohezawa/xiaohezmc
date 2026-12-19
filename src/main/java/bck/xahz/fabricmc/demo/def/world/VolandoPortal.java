package bck.xahz.fabricmc.demo.def.world;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 炽焰界传送门：开门、碎门、进出。
 *
 * <p>门框 = 岩浆块围出的 3×3 空腔（左右上三边必须岩浆块，<b>底边可以是任意实心方块</b>——
 * 直接搭在地上的门也算，这是 6.1.2 修的坑）。朝空腔里打火焰弹（含「灼烧」的小火球）
 * 或拿火焰弹右键门框即可点着，空腔填成 {@code xiaohez:volando_portal}。</p>
 */
public final class VolandoPortal {
    private static final Logger LOGGER = LoggerFactory.getLogger("xiaohez/portal");

    /** 同一个人 3 秒内只传一次，免得在门里来回弹。 */
    private static final int COOLDOWN_TICKS = 60;
    /** 找框的时候往四周看几格。 */
    private static final int SCAN_RADIUS = 3;
    private static final Direction.Axis[] AXES = {Direction.Axis.X, Direction.Axis.Z};

    private static final Map<UUID, Long> LAST_USE = new HashMap<>();
    private static final Map<UUID, BlockPos> RETURN = new HashMap<>();

    private VolandoPortal() {
    }

    public static void init() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient) {
                return ActionResult.PASS;
            }
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.FIRE_CHARGE)) {
                return ActionResult.PASS;
            }
            try {
                BlockPos target = hitResult.getBlockPos().offset(hitResult.getSide());
                if (!open(world, target) && !open(world, hitResult.getBlockPos())) {
                    return ActionResult.PASS;
                }
                world.playSound(null, target, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 1.0F, 1.0F);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                return ActionResult.SUCCESS;
            } catch (Exception e) {
                LOGGER.warn("点火失败", e);
                return ActionResult.PASS;
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(VolandoPortal::scanFireballs);
        // 门框被挖掉一块 -> 门跟着碎。放在这里而不是方块自己的邻居判定里，
        // 免得区块没加载时读到空气把门误删（6.1.1 就是被这个坑掉的）。
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
            if (world.isClient || !state.isOf(Blocks.MAGMA_BLOCK)) {
                return;
            }
            try {
                collapseAround(world, pos);
            } catch (Exception e) {
                LOGGER.warn("拆门框时出错", e);
            }
        });
    }

    /** 小火球、大火球飞过门框就点火。每 2 tick 扫一次，火球本来就没几个。 */
    private static void scanFireballs(ServerWorld world) {
        try {
            if (world.getRegistryKey().equals(VolandoGeneration.VOLANDO_KEY) || world.getTime() % 2L != 0L) {
                return;
            }
            List<Entity> hits = null;
            for (Entity entity : world.iterateEntities()) {
                if (entity instanceof SmallFireballEntity || entity instanceof FireballEntity) {
                    if (open(world, entity.getBlockPos())) {
                        if (hits == null) {
                            hits = new ArrayList<>();
                        }
                        hits.add(entity);
                    }
                }
            }
            if (hits == null) {
                return;
            }
            for (Entity entity : hits) {
                BlockPos pos = entity.getBlockPos();
                world.playSound(null, pos, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, 1.0F, 1.0F);
                entity.discard();
            }
        } catch (Exception e) {
            LOGGER.warn("扫描火焰弹时出错", e);
        }
    }

    /** 门框碎了一块：把周围 5×5×5 里已经不在合法门框里的门方块清掉。 */
    private static void collapseAround(World world, BlockPos center) {
        List<BlockPos> broken = new ArrayList<>();
        for (BlockPos p : BlockPos.iterate(center.add(-2, -2, -2), center.add(2, 2, 2))) {
            if (world.getBlockState(p).isOf(ModBlocks.VOLANDO_PORTAL) && !frameContains(world, p)) {
                broken.add(p.toImmutable());
            }
        }
        for (BlockPos p : broken) {
            world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
    }

    /** 在 pos 附近找有没有门框，找到了就把 3×3 空腔填成传送门。 */
    public static boolean open(World world, BlockPos pos) {
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -SCAN_RADIUS; dy <= SCAN_RADIUS; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos corner = pos.add(dx, dy, dz);
                    for (Direction.Axis axis : AXES) {
                        List<BlockPos> interior = frameAt(world, corner, axis);
                        if (interior == null) {
                            continue;
                        }
                        boolean changed = false;
                        for (BlockPos ipos : interior) {
                            if (!world.getBlockState(ipos).isOf(ModBlocks.VOLANDO_PORTAL)) {
                                world.setBlockState(ipos, ModBlocks.VOLANDO_PORTAL.getDefaultState()
                                        .with(NetherPortalBlock.AXIS, axis), Block.NOTIFY_ALL);
                                changed = true;
                            }
                        }
                        if (changed) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** pos 是不是在某个合法门框的空腔里（门方块自检用，防止门把自己拆了）。 */
    public static boolean frameContains(World world, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos corner = pos.add(dx, dy, dz);
                    for (Direction.Axis axis : AXES) {
                        if (frameCovers(frameAt(world, corner, axis), pos)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean frameCovers(List<BlockPos> interior, BlockPos pos) {
        return interior != null && interior.contains(pos);
    }

    /**
     * 以 corner 为空腔左下角，看 3×3 空腔 + 外圈是否成立。
     *
     * <p>左、右、上三边必须是岩浆块；底下那一条只要不是空气/液体就行，
     * 这样「直接搭在地上的门」也能点着。</p>
     *
     * @return 9 个空腔方块坐标；框不成立返回 null
     */
    private static List<BlockPos> frameAt(World world, BlockPos corner, Direction.Axis axis) {
        List<BlockPos> interior = new ArrayList<>(9);
        for (int i = -1; i <= 3; i++) {
            for (int j = -1; j <= 3; j++) {
                // 平面朝向：axis=Z 是竖直的 Y-Z 面（薄在 X），axis=X 是竖直的 X-Y 面（薄在 Z）。
                // i 永远走竖直方向（Y），j 走门的横向，所以 axis=X 时坐标是 (j, 0, i)。
                // 原来写成 (i, 0, j)：x 拿到 i、z 拿到 j、y 拿 0，等于在检查一个水平面，
                // 朝南北开的门永远匹配不上，法术把火球打进门里也点不着，就是被这一句挡掉的。
                BlockPos p = axis == Direction.Axis.Z ? corner.add(0, i, j) : corner.add(j, i, 0);
                boolean border = i == -1 || i == 3 || j == -1 || j == 3;
                BlockState state = world.getBlockState(p);
                if (border) {
                    if (i == -1) {
                        // 底边：岩浆块最好，搭在石头/泥土上也认
                        if (state.isAir() || !state.getFluidState().isEmpty()) {
                            return null;
                        }
                    } else if (!state.isOf(Blocks.MAGMA_BLOCK)) {
                        return null;
                    }
                } else {
                    if (!state.isAir() && !state.isOf(ModBlocks.VOLANDO_PORTAL)) {
                        return null;
                    }
                    interior.add(p);
                }
            }
        }
        return interior;
    }

    /** 玩家碰到门方块。 */
    public static void touchPortal(ServerPlayerEntity player, BlockPos pos) {
        try {
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            long now = server.getTicks();
            Long last = LAST_USE.get(player.getUuid());
            if (last != null && now - last < COOLDOWN_TICKS) {
                return;
            }
            LAST_USE.put(player.getUuid(), now);
            if (player.getServerWorld().getRegistryKey().equals(VolandoGeneration.VOLANDO_KEY)) {
                leaveDimension(player);
            } else {
                enterDimension(player);
            }
        } catch (Exception e) {
            LOGGER.warn("传送时出错", e);
        }
    }

    /** 进炽焰界；失败会告诉玩家原因，不会把人卡在门里。 */
    public static void enterDimension(ServerPlayerEntity player) {
        ServerWorld target = player.getServer() == null ? null : player.getServer().getWorld(VolandoGeneration.VOLANDO_KEY);
        if (target == null) {
            LOGGER.error("炽焰界没加载起来（xiaohez:volando），传送取消");
            player.sendMessage(Text.translatable("message.xiaohez.volando.no_dimension"), true);
            return;
        }
        RETURN.put(player.getUuid(), player.getBlockPos());
        VolandoGeneration.onPlayerEnter(target, player);
        player.teleport(target, 0.5D, VolandoGeneration.PLATFORM_Y + 1.0D, 0.5D,
                player.getYaw(), player.getPitch());
        player.sendMessage(Text.translatable("message.xiaohez.volando.enter"), true);
    }

    /** 回主世界：回进门前的位置，没记录就回主世界出生点。 */
    public static void leaveDimension(ServerPlayerEntity player) {
        if (player.getServer() == null) {
            return;
        }
        ServerWorld overworld = player.getServer().getOverworld();
        BlockPos back = RETURN.remove(player.getUuid());
        if (back == null) {
            back = overworld.getTopPosition(Heightmap.Type.MOTION_BLOCKING, overworld.getSpawnPos());
        }
        player.teleport(overworld, back.getX() + 0.5D, back.getY() + 0.2D, back.getZ() + 0.5D,
                player.getYaw(), player.getPitch());
    }

    /** 岩浆门框的外圈坐标（5×5 边框），用来在建门时摆方块。 */
    public static List<BlockPos> frameRing(BlockPos corner, Direction.Axis axis) {
        List<BlockPos> ring = new ArrayList<>(16);
        for (int i = -1; i <= 3; i++) {
            for (int j = -1; j <= 3; j++) {
                boolean border = i == -1 || i == 3 || j == -1 || j == 3;
                if (!border) {
                    continue;
                }
                // 同 frameAt：axis=X 的门是竖直的 X-Y 面，坐标用 (j, i, 0)。
                ring.add(axis == Direction.Axis.Z ? corner.add(0, i, j) : corner.add(j, i, 0));
            }
        }
        return ring;
    }
}
