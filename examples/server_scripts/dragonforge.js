// 可选示例。只有要把火龙钢改为 2000 点时，才将本文件放进 kubejs/server_scripts。
// 不放脚本时，ME 龙钢锻炉就已经能使用全部普通龙钢锻炉配方。
// 普通炉需要 2000 点进度。ME 炉需要 2000 mB 火龙息和 2000 个有效加工刻。
ServerEvents.recipes(event => {
  event.remove({ id: 'iceandfire:dragonforge/dragonsteel_fire_ingot' })
  event.custom({
    type: 'iceandfire:dragonforge',
    dragonType: 'fire',
    cookTime: 2000,
    input: { item: 'minecraft:iron_ingot' },
    blood: { item: 'iceandfire:fire_dragon_blood' },
    result: { id: 'iceandfire:dragonsteel_fire_ingot' }
  }).id('iceandfire:dragonforge/dragonsteel_fire_ingot')
})
