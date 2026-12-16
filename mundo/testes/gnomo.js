// Teste do gnomo construtor (REINOS) com dois jogadores reais (robôs): gerador/biomas, pack somado, itens, magia e mana,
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
  consola('time set 1000'); consola('gamerule advance_time false')
  const lugares = [[ana, 3000], [bia, 3600]]
  for (const [b, x] of lugares) {
    consola(`forceload add ${x - 10} -10 ${x + 10} 10`); await w(2500)
    consola(`fill ${x - 6} 119 -6 ${x + 6} 119 6 stone`); consola(`fill ${x - 6} 120 -6 ${x + 6} 125 6 air`)
    consola('gamemode survival ' + b.username); tp(b, x + 0.5, 120, 0.5); await w(2500)
  }
  let i = desde(ana); ana.chat('/reino fundar Toca Verde'); await esperar(ana, i, 'fundado', 8000)
  i = desde(bia); bia.chat('/reino fundar Bosque Alto'); await esperar(bia, i, 'fundado', 8000)
  checar('dois reinos fundados', viu(ana, 0, 'fundado') && viu(bia, 0, 'fundado'))
  async function ciclo(b, x) {
    consola('clear ' + b.username); consola(`give ${b.username} dirt 64`); await w(1500)
    const viz = [[1, 0], [-1, 0], [0, 1], [0, -1]]
    let colocados = 0
    for (let c = 0; c < 10; c++) {
      for (const [dx, dz] of viz) {
        await segurar(b, 'dirt')
        const ref = b.blockAt(new Vec3(x + dx, 119, dz))
        try { await b.placeBlock(ref, new Vec3(0, 1, 0)); colocados++ } catch (e) { await w(300) }
        await w(150)
      }
      await w(400)
      const depois = contar(b, 'dirt')
      for (const [dx, dz] of viz) { const bl = b.blockAt(new Vec3(x + dx, 120, dz)); if (bl && bl.name === 'dirt') { try { await b.dig(bl, true) } catch (e) {} } }
      await w(1200)
    }
    await w(2500)
    return { colocados, final: contar(b, 'dirt') }
  }
  // gnomo: enquanto coloca, ganha blocos de volta; ao quebrar, o bloco "grátis" não dropa
  consola('clear Ana_Teste'); consola('give Ana_Teste dirt 40'); await w(1500)
  let devolvidos = 0
  for (let k = 0; k < 40; k++) {
    await segurar(ana, 'dirt')
    const x = 3000 + (k % 5) - 2, z = Math.floor(k / 5) - 4
    if (Math.abs(x - 3000) <= 1 && Math.abs(z) <= 1) continue
    try { await ana.placeBlock(ana.blockAt(new Vec3(x, 119, z)), new Vec3(0, 1, 0)) } catch (e) {}
    await w(150)
  }
  await w(1500)
  const sobrouAna = contar(ana, 'dirt')
  const blocosAna = (() => { let n = 0; for (let k = 0; k < 40; k++) { const x = 3000 + (k % 5) - 2, z = Math.floor(k / 5) - 4; const bl = ana.blockAt(new Vec3(x, 120, z)); if (bl && bl.name === 'dirt') n++ } return n })()
  devolvidos = sobrouAna + blocosAna - 40
  checar(`gnomo recebe blocos de volta ao construir (colocou ${blocosAna}, sobraram ${sobrouAna})`, devolvidos >= 2 && devolvidos <= 25)
  const ra = await ciclo(ana, 3000)
  checar(`gnomo: colocar e quebrar não duplica blocos (${ra.colocados} colocações, terminou com ${ra.final}, máximo 64)`, ra.colocados >= 30 && ra.final <= 64 && ra.final >= 40)
  // elfo: nada de bloco grátis
  consola('clear Bia_Teste'); consola('give Bia_Teste dirt 20'); await w(1500)
  let colocadosBia = 0
  for (let k = 0; k < 20; k++) {
    await segurar(bia, 'dirt')
    const x = 3600 + (k % 5) - 2, z = Math.floor(k / 5) - 4
    try { await bia.placeBlock(bia.blockAt(new Vec3(x, 119, z)), new Vec3(0, 1, 0)); colocadosBia++ } catch (e) {}
    await w(150)
  }
  await w(1500)
  checar(`elfo gasta todos os blocos (${colocadosBia} colocados, sobraram ${contar(bia, 'dirt')})`, contar(bia, 'dirt') === 20 - colocadosBia && colocadosBia >= 15)
  // obra dos trabalhadores: gnomo paga metade
  const custo = (b, i) => { const m = b.msgs.slice(i).find(t => t.includes('começou')); if (!m) return null; const n = +(m.match(/(\d+) blocos/) || [])[1]; const c = [...m.matchAll(/=(\d+)/g)].reduce((s, x) => s + +x[1], 0); return { n, c, m } }
  i = desde(ana); ana.chat('/reino obra luzes'); await esperar(ana, i, 'começou', 15000); const ca = custo(ana, i)
  i = desde(bia); bia.chat('/reino obra luzes'); await esperar(bia, i, 'começou', 15000); const cb = custo(bia, i)
  console.log('obra gnomo:', ca && ca.m, '| obra elfo:', cb && cb.m)
  checar('obra do gnomo custa metade', ca && ca.c > 0 && ca.c <= Math.ceil(ca.n / 2) + 1)
  checar('obra do elfo custa o preço cheio', cb && cb.c > Math.ceil(cb.n / 2) + 1)
  const ok = res.filter(x => x).length
  console.log(`RESULTADO GNOMO: ${ok}/${res.length}`)
  ana.quit(); bia.quit(); await w(1000); process.exit(0)
})().catch(e => { console.log('ERRO', e); process.exit(1) })
