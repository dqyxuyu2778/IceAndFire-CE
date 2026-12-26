# 冰火传说 CE · 龙系联动

适用于公开分支 eotp-dragons-1.21.1 的 2.2.3-eotp.11，Minecraft 1.21.1、NeoForge 21.1.265、Java 21。客户端与服务端使用同一个合并 JAR 和一致的龙种定义。原本的 Jupiter 和 Uranus 依赖保留。

只安装一个冰火传说版本。旧独立 DragonLink 和其他同 ID 的冰火传说版本均不能与此包并装。原型版使用的旧注册名没有做存档映射。请在新档验证，旧样板需要重新编码。该分支已将 DragonLink 合入冰火传说。

## 联动如何启用

| 运行环境 | 可用内容 |
| --- | --- |
| 仅安装 Fork 及基础依赖 | 火、冰、雷和自定义龙种，普通锻炉，瓶装与流体龙血，龙钢工业件 |
| 加 AE2 | ME 龙钢锻炉、通讯接口、网络龙息和 5 档存储元件 |
| 同时有 AE2 和 LDLib2 | 额外提供 ME 龙巢及号角槽 |
| 加 JEI | 每种龙共用一个锻炉页，装有 AE2 时显示同种 ME 核心与龙息提示 |
| AE2、JEI 与 AE2 JEI Integration | 从锻炉页面向处理样板写入对应龙息，水晶科技在场时也支持共振终端 |
| 星辉魔法 | 龙素流明 |
| 神秘时代 | 神话和龙要素，读取默认与新增龙种的要素数据 |
| 机械动力、现代工业化、奇点迭代、核电工艺 | 各自的工业配方由加载条件单独启用 |

Core 的魔源通道与 MMCR Extra 的龙息仓仍由各自工程维护。本次文件仅交付冰火传说 Fork。原有的实际龙息接触接口仍可使用。

## 注册名

下表以火龙为例。定义新种后，用裸龙种名替换 fire，例如 rime。三种内置龙和自定义种类共用生成逻辑。

| 对象 | 注册名 |
| --- | --- |
| 瓶装龙血物品 | `iceandfire:fire_dragon_blood` |
| 龙血流体、流体类型、液体方块 | `iceandfire:fire_dragon_blood` |
| 流动龙血 | `iceandfire:fire_dragon_blood_flowing` |
| 龙血桶 | `iceandfire:fire_dragon_blood_bucket` |
| 龙钢锭与七种工业件 | `iceandfire:dragonsteel_fire_ingot`，末段可换为 plate、dust、gear、rod、bolt、ring、nugget |
| ME 锻炉核心 | `iceandfire:me_dragonforge_fire_core` |
| ME 通讯接口 | `iceandfire:me_forge_interface` |
| ME 龙巢 | `iceandfire:me_dragon_nest` |
| AE 键类型 | `iceandfire:dragon_breath` |
| 火龙息资源 | `iceandfire:fire_dragon_breath` |
| 龙息元件 | `iceandfire:dragon_breath_cell_1k`，另有 4k、16k、64k、256k |
| 普通与 ME 锻炉的配方类型 | `iceandfire:dragonforge` |
| 火龙锻炉 JEI 分类 | `iceandfire:dragonforge_fire` |
| 龙素流明 | `iceandfire:dragon_lumen`，暗红、橙金循环渐变。原生流明传输时附带鳞片火星，未配置装备或药水绑定。 |
| 神话、龙要素 | `iceandfire:mythus`、`iceandfire:draco` |

龙血瓶与液体分属不同注册表。液体方块没有另注册方块物品。流动液采用后缀，允许自定义种名以 flowing_ 开头。龙息按照 AE 资源类型存储，以 mB 显示，不能装桶。

公共标签使用 c 和 minecraft 的约定。外部模组的配方类型、数据映射路径、图集入口和查询用语言键保留原协议。注册名的归属不受这些路径影响。

## ME 龙巢与龙钢锻炉

把装有活龙的龙吟号角放进龙巢界面的槽位。龙的阶段为 1 到 5 时，每个有效工作刻最多产 1 到 5 mB 对应的龙息，每 mB 消耗 16 AE。电量或空间只够部分产量时按实际写入量结算。号角可以从界面取回。

ME 锻炉为 3×3×3。八角放龙骨块，中心放同种 ME 核心，中层四个侧面正中选两处，分别放同种龙息口和通讯接口，其余 16 格放同种炉砖。接口承担样板供应、阻挡和成品回传。

沿用普通炉的两种默认配方。铁锭加瓶装龙血得到同种龙钢锭，默认 1000 点。鳞片加玻璃瓶得到瓶装血，默认 750 点。普通炉通过龙喷吐推进，ME 炉每点对应 1 mB 同种网络龙息与 1 tick 有效加工时间。停电或结构暂时失效时保留已接收订单的进度。

JEI 仍显示两格物品输入和一格产物。悬停龙头查看龙种，悬停喷流查看龙息用量，悬停箭头查看时间。在支持的样板终端使用 JEI 转移时，会额外填入所需的第三项龙息。确认编码后，把处理样板放进通讯接口。炉型、用量或产物不匹配的样板不会正常发料。

## 自定义龙种与配方

[龙种、装备和外观文档](dragon-equipment-zh.md)包含 JSON 和 KubeJS 的注册方式。龙种在启动时冻结。一个低优先级的 iceandfire:dragon_defaults 资源包同时提供原始与联动条目，数据包和 KubeJS 可覆盖默认配方。

[调整火龙钢进度示例](../examples/server_scripts/dragonforge.js)可把火龙钢改为 2000 点。放入 kubejs/server_scripts 后，普通锻炉和 ME 锻炉都会读取同一条配方。重新编码受影响的样板即可。示例仅随源码和离线包交付，默认不启用。

## 构建与验证

使用 JDK 21 并配置 README 中的本地依赖目录。运行 `gradlew build` 构建，`gradlew check` 执行离线检查。第三方模组仅作为编译或测试依赖，游戏 JAR 不嵌入这些模组。实际世界成型、实体、机器界面、多人同步和渲染仍需游戏内验证。
