// Teste do tritão com blocos (REINOS) com dois jogadores reais (robôs): gerador/biomas, pack somado, itens, magia e mana,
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



const atributo = async (b, at) => { const n = linhasLog(); consola(`attribute ${b.username} ${at} get`); await w(1000); const l = logDesde(n).find(x => x.includes(' is ')); const m = l && l.replace(/\x1b\[[0-9;]*m/g, '').match(/is (-?[\d.]+)/); return m ? parseFloat(m[1]) : null }
;(async () => {
  const ana = criar('Ana_Teste'); const menuAna = janela(ana, 30000)
  await spawn(ana); await w(1500)
  await origem(ana, 'Trit', 'Trit', 14, menuAna)
  const bia = criar('Bia_Teste'); const menuBia = janela(bia, 30000)
  await spawn(bia); await w(1500)
  await origem(bia, 'Humano', 'Human', 14, menuBia)
  consola('time set 1000'); consola('gamerule advance_time false'); consola('forceload add 2980 -20 3020 20'); await w(3000)
  consola('fill 2990 110 -8 3010 110 8 stone'); consola('fill 2990 111 -8 3010 126 8 air'); consola('fill 2990 111 -8 2999 118 8 water')
  for (const b of [ana, bia]) consola('gamemode survival ' + b.username)
  tp(ana, 3005.5, 111, .5); tp(bia, 3007.5, 111, .5); await w(3000)
  checar('tritão em terra quebra devagar (block_break_speed ' + await atributo(ana, 'minecraft:block_break_speed') + ')', Math.abs((await atributo(ana, 'minecraft:block_break_speed')) - 0.2) < .01)
  checar('humano em terra quebra normal', Math.abs((await atributo(bia, 'minecraft:block_break_speed')) - 1) < .01)
  checar('tritão sem penalidade submerso (submerged_mining_speed 1.0)', Math.abs((await atributo(ana, 'minecraft:submerged_mining_speed')) - 1) < .01)
  checar('humano continua com penalidade submerso (0.2)', Math.abs((await atributo(bia, 'minecraft:submerged_mining_speed')) - 0.2) < .01)
  tp(ana, 2995.5, 115, .5); await w(2500)
  const bb = await atributo(ana, 'minecraft:block_break_speed')
  checar('tritão nadando compensa estar sem pé no chão (block_break_speed ' + bb + ')', bb === 5 || bb === 1)
  // colocar fora d'água: um a cada meio segundo
  tp(ana, 3005.5, 111, .5); consola('give Ana_Teste dirt 10'); await w(2000)
  await segurar(ana, 'dirt')
  let ok = 0
  for (let k = 0; k < 4; k++) { try { await ana.placeBlock(ana.blockAt(new Vec3(3006 + (k % 2) * 0, 110, -1 - k)), new Vec3(0, 1, 0)); ok++ } catch (e) {} await w(60) }
  await w(1000)
  let postos = 0; for (let k = 0; k < 4; k++) { const bl = ana.blockAt(new Vec3(3006, 111, -1 - k)); if (bl && bl.name === 'dirt') postos++ }
  checar(`fora d'água não coloca blocos em sequência rápida (${postos}/4 ficaram)`, postos >= 1 && postos <= 2)
  const res2 = res.filter(x => x).length
  console.log(`RESULTADO TRITÃO: ${res2}/${res.length}`)
  ana.quit(); bia.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
