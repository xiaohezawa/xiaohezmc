# XiaohezMC (xiaohez)

Minecraft 1.20.1 Fabric 模组，包名 `bck.xahz.fabricmc.demo.def`，modid `xiaohez`。

## 内容

### 1. 实体：写着启的大铁块（seven）
- 注册 ID：`xiaohez:qi`，0.5 格见方的立方体（和小硫方怪差不多大）
- **有完整物理**：继承 `MobEntity`，受重力影响会下落、与方块碰撞、有 0.5×0.5 碰撞箱，
  玩家可以站在上面/推动它；无敌（只有虚空能移除），不会自然消失
- 六面共用同一张贴图：`src/main/resources/assets/xiaohez/textures/entity/qi.png`
  （已使用你提供的贴图，128×128）
- 特效（服务端每 tick 判定，范围 `qi_range` 格）：
  - 进入范围：持续获得 **缓慢 II + 失明 + 启的诅咒（xiaohez:qi_effect）**
  - **启的诅咒**：和中毒一样周期性扣血，但每次扣 **2 滴（1 颗心）**；伤害间隔
    `qi_effect_interval_ticks`（默认 40 tick = 2 秒），效果持续 `qi_effect_duration_ticks`
    （默认 60 tick = 3 秒），两个参数都可用 `/xhz config` 修改。伤害计时基于世界时间，
    实体每 tick 刷新效果不会推迟扣血。护甲无法减免，可以致死；被它杀死时死亡信息
    显示 **“XXX被启砸死了”**（伤害类型 `xiaohez:qi_effect`，数据驱动，
    见 `data/xiaohez/damage_type/qi_effect.json`）
  - 离开范围：三个效果都只再维持 **2 秒**（40 tick）
  - 受影响期间，实体与每个受影响玩家之间显示一条**原版同款栓绳**（数据同步驱动，
    支持同时多名玩家；离开范围立即消失）
  - 玩家刚被"拴住"时在聊天框广播 **“XXX被启拴住了！”**，同世界内所有大铁块
    共享 1 秒冷却，不会刷屏；同一玩家离开后再进入会重新播报

### 2. 物品：启
- 注册 ID：`xiaohez:qi_item`，贴图为原版铁块
- 对方块右键：像生物生成蛋一样在点击面生成 `xiaohez:qi` 并消耗 1 个（创造模式不消耗）
- 合成配方：

|      |      |      |
|------|------|------|
| 泥土 | 泥土 | 泥土 |
| 泥土 | 泥土 | 泥土 |
|      | 泥土 |      |

  即 `DDD / DDD / 空D空`，输出 1 个「启」。

### 3. 命令
- 需要作弊 / OP（权限等级 2）。命令 ID 为 `xiaohez:xhz`；Minecraft 的 Brigadier
  解析器不允许命令名带冒号，所以实际可执行形式是 `/xhz`（简写）和 `/xiaohez xhz`：
  - `/xhz config` — 查看当前全部配置
  - `/xhz config qi_range <1~128>` — 触发范围，默认 5 格
  - `/xhz config qi_effect_interval <1~1200>` — 启的诅咒伤害间隔（tick），默认 40（2 秒）
  - `/xhz config qi_effect_duration <1~72000>` — 启的诅咒持续时间（tick），默认 60（3 秒）
- 配置持久化到 `config/xiaohez.json`，命令修改后立即生效并写盘：
```json
{
  "qi_range": 5,
  "qi_effect_interval_ticks": 40,
  "qi_effect_duration_ticks": 60
}
```

## 构建

环境要求：JDK 17（编译）+ 联网（首次构建需下载依赖，已配置阿里云等国内镜像源加速）。

```bash
cd XiaohezMC
./gradlew build
```

产物：`build/libs/xiaohez-1.0.0.jar`（放进 mods 文件夹即可）。

常用开发命令：
- `./gradlew runClient` — 启动开发客户端（可实时测试贴图/模型/栓绳）
- `./gradlew runServer` — 启动开发服务端
- `./gradlew genSources` — 生成 Minecraft 反编译源码用于 IDE 跳转

## 版本说明
- Minecraft 1.20.1，Yarn `1.20.1+build.10`
- Fabric Loader `0.15.11`，Fabric API `0.92.2+1.20.1`
- Fabric Loom `1.17.21`，Gradle 9.5.1（gradlew 已配置腾讯云镜像下载）
