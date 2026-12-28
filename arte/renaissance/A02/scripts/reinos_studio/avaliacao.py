"""Registro manual do que foi visto e onde, e a triagem visual interna. Só entra aqui o que realmente aconteceu em 24/12/2026.
Notas = autoavaliação para triagem; não substituem aprovação humana."""
# silhueta/20, proporção/15, geometria/20, textura/20, identidade racial/15 (o técnico/10 é calculado)
NOTAS = {
 'humano_espada_milicia': (17, 14, 18, 17, 13, 'Simples de propósito; guarda de ferro sem ornamento.'), 'humano_espada_cavaleiro': (18, 14, 18, 18, 14, 'Guarda azul e pomo de bronze dão leitura à distância.'),
 'humano_espada_legado': (19, 14, 19, 18, 15, 'Peça-chave: lâmina larga com canal azul e guarda em asa.'), 'humano_adaga_batedor': (17, 14, 18, 17, 13, 'Curta e legível no tamanho de sprite.'),
 'humano_lanca_vigia': (18, 14, 18, 17, 14, 'Flâmula lateral quebra a haste.'), 'humano_escudo_guarnicao': (18, 14, 18, 18, 14, 'Campo azul e umbo central; verso com alça.'),
 'humano_machado_estandarte': (18, 13, 18, 18, 14, 'Quina do fio corrigida nesta rodada.'), 'humano_martelo_juramento': (18, 13, 18, 18, 14, 'Cabeça pesada; no limite do volume aceitável.'),
 'anao_picareta_martelo_aprendiz': (17, 14, 18, 18, 14, 'Bico em ferro bruto, sem runa.'), 'anao_picareta_martelo_veio': (18, 14, 18, 18, 15, 'Braçadeiras de bronze.'), 'anao_picareta_martelo_forja': (19, 14, 19, 18, 15, 'Runa acesa e bico duplo reforçado.'),
 'anao_picareta_mineiro': (17, 14, 18, 17, 14, 'Ferramenta de trabalho.'), 'anao_machado_quebra_rocha': (17, 14, 17, 17, 14, 'Lâmina de pedra lascada.'), 'anao_martelo_salao': (18, 13, 18, 18, 15, 'Runa frontal grande.'), 'anao_escudo_bastiao': (17, 14, 18, 18, 15, 'Placa retangular com moldura de bronze.'),
 'elfo_arco_galho': (17, 14, 17, 17, 14, 'Galho torto com poucas folhas.'), 'elfo_arco_luar': (18, 14, 18, 18, 14, 'Prata nas pontas, curva dupla.'), 'elfo_arco_madeira_viva': (19, 14, 18, 18, 15, 'Folhas e cristal no punho.'),
 'elfo_adaga_espinho': (17, 14, 17, 17, 14, 'Ponta afiada nesta rodada.'), 'elfo_espada_folha_prata': (19, 14, 18, 18, 15, 'Lâmina em folha com veio verde.'), 'elfo_lanca_alvorada': (18, 14, 17, 18, 15, 'Folha de lança afiada nesta rodada.'), 'elfo_cajado_raiz': (19, 14, 18, 18, 15, 'Raízes seguram o cristal.'),
 'tritao_tridente_pescador': (18, 14, 18, 17, 14, 'Amarração de corda clara.'), 'tritao_tridente_coral': (18, 13, 18, 18, 15, 'Dentes de coral refeitos para não lembrar mão.'), 'tritao_tridente_mares': (19, 14, 19, 18, 15, 'Três farpas e pérola.'),
 'tritao_lanca_baixio': (17, 14, 18, 17, 14, 'Farpa única, haste escura.'), 'tritao_espada_coral': (18, 14, 18, 18, 15, 'Farpas regulares e guarda de coral.'), 'tritao_cajado_correnteza': (19, 14, 18, 18, 15, 'Onda enrolada em torno da pérola.'), 'tritao_escudo_concha': (19, 13, 18, 18, 15, 'Grande; reduzido em primeira pessoa.'),
 'humano_guarda_real': (18, 14, 17, 18, 14, 'Tabardo azul e ombreiras douradas.'), 'anao_forjador': (18, 14, 17, 18, 15, 'Chifres e runa no elmo.'), 'elfo_sentinela': (18, 14, 17, 17, 15, 'Galhada; peitoral repintado nesta rodada para reduzir ruído.'), 'tritao_mares': (18, 14, 17, 17, 15, 'Escamas discretas e barbatanas laterais.'),
 'ent_guardiao': (19, 14, 18, 18, 15, 'Leitura imediata; rosto coberto por musgo.'), 'javali': (18, 14, 18, 17, 13, 'Presas claras; costas simples.'), 'rastejador_cristal': (19, 13, 18, 18, 14, 'Cristais dominam a silhueta; pequeno no jogo.'), 'caracol_musgo': (19, 14, 18, 18, 14, 'Espiral quadrada e cogumelos.'),
 'agricultor': (18, 14, 17, 17, 14, 'Chapéu largo.'), 'lenhador': (18, 14, 17, 17, 14, 'Xadrez refeito para reduzir ruído.'), 'minerador': (18, 14, 17, 18, 15, 'Lamparina acesa.'), 'cacador': (18, 14, 17, 17, 14, 'Capuz e pena.'), 'ferreiro': (18, 14, 17, 18, 14, 'Óculos na testa e avental.'),
 'construtor': (17, 14, 17, 17, 14, 'Colete e cinto de ferramentas.'), 'transportador': (17, 14, 17, 17, 14, 'Mochila só pintada, sem volume.'), 'cultivador_mares': (18, 14, 17, 17, 15, 'Chapéu de concha com algas.')}

ARMAS = [k for k in NOTAS if k.split('_')[0] in ('humano', 'anao', 'elfo', 'tritao') and k not in ('humano_guarda_real', 'anao_forjador', 'elfo_sentinela', 'tritao_mares')]
BLOCKBENCH = {k: 'aberta na interface do Blockbench 5.2.4, girada e revisada' for k in ARMAS}
BLOCKBENCH.update({k: 'peças e elmo abertos na interface do Blockbench 5.2.4 e revisados' for k in ('humano_guarda_real', 'anao_forjador', 'elfo_sentinela', 'tritao_mares')})
BLOCKBENCH.update({'ent_guardiao': 'aberta no Blockbench 5.2.4; atacar e andar reproduzidos (sentido da rotação corrigido)', 'javali': 'aberta no Blockbench 5.2.4; atacar reproduzido', 'rastejador_cristal': 'aberta no Blockbench 5.2.4; andar reproduzido', 'caracol_musgo': 'aberta no Blockbench 5.2.4; recolher reproduzido'})
BLOCKBENCH.update({k: 'chapéu aberto na interface do Blockbench 5.2.4, girado e revisado' for k in ('agricultor', 'lenhador', 'minerador', 'cacador', 'ferreiro', 'construtor', 'transportador', 'cultivador_mares')})
_P1, _P3 = 'primeira pessoa', 'terceira pessoa'
MINECRAFT = {k: ['modelo exposto no mundo', 'sprite na barra', _P1, _P3, 'contextos de moldura e de item caído'] for k in ARMAS}
for k, v in {'elfo_arco_galho': 'puxando', 'elfo_arco_luar': 'puxando', 'elfo_arco_madeira_viva': 'puxando', 'tritao_tridente_mares': 'carregando e caído no chão', 'tritao_escudo_concha': 'bloqueando e em moldura real',
             'humano_escudo_guarnicao': 'bloqueando e em moldura real', 'humano_espada_legado': 'em moldura real'}.items(): MINECRAFT[k].append(v)
MINECRAFT.update({k: ['vestida por um manequim, com elmo 3D'] for k in ('humano_guarda_real', 'anao_forjador', 'elfo_sentinela', 'tritao_mares')})
MINECRAFT.update({k: ['ossos montados em escala real', 'repouso', 'andar', 'atacar'] for k in ('ent_guardiao', 'javali', 'rastejador_cristal')}); MINECRAFT['caracol_musgo'] = ['ossos montados em escala real', 'repouso', 'andar', 'recolher']
MINECRAFT.update({k: ['skin e chapéu em um manequim'] for k in ('agricultor', 'lenhador', 'minerador', 'cacador', 'ferreiro', 'construtor', 'transportador', 'cultivador_mares')})

def nota(k, tecnico):
    """Soma manual + técnico (10, menos 5 por erro e 1 por aviso de coplanaridade)."""
    *v, obs = NOTAS[k]; t = max(0, 10 - 5 * len(tecnico.get('erros', [])) - min(3, tecnico.get('coplanares', 0)))
    return {'silhueta': v[0], 'proporcao': v[1], 'geometria': v[2], 'textura': v[3], 'identidade': v[4], 'tecnico': t, 'total': sum(v) + t, 'observacao': obs}
