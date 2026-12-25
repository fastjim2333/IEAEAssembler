# IE 蓝图自动化 AE2 附属模组

为 Minecraft 1.12.2、Immersive Engineering 蓝图装配机和 Applied Energistics 2 rv6 提供自动合成集成。

## 运行要求

- Minecraft `1.12.2`
- Forge `14.23.5.2860`
- Immersive Engineering `0.12-98`
- Applied Energistics 2 `rv6-stable-7` 或兼容的 AE2UEL
- Java 8

## 下载与安装

从 [GitHub Releases](https://github.com/fastjim2333/IEAEAssembler/releases) 下载最新 JAR，并放入游戏实例的 `mods` 文件夹。多人游戏需要在服务器和客户端安装。

将装配机接口紧贴 IE 自动工作台的物品输入端，连接已供电且有可用频道的 AE2 网络。把编码样板放进接口，通过自动工作台原生输出端和外部物流取走成品。

## 功能

- 动态扫描 IE 蓝图配方，不硬编码蓝图或零件。
- 通过便携蓝图终端浏览共享配方目录、查看输入和输出，并用空白样板编码。
- 装配机接口提供九个 AE2 样板槽，右键可管理样板。配置操作需要 AE2 BUILD 权限。
- 使用带精确 NBT 输入的 AE2 处理样板。材料可分散在 AE2 提供的输入网格中，重复材料会合并检查。每种材料必须对应相同的整批次数，不能包含多余物品。
- 输入会先对 IE 自动工作台的 18 个内部输入槽进行整体容量预检查，再原子写入。容量预检查也会为整批成品和容器返回物预留空间。
- 通过运行时蓝图桥接配方执行 IE 蓝图加工，不注册普通工作台配方。
- IE 0.12-98 按自身 16 tick 更新节奏启动加工。任务、配方选择和操作数会持久化。只有 IE 确认消耗原料且副产物可取出后，任务才会完成。
- 区块卸载时暂停桥接执行。恢复任务前会验证拥有任务的接口。能源预检查使用 IE 配置的装配机耗能。接口被拆除时会掉落其中的样板。

## 构建

使用 Java 8 执行：

```text
gradlew.bat --no-daemon clean build
```

开发运行通过 `config/immersiveengineering_at.cfg` 应用 IE 0.12-98 提供的访问转换规则。构建产物依赖游戏运行环境中的 IE 访问转换规则。AE2 和 IE 的本地编译依赖放在 `libs/`，不会打包进模组，也不会提交到 Git。

## 当前限制与验证

- 构建和重映射通过，构建检查包含 10 项不依赖游戏的批次数量测试。端到端合成、终端和接口 GUI 交互、多人游戏及专用服务器仍需进一步验证。
- 蓝图目录为服务器共享目录。玩家使用自己的空白样板。当前没有搜索或分类筛选。
- 每台机器一次只接受一个活动批次，并按 IE 原生节奏加工。多台机器可以独立运行。AE2 仍可能逐次发送单次操作请求，三种模式并行执行尚未完成。
- 流体输入通过装有流体的物品容器处理，并精确排出剩余容器，包括部分装满的容器。不支持精确排液的容器和带流体输出的配方不会进入目录。
- 禁用自动替代，以确保声明的容器返回物与实际供料相符。工具和催化剂只有在物品的容器行为能表达返还关系时才受支持。
- 超过九种输入类型或超出原生库存限制的配方会被排除。若 IE 按物品和元数据合并时会混淆不同 NBT 输出变体，该配方也会被排除。
- 预检查失败时不会从 AE2 取走材料。任务接受后若超时，桥接会停止后续操作，未消耗材料留在装配机中等待恢复。自动退回 ME 存储尚未实现。
- 完成计数器记录 IE 已确认的加工操作，不会独立审计下游物流取走后的物品数量。

## 1.12.2 API 适配说明

AE2 rv6 使用 `ICraftingPatternDetails` 和 `ICraftingProvider.provideCrafting`。样板提供者通过 `ICraftingMedium.pushPattern` 接收请求，不使用高版本 AE2 的接口。

IE 0.12-98 通过 `BlueprintCraftingRecipe.recipeList` 暴露蓝图配方，并通过 `AssemblerHandler` 转换装配机输入。版本相关的库存访问和运行时桥接选择集中在 assembler 包中。

---

# IE Blueprint Automation for AE2

An AE2 crafting integration for Immersive Engineering blueprint assemblers in Minecraft 1.12.2.

## Requirements

- Minecraft `1.12.2`
- Forge `14.23.5.2860`
- Immersive Engineering `0.12-98`
- Applied Energistics 2 `rv6-stable-7` or a compatible AE2UEL build
- Java 8

## Download and installation

Download the latest JAR from [GitHub Releases](https://github.com/fastjim2333/IEAEAssembler/releases) and place it in the instance's `mods` folder. Multiplayer servers require the mod on both the server and clients.

Place the assembler interface directly against the IE AutoWorkbench item input port and connect it to a powered AE2 network with an available channel. Put encoded patterns in the interface. Use external logistics at the AutoWorkbench's native output port to extract finished products.

## Features

- Dynamically scans IE blueprint recipes without hardcoding blueprints or components.
- A portable blueprint terminal browses the shared recipe catalog, shows inputs and outputs, and encodes blank patterns.
- The assembler interface provides nine AE2 pattern slots, managed by right-clicking. Configuration requires AE2 BUILD permission.
- Uses AE2 processing patterns with exact NBT-bearing inputs. Materials may be distributed across AE2's supplied crafting grid. Duplicate materials are combined during validation. Every material must represent the same whole number of recipe operations, with no extra items.
- Preflights the complete write against the AutoWorkbench's 18 internal input slots before atomically staging inputs. The capacity check also reserves room for the complete batch's products and container returns.
- Executes IE blueprint crafting through a runtime bridge recipe and registers no crafting-table recipes.
- IE 0.12-98 starts crafting on its native 16-tick update cadence. Tasks, recipe selection, and operation limits persist. A task completes only after IE confirms ingredient consumption and secondary outputs are extractable.
- Bridge execution pauses while chunks are unloaded. Recovery verifies the task-owning interface. Energy preflight uses IE's configured assembler consumption. Breaking the interface drops its stored patterns.

## Build

Run with Java 8:

```text
gradlew.bat --no-daemon clean build
```

Development runs apply the access transformation rules supplied by IE 0.12-98 through `config/immersiveengineering_at.cfg`. The built mod relies on IE's access transformer in the game runtime. Local compile-only AE2 and IE jars belong in `libs/`. They are not packaged or committed to Git.

## Current limits and verification

- Build and reobfuscation pass. The build check includes ten dependency-free batch quantity checks. End-to-end crafting, terminal and interface GUI interactions, multiplayer, and dedicated-server behavior need further verification.
- The blueprint catalog is server-wide. Players consume their own blank patterns. Search and category filters are not available yet.
- Each machine accepts one active batch at a time and processes it at IE's native cadence. Multiple machines can operate independently. AE2 may still send single-operation pushes. Concurrent execution across the three modes is unfinished.
- Fluid inputs use filled item containers and are drained exactly, returning the remaining container, including partially filled containers. Containers that cannot be drained exactly and recipes with fluid outputs are excluded from the catalog.
- Automatic substitution is disabled so declared container returns match supplied items. Tools and catalysts are supported only when their item container behavior expresses the return.
- Recipes with more than nine input types or that exceed native inventory limits are excluded. Recipes are also excluded when IE's item-and-metadata-only output merging would combine distinct NBT output variants.
- A failed preflight leaves AE2 materials untouched. After an accepted push, a timeout stops further bridge operations and leaves unconsumed materials in the assembler for recovery. Automatic return to ME storage is not implemented.
- The completion counter confirms IE's committed craft. It does not independently audit quantities after downstream extraction.

## 1.12.2 API notes

AE2 rv6 uses `ICraftingPatternDetails` and `ICraftingProvider.provideCrafting`. The pattern provider accepts requests through `ICraftingMedium.pushPattern`, rather than newer AE2 APIs.

IE 0.12-98 exposes blueprint recipes through `BlueprintCraftingRecipe.recipeList` and assembler input conversion through `AssemblerHandler`. Version-specific inventory access and runtime bridge selection are isolated in the assembler package.
