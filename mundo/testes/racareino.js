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
  await origem(ana, 'Gnomo', 'Gnom', 29, menuAna)
  const bia = criar('Bia_Teste'); const menuBia = janela(bia, 30000)
  await spawn(bia); await w(1500)
  await origem(bia, 'Elfo', 'Elf', 14, menuBia)
  consola('gamemode survival Ana_Teste'); consola('gamemode survival Bia_Teste'); consola('time set 1000'); consola('gamerule advance_time false')
  consola('forceload add 2990 -10 3010 10'); await w(4000)
  tp(ana, 3000.5, 120, 0.5); tp(bia, 3002.5, 120, 0.5); await w(2500)
  let i = desde(ana); ana.chat('/reino fundar Toca Verde'); await esperar(ana, i, 'fundado', 8000)
  checar('Ana (gnoma) funda o reino dos gnomos', viu(ana, i, 'fundado'))
  // Caio: a raça Gnomo já foi escolhida, então fica bloqueada no menu
  const caio = criar('Caio_Teste'); const menuCaio = janela(caio, 30000)
  await spawn(caio); const jan = await menuCaio
  const gnomo = jan.slots.find(it => it && JSON.stringify(it).includes('Gnomo'))
  checar('menu mostra Gnomo bloqueado (já escolhida por Ana)', gnomo && JSON.stringify(gnomo).includes('escolhida') && JSON.stringify(gnomo).includes('Ana_Teste'))
  const elfo = jan.slots.find(it => it && JSON.stringify(it).includes('Elfo') && !JSON.stringify(it).includes('Sombrio'))
  checar('Elfo também bloqueado (Bia escolheu)', elfo && JSON.stringify(elfo).includes('escolhida'))
  let iC = desde(caio); const reaberto = janela(caio, 8000)
  await caio.clickWindow(jan.slots.indexOf(gnomo), 0, 0); await w(1500)
  checar('clicar na raça bloqueada não deixa escolher', viu(caio, iC, 'já foi escolhida'))
  const jan2 = await reaberto.catch(() => caio.currentWindow)
  await origem(caio, 'Anão', 'Anã', 29, jan2)
  const n0 = linhasLog(); consola('data get entity Caio_Teste BukkitValues."reinos:raca"'); await w(1200)
  checar('Caio fica com Anão', logDesde(n0).some(l => l.includes('ANAO')))
  consola('gamemode survival Caio_Teste'); tp(caio, 3004.5, 120, 0.5); await w(2500)
  // Bia (elfa) é convidada e vira gnoma ao entrar
  i = desde(ana); ana.chat('/reino convidar Bia_Teste'); await w(1500)
  i = desde(bia); bia.chat('/reino entrar toca_verde'); await w(1500)
  checar('entrar pede confirmação e avisa que vai virar gnoma', viu(bia, i, 'você vira Gnoma') && viu(bia, i, 'confirmar'))
  i = desde(bia); bia.chat('/reino entrar toca_verde confirmar'); await w(2500)
  checar('ao confirmar, Bia entra e vira gnoma', viu(bia, i, 'Agora você é Gnoma'))
  const n = linhasLog(); consola('data get entity Bia_Teste BukkitValues."reinos:raca"'); await w(1200)
  checar('a raça salva no jogador mudou', logDesde(n).some(l => l.includes('GNOMO')))
  const ok = res.filter(x => x).length
  console.log(`RESULTADO RAÇA POR REINO: ${ok}/${res.length}`)
  ana.quit(); bia.quit(); caio.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
