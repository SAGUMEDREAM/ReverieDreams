'use strict'

// Optional disposable Paper probe. Only ever connects to the loopback port
// allocated by run_smoke.py. No account, authentication or resource pack download.
const fs = require('node:fs')
const path = require('node:path')
const [library, stage] = process.argv.slice(2)
if (!['initial', 'restart'].includes(stage)) throw new Error('Invalid player test stage')
const env = JSON.parse(fs.readFileSync('test-environment.json', 'utf8'))
if (env.bind !== '127.0.0.1' || !Number.isInteger(env.port) || env.port < 1024 ||
    !fs.existsSync('probe-player.enabled')) throw new Error('Missing isolated player fixture')
const protocol = require(path.join(path.resolve(library), 'node_modules', 'minecraft-protocol'))
const client = protocol.createClient({
  host: env.bind, port: env.port, username: 'RDLocalProbe', auth: 'offline', version: '26.1',
  hideErrors: true, keepAlive: true, closeTimeout: 45000
})
let visitor
let visitorReady = false
// A second, unprivileged loopback player tests ownership, friendly fire and per-viewer effects.
if (['broom', 'photo', 'graze', 'apple', 'combat'].includes(env.player_suite) && stage === 'initial' && fs.existsSync(`probe-${env.player_suite}.enabled`)) {
  setTimeout(() => {
    if (stopped) return
    visitor = protocol.createClient({
      host: env.bind, port: env.port, username: 'RDGuest', auth: 'offline', version: '26.1',
      hideErrors: true, keepAlive: true, closeTimeout: 45000
    })
    measureCombat(visitor, 'guest')
    measureVideo(visitor, 'guest')
    visitor.on('position', packet => {
      visitor.write('teleport_confirm', {teleportId: packet.teleportId})
      if (!visitorReady) visitor.write('player_loaded', {})
      visitorReady = true
    })
    visitor.on('error', err => stop(false, 'guest ' + err.message))
    visitor.on('end', () => stop(false, 'guest disconnected'))
  }, 5200)
}
const metrics = {windows: 0, positions: 0, metadata: 0, inventory: 0, actions: 0, dimensions: 0, dialogs: 0, choices: 0}
function measureCombat (actor, viewer) {
  if (env.player_suite !== 'graze' || stage !== 'initial') return
  const counts = {grazes: 0, bombs: 0, particles: 0}
  metrics[viewer] = counts
  for (const packet of ['sound_effect', 'entity_sound_effect', 'named_sound_effect']) {
    actor.on(packet, data => {
      const sound = JSON.stringify(data, (_, v) => typeof v === 'bigint' ? String(v) : v)
      if (sound.includes('reverie_dreams:graze')) counts.grazes++
      if (sound.includes('reverie_dreams:spell_card')) counts.bombs++
    })
  }
  actor.on('world_particles', () => { counts.particles++ })
}
const videoIds = new Map()
function measureVideo (actor, viewer) {
  if (env.player_suite !== 'apple') return
  const video = {frames: 0, malformed: 0, starts: 0, stops: 0}
  metrics[viewer] = video
  const json = value => JSON.stringify(value, (_, v) => typeof v === 'bigint' ? String(v) : v)
  actor.on('show_dialog', packet => {
    const body = json(packet)
    if (!body.includes('reverie_dreams:stop/dialog_video')) return
    const uid = body.match(/[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}/i)
    if (uid) videoIds.set(viewer, uid[0])
    video.frames++
    if (!uid || !body.includes('dialog.text.back') || !body.includes('512') || !body.includes('200') ||
        (body.match(/§[087f]■■/g) || []).length !== 1024) video.malformed++
  })
  actor.on('sound_effect', packet => {
    if (json(packet).includes('reverie_dreams:records/badapple')) video.starts++
  })
  actor.on('stop_sound', packet => {
    if (json(packet).includes('reverie_dreams:records/badapple')) video.stops++
  })
}
measureCombat(client, 'host')
measureVideo(client, 'host')
if (env.player_suite === 'rewards') {
  const songs = metrics.jukebox = {starts: [], stops: 0}
  client.on('world_event', event => {
    const {x, y, z} = event.location
    if (x !== 9 || y !== 142 || z !== 7) return
    if (event.effectId === 1010) songs.starts.push(event.data)
    if (event.effectId === 1011) songs.stops++
  })
}
if (env.player_suite === 'pattern') {
  const spells = metrics.spells = {starts: 0, ends: 0, progress: 0, sounds: 0, active: 0}
  const bars = new Set()
  client.on('boss_bar', packet => {
    const key = packet.entityUUID || packet.uuid
    if (packet.action === 0 && JSON.stringify(packet, (_, v) => typeof v === 'bigint' ? String(v) : v).includes('danmaku_pattern.')) {
      bars.add(key)
      spells.starts++
    } else if (bars.has(key)) {
      if (packet.action === 1) {
        spells.ends++
        bars.delete(key)
      } else if (packet.action === 2) spells.progress++
    }
    spells.active = bars.size
  })
  client.on('sound_effect', packet => {
    if (JSON.stringify(packet, (_, v) => typeof v === 'bigint' ? String(v) : v).includes('reverie_dreams:spell_card')) spells.sounds++
  })
}
let capePosition
let capeMotion
if (['combat', 'cape'].includes(env.player_suite) && stage === 'initial') {
  metrics.hud = 0
  metrics.velocity = 0
  let localEntity
  client.on('login', packet => { localEntity = packet.entityId })
  client.on('boss_bar', packet => {
    const data = JSON.stringify(packet, (_, v) => typeof v === 'bigint' ? String(v) : v)
    if (data.includes('灵力') && data.includes('擦弹')) metrics.hud++
  })
  client.on('entity_velocity', packet => {
    if (packet.entityId !== localEntity) return
    metrics.velocity++
    if (env.player_suite !== 'cape' || !capePosition || !['fly', 'descend'].includes(capeMotion)) return
    // This client has no physics loop. Apply each actual ribbon impulse exactly once and report movement.
    const {x, y, z} = packet.velocity
    if (![x, y, z].every(Number.isFinite) || Math.abs(y) < .04 || Math.abs(y) > .16) return
    capePosition.x += x
    capePosition.y += y
    capePosition.z += z
    metrics.flightMoves = (metrics.flightMoves || 0) + 1
    client.write('position', {...capePosition, flags: {onGround: false}})
  })
}
let lastConfirmed
let loading = true
client.on('respawn', () => { loading = true; lastConfirmed = undefined })
let stopped = false
function stop (success, reason) {
  if (stopped) return
  stopped = true
  if (success && ['combat', 'cape'].includes(env.player_suite) && stage === 'initial' && !metrics.hud) {
    success = false
    reason = 'missing combat HUD'
  }
  if (success && env.player_suite === 'wool' && stage === 'initial' &&
      Object.values(metrics.wool).some(value => !value)) {
    success = false
    reason = 'missing slab, wool or corner display ' + JSON.stringify(metrics.wool)
  }
  if (success && env.player_suite === 'rewards') {
    const {starts, stops} = metrics.jukebox
    const initial = stage === 'initial'
    if (starts.length !== (initial ? 10 : 0) || stops !== (initial ? 9 : 1) ||
        new Set(starts).size !== starts.length || starts.some(id => !Number.isInteger(id) || id < 0)) {
      success = false
      reason = 'unexpected jukebox level events ' + JSON.stringify(metrics.jukebox)
    }
  }
  if (success && env.player_suite === 'pattern' && stage === 'initial') {
    const s = metrics.spells
    if (s.starts < 3 || s.starts !== s.ends || s.active !== 0 || !s.progress || s.sounds !== 3) {
      success = false
      reason = 'unexpected spell cues or sound count ' + JSON.stringify(s)
    }
  }
  if (success && env.player_suite === 'apple' && stage === 'initial') {
    const ok = v => v && v.starts === 3 && v.stops === 1 && v.malformed === 0 && v.frames >= 3
    if (!ok(metrics.host) || !ok(metrics.guest) || metrics.choices !== 3 ||
        videoIds.get('host') === videoIds.get('guest')) {
      success = false
      reason = 'unexpected Bad Apple video or audio packets'
    }
  }
  console.log(JSON.stringify({success, reason, ...metrics}))
  if (visitor) visitor.end()
  client.end()
  setTimeout(() => process.exit(success ? 0 : 1), 750)
}
client.on('position', packet => {
  metrics.positions++
  if (env.player_suite === 'cape') {
    capeMotion = null
    capePosition = {x: packet.x, y: packet.y, z: packet.z}
  }
  client.write('teleport_confirm', {teleportId: packet.teleportId})
  lastConfirmed = {x: packet.x, y: packet.y, z: packet.z}
  if (loading) {
    loading = false
    metrics.dimensions++
    client.write('player_loaded', {})
  }
})
client.on('action_bar', packet => {
  const gate = JSON.stringify(packet).match(/gate\.reverie_dreams\.[a-z_]+/)
  if (gate) metrics.lastGate = gate[0]
})
client.on('open_window', () => { metrics.windows++ })
client.on('window_items', () => { metrics.inventory++ })
client.on('entity_metadata', () => { metrics.metadata++ })
client.on('error', error => stop(false, error.name + ' ' + String(error.message).slice(0, 150)))
client.on('end', () => stop(false, 'disconnected'))
// The server controls the test steps. The protocol player uses fixed inputs and current server-supplied choices.
if ((env.gate_probe && fs.existsSync('probe-gates.enabled')) ||
    (typeof env.player_suite === 'string' && /^[a-z_]+$/.test(env.player_suite) && fs.existsSync('probe-' + env.player_suite + '.enabled'))) {
  const data = require(path.join(path.resolve(library), 'node_modules', 'minecraft-data'))('26.1')
  if (env.player_suite === 'wool') {
    const seen = metrics.wool = {bottom: 0, full: 0, blue: 0, corner: 0}
    const displays = new Set()
    client.on('spawn_entity', event => {
      if (event.type === data.entitiesByName.item_display.id) displays.add(event.entityId)
      else displays.delete(event.entityId)
    })
    client.on('entity_metadata', event => {
      if (!displays.has(event.entityId)) return
      for (const row of event.metadata) {
        if (!row.value || !Number.isInteger(row.value.itemId)) continue
        const item = JSON.stringify(row.value, (_, v) => typeof v === 'bigint' ? String(v) : v)
        if (item.includes('reverie_dreams:red_wool_slab')) seen.bottom++
        if (item.includes('reverie_dreams:blue_wool_stairs')) seen.blue++
        if (item.includes('reverie_dreams:building_internal/blue_wool_stairs_outer')) seen.corner++
        if (row.value.itemId === data.itemsByName.red_wool.id) seen.full++
      }
    })
  }
  const packets = data.protocol.play.toServer.types.packet[1][0].type[1].mappings
  const custom = Number(Object.keys(packets).find(key => packets[key] === 'custom_click_action'))
  if (!Number.isInteger(custom) || custom < 0 || custom >= 128) throw new Error('Unexpected 26.1 click packet ID')
  const choices = new Map()
  function collect (value) {
    if (typeof value === 'string') {
      const match = /^reverie_dreams:gap\/[0-9a-f-]{36}\/(manage|main|(?:select|delete|record)\/[0-4])$/.exec(value)
      if (match) choices.set(match[1], value)
      if (env.player_suite === 'selector') {
        const option = /^reverie_dreams:skin\/[0-9a-f-]{36}\/(0|[1-9]\d?|prev|next)$/.exec(value)
        if (option) choices.set('skin/' + option[1], value)
      }
    } else if (value && typeof value === 'object') {
      for (const part of Object.values(value)) collect(part)
    }
  }
  client.on('show_dialog', packet => {
    choices.clear()
    collect(packet.dialog)
    metrics.dialogs++
    metrics.options = [...choices.keys()]
  })
  setInterval(() => {
    const file = 'probe-action-' + stage + '-' + (metrics.actions + 1) + '.json'
    if (stopped || loading || !fs.existsSync(file)) return
    const command = JSON.parse(fs.readFileSync(file, 'utf8'))
    const sequence = command.seq
    if (sequence !== metrics.actions + 1) return
    const hand = command.offHand === true ? 'off_hand' : 'main_hand'
    if (command.action === 'arrive') {
      if (!lastConfirmed || !['x', 'y', 'z'].every(axis => Math.abs(command[axis] - lastConfirmed[axis]) < .05)) return
      metrics.arrivals = (metrics.arrivals || 0) + 1
    } else if (command.action === 'block') {
      const {x, y, z} = command
      const direction = command.face
      if (![x, y, z, direction].every(Number.isInteger) || direction < 0 || direction > 5) throw new Error('Invalid block action')
      const center = [[.5, 0, .5], [.5, 1, .5], [.5, .5, 0],
        [.5, .5, 1], [0, .5, .5], [1, .5, .5]][direction]
      const [cursorX, cursorY, cursorZ] = command.cursorX == null ? center : [command.cursorX, command.cursorY, command.cursorZ]
      if (![cursorX, cursorY, cursorZ].every(n => Number.isFinite(n) && n >= 0 && n <= 1)) throw new Error('Invalid block cursor')
      client.write('block_place', {
        hand, location: {x, y, z}, direction, cursorX, cursorY, cursorZ, insideBlock: false,
        worldBorderHit: false, sequence
      })
    } else if (command.action === 'entity') {
      if (!Number.isInteger(command.target) || command.target < 1) throw new Error('Invalid entity target')
      const actor = command.guest ? visitor : client
      if (command.guest && !visitorReady) return
      actor.write('use_entity', {target: command.target, hand, location: {x: 0, y: .5, z: 0}, sneaking: command.sneaking})
    } else if (command.action === 'use') {
      const actor = command.guest ? visitor : client
      if (command.guest && !visitorReady) return
      actor.write('use_item', {hand, sequence, rotation: {x: command.yaw, y: command.pitch}})
    } else if (command.action === 'release' || command.action === 'swap') {
      // ServerboundPlayerActionPacket.Action in 26.1.2. Both actions ignore the block position.
      const status = command.action === 'release' ? 5 : 6
      client.write('block_dig', {status, location: {x: 0, y: 0, z: 0}, face: 0, sequence})
    } else if (command.action === 'sneak' || command.action === 'stand') {
      client.write('player_input', {inputs: {shift: command.action === 'sneak'}})
    } else if (command.action === 'ride') {
      const {yaw, pitch, motion} = command
      if (!Number.isFinite(yaw) || !Number.isFinite(pitch)) throw new Error('Invalid heading')
      const inputs = {forward: {forward: true}, boost: {forward: true, sprint: true}, back: {backward: true},
        left: {left: true}, right: {right: true}, up: {jump: true}, idle: {},
        fly: {jump: true, forward: true}, descend: {jump: true, shift: true, right: true}, land: {}}[motion]
      if (!inputs) throw new Error('Invalid vehicle input')
      if (env.player_suite === 'cape') {
        if (!capePosition) return
        if (motion === 'idle' && ['fly', 'descend'].includes(capeMotion)) capePosition.y -= .08
        capeMotion = motion
        client.write('position_look', {...capePosition, yaw, pitch, flags: {onGround: motion === 'land'}})
      } else client.write('look', {yaw, pitch, flags: {onGround: env.player_suite === 'combat'}})
      client.write('player_input', {inputs})
    } else if (command.action === 'next_slot') {
      client.write('held_item_slot', {slotId: 1})
    } else if (command.action === 'stop_video' && env.player_suite === 'apple') {
      const actor = command.guest ? visitor : client
      const uid = videoIds.get(command.guest !== command.wrongId ? 'guest' : 'host')
      if (!actor || !uid) return
      const key = Buffer.from('reverie_dreams:stop/dialog_video', 'ascii')
      // Length-prefixed anonymous compound containing only the server-provided uid string.
      const payload = Buffer.concat([Buffer.from([10, 8, 0, 3]), Buffer.from('uid'),
        Buffer.from([0, 36]), Buffer.from(uid, 'ascii'), Buffer.from([0])])
      actor.writeRaw(Buffer.concat([Buffer.from([custom, key.length]), key, Buffer.from([payload.length]), payload]))
      metrics.choices++
    } else if (command.action === 'dialog') {
      const id = choices.get(command.option)
      if (!id) return
      choices.clear()
      // 26.1 ServerboundCustomClickActionPacket uses lengthPrefixed(optionalTagCodec).
      // minecraft-protocol 1.68.0 instead writes a presence boolean. For this single
      // ASCII action the VarInts fit one byte. The empty anonymous compound is 0a 00.
      const key = Buffer.from(id, 'ascii')
      if (key.length >= 128) throw new Error('Unexpected gap option length')
      client.writeRaw(Buffer.concat([Buffer.from([custom, key.length]), key, Buffer.from([2, 10, 0])]))
      metrics.choices++
    } else throw new Error('Invalid probe action')
    metrics.actions = sequence
    fs.writeFileSync('probe-sent-' + stage + '-' + sequence, '')
  }, 25)
}
setInterval(() => {
  if (fs.existsSync('probe-player-' + stage + '.yml')) {
    stop(metrics.windows > 0 && metrics.inventory > 0 && metrics.positions > 0 && metrics.metadata > 0, 'server probe finished')
  }
}, 250)
setTimeout(() => stop(false, 'player probe timeout'), 150000)
