package bck.xahz.fabricmc.demo.def.wand;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import bck.xahz.fabricmc.demo.def.enchantment.MagicWard;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;

import bck.xahz.fabricmc.demo.def.damage.QuakePalmDamageSource;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 法术注册表（代码注册，不走数据包），一个法术一个静态内部类。 */
public final class ModSpells {
    private static final Map<String, Spell> SPELLS = new LinkedHashMap<>();
    private static final List<Spell> ORDERED = new ArrayList<>();

    /** 老吴撼地掌：正面 5 格扇形，15×等级 的伤害（受护甲影响）并击退。 */
    public static final Spell QUAKE_PALM = register(new QuakePalm());
    /** 献祭：吃 1 颗生命宝石，回复 10×等级 点法杖耐久。 */
    public static final Spell SACRIFICE = register(new Sacrifice());
    /** 灼烧：朝面向方向打出一发火焰弹。 */
    public static final Spell IGNITE = register(new Ignite());
    /** 唤天：把天气切成下雨（或放晴）60×等级 秒。 */
    public static final Spell WEATHER = register(new Weather());
    /** 引雷：朝准星落点劈下等级数量的闪电。 */
    public static final Spell LIGHTNING = register(new Lightning());
    /** 召唤：召出等级数量的、认你当主人的狼。 */
    public static final Spell SUMMON = register(new Summon());

    /** 户口木全：便携式的启。 */
    public static final Spell HUKOU = register(new Hukou());

    /** 激流：像激流三叉戟那样把自己射出去，没水也能用，只有 1 级。 */
    public static final Spell TORRENT = register(new Torrent());

    /** 末影闪现：朝准星方向瞬移最多 8×等级 格，末地的法术。 */
    public static final Spell ENDER_STEP = register(new EnderStep());
    /** 虚空凝视：前方锥形范围内的生物被抬起并缓慢，末地的法术。 */
    public static final Spell VOID_GAZE = register(new VoidGaze());

    private ModSpells() {
    }

    private static Spell register(Spell spell) {
        SPELLS.put(spell.path(), spell);
        ORDERED.add(spell);
        return spell;
    }

    public static Spell get(String path) {
        return path == null ? null : SPELLS.get(path);
    }

    public static List<Spell> all() {
        return List.copyOf(ORDERED);
    }

    public static void init() {
    }

    private static Vec3d look(ServerPlayerEntity player) {
        return player.getRotationVec(1.0F);
    }

    private static void sound(ServerPlayerEntity player, SoundEvent event, float volume, float pitch) {
        ServerWorld world = player.getServerWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundCategory.PLAYERS, volume, pitch);
    }

    /** 老吴撼地掌。 */
    public static final class QuakePalm implements Spell {
        /** 前置：唤天练到 2 级才看得懂这本撼地掌。 */
        @Override
        public Spell prerequisite() {
            return ModSpells.WEATHER;
        }

        /** 正面扇形的点积阈值，形状参数，不开放配置。 */
        public static final double CONE_DOT = 0.25D;

        @Override
        public String path() {
            return "quake_palm";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().quakePalmMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().quakePalmMaxLevel;
        }

        @Override
        public boolean charged() {
            return true;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            Vec3d origin = caster.getEyePos();
            Vec3d facing = look(caster);
            double range = XiaohezConfig.magic().quakePalmRange;
            Box area = caster.getBoundingBox().expand(range + 1.0D);
            for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> e != caster && e.isAlive())) {
                Vec3d offset = target.getPos().subtract(origin);
                double distance = offset.length();
                if (distance > range || distance < 0.001D || offset.normalize().dotProduct(facing) < CONE_DOT) {
                    continue;
                }
                target.timeUntilRegen = 0;
                // 等级伤害读配置：默认 1 级 100、2 级 225、3 级 450。
                DamageSource quakeSource = QuakePalmDamageSource.of(caster);
                float damage = MagicWard.reduce(target, quakeSource,
                        SpellPower.boostDamage(caster, XiaohezConfig.magic().quakePalmDamage(level)));
                if (damage > 0.0F && target.damage(quakeSource, damage)) {
                    Vec3d push = offset.normalize().multiply(1.6D).add(0.0D, 0.45D, 0.0D);
                    target.setVelocity(target.getVelocity().add(push));
                    target.velocityModified = true;
                }
            }
            sound(caster, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0F, 0.8F);
        }
    }

    /** 献祭。 */
    public static final class Sacrifice implements Spell {
        @Override
        public String path() {
            return "sacrifice";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().sacrificeMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().sacrificeMaxLevel;
        }

        @Override
        public boolean charged() {
            return true;
        }

        @Override
        public boolean canCast(ServerPlayerEntity caster, ItemStack wand, int level) {
            // 耐久已经满了就没必要献祭：不扣宝石、不扣魔力，也不消耗这一次施法。
            return wand.getDamage() > 0 && findGem(caster) >= 0;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            int index = findGem(caster);
            if (index < 0) {
                return;
            }
            caster.getInventory().getStack(index).decrement(1);
            int repaired = Math.min(XiaohezConfig.magic().sacrificeRepairPerLevel * level, wand.getDamage());
            wand.setDamage(wand.getDamage() - repaired);
            caster.sendMessage(Text.translatable("message.xiaohez.sacrifice", repaired), true);
            sound(caster, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1.0F, 1.0F);
        }

        private static int findGem(ServerPlayerEntity caster) {
            PlayerInventory inventory = caster.getInventory();
            for (int i = 0; i < inventory.size(); i++) {
                if (inventory.getStack(i).isOf(ModItems.LIFE_GEM)) {
                    return i;
                }
            }
            return -1;
        }
    }

    /** 灼烧。 */
    public static final class Ignite implements Spell {
        /** 火球飞行速度（格/tick）：1.2 约 24 格/秒，比原版火焰弹快，够当 PvP 道具用。 */
        private static final double FLY_SPEED = 1.2D;

        /** 出生点往准星方向前移的距离，避开施法者自己的碰撞箱。 */
        private static final double SPAWN_OFFSET = 0.8D;

        @Override
        public String path() {
            return "ignite";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().igniteMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().igniteMaxLevel;
        }

        @Override
        public boolean charged() {
            return false;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            Vec3d facing = look(caster);
            // 不用「(世界, 施法者, x, y, z)」那个构造器：它把传入的方向**归一化后再乘 0.1**
            // （见 1.20.1 ExplosiveProjectileEntity 的构造器），也就是无论传多大都只有 0.1 格/tick，
            // 而且出生点直接落在施法者脚底，火球一出来就埋在脚下、几乎不动，看着就是「法术没效果」。
            // 这里改成自己摆位置、自己写速度：powerX/Y/Z 就是每个 tick 的速度，和原版火焰弹同一条路径。
            SmallFireballEntity fireball = new SmallFireballEntity(EntityType.SMALL_FIREBALL, world);
            fireball.setOwner(caster);
            fireball.setPosition(
                    caster.getX() + facing.x * SPAWN_OFFSET,
                    caster.getEyeY() - 0.1D,
                    caster.getZ() + facing.z * SPAWN_OFFSET);
            fireball.powerX = facing.x * FLY_SPEED;
            fireball.powerY = facing.y * FLY_SPEED;
            fireball.powerZ = facing.z * FLY_SPEED;
            fireball.setVelocity(facing.multiply(FLY_SPEED));
            world.spawnEntity(fireball);
            sound(caster, SoundEvents.ITEM_FIRECHARGE_USE, 1.0F, 1.0F);
        }
    }

    /** 唤天。 */
    public static final class Weather implements Spell {
        @Override
        public String path() {
            return "weather";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().weatherMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().weatherMaxLevel;
        }

        @Override
        public boolean charged() {
            return true;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            int duration = 20 * XiaohezConfig.magic().weatherSecondsPerLevel * level;
            if (world.isRaining()) {
                world.setWeather(duration, 0, false, false);
            } else {
                world.setWeather(0, duration, true, false);
            }
            sound(caster, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0F, 1.0F);
        }
    }

    /** 引雷。 */
    public static final class Lightning implements Spell {
        /** 前置：灼烧练到 2 级。 */
        @Override
        public Spell prerequisite() {
            return ModSpells.IGNITE;
        }

        @Override
        public String path() {
            return "lightning";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().lightningMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().lightningMaxLevel;
        }

        @Override
        public boolean charged() {
            return false;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            double range = XiaohezConfig.magic().lightningRange;
            int bolts = XiaohezConfig.magic().lightningBoltsPerLevel * level;
            HitResult hit = caster.raycast(range, 1.0F, false);
            BlockPos pos = hit instanceof BlockHitResult block
                    ? block.getBlockPos()
                    : BlockPos.ofFloored(caster.getEyePos().add(look(caster).multiply(range)));
            for (int i = 0; i < bolts; i++) {
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                if (bolt == null) {
                    continue;
                }
                double x = pos.getX() + 0.5D + (i == 0 ? 0.0D : (i % 2 == 0 ? 1.5D : -1.5D));
                double z = pos.getZ() + 0.5D + (i >= 2 ? 1.5D : 0.0D);
                bolt.refreshPositionAfterTeleport(x, pos.getY() + 1.0D, z);
                world.spawnEntity(bolt);
            }
            sound(caster, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0F, 1.0F);
        }
    }

    /** 召唤。 */
    public static final class Summon implements Spell {
        @Override
        public String path() {
            return "summon";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().summonMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().summonMaxLevel;
        }

        @Override
        public boolean charged() {
            return true;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            Vec3d facing = look(caster);
            int count = XiaohezConfig.magic().summonCountPerLevel * level;
            int summoned = 0;
            for (int i = 0; i < count; i++) {
                WolfEntity wolf = EntityType.WOLF.create(world);
                if (wolf == null) {
                    continue;
                }
                double angle = (i - (count - 1) / 2.0D) * 0.6D;
                double dx = -facing.z * angle;
                double dz = facing.x * angle;
                wolf.refreshPositionAfterTeleport(caster.getX() + dx + facing.x, caster.getY(), caster.getZ() + dz + facing.z);
                // 血量 = 配置的每级血量 × 等级，默认 3×等级（1 级 3 点，原版狼 8 点）。
                double health = XiaohezConfig.magic().summonHealthPerLevel * (double) level;
                var maxHealth = wolf.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
                if (maxHealth != null) {
                    maxHealth.setBaseValue(health);
                }
                wolf.setHealth((float) health);
                wolf.setTamed(true);
                wolf.setOwner(caster);
                world.spawnEntity(wolf);
                summoned++;
            }
            if (summoned > 0) {
                sound(caster, SoundEvents.ENTITY_WOLF_AMBIENT, 1.0F, 1.0F);
            }
        }
    }

    /** 户口木全：便携式的启，给附近其他玩家挂上 7×等级 秒的失明/虚弱/缓慢 + 启的诅咒。 */
    public static final class Hukou implements Spell {
        private static final int SLOWNESS_AMPLIFIER = 1; // 缓慢 II，和启一样
        private static final int BLINDNESS_AMPLIFIER = 0;
        private static final int WEAKNESS_AMPLIFIER = 0;

        @Override
        public String path() {
            return "hukou";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().hukouMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().hukouMaxLevel;
        }

        @Override
        public boolean charged() {
            return false;
        }

        @Override
        public boolean canCast(ServerPlayerEntity caster, ItemStack wand, int level) {
            // 附近没别的玩家就不放，省得白扣魔力。
            return !targets(caster).isEmpty();
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            int ticks = 20 * XiaohezConfig.magic().hukouSecondsPerLevel * level;
            for (ServerPlayerEntity target : targets(caster)) {
                target.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.SLOWNESS, ticks, SLOWNESS_AMPLIFIER, false, false, true));
                target.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.BLINDNESS, ticks, BLINDNESS_AMPLIFIER, false, false, true));
                target.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.WEAKNESS, ticks, WEAKNESS_AMPLIFIER, false, false, true));
                target.addStatusEffect(new StatusEffectInstance(
                        ModEffects.QI_EFFECT, ticks, 0, false, false, true));
                target.sendMessage(Text.translatable("message.xiaohez.hukou.hit"), true);
            }
            sound(caster, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 1.0F, 1.2F);
        }

        /** 半径内除自己以外的玩家（半径读配置，默认 5 格）。 */
        private static List<ServerPlayerEntity> targets(ServerPlayerEntity caster) {
            double squared = XiaohezConfig.magic().hukouRange * XiaohezConfig.magic().hukouRange;
            List<ServerPlayerEntity> found = new ArrayList<>();
            for (ServerPlayerEntity other : caster.getServerWorld().getPlayers()) {
                if (other != caster && other.squaredDistanceTo(caster) <= squared) {
                    found.add(other);
                }
            }
            return found;
        }
    }
    /** 末影闪现：往准星方向瞬移，找不到安全落点就不动。 */
    /** 激流：朝视线方向把自己弹出去，跟水里用激流三叉戟一个手感，但不需要水。 */
    public static final class Torrent implements Spell {
        private static final double POWER = 2.2D;
        private static final double LIFT = 0.55D;

        @Override
        public String path() {
            return "torrent";
        }

        @Override
        public int baseMana() {
            return 2;
        }

        @Override
        public int maxLevel() {
            return 1;
        }

        @Override
        public boolean charged() {
            return false;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            Vec3d look = look(caster);
            caster.setVelocity(look.x * POWER, LIFT + look.y * POWER, look.z * POWER);
            caster.velocityModified = true;
            caster.fallDistance = 0.0F;
            ServerWorld world = caster.getServerWorld();
            world.spawnParticles(net.minecraft.particle.ParticleTypes.SPLASH,
                    caster.getX(), caster.getY() + 1.0D, caster.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.2D);
            sound(caster, SoundEvents.ITEM_TRIDENT_RIPTIDE_3, 1.0F, 1.0F);
        }
    }

    public static final class EnderStep implements Spell {
        /** 最远距离：准星 50 格内指哪去哪。 */
        private static final double MAX_RANGE = 50.0D;
        /** 落点搜索：以准星命中的点为中心，横竖各找几格。 */
        private static final int SIDE_SEARCH = 2;
        private static final int UP_SEARCH = 2;
        private static final int DOWN_SEARCH = 4;

        @Override
        public String path() {
            return "enderstep";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().enderstepMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().enderstepMaxLevel;
        }

        @Override
        public boolean charged() {
            return false;
        }

        /** 消耗 = 实际传送格数 ÷ 法术等级（保留整数），最少 1 点。 */
        @Override
        public int manaCost(ServerPlayerEntity caster, ItemStack wand, int level) {
            Vec3d landing = resolveLanding(caster);
            if (landing == null) {
                return 1;
            }
            int distance = (int) Math.floor(caster.getPos().distanceTo(landing));
            return Math.max(1, distance / Math.max(1, level));
        }

        /** 准星 50 格内没有能站的地方就不放，免得白花魔力。 */
        @Override
        public boolean canCast(ServerPlayerEntity caster, ItemStack wand, int level) {
            return resolveLanding(caster) != null;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            Vec3d landing = resolveLanding(caster);
            if (landing == null) {
                sound(caster, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.6F, 0.6F);
                return;
            }
            Vec3d from = caster.getPos();
            world.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                    from.x, from.y + 0.6D, from.z, 40, 0.3D, 0.6D, 0.3D, 0.1D);
            caster.teleport(world, landing.x, landing.y, landing.z, caster.getYaw(), caster.getPitch());
            caster.fallDistance = 0.0F;
            world.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                    landing.x, landing.y + 0.6D, landing.z, 40, 0.3D, 0.6D, 0.3D, 0.1D);
            sound(caster, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0F, 1.0F);
        }

        /** 准星指到的那一点，再在附近找「脚下有方块 + 两格空气」的落脚位置；找不到返回 null。 */
        private static Vec3d resolveLanding(ServerPlayerEntity caster) {
            ServerWorld world = caster.getServerWorld();
            Vec3d eye = caster.getEyePos();
            Vec3d facing = look(caster);
            Vec3d end = eye.add(facing.multiply(MAX_RANGE));
            net.minecraft.util.hit.BlockHitResult hit = world.raycast(new net.minecraft.world.RaycastContext(
                    eye, end, net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, caster));
            Vec3d aim = hit.getType() == HitResult.Type.MISS
                    ? end
                    : hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.6D));
            BlockPos base = BlockPos.ofFloored(aim);
            for (int dy = UP_SEARCH; dy >= -DOWN_SEARCH; dy--) {
                for (int dx = -SIDE_SEARCH; dx <= SIDE_SEARCH; dx++) {
                    for (int dz = -SIDE_SEARCH; dz <= SIDE_SEARCH; dz++) {
                        BlockPos feet = base.add(dx, dy, dz);
                        if (standable(world, feet)) {
                            return Vec3d.ofBottomCenter(feet);
                        }
                    }
                }
            }
            // 半空中（例如飞行时指天）：准星那一格是空气就直接过去。
            if (world.getBlockState(base).isAir() && world.getBlockState(base.up()).isAir()) {
                return Vec3d.ofBottomCenter(base);
            }
            return null;
        }

        private static boolean standable(ServerWorld world, BlockPos feet) {
            return world.getBlockState(feet).isAir()
                    && world.getBlockState(feet.up()).isAir()
                    && !world.getBlockState(feet.down()).isAir();
        }
    }

    /** 虚空凝视：前方锥形内的生物被抬起并缓慢，等级只影响时长。 */
    public static final class VoidGaze implements Spell {
        /** 锥形判定的点积阈值。 */
        private static final double CONE_DOT = 0.4D;
        /** 作用距离。 */
        private static final double RANGE = 8.0D;
        /** 每级持续秒数。 */
        private static final int SECONDS_PER_LEVEL = 3;

        @Override
        public String path() {
            return "voidgaze";
        }

        @Override
        public int baseMana() {
            return XiaohezConfig.magic().voidgazeMana;
        }

        @Override
        public int maxLevel() {
            return XiaohezConfig.magic().voidgazeMaxLevel;
        }

        @Override
        public boolean charged() {
            return true;
        }

        @Override
        public void cast(ServerPlayerEntity caster, ItemStack wand, int slotIndex, int level) {
            ServerWorld world = caster.getServerWorld();
            Vec3d origin = caster.getEyePos();
            Vec3d facing = look(caster);
            int ticks = SECONDS_PER_LEVEL * level * 20;
            Box area = caster.getBoundingBox().expand(RANGE + 1.0D);
            for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> e != caster && e.isAlive())) {
                Vec3d offset = target.getPos().subtract(origin);
                double distance = offset.length();
                if (distance > RANGE || distance < 0.001D || offset.normalize().dotProduct(facing) < CONE_DOT) {
                    continue;
                }
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, ticks, 0), caster);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, 1), caster);
                world.spawnParticles(net.minecraft.particle.ParticleTypes.REVERSE_PORTAL,
                        target.getX(), target.getBodyY(0.5D), target.getZ(), 20, 0.3D, 0.5D, 0.3D, 0.02D);
            }
            sound(caster, SoundEvents.ENTITY_ENDERMAN_SCREAM, 1.2F, 0.7F);
        }
    }

}
