package bck.xahz.fabricmc.demo.def.funny;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.block.BedBlock;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import java.util.HashSet;
import java.util.Set;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetNbtLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 整蛊模式。默认关闭；关掉时模组不碰任何原版行为与战利品（只有模组自己的道具与生物照常）。
 *
 * <p>开启后：</p>
 * <ul>
 *   <li>宝箱里多刷「贴了稀有物贴图的便宜货」（物品 id 是真身，贴图是假的）；</li>
 *   <li>白天附近的牲畜着火，晚上靠近会打人（玩家已驯服的宠物不算）；</li>
 *   <li>僵尸会朝玩家丢钻石；</li>
 *   <li>挖石头偶尔蹦出一颗「钻石」（圆石冒充的）；</li>
 *   <li>受伤时偶尔鸡叫，吃完东西打嗝，潜行时会来一声吓人的响；</li>
 *   <li>睡觉时有概率被床底的心跳声吓一下，死了全服会收到一句讣告；</li>
 *   <li>下雨天偶尔天降一条咸鱼。</li>
 * </ul>
 */
public final class FunnyMode {
    /** 检查间隔：每 20 tick（1 秒）扫一次玩家周围的实体。 */
    private static final int CHECK_INTERVAL_TICKS = 20;
    /** 扫怪半径（格）。 */
    private static final double RADIUS = 16.0D;
    /** 晚上牲畜贴到多近才动手（格）。 */
    private static final double HIT_DISTANCE_SQUARED = 2.25D;
    /** 挖石头掉假钻石的概率（百分比）。 */
    private static final int FAKE_GEM_CHANCE = 12;
    /** 石镐挖石头直接掉一个现成铁锭的概率（百分比）。 */
    private static final int STONE_PICK_IRON_CHANCE = 10;
    /** 铁镐挖泥土挖出真钻石的概率（百分比）。 */
    private static final int IRON_PICK_DIAMOND_CHANCE = 6;
    /** 受伤时鸡叫的概率（百分比）。 */
    private static final int CHICKEN_CHANCE = 10;
    /** 吃完东西打嗝的概率（百分比）。 */
    private static final int BURP_CHANCE = 30;
    /** 潜行时来一声的概率（百分比）。 */
    private static final int FART_CHANCE = 1;
    /** 睡觉被吓的概率（百分比）。 */
    private static final int SCARE_CHANCE = 8;
    /** 下雨天降咸鱼的概率（百分比）。 */
    private static final int FISH_CHANCE = 2;
    /** 讣告的几种说法。 */
    private static final int DEATH_LINES = 3;
    /** 开箱子被吓到的概率（百分比）。 */
    private static final int CHEST_SCARE_CHANCE = 8;
    /** 击杀生物掉一颗「假钻石」的概率（百分比）。 */
    private static final int FAKE_DROP_CHANCE = 25;
    /** 击杀后弹一句整蛊台词的概率（百分比）。 */
    private static final int KILL_LINE_CHANCE = 25;
    /** 整蛊台词的条数。 */
    private static final int KILL_LINES = 3;
    /** 假鱼（木棍冒充鳕鱼）在钓鱼池里的权重。 */
    private static final int FAKE_FISH_WEIGHT = 40;
    /** 假鱼的 CustomModelData。 */
    private static final int FAKE_FISH_CMD = 2;

    /** 整蛊物：真身是便宜货，贴图换成稀有物。 */
    private static final List<Fake> FAKES = List.of(
            new Fake(Items.DIRT, "netherite_ingot", 6),
            new Fake(Items.COBBLESTONE, "diamond", 6),
            new Fake(Items.STICK, "diamond_sword", 6),
            new Fake(Items.WHEAT_SEEDS, "emerald", 5),
            new Fake(Items.ROTTEN_FLESH, "golden_apple", 5),
            new Fake(Items.COAL, "netherite_scrap", 5),
            new Fake(Items.OAK_PLANKS, "diamond_block", 5),
            new Fake(Items.EGG, "ender_pearl", 4),
            new Fake(Items.PAPER, "filled_map", 4),
            new Fake(Items.BONE_MEAL, "gold_ingot", 4));

    /** 整蛊箱子里夹带的「真货」：让整蛊模式也能正常推生存，但不过分。 */
    private static final List<Real> REAL_LOOT = List.of(
            new Real(Items.IRON_INGOT, 2, 4, 5),
            new Real(Items.BREAD, 3, 5, 5),
            new Real(Items.COOKED_BEEF, 2, 4, 4),
            new Real(Items.ARROW, 12, 20, 4),
            new Real(Items.GOLD_INGOT, 2, 4, 4),
            new Real(Items.EMERALD, 1, 3, 3),
            new Real(Items.DIAMOND, 1, 1, 3),
            new Real(Items.BLAZE_POWDER, 1, 3, 3),
            new Real(Items.ENDER_PEARL, 1, 1, 2),
            new Real(ModItems.LIFE_GEM, 1, 1, 2));

    /** 记录每个玩家上一秒的饥饿值，用来判断「刚吃完东西」。 */
    private static final Map<UUID, Integer> LAST_FOOD = new HashMap<>();

    private static int tickCounter;

    private FunnyMode() {
    }

    // ---- 生存前期小事件（4.5.0）----
    private static final int LEAF_GEM_CHANCE = 8;
    private static final int SOFT_GEM_CHANCE = 5;
    private static final int GRASS_RUSTLE_CHANCE = 12;
    private static final int BED_CHANCE = 30;
    private static final int MORNING_CHANCE = 25;
    private static final int FEED_CHANCE = 20;
    /** 正在睡觉的玩家，用来判断「早上醒来」这个瞬间。 */
    private static final Set<java.util.UUID> SLEEPING = new HashSet<>();

    /** 原木「假贴图」用的 custom_model_data 值：1 对应资源包里的矿物贴图。 */
    private static final int LOG_CMD = 1;
    private static int lookTickCounter = 0;

    /**
     * 给玩家背包里的原木统一换脸：整蛊模式开着打上矿物贴图标记，关掉把标记去掉，
     * 所以关掉以后背包里的原木会自己变回原样。
     */
    private static void syncLogLooks(ServerPlayerEntity player) {
        boolean on = isOn();
        PlayerInventory inventory = player.getInventory();
        boolean dirty = false;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty() || !stack.isIn(ItemTags.LOGS)) {
                continue;
            }
            NbtCompound nbt = stack.getNbt();
            boolean tagged = nbt != null && nbt.getInt("CustomModelData") == LOG_CMD;
            if (on && !tagged) {
                stack.getOrCreateNbt().putInt("CustomModelData", LOG_CMD);
                dirty = true;
            } else if (!on && tagged) {
                stack.removeSubNbt("CustomModelData");
                dirty = true;
            }
        }
        if (dirty) {
            inventory.markDirty();
        }
    }

    /** 在方块中心丢一个物品，掉落逻辑和原版一致。 */
    private static void dropItem(ServerWorld world, net.minecraft.util.math.BlockPos pos, ItemStack stack) {
        world.spawnEntity(new ItemEntity(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack));
    }

    public static boolean isOn() {
        return XiaohezConfig.funny().enabled;
    }

    public static void init() {
        FunnyLootCondition.register();
        RealLootCondition.register();

        // 宝箱里的整蛊物：条件不成立时这个池子等于不存在。
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
            if (!id.getPath().startsWith("chests/")) {
                return;
            }
            LootPool.Builder pool = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(
                            Math.max(1, XiaohezConfig.funny().chestRolls)))
                    .conditionally(FunnyLootCondition.BUILDER);
            for (Fake fake : FAKES) {
                pool.with(ItemEntry.builder(fake.item())
                        .weight(fake.weight())
                        .apply(SetNbtLootFunction.builder(fake.nbt())));
            }
            tableBuilder.pool(pool);

            // 真货单独一个池子：整池挂一个 0~100% 的概率条件，
            // 所以 real_loot_weight 是「每个箱子额外给一件真货的概率」，改完立刻生效，不用重载。
            LootPool.Builder realPool = LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1.0F))
                    .conditionally(FunnyLootCondition.BUILDER)
                    .conditionally(RealLootCondition.BUILDER);
            for (Real real : REAL_LOOT) {
                realPool.with(ItemEntry.builder(real.item())
                        .weight(real.weight())
                        .apply(SetCountLootFunction.builder(
                                UniformLootNumberProvider.create(real.min(), real.max()))));
            }
            tableBuilder.pool(realPool);
        });

        // 钓鱼也会钓上「假鱼」：看着是鳕鱼，其实是根木棍。
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder, source) -> {
            if (!id.equals(new Identifier("minecraft", "gameplay/fishing/fish"))) {
                return;
            }
            tableBuilder.pool(LootPool.builder()
                    .rolls(ConstantLootNumberProvider.create(1.0F))
                    .conditionally(FunnyLootCondition.BUILDER)
                    .with(ItemEntry.builder(Items.STICK)
                            .weight(FAKE_FISH_WEIGHT)
                            .apply(SetNbtLootFunction.builder(cmdNbt(FAKE_FISH_CMD)))));
        });

        // 挖石头偶尔蹦出假钻石。
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!isOn() || !(world instanceof ServerWorld serverWorld)) {
                return;
            }
            if (!state.isOf(Blocks.STONE) && !state.isOf(Blocks.DEEPSLATE)) {
                return;
            }
            // 石镐挖石头：偶尔直接掉一个现成的铁锭（这部分是真货，纯粹给整蛊模式一点甜头）。
            if (player.getMainHandStack().isOf(Items.STONE_PICKAXE)
                    && serverWorld.random.nextInt(100) < STONE_PICK_IRON_CHANCE) {
                dropItem(serverWorld, pos, new ItemStack(Items.IRON_INGOT));
            }
            if (serverWorld.random.nextInt(100) >= FAKE_GEM_CHANCE) {
                return;
            }
            serverWorld.spawnEntity(new ItemEntity(serverWorld, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, tagged(Items.COBBLESTONE, 1)));
        });

        // 铁镐挖泥土：偶尔挖出一颗真钻石，和上面那颗「圆石冒充的钻石」刚好凑成一对。
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!isOn() || !(world instanceof ServerWorld serverWorld)) {
                return;
            }
            if (!state.isIn(BlockTags.DIRT) || !player.getMainHandStack().isOf(Items.IRON_PICKAXE)) {
                return;
            }
            if (serverWorld.random.nextInt(100) >= IRON_PICK_DIAMOND_CHANCE) {
                return;
            }
            dropItem(serverWorld, pos, new ItemStack(Items.DIAMOND));
        });

        // 挖原木时掉出来的原木也换成矿物贴图（整蛊模式专属）。
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!isOn() || !(world instanceof ServerWorld serverWorld) || !state.isIn(BlockTags.LOGS)) {
                return;
            }
            for (ItemEntity drop : serverWorld.getEntitiesByClass(ItemEntity.class,
                    new Box(pos).expand(2.0D), entity -> true)) {
                ItemStack stack = drop.getStack();
                if (stack.isIn(ItemTags.LOGS)) {
                    stack.getOrCreateNbt().putInt("CustomModelData", LOG_CMD);
                }
            }
        });

        // 受伤时偶尔鸡叫。只处理玩家，且关掉后这条链就什么都不做。
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (isOn() && entity instanceof ServerPlayerEntity player
                    && player.getWorld().random.nextInt(100) < CHICKEN_CHANCE) {
                play(player, SoundEvents.ENTITY_CHICKEN_HURT, 1.0F, 1.0F);
            }
            return true;
        });

        // 死亡时全服收到一句讣告。
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!isOn() || !(entity.getWorld() instanceof ServerWorld world)) {
                return;
            }
            if (entity instanceof ServerPlayerEntity player) {
                if (player.getServer() == null) {
                    return;
                }
                int line = 1 + world.random.nextInt(DEATH_LINES);
                player.getServer().getPlayerManager().broadcast(
                        Text.translatable("message.xiaohez.funny.death." + line, player.getDisplayName()), false);
                return;
            }
            if (!(source.getAttacker() instanceof ServerPlayerEntity killer)) {
                return;
            }
            // 打死东西偶尔掉一颗「假钻石」，再送一句台词。
            if (world.random.nextInt(100) < FAKE_DROP_CHANCE) {
                world.spawnEntity(new ItemEntity(world, entity.getX(), entity.getY() + 0.3D, entity.getZ(),
                        tagged(Items.COBBLESTONE, 1)));
            }
            if (world.random.nextInt(100) < KILL_LINE_CHANCE) {
                killer.sendMessage(Text.translatable(
                        "message.xiaohez.funny.kill." + (1 + world.random.nextInt(KILL_LINES))), false);
            }
        });

        // ---- 生存前期就能撞上的小事件 ----
        // 撸树叶、挖沙子沙砾泥土：偶尔蹦出一颗「假钻石」，和挖石头那条一个道具。
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!isOn() || !(world instanceof ServerWorld serverWorld)) {
                return;
            }
            if (state.isIn(BlockTags.LEAVES) && serverWorld.random.nextInt(100) < LEAF_GEM_CHANCE) {
                serverWorld.spawnEntity(new ItemEntity(serverWorld, pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, tagged(Items.COBBLESTONE, 1)));
                return;
            }
            if ((state.isIn(BlockTags.SAND) || state.isOf(Blocks.GRAVEL) || state.isOf(Blocks.DIRT)
                    || state.isOf(Blocks.GRASS_BLOCK))
                    && serverWorld.random.nextInt(100) < SOFT_GEM_CHANCE) {
                serverWorld.spawnEntity(new ItemEntity(serverWorld, pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, tagged(Items.COBBLESTONE, 1)));
                return;
            }
            // 撸草丛：沙沙一响，好像有东西溜走了。
            boolean grass = state.isOf(Blocks.GRASS) || state.isOf(Blocks.TALL_GRASS)
                    || state.isOf(Blocks.FERN) || state.isOf(Blocks.LARGE_FERN);
            if (grass && serverWorld.random.nextInt(100) < GRASS_RUSTLE_CHANCE
                    && player instanceof ServerPlayerEntity serverPlayer) {
                serverWorld.playSound(null, pos, SoundEvents.BLOCK_GRASS_BREAK,
                        SoundCategory.BLOCKS, 0.7F, 0.6F);
                serverPlayer.sendMessage(Text.translatable("message.xiaohez.funny.grass"), true);
            }
        });

        // 睡觉：床底下好像有东西。只提醒，不改任何东西。
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!isOn() || world.isClient() || hand != Hand.MAIN_HAND
                    || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            if (world.getBlockState(hitResult.getBlockPos()).getBlock() instanceof BedBlock
                    && world.random.nextInt(100) < BED_CHANCE) {
                world.playSound(null, hitResult.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_AMBIENT,
                        SoundCategory.BLOCKS, 0.5F, 0.8F);
                serverPlayer.sendMessage(Text.translatable("message.xiaohez.funny.bed"), true);
            }
            return ActionResult.PASS;
        });

        // 给动物喂东西：它打了个嗝。
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!isOn() || world.isClient() || hand != Hand.MAIN_HAND
                    || !(player instanceof ServerPlayerEntity serverPlayer)
                    || !(entity instanceof AnimalEntity)) {
                return ActionResult.PASS;
            }
            if (world.random.nextInt(100) >= FEED_CHANCE) {
                return ActionResult.PASS;
            }
            world.playSound(null, entity.getBlockPos(), SoundEvents.ENTITY_PLAYER_BURP,
                    SoundCategory.NEUTRAL, 0.7F, 1.2F);
            serverPlayer.sendMessage(Text.translatable(
                    "message.xiaohez.funny.feed." + (1 + world.random.nextInt(2))), true);
            return ActionResult.PASS;
        });

        // 睡醒那一刻来一句：昨晚好像有人来过。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.isSleeping()) {
                    SLEEPING.add(player.getUuid());
                    continue;
                }
                if (!SLEEPING.remove(player.getUuid()) || !isOn()) {
                    continue;
                }
                net.minecraft.world.World world = player.getWorld();
                if (world.getTimeOfDay() % 24000L < 12000L
                        && world.random.nextInt(100) < MORNING_CHANCE) {
                    player.sendMessage(Text.translatable(
                            "message.xiaohez.funny.morning." + (1 + world.random.nextInt(3))), false);
                }
            }
        });

        // 开箱子有概率被吓一跳。
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!isOn() || world.isClient() || hand != Hand.MAIN_HAND
                    || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            BlockState state = world.getBlockState(hitResult.getBlockPos());
            boolean container = state.getBlock() instanceof ChestBlock
                    || state.isOf(Blocks.BARREL) || state.isOf(Blocks.ENDER_CHEST);
            if (!container || world.random.nextInt(100) >= CHEST_SCARE_CHANCE) {
                return ActionResult.PASS;
            }
            world.playSound(null, hitResult.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_SCREAM,
                    SoundCategory.BLOCKS, 0.7F, 1.0F);
            serverPlayer.sendMessage(Text.translatable("message.xiaohez.funny.chest"), true);
            return ActionResult.PASS;
        });

        // 每个在线玩家的原木贴图状态：开着补标记、关掉去标记，每 20 tick 走一遍。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++lookTickCounter < 20) {
                return;
            }
            lookTickCounter = 0;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                syncLogLooks(player);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!isOn()) {
                return;
            }
            if (++tickCounter < CHECK_INTERVAL_TICKS) {
                return;
            }
            tickCounter = 0;
            for (ServerWorld world : server.getWorlds()) {
                for (ServerPlayerEntity player : world.getPlayers()) {
                    tickAround(world, player);
                }
            }
        });
    }

    private static void tickAround(ServerWorld world, ServerPlayerEntity player) {
        boolean daytime = world.isDay() && !world.isRaining();
        Box box = player.getBoundingBox().expand(RADIUS);

        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, box, AnimalEntity::isAlive)) {
            if (animal instanceof TameableEntity tameable && tameable.isTamed()) {
                continue;
            }
            if (daytime) {
                if (!animal.isOnFire()) {
                    animal.setOnFireFor(8);
                }
            } else if (animal.squaredDistanceTo(player) < HIT_DISTANCE_SQUARED) {
                player.damage(world.getDamageSources().mobAttack(animal),
                        XiaohezConfig.funny().animalDamage);
            }
        }

        int chance = XiaohezConfig.funny().zombieDiamondChance;
        if (chance > 0) {
            for (ZombieEntity zombie : world.getEntitiesByClass(ZombieEntity.class, box, ZombieEntity::isAlive)) {
                if (world.random.nextInt(100) < chance) {
                    throwDiamond(world, zombie, player);
                }
            }
        }

        // 饥饿值刚涨过 = 刚吃完东西，打个嗝。
        int food = player.getHungerManager().getFoodLevel();
        Integer last = LAST_FOOD.put(player.getUuid(), food);
        if (last != null && food > last && world.random.nextInt(100) < BURP_CHANCE) {
            play(player, SoundEvents.ENTITY_PLAYER_BURP, 1.0F, 1.0F);
        }

        // 蹲着的时候偶尔来一声。
        if (player.isSneaking() && world.random.nextInt(100) < FART_CHANCE) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_CREEPER_PRIMED, SoundCategory.PLAYERS, 0.6F, 0.7F);
        }

        // 睡着的时候吓一下：心跳声 + 一行提示。
        if (player.isSleeping() && world.random.nextInt(100) < SCARE_CHANCE) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.AMBIENT, 1.0F, 1.0F);
            player.sendMessage(Text.translatable("message.xiaohez.funny.bed"), true);
        }

        // 下雨天偶尔天降咸鱼。
        if (world.isRaining() && world.random.nextInt(100) < FISH_CHANCE) {
            ItemEntity fish = new ItemEntity(world, player.getX(), player.getY() + 4.0D, player.getZ(),
                    new ItemStack(Items.COD));
            fish.setVelocity(0.0D, -0.5D, 0.0D);
            world.spawnEntity(fish);
        }
    }

    private static void throwDiamond(ServerWorld world, ZombieEntity zombie, ServerPlayerEntity player) {
        ItemEntity item = new ItemEntity(world, zombie.getX(), zombie.getEyeY() - 0.2D, zombie.getZ(),
                new ItemStack(Items.DIAMOND));
        Vec3d direction = player.getEyePos().subtract(zombie.getPos()).normalize().multiply(0.7D);
        item.setVelocity(direction.x, direction.y + 0.25D, direction.z);
        item.setOwner(player.getUuid());
        world.spawnEntity(item);
        world.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(),
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.HOSTILE, 1.0F, 1.0F);
    }

    private static void play(ServerPlayerEntity player, net.minecraft.sound.SoundEvent event,
                             float volume, float pitch) {
        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(), event,
                SoundCategory.PLAYERS, volume, pitch);
    }

    /** 造一件「贴了假贴图」的物品。 */
    private static ItemStack tagged(Item item, int customModelData) {
        ItemStack stack = new ItemStack(item);
        stack.setNbt(cmdNbt(customModelData));
        return stack;
    }

    private static NbtCompound cmdNbt(int customModelData) {
        NbtCompound tag = new NbtCompound();
        tag.putInt("CustomModelData", customModelData);
        return tag;
    }

    /** 一件整蛊物的定义。 */
    private record Fake(Item item, String fakeTextureName, int weight) {
        NbtCompound nbt() {
            return cmdNbt(1);
        }
    }

    /** 一件「真货」的定义：最小/最大数量 + 基础权重。 */
    private record Real(Item item, int min, int max, int weight) {
    }
}
