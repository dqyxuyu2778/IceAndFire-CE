IceAndFireEvents.dragonTypes(event => {
  event.create('tempest')
    .base('lightning')
    .name('Tempest').zhName('风暴')
    .tint('#A3D9FF').piscivore(false)
    .breathColor('#CB94FF')
    .breathParticle('minecraft:dust')
    .variant('storm_cloud', 'electric', 'aqua')
})
