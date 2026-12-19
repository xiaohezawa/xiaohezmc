package bck.xahz.fabricmc.demo.def.world;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.HashMap;
import java.util.Map;

/** 炽焰界地形自检：扫一片已生成的区块，数各类方块，并找出「周围全是空气的悬空矿石」。 */
public final class VolandoScan {
    private static final Block[] WATCHED = {
            Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.END_STONE, Blocks.SANDSTONE, Blocks.NETHERRACK,
            Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.RAW_GOLD_BLOCK,
            Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_GOLD_ORE, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE,
            Blocks.GOLD_ORE, Blocks.REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE,
            Blocks.ANCIENT_DEBRIS, Blocks.OAK_PLANKS, Blocks.OAK_FENCE, Blocks.CHEST, Blocks.CHORUS_PLANT,
            Blocks.MAGMA_BLOCK, Blocks.OBSIDIAN, Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS, Blocks.OAK_LOG,
            Blocks.GLASS_PANE, Blocks.COBBLESTONE, Blocks.BOOKSHELF, Blocks.SHULKER_BOX, Blocks.WHITE_BED,
            Blocks.DIRT_PATH, Blocks.OAK_DOOR
    };

    private VolandoScan() {
    }

    public static int run(ServerCommandSource source, int radius) {
        ServerWorld world = source.getServer().getWorld(VolandoGeneration.VOLANDO_KEY);
        if (world == null) {
            source.sendFeedback(() -> Text.literal("[volando-scan] 维度没加载"), false);
            return 0;
        }
        BlockPos center = source.getEntity() != null ? source.getEntity().getBlockPos() : BlockPos.ORIGIN;
        int centerChunkX = center.getX() >> 4;
        int centerChunkZ = center.getZ() >> 4;
        Map<Block, Integer> counts = new HashMap<>();
        int floatingOre = 0;
        int chunksWithIsland = 0;
        int chunks = 0;
        for (int cx = centerChunkX - radius; cx <= centerChunkX + radius; cx++) {
            for (int cz = centerChunkZ - radius; cz <= centerChunkZ + radius; cz++) {
                world.getChunk(cx, cz);
                ChunkPos cp = new ChunkPos(cx, cz);
                boolean hasIsland = false;
                for (int x = cp.getStartX(); x <= cp.getEndX(); x++) {
                    for (int z = cp.getStartZ(); z <= cp.getEndZ(); z++) {
                        for (int y = 40; y <= 200; y++) {
                            BlockPos pos = new BlockPos(x, y, z);
                            Block block = world.getBlockState(pos).getBlock();
                            if (block == Blocks.AIR || block == Blocks.LAVA) {
                                continue;
                            }
                            counts.merge(block, 1, Integer::sum);
                            if (!hasIsland && (block == Blocks.END_STONE || block == Blocks.SANDSTONE
                                    || block == Blocks.NETHERRACK || block == Blocks.GRASS_BLOCK)) {
                                hasIsland = true;
                            }
                            if (isOre(block) && isFloating(world, pos)) {
                                floatingOre++;
                            }
                        }
                    }
                }
                chunks++;
                if (hasIsland) {
                    chunksWithIsland++;
                }
            }
        }
        StringBuilder sb = new StringBuilder("[volando-scan] 区块 " + chunks + " 个，其中 " + chunksWithIsland + " 个有岛体；悬空矿石 " + floatingOre);
        for (Block block : WATCHED) {
            Integer n = counts.get(block);
            sb.append(" | ").append(block.getTranslationKey().replace("block.minecraft.", "")).append('=').append(n == null ? 0 : n);
        }
        String msg = sb.toString();
        source.sendFeedback(() -> Text.literal(msg), false);
        return chunksWithIsland;
    }

    private static boolean isOre(Block block) {
        return block == Blocks.RAW_IRON_BLOCK || block == Blocks.RAW_COPPER_BLOCK || block == Blocks.RAW_GOLD_BLOCK
                || block == Blocks.NETHER_QUARTZ_ORE || block == Blocks.NETHER_GOLD_ORE
                || block == Blocks.COAL_ORE || block == Blocks.IRON_ORE || block == Blocks.COPPER_ORE
                || block == Blocks.GOLD_ORE || block == Blocks.REDSTONE_ORE || block == Blocks.LAPIS_ORE
                || block == Blocks.DIAMOND_ORE || block == Blocks.EMERALD_ORE || block == Blocks.ANCIENT_DEBRIS;
    }

    private static boolean isFloating(ServerWorld world, BlockPos pos) {
        for (net.minecraft.util.math.Direction direction : net.minecraft.util.math.Direction.values()) {
            if (!world.getBlockState(pos.offset(direction)).isAir()) {
                return false;
            }
        }
        return true;
    }
}
