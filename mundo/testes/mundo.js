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
  await origem(ana, 'Anão', 'Anã', 29, menuAna)
  const bia = criar('Bia_Teste'); const menuBia = janela(bia, 30000)
  await spawn(bia); await w(1500)
  await origem(bia, 'Goblin', 'Goblin', 14, menuBia)
  await w(3000)
  consola('op Ana_Teste'); consola('gamemode survival Ana_Teste'); consola('gamemode survival Bia_Teste')
  consola('time set 1000'); consola('difficulty easy'); consola('gamerule advance_time false'); consola('gamerule spawn_mobs false'); consola('weather clear 99999')
  // arena: plataforma de grama a 150 de altura
  consola('forceload add 160 160 260 260'); await w(1500)
  consola('fill 170 149 170 250 149 250 minecraft:smooth_stone'); consola('fill 170 150 170 250 160 250 minecraft:air'); await w(1500)
  tp(ana, 200, 150, 200); tp(bia, 205, 150, 200); await w(2500)

  // ---------------- base: gerador, biomas, pack
  let i = await cmd(ana, '/mundo verificar', 500); await esperar(ana, i, 'REINOS Mundo verificar', 15000)
  checar('/mundo verificar sem falhas (' + ultimas(ana, i) + ')', viu(ana, i, 'REINOS Mundo verificar') && !viu(ana, i, 'falhas'))
  checar('Mundo "world" usa o gerador do REINOS Mundo', viu(ana, i, 'world: gerador REINOS Mundo'))
  checar('Recebeu o pack do REINOS Mundo (' + ana.packs.join(', ') + ')', ana.packs.some(u => u.endsWith('REINOS-Mundo-pack.zip')))
  if (ana.packs.some(u => u.endsWith('/REINOS-pack.zip'))) checar('Com o pack do REINOS no ar, o do Mundo vai pela mesma porta', ana.packs.some(u => u.includes(':8164/REINOS-Mundo-pack.zip')))
  else console.log('(servidor de pack do REINOS desligado neste teste: o Mundo usou a porta própria)')
  const coords = {}
  for (const b of ['bosque_prateado', 'pantano_goblin', 'picos_anoes', 'recife_tritao', 'ermos_cinzentos', 'clareira_das_fadas', 'terras_das_criptas']) coords[b] = await localizar(b)
  checar('Os 7 biomas das raças existem no mundo (' + Object.entries(coords).map(([k, v]) => k + (v ? '✓' : '✗')).join(' ') + ')', Object.values(coords).every(v => v))

  // ---------------- itens e magia
  i = await cmd(ana, '/mundo dar varinha_faiscas', 1000)
  checar('/mundo dar entrega a varinha', contar(ana, 'stick') === 1)
  await segurar(ana, 'stick')
  consola('summon minecraft:zombie 200 150 206 {NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}'); await w(1500)
  const zumbi = entidades(ana, 'zombie', 10).find(e => !(e.metadata[0] & 0x20))
  await ana.lookAt(new Vec3(200, 151.2, 206), true); await w(300)
  i = desde(ana); ana.activateItem(); await w(1500)
  checar('Faíscas gastam mana: barra "Mana 88/100" (' + ana.barras.slice(-2).join(' / ') + ')', ana.barras.some(t => t.includes('Mana 88/100')))
  checar('Faíscas acertam e incendeiam o zumbi', zumbi && ((zumbi.metadata[0] & 1) === 1 || zumbi.health < 20 || (zumbi.metadata[9] ?? 20) < 20))
  consola('mundo dar cajado_cura 1 Ana_Teste'); await w(800); await segurarId(ana, 'cajado_cura')
  ana.activateItem(); await w(1500); ana.deactivateItem(); i = desde(ana); ana.activateItem(); await w(300)
  checar('Recarga (cajado de cura, 15 s) impede lançar de novo (' + ultimas(ana, i).slice(0, 120) + ')', await esperar(ana, i, 'Recarregando', 3000))
  consola('kill @e[type=zombie]'); await w(500)

  // PvP: Bia (sem guerra) lança faíscas na Ana
  consola('mundo dar varinha_faiscas 1 Bia_Teste'); await w(800)
  tp(bia, 200, 150, 196, 0, 0); tp(ana, 200, 150, 203); await w(1500)
  await segurar(bia, 'stick'); const vidaAna = ana.health
  await bia.lookAt(ana.entity.position.offset(0, 1.2, 0), true); await w(300); bia.activateItem(); await w(1500)
  checar('Magia de jogador sem guerra não fere outro jogador (vida ' + vidaAna + ' → ' + ana.health + ')', ana.health >= vidaAna)

  // teleporte
  consola('mundo dar grimorio_teleporte 1 Ana_Teste'); await w(800)
  tp(ana, 200, 150, 200, 0, 30); await w(1200)
  await segurar(ana, 'book'); const antes = ana.entity.position.clone()
  await ana.lookAt(new Vec3(200.5, 150, 209.5), true); await w(300); ana.activateItem(); await w(1500)
  checar('Grimório teleporta até o bloco mirado (' + antes.z.toFixed(1) + ' → ' + ana.entity.position.z.toFixed(1) + ')', ana.entity.position.z - antes.z > 4)
  consola('mundo dar varinha_brisa 1 Ana_Teste'); await w(800)
  tp(ana, 200, 150, 200, 0, -20); await w(1200)
  await segurarId(ana, 'varinha_brisa')
  ana.impulsos.length = 0; ana.activateItem(); await w(1800)
  checar('Varinha de Brisa impulsiona o jogador (impulso vertical ' + Math.max(0, ...ana.impulsos).toFixed(2) + ')', ana.impulsos.some(v => v > 0.4))
  await w(2500)
  checar('Sem dano de queda depois da Brisa (vida ' + ana.health + ')', ana.health >= 19.5)

  // ---------------- criaturas
  tp(ana, 200, 150, 200); await w(1500)
  consola('mundo invocar cervo_astral 205 150 205'); await w(2000)
  const cavalo = entidades(ana, 'horse', 8)[0], modelo = entidades(ana, 'item_display', 8)[0]
  checar('Cervo Astral = cavalo invisível + modelo 3D (item_display) junto', cavalo && modelo && (cavalo.metadata[0] & 0x20))
  await w(6000)
  const c2 = entidades(ana, 'horse', 20)[0], m2 = entidades(ana, 'item_display', 20, c2?.position)[0]
  checar('O modelo acompanha o corpo andando (distância ' + (c2 && m2 ? c2.position.distanceTo(m2.position).toFixed(2) : '?') + ')', c2 && m2 && c2.position.distanceTo(m2.position) < 1.5)
  consola('mundo invocar javali 198 150 205'); await w(1500)
  consola('kill @e[type=horse]'); await w(2500)
  const itens = Object.values(ana.entities).filter(e => e.name === 'item' && e.position.distanceTo(new Vec3(200, 150, 205)) < 8)
  checar('Criatura morta deixa os drops próprios (' + itens.length + ' itens no chão)', itens.length >= 1)
  checar('Modelos somem quando o corpo morre', entidades(ana, 'item_display', 12).length === 0)
  consola('kill @e[type=item]'); await w(500)

  // domar e montar o grifo
  consola('kill @e[type=horse]'); await w(500); consola('mundo invocar grifo 200 150 204'); consola('give Ana_Teste minecraft:cod 40'); await w(2000)
  await segurar(ana, 'cod'); let domou = false
  for (let k = 0; k < 30 && !domou; k++) {
    const g = entidades(ana, 'horse', 10).sort((p, q) => p.position.distanceTo(new Vec3(200, 150, 204)) - q.position.distanceTo(new Vec3(200, 150, 204)))[0]; if (!g) break
    i = desde(ana); await clicarEntidade(ana, g); domou = viu(ana, i, 'domou')
  }
  checar('Grifo é domado com bacalhau', domou)
  const grifo = entidades(ana, 'horse', 10).sort((p, q) => p.position.distanceTo(new Vec3(200, 150, 204)) - q.position.distanceTo(new Vec3(200, 150, 204)))[0]
  await ana.equip(ana.inventory.items().find(x => x.name === 'book') || ana.inventory.items()[0], 'hand')
  ana.unequip('hand').catch(() => {}); await w(300)
  if (grifo) { await clicarEntidade(ana, grifo); await w(800) }
  checar('Clique no grifo domado = montar', !!ana.vehicle)
  if (ana.vehicle) {
    const v = ana.vehicle, p0 = v.position.clone()
    await ana.look(0, 0, true)
    for (let k = 0; k < 20; k++) { input(ana, { forward: true }); await w(100) }
    const p1 = v.position.clone()
    checar('W faz o grifo andar (' + p0.distanceTo(p1).toFixed(1) + ' blocos)', p0.distanceTo(p1) > 2)
    for (let k = 0; k < 15; k++) { input(ana, { jump: true }); await w(100) }
    input(ana, {}); await w(300)
    checar('Espaço faz o grifo voar (subiu ' + (v.position.y - p1.y).toFixed(1) + ')', v.position.y - p1.y > 2)
    input(ana, { shift: true }); await w(800); input(ana, {}); await w(3000)
    checar('Shift desmonta e não há dano de queda do grifo (vida ' + ana.health + ')', !(await montado(ana)) && ana.health >= 19.5)
  }
  consola('kill @e[type=horse]'); await w(800)

  // mimic
  tp(ana, 200, 150, 200); await w(1200)
  consola('mundo invocar mimic 200 150 203'); await w(1500)
  const mim = entidades(ana, 'zombie', 6)[0]
  i = desde(ana); if (mim) await clicarEntidade(ana, mim); await w(800)
  checar('Mimic parece baú e acorda ao ser aberto (' + ultimas(ana, i) + ')', viu(ana, i, 'Mimic'))
  consola('kill @e[type=zombie]'); await w(800)

  // duende ladrão
  consola('clear Bia_Teste'); consola('give Bia_Teste minecraft:diamond 5'); consola('give Bia_Teste minecraft:bread 3'); await w(800)
  tp(bia, 210, 150, 210); await w(1200)
  consola('time set 14000'); i = desde(bia); consola('mundo invocar duende_ladrao 211 150 211.8'); await w(500)
  await esperar(bia, i, 'roubou', 30000)
  checar('Duende Ladrão rouba um item da Bia (' + ultimas(bia, i) + ')', viu(bia, i, 'roubou'))
  const tinha = contar(bia, 'diamond') + contar(bia, 'bread')
  consola('kill @e[type=zombie]'); await w(1200)
  tp(bia, 211, 150, 211); await w(800)
  const ladraoDrops = Object.values(bia.entities).filter(e => e.name === 'item' && e.position.distanceTo(bia.entity.position) < 30).length
  consola('execute as Bia_Teste at @s run tp @e[type=item,distance=..40] @s'); await w(2500)
  checar('Matar o duende devolve o item roubado (' + tinha + ' → ' + (contar(bia, 'diamond') + contar(bia, 'bread')) + ', ' + ladraoDrops + ' itens no chão)', contar(bia, 'diamond') + contar(bia, 'bread') > tinha)
  consola('time set 1000')

  // ---------------- plantações
  tp(ana, 200, 150, 200); await w(1000)
  consola('setblock 202 149 202 minecraft:farmland'); consola('mundo dar semente_tomate 2 Ana_Teste'); consola('give Ana_Teste minecraft:bone_meal 6'); await w(1500)
  await segurar(ana, 'paper'); await clicarBlocoEmCima(ana, 202, 149, 202); await w(800)
  const planta = entidades(ana, 'interaction', 6).find(e => e.position.distanceTo(new Vec3(202.5, 150, 202.5)) < 0.6)
  checar('Semente plantada em terra arada vira planta (modelo + caixa de clique)', planta && entidades(ana, 'item_display', 6, new Vec3(202.5, 150.5, 202.5)).length >= 1)
  checar('A semente não plantou trigo vanilla', ana.blockAt(new Vec3(202, 150, 202))?.name === 'air')
  i = desde(ana); if (planta) { await ana.unequip('hand').catch(() => {}); await clicarEntidade(ana, planta) }
  checar('Planta nova avisa quanto falta (' + ultimas(ana, i) + ')', viu(ana, i, 'crescendo'))
  await segurar(ana, 'bone_meal'); for (let k = 0; k < 3 && planta; k++) await clicarEntidade(ana, planta)
  const tomates0 = contar(ana, 'apple'); await ana.unequip('hand').catch(() => {}); if (planta) await clicarEntidade(ana, planta); await w(1200)
  consola('execute as Ana_Teste at @s run tp @e[type=item,distance=..8] @s'); await w(2000)
  checar('Farinha de osso amadurece e o clique colhe tomates (' + tomates0 + ' → ' + contar(ana, 'apple') + ')', contar(ana, 'apple') > tomates0)
  checar('Depois da colheita a planta continua plantada', entidades(ana, 'interaction', 6).some(e => e.position.distanceTo(new Vec3(202.5, 150, 202.5)) < 0.6))
  consola('setblock 202 149 202 minecraft:stone'); await w(11000)
  checar('Sem terra arada, a planta é arrancada sozinha', !entidades(ana, 'interaction', 6).some(e => e.position.distanceTo(new Vec3(202.5, 150, 202.5)) < 0.6))

  // ---------------- móveis
  consola('kill @e[type=item]'); consola('mundo dar cadeira 1 Ana_Teste'); consola('mundo dar cristal_azul 1 Ana_Teste'); consola('mundo dar runa_impulso 1 Ana_Teste'); await w(1200)
  tp(ana, 200, 150, 198, 0, 30); await w(1200)
  const papeis = () => ana.inventory.items().filter(x => x.name === 'paper')
  const segurarMovel = async nome => { for (const it of papeis()) if (JSON.stringify(it.components || it.nbt || '').includes(nome)) { await ana.equip(it, 'hand'); await w(200); return true } return false }
  await segurarMovel('cadeira') || await ana.equip(papeis()[0], 'hand')
  await clicarBlocoEmCima(ana, 200, 149, 201)
  const cad = entidades(ana, 'interaction', 6).find(e => e.position.distanceTo(new Vec3(200.5, 150, 201.5)) < 0.6)
  checar('Cadeira colocada (modelo + caixa de clique) sem bloco vanilla', cad && ana.blockAt(new Vec3(200, 150, 201))?.name === 'air')
  await ana.unequip('hand').catch(() => {})
  if (cad) await clicarEntidade(ana, cad); await w(800)
  checar('Clique direito na cadeira = sentar', await montado(ana))
  input(ana, { shift: true }); await w(600); input(ana, {}); await w(1500)
  checar('Levantar (Shift) remove o assento', !(await montado(ana)) && entidades(ana, 'armor_stand', 5).length === 0)
  if (cad) await baterEntidade(ana, cad); await w(1200)
  checar('Clique esquerdo desmonta a cadeira e devolve o item', !entidades(ana, 'interaction', 6).some(e => e.position.distanceTo(new Vec3(200.5, 150, 201.5)) < 0.6)
    && (ana.inventory.items().some(x => JSON.stringify(x).includes('reinos_mundo:cadeira')) || Object.values(ana.entities).some(e => e.name === 'item' && e.position.distanceTo(new Vec3(200.5, 150, 201.5)) < 2)))
  await segurarMovel('cristal') || (papeis()[0] && await ana.equip(papeis()[0], 'hand'))
  await clicarBlocoEmCima(ana, 202, 149, 201); await w(600)
  checar('Cristal luminoso acende luz no lugar (' + ana.blockAt(new Vec3(202, 150, 201))?.name + ')', ana.blockAt(new Vec3(202, 150, 201))?.name === 'light')
  await segurarMovel('runa') || (papeis()[0] && await ana.equip(papeis()[0], 'hand'))
  await clicarBlocoEmCima(ana, 198, 149, 201); await w(600)
  tp(ana, 198.5, 150, 201.5); await w(1500)
  checar('Pisar na Runa de Impulso dá velocidade', efeito(ana, 'speed'))

  // ---------------- armas
  consola('mundo dar adaga 1 Ana_Teste'); await w(800)
  consola('summon minecraft:zombie 200 150 206 {NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}'); await w(1000)
  tp(ana, 200.5, 150, 204, 0, 0); await w(1200)
  const adaga = ana.inventory.items().find(x => x.name === 'iron_sword'); if (adaga) await ana.equip(adaga, 'hand')
  await w(900); i = desde(ana)
  const z2 = entidades(ana, 'zombie', 8).filter(e => !(e.metadata[0] & 0x20)).sort((p, q) => p.position.distanceTo(new Vec3(200.5, 150, 206.5)) - q.position.distanceTo(new Vec3(200.5, 150, 206.5)))[0]; if (z2) await baterEntidade(ana, z2)
  checar('Adaga pelas costas dá golpe crítico (' + ultimas(ana, i) + ')', viu(ana, i, 'costas'))
  consola('kill @e[type=zombie]')

  // ---------------- criaturas com ossos (partes que se mexem)
  consola('time set 1000'); tp(ana, 230, 150, 230); await w(1500)
  const ossosEsperados = { tigre: 7, cabra: 7, grifo: 9, rastejador_cristal: 10, colosso: 6, sapo_boi: 6 }
  for (const [tipo, n] of Object.entries(ossosEsperados)) {
    consola(`mundo invocar ${tipo} 236 150 236`); await w(2200)
    const ds = entidades(ana, 'item_display', 9, new Vec3(236, 150.5, 236))
    checar(`${tipo}: ${n} partes (achou ${ds.length})`, ds.length === n)
    consola('kill @e[type=!player,type=!item_display,x=236,y=150,z=236,distance=..14]'); await w(1200)
  }
  checar('Partes somem quando a criatura morre', entidades(ana, 'item_display', 9, new Vec3(236, 150.5, 236)).length === 0)
  // a pose muda com o tempo (animação): compara a metadata das partes de um tigre andando
  consola('mundo invocar tigre 206 150 200'); await w(1500)
  const foto = () => entidades(ana, 'item_display', 10, new Vec3(206, 150, 200)).map(e => JSON.stringify(e.metadata)).sort().join('|')
  const f1 = foto(); consola('execute as @e[type=horse,x=206,y=150,z=200,distance=..4] run tp @s ~ ~ ~4'); await w(400)
  let mexeu = false; for (let k = 0; k < 10 && !mexeu; k++) { await w(300); mexeu = foto() !== f1 }
  checar('As partes se mexem (pose muda quando o bicho anda/vira)', mexeu)
  consola('kill @e[type=horse]'); await w(800)

  // ---------------- blocos novos
  consola('mundo dar marmore_elfico 4 Ana_Teste'); consola('mundo dar cristal_bruto 2 Ana_Teste'); await w(1200)
  tp(ana, 200, 150, 197, 0, 40); await w(1500)
  await segurarId(ana, 'marmore_elfico'); await clicarBlocoEmCima(ana, 200, 149, 199); await w(800)
  const props = () => { const b = ana.blockAt(new Vec3(200, 150, 199)); return b ? b.name + JSON.stringify(b.getProperties()) : 'nada' }
  const nosso = () => { const b = ana.blockAt(new Vec3(200, 150, 199)); if (!b || b.name !== 'note_block') return false; const p = b.getProperties(); return p.instrument === 'custom_head' && String(p.note) === '0' }
  checar('Mármore Élfico colocado = note_block custom_head nota 0 (' + props() + ')', nosso())
  consola('setblock 200 149 199 minecraft:gold_block'); await w(400)
  let volta = false; for (let k = 0; k < 30 && !volta; k++) { await w(250); volta = nosso() }
  checar('Trocar o bloco de baixo não estraga o bloco novo (' + props() + ')', volta)
  consola('setblock 200 151 199 minecraft:zombie_head'); await w(6500)
  checar('Cabeça em cima também não estraga (' + props() + ')', nosso())
  consola('setblock 200 151 199 minecraft:air'); await w(500)
  i = desde(ana); await ana.unequip('hand').catch(() => {}); await clicarBlocoEmCima(ana, 200, 150, 199); await w(600)
  checar('Clique direito não afina o bloco (' + props() + ')', nosso())
  consola('gamemode survival Ana_Teste'); await w(300)
  const bl = ana.blockAt(new Vec3(200, 150, 199)); if (bl) { await ana.lookAt(new Vec3(200.5, 150.5, 199.5), true); await ana.dig(bl, true).catch(e => console.log('dig', e.message)) }
  await w(1200); consola('execute as Ana_Teste at @s run tp @e[type=item,distance=..6] @s'); await w(1500)
  checar('Quebrar devolve o Mármore Élfico', ana.inventory.items().some(x => JSON.stringify(x).includes('reinos_mundo:marmore_elfico')) && ana.blockAt(new Vec3(200, 150, 199))?.name === 'air')

  // ---------------- eventos, aviso de bioma e ritual
  i = desde(ana); consola('mundo evento lua'); await w(1500)
  checar('Lua de Sangue: título e tela vermelha (borda virtual)', viu(ana, i, 'Lua de Sangue') && ana.bordas > 0)
  i = desde(ana); consola('mundo evento estrelas'); await w(1500)
  checar('Chuva de Estrelas: título', viu(ana, i, 'Chuva de Estrelas'))
  consola('mundo evento parar')
  if (coords.clareira_das_fadas) {
    const [x, z] = coords.clareira_das_fadas
    i = desde(ana); consola(`forceload add ${x - 16} ${z - 16} ${x + 16} ${z + 16}`); await esperar(ana, i, 'force loaded', 60000); await w(1000)
    i = desde(ana); consola(`execute in minecraft:overworld positioned ${x} 0 ${z} positioned over motion_blocking run tp Ana_Teste ~ ~ ~`)
    await esperar(ana, i, 'Teleported Ana_Teste', 60000); await esperar(ana, i, 'Clareira das Fadas', 12000)
    checar('Entrar na Clareira das Fadas mostra o aviso (' + ultimas(ana, i) + ')', viu(ana, i, 'Clareira das Fadas'))
  }
  if (coords.terras_das_criptas) {
    const [x, z] = coords.terras_das_criptas
    i = desde(ana); consola(`forceload add ${x - 16} ${z - 16} ${x + 16} ${z + 16}`); await esperar(ana, i, 'force loaded', 60000); await w(1000)
    consola(`fill ${x - 3} 200 ${z - 3} ${x + 3} 200 ${z + 3} minecraft:soul_soil`); consola(`fill ${x - 3} 201 ${z - 3} ${x + 3} 205 ${z + 3} minecraft:air`)
    consola('time set 15000'); consola('mundo dar fragmento_filacterio 4 Ana_Teste'); await w(1000)
    i = desde(ana); tp(ana, x + 0.5, 201, z - 1.5, 0, 50); await esperar(ana, i, 'Teleported Ana_Teste', 60000); await w(2500)
    await segurarId(ana, 'fragmento_filacterio'); ana.barras.length = 0
    i = desde(ana); await clicarBlocoEmCima(ana, x, 200, z + 1); await w(8000)
    checar('Ritual nas Terras das Criptas invoca o Rei Lich com barra de chefe (' + ana.barras.slice(-1).join('').slice(0, 80) + ' | ' + ultimas(ana, i).slice(0, 200) + ')', ana.barras.some(t => t.includes('Rei Lich')))
    consola('kill @e[type=evoker]'); consola('kill @e[type=skeleton]'); consola('kill @e[type=vex]')
  }
  consola('time set 1000')

  consola('gamerule spawn_mobs true')
  // ---------------- criaturas nascendo sozinhas (chunks novos geram animais; parte vira criatura do Mundo)
  if (coords.bosque_prateado) {
    const invis = []
    for (const b of ['bosque_prateado', 'clareira_das_fadas']) {
      const [x, z] = coords[b]
      i = desde(ana); consola(`execute in minecraft:overworld positioned ${x + 300} 0 ${z} positioned over motion_blocking run tp Ana_Teste ~ ~ ~`)
      await esperar(ana, i, 'Teleported Ana_Teste', 60000); await w(14000)
      for (const e of Object.values(ana.entities)) if (['horse', 'zombie', 'armadillo', 'bat', 'iron_golem', 'fox', 'parrot', 'frog', 'vex', 'evoker'].includes(e.name) && (e.metadata[0] & 0x20) && !invis.includes(e)) invis.push(e)
    }
    const tipos = {}; for (const e of invis) tipos[e.name] = (tipos[e.name] || 0) + 1
    const comModelo = invis.filter(e => Object.values(ana.entities).some(d => d.name === 'item_display' && d.position.distanceTo(e.position) < 2.5)).length
    checar('Criaturas do Mundo nascem sozinhas em terra nova (' + JSON.stringify(tipos) + ')', invis.length >= 1)
    checar('Toda criatura que nasceu sozinha tem o modelo junto (' + comModelo + '/' + invis.length + ')', invis.length >= 1 && comModelo === invis.length)
  }

  const ok = res.filter(x => x).length
  console.log(`\nRESULTADO: ${ok}/${res.length}`)
  ana.quit(); bia.quit(); await w(500); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
