package bck.xahz.fabricmc.demo.def.entity;

import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import bck.xahz.fabricmc.demo.def.effect.QiEffect;
import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import bck.xahz.fabricmc.demo.def.damage.QuakePalmDamageSource;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The "big iron block with qi written on it" entity.
 *
 * <p>Extends {@link MobEntity} so it has full physics: gravity, block
 * collisions and a real hitbox. It never moves on its own, but it is a real
 * mob: 100 HP, and it can be beaten down like any other mob (it drops 7 dirt
 * when killed).</p>
 *
 * <p>While a player is within {@code qi_range} blocks, they receive
 * Slowness II and Blindness. Both effects are continuously refreshed. When
 * the player leaves the radius, the effects are set to exactly two seconds
 * and then allowed to expire normally.</p>
 *
 * <p>Affected player ids are synced to the client through a tracked
 * {@link NbtCompound} so the renderer can draw a leash between the block and
 * each affected player.</p>
 */
public class QiEntity extends MobEntity {
    public static final TrackedData<NbtCompound> AFFECTED_PLAYERS =
            DataTracker.registerData(QiEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);

    private static final int EFFECT_DURATION_TICKS = 40; // 2 seconds (slowness/blindness residual)
    private static final int REFRESH_PADDING_TICKS = 5;
    private static final int SLOWNESS_AMPLIFIER = 1; // Slowness II
    private static final int BLINDNESS_AMPLIFIER = 0; // Blindness I
    private static final int WEAKNESS_AMPLIFIER = 0; // Weakness I（近战每级 -4 伤害）

    /**
     * Minimum interval between "X被启拴住了！" announcements, shared by all
     * qi entities in the same world so messages never spam the chat.
     */
    private static final long ANNOUNCE_INTERVAL_TICKS = 20; // 1 second

    private final Set<UUID> affectedPlayers = new HashSet<>();
    private final Set<UUID> announcedPlayers = new HashSet<>();

    private static ServerWorld lastAnnounceWorld;
    private static long lastAnnounceTime = Long.MIN_VALUE;

    public QiEntity(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createQiAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 100.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initGoals() {
        // No AI goals: the block stands still, physics still applies.
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(AFFECTED_PLAYERS, createLeashData(new int[0]));
    }

    @Override
    protected void mobTick() {
        super.mobTick();

        if (getWorld() instanceof ServerWorld serverWorld) {
            tickAura(serverWorld);
        }
    }

    private void tickAura(ServerWorld serverWorld) {
        double range = XiaohezConfig.qi().range;
        double rangeSquared = range * range;
        Set<UUID> currentPlayers = new HashSet<>();
        List<Integer> affectedIds = new ArrayList<>();

        for (ServerPlayerEntity player : serverWorld.getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }

            if (player.squaredDistanceTo(this) <= rangeSquared) {
                currentPlayers.add(player.getUuid());
                affectedIds.add(player.getId());
                applyEffectsInRange(player);
            }
        }

        // Players that were affected last tick but are no longer inside get a
        // fresh two-second duration, so the effect ends exactly two seconds
        // after they leave the radius.
        for (UUID uuid : affectedPlayers) {
            if (currentPlayers.contains(uuid)) {
                continue;
            }

            ServerPlayerEntity player = serverWorld.getServer().getPlayerManager().getPlayer(uuid);
            if (player != null && player.isAlive() && !player.isSpectator()) {
                applyEffectsOnLeave(player);
            }
        }

        affectedPlayers.clear();
        affectedPlayers.addAll(currentPlayers);

        // Drop qi_effect kill attribution for players that left this entity's range.
        QiEffect.ACTIVE_SOURCES.entrySet().removeIf(entry -> {
            if (entry.getValue() == this && !currentPlayers.contains(entry.getKey())) {
                QiEffect.LAST_DAMAGE_TICKS.remove(entry.getKey());
                return true;
            }
            return false;
        });

        syncLeashData(affectedIds);
        announceNewLeashedPlayers(serverWorld, currentPlayers);
    }

    private void syncLeashData(List<Integer> playerIds) {
        NbtCompound data = createLeashData(playerIds.stream().mapToInt(Integer::intValue).toArray());
        if (!data.equals(this.dataTracker.get(AFFECTED_PLAYERS))) {
            this.dataTracker.set(AFFECTED_PLAYERS, data);
        }
    }

    private static NbtCompound createLeashData(int[] playerIds) {
        NbtCompound compound = new NbtCompound();
        compound.putIntArray("players", playerIds);
        return compound;
    }

    private void announceNewLeashedPlayers(ServerWorld serverWorld, Set<UUID> currentPlayers) {
        long now = serverWorld.getTime();
        boolean canAnnounce = lastAnnounceWorld != serverWorld
                || now - lastAnnounceTime >= ANNOUNCE_INTERVAL_TICKS;

        if (canAnnounce) {
            for (UUID uuid : currentPlayers) {
                if (announcedPlayers.contains(uuid)) {
                    continue;
                }

                ServerPlayerEntity player = serverWorld.getServer().getPlayerManager().getPlayer(uuid);
                if (player == null) {
                    continue;
                }

                announcedPlayers.add(uuid);
                lastAnnounceWorld = serverWorld;
                lastAnnounceTime = now;
                serverWorld.getServer().getPlayerManager().broadcast(
                        Text.translatable("message.xiaohez.qileashed", player.getDisplayName()),
                        false
                );
                break; // one announcement per tick at most
            }
        }

        // Players who left the range may be announced again on re-entry.
        announcedPlayers.retainAll(currentPlayers);
    }

    private void applyEffectsInRange(ServerPlayerEntity player) {
        // 第一次被启拴住就给「被启拴住了……」进度（重复调用是安全的）。
        ModAdvancements.grant(player, "leashed_by_qi", "code");

        int refresh = EFFECT_DURATION_TICKS + REFRESH_PADDING_TICKS;
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.SLOWNESS, refresh, SLOWNESS_AMPLIFIER, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.BLINDNESS, refresh, BLINDNESS_AMPLIFIER, false, false, true));
        // 虚弱：让被拴住的玩家很难靠近战反打把它打死。
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.WEAKNESS, refresh, WEAKNESS_AMPLIFIER, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(
                ModEffects.QI_EFFECT,
                XiaohezConfig.qi().effectDurationTicks + REFRESH_PADDING_TICKS,
                0, false, false, true));

        // Remember which block is poisoning this player for kill attribution.
        QiEffect.ACTIVE_SOURCES.put(player.getUuid(), this);
    }

    private void applyEffectsOnLeave(ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.SLOWNESS, EFFECT_DURATION_TICKS, SLOWNESS_AMPLIFIER, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.BLINDNESS, EFFECT_DURATION_TICKS, BLINDNESS_AMPLIFIER, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.WEAKNESS, EFFECT_DURATION_TICKS, WEAKNESS_AMPLIFIER, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(
                ModEffects.QI_EFFECT,
                XiaohezConfig.qi().effectDurationTicks,
                0, false, false, true));

        // Keep attribution alive while the residual effect is ticking down.
        QiEffect.ACTIVE_SOURCES.put(player.getUuid(), this);
    }

    @Override
    public void remove(RemovalReason reason) {
        // Drop any pending kill attribution pointing at this entity.
        QiEffect.ACTIVE_SOURCES.values().removeIf(source -> source == this);
        super.remove(reason);
    }

    /**
     * 「写着启的大铁块」只吃「老吴撼地掌」这一种伤害，别的途径一律免疫；
     * 虚空例外，不然掉进去就永远卡在那里了。
     */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source instanceof QuakePalmDamageSource) {
            return false;
        }
        return !source.getTypeRegistryEntry().matchesKey(DamageTypes.OUT_OF_WORLD);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        // 被击败后掉落 7 个泥土（不给原版掉落表，直接掉）。
        this.dropStack(new ItemStack(Items.DIRT, 7));
    }

    @Override
    protected Identifier getLootTableId() {
        // No drops.
        return null;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }
}
