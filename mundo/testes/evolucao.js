// Teste do REINOS Mundo com dois jogadores reais (robôs): gerador/biomas, pack somado, itens, magia e mana,
// regras de PvP nas magias, criaturas (modelo seguindo o corpo, drops, domar e montar o grifo, mimic, duende ladrão),
// plantações, móveis (sentar, luz, runa, desmontar), armas, eventos, aviso de bioma e o ritual do Rei Lich.
const mineflayer = require('mineflayer')
const { aceitarPack, escolherNoProvador } = require('./provador')
const fs = require('fs')
const { Vec3 } = require('vec3')
const w = ms => new Promise(r => setTimeout(r, ms))
const res = []
const checar = (n, c) => { res.push(!!c); console.log(c ? '[OK]' : '[FALHOU]', n) }
const CONSOLE = process.env.REINOS_CONSOLE || '/tmp/srv261_keep'
const LOG = process.env.REINOS_LOG || '/home/claude/server261/run.log'
const PORTA = +(process.env.REINOS_PORTA || 25566)
const consola = c => fs.appendFileSync(CONSOLE, c + '\n')
const textoDe = x => { try { return typeof x === 'string' ? x : JSON.stringify(x) } catch { return '' } }
function criar(nome) {
  const b = mineflayer.createBot({ host: '127.0.0.1', port: PORTA, username: nome, version: '26.1', auth: 'offline' })
  b.msgs = []; b.on('messagestr', m => b.msgs.push(m)); b.on('error', e => console.log(nome, 'erro', e.message)); aceitarPack(b)
  b.packs = []; b._client.on('add_resource_pack', d => b.packs.push(d.url))
  b._client.on('action_bar', d => b.msgs.push('[barra] ' + textoDe(d.text)))
  b._client.on('set_title_text', d => b.msgs.push('[titulo] ' + textoDe(d.text)))
  b._client.on('set_title_subtitle', d => b.msgs.push('[subtitulo] ' + textoDe(d.text)))
  b.impulsos = []; b._client.on('entity_velocity', d => { if (b.entity && d.entityId === b.entity.id) b.impulsos.push(d.velocity ? d.velocity.y : d.velocityY / 8000) })
  b.bordas = 0; b._client.on('initialize_world_border', () => b.bordas++)
  b.barras = []; b.on('bossBarCreated', x => b.barras.push(textoDe(x.title))); b.on('bossBarUpdated', x => b.barras.push(textoDe(x.title)))
  return b
}
const spawn = b => new Promise(r => b.once('spawn', r))
const janela = (b, ms = 8000) => new Promise((ok, no) => { const t = setTimeout(() => no(new Error('janela não abriu')), ms); b.once('windowOpen', x => { clearTimeout(t); ok(x) }) })
async function origem(b, raca, ap, classe, jaAberta) {
  await (jaAberta || janela(b, 20000))
  const r = b.currentWindow.slots.findIndex(it => it && it.name === 'paper' && JSON.stringify(it).includes(raca))
  await b.clickWindow(r, 0, 0); const p = janela(b); await escolherNoProvador(b, ap); await p; await b.clickWindow(classe, 0, 0); await w(2000)
}
const desde = b => b.msgs.length
const viu = (b, i, t) => b.msgs.slice(i).some(m => m.includes(t))
const ultimas = (b, i) => b.msgs.slice(i).join(' | ').slice(0, 260)
async function cmd(b, c, ms = 1200) { const i = desde(b); b.chat(c); await w(ms); return i }
async function esperar(b, i, t, ms = 10000) { for (let k = 0; k < ms / 250 && !viu(b, i, t); k++) await w(250); return viu(b, i, t) }
async function segurarId(b, id) { const it = b.inventory.items().find(x => JSON.stringify(x).includes('reinos_mundo:' + id)); if (!it) return false; await b.equip(it, 'hand'); await w(250); return true }
function montado(b) { const n = linhasLog(); consola(`execute as ${b.username} on vehicle run say MONTADO_${b.username}`); return w(1200).then(() => logDesde(n).some(x => x.includes('MONTADO_' + b.username))) }
const contar = (b, nome) => b.inventory.items().filter(it => it.name === nome).reduce((s, it) => s + it.count, 0)
const efeito = (b, nome) => { const e = Object.values(b.registry.effectsByName).find(x => x.name.toLowerCase() === nome.toLowerCase()); if (!e) throw new Error('efeito ' + nome); return !!b.entity.effects[e.id] }
const tp = (b, x, y, z, yaw = 0, pitch = 0) => consola(`tp ${b.username} ${x} ${y} ${z} ${yaw} ${pitch}`)
const entidades = (b, nome, raio = 4, centro) => Object.values(b.entities).filter(e => e.name === nome && e.position.distanceTo(centro || b.entity.position) < raio)
async function segurar(b, nome) { const it = b.inventory.items().find(i => i.name === nome); if (!it) return false; await b.equip(it, 'hand'); await w(250); return true }
function logDesde(n) { return fs.readFileSync(LOG, 'utf8').split('\n').slice(n) }
const linhasLog = () => fs.readFileSync(LOG, 'utf8').split('\n').length - 1
async function localizar(bioma) {
  const n = linhasLog(); consola('locate biome reinos_mundo:' + bioma)
  for (let k = 0; k < 40; k++) {
    await w(500)
    const l = logDesde(n).find(x => x.includes('reinos_mundo:' + bioma) && x.includes('['))
    if (l) { const m = l.replace(/\x1b\[[0-9;]*m/g, '').match(/\[(-?\d+), (~|-?\d+), (-?\d+)\]/); if (m) return [+m[1], +m[3]] }
    if (logDesde(n).some(x => x.includes('Could not find'))) return null
  }
  return null
}
async function clicarBlocoEmCima(b, x, y, z) {
  let bl = b.blockAt(new Vec3(x, y, z)); for (let k = 0; k < 60 && (!bl || bl.name === 'air'); k++) { await w(250); bl = b.blockAt(new Vec3(x, y, z)) } if (!bl) return false
  await b.lookAt(new Vec3(x + 0.5, y + 1, z + 0.5), true); await w(150)
  await b.activateBlock(bl, new Vec3(0, 1, 0), new Vec3(0.5, 1, 0.5)).catch(() => {}); await w(700); return true
}
async function clicarEntidade(b, e) { await b.lookAt(e.position.offset(0, 0.3, 0), true); await w(120); b.activateEntity(e); await w(500) }
async function baterEntidade(b, e) { await b.lookAt(e.position.offset(0, 0.3, 0), true); await w(120); b.attack(e); await w(500) }
const input = (b, i) => b._client.write('player_input', { inputs: Object.assign({ forward: false, backward: false, left: false, right: false, jump: false, shift: false, sprint: false }, i) })


const X = 1500, Y = 100, Z = 0
function casa(hx, hz) {
  consola(`fill ${hx - 2} ${Y + 1} ${hz - 2} ${hx + 2} ${Y + 4} ${hz + 2} minecraft:stone_bricks hollow`)
  consola(`setblock ${hx} ${Y + 2} ${hz - 1} minecraft:red_bed[facing=north,part=head]`)
  consola(`setblock ${hx} ${Y + 2} ${hz} minecraft:red_bed[facing=north,part=foot]`)
  consola(`setblock ${hx} ${Y + 2} ${hz + 2} minecraft:oak_door[half=lower,facing=south]`)
  consola(`setblock ${hx} ${Y + 3} ${hz + 2} minecraft:oak_door[half=upper,facing=south]`)
}
const linhaCom = (b, i, t) => b.msgs.slice(i).find(m => m.includes(t)) || ''
;(async () => {
  const ana = criar('Ana_Teste'); const menuAna = janela(ana, 30000)
  await spawn(ana); await w(1500)
  await origem(ana, 'Anão', 'Anã', 29, menuAna)
  consola('gamemode survival Ana_Teste'); consola('time set 1000'); consola('gamerule advance_time false'); consola('gamerule spawn_mobs false'); consola('weather clear 99999')
  consola(`forceload add ${X - 40} ${Z - 40} ${X + 40} ${Z + 40}`); await w(6000)
  consola(`fill ${X - 36} ${Y - 3} ${Z - 36} ${X + 36} ${Y - 1} ${Z + 36} minecraft:dirt`)
  consola(`fill ${X - 36} ${Y} ${Z - 36} ${X + 36} ${Y} ${Z + 36} minecraft:grass_block`)
  for (let k = 1; k <= 8; k++) consola(`fill ${X - 36} ${Y + k * 4 - 3} ${Z - 36} ${X + 36} ${Y + k * 4} ${Z + 36} minecraft:air`)
  await w(3000)
  tp(ana, X + 0.5, Y + 1, Z + 0.5); await w(2500)
  let i = desde(ana); ana.chat('/reino fundar Pedraforte'); await esperar(ana, i, 'fundado', 10000); await w(800)
  checar('funda o reino (' + ultimas(ana, i).slice(0, 80) + ')', viu(ana, i, 'fundado'))
  checar('sem aldeia automática: o jogador constrói', viu(ana, i, 'jogadores constroem'))
  await w(6000)
  const auto = ana.blockAt(new Vec3(X - 9, Y + 1, Z - 5))
  checar('nenhum bloco de aldeia apareceu sozinho', auto && auto.name === 'air')
  i = await cmd(ana, '/reino requisitos', 4000)
  checar('requisitos do nível 2 listados com ✘ (' + linhaCom(ana, i, 'Casas') + ')', viu(ana, i, '✘ Casas') && viu(ana, i, '0/4'))
  // o jogador constrói: 4 casas, 2 oficinas, 16 plantações
  for (const [hx, hz] of [[X - 10, Z - 8], [X + 10, Z - 8], [X - 10, Z + 8], [X + 10, Z + 8]]) casa(hx, hz)
  consola(`fill ${X - 4} ${Y} ${Z - 14} ${X + 3} ${Y} ${Z - 13} minecraft:farmland[moisture=7]`)
  consola(`fill ${X - 4} ${Y + 1} ${Z - 14} ${X + 3} ${Y + 1} ${Z - 13} minecraft:wheat[age=3]`)
  consola(`setblock ${X - 2} ${Y + 1} ${Z - 3} minecraft:crafting_table`); consola(`setblock ${X + 2} ${Y + 1} ${Z - 3} minecraft:furnace`)
  await w(2500)
  i = await cmd(ana, '/reino requisitos', 18000)
  checar('casas reconhecidas 4/4 (' + linhaCom(ana, i, 'Casas') + ')', viu(ana, i, '✔ Casas') && viu(ana, i, '4/4'))
  checar('oficinas e plantações reconhecidas', viu(ana, i, '✔ Oficinas') && viu(ana, i, '✔ Plantações'))
  checar('missão do reino aparece pendente (' + linhaCom(ana, i, 'pedidos') + ')', viu(ana, i, '✘ Atender 3 pedidos'))
  i = await cmd(ana, '/reino evoluir', 4000)
  checar('evoluir sem a missão não sobe de nível', viu(ana, i, 'Pedido de evolução salvo') && !viu(ana, i, 'agora é'))
  // estoque para as obras
  for (let k = 0; k < 8; k++) consola('give Ana_Teste oak_log 64'); consola('give Ana_Teste cobblestone 64'); consola('give Ana_Teste cobblestone 64'); consola('give Ana_Teste bread 32'); await w(1500)
  i = await cmd(ana, '/reino depositar', 1500)
  checar('materiais depositados no reino', viu(ana, i, 'Depositado'))
  // B — molde
  tp(ana, X - 11.5, Y + 1, Z - 9.5); await w(1200); i = await cmd(ana, '/reino molde canto1', 800)
  tp(ana, X - 7.5, Y + 1, Z - 5.5); await w(1200); await cmd(ana, '/reino molde canto2', 800)
  i = await cmd(ana, '/reino molde salvar casa', 1500)
  checar('molde salvo (' + linhaCom(ana, i, 'Molde').slice(0, 60) + ')', viu(ana, i, 'salvo'))
  tp(ana, X + 0.5, Y + 1, Z + 3.5, 0, 0); await w(1500)
  i = await cmd(ana, '/reino molde construir casa', 12000)
  let camaCopia = false; for (let dx = -4; dx <= 4; dx++) for (let dz = 4; dz <= 13; dz++) { for (const yy of [Y + 2, Y + 3]) { const b = ana.blockAt(new Vec3(X + dx, yy, Z + dz)); if (b && b.name === 'red_bed') camaCopia = true } }
  checar('trabalhadores copiam o molde (cama na cópia: ' + camaCopia + ')', camaCopia && viu(ana, i, 'terminaram a obra'))
  i = await cmd(ana, '/reino requisitos', 18000)
  checar('a cópia conta como casa (' + linhaCom(ana, i, 'Casas') + ')', viu(ana, i, '5/4'))
  // A — estradas
  i = await cmd(ana, '/reino obra estradas', 12000)
  const estr = ana.blockAt(new Vec3(X - 5, Y, Z - 3))
  checar('obra estradas: caminho de terra entre a casa e o centro (' + (estr && estr.name) + ')', estr && estr.name === 'dirt_path' && viu(ana, i, 'terminaram a obra'))
  // A — luzes
  i = await cmd(ana, '/reino obra luzes', 10000)
  let lamp = 0; for (let dx = -16; dx <= 16; dx++) for (let dz = -16; dz <= 16; dz++) for (let dy = 1; dy <= 4; dy++) { const b = ana.blockAt(new Vec3(X + dx, Y + dy, Z + dz)); if (b && b.name === 'lantern') lamp++ }
  checar('obra luzes: postes com lampião (' + lamp + ')', lamp >= 6)
  // A — paliçada
  i = await cmd(ana, '/reino obra palicada', 15000)
  const pali = ana.blockAt(new Vec3(X + 14, Y + 2, Z)); const sul = ana.blockAt(new Vec3(X, Y + 2, Z + 14))
  checar('obra paliçada: troncos na borda (' + (pali && pali.name) + ') e passagem ao sul (' + (sul && sul.name) + ')', pali && pali.name === 'spruce_log' && sul && sul.name === 'air')
  // A — fazenda
  tp(ana, X - 8.5, Y + 1, Z + 0.5); await w(1500)
  i = await cmd(ana, '/reino obra fazenda', 10000)
  const terra = ana.blockAt(new Vec3(X - 10, Y, Z + 1))
  checar('obra fazenda: terra arada com trigo (' + (terra && terra.name) + ')', terra && terra.name === 'farmland')
  // C — ajudantes
  consola(`setblock ${X} ${Y + 1} ${Z - 6} minecraft:chest[facing=south]`); await w(800)
  tp(ana, X + 0.5, Y + 1, Z - 3.5, 0, 30); await w(1500)
  await ana.lookAt(new Vec3(X + 0.5, Y + 1.5, Z - 5.5), true); await w(400)
  i = await cmd(ana, '/reino ajudantes bau', 1500)
  checar('baú da obra definido', viu(ana, i, 'Baú da obra definido'))
  console.log('   (esperando os ajudantes, ~65 s)')
  await w(65000)
  const j = janela(ana); await ana.activateBlock(ana.blockAt(new Vec3(X, Y + 1, Z - 6))).catch(() => {}); const jan = await j.catch(() => null)
  const tabuas = jan ? jan.slots.slice(0, 27).filter(x => x && x.name === 'oak_planks').reduce((s, x) => s + x.count, 0) : 0
  checar('ajudantes trouxeram tábuas ao baú (' + tabuas + ')', tabuas > 0)
  if (jan) ana.closeWindow(jan)
  consola(`setblock ${X + 3} ${Y + 1} ${Z - 4} minecraft:dirt`); await w(200)
  await segurar(ana, 'cobblestone') || (consola('give Ana_Teste cobblestone 4'), await w(800), await segurar(ana, 'cobblestone'))
  await ana.placeBlock(ana.blockAt(new Vec3(X + 3, Y + 1, Z - 4)), new Vec3(0, 1, 0)).catch(() => {}); await w(800)
  checar('quem constrói no território ganha Pressa', efeito(ana, 'haste'))
  const ok = res.filter(x => x).length
  console.log(`RESULTADO EVOLUÇÃO: ${ok}/${res.length}`)
  ana.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
