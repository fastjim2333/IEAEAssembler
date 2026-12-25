# IE 装配站 AE 自动化 V1 设计

## 范围

V1 针对 Minecraft 1.12.2 Forge、Immersive Engineering 0.12-98 和 Applied Energistics 2 rv6-stable-7。目标是让 AE2 自动合成系统把 IE 工程师装配站当成一种专用合成提供器。

V1 保留外部输出回网约束。接口只负责把材料送进装配站、等待机器状态和报告任务结果。装配站输出由玩家连接的 ME 接口或物品管道抽取。

## 1.12.2 的实际适配点

AE2 rv6 的接口是

- `ICraftingPatternItem#getPatternForItem`
- `ICraftingPatternDetails`
- `ICraftingProvider#provideCrafting`
- `ICraftingMedium#pushPattern`

IE 0.12-98 的装配站配方来自 `BlueprintCraftingRecipe.recipeList`。该版本的配方对象没有原生资源位置字段，因此不能假定现代 `recipeId` 存在。V1 为每个配方生成稳定键，键由来源模组、蓝图分类、输出堆栈和输入查询快照组成。发现同键不同快照时拒绝覆盖并报告冲突。

## 物品与方块

V1 计划注册三个物品/方块

1. `ie_blueprint_terminal`，独立的批量编码与蓝图库管理终端
2. `ie_encoded_pattern`，实现 AE2 rv6 `ICraftingPatternItem`
3. `ie_assembler_interface`，带 AE2 网格节点和任务状态机的接口方块

第一阶段代码已注册 `ie_encoded_pattern` 的最小骨架。终端和接口会在真实 API 验证完成后接入，避免先写一套无法启动的 GUI 和网络包。

## 编码样板 NBT

```text
IEAEPattern: {
  schemaVersion: 1,
  patternType: "IE_ASSEMBLER",
  recipeKey: "...",
  blueprintKey: "...",
  displayName: "...",
  inputs: [ ItemStack NBT ... ],
  outputs: [ ItemStack NBT ... ],
  containerReturns: [ ItemStack NBT ... ],
  byproducts: [ ItemStack NBT ... ],
  catalysts: [ ItemStack NBT ... ],
  sourceMod: "immersiveengineering",
  recipeHash: "...",
  processTicks: 0,
  energyPerTick: 0
}
```

AE2 输入和主输出使用快照中的真实 `ItemStack`，包括 NBT。蓝图和模具不放进 AE2 输入账目。返还容器单独记录，V1 默认把必须回收的返还物作为模式输出，避免 AE2 账目丢失。

## 配方扫描

扫描器在服务端启动和配方刷新时遍历 `BlueprintCraftingRecipe.recipeList`。每个条目经过以下步骤

1. 提取蓝图分类和对应蓝图物品
2. 使用 `AssemblerHandler.createQuery` 解析 `IngredientStack`
3. 读取输入、主输出、加工时间和能量信息
4. 计算稳定 `recipeKey` 与 `recipeHash`
5. 记录不支持的输入类型和冲突

扫描器不维护零件名称白名单，也不枚举蓝图名称。对于无法转成确定 `ItemStack` 的输入，配方保持不可编码状态，并在终端显示原因。

## AE2 provider 与任务状态机

接口方块在网格上暴露所有已经编码的模式。`provideCrafting` 为每个样板建立一个 `ICraftingMedium` 选项。`pushPattern` 进入单任务锁，执行以下状态

```text
IDLE
VALIDATE_PATTERN
RESOLVE_BLUEPRINT
CHECK_MACHINE
SWITCH_BLUEPRINT
SELECT_RECIPE
PUSH_INPUT
WAIT_START
WAIT_FINISH
RELEASE_LOCK
```

失败状态统一进入 `ROLLBACK`。回滚顺序是停止本地提交、返还尚未消耗的输入、恢复旧蓝图、释放任务锁。输出仓由外部设备抽取，接口只检查机器是否仍在运行、是否完成和是否出现输出阻塞。

忙碌接口在 `isBusy` 或 `pushPattern` 阶段拒绝新任务，让 AE2 选择其他接口。每个接口只允许一个任务，多台接口自然并行。

## IE 适配层

`AssemblerAccess` 只向状态机提供以下能力

```text
findMaster()
isStructureValid()
getEnergyState()
getBlueprintSlots()
switchBlueprint()
selectRecipe(recipeKey)
insertInputs()
isIdle()
isRunning()
hasOutputSpace()
getOutputSnapshot()
rollbackBlueprint()
```

公开 API 可直接确认配方注册表和 `TileEntityAssembler` 类型。蓝图槽、输入仓和当前模式字段会通过版本适配器访问。反射失败必须返回明确错误，不能把任务留在等待状态。

## 蓝图库

V1 先实现世界 `WorldSavedData` 形式的网格所有者索引。条目保存只读蓝图副本、蓝图键、可用配方键、来源所有者和最后发现时间。接口按自己的 AE2 网格和所有者读取条目。蓝图库缺失时任务立即失败。

## 存档与恢复

接口 TileEntity 保存样板槽、输入缓冲、任务状态、目标配方键、旧蓝图快照和绑定坐标。加载世界后，如果装配站仍在运行则恢复等待。如果任务状态无法证明材料已经被机器消耗，优先把输入退回接口缓冲并等待玩家处理。

## V1 验收顺序

1. Forge 开发客户端能启动并加载 AE2、IE 与本模组
2. 能扫描 IE `BlueprintCraftingRecipe.recipeList` 并显示稳定键
3. 能生成一个带 NBT 快照的编码样板
4. AE2 能识别样板并显示主输出
5. 单接口单任务能向装配站提交材料
6. 机器完成后外部 ME 接口抽出主输出，AE2 合成完成
7. 缺蓝图、结构拆除、输出阻塞和重启恢复都能释放锁并保存材料
8. 两台装配站可以并行处理不同样板

## 主要风险与处理

- IE 0.12-98 没有现代 recipe id。使用稳定派生键并检测冲突。
- 装配站可能需要先放蓝图再选择具体配方。该操作必须由适配器验证，不能假设只靠蓝图就能确定。
- AE2 rv6 的模式输入是 `IAEItemStack[]`。所有 NBT 敏感物品都必须来自快照，不能只保留物品注册名。
- 外部设备抽错输出仓会导致 AE2 等待。接口提示状态并保留锁，不能伪造完成。
