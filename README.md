# XiaohezMC (xiaohez)

Minecraft 1.20.1 Fabric 模组，包名 `bck.xahz.fabricmc.demo.def`，modid `xiaohez`。
内容包括一个「启」实体、一个「启」物品，以及配套命令。

## 实体：启

- 注册 ID `xiaohez:qi`，0.5 格见方的立方体。
- 继承 `MobEntity`：受重力、与方块碰撞，碰撞箱 0.5×0.5，可以站上去、可以推动；无敌，只有虚空能移除，不会自然消失。
- 贴图六面共用：`src/main/resources/assets/xiaohez/textures/entity/qi.png`（128×128）。
- 特效（服务端每 tick 判定，范围 `qi_range` 格）：
  - 进入范围：持续获得**缓慢 II + 失明 + 启的诅咒**（`xiaohez:qi_effect`）。
  - **启的诅咒**：周期性扣血，每次 2 滴（1 颗心），间隔 `qi_effect_interval_ticks`（默认 40 tick），持续 `qi_effect_duration_ticks`（默认 60 tick），两项都可用 `/xhz config` 修改。护甲无法减免，可以致死，死亡信息为「XXX被启砸死了」。
  - 离开范围：三种效果再维持 2 秒（40 tick）。
  - 受影响期间，实体与每个受影响玩家之间显示一条原版同款栓绳；玩家刚被拴住时同世界广播「XXX被启拴住了！」，1 秒冷却防刷屏。

## 物品：启

- 注册 ID `xiaohez:qi_item`，使用原版铁块贴图。
- 对方块右键：在点击面生成 `xiaohez:qi` 并消耗 1 个（创造模式不消耗）。
- 合成配方：

|      |      |      |
|------|------|------|
| 泥土 | 泥土 | 泥土 |
| 泥土 | 泥土 | 泥土 |
|      | 泥土 |      |

即 `DDD / DDD / 空D空`，输出 1 个「启」。

## 命令

需要作弊 / OP（权限等级 2）。命令 ID 为 `xiaohez:xhz`，由于 Brigadier 不允许命令名带冒号，实际执行形式是 `/xhz`（或 `/xiaohez xhz`）。

- `/xhz config` — 查看当前全部配置
- `/xhz config qi_range <1~128>` — 触发范围，默认 5 格
- `/xhz config qi_effect_interval <1~1200>` — 诅咒伤害间隔（tick），默认 40
- `/xhz config qi_effect_duration <1~72000>` — 诅咒持续时间（tick），默认 60

配置持久化在 `config/xiaohez.json`，命令修改后立即生效并写盘：

```json
{
  "qi_range": 5,
  "qi_effect_interval_ticks": 40,
  "qi_effect_duration_ticks": 60
}
```

## 构建

```bash
./gradlew build
```

产物 `build/libs/xiaohez-1.0.0.jar`，放进 `mods/` 即可。