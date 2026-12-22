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


const X = 2400, Y = 150, Z = 0
const barraDesde = (b, i, t) => b.msgs.slice(i).some(m => m.startsWith('[barra]') && m.includes(t))
async function vestir(b, nome, onde) { const it = b.inventory.items().find(x => x.name === nome); if (!it) return false; await b.equip(it, onde); await w(400); return true }
async function darMundo(b, id) { consola(`mundo dar ${id} 1 ${b.username}`); await w(900); const it = b.inventory.items().find(x => JSON.stringify(x).includes('reinos_mundo:' + id)); return it }
;(async () => {
  const ana = criar('Ana_Teste'); const menuAna = janela(ana, 30000)
  await spawn(ana); await w(1500)
  await origem(ana, 'Vampiro', 'Vampir', 29, menuAna)
  const bia = criar('Bia_Teste'); const menuBia = janela(bia, 30000)
  await spawn(bia); await w(1500)
  await origem(bia, 'Tritão', 'Trit', 14, menuBia)
  await w(2000)
  consola('gamemode survival Ana_Teste'); consola('gamemode survival Bia_Teste')
  consola('time set 6000'); consola('gamerule advance_time false'); consola('gamerule spawn_mobs false'); consola('weather clear 99999'); consola('difficulty easy')
  consola(`forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`); await w(4000)
  consola(`fill ${X - 12} ${Y - 1} ${Z - 12} ${X + 12} ${Y - 1} ${Z + 12} minecraft:smooth_stone`)
  consola(`fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y + 20} ${Z + 12} minecraft:air`)
  consola(`fill ${X + 6} ${Y + 3} ${Z - 2} ${X + 10} ${Y + 3} ${Z + 2} minecraft:stone`)
  consola(`fillbiome ${X - 12} ${Y - 5} ${Z - 12} ${X + 12} ${Y + 20} ${Z + 12} minecraft:plains`)
  await w(2000)
  consola('effect give Ana_Teste resistance 600 4 true'); consola('effect give Ana_Teste regeneration 600 2 true'); consola('effect give Ana_Teste saturation 600 2 true')
  // ---------- vampiro ao sol do meio-dia, sem nada
  tp(ana, X + 0.5, Y, Z + 0.5); await w(800)
  let i = desde(ana); await w(6000)
  checar('vampiro sem proteção começa a queimar em poucos segundos', barraDesde(ana, i, 'Queimando no sol'))
  // sombra apaga a exposição
  tp(ana, X + 8.5, Y, Z + 0.5); await w(7000)
  // capacete de ferro: só atrasa
  consola('give Ana_Teste iron_helmet'); await w(800); await vestir(ana, 'iron_helmet', 'head')
  tp(ana, X + 0.5, Y, Z + 0.5); await w(800)
  i = desde(ana); await w(5000)
  checar('capacete comum atrasa a queima (5 s sem fogo)', barraDesde(ana, i, 'o capacete atrasa') && !barraDesde(ana, i, 'Queimando'))
  i = desde(ana); await w(9000)
  checar('... mas depois queima, com dano pela metade', barraDesde(ana, i, 'reduz o dano pela metade'))
  // capuz das sombras: protege de verdade
  tp(ana, X + 8.5, Y, Z + 0.5); await w(6000)
  await ana.unequip('head').catch(() => {}); await w(300)
  const capuz = await darMundo(ana, 'capuz_sombrio'); if (capuz) { await ana.equip(capuz, 'head'); await w(400) }
  tp(ana, X + 0.5, Y, Z + 0.5); await w(800)
  i = desde(ana); await w(16000)
  checar('Capuz das Sombras: 16 s ao sol sem queimar', !barraDesde(ana, i, 'Queimando') && barraDesde(ana, i, 'Protegido do sol (capuz'))
  await ana.unequip('head').catch(() => {}); await w(300)
  // sombrinha na mão secundária
  tp(ana, X + 8.5, Y, Z + 0.5); await w(6000)
  const sombrinha = await darMundo(ana, 'sombrinha'); if (sombrinha) { await ana.equip(sombrinha, 'off-hand'); await w(400) }
  tp(ana, X + 0.5, Y, Z + 0.5); await w(800)
  i = desde(ana); await w(8000)
  checar('Sombrinha na mão secundária protege', !barraDesde(ana, i, 'Queimando') && barraDesde(ana, i, 'sombrinha'))
  consola('give Ana_Teste bow'); consola('give Ana_Teste arrow 8'); await w(800)
  i = desde(ana); await segurar(ana, 'bow'); ana.activateItem(); await w(1200); ana.deactivateItem(); await w(800)
  checar('com a sombrinha não dá para atirar com arco', barraDesde(ana, i, 'não dá para atirar'))
  consola('item replace entity Ana_Teste weapon.offhand with air'); await w(500)
  // tempestade protege
  tp(ana, X + 8.5, Y, Z + 0.5); await w(6000)
  consola('weather thunder 9999'); await w(1500)
  tp(ana, X + 0.5, Y, Z + 0.5); await w(800)
  i = desde(ana); await w(7000)
  checar('na tempestade o sol não queima', !barraDesde(ana, i, 'Queimando') && !barraDesde(ana, i, 'Sol: queima'))
  consola('weather clear 99999'); await w(1000)
  // elixir de filtro solar
  consola('effect clear Ana_Teste saturation'); consola('effect give Ana_Teste hunger 3 255 true'); await w(3500)
  const elixir = await darMundo(ana, 'elixir_filtro_solar')
  i = desde(ana); if (elixir) { await ana.equip(elixir, 'hand'); await w(300); ana.activateItem(); await w(2200); ana.deactivateItem() } await w(800)
  checar('elixir de filtro solar ativa a proteção', viu(ana, i, 'Filtro solar ativo'))
  i = desde(ana); await w(7000)
  checar('com o filtro, sem queimar', !barraDesde(ana, i, 'Queimando'))
  // ataduras
  const atad = await darMundo(ana, 'ataduras_mumia')
  i = desde(ana); if (atad) { await ana.equip(atad, 'hand'); await w(300); ana.activateItem(); await w(400); ana.deactivateItem() } await w(1200)
  checar('ataduras de múmia enfaixam e protegem', viu(ana, i, 'Você se enfaixou'))
  // ---------- tritão
  tp(bia, X - 6.5, Y, Z + 0.5); await w(800)
  i = desde(bia); await w(7000)
  const hid = bia.msgs.slice(i).filter(m => m.includes('Hidratação')).map(m => +(m.match(/Hidratação (\d+)%/) || [0, -1])[1])
  checar('tritão em terra: barra de hidratação cai (' + hid.slice(-1) + '%)', hid.length > 0 && hid[hid.length - 1] < 100)
  consola('give Bia_Teste water_bucket'); await w(800)
  await segurar(bia, 'water_bucket')
  i = desde(bia); await bia.lookAt(new Vec3(X - 6.5, Y - 1, Z + 3.5), true); await w(300)
  await bia.activateBlock(bia.blockAt(new Vec3(X - 7, Y - 1, Z + 3))).catch(() => {}); bia.activateItem(); await w(1500)
  checar('balde d\'água em terra: +20%', barraDesde(bia, i, '+20%'))
  consola(`fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y + 1} ${Z + 12} minecraft:air replace minecraft:water`); await w(500)
  consola('give Bia_Teste water_bucket'); await w(1800); await segurar(bia, 'water_bucket'); await w(500)
  i = desde(bia); await bia.activateBlock(bia.blockAt(new Vec3(X - 7, Y - 1, Z + 3))).catch(() => {}); bia.activateItem(); await w(1500)
  checar('segundo balde logo em seguida: recarga de 60 s', barraDesde(bia, i, 'pele ainda está úmida'))
  consola(`fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y + 1} ${Z + 12} minecraft:air replace minecraft:water`); await w(500)
  const cantil = await darMundo(bia, 'cantil_mares')
  i = desde(bia); if (cantil) { await bia.equip(cantil, 'hand'); await bia.lookAt(new Vec3(X - 6.5, Y + 5, Z + 0.5), true); await w(300); bia.activateItem(); await w(300); bia.deactivateItem() } await w(1000)
  checar('cantil novo vem vazio e pede água do mar', barraDesde(bia, i, 'Cantil vazio'))
  // dentro d'água enche (antes, um tempo seco em terra)
  tp(bia, X + 4.5, Y, Z + 8.5); await w(8000)
  consola(`fill ${X - 10} ${Y - 4} ${Z - 3} ${X - 3} ${Y - 4} ${Z - 10} minecraft:smooth_stone`); consola(`fill ${X - 9} ${Y - 3} ${Z - 4} ${X - 4} ${Y - 1} ${Z - 9} minecraft:water`); await w(800)
  i = desde(bia); tp(bia, X - 6.5, Y - 2, Z - 6.5); await w(5000)
  checar('na água a hidratação sobe', barraDesde(bia, i, '↑') || bia.msgs.slice(i).some(m => m.includes('Hidratação 100')))
  // pouca hidratação: lentidão
  consola(`fill ${X - 9} ${Y - 3} ${Z - 4} ${X - 4} ${Y - 1} ${Z - 9} minecraft:air replace minecraft:water`); await w(500)
  tp(bia, X - 6.5, Y, Z + 6.5); await w(800)
  consola('effect give Bia_Teste hunger 3 255 true'); await w(3500)
  const pocao = await darMundo(bia, 'pocao_pele_anfibia')
  i = desde(bia); if (pocao) { await bia.equip(pocao, 'hand'); await w(300); bia.activateItem(); await w(2200); bia.deactivateItem() } await w(800)
  checar('poção de pele anfíbia trava em 100%', viu(bia, i, 'travada em 100%'))
  const ok = res.filter(x => x).length
  console.log(`RESULTADO SOL/ÁGUA: ${ok}/${res.length}`)
  ana.quit(); bia.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
