package bck.xahz.fabricmc.demo.def.item;

import bck.xahz.fabricmc.demo.def.entity.MhcEntity;
import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/**
 * 风扇断电器（{@code xiaohez:mhc}）：继承原版 {@link Item}，贴图直接借用原版煤炭。
 *
 * <p>右键当投掷物扔出去（和雪球一个手感），砸中玩家就全服广播并让对方「闷热」。</p>
 */
public class MhcItem extends Item {
    /** 投掷后的小冷却，防止连点。 */
    public static final int COOLDOWN_TICKS = 20;

    public MhcItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, 0.5F,
                0.4F / (world.getRandom().nextFloat() * 0.4F + 0.8F));

        if (!world.isClient()) {
            MhcEntity entity = new MhcEntity(ModEntities.MHC, user, world);
            entity.setItem(stack);
            entity.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.5F, 1.0F);
            world.spawnEntity(entity);
        }

        if (!user.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        user.getItemCooldownManager().set(this, COOLDOWN_TICKS);
        return TypedActionResult.success(stack);
    }

}
