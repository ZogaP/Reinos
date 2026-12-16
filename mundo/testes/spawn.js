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


;(async () => {
  const ana = criar('Ana_Teste'); const menuAna = janela(ana, 30000)
  await spawn(ana); await w(1500)
  const chegou = ana.entity.position.clone()
  await origem(ana, 'Anão', 'Anã', 29, menuAna)
  const bia = criar('Bia_Teste'); const menuBia = janela(bia, 30000)
  await spawn(bia); await w(1500)
  await origem(bia, 'Goblin', 'Goblin', 14, menuBia)
  await w(2000)
  consola('gamemode survival Ana_Teste'); consola('gamemode survival Bia_Teste')
  consola('time set 1000'); consola('gamerule advance_time false'); consola('difficulty easy'); consola('weather clear 99999')
  let n = linhasLog(); consola('mundo spawn info'); await w(1500)
  const linha = logDesde(n).map(x => x.replace(/\x1b\[[0-9;]*m/g, '')).find(x => x.includes('centro'))
  const m = linha && linha.match(/centro (-?\d+) (-?\d+) (-?\d+)/)
  checar('praça do spawn construída sozinha (' + (linha || '').split(': ').slice(1).join(': ').slice(0, 70) + ')', m && linha.includes('constru'))
  const [cx, cy, cz] = m ? [+m[1], +m[2], +m[3]] : [0, 80, 0]
  checar('primeiro login aparece na praça, de frente para o chafariz', Math.hypot(chegou.x - cx - 0.5, chegou.z - cz - 10.5) < 3)
  const fonte = ana.blockAt(new Vec3(cx, cy + 4, cz)); checar('chafariz com água no topo', fonte && fonte.name === 'water')
  const est = []; for (let dx = -16; dx <= 16; dx++) for (let dz = -16; dz <= 16; dz++) for (let dy = 1; dy <= 3; dy++) { const b = ana.blockAt(new Vec3(cx + dx, cy + dy, cz + dz)); if (b && b.name.endsWith('_wall_banner')) est.push(b.name) }
  checar('estandartes das 15 raças em volta (' + new Set(est).size + ' cores)', new Set(est).size >= 14)


  // baú de boas-vindas
  {
    const pos = new Vec3(cx - 2, cy, cz + 11)
    checar('baú de boas-vindas ao lado da chegada', ana.blockAt(pos) && ana.blockAt(pos).name === 'chest')
    checar('aviso do baú no chat', viu(ana, 0, 'baú de boas-vindas'))
    const abrir = async b => { tp(b, cx - 0.5, cy, cz + 11.5, 90, 20); await w(1500); const j = janela(b); await b.activateBlock(b.blockAt(pos)).catch(() => {}); return j.catch(() => null) }
    const itens = jan => jan.slots.slice(0, 27).filter(Boolean)
    let jan = await abrir(ana)
    const nA = jan ? itens(jan).length : 0
    const livro = jan && itens(jan).find(x => x.name === 'written_book')
    checar('baú traz o Guia do REINOS (livro escrito)', !!livro && JSON.stringify(livro).includes('Guia do REINOS'))
    checar('Ana abre o próprio baú com o kit (' + (jan ? itens(jan).map(x => x.name + 'x' + x.count).join(' ').slice(0, 120) : 'não abriu') + ')', jan && itens(jan).some(x => x.name === 'bread') && itens(jan).some(x => x.name === 'stone_pickaxe'))
    const pao = jan.slots.findIndex((x, k) => k < 27 && x && x.name === 'bread')
    await ana.clickWindow(pao, 0, 1); await w(600)
    const pedra = jan.slots.findIndex((x, k) => k >= 27 && x && x.name === 'cobblestone')
    if (pedra >= 0) { await ana.clickWindow(pedra, 0, 1); await w(600) }
    checar('não dá para guardar itens no baú', !jan.slots.slice(0, 27).some(x => x && x.name === 'cobblestone'))
    ana.closeWindow(jan); await w(800)
    checar('Ana pega o pão (' + contar(ana, 'bread') + ')', contar(ana, 'bread') >= 12)
    jan = await abrir(ana)
    checar('ao reabrir, o kit não volta (' + (jan ? itens(jan).length : '?') + ' de ' + nA + ')', jan && itens(jan).length === nA - 1 && !itens(jan).some(x => x.name === 'bread'))
    for (let k = 0; k < 27; k++) if (jan.slots[k]) { await ana.clickWindow(k, 0, 1); await w(150) }
    ana.closeWindow(jan); await w(800)
    jan = await abrir(ana)
    checar('depois de tirar tudo, o baú de Ana fica vazio', jan && itens(jan).length === 0); if (jan) ana.closeWindow(jan)
    tp(ana, cx + 0.5, cy, cz + 3.5); await w(500)
    jan = await abrir(bia)
    checar('Bia abre o DELA, com o kit inteiro', jan && itens(jan).length === nA && itens(jan).some(x => x.name === 'bread')); if (jan) bia.closeWindow(jan)
    const bauDepois = ana.blockAt(pos); checar('o baú continua lá e protegido', bauDepois && bauDepois.name === 'chest')
  }

  // quebrar e colocar na praça
  tp(ana, cx + 0.5, cy, cz + 12.5, 0, 60); await w(1500)
  const chao = new Vec3(cx, cy - 1, cz + 13)
  const antes = ana.blockAt(chao).name
  let i = desde(ana)
  await ana.dig(ana.blockAt(chao), true).catch(() => {}); await w(1500)
  checar('não dá para quebrar o piso da praça (' + antes + ' → ' + ana.blockAt(chao).name + ')', ana.blockAt(chao).name === antes)
  checar('aviso "spawn é protegido"', viu(ana, i, 'protegido'))
  consola('give Ana_Teste cobblestone 8'); await w(800)
  await segurar(ana, 'cobblestone')
  await ana.placeBlock(ana.blockAt(chao), new Vec3(0, 1, 0)).catch(() => {}); await w(1200)
  checar('não dá para colocar bloco na praça', ana.blockAt(chao.offset(0, 1, 0)).name === 'air')
  // barril da barraca não abre
  let barril = null; for (let dx = -22; dx <= 22 && !barril; dx++) for (let dz = -22; dz <= 22 && !barril; dz++) { const b = ana.blockAt(new Vec3(cx + dx, cy, cz + dz)); if (b && b.name === 'barrel') barril = b }
  if (barril) { tp(ana, barril.position.x + 0.5, cy, barril.position.z + 2.5); await w(1200); let abriu = false; ana.once('windowOpen', () => abriu = true); await ana.activateBlock(ana.blockAt(barril.position)).catch(() => {}); await w(1200); checar('barril das barracas não abre', !abriu); if (ana.currentWindow) ana.closeWindow(ana.currentWindow) }
  else checar('barril das barracas existe', false)

  // explosão
  const parede = []; for (let dx = -24; dx <= 24; dx++) for (let dz = -24; dz <= 24; dz++) { const b = ana.blockAt(new Vec3(cx + dx, cy + 1, cz + dz)); if (b && b.name === 'stone_bricks' && Math.hypot(dx, dz) > 21) parede.push(b.position) }
  const alvo = parede[0]
  consola(`summon tnt ${alvo.x} ${alvo.y + 1} ${alvo.z} {fuse:1}`); await w(2500)
  checar('explosão não estraga a muralha', ana.blockAt(alvo).name === 'stone_bricks' && ana.blockAt(alvo.offset(0, -1, 0)).name !== 'air')

  // PvP
  tp(ana, cx + 0.5, cy, cz + 9.5, 180); tp(bia, cx + 0.5, cy, cz + 8.5, 0); await w(1800)
  const vida = bia.health
  i = desde(ana)
  const alvoBia = ana.nearestEntity(e => e.username === 'Bia_Teste')
  for (let k = 0; k < 3; k++) { await baterEntidade(ana, alvoBia); await w(600) }
  checar('sem PvP no spawn (vida ' + vida + ' → ' + bia.health + ')', bia.health >= vida)

  // fundar reino perto e longe
  i = desde(ana); ana.chat('/reino fundar Pertinho'); await w(1500)
  checar('não deixa fundar reino perto do spawn', viu(ana, i, 'Muito perto do spawn'))
  consola(`forceload add ${cx + 112} ${cz - 8} ${cx + 128} ${cz + 8}`); await w(3000)
  tp(ana, cx + 120.5, 200, cz + 0.5); await w(2500)
  i = desde(ana); ana.chat('/reino fundar Pertinho'); await w(1500)
  checar('a 120 blocos ainda não pode', viu(ana, i, 'Muito perto do spawn') && viu(ana, i, 'Afaste-se'))
  // fora da proteção pode quebrar
  consola(`fill ${cx + 120} 199 ${cz} ${cx + 120} 199 ${cz} minecraft:dirt`); await w(800)
  tp(ana, cx + 120.5, 200, cz + 0.5, 0, 90); await w(1500)
  await ana.dig(ana.blockAt(new Vec3(cx + 120, 199, cz)), true).catch(e => console.log('dig', e.message)); await w(1200)
  checar('fora do spawn quebrar funciona normal', ana.blockAt(new Vec3(cx + 120, 199, cz)).name === 'air')
  consola(`forceload add ${cx + 1592} ${cz - 8} ${cx + 1608} ${cz + 8}`); await w(4000)
  consola(`fill ${cx + 1598} 199 ${cz - 2} ${cx + 1602} 199 ${cz + 2} minecraft:stone`); await w(800)
  tp(ana, cx + 1600.5, 200, cz + 0.5); await w(3000)
  i = desde(ana); ana.chat('/reino fundar Longissimo'); await w(1500)
  checar('a 1.600 blocos não pode (longe demais)', viu(ana, i, 'Longe demais'))
  consola(`forceload add ${cx + 440} ${cz - 8} ${cx + 460} ${cz + 8}`); await w(3000)
  consola(`fill ${cx + 448} 199 ${cz - 2} ${cx + 452} 199 ${cz + 2} minecraft:stone`); await w(1000)
  tp(ana, cx + 450.5, 200, cz + 0.5); await w(3000)
  consola('effect give Ana_Teste saturation 600 5 true'); consola('effect give Ana_Teste resistance 600 5 true')
  i = desde(ana); ana.chat('/reino fundar Longinho'); await w(2500)
  checar('a 450 blocos pode fundar (' + ultimas(ana, i).slice(0, 90) + ')', !viu(ana, i, 'Muito perto do spawn') && viu(ana, i, 'fundado'))
  // /spawn
  i = desde(ana); ana.chat('/spawn'); await w(7000)
  const p = ana.entity.position
  checar('/spawn leva de volta à praça depois da espera', Math.hypot(p.x - cx - 0.5, p.z - cz - 10.5) < 3 && viu(ana, i, 'Indo ao spawn'))
  consola(`forceload add ${cx + 192} ${cz - 8} ${cx + 212} ${cz + 8}`); await w(3000)
  consola(`fill ${cx + 198} 199 ${cz - 2} ${cx + 208} 199 ${cz + 2} minecraft:stone`); await w(800)
  tp(ana, cx + 200.5, 200, cz + 0.5); await w(1500)
  i = desde(ana); ana.chat('/spawn'); await w(1200); tp(ana, cx + 205.5, 200, cz + 0.5); await w(5500)
  checar('/spawn cancela se andar', Math.hypot(ana.entity.position.x - cx, ana.entity.position.z - cz) > 150 && viu(ana, i, 'cancelada'))
  // admin em criativo pode
  consola('op Ana_Teste'); consola('gamemode creative Ana_Teste'); tp(ana, cx + 0.5, cy, cz + 12.5, 0, 60); await w(1800)
  await ana.dig(ana.blockAt(chao), true).catch(() => {}); await w(1200)
  checar('admin em criativo pode editar o spawn', ana.blockAt(chao).name === 'air')
  consola(`setblock ${chao.x} ${chao.y} ${chao.z} minecraft:${antes}`)
  // monstros
  consola('gamerule spawn_mobs true'); consola('time set 18000'); await w(20000)
  const mons = Object.values(ana.entities).filter(e => ['zombie', 'skeleton', 'creeper', 'spider'].includes(e.name) && Math.hypot(e.position.x - cx, e.position.z - cz) < 70)
  checar('nenhum monstro nasce no spawn à noite (' + mons.length + ')', mons.length === 0)
  const ok = res.filter(x => x).length
  console.log(`RESULTADO SPAWN: ${ok}/${res.length}`)
  ana.quit(); bia.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
