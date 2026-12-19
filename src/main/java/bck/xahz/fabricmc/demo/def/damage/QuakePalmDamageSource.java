package bck.xahz.fabricmc.demo.def.damage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;

/**
 * 「老吴撼地掌」的伤害源：走玩家攻击那一套（所以受护甲影响），死亡提示单独一套。
 * 「写着启的大铁块」只认这一个伤害源，见 QiEntity#isInvulnerableTo。
 */
public class QuakePalmDamageSource extends DamageSource {
    public QuakePalmDamageSource(RegistryEntry<DamageType> type, Entity attacker) {
        super(type, attacker);
    }

    public static QuakePalmDamageSource of(LivingEntity attacker) {
        PlayerEntity player = attacker instanceof PlayerEntity p ? p : null;
        RegistryEntry<DamageType> type = player == null
                ? attacker.getDamageSources().generic().getTypeRegistryEntry()
                : player.getDamageSources().playerAttack(player).getTypeRegistryEntry();
        return new QuakePalmDamageSource(type, attacker);
    }

    @Override
    public Text getDeathMessage(LivingEntity entity) {
        Entity attacker = this.getAttacker();
        String key = attacker == null ? "death.attack.xiaohez.quake_palm" : "death.attack.xiaohez.quake_palm.player";
        return Text.translatable(key, entity.getDisplayName(), attacker == null ? "" : attacker.getDisplayName());
    }
}
