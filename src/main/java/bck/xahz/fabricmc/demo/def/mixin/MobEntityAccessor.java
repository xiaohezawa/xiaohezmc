package bck.xahz.fabricmc.demo.def.mixin;

import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 只为拿到 {@link MobEntity} 的 {@code goalSelector}。
 *
 * <p>原版字段是 protected，模组侧没法直接访问，所以用 accessor mixin 开一个只读入口，
 * 给村民注册自定义 AI 用——不动任何原版逻辑。</p>
 */
@Mixin(MobEntity.class)
public interface MobEntityAccessor {
    @Accessor("goalSelector")
    GoalSelector xiaohez$getGoalSelector();
}
