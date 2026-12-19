package bck.xahz.fabricmc.demo.def.world;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.item.MagicBookItem;
import bck.xahz.fabricmc.demo.def.wand.ModSpells;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Random;

/**
 * 炽焰界（xiaohez:volando）的地形。
 *
 * <p>维度本体用原版 flat 生成器铺 32 格岩浆（见 data/xiaohez/dimension/volando.json），
 * 碎岛在区块加载时按区块坐标做确定性随机补上去：同一个区块每次算出来的岛一模一样，
 * 反复进出不会长出新岛，也不用写完整的 ChunkGenerator。</p>
 *
 * <p>出生岛是固定的：草方块顶 + 黑曜石基座（挖不动），东边接一条黑曜石通道，
 * 通道头是岩浆框的出口门，门后面就是回主世界。任何人进来都会先
 * {@link #onPlayerEnter} 一遍：第一次来的人会补地面、补门框、补箱子里的「激流」书；
 * 来过的人只补地面上的洞，箱子和他自己放的方块一概不碰。</p>
 */
public final class VolandoGeneration {
    public static final RegistryKey<World> VOLANDO_KEY =
            RegistryKey.of(RegistryKeys.WORLD, new Identifier("xiaohez", "volando"));

    /** 出生岛草方块所在的高度。 */
    public static final int PLATFORM_Y = 64;

    private static final int ISLAND_CHANCE = 40;
    private static final int CHEST_CHANCE = 12;
    private static final int CHORUS_CHANCE = 45;
    /** 大岛。按区块概率刷，比碎岛稀。 */
    private static final int BIG_ISLAND_CHANCE = 6;
    /** 末地船：只在末地石碎岛上出现。 */
    private static final int END_SHIP_CHANCE = 5;
    /** 单独一间村庄小屋：只在既没矿也没箱子的碎岛上出现。 */
    private static final int HUT_CHANCE = 30;
    /** 大岛上生成村庄的概率。 */
    private static final int VILLAGE_CHANCE = 55;
    /** 僵尸猪灵：多久试一次刷（tick）。 */
    private static final int PIGLIN_INTERVAL = 40;
    /** 一个玩家附近最多留多少只僵尸猪灵。 */
    private static final int PIGLIN_CAP = 6;
    private static final Logger LOGGER = LoggerFactory.getLogger("xiaohez/volando");
    /** 区块加载事件里只排队，真正的放方块留到这一 tick 结束再做。 */
    private static final Set<Long> PENDING = new HashSet<>();
    /** 放「激流」书的箱子候选位置，第一个是原版出生岛箱子那格。 */
    private static final BlockPos[] CHEST_SPOTS = {
            new BlockPos(1, PLATFORM_Y + 1, 1),
            new BlockPos(-1, PLATFORM_Y + 1, 1),
            new BlockPos(1, PLATFORM_Y + 1, -1),
            new BlockPos(-1, PLATFORM_Y + 1, -1),
            new BlockPos(2, PLATFORM_Y + 1, 2)
    };

    private VolandoGeneration() {
    }

    public static void init() {
        ServerChunkEvents.CHUNK_LOAD.register(VolandoGeneration::onChunkLoad);
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(net.minecraft.server.command.CommandManager.literal("xhzvolandoscan")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> VolandoScan.run(context.getSource(), 4))
                        .then(net.minecraft.server.command.CommandManager
                                .argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 8))
                                .executes(context -> VolandoScan.run(context.getSource(),
                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "radius"))))));
        ServerTickEvents.END_SERVER_TICK.register(VolandoGeneration::processPending);
        ServerTickEvents.END_WORLD_TICK.register(VolandoGeneration::tickPiglins);
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if (!destination.getRegistryKey().equals(VOLANDO_KEY)) {
                return;
            }
            onPlayerEnter(destination, player);
            if (player.getY() < 40.0D) {
                player.teleport(destination, 0.5D, PLATFORM_Y + 1.0D, 0.5D, player.getYaw(), player.getPitch());
            }
        });
    }

    private static void onChunkLoad(ServerWorld world, WorldChunk chunk) {
        if (!world.getRegistryKey().equals(VOLANDO_KEY)) {
            return;
        }
        PENDING.add(chunk.getPos().toLong());
    }

    /**
     * 区块加载时只登记坐标，真正的方块等这一 tick 结束再放。
     * 直接在 CHUNK_LOAD 里 setBlockState 会引发邻居更新，之前的卡死就是踩在这里。
     */
    private static void processPending(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            return;
        }
        ServerWorld world = server.getWorld(VOLANDO_KEY);
        if (world == null) {
            PENDING.clear();
            return;
        }
        List<Long> batch = new ArrayList<>(PENDING);
        PENDING.clear();
        for (long key : batch) {
            ChunkPos pos = new ChunkPos(key);
            try {
                world.getChunk(pos.x, pos.z);
                if (pos.x == 0 && pos.z == 0) {
                    ensureFloor(world);
                    ensurePortal(world, false);
                }
                Random random = new Random(world.getSeed() ^ (pos.x * 341873128712L) ^ (pos.z * 132897987541L));
                if (random.nextInt(100) < BIG_ISLAND_CHANCE) {
                    bigIsland(world, pos.x * 16, pos.z * 16, random);
                }
                if (random.nextInt(100) < ISLAND_CHANCE) {
                    int count = random.nextInt(100) < 15 ? 2 : 1;
                    for (int i = 0; i < count; i++) {
                        island(world, pos.x * 16, pos.z * 16, random);
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("生成炽焰界区块 {} 出错，已跳过", key, e);
            }
        }
    }

    /**
     * 一块末地风格的碎岛：直径 7~13 格，不厚，材质末地石/下界岩/砂岩三选一。
     *
     * <p>矿物不再是在包围盒里随便点一格，而是只从真正属于岛体的方块里长，而且只替换岛体本身，
     * 所以不会再出现矿石挂在岛外悬空、玩家够不着的情况。材质决定矿物：末地石岛完全不刷矿，
     * 砂岩岛成堆堆 raw 原矿块，下界岩岛成堆堆下界石英/下界金矿。</p>
     *
     * <p>既没矿也没箱子的碎岛，有概率长出一间原版村庄小屋；末地石碎岛有概率顶上停一艘原版末地船。</p>
     */
    private static void island(ServerWorld world, int baseX, int baseZ, Random random) {
        int cx = baseX + random.nextInt(16);
        int cz = baseZ + random.nextInt(16);
        int cy = 52 + random.nextInt(88);
        int rx = 3 + random.nextInt(4);
        int rz = 3 + random.nextInt(4);
        int thickness = 2 + random.nextInt(3);
        BlockState body = pickState(random, Blocks.END_STONE, Blocks.NETHERRACK, Blocks.SANDSTONE);
        List<BlockPos> positions = new ArrayList<>();
        List<BlockPos> interior = new ArrayList<>();
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                double d = (dx * dx) / (double) (rx * rx) + (dz * dz) / (double) (rz * rz);
                if (d > 1.0D) {
                    continue;
                }
                int height = d > 0.55D ? 1 : thickness + (d < 0.25D ? 1 : 0);
                for (int dy = 0; dy < height; dy++) {
                    BlockPos p = new BlockPos(cx + dx, cy - dy, cz + dz);
                    positions.add(p);
                    if (dy > 0 && dy < height - 1) {
                        interior.add(p);
                    }
                }
            }
        }
        if (positions.isEmpty()) {
            return;
        }
        // 这块地方只要被动过（有非空气方块）就整座岛跳过，绝不吃掉玩家挖过/放过的东西
        for (BlockPos p : positions) {
            if (!world.getBlockState(p).isAir()) {
                return;
            }
        }
        for (BlockPos p : positions) {
            world.setBlockState(p, body, Block.NOTIFY_LISTENERS);
        }
        boolean ored = false;
        if (!body.isOf(Blocks.END_STONE) && !interior.isEmpty() && random.nextInt(100) < 55) {
            oreCluster(world, body, interior, random);
            ored = true;
        }
        if (body.isOf(Blocks.NETHERRACK) && random.nextInt(100) < CHORUS_CHANCE) {
            BlockPos base = new BlockPos(cx + random.nextInt(3) - 1, cy + 1, cz + random.nextInt(3) - 1);
            int height = 2 + random.nextInt(3);
            for (int i = 0; i < height; i++) {
                world.setBlockState(base.up(i), Blocks.CHORUS_PLANT.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            world.setBlockState(base.up(height), Blocks.CHORUS_FLOWER.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        boolean chested = false;
        if (random.nextInt(100) < CHEST_CHANCE) {
            BlockPos top = new BlockPos(cx, cy + 1, cz);
            world.setBlockState(top, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (world.getBlockEntity(top) instanceof ChestBlockEntity chest) {
                chest.setLootTable(new Identifier("xiaohez", "chests/volando"), random.nextLong());
            }
            chested = true;
        }
        // 不生成矿物、也不生成战利品的碎岛，才有机会额外长一间原版村庄小屋
        if (!ored && !chested && random.nextInt(100) < HUT_CHANCE) {
            BlockPos hutAt = new BlockPos(cx, cy + 1, cz);
            if (VolandoStructures.placeHut(world, hutAt, random)) {
                LOGGER.info("炽焰界碎岛小屋 {}", hutAt.toShortString());
            }
        }
        if (body.isOf(Blocks.END_STONE) && random.nextInt(100) < END_SHIP_CHANCE) {
            BlockPos shipAt = new BlockPos(cx, cy + 3, cz);
            if (VolandoStructures.placeEndShip(world, shipAt, random)) {
                LOGGER.info("炽焰界末地船 {}", shipAt.toShortString());
            }
        }
    }

    /**
     * 成团堆放的矿：从岛体内部的方块里挑一点，往四周长成一团，只替换岛体自身的方块。
     * 砂岩岛长 raw 原矿块（与砂岩颜色相衬），下界岩岛长下界石英/下界金矿。
     */
    private static void oreCluster(ServerWorld world, BlockState body, List<BlockPos> interior, Random random) {
        Block ore = body.isOf(Blocks.SANDSTONE)
                ? pickBlock(random, Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.RAW_GOLD_BLOCK)
                : pickBlock(random, Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_GOLD_ORE);
        BlockState oreState = ore.getDefaultState();
        int clusters = 1 + random.nextInt(3);
        for (int c = 0; c < clusters; c++) {
            BlockPos base = interior.get(random.nextInt(interior.size()));
            int size = 2 + random.nextInt(4);
            for (int i = 0; i < size; i++) {
                BlockPos p = base.add(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
                if (!world.getBlockState(p).isOf(body.getBlock())) {
                    continue;
                }
                world.setBlockState(p, oreState, Block.NOTIFY_LISTENERS);
            }
        }
    }

    /**
     * 浮空大岛：草方块 + 泥土 + 石头，飞得比碎岛高，形状学下界大岛那种连成一片的块状山体。
     * 主世界矿物只往石头里塞，而且上下都得还是石头，既不露到地面、也不会挂到岛外。
     * 岛上按概率落一片原版村庄，村庄还会朝岛外甩一条木板小道出去。
     */
    private static void bigIsland(ServerWorld world, int baseX, int baseZ, Random random) {
        int cx = baseX + 4 + random.nextInt(8);
        int cz = baseZ + 4 + random.nextInt(8);
        int cy = 152 + random.nextInt(26);
        int rx = 12 + random.nextInt(6);
        int rz = 12 + random.nextInt(6);
        int maxDepth = 6 + random.nextInt(5);
        double phaseA = random.nextDouble() * Math.PI * 2.0D;
        double phaseB = random.nextDouble() * Math.PI * 2.0D;
        List<BlockPos> stone = new ArrayList<>();
        List<BlockPos> dirt = new ArrayList<>();
        List<BlockPos> grass = new ArrayList<>();
        for (int dx = -rx - 2; dx <= rx + 2; dx++) {
            for (int dz = -rz - 2; dz <= rz + 2; dz++) {
                double dist = (dx * dx) / (double) (rx * rx) + (dz * dz) / (double) (rz * rz);
                double wobble = 0.14D * Math.sin(dx * 0.55D + phaseA) + 0.12D * Math.cos(dz * 0.47D + phaseB);
                if (dist > 1.0D + wobble) {
                    continue;
                }
                int surface = cy + (int) Math.round(1.8D * Math.sin(dx * 0.30D + phaseA)
                        + 1.5D * Math.cos(dz * 0.26D + phaseB));
                double edge = Math.max(0.12D, Math.min(1.0D, (1.0D + wobble - dist) * 3.0D));
                int depth = 3 + (int) Math.round(maxDepth * edge);
                for (int i = 0; i < depth; i++) {
                    BlockPos p = new BlockPos(cx + dx, surface - i, cz + dz);
                    if (i == 0) {
                        grass.add(p);
                    } else if (i <= 3) {
                        dirt.add(p);
                    } else {
                        stone.add(p);
                    }
                }
            }
        }
        if (stone.isEmpty()) {
            return;
        }
        List<BlockPos> all = new ArrayList<>(stone.size() + dirt.size() + grass.size());
        all.addAll(stone);
        all.addAll(dirt);
        all.addAll(grass);
        for (BlockPos p : all) {
            if (!world.getBlockState(p).isAir()) {
                return;
            }
        }
        // 大岛横跨好几个区块：只往「已经在内存里」的区块写，绝不在这里主动生成区块，
        // 否则一次放方块会连锁拉起几十个区块、再各自刷岛，直接把服务端拖死。
        for (int chunkX = (cx - rx - 2) >> 4; chunkX <= (cx + rx + 2) >> 4; chunkX++) {
            for (int chunkZ = (cz - rz - 2) >> 4; chunkZ <= (cz + rz + 2) >> 4; chunkZ++) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    return;
                }
            }
        }
        for (BlockPos p : all) {
            if (!world.getBlockState(p).isAir()) {
                return;
            }
        }
        for (BlockPos p : stone) {
            world.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (BlockPos p : dirt) {
            world.setBlockState(p, Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (BlockPos p : grass) {
            world.setBlockState(p, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        int veins = 8 + random.nextInt(8);
        for (int i = 0; i < veins; i++) {
            BlockPos base = stone.get(random.nextInt(stone.size()));
            Block ore = pickBlock(random, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE,
                    Blocks.GOLD_ORE, Blocks.REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE);
            BlockState oreState = ore.getDefaultState();
            int size = 2 + random.nextInt(5);
            for (int k = 0; k < size; k++) {
                BlockPos p = base.add(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
                if (!world.getBlockState(p).isOf(Blocks.STONE) || !world.getBlockState(p.up()).isOf(Blocks.STONE)) {
                    continue;
                }
                world.setBlockState(p, oreState, Block.NOTIFY_LISTENERS);
            }
        }
        if (random.nextInt(100) < VILLAGE_CHANCE) {
            BlockPos villageAt = new BlockPos(cx, cy + 2, cz);
            int houses = VolandoStructures.placeVillage(world, villageAt, random);
            LOGGER.info("炽焰界大岛村庄 {} 落了 {} 间房", villageAt.toShortString(), houses);
        }
    }

    /**
     * 玩家踏进炽焰界时调这个。
     *
     * <p>第一次来：补地面 + 把出口门摆好（门框上挡路的东西会被换回岩浆块，保证走得掉）
     * + 箱子里缺的「激流」书补一本。</p>
     * <p>之前来过：只把地面上的洞补回去，箱子、门、以及他在平台上放的任何东西都不动。</p>
     */
    public static void onPlayerEnter(ServerWorld world, ServerPlayerEntity player) {
        try {
            doEnter(world, player);
        } catch (Exception e) {
            LOGGER.warn("玩家进入炽焰界时的保底处理出错", e);
        }
    }

    private static void doEnter(ServerWorld world, ServerPlayerEntity player) {
        if (player == null) {
            // 测试台用：没玩家时只做结构保底
            ensureFloor(world);
            ensurePortal(world, true);
            ensureBook(world);
            return;
        }
        VolandoVisits visits = VolandoVisits.get(player.getServer());
        if (visits.has(player.getUuid())) {
            ensureFloor(world);
            return;
        }
        ensureFloor(world);
        ensurePortal(world, true);
        ensureBook(world);
        visits.mark(player.getUuid());
    }

    /** 只补「被挖空」的地面与通道，任何不是空气的方块都不碰。 */
    public static void ensureFloor(ServerWorld world) {
        int radius = 3;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) {
                    continue;
                }
                fillAir(world, new BlockPos(dx, PLATFORM_Y, dz), Blocks.GRASS_BLOCK);
                for (int k = 1; k <= 3; k++) {
                    fillAir(world, new BlockPos(dx, PLATFORM_Y - k, dz), Blocks.OBSIDIAN);
                }
            }
        }
        for (int x = 4; x <= 8; x++) {
            for (int z = -2; z <= 2; z++) {
                fillAir(world, new BlockPos(x, PLATFORM_Y, z), Blocks.OBSIDIAN);
                fillAir(world, new BlockPos(x, PLATFORM_Y - 1, z), Blocks.OBSIDIAN);
            }
        }
    }

    /**
     * 出口门。
     *
     * @param forceFrame true 时门框上不放岩浆的地方会被换回岩浆块（新玩家进来必须走得掉）；
     *                   false 时只补空气格，不动玩家自己放的东西
     */
    public static void ensurePortal(ServerWorld world, boolean forceFrame) {
        BlockPos corner = new BlockPos(6, PLATFORM_Y + 1, -1);
        for (BlockPos p : VolandoPortal.frameRing(corner, Direction.Axis.Z)) {
            if (forceFrame) {
                if (!world.getBlockState(p).isOf(Blocks.MAGMA_BLOCK)) {
                    world.setBlockState(p, Blocks.MAGMA_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            } else {
                fillAir(world, p, Blocks.MAGMA_BLOCK);
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                BlockPos p = corner.add(0, i, j);
                if (world.getBlockState(p).isAir()) {
                    world.setBlockState(p, ModBlocks.VOLANDO_PORTAL.getDefaultState()
                            .with(NetherPortalBlock.AXIS, Direction.Axis.Z), Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    /** 出生岛上的箱子：原来那格被人占了就换一格空的放，绝不清掉玩家自己的箱子；书没了才补一本。 */
    private static void ensureBook(ServerWorld world) {
        for (BlockPos pos : CHEST_SPOTS) {
            if (world.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                if (hasTorrent(chest)) {
                    return;
                }
                ItemStack book = MagicBookItem.create(ModSpells.TORRENT, 1);
                for (int i = 0; i < chest.size(); i++) {
                    if (chest.getStack(i).isEmpty()) {
                        chest.setStack(i, book);
                        chest.setLootTable(null, 0L);
                        chest.markDirty();
                        return;
                    }
                }
                return;
            }
        }
        for (BlockPos pos : CHEST_SPOTS) {
            if (!world.getBlockState(pos).isAir()
                    || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
                continue;
            }
            world.setBlockState(pos, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (world.getBlockEntity(pos) instanceof ChestBlockEntity created) {
                created.setLootTable(new Identifier("xiaohez", "chests/volando_starter"), 0L);
            }
            return;
        }
    }

    private static boolean hasTorrent(ChestBlockEntity chest) {
        for (int i = 0; i < chest.size(); i++) {
            ItemStack stack = chest.getStack(i);
            if (!stack.isEmpty() && MagicBookItem.spellOf(stack) == ModSpells.TORRENT) {
                return true;
            }
        }
        return false;
    }

    /** 只在方块是空气时放，玩家放过的东西一律不动。 */
    private static void fillAir(ServerWorld world, BlockPos pos, Block block) {
        if (world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    /** 除了出生平台，其它地方稀稀拉拉刷不主动咬人的僵尸猪灵。 */
    private static void tickPiglins(ServerWorld world) {
        if (!world.getRegistryKey().equals(VOLANDO_KEY) || world.getTime() % PIGLIN_INTERVAL != 0L) {
            return;
        }
        try {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            int nearby = world.getEntitiesByClass(ZombifiedPiglinEntity.class,
                    player.getBoundingBox().expand(32.0D), entity -> true).size();
            if (nearby >= PIGLIN_CAP) {
                continue;
            }
            for (int attempt = 0; attempt < 4; attempt++) {
                int x = player.getBlockX() + world.random.nextInt(48) - 24;
                int z = player.getBlockZ() + world.random.nextInt(48) - 24;
                int y = 40 + world.random.nextInt(110);
                BlockPos ground = new BlockPos(x, y, z);
                if (nearStarter(ground) || !world.getBlockState(ground).isSolidBlock(world, ground)) {
                    continue;
                }
                BlockPos spawn = ground.up();
                if (!world.isAir(spawn) || !world.isAir(spawn.up())) {
                    continue;
                }
                ZombifiedPiglinEntity piglin = EntityType.ZOMBIFIED_PIGLIN.create(world);
                if (piglin == null) {
                    continue;
                }
                piglin.refreshPositionAndAngles(x + 0.5D, spawn.getY(), z + 0.5D,
                        world.random.nextFloat() * 360.0F, 0.0F);
                world.spawnEntity(piglin);
                break;
            }
        }
        } catch (Exception e) {
            LOGGER.warn("刷僵尸猪灵时出错", e);
        }
    }

    private static boolean nearStarter(BlockPos pos) {
        return Math.abs(pos.getX()) <= 12 && Math.abs(pos.getZ()) <= 8
                && pos.getY() >= PLATFORM_Y - 6 && pos.getY() <= PLATFORM_Y + 8;
    }

    private static BlockState pickState(Random random, Block... options) {
        return options[random.nextInt(options.length)].getDefaultState();
    }

    private static Block pickBlock(Random random, Block... options) {
        return options[random.nextInt(options.length)];
    }
}
