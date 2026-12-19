package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.enchantment.MagicWard;
import bck.xahz.fabricmc.demo.def.advancement.ModAdvancements;
import bck.xahz.fabricmc.demo.def.damage.FruitDamageSource;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * Fruit：9 个下界合金块合成的范围攻击武器，继承原版 {@link SwordItem}。
 *
 * <p>右键挥击：对自己前方（约 75° 锥形、8 格内）的**所有**活着的生物造成 50 点无视护甲伤害，
 * 并把它们推开。用这个伤害至少击杀一个生物会拿到「我真生气了」进度。</p>
 */
public class FruitItem extends SwordItem {
    /** 每个目标扣的血量。 */
    public static final float AOE_DAMAGE = 50.0F;

    /** 前方最远距离。 */
    public static final double RANGE = 8.0D;

    /** 锥形判定：视线方向与目标方向的点积下限（0.25 约等于 75° 半角）。 */
    public static final double CONE_DOT = 0.25D;

    /** 右键冷却，防止一秒一炸。 */
    public static final int COOLDOWN_TICKS = 60;

    /** 击退强度。 */
    private static final double KNOCKBACK = 1.2D;

    /** Fruit 自己的工具材质：耐久 3000、可附魔，用下界合金块修。 */
    public static final ToolMaterial FRUIT_MATERIAL = new ToolMaterial() {
        @Override
        public int getDurability() {
            return 3000;
        }

        @Override
        public float getMiningSpeedMultiplier() {
            return 1.0F;
        }

        @Override
        public float getAttackDamage() {
            return 0.0F;
        }

        @Override
        public int getMiningLevel() {
            return 4;
        }

        @Override
        public int getEnchantability() {
            return 15;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.ofItems(Items.NETHERITE_BLOCK);
        }
    };

    /** 每个目标扣的血量；子类可以覆写（热带水果就是 500）。 */
    public float getAoeDamage() {
        return AOE_DAMAGE;
    }

    public FruitItem(Settings settings) {
        super(FRUIT_MATERIAL, 0, -2.4F, settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return TypedActionResult.success(stack);
        }

        Vec3d eye = user.getEyePos();
        Vec3d look = user.getRotationVec(1.0F).normalize();
        Box box = user.getBoundingBox().stretch(look.multiply(RANGE)).expand(RANGE / 2.0D);

        List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, box,
                target -> target != user && target.isAlive() && inFront(eye, look, target.getPos()));

        int killed = 0;
        for (LivingEntity target : targets) {
            FruitDamageSource source = new FruitDamageSource(
                    user.getDamageSources().magic().getTypeRegistryEntry(), user);
            float dealt = MagicWard.reduce(target, source, getAoeDamage());
            if (dealt > 0.0F && target.damage(source, dealt) && !target.isAlive()) {
                killed++;
            }
            Vec3d push = target.getPos().subtract(eye);
            if (push.lengthSquared() > 0.01D) {
                push = push.normalize().multiply(KNOCKBACK).add(0.0D, 0.35D, 0.0D);
                target.addVelocity(push.x, push.y, push.z);
                target.velocityModified = true;
            }
        }

        if (killed > 0 && user instanceof ServerPlayerEntity serverPlayer) {
            ModAdvancements.grant(serverPlayer, "really_angry", "code");
        }

        // 攻击音效：原版爆炸声，音量开大一点保证听得见。
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 2.0F, 1.0F);
        user.getItemCooldownManager().set(this, COOLDOWN_TICKS);
        return TypedActionResult.success(stack);
    }

    /** 目标是否在前方锥形内。 */
    private static boolean inFront(Vec3d eye, Vec3d look, Vec3d pos) {
        Vec3d to = pos.subtract(eye);
        if (to.lengthSquared() < 0.01D) {
            return true;
        }
        return look.dotProduct(to.normalize()) > CONE_DOT;
    }

}
