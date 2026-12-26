# 自定义龙种、装备与龙息

适用版本为 Ice and Fire CE EOTP 2.2.3-eotp.11。所有示例都放在 JAR 外部。客户端和服务端的 Fork 版本、龙种定义、模组粒子需要一致。更换后完整重启，/reload 只能重载已注册 ID 的资源和配方。

## 配置入口

| 文件 | 放置目录 | 效果 |
|---|---|---|
| [rime.json](../examples/dragon_types/rime.json) | config/iceandfire/dragon_types | 新增冰系霜龙，青蓝吐息和雪花 |
| [tempest.js](../examples/startup_scripts/tempest.js) | kubejs/startup_scripts | 新增雷系风暴龙，紫色电弧和同色粉尘 |
| [fire.json](../examples/dragon_types/fire.json) | config/iceandfire/dragon_types | 原火龙改为蓝焰，叠加灵魂火焰 |
| [ice_breath.js](../examples/startup_scripts/ice_breath.js) | kubejs/startup_scripts | 原冰龙改为薄荷色，叠加末地烛粒子 |

以上四个文件各用一个 ID，可以只取需要的文件。每个 ID 在 JSON、启动脚本中只定义一次。文件名匹配龙种 ID。注册 ID 使用小写字母开头，后续可有小写字母、数字、下划线，最长 48 字符。每种可有 1 至 64 个外观，外观 ID 在全部龙种间唯一。

### 新增龙种

```json
{
  "id": "rime",
  "base": "ice",
  "name": "Rime",
  "zh_name": "霜",
  "tint": "#93E9FF",
  "breath": { "color": "#61E8FF", "particle": "minecraft:snowflake" },
  "variants": [{ "id": "rime_pale", "skin": "white", "formatting": "aqua" }]
}
```

KubeJS 新增龙种时在 create 后链式调用 breathColor 和 breathParticle。

```js
IceAndFireEvents.dragonTypes(event => {
  event.create('tempest').base('lightning')
    .name('Tempest').zhName('风暴')
    .breathColor('#CB94FF').breathParticle('minecraft:dust')
    .variant('storm_cloud', 'electric', 'aqua')
})
```

### 龙种专属百合与繁育汤

从 `2.2.3-eotp.8` 起，新龙种可以在 KubeJS 构造链上调用 `.breedingLily(true)`。JSON 定义使用同级字段 `"breeding_lily": true`。两种方式任选其一。默认关闭，未启用的龙种仍使用基础龙种的繁育汤。

```js
IceAndFireEvents.dragonTypes(event => {
  event.create('opal').base('ice').name('Opal').zhName('蛋白石')
    .breedingLily(true).variant('opal_blue', 'blue', 'aqua')
})
```

这会注册 `iceandfire:opal_lily` 方块和物品、`iceandfire:opal_stew` 物品。百合沿用基础龙种可种植的地面，加入小型花标签并掉落自身。花不自动生成，获取途径和汤的合成都交给整合包。`frost` 这一前缀由原冰龙保留。

驯龙诱引和繁育按实际龙种识别汤。交配沿用原生条件，四阶及以上同种异性配对，后代取本龙种配置的蛋色。安装 Just Enough Breeding 时会显示专属汤和所有对应龙蛋。无需向通用诱引标签添加新汤。

可在 `kubejs/data/iceandfire/recipe/opal_stew.json` 定义无序合成，辅料按需替换。移除龙种时请同步移除关联配方。

```json
{
  "type": "minecraft:crafting_shapeless",
  "category": "misc",
  "ingredients": [
    {"item": "minecraft:bowl"},
    {"item": "iceandfire:opal_lily"},
    {"item": "minecraft:prismarine_crystals"}
  ],
  "result": {"id": "iceandfire:opal_stew"}
}
```

未提供独立资源的自定义龙种会复用基础龙种的模型。自定义美术可覆盖 `assets/iceandfire` 下的 `blockstates/opal_lily.json`、`models/block/opal_lily.json`、`models/item/opal_lily.json`、`models/item/opal_stew.json`、`textures/block/opal_lily.png` 和 `textures/item/opal_stew.png`。翻译键为 `block.iceandfire.opal_lily` 和 `item.iceandfire.opal_stew`。

### 修改原有龙种

原有 fire、ice、lightning 保留原种、装备及外观。用同名 JSON 文件只写 breath 对象，或在启动脚本中调用 event.breath。

```js
IceAndFireEvents.dragonTypes(event => {
  event.breath('ice').color('#A5FFE6').particle('minecraft:end_rod')
})
```

### 颜色与粒子

- color 取六位 RGB，支持前导井号。只指定颜色会保留原生运动和形状。火、冰的粒子使用原图的亮度与透明度，雷龙保留电弧。蓄力弹和拖尾按同一龙种取色。
- particle 在原有吐息与弹体上叠加少量粒子，支持已注册的简单粒子和 minecraft:dust。dust 有颜色时用指定 RGB，其他简单粒子使用自身颜色。未知粒子及需要额外参数的复杂粒子将跳过。附加粒子每客户端每游戏刻最多 32 个，受本地粒子设置影响。
- 两项都省略时保持原生效果。tint 仍用于刷怪蛋及相关联动。改色不会改变伤害、命中、地形破坏或锻炉识别。
- 外观与龙息分开。替换单个外观时在资源包的 assets/iceandfire/textures/entity/rimedragon/ 下放 rime_pale_1.png 等对应文件。

## 每龙种的装备

| 分类 | 数量 | 制作与行为 |
|---|---:|---|
| 龙钢剑、镐、斧、锹、锄 | 5 | 本种龙钢锭与凋灵骨，继承基型命中能力 |
| 玩家龙钢头盔、胸甲、护腿、战靴 | 4 | 本种龙钢锭，继承基型模型与护甲配置 |
| 龙铠头、颈、身、尾 | 4 | 本种龙钢块，沿用原版龙装备栏 |
| 龙血强化龙骨剑 | 1 | 龙骨剑与本种瓶装龙血无序合成，用龙骨修理 |

每种只生成一套这 14 件，玩家龙鳞甲仍逐外观生成。龙钢工具和玩家甲用本种钢锭修理。雷系同种四件套保留原生免雷击效果，跨龙种混穿无法触发。默认模型和贴图取自基型。新装备的物品 PNG 和两套穿戴贴图均可在资源包独立替换。

## 普通龙钢锻炉

顶层、底层的四角为龙骨块，其余为本种炉砖。中层中央为核心，四个水平面中央选一个安装同种龙息口，中层其他位置均为本种炉砖。总计 8 个龙骨块、17 块炉砖、1 个龙息口和 1 个核心。工作和未工作核心是同一台炉的两种状态。需同种龙供能，不同龙种即便共用一个基型也不能混用。未装口、装错种或开多个口均不成型。

每种会生成炉砖、龙息口和核心的制作配方，另有两条普通龙炉配方。同种鳞片加玻璃瓶获得瓶装血，进度 750。铁锭加本种瓶装血获得龙钢锭，进度 1000。普通炉按实际喷吐推进，进度点不等于固定秒数。配方仍为 iceandfire:dragonforge，允许数据包与 KubeJS 替换。装有 JEI 时按龙种显示，装有 Ponder 时可在未点亮的核心上查看同种锻炉的搭建方式。
