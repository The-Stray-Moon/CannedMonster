# CannedMonster

Ordered native entity fusion

- mod id：cannedmonster
- Java 包名 / Gradle group：cc.sighs.cannedmonster
- 作者：CannedMonster
- 声明的许可证：MIT

## 本地目录

主项目已直接放在 `D:\work\CannedMonster`，不再有外层 `cannedmonster/` 子目录。Git 仓库和未提交修改一并保留。

- Minecraft 1.21.1 参考源码：`build/minecraft-1.21.1/`；Minecraft 26.1 / NeoForge 26.1 参考源码：`build/minecraft-26.1/`、`build/neoforge-26.1-sources/`。均仅供阅读，不参与模组编译，不提交 Git。
- NeoForge 1.21.1 工程：`targets/neoforge-1.21.1/`；Forge 1.20.1 迁移工程：`targets/forge-1.20.1/`。
- IDE：单版本打开上述 target，或打开 `idea-workspace/` 使用全版本浏览模式；旧路径打开的 IDEA 工程需要重新打开新路径并刷新 Gradle。

原 `source-study/` 中的其他参考仓库、旧模板和缓存已删除。参考源码位于构建目录，手动清空根 `build/` 时也会删除；在 target 目录执行 `clean build` 不影响这份根目录参考源码。

## 公共核心与版本后端

NeoForge 1.21.1 仍是主要开发和验证版本，但公共层不再等同于 1.21.1 的整套 API 实现。1.20.1、1.21.1、26.1 均完整编译 `common/src/main/java`，已移除业务文件替换式 `commonJava exclude`。

- 公共核心只维护一份融合会话、属性原始快照/均值、玩家速度、融合与取出、伤害/掉落调度、追击、外观/骑乘同步，以及罐头使用和投掷返还状态机。
- target 的 `platform` 只适配确有差异的属性、NBT/组件、实体创建/保存、原生伤害句柄和网络发送；原生物品/投掷实体类只承接版本签名。属性快照用规范化字符串键，不向业务层传播 `ResourceLocation`/`Identifier`。
- `platformJava` 显式选择兼容 API 胶水源码：`common/src/legacy/java` 用于 1.20.1/1.21.1 的旧投掷基类、战利品接口和旧渲染入口；`common/src/modern/java` 用于 1.21.1/26.1 的 Holder 属性接口。26.1 渲染后端仍独立，裁剪算法继续共用。不新增 Gradle 模块、不复制源码到 build、不做运行时版本分支。
- 编译前的 `verifySharedSources` 拒绝已接入后端的目标过滤公共核心，并检查重复类归属，防止重新出现整类覆盖。

### 本轮重构验证（2026-11-19）

- 构建：`clean build verifyHotDebug` 在 NeoForge 1.21.1、Forge 1.20.1（offline，依赖缓存可用）和 NeoForge 26.1 均通过；当前测试数依次为 102、42、41，零失败。独立 `./gradlew -p common build` 也通过（41 项测试）。`verifySharedSources` 确认三个目标均完整编译公共核心，没有 Java 源码 `exclude`。
- 成品包：检查了每个最终 jar（1.21.1 的内嵌 `game.jar`），均包含同一套 `BaseCanItem`、`FusionRuntime`、`RidingSync` 和 `FusionLoot`，未由 target 同名业务类覆盖。
- AutoJS shared-core 探针：Forge 1.20.1 成品客户端加载后，真实融合/剥离算法、成员不入世界、属性均值、实体存档/加载、物种顺序、大型罐捕获/还原及超容量拒绝共 11 项断言通过。后续玩家融合及真实投掷 tick 检查未完成：新建生存世界的玩家死亡导致 `FusionRuntime.attach` 拒绝 dead body；之后短生命周期 Rhino 求值上下文也无法跨调用保存 projectile probe，未把该部分记为通过。
- 启动阻塞：NeoForge 1.21.1 packaged client 原有的 `AppearanceDataAccess` Mixin 目标类型错误已改为抽象类 Mixin，成品客户端可到主菜单并进入世界，本轮空间回归即在该成品上运行；NeoForge 26.1 packaged client 仍在构造期 `FusionRuntime.initialize` 报 binding slots 未安装，AutoJS 虽启动但没有可用 world side。故 26.1 的运行行为尚未验证；本轮不宣称三个目标功能兼容回归全部通过。

## 怪物罐头玩法（NeoForge 1.21.1）

八个物品按提供的 48×48 九宫格原图顺序切成原生 16×16 材质，已加入创造模式“工具与实用物品”栏，中英文名称齐全。

| 名称 | ID（前缀 cannedmonster:） | 行为 |
| --- | --- | --- |
| 铁罐头 | iron_can | 普通罐头的合成材料 |
| 怪物罐头 | monster_can | 空罐右键生物捕捉；满罐右键方块释放，右键生物融合；空罐右键融合生物可逐个剥离成员并装入罐头，不能整体捕捉；满罐长按右键后松开可融入自身，空罐长按右键后松开可取回体内成员 |
| 投掷型怪物罐头 | throwable_monster_can | 只支持蓄力投掷，不进行直接生物/方块交互；命中生物可捕捉或剥离融合成员，命中玩家可融合/取出；竖直上抛可命中自己 |
| 铁大罐头 | large_iron_can | 大型和随机罐头的合成材料 |
| 怪物大罐头 | large_monster_can | 同手持普通型，可捕捉/储存融合生物；满罐长按右键后松开融入自身，空罐一次性取回体内全部成员 |
| 投掷型怪物大罐头 | throwable_large_monster_can | 投掷型，可捕捉/储存融合生物；命中玩家可融合/取出，竖直上抛可命中自己 |
| 空间型怪物罐头 | spatial_monster_can | NeoForge 1.21.1 最小虚拟房间闭环：服务端内部权威、客户端实际房间视图、原地罐头锚点；无配方 |
| 随机型怪物罐头 | random_monster_can | 特殊投掷型，不储存生物；击中方块随机生成一个生物，成功后消耗 |

### 使用与默认规则

- 只有 Mob（含可正常创建的模组生物）能作为罐内成员；玩家可以作为融合身体，但玩家本体、背包和身份不能被捕捉。物品和装饰实体不参与。死亡、骑乘、携带乘客或被拴住的生物暂不捕捉，避免丢失关联实体。
- 功能罐头不可堆叠，空/满状态保留同一物品，满罐有附魔光效和内容名称提示。正常捕捉保存原实体类型、UUID 和持久化 NBT，直接移出世界，不触发死亡掉落/分裂。释放位置被阻挡或世界拒绝生成时保留内容，不凭空清空。
- 融合顺序：罐内成员（含其身体）→目标原有成员→目标身体。自动展平，不建立嵌套融合；目标仍是原来的世界身体。成功后罐头变空。普通型可以对已有融合体继续融合，但不能把整个融合体捕入罐内；大型可以。空普通罐头（手持右键，或投掷型命中）对融合生物会剥下最上层的一个前置成员装入罐头，其余成员继续融合；反复使用可逐个剥离，最后一个成员剥离后身体恢复为普通生物。投掷剥离后罐头以物品形式落回，可再拾取。剥离只保存该成员自己的状态，不复制身体共享的装备、血量等内容；数据超出容量时剥离失败并保持融合原样。
- 投掷按住约 1 秒满蓄力，松开投出；不足最低蓄力不消耗。命中生物时空罐捕捉，空普通投掷罐对融合生物剥离一个成员，满罐融合。命中方块时满罐尝试释放；其他情况落为可拾取的原罐头。随机型命中生物不捕捉，命中方块生成成功才消耗；失败落回可拾取物品。
- 投掷成功生成实体后始终扣除一个罐头，包括创造模式，防止满罐随投掷复制。返回的普通/大型投掷罐可再拾取。投掷物使用原生同步与实体存档，飞行超时 1200 tick 尝试落为物品。若其他模组取消罐头掉落物生成，投掷实体会保留最新内容、停止运动并每 20 tick 重试，等待状态也会存档；不会因一次被拒绝就销毁内容。罐头作为物品仍受原版掉落、火焰、虚空及物品清理规则影响。
- 随机型从注册表可召唤且非 MISC 的实体类型候选中随机选取，实际创建必须是 Mob；最多尝试 16 个候选并检查碰撞，不按生物 ID 穷举。沿用原生创建/初始化与 NeoForge 生成事件，不承诺所有模组构造器安全；可能生成危险生物。
- 为控制存档/网络数据，捕捉前验证 NBT 大小（保守内存估计及写出均不超过 256 KiB）、嵌套深度 64 和字符串 Modified UTF-8 长度。数据过大拒绝操作，不删除生物。不支持保存原模组根本未写入 NBT 的瞬态状态。
- 玩家融合：满的手持普通/大型罐头长按右键，经过原生 32 tick 食用完成流程后，把罐内成员按序并入玩家并留下空罐；提前松手或切换物品取消，融合失败保留内容。满的投掷型命中玩家也可融合。空普通罐只有在另一次独立的按下→松开周期中取出最前面成员，空大型罐在同一次独立周期中一次性取出全部成员，空投掷型命中玩家也可取出。满罐在 `finishUsingItem` 提交，松键不融合；空罐在 `releaseUsing` 提交。客户端吃完后锁住同一次按键，继续按住及随后松键不得反向取出，必须松开后重新按键。玩家始终是唯一身体和唯一世界身份。重做后玩家与 Mob 共用融合会话，成员绑定身体字段且执行原生 tick/aiStep，但不加入世界；标准自主运动、转向、骑乘、无重力写入和移除入口不能控制玩家。呼吸、火焰免疫、伤害免疫及效果接受由成员原生查询参与，不用物种名单或代用药水。标准 Mob 攻击入口及 Brain.ATTACK_TARGET 读写限定为玩家视线射线命中的生物（受方块阻挡，最远 64 格，每个玩家 tick 缓存一次）；没有命中时目标清空。成员的标准 `TargetingConditions` 校验会把视线目标的实体类型视为可攻击，不改写物种自身的 `canAttackType`，因此旋风人等原生只攻击特定物种的生物也能接受目标；依赖成员自身移动才能进入的原生攻击状态机仍不保证。任意第三方私有记忆与直接世界副作用仍未覆盖。成员的原生传送可以提交到玩家身体：末影人的白天/受伤/被盯视传送和潜影贝的受击/失去附着面重定位沿用原生触发，只在 `teleportTo`/`randomTeleport`/`teleportSomewhere` 帧内放行位置写入，提交前用玩家自身碰撞箱、区块和世界边界复核，失败回滚；同维度、每 20 tick 至多一次，骑乘、载客或跨维度成员传送被拒绝。融合飞行生物时玩家获得 `noGravity`，解除融合时清除（包括融合前遗留的 true 值）；结构判定覆盖 `FlyingMob`、`FlyingAnimal`、`FlyingMoveControl`、`FlyingPathNavigation` 和 `FLYING_SPEED`，额外名单在 `config/cannedmonster-common.toml` 的 `flight.extra_flying_mobs`，默认恼鬼、蝙蝠、末影龙；飞行标志随外观包同步，客户端前进/后退沿视线方向移动。属性沿用全成员等权平均，取出后重算；外部通过标准 setBaseValue 的写入更新玩家个体原始值，融合和成员帧内写入不会污染原始快照，绕过 setter 的反射/直接字段写入不保证。移动速度单独处理：玩家基础值不被覆盖，标准地面成员按原生驱动量换算后以独立修正量参与平均；水生、飞行和自定义移动控制器当前按中性处理。玩家存档保存成员与 `AttributeOrigins`，死亡重生和维度迁移重建绑定；加载失败保留原始载荷，不能静默清空。**当前仍是重做中的实验实现，不等于完整重做计划已全部完成。**

- 大型罐头从玩家一次性取出时会打包全部成员：最后一名成员作为释放后的身体，前面成员按原顺序作为融合成员；内容和数量写入罐头 NBT。有内容的物品名在括号中显示内容：普通罐显示生物名，大型罐显示数量；选中物品时由原版物品名提示显示，不额外绘制 HUD 行，避免文字重叠。大型罐释放位置仍按原有碰撞/生成规则校验。
- 自身交互：玩家融合后，一次右键只有在方块、实体和手持物品都没有消费动作时，才在 `ServerPlayerGameMode.useItem` 返回处按成员顺序调用成员原生 `mobInteract`，首个消费动作的结果作为本次使用结果。例如融合铁傀儡后手持铁锭右键自身，会按原版规则消耗 1 个铁锭并回复 25 点生命值（成员与玩家共享血量）。成员返回 PASS 时继续尝试下一个成员；旁观者、物品冷却中，或方块/实体/物品已经消费该次动作时不触发。成员交互触发的骑乘必须经过载具入口检查：身体不得把自己或自己的成员当作载具，其他玩家也不能骑乘玩家融合体；例如驯服驴的 `doPlayerRide` 会被拒绝，而不是形成自骑。

### 空间型虚拟空间（NeoForge 1.21.1 最小闭环）

已打通“真实客户端房间视图 + 服务端内部权威碰撞 + 外部罐头锚点 + 持久化”的闭环。实现不使用 End 或任何真实区块建筑，不跨维度传送，也不以 HUD 假装坐标：

- 服务端内部房间位于同维度的局部坐标（锚点 + 32 格整数偏移，无方块写入、无高空保留坐标）；仅加载区块和实体 tick，房间方块/碰撞/流体/方块实体查询由 `SpaceDomain`/`VirtualChunk` 按房间几何回答，真实世界在相同坐标不被修改。多个空间的内部房间按 32 格步进选取不重叠位置（`SpaceManager.internalRoom`）。
- **锚点对外位置语义**：`SpacePositions` + `SpaceEntityPositionMixin` 在空间帧外把居民的 `position()`/`getX()`/`getY()`/`getZ()` 投影为 `space.lastAnchor`（罐头所在真实位置），空间帧内仍是房间坐标；因此在外部读取时玩家和居民位于罐头处，而不是锚点 + 32 的内部地块。`getBoundingBox()`/`blockPosition()`/`distanceToSqr()` 在空间帧外同样使用锚点语义，房间内部坐标的距离检查使用真实位置。存档 `Pos` 同样写外部锚点（`SpaceEntitySaveMixin`），与本运行时投影一致，而不是单独伪造存档。
- 外部锚点是真实容器语义：**只有对空气右键才进入**；对生物右键只收容，对任意生物/方块都不得顺带进入。进入时在玩家原位置生成真实 `ItemEntity` 罐头锚点，并把手持罐头清空（客户端预测也清空，防止创造模式回写）。锚点保持正常可拾取；`ItemEntity.playerTouch` 按**实体域**过滤：内部玩家只能拾取 `trackedSpace` 等于自身空间的实体（包括无 `Space` 键的派生战利品），外部玩家只能拾取外部实体。锚点属于外部，因此内部玩家不能拾取，外部玩家/漏斗可正常拿走并让空间跟随；不使用全局 `setNeverPickUp`，也不用物品 `Space` 键代替实体域。`updateCarrier` 每 tick 按玩家物品栏 → 物品实体 → 容器实体（箱子矿车） → 方块容器（箱子）顺序追踪载体并平移内部房间；内部玩家不会成为锚点。`recover` 仅保留给旧记录/未加载载体，真实销毁不走 recover。
- 客户端通过数据源 Mixin 进入**会话本地空间视图**：激活时 `ClientChunkCache.getChunk` 只对 `FULL` 查询返回会话本地 `(0,0,0)` 的独立合成房间 chunk（真实 barrier/石英/海晶灯方块数据），其余坐标为空的独立缓存；视图使用固定 -64..320/24 段高度档案，真实 chunk/光照/生物群系解码经 `pushRealHeight` 恢复真实高度和真实 chunk。真实世界方块与方块实体更新直接写入真实已缓存 chunk（`setBlockState` 创建方块实体，BE tag 用 `loadWithComponents`），未缓存时暂存并在关闭时回放；真实 chunk 和光照包继续进入真实缓存。客户端实际位于房间、实际渲染房间，而不是 HUD 文本，也不占用任何真实空地、高度槽位或额外维度。客户端移动包在服务端反向投影；不属于客户端房间的移动包（登录/传送抖动或伪造坐标）会被丢弃，并按连接重新放置到房间。`ServerGamePacketListenerImpl.tick` 每 tick 用真实坐标重置 `firstGood/lastGood`，避免锚点投影把服务端拉出房间。退出或重生/换维度时恢复该坐标的真实 chunk。
- 外部索引与查询隔离：服务端 `getEntities()` 被包装为过滤视图，空间外的 `getAllEntities`、AABB/类型查询、按 UUID/网络 id 查询不再返回居民；空间帧内只返回同空间实体。实体身份只来自会话 UUID 映射（`spaceOf` 不再按坐标推断），因此两个内部房间重叠时不会混淆身份；重叠区域的声音/粒子按“多于一个空间声明该坐标则丢弃”仲裁。声音/粒子包在空间内外按坐标、锚点或客户端房间投影/丢弃。真实方块写入、域外实体生成和方块破坏动作在空间帧内被拒绝；离开通过右击房间面（真实客户端会发 `ServerboundUseItemOnPacket`）触发，客户端恢复真实 chunk，玩家回到外部锚点。
- **逐连接视图**：所有空间共享同一**会话本地房间坐标**，身份来自会话 UUID 而不是坐标；每个连接只显示自己当前会话的房间。房间通过 `SpaceRoomPayload(session, active)` 开关，传送、居民添加和声音/粒子按连接发送；跨空间实体包被丢弃。同一空间内的多个玩家共享该房间，不同空间的玩家视图互不可见；退出/死亡/换维度/断线时视图关闭并清空渲染缓存，真实区块照常恢复。
- 空间内死亡在 `LivingDeathEvent` 阶段先回到外部锚点（锚点丢失时回到最后锚点），掉落物生成在锚点而不是内部坐标；重生/换维度时恢复真实 chunk，空间与居民保留，玩家不再处于空间内。居民是真实 Mob 实例（融合体可整体进入，成员随 `Entity.load` 恢复）、内部独立 tick；客户端通过投影后的添加包看到居民。居民不写入区块实体数据（`shouldBeSaved` 为 false），只保存在 `cannedmonster_virtual_spaces` SavedData 台账；关服/自动保存时快照写入，重启时按台账重建。台账与玩家存档中的位置语义都是外部锚点。玩家重连/重启后自动回到原空间。
- **事务回滚**：进入/捕捉在生成被拒绝时恢复手持物、空间 id、房间原点和居民位置；新建空间会移除记录并释放区块 ticket；传送失败回滚房间、物品和映射；`exit`/`joined` 失败时恢复玩家映射并用真实坐标重新放置。手持空间罐**右键方块**按 LIFO 释放最后进入的居民，不进入空间；生成被 `EntityJoinLevelEvent` 取消或 `addFreshEntity` 拒绝时保留居民与罐头内容，不删除台账。
- **生命周期与身份清理**：只有真实终止（`KILLED`/`DISCARDED`）才从 `RESIDENTS`/`DERIVED` 与台账删除；`UNLOADED_TO_CHUNK`、`UNLOADED_WITH_PLAYER`、`CHANGED_DIMENSION` 保留台账行，居民骑乘玩家下线不会丢。死亡先进入隔离集合，尸体保持隐藏但不写入台账，直到原版真实移除才清除；快照不会因实体暂不可见或已死亡而复活/删除。捕捉拒绝死亡/已移除/重复/骑乘/被拴生物；融合体允许进入空间（`Entity.load` 恢复成员）。
- **帧失效**：`SpaceDomain.Frame` 记录帧所属实体；玩家离开/死亡时 `SpaceDomain.invalidate(player)` 只失效该玩家自己的帧，同一 tick 内居民继续保留房间隔离。玩家在自身 tick 内被火烧死时掉落仍落在锚点。
- **ticket 管理**：房间/锚点 ticket 记录位置，移动时释放旧 ticket，空房间释放房间 ticket，退出释放锚点 ticket，停服释放全部，避免无限积累。
- **锚点持有人校验与救援**：`anchorPlayer` 必须是同维度且仍持有该空间罐头，否则按丢锚处理并拒绝退出。`recover` 在任何已知载体字段（包括离线玩家、未加载区块中的物品/容器）存在时拒绝，绝不因持有人暂时不可用而生成第二个同 id 罐头；仅完全无已知载体的旧记录才允许。
- **派生实体与整体平移**：空间帧内生成的掉落物/经验/箭/幼崽登记为空间身份（`SpaceManager.derive`、`DERIVED`），不写入区块实体数据，按 `{Data, LocalX/Y/Z}` 持久化。`rebaseTo` 同时平移玩家、居民和派生实体，掉落/幼崽不会留在旧房间。多居民按进入顺序记录 `residentOrder` 并按网格偏移生成，客户端逐只可见；旧台账缺少顺序时按 `Residents` 列表迁移。
- **罐头销毁**：只有锚点 ItemEntity 的**确证真实销毁**（`KILLED`/`DISCARDED` 且事件时罐体栈仍非空）才标记 `destroyPending` 并破碎；拾取/漏斗转移在事件时栈已清空，记为 `TRANSFER` 并让 `updateCarrier` 跟随。`UNLOADED_TO_CHUNK`/`UNLOADED_WITH_PLAYER`/`CHANGED_DIMENSION` 只记录 `UNLOADED`/`TRANSFER`，不破碎。内部玩家送回最后锚点，居民和派生实体全部迁出；生成被取消的个体保留并重试。**不根据“5 tick 看不到载体”推断销毁**；箱子/私有容器中罐体被毁坏的通用检测未覆盖，空间保留并等待恢复，不能冒险删除。
- **客户端同步**：进入/重同步发送一次实体添加（含数据与装备），之后每 tick 发送客户端空间的移动/旋转/头部包；同空间其他玩家也会被加入并发送 `ClientboundPlayerInfoUpdatePacket`，退出时逐客户端移除但保留在线 PlayerInfo。原版 Move/Teleport/RotateHead 被拦截；**NeoForge `ClientboundBundlePacket` 也会检查内部 AddEntity/Teleport**，避免配对包绕过过滤把居民重建在锚点。`restoreRoom` 按已发送集合发送移除包。声音/粒子在真实 `send` 链上单次判定并精确去重，`PlayerList.broadcast`/`sendParticles` 对房间坐标用真实距离重投递。
- **追踪顺序**：收容/重启恢复在 `addFreshEntity` **之前**写 `RESIDENTS`/`DERIVED`，失败回滚；否则原生 tracker 在登记前发出的 AddEntity/bundle 绕过过滤，外部客户端在内部坐标看到居民幽灵。释放/破碎把居民迁回真实世界时，tracker 的 `seenBy` 早已包含玩家而 AddEntity 曾被丢弃，必须在清除空间身份后 `SpacePlatform.retrack` 重发原生添加/数据/装备，否则客户端永久看不到该生物；实测熊猫与铁傀儡释放后 0.5 秒内可见且移动同步正常。
- **房间环境与计数一致**：居民在封闭房间内 tick，光照/降水按房间回答（`getLightLevelDependentMagicValue` 在居民自身帧内为 0，`isRainingAt` 对房间坐标为 false），否则白天收容的僵尸/骷髅会在内部坐标的真实天空下燃烧致死；这不是免伤，火/岩浆/攻击仍生效。死亡时立即把居民移出 `residentData`/`residentOrder`，隔离集合只负责隐藏尸体到原版移除；同时刷新持有中的罐头/锚点 `Count`（玩家加入时再按台账校正旧存档），`releaseLast` 跳过隔离项，禁止复活。未同步时会出现“罐子显示 2、空间只有 1、释放一次即清零”。
- **块对齐平移**：`rebaseTo` 必须按 `floor(新锚点) - floor(旧锚点)` 的整块位移同时移动 `internal`、房内玩家和全部居民；`RoomGeometry` 的 `offset` 会向下取整，若用锚点的小数位移移动实体，内部房间会每个 tick 向下“棘轮”一格（丢地/拾取时掉落物的 Y 抖动即可触发），居民被挤出 13×8×13 房间后失去虚拟碰撞，掉出/窒息死亡。实测修复前锚点从 -60→-58.75→-60 的过程中 `internal.y` 从 -60 一路降到 -66，熊猫/豹猫 raw Y 掉到 -64 并 `inWall`/`fall` 扣血；修复后整段流程 `internal.y` 恒为 -60，room 只在 X 上按整块移动。
- **客户端空间视图**：`SpaceClientView`（target 1.21.1）按 `(session, generation)` 显式状态机开关；`SpaceRoomPayload` 携带会话 UUID、单调生成号和 `active`，只有生成号大于已接受水位才生效，旧会话或旧重同步的 `active=true` 不能在关闭后重开房间，关闭包不依赖任何玩家坐标兜底。激活时 `ClientChunkCache` 的 `FULL` 查询只返回 `(0,0,0)` 会话本地合成房间 chunk（真实 barrier/石英/海晶灯）和其他坐标的空 chunk；`Level.dimensionType` 在视图内返回固定高度档案（minY=-64、height=384、24 段），真实 chunk/生物群系/光照数据解码通过 `SpaceClientView.pushRealHeight` 临时恢复真实高度与真实 chunk，避免下界/自定义维度段数不匹配。`LightEngine.getLightValue` 对房间坐标返回天空 0、方块 14（覆盖方块光照、实体光照和 `canSeeSky`），`BiomeManager` 在视图内返回 plains，`getRainLevel/getThunderLevel` 返回 0。真实方块/区段包直接写入真实已缓存 chunk（`setBlockState` 创建方块实体），方块实体 tag 用 `loadWithComponents` 应用，未缓存时暂存并在关闭时回放；真实 chunk 与光照包继续进入真实缓存，退出时只在玩家仍处空间维度时补发锚点 chunk。激活/关闭都重建 `LevelRenderer` section 视图；`SpaceClientView.tick` 只在 `mc.level` 身份变化（换维度/重连）时清空生成号水位。
- **外部一致性**：`getBoundingBox`/`blockPosition`/`distanceToSqr` 在空间帧外使用锚点语义，房间内坐标的距离检查使用真实位置；`SpacePickupMixin` 在 `ItemEntity.playerTouch` 入口按玩家空间与 ItemEntity 的 `trackedSpace` 判同域：内部玩家允许同空间派生战利品，拒绝外部普通物品/锚点/跨空间物品；外部玩家允许外部物品，拒绝空间实体。
- **台账保留与同 id 去重**：加载时无法解析 UUID/维度的记录保存到 `UNPARSED`，每次保存前从磁盘合并未知记录；新建空间前拒绝已被坏记录占用的 id，写台账时按 Id 去重，坏条目不会覆盖其他空间或产生第二份同 id 记录。

已在**发布 jar**（`runClient -PverifyPackagedMod`，`run/mods/cannedmonster-packaged.jar`）上用 AutoJS 验证，并通过完整 JVM 重启：

- `space-audit-regression.js` **78 项**：外部 `position/getX/getBoundingBox/blockPosition` 等于锚点、派生实体登记/隐藏/随锚点移动仍在房间内、真实发送链声音/粒子**精确次数**（发送 3、丢弃 1、粒子 1/1）、真实 `EntityJoinLevelEvent` 取消回滚、六面 `handleUseItemOn` 退出、`UNLOADED_WITH_PLAYER` 后居民台账保留、死亡隔离不入台账且真实移除后清理、玩家自身 tick 火烧死亡掉落全在锚点、`recover` 有效锚点拒绝且无损后只生成一个、坏 UUID id 拒绝重建且台账只一条。
- `space-restart-check.js` **17 项**：空间/居民/派生实体恢复、外部锚点位置、坏记录与有效 UUID 坏记录各保留一条、`saveEverything` 后 playerdata `Pos` 等于外部锚点。
- `space-interaction-regression.js` **20 项**：三只不同生物按 Cow→Pig→Sheep 收容、进入后 3 个居民保留、LIFO 释放顺序为 Sheep→Pig→Cow、最后一只释放后空间移除、锚点销毁后空间破碎且玩家/居民迁出。真实客户端另有 `mc.gameMode.interact/useItem/useItemOn` 路径验证。
- `space-client-check.js` **9 项**：客户端位于合成房间、墙体/地板/内部空气、居民可见、名称/移动同步。`space-client-ghost-check.js` **2 项**：退出后无残留居民、真实 chunk 恢复。发布 jar 上均通过。
- 真实双客户端（独立 `run`/`run-client2` 与独立 AutoJS 端口，dev 专用服务器）：两名玩家同房间时客户端 `players` 列表各看到对方一次、双方 PlayerInfo 都在线；服务端移动其中一人后两边位置同步；退出后另一客户端立即移除该实体而 PlayerInfo 保留。测试钩子 `canceljoin` 仅由 `-Dcannedmonster.spaceTestHooks=true`/`CANNEDMONSTER_SPACE_TEST_HOOKS=true` 或 `-PspaceTestHooks` 开启；未开启的专用服务器命令树中不存在该命令，`recover` 仍存在。
- 发布 jar 的真实客户端交互（AutoJS `background(true)`，独立 `run-space-test`/端口 25587）：对牛/猪/羊右键只收容、不进入；空气右键后两端主手均为空气且原位置生成 1 个罐头掉落物；3 只居民客户端逐只可见；手持罐头右键方块按 Cow→Pig→Sheep 的逆序释放，空间关闭后手仍为空罐头；完整 JVM 重启后 `residentOrder` 仍为 Cow,Pig,Sheep；销毁锚点后空间数 0、玩家退出、居民与派生实体全部迁出；拾取锚点退出时空间保留（不误判销毁）。生成取消的释放路径仅以移动现有实体实现，未触发新生成事件，因此“取消释放生成”仍需单独构造未加载居民测试。
- 本轮发布 jar 超平坦熊猫复现（AutoJS `background(true)`，独立 `run-space-test`/25587，按居民网络 id 而非源生物 id 检查）：修复前外部客户端在内部坐标 `36.5,-58,36.5` 看到熊猫；修复后外部连续 240 tick 无该 id 实体，服务端居民 20/20 血、无 `DamageSource`、`isInWall=false`；进入后客户端在显示房间看到熊猫，退出后立即消失；手持罐头右键方块释放后 0.5 秒内客户端可见并跟随服务端传送；铁傀儡（100 血）同样 240 tick 外部不可见、进入可见、退出隐藏、释放立即可见；销毁锚点破碎路径下奶牛迁出后客户端立即可见。证据只覆盖单客户端、本地集成服与上述两种体型。
- 本轮“显示 2 只、进去 1 只、释放一次清零”复现与修复（独立 `run-space-test`/25587，`options.txt` 10 个 `soundCategory_*` 全 0.0，启动后客户端回读 `MASTER=0.0`，`AutoJS.background(true)`，真实 `mc.gameMode.interact/useItem/useItemOn`）：修复前在白天（day 6000）收容 2 只僵尸，内部房间两只持续 `fire` 递增并在约 8 秒内死亡，`residentData` 2→0，而手中罐头 `Count` 始终为 2，进入 0 可见且释放无法清空。修复后 2 僵尸 200+ tick hp 20/20、`fire=-1`；进入客户端看到 `ZomA/ZomB`，退出隐藏、重进仍 2；逐次方块释放 LIFO 为 `ZomB`(Count 1,空间保留)→`ZomA`(Count 0,空间移除)。猪+铁傀儡 200 tick 同样进入/退出/重进/LIFO 释放通过。空间内击杀 `CowB` 后锚点 `Count` 立即 2→1，退出手中为 1，释放 `CowA` 后为 0，`CowB` 未被复活；完整 JVM 重启后 `CowR/SheepR` 两只与顺序恢复，重启后 LIFO 释放为 `SheepR`→`CowR`。旧存档“显示 2、实际 0”的罐头在玩家加入时被校正为 0。以上只覆盖单客户端、本地集成服、僵尸/猪/铁傀儡/牛/羊；未覆盖第三方模组生物、专用服务器与网络延迟。
- 本轮“熊猫+豹猫丢地再捡起”反例（同一静音 `run-space-test`/25587，最终发布 jar，`MASTER=0.0` 启动后回读，`AutoJS.background(true)`，真实 `mc.player.drop(false)` 丢物包、`playerTouch` 拾取、`gameMode.useItem/useItemOn` 进入退出）：修复前 trace 显示锚点在 `(0.5,-60)`→`(0.75,-58.75)`→`(2.68,-60)` 抖动时，`rebaseTo` 用小数位移移动实体、`RoomGeometry.offset` 却按 `floor` 下沉，`internal.y` 从 -60 每 tick 降一格到 -66，熊猫/豹猫 raw Y 从 -58 掉到 -64、`inWall`/`fall` 扣血，随后被隔离/删除，罐头 `Count` 与空间不一致。修复后同组合连续 3 次丢-捡-进入-退出：`internal.y` 恒 -60（仅 X 整块移动），两只 200+ tick hp 20/10、`wall=false`；进入客户端均可见 `PandaZ/OcelotW`，退出外部隐藏且 `Count=2`；方块 LIFO 释放 `2→1→0` 且先释放后捕捉的豹猫；完整 JVM 重启后两只与顺序保留，重启后进/退与 LIFO 释放仍正确。新增 `space-drop-regression.js` 38 项（丢地/拾取/rebirth 计数/整块平移/进入退出/LIFO）在发布 jar 上通过。
- 此前客户端空间视图重构（最终发布 jar，独立静音 `run-space-test`/25587，`MASTER=0.0` 启动与重启后回读，`AutoJS.background(true)`）：进入空间后客户端玩家位于 `(6.5, 2.0, 6.5)`（旧实现为 Y=300 槽位），房间地板为 `smooth_quartz`、墙/顶为 barrier，`LevelRenderer.getLightColor` 返回 224（天空 0、方块 14），`getRainLevel=0`；房间外区块为空。熊猫+豹猫连续 3 轮“丢地-拾取-进入-退出”均两只可见、退出外部隐藏、Count 保持 2；空间内把真实方块设为 grass/stone/lapis，客户端房间地板始终为石英，退出后真实区块读到新方块，锚点脚下恢复真实草方块。两个空间（CowA/PigB）共享 `(0,0,0)` 本地坐标但会话 UUID 不同，进入各自只看到自己的居民。下界（高度 0..256）同样以 Y=2 进入并看到 `NetherPig`，退出回到下界真实地表。完整 JVM 重启后两只居民与顺序恢复。实体光照/生物群系雾和真实缓存维护已由下一轮接管，见下一条。
- 本轮客户端状态机/高度接管/真实缓存（独立静音 `run-space-test`/25587，`MASTER=0.0` 回读，`AutoJS.background(true)`；下列状态机全序列、下界与高自定义维度退出恢复、真实缓存立即写入采集于最终两处空指针防护前的同功能构建；最终 22:21 构建的发布 jar 另行复验见句末）：手动按 active gen3 → stale false gen2 → stale active gen1 → false gen4 → stale active gen3 → equal active gen4 → active gen5 → stale active gen4 → false gen6 发送载荷，客户端依次为 active/3、active/3、active/3、inactive/4、inactive/4、inactive/4、active/5、active/5、inactive/6；关闭后旧空间 active 包（gen≤水位）和等值重同步均不重开，证明无坐标兜底。下界（真实 minY=0/height=256/16 段）进入后客户端 `getMinBuildHeight=-64`、`getHeight=384`、24 段、`dtMin=-64`；房间 (6,1,6) 石英、(0,2,6) barrier、(3,6,3) 海晶灯，天空 0/方块 14/`raw=14`/`canSeeSky=false`，生物群系 plains（真实 crimson_forest）；退出 105ms 内 active=false、min 0/256/16、生物群系恢复 crimson_forest，玩家回到下界锚点。自定义维度 fixture（`src/test/resources/space/highdim-datapack`，minY=64、height=128、8 段）进入后客户端 min=-64/384/24 段、房间 Y=2、石英/barrier/海晶灯、光照 0/14、生物群系 plains（真实 swamp），房间截图可见封闭石英房；退出 84ms 内 active=false、min=64/128/8 段、生物群系 swamp，房间坐标读回 void_air。真实缓存：激活时把 (56,-58,40) 设为箱子（3 钻石）与 (57,-58,40) 设为草方块，客户端合成视图仍为 air、真实缓存 chunk 立即读到箱子/草方块；同轮把 (58,-58,40) 放装饰罐并写入 2 钻石，真实缓存 BE 与物品立即读到，退出 103ms 内真实世界直接读到箱子/草方块/罐内 2 钻石且房间消失。本轮修复了真实 chunk 读取被视图重定向导致写入合成缓存、以及退出补发跨维度 chunk 造成的段数不匹配崩溃；`restoreRoom` 现在只在玩家仍处空间维度时补发锚点 chunk。最终 22:21 构建的 `cannedmonster-packaged.jar` 复验：高自定义维度进入后 min=-64/384/24、`dtMin=-64`、房间石英/海晶灯、光照 0/14、plains；overworld 退出 active=false 且装饰罐 2 钻石在真实世界可见；`space-drop-regression.js` 38 项通过。
- 另实测：融合体（`/fusion spawn cow pig`）可被空间罐捕捉，居民保留 1 个融合成员，`started` 重新加载后成员仍为 1；套绳生物与乘客捕捉被拒绝且不创建空间。
- 构建：1.21.1 `clean build verifyHotDebug` 102 项、1.20.1 42 项、26.1 41 项、common 41 项测试通过。
- 专用服务器：dev `runServer` 在 `prepareAsmRun` 将 service jar 放入 `run-server/mods` 后达到 `Done (6.519s)`；服务端 `SpacePlatform.supported()=true`、0 个空间，日志无 Fusion binding slots、`NoClassDefFoundError` 或客户端类加载错误。该 dev 启动未创建/接受 `eula.txt`；未做带玩家、建世界、网络或带模组生产 jar 的专用服务器行为验证。

限制：1.20.1/26.1 已接入同一套虚拟空间实现（`SpacePlatform`/`SpaceStore`，含客户端 chunk/光照/维度视图），但两端只做了下面的最小 AutoJS 回归，未复跑 1.21.1 的完整空间矩阵。客户端空间视图固定使用 -64..320/24 段高度档案；真实维度高度只在真实数据解码和视图关闭后使用，已在下界与 minY=64 的自定义维度验证，其他自定义维度、出生点/世界边界、第三方渲染和逐实体查询路径未覆盖；视图激活期间任何客户端代码读 `ClientLevel` 高度都会看到档案（真实解码经 `pushRealHeight` 绕过），真实附近实体仍留在客户端实体存储（房间封闭不可见，未逐实体过滤）；快速外部传送离开空间不属于支持路径，`restoreRoom` 已拒绝跨维度补发 chunk。生物群系雾固定为 plains，维度雾颜色仍取当前维度 effects；原生不广播的方块实体数据（如未打开的箱子物品）不会因视图而特殊同步。旧的客户端槽位脚本 `space-client-check.js`/`space-client-ghost-check.js`（依赖 `space-audit-client.json` 的 clientX/Y/Z）已不适用于会话本地视图，未在本轮复跑。未覆盖：未走 `EntityGetter` 的私有世界查询、第三方模组缓存引用/直接字段、自定义声音/粒子包、未加载区块中的外部查询（台账权威、实体按需重建）、房间平移重叠时声音/粒子以外的坐标型副作用仲裁、长时间运行/规模性能；双客户端只做了短时可见性/移动/移除验证，未做网络延迟或长时间会话。`SpaceLedger` 仍是用户测试要求的纯数据台账，本实现的持久化走 target 的 `SpaceStore`。

### 当前配方（默认材料，可调整）

用户原描述的重复“投掷型”按重复文字处理：普通铁罐制作普通/投掷型；铁大罐制作大型/大型投掷/随机型，空间型暂不合成。所有配方只消耗空的铁制材料罐，不转换装有实体的功能罐，避免合成吞掉内容。

- 铁罐头：5 个铁粒，3×3 摆为 `I I / I I /  I `。
- 铁大罐头：同形状，材料为铁锭。
- 怪物罐头：铁罐头＋红石。
- 投掷型怪物罐头：铁罐头＋红石＋火药。
- 怪物大罐头：铁大罐头＋红石。
- 投掷型怪物大罐头：铁大罐头＋红石＋火药。
- 随机型怪物罐头：铁大罐头＋末影珍珠＋火药。

### 罐头验证记录

成品 jar 在独立 `Monster cans verification` 世界通过 AutoJS 的 client/server 两端验证，未使用生物 ID 特判实现功能；脚本保留在 target 的 `src/test/resources/cans/`。

- `hand-regression.js`：42 项检查，包括八物品注册、配方加载、捕捉、名字/血量保留、物品序列化、方块释放、融合、普通型剥离融合成员并保留身体、大型保存/释放、已有融合体展平、悦灵不吞罐头、阻挡释放保留、投掷型不直接捕捉和空间型占位。最终 jar 复跑通过。
- `space-virtual-regression.js` / `space-death-regression.js` / `space-rollback-regression.js` 仍保留早期 92 + 21 + 22 项记录（未在本轮发布 jar 上复跑；rollback 脚本用 `SD.push` 注入失效帧，真实事件路径由 `space-audit-regression.js` 的 `canceljoin` 覆盖）。覆盖虚拟方块/碰撞、外部查询隐藏、锚点跟随、方块容器/容器实体载体、丢锚拒绝与救援、双空间实体/声音/粒子隔离、内部房间重叠的身份与声音仲裁、死亡掉落位置、进入/捕捉事务回滚。`space-audit-regression.js` / `space-restart-check.js` / `space-client-check.js` / `space-client-ghost-check.js` 为本轮 78 + 17 + 9 + 2 项发布 jar 结果。脚本结束清理空间、居民、罐头、矿车与测试生物。
- `throw-regression.js`：7 段真实蓄力和飞行碰撞、50 项检查，通过普通投掷捕捉/融合、空普通投掷罐命中三成员融合体剥离最上层成员并保留其余成员、大型投掷捕捉/方块释放融合体、随机方块生成和空投返还。每段实际使用 25 tick 后松开，不直接调用 onHit。随机生成的生物在下一空投测试前移除，避免把正常捕捉误判成“空投失败”。
- 客户端额外通过实际 keyUse 按住/松开，经网络产生投掷物，服务器回读目标移除、手中扣除且仅一个满罐头掉落。八个实际 BakedModel 均解析到对应罐头纹理，不是缺失贴图。
- `recipe-regression.js`：七个配方均以真实 3×3 CraftingInput 匹配 RecipeManager，assemble 返回正确物品。空间型无配方。
- `persistence-regression.js`：玩家物品栏的满大罐头跨完整退出 JVM/重启后，仍能释放猪身体和按序的牛、兔子、羊三个成员，再次捕捉成功，成员没有独立入世界。
- `large-can-regression.js` / `large-can-cleanup.js`：从同时融合牛、猪、羊的玩家用空大型怪物罐头一次性提取，验证成员全部移除、`Count=3`、物品名括号内为 `3`、打包 NBT 含两名嵌套成员、玩家最大生命恢复；释放后以最后一名成员羊为身体，牛/猪按原顺序保留，罐变空。客户端读取的物品名为“怪物大罐头（3）”，普通罐直接存入内容后为“怪物罐头（Cow）”；已移除额外 HUD 层，避免与原版选中物品名提示重叠。测试玩家的原融合、手持物和世界保存已恢复。
- `peel-regression.js`：32 项检查，从最终 jar 启动 `runClient -PverifyPackagedMod`，在 `Fusion motion verification` 世界 server side 用真实 `Player.interactOn` 验证：空普通罐头逐个剥离两成员/三成员融合体、剥离顺序与剩余成员属性均值、最后一个成员剥离后身体恢复自身基础属性、剥离内容不复制身体共享装备、剥离罐释放、剥离后剩余融合的存档成员与 AttributeOrigins、大型罐头仍整体捕捉、投掷型不直接剥离，以及超容量剥离失败后恢复原融合且罐头保持为空。未另做完整重启和客户端外观复验。
- 食用修复前的旧版 `player-fusion-regression.js`：20 项检查，从当时的 jar 在 server side 调用真实 `Item.use` + `releaseUsing` 松键路径并执行真实投掷物 tick/碰撞，验证食用后成员顺序与属性均值、融合松键不会再次取出、空罐完整按下→松开才取出且重复松键不重复执行、竖直上抛命中自己后的融合与取出、罐内容往返、玩家存档中的成员/AttributeOrigins，以及融合和取出期间玩家位置不变。客户端确认收到玩家外观包并生成 1 个牛显示成员；第三人称实际渲染出 2 段非空几何（392/520 顶点）。完整退出 JVM 后重启，server 回读 1 个牛成员、最大生命 15、成员未入世界；取出后恢复 20。以上为旧版验证记录，不证明重做后的所有能力。此前把一次 use 调用被松键打断判断为“无法做客户端输入验证”不正确；重做已通过保持 keyUse 后再松开的真实客户端路径，见下方新回归。专用服务器和第三方生物矩阵仍未完成。
- `edge-regression.js`：超容量数据拒绝且不移除原实体、乘客关联拒绝、短蓄力不消耗、非法载荷保留、库存内容保留五项通过。捕捉前额外检查 NBT 字符串 UTF 长度，避免底层写出把超长字符串替换为空造成数据损失。
- `failure-regression.js`：通过真实 EntityJoinLevelEvent 取消实体释放/罐头掉落物生成。释放失败仍满罐，解除后释放成功；掉落被拒绝时满罐仍保存在投掷实体中、等待状态序列化往返保留，解除后只返还一个满罐头。
- `player-self-interact-regression.js`：11 项，在开发客户端（`runClient`）的 AutoJS server side 通过 `AutoJS.use()` 调用真实 `ServerPlayerGameMode.useItem`：融合铁傀儡成为首个成员且不入世界、铁锭右键消耗 1 个并回复 25 点生命值、成员读取共享血量、满血时不消耗、苹果自身开始食用时优先于成员交互、驯服驴成员收到驴刷怪蛋时不形成自骑/乘客且刷怪蛋不被消耗、剥离后恢复原融合/手持物/血量。该驴用例复现并修复了 `startRiding` 自骑导致的 `StackOverflowError`（`StartRidingTrigger` 递归）；脚本保留在 target 的 `src/test/resources/cans/`，未在成品 jar 和自动按键路径上复跑。

### 食用时机修复回归（NeoForge 1.21.1）

普通/大型手持满罐恢复为原生 32 tick 食用；完成前松手、切换物品都取消，不转移或清空内容。只有有效使用周期的 `finishUsingItem` 能提交融合，失败保持满罐。吃完后继续按住不会自动开始空罐操作，必须松开再独立按下→松开才取出。投掷型仍按蓄力松键投出。

成品 jar 通过 52 项真实客户端输入检查：普通型生存、大型生存、普通型创造各运行 `player-input-client.js` 14 项，覆盖短按取消、正常吃完、完成后继续按住、独立空罐取出；`player-eating-failure-client.js` 5 项验证无效载荷在完成和松键后仍原样保留；`player-eating-switch-client.js` 5 项验证切换取消、同一次按住切回不自动重吃。客户端使用真实 KeyMapping 按下/松开和原生交互入口，服务端回读成员与内容，不用直接调用完成函数冒充吃完。

更新后的 `player-fusion-regression.js` 另有 23 项通过：短按保留内容、无有效完成周期的 finish 不提交、使用独立转移 API 准备融合后验证成员/属性/存档和空罐周期，以及真实投掷物自砸融合/取出。其转移 API 调用不是食用输入的证据，食用完成由上述客户端检查覆盖。构建和 verifyHotDebug 通过，65 项单元测试通过；新增结构测试防止融合重新落回松键路径。

### 玩家融合重做回归（食用修复前的历史记录，NeoForge 1.21.1）

重做不再使用休眠成员。玩家与 Mob 共用运行时，玩家输入保持原版路径，成员通过原生 super 边界执行。成员自主生命周期/受伤帧内的临时装备保持成员私有，避免女巫喝药覆盖玩家主手；公共玩家装备只存在一份，成员私有装备的实际消耗随成员保存。

在成品 jar、AutoJS 1.0.1 / KubeJS 2101.7.2-build.379 的集成服 client/server 上连续通过以下 190 项动态检查；每轮重载观察器，禁用测试期间的失焦暂停，结束恢复设置：

- `player-native-regression.js`：12 项，鱿鱼水下 400 个真实 tick、触腕 aiStep 实际推进、移除后缺氧对照；岩浆怪火焰/岩浆伤害及真实岩浆 80 tick，移除后火伤恢复。测试关闭自然回血，防止回血掩盖溺水伤害。
- `player-passive-regression.js`：7 项，女巫原生自行喝出抗火，不由测试添加效果；玩家的 12 颗钻石未被临时药水覆盖，已消耗私有药水不在取出时重建。
- `player-resource-regression.js`：13 项，外部标准基础值写入 60 后取出仍为 60，再融合牛为 35，取出回到 60；重复 UUID 拒绝；超容量取出对成员/血量/属性零提交；装备消耗与存储不复制。
- `player-target-regression.js`：16 项，拒绝视线外的 Mob/Brain 目标，接受视线命中的目标，切换视线后成员与 Brain 目标自动跟随，注视空处时清空，拒绝越权近战；旋风人仍保留原生 `canAttackType` 限制，但视线目标的类型可通过标准目标校验并被 Brain 保留。
- `player-teleport-regression.js`：末影人原生受伤触发移动、玩家碰撞箱恢复、位置包与冷却内二次触发不移动；潜影贝原生 `teleportSomewhere` 提交、冷却拒绝和受伤触发。脚本已写好，尚未在游戏内执行。
- `player-fusion-regression.js`：20 项，使用服务器真实 `Player.releaseUsingItem` 及真实投掷物 tick/碰撞，验证使用周期不重复提交、自砸融合和取出。
- `player-input-client.js`：7 项，保持真实 keyUse 35 tick 后松开融合，再独立保持空罐 12 tick 后松开取出；期间检查游戏未被界面暂停，取出后本人外观缓存清空。
- 旧入口复跑：`hand-regression.js` 42 项、`throw-regression.js` 50 项、`peel-regression.js` 32 项。新隔离区先加载完整测试区块，不能把未进入 ticking 的实体当作丢失。
- 新增 `player-gravity-regression.js`（6 项）：恼鬼等飞行成员的原生 `setNoGravity` 写入被拦截，融合期间与剥离后玩家保持自身重力，玩家仍可修改自己的 `noGravity`；该脚本尚未在重启后的实例复跑。
- 新增 `player-flight-regression.js`（11 项）：恶魂结构判定、恼鬼配置额外名单、牛非飞行，以及三种成员的融合/剥离 `noGravity` 往返；服务端脚本尚未在重启后的实例复跑，客户端视线方向移动仍需真实键盘输入验证。

伤害续接另实测普通 2 点伤害仅扣 2 点、公共伤害事件 1 次。死亡复活保留成员且旧实例会话清空；安全平台下界/主世界往返后成员 Level 与当前玩家一致。退出解绑必须位于 `PlayerList.remove` 保存之后，不得在提前触发的 PlayerLoggedOutEvent 中解绑；新增字节码测试约束此顺序。集成服保存使用 `saveEverything(false,true,true)` 并检查返回值，而非将不可用的 save-all 命令当作保存证据。

### 玩家移动速度融合（NeoForge 1.21.1）

之前把所有成员和玩家的 `MOVEMENT_SPEED` 基础值直接平均，导致大多数标准生物把玩家基础速度从 0.1 抬高。新实现不再改写玩家基础值：玩家对象保留自己的基础值、冲刺和药水修改器；融合结果作为唯一可移除的 `cannedmonster:fusion_speed` 加性修正量结算，取出成员或解绑时移除。

- 标准地面成员（非 `WaterAnimal`、导航恰为 `GroundPathNavigation`、移动控制器恰为 `MoveControl`，且 `travel` 由 `LivingEntity` 直接实现）的原生地面驱动量与属性平方成正比，因此按 `属性²` 换算为玩家等效速度，再与玩家当前基础值等权平均。
- 水生、飞行、自定义移动控制器或无法确认管线的成员按中性参与（使用玩家当前基础值），不按物种 ID 猜测速度。
- 外部标准 `setBaseValue` 修改玩家基础值时重新计算修正量；旧版本存档若基础值等于旧的成员平均值，会迁移回玩家原始基础值。
- 属性用独立修改器可避免改写玩家基础值，但仍遵循原版 `MOVEMENT_SPEED` 的全局语义：地面换算出的修正也会影响游泳等使用该属性的运动，尚未按介质分别施加。标准地面管线的行为倍率、跳跃和特殊冲刺仍不折算。

成品 jar 的 `player-speed-regression.js` 通过 23 项属性检查：牛从 0.2 换算为 0.04，玩家基础保持 0.1、修正 -0.03、有效值 0.07；取出后修正移除；僵尸为 -0.02355；外部把基础改为 0.2 后重算为 0.12645，改回后恢复；鱿鱼（水生）和乌龟（自定义控制器）中性；快于玩家的标准地面成员可产生正修正。真实客户端 60 tick 行走：原生约 6.65 格、融合牛约 4.65 格、取出后约 6.66 格；两端属性同步均为 0.07，确认不是只在服务端改数字。目标构建及 verifyHotDebug 通过，69 项单元测试通过。

退出保存修复后完成整 JVM 退出与重启：按序恢复僵尸→牛→玩家，最大生命为 50/3；先取出僵尸后保留牛，生命变为 15，僵尸引入的 SPAWN_REINFORCEMENTS_CHANCE 属性从服务器身体移除；再取出牛后恢复 20。绑定额外属性的清理集合从原始快照推导，不能仅依赖重启会丢失的内存标记。目标构建及 verifyHotDebug 通过，62 项单元测试无失败，包含玩家/Mob 字段归属和退出保存顺序约束。

仍未完成：独服双客户端、实际第三方生物矩阵、规模性能、任意私有 Brain/直接世界副作用与反射/native 访问的语义合成。独服启动不能代用户接受 EULA。上述回归不等于完整通用兼容性验收，也不替代旧属性/掉落/派生/运动矩阵的完整复跑。

### 成员事件、音效与攻击视觉修复（NeoForge 1.21.1）

- 成员实体事件不再使用玩家的原版实体事件包：`MemberEvent` 携带即时外观状态、稳定成员 UUID 和去重序号，发送给身体追踪者及玩家本人；客户端复用原生 `handleEntityEvent`，只替换事件接收对象。网络协议版本升级为 2。
- 完整状态快照先比较字段值，再触发原生更新回调；客户端每 tick 推进物种表现段，在 Mob 公共边界截断。守卫者蓄力时间同步自原生攻击 Goal，循环音效按成员登记并在剥离、重建及退出时停止。
- 模型继续使用高度切片，守卫者光束在独立世界效果阶段调用原生 renderer，不缩放目标距离、不裁掉光束，第一人称也绘制。切换视线目标时先结束原生攻击，再为新目标重新蓄力。
- 成品 `runClient -PverifyPackagedMod`、AutoJS 1.0.1 / KubeJS 2101.7.2-build.379 集成服两端实测：310 tick 内长血量猪在第 90、182、274 tick 各结算一轮攻击；客户端声音最多一个，音高约 0.7→1.2，音量随蓄力增长。第一人称截图已检查完整光束；中途重建显示实例接续到第 36 tick，旧实例移除且声音归零；剥离后成员数和声音数均为零。最终产物另跑目标切换：第 40 tick 转看第二头猪后，第一头猪保持 1000 血，第二头猪仅在第 132、224 tick 命中，光束目标同步为第二头猪；移开视线后原生目标和光束停止。独服双客户端尚未复验。
- 可重复脚本：`src/test/resources/cans/member-event-regression.js`（server，持续 310 tick 检查攻击间隔）与 `member-event-client.js`（client，检查动画和声音进度）。在独立测试位置使用，先清空原有成员；结束后剥离测试成员并移除脚本创建的猪，恢复后台设置。

### 玩家融合成员朝向修复（NeoForge 1.21.1）

成员的 `getXRot/getYRot/getViewXRot/getViewYRot` 统一读取玩家朝向（包括 partialTick 插值），不再停留在融合瞬间的私有角度。Entity 和 LivingEntity 的 `lookAt` 在入口整体取消，成员的 `setYHeadRot/setYBodyRot` 不反写玩家；普通 Mob、Mob 身体融合以及剥离后的成员仍走原生转向。未绕过旋风人的原生朝向、蓄力、射程或发射检查。

成品 jar 经 AutoJS 1.0.1 / KubeJS 2101.7.2-build.379 集成服 server side 执行 `src/test/resources/cans/breeze-rotation-regression.js`：同一旋风人成员仰头融合后，前、右上、后、左上四方向各生成一个真实 `BREEZE_WIND_CHARGE`，20 项检查通过，覆盖当前/插值视线一致、原生朝向判定、成员瞄准不改玩家视角。另验证剥离后成员和普通牛可正常抬头，玩家视角不变。测试位置、原有融合与 441 个临时平台方块已恢复，保存成功。独服与第三方朝向重写未在本轮验证。

## Forge 1.20.1 迁移状态

`targets/forge-1.20.1/` 已从模板迁移为可构建、可运行的实验 target。与 NeoForge 1.21.1 的已确证 API 差异由 target 后端和显式版本族胶水处理：组件/NBT、物品签名、Forge 玩家事件、属性 `Holder`/`AttributeModifier`、网络 `SimpleChannel` 与 1.20.1 `VertexConsumer` 等。属性平均、玩家速度、融合事务和追踪/外观同步算法均只保留公共实现，不再整类排除替换。共享层补充了 Java 17 兼容（`List.getFirst/getLast`、`ResourceLocation.tryParse`）及 1.20.1 SRG 名称后备。

构建与打包：

- `./gradlew clean build` 通过，42 项测试零失败；新增 `BodyTransformer120Test` 对 1.20.1 合并 jar 做真实类索引与 `Entity`、`SynchedEntityData`、`Mob`、`PathNavigation` 变换检查。
- Mixin 使用 MDG legacyforge 的 `mixin` 扩展生成 `cannedmonster.refmap.json`，并写入 manifest `MixinConfigs`；`reobfJar` 同时重映射 refmap。
- 单 jar 方案不可用：ModLauncher 会把含 `ITransformationService` 的 jar 排除出普通模组发现，Mixin 在早期读不到配置。1.20.1 改为两个文件：`build/libs/CannedMonster-forge-1.20.1-<version>.jar`（普通游戏模组）和 `build/bootstrap/cannedmonster-bootstrap-dev.jar` 重命名为 `cannedmonster-bootstrap.jar` 的启动服务/ASM jar。二者都必须放入 `mods/`。开发运行只放启动服务 jar；`runClient -PverifyPackagedMod` 自动准备这两个文件。
- 已用 AutoJS 1.0.1 / KubeJS 2101.7.2，在源码 `runClient` 和 `runClient -PverifyPackagedMod`（集成服）验证：`Entity`/`SynchedEntityData` 注入 `BoundObject`；牛+羊融合最大生命 9、成员不入世界、位置共享；三成员 7→剥离 6.5→10；generic 2 点伤害只扣 2；真实 `Player.interactOn` 空罐捕捉返回 `CONSUME`；玩家满罐融合/空罐取出最大生命 20↔15；7 个配方加载；客户端收到 1 个外观成员并提交 `[504,200]` 顶点；`ClientRiding.fusion` 为 true。
- 扩展生物矩阵：52 种生物分别作为身体（配牛成员）和作为牛身体成员，共 103 组“融合→共享血量→剥离”全部通过；逐组校验成员顺序/类型、成员未入世界、位置共享、最大生命/移动速度/护甲基础值均值、共享当前血量，以及剥离后身体属性、成员绑定和未入世界状态恢复。
- 真实 tick：10 个不同物种身体（牛、羊、猪、鸡、村民、铁傀儡、雪傀儡、悦灵、青蛙、海龟）各带成员与一个牛+羊+兔三成员身体同时推进 463 tick；槽位、最大生命、位置和成员未入世界保持，剥离后恢复。
- 交互：羊成员/羊身体均可被真实玩家剪刀剪毛，羊成员可被染料染色；牛身体+羊成员可用桶挤奶；铁傀儡身体/牛成员在低血量时被铁锭右键回复 25（10→35）并消耗铁锭。
- 玩家融合：蝙蝠使玩家 `noGravity`、鱿鱼使 `canBreatheUnderwater`、烈焰人使 `fireImmune`，剥离后均恢复；铁傀儡使最大生命 20→60；牛使移动速度 0.1→0.07→0.1；三成员融合顺序为 rabbit,sheep,cow、最大生命 10.25，依次取出 12.6667→15→20；玩家存档 NBT 保存/解绑/加载恢复成员与生命；generic 2 点伤害 15→13，剥离后最大生命恢复 20（当前血不自动回满）。
- 罐头：满大型罐捕捉融合体（Count=2）→玩家融合（成员顺序 sheep,cow，生命 12.6667）→空大型罐一次性取出 Count=2 →释放得到羊为身体、牛为成员的融合体（生命 9）→剥离恢复 10；真实投掷物 tick/碰撞捕获牛，投掷物移除并掉落名称 `Cow` 的投掷罐；阻挡位置释放失败且罐头保留内容，开阔位置释放成功；70k 字符 NBT 超限拒绝且生物不被移除；重复 UUID 拒绝重放、移除重复体后可恢复。
- 成员 AI/死亡：雪傀儡成员真实向僵尸投掷雪球，投射物 owner 为融合身体；僵尸成员白天燃烧使共享血量 15→8；史莱姆身体死亡分裂出 2 个尺寸 2 子体，每个子体保留 1 个牛成员且最大生命 7；牛+羊死亡同时产生牛肉、皮革、羊肉和羊毛。客户端视线指向牛后，玩家融合的僵尸成员原生目标变为该牛；融合体 NBT 保存/重载恢复成员、AttributeOrigins 与顺序。
- 虚拟空间（2026-12-11 接入）：`SpacePlatform`/`SpaceStore` 由占位改为实现，新增空间客户端视图、实体/包/光照/群系隔离 Mixin 和 Forge `SimpleChannel` 的 `space_room` 载荷。AutoJS 实测（源码 `runClient` 集成服）：空间罐捕捉牛得到空间 UUID 与 Count=1；`use` 进入后服务端 `SpaceManager.isInside=true`、客户端 `SpaceClientView.active=true`、生成号 1、玩家位于 `(6.5,2.0,6.5)`、客户端高度档案 -64/384、房间 chunk 存在；退出后 active=false、玩家回锚点；拾取锚点罐头、`releaseLast` 释放牛后客户端重新追踪并看到 Cow。台账写入 `saves/<world>/data/cannedmonster_virtual_spaces.dat`。未复跑丢地/整块平移、双客户端、下界/自定义维度、声音/粒子精确次数和完整 JVM 重启矩阵。
- 未验证：专用服务器（EULA 未接受）、随机生成、骑乘/传送/限时网络、完整旧战利品/派生矩阵、第三方模组和规模性能；苦力怕成员在本次短时观察中未进入膨胀状态，不能据此判定其 Goal 已通过。上述结果不能扩大为完整 Forge 1.20.1 兼容性验收。

## NeoForge 26.1 迁移状态

`targets/neoforge-26.1/` 已从模板迁移为可构建、可启动的实验 target。NeoForge 26.1 移除了 ModLauncher，FML 11 改用 `net.neoforged.neoforgespi.transformation.ClassProcessor`；本 target 因此不再使用 1.21.1 的内嵌游戏 jar + `ITransformationService` 方案，而是普通单 jar：`META-INF/services/net.neoforged.neoforgespi.transformation.ClassProcessor` 声明 `cc.sighs.cannedmonster.bootstrap.FusionClassProcessor`，由它把本模组的 `BodyTransformer`（字段重定向、`BoundObject` 槽、生命周期续接、`hurtServer`/`convertTo`/导航钩子）注册到全局类处理器链，并声明在 Mixin 之前运行。

与 1.21.1 的已确证差异通过编译期后端和版本族胶水处理，不再替换公共业务源码：`ResourceLocation`→`Identifier`、`UseAnim`→`ItemUseAnimation`、`MobSpawnType`→`EntitySpawnReason`、`InteractionResultHolder` 移除、`ThrowableItemProjectile` 包移动、`CompoundTag` 的 Optional/Value IO、`Entity.saveWithoutId(ValueOutput)`/`load(ValueInput)`、`hurt` 变 final 后的 `hurtServer(ServerLevel, DamageSource, float)`、`doHurtTarget(ServerLevel, Entity)`、三参数 `startRiding`、`Level.isClientSide()`/`getRandom()`、`shouldDropLoot(ServerLevel)`/`dropEquipment(ServerLevel)`、`isControlledByLocalInstance`→`isLocalInstanceAuthoritative`、`Brain` 记忆重载、`WaterAnimal` 包移动、属性 id 去前缀（`minecraft:movement_speed` 等）、实体渲染改为 `EntityRenderState` + `SubmitNodeCollector` 管线、物品模型需要 `assets/<ns>/items/<id>.json`、配方原料需要字符串形式。旧存档中的 `generic.*` 属性 id 在加载时按去前缀规则归一化。

构建与启动：

- `./gradlew clean build` 通过，41 项共享测试零失败。
- 开发客户端 `runClient` 启动到主菜单并进入升级后的测试世界；客户端 ASM 统计显示 `cannedmonster:fusion` 已注册（该统计按“被处理器选中”的类计数，不是实际改写数；独立探针显示约 184/6596 个类被实际改写）。
- 旧 1.21.1 世界可直接升级打开；升级界面需要手动/脚本点击“I know what I'm doing!”和“Yes”。

已用 AutoJS 1.0.1 / KubeJS 26.1.2-8.0.6 在开发客户端 + 集成服务端验证：

- 8 个罐头物品与 `cannedmonster:thrown_can` 实体类型均注册；7 个配方经 RecipeManager 按 id 命中（26.1 的字符串原料形式，配方文件放在 target 覆盖 common）。
- `/fusion spawn minecraft:cow minecraft:pig` 生成猪身体 + 牛成员：成员 `BodyLinks.body` 指向猪、`isAddedToLevel=false`、与身体同 Level、共享血量 10/10，`FusionSession` 绑定在实体槽位中。
- 空怪物罐头捕获牛：源实体移除、内容 `valid=true`、名称 `Cow`、Count=1；在玩家位置释放成功并清空，在阻挡位置释放失败且保留内容（符合设计）。
- 玩家融合牛：罐内容清空、成员数 1、最大生命 20→15、移动速度基础值保持 0.1，新增 `cannedmonster:fusion_speed` 修正 -0.03，有效值 0.07；完整退出并重启客户端后，玩家融合仍从存档恢复（成员、生命、修正）。
- 生存模式 `hurtServer` 2 点伤害只扣 2 点（15→13），没有按成员重复结算。
- 客户端收到 3 个融合体的外观视图（猪+牛、牛+成员、玩家+牛）；把猪融合体移到视野内后 `FusionRenderer` 在约 5 秒内提交 153 个切片帧，未出现渲染崩溃。真实投掷物 tick/碰撞可把牛装入投掷罐并在地面释放。
- 融合体死亡调用 `kill` 后公共死亡掉落流程无异常（未做掉落物数量矩阵）。

- 虚拟空间（2026-12-11 接入）：`SpacePlatform`/`SpaceStore` 由占位改为实现：`TicketType` 通过 `DeferredRegister` 注册（避免注册表冻结后写入）、SavedData 使用 26.1 codec、空间客户端视图/实体包/光照/群系 Mixin 与 NeoForge payload `space_room` 全部接入。AutoJS 实测（源码 `runClient` 集成服）：空间罐捕捉牛得到空间 UUID 与 Count=1；进入后服务端 `isInside=true`、客户端 `active=true`、生成号 1、玩家 `(6.5,2.0,6.5)`、高度档案 -64/384、房间 chunk 存在；退出后 active=false 并回到锚点；拾取锚点罐头并 `releaseLast` 后客户端看到释放的牛。台账写入 `dimensions/minecraft/overworld/data/cannedmonster/cannedmonster_virtual_spaces.dat`。未复跑下界/自定义维度、丢地/整块平移、双客户端、声音/粒子精确次数和完整 JVM 重启恢复。

未验证 / 已知限制：专用服务器、骑乘/传送/限时网络、完整战利品与派生矩阵、第三方模组、规模性能；切片渲染只覆盖模型/模型部件/自定义几何，成员手持物品不做垂直裁剪，守卫者光束不再有独立的身体尺度特效通道，而是随成员几何一起切片；未做截图级视觉比对。以上结果不能扩大为完整 26.1 兼容性验收。

## 项目状态

当前是 **NeoForge 1.21.1 主实验实现 + Forge 1.20.1 / NeoForge 26.1 迁移实验 target**，不是完成了任意模组兼容性的正式版本。其余 target 保留模板，不能作为可用移植版本发布。

管理员命令：

```mcfunction
/fusion spawn minecraft:zombie minecraft:witch
/fusion spawn minecraft:cow minecraft:rabbit
```

参数有顺序：前置成员先执行，后置成员是唯一加入世界的身体，并提供主要运动执行链；客户端按成员顺序组合高度切片外观。命令接受实体注册表中的 Mob 类型，不按物种 ID 编写特性组合。前置成员保留真实 Java 类型、控制器和私有字段；类加载期 CoreMod 自动扫描 Minecraft 与模组类，把选定公共身体字段的访问重定向到后置身体。反射读取原始字段不在此重定向范围内。

已实现的内容：共享火焰、血量、效果、装备等状态；前置原生行为执行；物种交互按顺序消费；成员存档与恢复；属性基础值平均及全成员物品掉落。没有注册新的融合实体类型，客户端复用成员原生渲染器进行空间切片组合。

### 属性与死亡掉落

- 每种 attribute 的**基础值**按拥有该属性的成员取算术平均，缺失不计零，同种重复成员分别计入。首次融合记录原始个体值，连续融合或两个融合体合并时按展开后的所有个体等权计算，不把旧平均值当作一个成员。身体原有的装备/药水等修改器保持一次，前置成员的修改器不叠加，也不永久烘焙入基础值；后续修改器仍按原生机制增减。
- 平均值在融合和存档恢复时应用，不每 tick 强制覆盖原生行为对属性的修改。版本 2 融合 NBT 保存有序 `AttributeOrigins`；后续重算仍以这些原始快照为准。最大生命值降低时截断超出上限的当前血量，上升时不自动回血。
- 旧版本 1 存档仍可加载，但旧存档可能已将成员属性写成共享身体值，没有原始快照，无法逆推出丢失的个体数值；迁移以能加载出的数值为起点。新版本保存后不会再发生平均值重复加权。
- 死亡时在身体的一次公共掉落流程内，分别执行各成员的原生战利品表、自定义死亡掉落和库存掉落。各自保留战利品表/随机 seed，重复类型也分别结算；羊毛颜色等条件使用对应成员状态。不是把表内每个条目变成必掉，仍遵守概率、抢夺及原生条件。
- `shouldDropLoot` 按成员分别判断，幼体不因融合获得成年掉落，幼体身体也不阻止成年成员掉落。`doMobLoot` 保留引擎原有作用范围，库存掉落入口仍在该条件之外；共享装备概率逻辑只在身体执行一次。原生库存回调照常消耗自己的库存/共享手持物品。经验维持身体一次，不求和。
- 正常经 `spawnAtLocation` 捕获的成员掉落汇总到身体的一次 `LivingDropsEvent`，取消事件阻止整批生成。不递归重放所有成员的 `die` 或公共死亡事件。未知模组绕过标准入口、直接世界生成或复制共享物品且不消耗原物品的副作用尚无通用事务保证。

验证记录：NeoForge 21.1.234 / JDK 21，`clean build verifyHotDebug` 通过，40 项单元测试零失败（新增 5 项平均值与原始快照测试）。在新建的 `Fusion attributes loot verification` 世界从成品 jar 运行 AutoJS 1.0.1 / KubeJS 2101.7.2-build.379，server side 顺序执行 `src/test/resources/fusion/attributes-loot.js`、`loot-edges.js`、`loot-age.js`，累计 49 项断言通过；包括连续/双融合展平、缺失属性、血量截断、修改器增减、三成员与同种重复掉落、公共事件一次及取消后的世界物品数、独立自定义表/seed、两个悦灵分别掉出 3 绿宝石与 5 金锭而共享 12 钻石只掉一次、幼体正反与普通牛对照。完整 JVM 重启后 `attribute-persistence.js` 3 项通过，六成员均值 340/6 保留，再加基础值 80 的成员得到七成员均值 60；客户端回读基础属性与服务端一致。上述结果不代表第三方自定义死亡管线或独立服务器已经验证。

### 视觉融合（NeoForge 1.21.1）

- 未编辑时按融合顺序从上到下划分等高区域，最后一段属于身体；各模型按身体宽高对齐。每层模型的原点固定在该层高度槽的底面，渲染、剔除包围盒与编辑器手柄共用这一原点，未编辑的旧宽高适配把负槽底写进层位移，所以首次打开仍与原画面一致。两成员表现为上/下拼接，多成员增加中间切片，不按生物 ID 或骨骼名字穷举。
- 手持装有融合体的大罐头潜行右键，编辑切割面的位置、角度及各层模型的位移、旋转和三轴缩放。`重置` 把模型恢复为原生比例（位移与旋转清零、三个缩放轴均为 1），不重新套用旧的宽高适配，也不再乘任何隐藏适配系数；重置后的每层仍停在自己的槽内显示，不会因切面裁掉而消失。重置只改草稿，保存不会关闭界面。
- 编辑器以打开时的组合尺寸和预留边距设置默认比例；旋转视角和修改模型参数都不自动缩放。需要查看放大后的完整模型时使用滚轮或缩放按钮。取景只决定相机，世界几何、各层位移/旋转/缩放和用户缩放都不因此改变；编辑器手柄与模型共用同一相机。
- 保存目标区分罐内生物、当前这一个罐头物品、玩家默认和服务器默认（需管理权限）。物品默认不应随罐子倒空而丢失，修改默认也不追溯改写已经放到世界里的生物。
- 捕获原生渲染器向 `MultiBufferSource` 输出的四边形/三角形，真正裁剪跨界面并插值 UV、颜色、光照和法线。保留原材质和渲染层，不只是叠加完整模型或丢弃越界顶点。两层裁剪里未使用的半空间必须以**有限**正值参与插值：若用 `+Infinity` 表示无界切面，另一切面的交点会插值出 `Inf - Inf = NaN`，该 NaN 又被无界切面判为外侧并写出 NaN 位置，整块跨切面的四边形被 GPU 丢弃，表现为该层侧面整体消失而不是只裁掉切面一侧。工作区还在交点参数非有限时退回前一顶点，任何情况下都不输出非有限顶点。
- 外观包同步的布局沿用当前实现（服务端推导并下发）。已知相邻缺陷本轮未改：服务端 facet 的 `getBbWidth/getBbHeight` 返回身体尺寸，`VisualLayout.legacy` 因此在服务端得到全 1 缩放并同步到客户端，覆盖客户端按显示实例尺寸推导的适配比例；成员比自己的槽底更矮时（例如猫成员叠在 1.4 格高的身体上）整层落在切面外侧，完全不显示。改为只同步显式保存的布局，或让服务端按 `EntityType` 尺寸推导，需要与编辑器“首次打开与世界画面一致”的要求一并决定。
- 服务端在开始追踪、组合变化及每 20 tick 同步完整 `SynchedEntityData`（含默认值）；每 2 tick 独立比较，只发送变化字段，没有变化不发包，不消耗原生 dirty 标记。外观协议版本为 4（外观包携带世界布局），客户端／服务端须同时更新；缺少完整基线的客户端拒绝增量，等待完整补全。客户端创建不入世界的显示实例，保持真实类型；运动姿态、行走进度、装备来自身体，物种同步字段独立。名字/拴绳、阴影/火焰只执行身体的公共入口。
- 不改变碰撞箱、命中或运动规则。剔除范围按身体尺寸保守外扩；这不是任意模型实际几何范围的精确计算。
- `fusion.visual.VisualViews` 保存每个根实体的有序世界布局：`layout(entity)` 读取，`set(entity, layout)` 写入服务端权威值。布局按层（切片权重、可见性、位移/旋转/缩放）和切面（归一化高度、原点与旋转）描述，以 `cannedmonster:layout` 直接写在根实体 NBT 上，由 `FusionRuntime.save/load` 随实体保存与恢复（26.1 经 Value IO），因此罐头捕获/释放、玩家重登和完整重启后保留。剥离开头成员或前置融合时按新成员数重排层，保留剩余层的自定义值并重建切面；未显式保存布局的融合体继续按成员数生成默认等高层。外观完整快照携带布局，差分只在布局值变化时携带；预览宿主是未加入世界的客户端实体，布局存放在客户端视图表，切世界或宿主移除时清理。物品预览对普通/大型罐头显示其自身内容；空间罐头按最近进入优先（LIFO）的有界快照只显示一名居民，每 15 秒基于单调时钟轮换，tooltip 标注“居民 n/总数”；不同居民绝不拼成融合体，只有被选中的居民本身是融合体时才按它自己的成员组成显示。空间快照只保留实体类型与少量标量外观字段，不写入 UUID、坐标、生命、私有物品栏、装备/掉落或属性原始值；无效或仍超限的条目保留空占位，不跳过位置去显示另一名居民。
- 玩家融合复用同一高度切片：玩家是最后一段，成员在其上；第三人称渲染玩家与成员，第一人称保留原版手臂和摄像机。玩家外观包会发给玩家自己及追踪者。
- **边界**：目前不封闭切口、不自动识别头/腿/翅膀，不保证不同体型间没有接缝和拉伸。仅覆盖标准缓冲路径的 QUADS/TRIANGLES，其他图元会警告并省略；绕过接口的自定义绘制、光影模组、第三方生物尚未验证。显示实例每游戏 tick 推进原生物种客户端段，在 Mob 公共边界截断，不运行服务端 AI；成员实体事件使用独立通道并复用原生客户端分派，重复快照不会重复触发字段更新。守卫者蓄力时钟从原生 Goal 同步，循环声音随实例销毁停止，光束独立于模型切片绘制，第一人称也走世界效果阶段。模组私有网络包仍需另行验证。网络与逐帧几何分配尚未经过大型群体性能测试。

视觉验证：NeoForge 21.1.234 / JDK 21，`clean build verifyHotDebug` 通过，35 项单元测试零失败（新增 8 项裁剪、插值与面积守恒测试）。使用 `runClient -PverifyPackagedMod` 从最终 jar 启动，在新建的 `Fusion visual slices verification` 世界，通过 AutoJS 1.0.1 / KubeJS 2101.7.2-build.379 的 server/client 两端执行：

- `src/test/resources/visual/spawn.js` 创建红羊→牛、蓝羊→猪→牛、红羊→蓝羊；实际画面检查确认两段/三段切片及同类成员颜色隔离。
- `assert-client.js` 检查成员数量、不入世界、颜色隔离和真实世界渲染的非空几何输出，每次 20～21 项断言通过（末次绘制为两段或三段会改变数量）。完整退出 JVM、重新启动最终 jar 后，三组仍恢复并通过。
- `change-state.js` / `assert-changed.js` 检查绿色与剪毛更新，3 项通过；另实际验证恢复白色默认值及未剪毛状态，不残留旧数据。
- 玩家离开 1000 格后，身体停止追踪、显示缓存清除；返回后三组重新同步，断言通过。客户端资源重载完成后再次通过。每次检查 AutoJS 的 `ok`、`isError`、`diagnostics`；这不是第三方模组或独立服务器验证。
- 外观编辑器重置可见性修复：此前切面按身体空间裁剪，但层原点留在身体地面，`重置` 后三轴缩放的短成员整体落在下方切面外侧而消失。现在层原点固定在其高度槽底面，渲染、剔除包围盒与编辑器手柄共用该点；未编辑的旧宽高适配把负槽底写进层位移，初始画面不变。`clean build` 通过（NeoForge 1.21.1 180 项、common 116 项单测零失败），并在 `run-space-test` 的 `Can Editor E2E` 世界用 AutoJS 实拍两成员（鸡→牛）大罐头：`screenshots/inspect-editor-default-fixed.png` 与修复前默认画面一致（层位移显示 -0.50），`screenshots/inspect-editor-reset-fixed.png` 中重置后上层鸡完整停在自己的槽内、下层牛腿仍在下方槽，手柄落在鸡脚底的切面。世界渲染与编辑器预览调用同一 `FusionRenderer`/`VisualGeometry`，本轮未另拍世界截图。
- 外观编辑器预览取景修复：默认相机此前只按身体包围盒取景，成员模型超出碰撞箱的头部/喙/角会被预览顶边裁掉。现在取景框排除顶部提示行与底部工具条，并按**实测渲染几何**（1.21.1/1.20.1 在预览渲染时记录宿主空间顶点包围盒）等比缩放，首帧用层包围盒估算；只改相机，不改变世界几何、层位移/旋转/缩放或用户缩放。1.21.1 用 `NeoForgePreviewBounds`、1.20.1 用 `LegacyPreviewBounds` 接入各自顶点契约，26.1 提取管线暂按包围盒估算。`clean build` 通过（NeoForge 1.21.1 183 项、common 119 项单测零失败），并以打包 jar 运行 `runSpaceTest -PverifyPackagedMod` 实拍：`screenshots/inspect-editor-default-framed.png`（旧宽高适配，鸡头/喙与牛腿均在内容区内且留有边距，层位移仍为 -0.50）与 `screenshots/inspect-editor-reset-framed.png`（重置后三轴缩放 1.00，鸡头/喙完整、牛脚完整，未越过提示行或工具条）。
- 切面裁剪侧面消失修复：上层成员的跨切面四边形此前会整体消失（只剩未跨面）。原因是未使用的半空间以 `+Infinity` 距离参与交点插值，`Inf - Inf` 得到 NaN，NaN 被无界切面判为外侧并写出 NaN 位置，GPU 丢弃整块三角形；现在无界切面返回有限距离，且交点参数非有限时退回前一顶点。`common` 126 项（新增 `SliceBandRegressionTest` 7 项：单个切面的矩形、猫躯干六面、双切面六边形、45° 旋转切面/双平面带、三角扇面积与绕组）、NeoForge 1.21.1 190 项、Forge 1.20.1 127 项、NeoForge 26.1 126 项单测零失败。`run-space-test`（AutoJS，同一 `cat -> cat` 融合、同一相机、`tp` 固定位置）实拍对照：`screenshots/cat-fusion-flank-before-fix.png` 上层躯干只剩顶面薄片、侧壁缺失；`screenshots/cat-fusion-flank-after-fix.png` 侧壁连续到切面。两轮 `lastVertexCounts` 都是 `[352, 304]`，说明本缺陷只产生 NaN 顶点、不减少顶点计数，计数不能作为该缺陷的证据。未做成品 jar、第三方模型、光影和逐帧性能验证。

### 无物种穷举的执行规则

- 已删除 `SHARED` 字段名白名单。自动发现 Entity / LivingEntity / Mob 的实例字段，按默认身体归属生成访问桥接；物种子类的字段默认保留在成员本身。引擎的实体类型、同步数据、随机数、Brain、GoalSelector、控制器、导航与感知对象按类型保持成员私有。运动输入字段由引擎输入方法的写集合推导；世界登记标志由 `isAddedToLevel()` 的读取推导，不依赖具体字段名字。这是显式引擎协议，不是自动推断任意字段的业务含义。
- 为 Entity 和 SynchedEntityData 注入绑定槽，身体字段访问不再查询全局同步映射。普通实例槽为空，直接访问自身。保留原有 final 字段约束，不再统一移除 final。
- 不再由 EntityTickEvent 补调 tick、aiStep、serverAiStep。自动为 Mob 子类已有的 tick/aiStep 实现安装入口，在原 super 到达 Mob 时续接下一个成员，最终由身体执行公共部分，再反向返回各成员后置代码。没有调用 super 的成员返回后才进入下一个成员；这是确定的顺序规则，不是凭空还原它没有调用的父类代码。
- aiStep 分派由原生 tick 实际触发；不同调用仍独立处理，不做全 tick 方法名去重。成员的 AI 在该成员实际到达 aiStep 的公共边界时执行。线程局部调用帧在异常退出时清理。
- 已删除速度快照及回滚。前置成员的自主导航请求经会话仲裁转接到身体导航：`createPath`/`moveTo`/`stop` 由融合顺序最靠前且仍持有路径的成员独占，路径结束后释放，身体自身的路径请求排在其后。成员自己的导航/控制器 tick 仍不执行。未获骑乘执行凭据的前置成员不能提交第二份物理。
- 骑乘在服务端统一选择有资格控制实际乘客的原生成员（前置顺序，最后身体），在可嵌套、异常安全的执行帧内成组执行该成员的 `getRiddenInput`、`tickRidden`、`getRiddenSpeed` 和 `travel`，真正的 `Entity.move` 转交身体。执行中检验会话和乘客身份，融合重组或下马后旧凭据失效。显示实例只渲染，不再执行骑乘回调。
- 速度恢复身体共享，外部对成员施加的标准速度修改可作用到身体；不再全局私有化 deltaMovement。字节码扫描从 Entity.setDeltaMovement 的字段写集合推导速度字段，在生物子类直接 tick/aiStep 中的 setter 与直接字段写入处附带调用来源：有效骑乘期间，同身体的自主速度写入不覆盖骑手控制，非同身体目标不受此过滤。不按物种分支。辅助方法内写入、反射和模组混合语义运动尚未通用接管；不是任意运动代码的语义分类器。
- 骑乘身份始终是身体。融合体运动由服务器权威执行，客户端阻止本地 move 并接收原生位置同步，服务端拒绝融合坐骑的客户端位置提交；普通实体仍走原版。独立控制载荷包含身体 ID/UUID、会话 UUID、控制玩家及单调序号，控制变化在真实身体 tick 后发送，开始追踪补发；客户端清理停止追踪/切世界状态。加速物品只在原版 FoodOnAStickItem.use 内查询载具时使用当前骑乘来源视图，原版 boost、耐久和返回逻辑保持一次。
- 自主导航的停驻与取消分开处理：成员仍有运行中的 MOVE Goal 时，停止路径可以保留停驻权，防止身体闲逛把已到达目标的融合体带走；行为退出后释放。真实导航 tick 内的卡住/超时停止可撤销当前路径，不再被成员所有权挡住。原生导航入口转接携带明确成员上下文，非归属成员不能随意停止他人的路径。这仍是成员级规则，不是完整的 Goal/Brain 行为对象事务。
- 成员 `getNavigation()` 保留原生对象及具体类型，配置方法和自定义子类状态仍在原对象上；ASM 按 PathNavigation 的标准请求签名拦截其已扫描子类覆写，获准后转接到身体导航，不再返回统一代理。标准路径查询、提交、停止、重算和运行状态视图保持仲裁；节点求值器和子类配置不替换成身体具体类型。自主跨成员运动能力仍只取身体导航，不能自动组合任意自定义导航算法；模组私有新增方法、直接导航字段操作、加载后动态生成类、完整导航通道隔离及任意 Brain 停驻语义仍未通用覆盖。
- 类目标按继承关系和实际字段访问筛选，继承字段声明解析缓存；没有实体 ID、物种组合或能力配方表。

- 身份边界：TargetingConditions 自排除与 Level 的排除实体查询识别统一身体；Projectile.setOwner 和 DamageSource 构造时把成员转换为身体，不改写全局引用比较或强转。
- 玩家交互：原生 Player.interactOn 与 NeoForge 公共事件只对身体执行一次，不再递归重放整条玩家管线。身体的公共实体处理完成后，在 mobInteract 内按成员顺序尝试实体行为；若所有实体行为 PASS，再在原生物品阶段按成员顺序尝试 ItemStack.interactLivingEntity，最后回退身体，非 PASS 即停止。公共消耗/事件收尾保留在原位置。顺序是“全部实体行为，再全部物品行为”，不是每个成员重放整个动作。未知物品/成员自身在 PASS 前产生副作用仍可能按视图发生多次，不能等同于任意代码的事务回滚。
- 移除与派生：remove 的公共身体部分只执行一次，绑定延迟到整次移除结束后清理。CreationOrigins 用 ASM 数据流识别当前成员 getType() 返回值传入 EntityType.create(Level) 的调用（支持局部别名，混合来源则拒绝），在该调用返回时记录对象身份与源成员的一次性凭据。只有当前 KILLED 移除帧内、相同来源且凭据尚未消费的新 Mob，才会继承成员组成；仅同类型或仅处于死亡调用栈不再足够。这证明的是限定工厂来源，不证明业务上必然为后代；辅助方法、反射、异步和其他工厂目前不自动继承。
- 派生状态规则变更：新子体保留原生生成代码已设置的状态，替换其来源成员；其他成员只按原类型新建，不复制死亡父体 NBT。组成、顺序和身体选择保留，但这些新建成员的变种、库存、装备、模组资源和个体记忆不继承。这避免通过复制未知状态制造多份资源；原生子体代码自行赋予的资源仍由原模组负责。新身体使用子体位置和速度，正常存档加载仍恢复完整已保存状态。

**尚未完成**：完整世界身份与所有事件来源映射、任意 hurt/die 回调合成、前置物种的私有网络包/实体事件/依赖 tick 的动画同步，以及大规模模组兼容测试。当前覆盖 remove，不覆盖直接调用 setRemoved 而绕过 remove 的物种回调；异步派生、改变 EntityType 的派生及任意变身不在该继承协议内。原始 class 预扫描不保证覆盖其他变换器随后增加的字段；反射、VarHandle、字段 MethodHandle、native 访问及绕过公共运动入口的直接位置写入尚未统一接管。共享基类中的额外模组状态采用默认身体归属，不能自动证明其语义正确。多个成员共有的物种中间父类仍按成员执行。这不是任意方法的通用解释器，不应宣称任意模组都已兼容。

### 初版运动改动实测（历史失败，后续修复见下）

NeoForge 21.1.234 / JDK 21，从 `runClient -PverifyPackagedMod` 加载成品 jar，在独立 `Fusion motion verification` 世界使用 AutoJS 1.0.1 / KubeJS 的 server/client 两端验证。脚本位于 `src/test/resources/motion/`：依次执行 setup（等待 160 tick）、flight（等待 80 tick）、riding、water（等待 80 tick）、reverse-riding（等待 80 tick）；assert-reverse 保留反向骑乘的失败判定。各脚本依赖前序作用域，重载后须从 setup 开始。

- 胡萝卜钓竿诱惑：原生猪、苦力怕→猪、猪→苦力怕在 160 tick 时分别位移 6.94、6.79、6.88 格，距玩家 2.07、2.52、2.18 格，前置成员均未登记入世界。
- 苦力怕→悦灵：生存玩家作为原生攻击目标，身体在无地面支撑的 Y≈204 飞行 80 tick，位移 7.47 格，距离由 10 降到 2.59 格，成员开始膨胀。此项不是悦灵认主跟随验证。
- 鱿鱼→猪：真实客户端骑乘在陆地推进；一格深水中连续 80 tick 沿玩家朝向前进 6.98 格，vehicle/rootVehicle 均为身体，控制者为玩家。仅浅水，不代表深水不下马。
- **失败：猪→鱿鱼**。可上鞍、上马，服务端与客户端均识别玩家控制，控制成员索引为 0；但鱿鱼 travel 忽略骑乘输入且身体后置 aiStep 继续产生自主速度。80 tick 仅净前进 0.37 格，横向偏移达 2.48 格，未修复定向骑乘。当前实现不是完整方案中的服务端权威骑乘，也未接通骑乘来源的完整 travel 链。
- 重启客户端后，猪→鱿鱼的胡萝卜钓竿经客户端 `gameMode.useItem` 发包，在生存模式服务端耐久由 0 变 7（一次损耗），载具仍为身体；未据此断言实际速度提升。

因此不能将当前运动改动认定为全面通过；尚需补齐反向骑乘运动执行、深水、转向、独立服务器和历史回归。退出调试时恢复后台模式；测试实例退出时出现主线程等待，另由 server halt 请求收尾，不算正常退出/存档恢复验证。

### 实体目标追击（鱿鱼＋苦力怕）

在上述世界继续验证“前置成员追击生存玩家”的通用通路。`FusionPursuit` 在成员向导航查询实体路径时登记意图；刷新窗口 40 tick、要求至少 2 次查询，且只有距离仍大于 4 格、一个窗口内未接近 0.5 格时才切换到直接推进。直接推进按身体 `MOVEMENT_SPEED` 设定朝向目标的速度并执行身体 `move`，不做障碍寻路；成员自己的随机速度写入不再推动身体；进行中的前置追击在刷新窗口内保留身体导航权，避免身体 Brain 抢回运动。`clean build verifyHotDebug` 通过，59 项单元测试零失败（新增 6 项追击计时测试）。

- **苦力怕→鱿鱼**：深水 160 tick，距离 9.51→3.62，前置成员未登记，`direct` 生效。
- **鱿鱼→苦力怕**：深水 160 tick，距离 10.33→6.53，由身体原生游泳/寻路完成，`direct` 未触发。
- **非融合鱿鱼对照**：同水域 320 tick 未启用融合推进（`direct=false`），仅随机游动。
- **回归**：苦力怕→悦灵飞行追击 100 tick 前进 7.40 格、接近至 2.67 格并膨胀；原生猪与苦力怕/猪正反诱惑保持约 2.1～2.3 格；猪/鱿鱼正反骑乘仍各 80 tick 前进 7.60 格、横移 0；牛→兔子挤奶、融合 NBT、外部成员速度、普通实体权威均通过；客户端异常载具坐标仍被拒绝。

**边界**：直接推进只针对活体实体目标、仅在长时间无进展时启用，绕开障碍寻路，可能贴墙或穿越狭窄水域；`createPath(Entity)` 查询需要连续出现，单次可达性查询不会启动追击；目标切换会重置窗口；辅助方法或反射中的私有速度写入、第三方 AI 的自定义运动、复杂战斗与跨维度追击未覆盖。

### 服务端权威骑乘修复与回归

在上述独立验证世界，以 NeoForge 21.1.234 / JDK 21 从最终 jar 重启测试，AutoJS 1.0.1 / KubeJS 2101.7.2-build.379 的 client/server 两端执行。`clean build verifyHotDebug` 通过；骑乘部分当次构建为 53 项单元测试零失败，新增/更新覆盖执行帧嵌套和异常恢复、同身体生命周期速度边界、直接字段写入与停驻权。追击改动后的最终 jar（SHA-256 `7010296da930a23426d6013ea8610be5391bf2eaf26648aeb04a23f8f788afd6`）为 59 项单元测试零失败，并复跑了本节与追击节的场景。

- **猪→鱿鱼、鱿鱼→猪浅水骑乘均通过**：各观察 80 个真实身体 tick，沿骑手朝向前进 7.60 格、横向偏移 0，成员不登记入世界，玩家始终骑身体。客户端 `isControlledByLocalInstance` 为 false，运动由服务器执行。
- **转向**：客户端实际改变视线后，60 tick 的后续位移 x=-5.50、z≈0.10，身体方向跟随骑手，不再按鱿鱼随机速度漂移。
- **原生加速链**：客户端 `gameMode.useItem` 发包，陆地基线约 0.2354 格/tick，加速采样约 0.2782 格/tick，服务端钓竿耐久只由 0 变 7。boost 持续时间原生随机，各次采样增速不同，不以固定倍率断言。
- **外部速度和释放**：向身体、前置成员分别注入 0.3 水平速度，随后各产生约 0.656 格额外横移；收竿后失去控制资格，下马后乘客关系清除。原生 `knockback(0.4,1,0)` 另测可改变身体共享速度；这不是所有第三方伤害回调测试。
- **网络权威**：客户端发送 x=10000 的载具位置包，服务端身体 x 保持 0，未接受该位置。仅验证融合载具入口，不修改普通载具坐标校验。
- **深水原生对照**：各观察 40 tick，原生猪与猪身体融合体均自动下马；鱿鱼身体保持乘客并前进约 3.60 格。保留原生身体的下马规则，没有把“深水不下马”强加给所有融合体。
- **原场景回归**：160 tick 后原生猪、苦力怕→猪、猪→苦力怕距持竿玩家分别约 2.07、2.27、2.18 格；修复了成员到达后身体闲逛抢回运动的问题。苦力怕→悦灵在 Y≈204 飞行追击生存玩家，80 tick 前进 7.47 格、接近至 2.59 格并开始膨胀。飞行断言采用不超过 200 tick 的有限窗口，避免依赖随机 AI 的固定启动时刻；不代表悦灵认主跟随已验证。
- **旧入口**：牛→兔子仍能经公共交互挤奶，融合 NBT 保存/加载保留牛成员，非授权成员 travel 不移动身体，外部成员速度写入仍到达身体，普通未融合实体没有启用融合运动权威。只复跑这些旧入口，未宣称完整属性/掉落/派生矩阵全部重跑。

回归入口位于 target 的 `src/test/resources/motion/`。完整重跑前重新加载 server/client 脚本，避免旧观察器复活。先执行 setup（160 tick）、flight（等待 flightDone，最多 200 tick）和 assert-flight；再执行 authority（两段各 80 tick）与 assert-authority。authority-turn 配合客户端 `AutoJS.lookAt(AutoJS.pos(-30,201,-20))`，等待 60 tick 后 assert-authority-turn；authority-edges 配合客户端 authority-boost-client，等待 180 tick 后 assert-authority-edges；authority-forces 等待 100 tick 后 assert-authority-forces。authority-deep 等待三段各 40 tick 后 assert-authority-deep，另运行 native-regression。网络测试脚本要求先重新挂载有效融合坐骑。脚本中的生物类型只用于对照测试，不进入生产分派规则。

独立服务器曾用同一成品启动到 Done，但默认 run 目录与客户端共享，出现日志锁定和 AutoJS 25585 端口冲突；立即停止并清理该次新建的服务端 world/server.properties，**没有完成独立服务器行为验证**。完整隔离独服、第三方生物、模拟网络延迟、长期骑乘及大规模性能仍未验证。导航私有方法/直接字段、完整 Goal/Brain 请求事务和跨成员导航通道仍是明确剩余边界，不把本轮核心骑乘修复等同于整个通用融合架构完成。

### 原生导航类型与追击仲裁修复（2026-11-16）

- 删除统一 PathNavigation 代理和 Mob.getNavigation 返回值替换。成员返回原始导航实例，保留地面/飞行具体类型、配置 setter、节点求值器和子类私有状态；ASM 从 PathNavigation 公共/受保护声明提取标准请求签名，在已扫描子类覆写入口转接到身体导航。非融合实例和玩家成员没有 Mob 运动会话时保持原入口，未获路径权的成员看到空路径/完成状态，不得停止其他成员路径。
- FusionPursuit 登记之前检查 mayPath，调用来源沿 NAVIGATION_CALLER 传递，被拒绝的低优先级成员或身体请求不能替换目标、来源或刷新窗口。修复旧代理重复登记掩盖的计时问题：单次查询保持待定直至 40 tick 超时，但不会启用直接推进；至少两次获准查询后才按原进展窗口判定。直接推进仍不做障碍寻路。
- NeoForge 1.21.1 / JDK 21：`clean build verifyHotDebug` 成功，94 项测试通过，0 失败/错误/跳过；新增未知导航子类的类型/配置保留与 ASM 栈类型验证、分离查询计时回归。成品 `runClient -PverifyPackagedMod` / AutoJS 1.0.1 / KubeJS / Rhino，在 `Fusion motion verification` 世界运行 `motion/navigation-regression.js`：28 项断言通过，覆盖原生导航对象身份、ground instanceof、子类 setter、解绑保持实例、路径与查询优先权、MOVE Goal 停驻/释放、失败查询不污染追击及无路径时刷新窗口保留。
- 最终成品重新执行地面诱惑对照与苦力怕/猪正反 160 个真实 tick，均移动超过 5 格并靠近至 2.3 格内；苦力怕→悦灵飞行追击在 100 tick 接近至 2.67 格并进入膨胀。水下苦力怕→鱿鱼与反向组合各 160 tick，距离分别约 9.51→4.37、10.51→4.60，直接推进启用；普通鱿鱼对照不启用。挤奶、NBT、非授权 travel、外部速度与普通实体权威回归通过。
- 猪/鱿鱼正反浅水骑乘各 80 个真实身体 tick 前进 7.60 格、横移 0；原生加速从每 tick 0.2354 增至 0.2847，耐久损耗 7 一次，身体/成员外部横向冲量各约 0.656 格。拒绝客户端提交 x=10000 的载具坐标且原生击退保留。最终 server/client KubeJS 日志均 0 错误/警告，释放输入、清理带 motion-verification 标记的测试体并保存，退出 JVM。
- 首轮飞行检查发现单次意图过早清理并修正；之后重复注入旧观察器造成计数污染，重载隔离后按原阈值通过。flight.js 新增 runGeneration，防止同作用域重复运行时旧观察器复活；没有降低通过阈值。

本轮未完成独服双客户端、第三方生物、自定义导航私有方法/直接字段、动态生成导航类、完整 Goal/Brain 事务或完整旧测试矩阵。保留真实类型不等于任意自定义算法已与身体运动合成，不能保证未覆盖功能零回归；上述实际回归范围是本轮兼容性证据。

### 启动索引、会话与外观分配优化（2026-11-16）

- `BodyTransformer` 在启动推导结束后用独立类布局替换完整类树，不长期保留方法指令；继承关系缓存与类级判断减少逐指令遍历。扫描覆盖范围、真实类型和既有字段归属规则不变。
- 身体实例 session 槽保存有序成员、属性原始值、生命周期调度与运动状态。普通实体无会话直接退出，不再逐次查全局同步会话表。全局 HOSTS 仅供停止清理/配置刷新；成员原始 UUID 在绑定前记录，归属表随 attach/detach/回滚更新，prepend 查重不再触发全体成员 NBT 保存。成员仍以真实实例执行，原有剥离、重组与存档顺序不变。
- 外观每 2 tick 独立比较数据，复用未变化的序列化值；只发差分字段，无变化不发包。开始追踪、组合变化、成员事件和每 20 tick 补全使用完整快照，包含默认值且不消耗原版 dirty。单人补发不推进其他追踪者的基线；客户端缺基线拒收增量。**网络协议版本更新为 4，客户端与服务端必须一起更新。**
- 客户端按 accessor ID 缓存字段定位，缓存成员实体列表，装备按内容变化复制且不与身体共享引用。离开视图的序号墓碑最多 4096 条、保留 200 客户端 tick，换世界清空；活动视图和事件序号去重保留。
- 几何捕获改为可增长连续 float 缓冲，渲染器复用捕获器，双工作区执行两平面裁剪并插值全部属性；不再为每个顶点/交点/多边形创建对象。仍保持 QUADS/TRIANGLES 真正裁剪，不是逐顶点丢弃；RenderType 缓存超过 256 时在下次重置清理。
- NeoForge 1.21.1 / JDK 21：`clean build verifyHotDebug` 成功，92 项测试通过，0 失败/错误/跳过。新增测试覆盖类布局不引用源指令树、实例调度槽、差分/空变化/组成更换、可变数据复制、协议标志及连续裁剪与原算法一致性。
- 最终 jar 用 `runClient -PverifyPackagedMod`、AutoJS 1.0.1 / KubeJS / Rhino 进入专用 `Fusion motion verification` 世界：100 个真实身体 tick、玩家鱿鱼 aiStep/2 点伤害、prepend/peel 顺序、重复 UUID 拒绝、剥离后重新绑定及 NBT 保存加载通过。客户端收到颜色/剪毛变化，切片实际提交 `[504,200]`（剪毛后 `[256,200]`）顶点；相同装备重复 pose 保持同一副本而不引用身体物品。
- `bootstrap/appearance-codec.js` 使用游戏原生注册表与真实 serializer 编解码，羊的 18 字段完整样本为 119 字节，单个羊毛字段差分为 64 字节，原版 dirty 保持 true；这是单样本载荷比较，不代表全场景带宽提升比例。`appearance-order.js` 验证增量应用、旧完整快照不回滚新状态、旧增量不复活已清理组成。JUnit 不启动完整 NeoForge，纯差分测试使用 serializer 契约；原版注册表路径由成品实测覆盖。
- `saveEverything(false,true,true)` 返回 true，正常退出 JVM 后再次启动，同一 UUID `3c294d41-8d66-4fa0-bd99-e73a947563ee` 的牛身体恢复羊成员、蓝色与剪毛状态，服务端绑定及客户端完整快照通过；最终 server/client 脚本日志均 0 错误/警告，测试实体清理并保存，测试 JVM 退出。一次较早验证进程因任务超时退出，最终持久化结论来自之后的正常保存/退出/重启。

运行脚本位于 target `src/test/resources/bootstrap/`：先运行 `optimized-session.js`，客户端获取该测试体及显示成员作为 `optView`/`optDisplay`，再运行 server `appearance-codec.js` 和 client `appearance-order.js`；需在原 motion 平台附近，测试身体设无敌防止旧测试怪物杀死。测试脚本不属于生产物种规则。未重跑独服双客户端、第三方生物、完整旧矩阵、长时间探索和大规模性能；没有宣称具体启动内存/帧率提升百分比。其他 target（除已迁移的 Forge 1.20.1）仍为未移植模板。

### ASM 边界与原生调用句柄修复（2026-11-16）

- 字节码索引忽略模块描述文件，继承查询接受空父类；multi-release jar 仅在 manifest 声明启用时选择不高于当前 JVM 的最高版本类，未来版本字节码不会被解析。覆盖目录与 ZIP 文件系统测试。
- 方法体变换统一跳过 abstract、native 与空指令声明，不再给 native tick/aiStep 或导航、伤害、移除入口写入非法 Code。native 内部行为仍不在 ASM 覆盖范围内。
- OrderedCalls 从继承链的公共方法声明取得虚调用句柄，HurtCalls 从 LivingEntity 公共契约取得虚调用句柄，非 public 实体实现类仍执行真实覆写；Player 的 findSpecial 精确调用保持不变。新增生成类测试实际调用非 public 成员 tick/aiStep/hurt，并检查玩家子类不会改成 ServerPlayer 式再次虚分派。
- NeoForge 1.21.1 / JDK 21 执行 `clean build verifyHotDebug`：84 项测试通过，0 失败/错误/跳过。成品 `runClient -PverifyPackagedMod` 在专用 `Fusion motion verification` 世界，用 AutoJS 1.0.1 / KubeJS / Rhino 验证 `bootstrap/asm-smoke.js`、`assert-asm.js` 和 `native-calls.js`：身体恰好推进 100 个真实 tick，成员顺序、共享字段、绑定和不入世界通过；玩家前置鱿鱼原生 aiStep 推进，generic 2 点伤害恰好扣 2 点血。最终调用 ok=true、无 isError，server 日志 0 错误/警告。玩家原有成员通过 prepend/peel 保留，测试后恢复模式、血量和自然回血规则。
- 非 public 实现类由字节码生成测试覆盖，本轮未安装第三方生物模组；未重跑其他 target、独服、完整旧矩阵或性能测试。当前融合实现已在 NeoForge 1.21.1 验证，Forge 1.20.1 为迁移实验 target；其他 target 仍为模板。

### ASM 启动入口迁移验证（2026-11-16）

仅 NeoForge 1.21.1：删除 NeoForge coremod 实现和服务注册，改用 ModLauncher `ITransformationService` + 独立 ASM 变换器。已有 Mixin 与融合规则保持不变；不是把字节码修改本身移除，也不宣称跨加载器通用。

- JDK 21 执行 `clean build verifyHotDebug` 成功，78 项测试通过，0 失败/错误/跳过。新增测试覆盖无类加载索引、缺失目录失败、外部字段使用者纳入变换，以及实际发布 jar 的 SERVICE/GAME 包隔离。
- 成品 `runClient -PverifyPackagedMod` 和源码 `runClient` 均实际启动并进入已有专用测试世界 `Fusion motion verification`。AutoJS 1.0.1 / KubeJS 2101.7.2-build.379 / Rhino 2101.2.7-build.81；`status` 确认 client/server 可用，client 负责后台模式与打开世界，server 执行断言。
- 两种入口均运行 `src/test/resources/bootstrap/asm-smoke.js` 与 `assert-asm.js`：服务列表包含 `cannedmonster_asm`，牛→羊→兔子融合的身体推进恰好 100 个真实 tick，成员顺序、绑定、成员未登记且不在世界、共享氧气字段写入全部通过。最终 `ok:true`、无 MCP `isError`，server `kubejs_log` 的 errorCount/warningCount 均为 0。
- 成品运行 `motion/native-regression.js`：生存模式挤奶返回 CONSUME 并得到奶桶、融合 NBT 保存/加载、成员 travel 不移动身体、外部速度写入共享、普通实体权威未改变通过。脚本前置条件为玩家存活、测试平台区块已加载且挤奶使用生存模式；创造模式保留空桶不是融合失败。
- 成品 `saveEverything(false,true,true)` 返回 true，完整退出 JVM 再启动同一成品，`bootstrap/verify-persistence.js` 恢复同一 UUID `295d9d16-85f3-48f0-926c-b474f0119adb`，成员仍为牛、羊，身体仍为兔子；随后源码入口也读回通过。最终清理本次带 `asm-verification` 标记的测试体并保存，退出测试 JVM。

重跑先隔离旧脚本观察器，准备原 motion 测试平台，让存活玩家位于 `(0,200,0)` 附近；在 server side 执行 smoke，等待至少 100 个真实 tick 后执行 assert。需要跨 JVM 验证时保存、退出、重启并加载同一测试世界，再执行 verify-persistence，不能先重跑 smoke（它会替换旧测试体）。

本轮未重跑独立服务器行为、完整罐头/玩家输入/战利品/派生矩阵、第三方生物或规模性能；下列历史记录不是新入口下这些场景的验证。外部发布平台对内嵌 metadata 的识别也尚未验证，见 [发布指南](docs/PUBLISHING.md)。

### 已执行的历史验证

NeoForge 21.1.234 / Minecraft 1.21.1 / JDK 21；开发客户端加载 AutoJS 1.0.1、KubeJS 2101.7.2-build.379 和 Rhino 2101.2.7-build.81。在新建的 `CannedMonster verification` 测试世界中执行，未操作已有世界。

- 字节码测试实际加载并调用变换后的模拟类，检查继承字段共享、同名字段隔离、原生具体类型保留、普通实例不受绑定影响、附属公共 tick 被跳过，以及解绑。
- AutoJS `status` 确认 client/server 两端可用后，在 server side 通过上述两条命令生成融合体。
- 日晒场景：固定中午、晴天，在无遮挡石台上生成僵尸 → 女巫。回读 `witch.isOnFire()` 为 true，`witch.hasEffect(MobEffects.FIRE_RESISTANCE)` 为 true，血量 26，期间未用脚本点火或添加抗火效果。
- 挤奶场景：生存模式手持空桶，执行 `player.interactOn(rabbit, InteractionHand.MAIN_HAND)`，返回 CONSUME，实际手持物变为 `minecraft:milk_bucket`。这验证了服务端交互入口，尚未自动化验证客户端鼠标到服务端的完整发包路径。
- 跳跃场景：用 `ServerEvents.tick` 观察 100 tick，每 10 tick 请求一次 `rabbit.getNavigation().moveTo(...)`。观测到 18 tick 的正向跳跃速度大于 0.05，最大上升速度 0.21560001587867758；身体 `tickCount` 只增加 100。
- 存档场景：先验证 `rabbit.saveWithoutId(new CompoundTag())` 后创建新 Rabbit 并 `load(saved)` 能恢复牛成员；随后从最终 jar 启动、生成并保存测试实体、完整退出 JVM，再次从同一 jar 启动并进入存档。兔子和女巫均恢复一个成员，重新挤奶得到奶桶，女巫仍燃烧且有抗火效果。跨维度尚未验证。
- 重启验证发现并修复了停止追踪事件过早解绑的问题：EntityLeaveLevelEvent 不总意味着实体被移除，现在真实 setRemoved 后才清理绑定。
- 当前发布结构改为单 jar：外层通过 ModLauncher `ITransformationService` 加载 ASM，内层 `META-INF/cannedmonster/game.jar` 包含 NeoForge metadata、Mixin 配置、游戏类与资源，由启动期 locator 登记；不再包含旧 coremod 入口或嵌套 bootstrap LIBRARY，不包含 AutoJS、KubeJS 或 Rhino。原入口下的 27 项历史测试包括未知子类真实字节码执行、未列名引擎字段、final 保留、任意命名的运动输入/登记标志推导、前后置续接顺序、不调用 super 的成员、独立重复调用与异常后恢复，不能代替新入口运行验证。成品运行使用 `runClient -PverifyPackagedMod`，排除开发类目录，并将完整发布 jar 放入 run/mods。
- 续接重构在新建的 `Fusion continuation verification` 世界重新验证：从 jar 生成两组实体，退出 JVM 再进入后仍恢复成员、能挤奶且日晒下有抗火。最终版本 100 tick 观察中身体增加 100 tick，18 tick 上升速度大于 0.05。
- 运动归属断言：成员 `setDeltaMovement(new Vec3(0.1,0.4,0.2))` 后身体读取相同速度；成员 `travel(new Vec3(1,0,0))` 不改变身体位置。Rhino 的字段/方法重名包装必须用 `Number(vector.y)` 转换后比较，不能用严格等号直接比较包装对象。
- 新增三成员运行验证：创建 Sheep、Pig、Fox，调用 `FusionRuntime.attach(fox, List.of(sheep,pig))`，仅将 Fox 加入世界。回读 Fox 存活并推进 883 tick，两个成员保留，世界查询不包含 Sheep/Pig，两成员 `isAddedToLevel()` 均为 false。没有为该组合新增代码。实际第三方生物模组尚未进行广泛验证。

### 代表性生物兼容性扩测

使用相同成品 jar、NeoForge 21.1.234 / 1.21.1、AutoJS 的 KubeJS server side，在独立 `Fusion compatibility matrix` 世界测试。脚本保留在 `targets/neoforge-1.21.1/src/test/resources/compatibility/`：先运行 `matrix.js`，等待 `matrixElapsed === 200`，再运行 `specials.js` / `boundaries.js`。重跑矩阵使用 generation 隔离旧 tick 观察器；客户端关闭失焦暂停，不能把暂停期间的零 tick 当作通过。

选择 18 种生物：村民、悦灵、蜜蜂、史莱姆、岩浆怪、守卫者、美西螈、青蛙、末影人、苦力怕、羊、潜影贝、恶魂、幻翼、监守者、雪傀儡、海豚、河豚。每种各测原生对照、物种→牛、牛→物种，共 54 个实例；水生组在水笼内，其他组在隔离玻璃笼内，夜间、关闭自然刷怪与地形破坏。该测试不包含第三方生物模组。

- 修复前的有效单观察器轮次中，50 个未自然移除/死亡的实例均推进 200 tick，前置成员均未登记进世界，序列化往返恢复预期成员数量，无 Java 异常。监守者三组均在 104 tick 掘地移除，河豚→牛在 62 tick 死亡。这些不计为完整兼容通过。
- 飞行/跳跃对照：蜜蜂、悦灵作为身体时有上升移动；史莱姆、岩浆怪作为身体时有跳跃。前置运动受当前后置主运动规则限制，不将不飞行算作异常。恶魂/幻翼在小笼内的自然飞行覆盖不足；未测完整战斗、蜂巢/授粉、青蛙吞食或潜影贝攻击。
- 初次扩测曾确认四类失败：羊→牛的物品染色/剪毛未分派；河豚→牛自伤/中毒；雪傀儡→牛的投射物 owner 是未登记成员；史莱姆→牛不分裂且牛→史莱姆子体丢成员。以下为修复后的实际回归结果，而非对初测失败的忽略。
- **已修复：染色/剪毛**。原生、羊→牛、牛→羊三组，红染料与剪刀均 CONSUME，成员变红并正确剪毛。通过完整玩家交互管线分派修复，不检查 Sheep 类型或 ID。
- **已修复：自身伤害与来源身份**。河豚→牛强制满膨胀后 100 tick 保持 10 血、无毒、无自身攻击者，其他两组保持 3 血；18 种/54 实例矩阵重跑时仅监守者三组自然掘地，51 个存活实例均完整推进 200 tick 并保存恢复。另断言 Level 排除查询不返回同身体、DamageSource 的 actual/immediate 均为身体。
- **已修复：投射物 owner**。雪傀儡→牛生成雪球时 owner 是已登记牛身体，世界按其 ID 查询得到同一对象；原生与反向对照不回归。仅验证原生射击入口及 owner，不代表所有自动战斗已验证。
- **已修复：死亡分裂与成员继承**。原生史莱姆及正反融合均从尺寸 4 分裂出 2～4 个尺寸 2 子体，融合子体各保留一个成员；继续击杀子体后尺寸为 1，第二轮产生 8 个牛身体/史莱姆成员孙体，以及 7 个史莱姆身体/牛成员孙体，均唯一登记且成员未入世界。保存两个尺寸 2 派生体、完整退出 JVM 再启动同一最终 jar，2/2 恢复正确身体、成员与尺寸。
- 回归入口：运行 matrix、specials、boundaries 后 `assert-regression.js`；再运行 `derived-regression.js` 并等待 60 tick 后 `assert-derived.js`；保存退出重启后 `verify-derived-persistence.js`。另有 `identity-regression.js` 验证排除查询、伤害来源及普通 discard 不产生后代。第二轮成品回归通过 268 项动态断言（分裂数随机，断言总数会略变），无生产生物 ID 特判。
- 完整重启存档：村民、悦灵、守卫者、青蛙各与牛正反组合，共 8 个标记实体，从保存快照重新入世界、保存并退出 JVM，再从同一 jar 启动并进入世界。8/8 均恢复一个预期类型成员，存活且前置未登记；村民/悦灵/青蛙的 Brain 保持成员隔离。脚本顺序为 `persistence.js`，重启后 `verify-persistence.js`。
- 局部通过：悦灵正反组合都能从玩家接收钻石到共享主手。苦力怕点燃三组均在约 30 tick 爆炸并移除身体。末影人正反组合的公共 `randomTeleport` 返回 true、身体位置更新且成员位置一致；尚未验证自然瞬移触发和客户端/区块追踪，不能认定完整瞬移兼容。

### 单次动作与派生来源收紧的回归

在独立 `Fusion action provenance` 世界从成品 jar 验证，无生产物种分支。`public-interaction.js` 给三成员融合体安装实际 NeoForge EntityInteract 监听器，每次监听增加 1 点玩家经验；空操作、染色、取消、剪毛四次动作得到 4 次公共事件、4 次经验副作用，目标全部为身体，取消阻止成员继续染色，剪毛仍成功。

- 重新运行 18 种/54 实例与 specials、boundaries，`assert-regression.js` 通过 266 项动态断言；两次后代分裂继续保持组成，孙体分别为 6 和 3 个，均尺寸 1、一个成员、唯一身体登记。
- `no-resource-copy.js`：父体牛主手携 12 钻石，死亡分裂为 3 个牛身体/史莱姆成员子体，所有子体主手为空、成员尺寸为 2，验证不复制父体装备；不代表已验证每个模组自身的经济逻辑。
- 新规则产生的两个尺寸 2 子体完整保存退出 JVM，再用最终 jar 重启，`verify-derived-persistence.js` 2/2 通过。最初兔子产奶及女巫日晒自饮抗火场景复测通过。
- 数据流测试接受 this.getType 的局部变量别名，拒绝注册表工厂、另一对象的 getType、混合控制流来源；凭据测试拒绝未记录、不同来源、相等但不同对象及重复消费。此检查是限定来源协议，不是无条件自动识别后代。无法证明时新实体按原生行为入世界，不自动复制融合组成。

这些结果只覆盖所列场景，不代表所有缺口已解决。开发运行时曾确认模板的额外运行类路径没有把 AutoJS 识别为游戏模组；NeoForge 热调试依赖现通过开发 runtimeClasspath 接入。遇到 Latvian Maven TLS 连接重置时，本机使用 `-Dhttps.protocols=TLSv1.2 -Djava.net.preferIPv4Stack=true` 正常解析原仓库，未替换发布物。

以下矩阵在初始化时从实际 target 目录及 `ci.properties` 生成。CI 启用仅表示会参与验证，不等于已验证支持；后续增删版本或改变工具链时同步维护本表。

| Target | Gradle JVM | CI 配置 | 项目验证状态 |
| --- | --- | --- | --- |
| fabric-1.20.1 | JDK 17 | true | Pending verification |
| fabric-1.21.1 | JDK 21 | true | Pending verification |
| fabric-26.1 | JDK 25 | true | Pending verification |
| forge-1.18.2 | JDK 21 | true | Pending verification |
| forge-1.19.2 | JDK 21 | true | Pending verification |
| forge-1.20.1 | JDK 21 | true | Experimental: build/tests + dev/packaged integrated client verified; dedicated server and full scenarios pending |
| neoforge-1.21.1 | JDK 21 | true | Experimental: build/tests + packaged client scenarios verified; dedicated server pending |
| neoforge-26.1 | JDK 25 | true | Pending verification |

## 开发与构建

开发规范见 [AGENTS.md](AGENTS.md)。共享业务与资源位于 `common/`；loader / Minecraft 差异位于 `targets/<loader>-<version>/`。所有 target 直接编译 common 原源码，不引用共享 jar，也不等待复制到 build 目录。

- 单版本：IDEA 打开对应 target 目录，使用该目录的 wrapper 和矩阵声明的 JDK。
- 全版本：IDEA 打开 `idea-workspace/`；当前主版本为 **neoforge-1.21.1**，配置的 Gradle JVM 为 **JDK 21**。该值来自 target 描述文件，仍须核对工作区 wrapper 与所用 JDK 的兼容性。
- 工作区只完整导入主 target。其他版本、文档、脚本及根配置作为仓库浏览内容展示，不承诺非主版本的 API 补全。common 源码只归属主 target，不额外关联根工程、common 或其他完整 target。
- 切换主版本修改 `idea-workspace/gradle.properties` 的 `workspace_main_target` 后重新加载 Gradle。composite build 共用工作区的 Gradle/JVM，不使用被包含 target 的 wrapper；若不兼容，独立打开 target 或调整工作区工具链。
- 普通 common 内容修改无需运行源码同步任务；变更 Gradle 配置或 `platformJava` 后端源码集后需重新加载 Gradle。

在所选 target 目录执行：

```powershell
.\gradlew.bat clean build
.\gradlew.bat verifyHotDebug
.\gradlew.bat runClient
.\gradlew.bat runClient -PverifyPackagedMod # NeoForge 1.21.1 / Forge 1.20.1：从构建 jar 加载；Forge 同时准备 bootstrap jar
# 或 runServer；Minecraft EULA 必须由用户阅读并接受
```

在仓库根可执行 `./gradlew -p common build` 单独检查共享层。该独立构建以 NeoForge 1.21.1 主 target 的类路径编译并运行共享测试；同时显式接入 1.21.1 API 后端与兼容版本族胶水，不依赖排除替换；该检查不能替代三个目标各自的构建和运行验证。根 `-Ptarget=<目录名> build` 调用该 target 的独立 wrapper；`-PallTargets=true build` 自动选择已启用且 `ci.java` 不高于当前 Gradle JVM 的目标，并打印跳过项。最低 JDK 筛选不保证旧 wrapper 支持任意新版 JDK，必要时分别构建。根 `build` 默认只验证 common。

## AutoJS 热调试与热执行

运行时调试必须使用 AutoJS，不得仅凭源码推断、临时日志或构建成功宣称游戏行为正确。

每个 target 的 `debug_*` 属性声明来自 Sighs Maven 的 AutoJS、Rhino 及可用的 KubeJS。具体版本和模式以该 target 配置为准；没有 `debug_kubejs` 时仅用 Rhino，不假设存在 KubeJS 事件或 `kubejs_log`。调试依赖仅用于开发游戏运行，不嵌入发布 jar，不成为玩家端必需依赖。

1. 使用相应 JDK 执行 `verifyHotDebug`，再启动 target 的游戏实例。
2. 默认 `GET http://127.0.0.1:25585/health` 探活，通过 MCP 客户端连接 `http://127.0.0.1:25585/mcp`，先调用 `status` 确认 side 和引擎模式。
3. 用 `eval_js` 执行短脚本，例如 server side 的 `AutoJS.snapshot()`；检查 `isError`、`ok`、`diagnostics`，触发行为后回读状态并形成断言。界面和输入用 client，权威世界修改用 server。
4. 修改脚本用 `reload_scripts`；KubeJS 模式结合 `kubejs_log` 检查错误，Rhino 模式重建作用域后重新注入验证脚本。配方、标签等按需另做 `/reload`。
5. Java、Mixin 和启动期注册内容不能靠脚本热重载替换，需构建重启后再用 AutoJS 验证。

配置位于游戏目录 `config/autojs.json`；多实例用 `AUTOJS_PORT` 分配不同端口。端点默认可执行任意 Java，只用于本机开发，不得暴露公网或玩家生产环境。共享机器配置 token，请求带 `Authorization: Bearer <token>`，不提交凭据。完整操作手册可从 AutoJS 发布 jar 提取 `SKILL.md`。仓库或端点不可用时明确记录阻塞，不用本地替代 jar 冒充远端验证。

## 发布与维护

- curseforge: project ID not configured in root gradle.properties; environment overrides and credentials remain unverified.
- modrinth: project ID not configured in root gradle.properties; environment overrides and credentials remain unverified.

发布前验证承诺支持的每个 target：构建、检查 jar 的 metadata/共享类/资源、使用 AutoJS 做最小 client 和 dedicated server 行为验证，并记录实际范围。初始化没有运行这些验证，不得把上表的待验证状态当作兼容性承诺。

- [发布指南](docs/PUBLISHING.md)
- [维护流程](docs/MAINTENANCE_WORKFLOW.md)
- [自动发现与新增 target](docs/CI_TARGET_DISCOVERY.md)
- [版本迁移参考](docs/version-differences/README.md)

工程来源：[开发框架](https://github.com/Tower-of-Sighs/SighsTemple)。本 README 与 AGENTS.md 已转为项目文档，后续由项目维护者更新，不再运行初始化脚本覆盖。
