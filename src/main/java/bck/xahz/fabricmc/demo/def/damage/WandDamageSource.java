package bck.xahz.fabricmc.demo.def.damage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;

/** 施法杖左键普攻：和 Fruit 一样走 magic（无视护甲），死亡提示单独一套。 */
public class WandDamageSource extends DamageSource {
    public WandDamageSource(RegistryEntry<DamageType> type, Entity attacker) {
        super(type, attacker);
    }

    public static WandDamageSource of(LivingEntity attacker) {
        return new WandDamageSource(attacker.getDamageSources().magic().getTypeRegistryEntry(), attacker);
    }

    @Override
    public Text getDeathMessage(LivingEntity entity) {
        Entity attacker = this.getAttacker();
        String key = attacker == null ? "death.attack.xiaohez.wand" : "death.attack.xiaohez.wand.player";
        return Text.translatable(key, entity.getDisplayName(), attacker == null ? "" : attacker.getDisplayName());
    }
}
