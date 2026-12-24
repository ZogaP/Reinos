import {Visor} from './visor.js';
const $ = i => document.getElementById(i), RACA = {humano: 'Humano', anao: 'Anão', elfo: 'Elfo', tritao: 'Tritão'};
const COR = {humano: '#4d6480', anao: '#66564a', elfo: '#4f6d55', tritao: '#2c6675'}, TIPO = {pa: 'Pá', lanca: 'Lança', decoracao: 'Decoração', picareta_martelo: 'Picareta'}, limpa = s => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
const MAT = {aco: 'Aço', aco_velho: 'Aço velho', pano_verm: 'Pano vermelho', pano_cru: 'Pano cru', perola: 'Pérola', mare: 'Maré', agua: 'Água', leao: 'Leão'}, mat = m => MAT[m] || cap(m.replaceAll('_', ' '));
const cap = s => s[0].toUpperCase() + s.slice(1), raca = r => RACA[r] || cap(r), tipo = t => TIPO[t] || cap(t), visor = new Visor($('c')); let base = {itens: []}, item, cena, aba = 'Ficha', mapa = {}, par = null, sel = null;
function el(t, a = {}, ...f) { const e = document.createElement(t); for (const k in a) if (a[k] !== undefined) k.startsWith('on') || k in e && k !== 'style' ? e[k] = a[k] : e.setAttribute(k, a[k]); e.append(...f.flat().filter(x => x != null && x !== false)); return e; }
const bt = (txt, fn, a = {}) => el('button', {type: 'button', className: 'bt', onclick: fn, ...a}, txt);
let relogio; function avisa(txt, erro) { $('aviso').textContent = txt; $('aviso').className = erro ? 'erro' : ''; $('aviso').hidden = false; clearTimeout(relogio); relogio = setTimeout(() => $('aviso').hidden = true, erro ? 9000 : 4000); }
async function pede(rota, corpo) {
  let r; try { r = await fetch('/api/' + rota, corpo && {method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(corpo)}); } catch { throw Error('O estúdio foi fechado. Abra de novo o arquivo abrir-estudio.cmd e recarregue a página.'); }
  const d = await r.json(); if (!r.ok) throw Error(d.erro || 'O pedido falhou.'); return d;
}
const tenta = fn => async (...a) => { try { await fn(...a); } catch (e) { avisa(e.message, true); } };

/* ---- estante ---- */
async function recarrega() { base = await pede('itens'); listar(); }
function listar() {
  const q = limpa($('busca').value), ok = i => !q || limpa(i.nome + ' ' + i.id).includes(q), bloco = (t, L, vazio) => [el('h3', {}, t), L.length ? el('div', {className: 'slots'}, L.map(i => el('button', {className: 'slot', type: 'button', title: i.nome, 'aria-label': i.nome, 'aria-pressed': String(sel === i.origem + '/' + i.id), onclick: tenta(() => abrir(i.origem, i.id))}, el('img', {src: i.icone, alt: ''})))) : el('p', {}, vazio)];
  const of = base.itens.filter(i => i.origem === 'oficina' && ok(i)), a2 = base.itens.filter(i => i.origem === 'a02' && ok(i)), g = {}; for (const i of a2) (g[i.raca] ||= []).push(i);
  $('lista').replaceChildren(...bloco('Oficina', of, q ? 'Nada na oficina com esse nome.' : 'Importe um modelo ou leve um item da A02 para a oficina.'), ...Object.entries(g).flatMap(([r, L]) => bloco('A02, ' + raca(r).toLowerCase(), L)));
}

/* ---- palco ---- */
async function abrir(origem, id, v) {
  item = await pede(`item?origem=${origem}&id=${id}${v ? '&v=' + v : ''}`); sel = origem + '/' + id; if (!item.cenas[cena]) cena = 'Modelo'; mapa = {}; par = null; if (origem === 'a02' && aba !== 'Ficha') aba = 'Ficha';
  history.replaceState(null, '', '#' + origem + '/' + id); listar(); palco(); bancada();
}
const lados = () => par ? [{item: par.a, cena}, {item: par.b, cena}] : [{item, cena, troca: Object.keys(mapa).length ? mapa : null}];
function palco(manter) {
  $('vazio').hidden = true; document.querySelector('.palco').style.backgroundColor = COR[item.raca] || '#5c5f73'; $('nome').textContent = item.nome; $('sub').textContent = item.origem === 'a02' ? 'Coleção A02, só leitura' : `Versão ${item.v} de ${item.versoes.length}`;
  $('cenas').replaceChildren(...Object.keys(item.cenas).map(n => bt(n, () => { cena = n; palco(); }, {'aria-pressed': String(n === cena)})));
  $('vistas').replaceChildren(...(item.cenas[cena].fp ? [] : [['Frente', 0, 0], ['Lado', -90, 0], ['Costas', 180, 0], ['Em ângulo', -35, 18]].map(([n, y, p]) => bt(n, () => visor.vista(y, p)))));
  $('mira').hidden = !item.cenas[cena].fp || !!par; $('rotulos').hidden = !par; if (par) $('rotulos').replaceChildren(...['a', 'b'].map(k => el('span', {}, nomeDe(par[k])))); visor.mostrar(lados(), manter);
}
const nomeDe = i => i.origem === 'a02' ? `${i.nome}, A02` : `${i.nome}, versão ${i.v}`;

/* ---- bancada ---- */
function bancada() {
  const abas = {Ficha: ficha, Cores: cores, Versões: versoes, Comparar: comparar};
  $('bancada').replaceChildren(el('div', {className: 'abas'}, Object.keys(abas).map(n => bt(n, () => { if (aba === 'Cores' && Object.keys(mapa).length) { mapa = {}; palco(true); } if (par && n !== 'Comparar') { par = null; palco(); } aba = n; bancada(); }, {'aria-pressed': String(n === aba)}))), el('div', {className: 'folha'}, abas[aba]()));
}
function levar() { return bt('Levar para a oficina', tenta(async () => { const r = await pede('copiar', {id: item.id}); await recarrega(); await abrir('oficina', r.id); avisa('Cópia criada na oficina. A original da A02 continua intacta.'); }), {className: 'bt forte'}); }
function ficha() {
  const t = item.tecnico, itens = [['Tipo', tipo(item.familia)], ['Raça', raca(item.raca)], ['Cubos', t.elementos], ['Faces', t.faces], ['Textura', t.textura + ' px'], ['Cores', t.cores], ['Medidas', item.medidas.map(m => m.toLocaleString('pt-BR')).join(' × ')], ['Identificador', item.id]];
  const linhas = [...t.erros.map(e => el('div', {className: 'estado erro'}, e)), ...t.avisos.map(e => el('div', {className: 'estado alerta'}, e))];
  return [el('section', {}, el('h3', {}, 'Ficha técnica'), el('dl', {}, itens.flatMap(([a, b]) => [el('dt', {}, a), el('dd', {}, String(b))]))), el('section', {}, el('h3', {}, 'Validação'), linhas.length ? linhas : el('div', {className: 'estado'}, 'Sem erros de limite, encaixe, textura ou faces sobrepostas.')),
    el('section', {}, el('h3', {}, 'Editar'), item.origem === 'a02' ? [el('p', {}, 'Para mudar este item, trabalhe numa cópia.'), levar()] : [el('p', {}, item.editando ? 'Há uma edição aberta. Salve no Blockbench com Ctrl+S e traga para cá. Se ele perguntar onde salvar a textura, pode cancelar: ela já vai junto.' : 'O Blockbench abre uma cópia desta versão. Salve com Ctrl+S e traga de volta como versão nova.'), el('div', {className: 'acoes'}, bt('Abrir no Blockbench', tenta(async () => { await pede('blockbench', {id: item.id, v: item.v}); item.editando = true; bancada(); avisa('Abrindo no Blockbench.'); }), {className: item.editando ? 'bt' : 'bt forte'}), item.editando && bt('Trazer de volta', tenta(async () => { const r = await pede('trazer', {id: item.id}); await recarrega(); await abrir('oficina', r.id); avisa(`Versão ${r.v} criada.`); }), {className: 'bt forte'}))]),
    item.origem === 'oficina' && el('section', {}, el('h3', {}, 'Arquivos desta versão'), el('div', {className: 'acoes', style: 'margin-top:0'}, [['icone.png', 'Sprite'], ['textura.png', 'Textura'], ['modelo.json', 'Modelo'], ['fonte.bbmodel', 'Blockbench']].map(([f, n]) => el('a', {href: `/arquivo/oficina/${item.id}/v${item.v}/${f}`, download: `${item.id}_v${item.v}_${f}`}, n))))];
}
function cores() {
  if (item.origem === 'a02') return [el('p', {}, 'Para trocar as cores, trabalhe numa cópia deste item.'), levar()];
  const muda = (de, para) => { if (de === para) delete mapa[de]; else mapa[de] = para; palco(true); }, refaz = () => { const y = document.querySelector('.folha').scrollTop; bancada(); document.querySelector('.folha').scrollTop = y; };
  const tom = c => { const at = mapa[c.cor] || c.cor; return el('label', {className: mapa[c.cor] ? 'mudou' : '', title: `#${at}, ${c.uso} pixels`, style: `background:#${at};--antes:#${c.cor}`}, el('input', {type: 'color', value: '#' + at, 'aria-label': `Trocar #${c.cor}`, oninput: e => { muda(c.cor, e.target.value.slice(1)); e.target.parentElement.style.background = e.target.value; }, onchange: refaz})); };
  const nota = el('input', {placeholder: 'O que mudou (opcional)', 'aria-label': 'Nota da versão', maxLength: 200}), n = Object.keys(mapa).length, P = item.paleta;
  return [el('section', {}, el('h3', {}, 'Materiais'), el('p', {className: 'nota'}, 'Troque um material inteiro pela lista ou clique num tom para mudar só ele.'),
    P.rampas.map(r => el('div', {className: 'rampa'}, el('header', {}, el('b', {}, mat(r.nome)), el('select', {'aria-label': 'Trocar ' + mat(r.nome), onchange: e => { for (const c of r.cores) muda(c.cor, base.rampas[e.target.value][c.tom]); refaz(); }}, Object.keys(base.rampas).map(k => el('option', {value: k, selected: r.cores.every(c => (mapa[c.cor] || c.cor) === base.rampas[k][c.tom])}, mat(k))))), el('div', {className: 'tons'}, r.cores.map(tom)))),
    P.fora.length > 0 && el('div', {className: 'rampa'}, el('header', {}, el('b', {}, 'Fora da paleta do projeto')), el('div', {className: 'tons', style: 'flex-wrap:wrap'}, P.fora.map(c => { const t = tom(c); t.style.flex = '0 0 38px'; return t; })))),
    el('section', {}, nota, el('div', {className: 'acoes'}, bt('Salvar como versão nova', tenta(async () => { const r = await pede('recolorir', {id: item.id, v: item.v, mapa, nota: nota.value}); await recarrega(); await abrir('oficina', r.id); avisa(`Versão ${r.v} criada.`); }), {className: 'bt forte', disabled: !n}), bt('Desfazer trocas', () => { mapa = {}; palco(true); refaz(); }, {disabled: !n})))];
}
function versoes() {
  if (item.origem === 'a02') return [el('p', {}, 'Os itens da A02 não mudam aqui. As versões começam quando você leva uma cópia para a oficina.'), levar()];
  return [el('section', {}, el('h3', {}, 'Versões'), [...item.versoes].reverse().map(v => el('div', {className: 'versao'}, el('img', {src: `/arquivo/oficina/${item.id}/v${v.v}/icone.png`, alt: ''}), el('div', {}, el('b', {}, 'Versão ' + v.v), el('p', {}, v.nota), el('p', {className: 'nota'}, v.data)), v.v === item.v ? el('span', {className: 'nota'}, 'Na tela') : bt('Ver', tenta(() => abrir('oficina', item.id, v.v)))))),
    el('p', {className: 'nota'}, 'Nenhuma versão é apagada ou sobrescrita.')];
}
function comparar() {
  const ops = base.itens.flatMap(i => i.origem === 'a02' ? [['a02/' + i.id + '/0', i.nome + ', A02']] : i.versoes.map(v => [`oficina/${i.id}/${v.v}`, `${i.nome}, versão ${v.v}`])), eu = `${item.origem}/${item.id}/${item.v}`, ant = item.origem === 'oficina' && (item.v > 1 ? `oficina/${item.id}/${item.v - 1}` : `a02/${item.id}/0`);
  const esc = (v, r) => { const s = el('select', {'aria-label': r}, ops.map(([k, n]) => el('option', {value: k}, n))); s.value = v; if (!s.value) s.selectedIndex = 0; return s; }, chave = i => `${i.origem}/${i.id}/${i.v}`;
  const a = esc(par ? chave(par.a) : ant || ops[0][0], 'Primeiro item'), b = esc(par ? chave(par.b) : eu, 'Segundo item'), d = par?.diferencas, tira = (t, L) => L.length > 0 && [el('p', {}, t), el('div', {className: 'cores'}, L.map(c => el('i', {style: 'background:#' + c, title: '#' + c})))];
  const saida = d && el('section', {}, el('h3', {}, 'Diferenças'), el('dl', {}, [['Cubos iguais', d.cubos_iguais], ['Só na esquerda', d.cubos_so_a], ['Só na direita', d.cubos_so_b], ['Medidas à esquerda', par.a.medidas.join(' × ')], ['Medidas à direita', par.b.medidas.join(' × ')]].flatMap(([k, v]) => [el('dt', {}, k), el('dd', {}, String(v).replaceAll('.', ','))])), el('div', {style: 'margin-top:16px'}, tira('Cores só na esquerda', d.cores_so_a), tira('Cores só na direita', d.cores_so_b)));
  return [el('section', {}, el('h3', {}, 'Lado a lado'), el('label', {className: 'campo'}, 'Esquerda', a), el('label', {className: 'campo'}, 'Direita', b), el('div', {className: 'acoes'}, bt('Comparar', tenta(async () => { par = await pede(`comparar?a=${a.value}&b=${b.value}`); if (item.cenas[cena].fp) cena = 'Modelo'; palco(); bancada(); }), {className: 'bt forte'}))), saida];
}

/* ---- janelas ---- */
const dlg = $('dlg'), janela = (t, ...f) => { dlg.replaceChildren(el('h2', {}, t), ...f.flat().filter(Boolean)); if (!dlg.open) dlg.showModal(); }, fecha = (t = 'Fechar') => bt(t, () => dlg.close());
const b64 = f => new Promise((ok, no) => { const r = new FileReader(); r.onload = () => ok(r.result.split(',')[1]); r.onerror = () => no(Error('Não consegui ler o arquivo.')); r.readAsDataURL(f); });
$('b-importar').onclick = () => {
  const arq = el('input', {type: 'file', multiple: true, accept: '.bbmodel,.json,.png'}), nome = el('input', {maxLength: 60}), id = el('input', {maxLength: 48, spellcheck: false}), fam = el('select', {}, base.familias.map(f => el('option', {value: f}, tipo(f)))), rac = el('select', {}, base.racas.map(r => el('option', {value: r}, raca(r)))), falha = el('p', {className: 'falha', role: 'alert'});
  const of = base.itens.filter(i => i.origem === 'oficina'), dest = el('select', {}, el('option', {value: ''}, 'Item novo'), of.map(i => el('option', {value: i.id}, 'Versão nova de ' + i.nome))), campo = (t, c) => el('label', {className: 'campo'}, el('span', {}, t), c), novos = el('div', {}, campo('Nome', nome), campo('Identificador', id), el('div', {className: 'dupla'}, campo('Tipo', fam), campo('Raça', rac)));
  const slug = s => limpa(s).replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '').slice(0, 48); let mexeu = false; id.oninput = () => mexeu = true; nome.oninput = () => { if (!mexeu) id.value = slug(nome.value); }; dest.onchange = () => novos.hidden = !!dest.value; rac.value = 'humano';
  arq.onchange = () => { const f = [...arq.files].find(f => !f.name.endsWith('.png')); if (f && !nome.value) { nome.value = cap(f.name.replace(/\.[^.]+$/, '').replaceAll('_', ' ')); nome.oninput(); } };
  janela('Importar modelo', campo('Um .bbmodel, ou um .json junto com o PNG da textura', arq), of.length > 0 && campo('Guardar como', dest), novos, falha, el('div', {className: 'acoes'}, bt('Importar', async () => {
    falha.textContent = ''; try { const F = [...arq.files], m = F.find(f => /\.(bbmodel|json)$/i.test(f.name)), t = F.find(f => /\.png$/i.test(f.name)); if (!m) throw Error('Escolha o arquivo do modelo.'); const r = await pede('importar', {arquivo: m.name, dados: await b64(m), textura: t && await b64(t), id: id.value, nome: nome.value, familia: fam.value, raca: rac.value, versao_de: dest.value}); dlg.close(); await recarrega(); await abrir('oficina', r.id); avisa(`Importado. ${r.v > 1 ? 'Versão ' + r.v + ' criada.' : ''}`); } catch (e) { falha.textContent = e.message; } }, {className: 'bt forte'}), fecha('Cancelar')));
};
$('b-conflitos').onclick = tenta(async () => {
  const r = await pede('conflitos'), n = r.conflitos.length;
  janela('Conflitos entre pacotes', el('div', {className: 'estado' + (n ? ' erro' : '')}, n ? `${n} arquivos existem em mais de um pacote com conteúdo diferente. No jogo só um deles aparece.` : 'Nenhum arquivo de um pacote esconde o de outro.'), n > 0 && el('div', {className: 'rolo'}, r.conflitos.slice(0, 200).map(c => el('p', {}, el('code', {}, c.arquivo), el('br'), c.pacotes.join(' e ')))), r.avisos.map(a => el('div', {className: 'estado alerta'}, `${a.id}: ${a.motivo}.`)),
    el('h3', {style: 'margin:18px 0 8px'}, 'Pacotes conferidos'), el('dl', {}, Object.entries(r.pacotes).flatMap(([k, v]) => [el('dt', {}, k), el('dd', {}, v + ' arquivos')])), el('div', {className: 'acoes'}, fecha()));
});
$('b-pacote').onclick = () => {
  const of = base.itens.filter(i => i.origem === 'oficina'); if (!of.length) return avisa('A oficina está vazia. Importe um modelo ou leve um item da A02 primeiro.', true);
  const nome = el('input', {value: 'teste', maxLength: 48}), L = of.map(i => ({i, c: el('input', {type: 'checkbox', checked: true, 'aria-label': i.nome}), v: el('select', {'aria-label': 'Versão de ' + i.nome}, [...i.versoes].reverse().map(v => el('option', {value: v.v}, 'Versão ' + v.v)))})), falha = el('p', {className: 'falha', role: 'alert'});
  janela('Montar pacote de texturas', el('p', {}, 'O pacote serve para testar no jogo. Ele não altera o pacote do servidor.'), el('label', {className: 'campo'}, el('span', {}, 'Nome do pacote'), nome), el('div', {className: 'rolo'}, L.map(x => el('div', {className: 'escolha'}, x.c, el('img', {src: x.i.icone, alt: ''}), el('span', {}, x.i.nome), x.v))), falha, el('div', {className: 'acoes'}, bt('Montar pacote', async () => {
    falha.textContent = ''; try { const r = await pede('empacotar', {nome: nome.value, itens: L.filter(x => x.c.checked).map(x => [x.i.id, +x.v.value])});
      janela('Pacote montado', el('p', {}, `Copie o arquivo de ${String(r.kb).replace('.', ',')} KB para a pasta resourcepacks do Minecraft:`), el('p', {}, el('code', {}, r.arquivo)), r.conflitos.length > 0 && el('div', {className: 'estado erro'}, `${r.conflitos.length} arquivos entram em conflito com outro pacote. Veja em Conferir conflitos.`), el('h3', {style: 'margin:16px 0 8px'}, 'Comandos para pegar os itens num mundo de teste'), r.comandos.map(c => el('p', {}, el('code', {}, c))), el('dl', {}, el('dt', {}, 'SHA-1'), el('dd', {}, el('code', {}, r.sha1))), el('div', {className: 'acoes'}, fecha())); } catch (e) { falha.textContent = e.message; } }, {className: 'bt forte'}), fecha('Cancelar')));
};
$('busca').oninput = listar;
tenta(async () => { await recarrega(); if (!visor.gl) avisa('Este navegador está sem WebGL. Ative a aceleração gráfica para ver os modelos em 3D.', true); const [o, i] = location.hash.slice(1).split('/'), ini = base.itens.find(x => x.origem === o && x.id === i) || base.itens[0]; if (ini) await abrir(ini.origem, ini.id); })();
