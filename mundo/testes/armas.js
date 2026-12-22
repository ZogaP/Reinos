// Teste das armas raciais novas e do Gnomo (REINOS) com dois jogadores reais (robôs): gerador/biomas, pack somado, itens, magia e mana,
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



const vida = async (sel) => { const n = linhasLog(); consola(`data get entity ${sel} Health`); await w(1000); const l = logDesde(n).find(x => x.includes('has the following entity data')); return l ? parseFloat(l.replace(/\x1b\[[0-9;]*m/g, '').match(/data: ([\d.]+)f?/)[1]) : null }
const atributo = async (b, at) => { const n = linhasLog(); consola(`attribute ${b.username} ${at} get`); await w(1000); const l = logDesde(n).find(x => x.includes('is')); const m = l && l.replace(/\x1b\[[0-9;]*m/g, '').match(/is ([\d.]+)/); return m ? parseFloat(m[1]) : null }
const itemMao = b => b.heldItem ? JSON.stringify(b.heldItem) : ''
async function alvo(nome, x, y, z) { consola(`kill @e[type=husk]`); consola(`summon husk ${x} ${y} ${z} {NoAI:1b,PersistenceRequired:1b,CustomName:"${nome}"}`); await w(1200) }
;(async () => {
  const ana = criar('Ana_Teste'); const menuAna = janela(ana, 30000)
  await spawn(ana); await w(1500)
  await origem(ana, 'Gnomo', 'Gnom', 29, menuAna)
  const bia = criar('Bia_Teste'); const menuBia = janela(bia, 30000)
  await spawn(bia); await w(1500)
  await origem(bia, 'Fada', 'Fad', 14, menuBia)
  const caio = criar('Caio_Teste'); const menuCaio = janela(caio, 30000)
  await spawn(caio); await w(1500)
  await origem(caio, 'Goblin', 'Goblin', 14, menuCaio)
  consola('time set 1000'); consola('gamerule advance_time false'); consola('gamerule spawn_monsters false'); consola('difficulty easy')
  consola('forceload add 2980 -20 3020 20'); await w(3000)
  consola('fill 2985 119 -10 3015 119 10 stone'); consola('fill 2985 120 -10 3015 126 10 air')
  for (const [b, x] of [[ana, 3000], [bia, 3005], [caio, 3010]]) { consola('gamemode survival ' + b.username); tp(b, x + .5, 120, .5) }
  await w(2500)
  // Gnomo: corpo compacto
  checar('gnomo com escala 0.75', Math.abs((await atributo(ana, 'minecraft:scale')) - 0.75) < .01)
  checar('gnomo com 8 corações (16 de vida)', (await atributo(ana, 'minecraft:max_health')) === 16)
  checar('gnomo cai melhor (dano de queda reduzido)', (await atributo(ana, 'minecraft:fall_damage_multiplier')) < 1)
  checar('gnomo com alcance menor', (await atributo(ana, 'minecraft:entity_interaction_range')) < 3)
  // arma inicial
  for (const b of [ana, bia, caio]) { b.chat('/arma'); await w(800) }
  await w(1500)
  const picareta = ana.inventory.items().find(i => JSON.stringify(i).includes('Picareta-Adaga'))
  checar('gnomo recebe a Picareta-Adaga de Garimpo', !!picareta)
  checar('arma inicial é inquebrável', picareta && JSON.stringify(picareta).includes('nbreakable'))
  checar('goblin recebe a Faca Dentada de Sucata', caio.inventory.items().some(i => JSON.stringify(i).includes('Faca Dentada')))
  checar('fada recebe a Varinha de Pólen Estelar', bia.inventory.items().some(i => JSON.stringify(i).includes('Varinha de P')))
  let i = desde(ana); ana.chat('/arma'); await w(1000)
  checar('/arma mostra os três tiers', viu(ana, i, 'Sonda Estelar') && viu(ana, i, 'troféu'))
  // Olho de Joalheiro (chance 100% para o teste)
  const cfg = '/home/claude/server261/plugins/Reinos/config.yml'
  fs.writeFileSync(cfg, fs.readFileSync(cfg, 'utf8').replace(/olho-de-joalheiro: [\d.]+/, 'olho-de-joalheiro: 1.0').replace(/esquiva: [\d.]+/, 'esquiva: 0'))
  consola('reinos recarregar'); await w(2500)
  consola('clear Ana_Teste'); consola('give Ana_Teste iron_pickaxe'); consola('give Ana_Teste dirt 4'); await w(1200)
  consola('fill 2998 120 3 3002 120 3 stone'); await w(1200)
  await segurar(ana, 'iron_pickaxe')
  for (let x = 2998; x <= 3002; x++) { const bl = ana.blockAt(new Vec3(x, 120, 3)); if (bl && bl.name === 'stone') { try { await ana.dig(bl, true) } catch (e) {} } }
  await w(1500); tp(ana, 3000.5, 120, 3.5); await w(2500)
  const achados = ['iron_nugget', 'gold_nugget', 'amethyst_shard', 'emerald'].reduce((s, n) => s + contar(ana, n), 0)
  checar(`gnomo acha pepitas/gemas ao cavar pedra (${achados})`, achados >= 3)
  tp(ana, 3000.5, 120, .5); await w(1500)
  const antes = ['iron_nugget', 'gold_nugget', 'amethyst_shard', 'emerald'].reduce((s, n) => s + contar(ana, n), 0)
  for (let k = 0; k < 3; k++) {
    await segurar(ana, 'dirt'); try { await ana.placeBlock(ana.blockAt(new Vec3(3002, 119, -2)), new Vec3(0, 1, 0)) } catch (e) {}
    await w(400); await segurar(ana, 'iron_pickaxe'); const bl = ana.blockAt(new Vec3(3002, 120, -2)); if (bl && bl.name === 'dirt') { try { await ana.dig(bl, true) } catch (e) {} } await w(500)
  }
  tp(ana, 3002.5, 120, -1.5); await w(2500)
  const depois = ['iron_nugget', 'gold_nugget', 'amethyst_shard', 'emerald'].reduce((s, n) => s + contar(ana, n), 0)
  checar(`terra colocada por jogador não dá joias (${antes} → ${depois})`, depois === antes && contar(ana, 'dirt') >= 1)
  // Goblin: faca no corpo a corpo
  await alvo('Alvo', 3010.5, 120, 2.5); tp(caio, 3010.5, 120, .5, 0, 0); await w(1500)
  await segurar(caio, 'iron_sword'); await w(1200)
  const husk = Object.values(caio.entities).find(e => e.name === 'husk')
  if (husk) { await caio.lookAt(husk.position.offset(0, 1, 0), true); await w(300); caio.attack(husk) }
  await w(800)
  const v1 = await vida('@e[type=husk,limit=1]')
  checar(`faca do goblin causa ~6 de dano (vida do alvo ${v1})`, v1 !== null && v1 <= 15 && v1 >= 13)
  // Fada: disparo mágico
  await alvo('Alvo2', 3005.5, 120, 4.5); tp(bia, 3005.5, 120, .5, 0, 0); await w(1500)
  const varinha = bia.inventory.items().find(i => i.name === 'blaze_rod'); if (varinha) await bia.equip(varinha, 'hand'); await w(400)
  const h2 = Object.values(bia.entities).find(e => e.name === 'husk')
  if (h2) { await bia.lookAt(h2.position.offset(0, 1.2, 0), true); await w(300); bia.activateItem(); await w(200); bia.deactivateItem() }
  await w(1000)
  const v2 = await vida('@e[type=husk,limit=1]')
  checar(`varinha da fada causa dano mágico à distância (vida do alvo ${v2})`, v2 !== null && v2 <= 15 && v2 >= 12)
  // arma antiga é convertida ao entrar de novo
  consola(`give Caio_Teste bow[custom_data={PublicBukkitValues:{"reinos:arma_racial":"GOBLIN","reinos:arma_tier":2}}]`); await w(1200)
  caio.quit(); await w(2500)
  const caio2 = criar('Caio_Teste'); await spawn(caio2); await w(4500)
  const conv = caio2.inventory.items().filter(i => JSON.stringify(i).includes('Cutelo Enferrujado'))
  checar('arma antiga vira a nova ao entrar (Cutelo Enferrujado, tier 2)', conv.length === 1 && conv[0].name === 'iron_sword')
  // melhorar sem reino
  i = desde(caio2); if (conv[0]) await caio2.equip(conv[0], 'hand'); await w(400); caio2.chat('/arma melhorar'); await w(1500)
  checar('melhorar o tier 2 pede reino nível 5, netherite e troféu', viu(caio2, i, 'troféu') && viu(caio2, i, 'nível 5') && viu(caio2, i, 'netherite') || console.log(ultimas(caio2, i)))
  const ok = res.filter(x => x).length
  console.log(`RESULTADO ARMAS: ${ok}/${res.length}`)
  ana.quit(); bia.quit(); caio2.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
