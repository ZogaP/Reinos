# -*- coding: utf-8 -*-
"""
Catálogo do REINOS Mundo: fonte única para o gerador (modelos, texturas, datapack)
e para o plugin (lê o catalogo.json gerado).

Unidades dos modelos: 1 = 1/16 de bloco. Criaturas centradas em x=8, z=8, pés em y=0,
frente para +z. Limite do formato de modelo: -16..32 em cada eixo; criaturas maiores
usam "escala" (aplicada pelo plugin no ItemDisplay).
"""

NS = "reinos_mundo"

# ---------------------------------------------------------------- materiais (cor base, variação, brilho)
# cada material vira uma célula 8x8 da textura da criatura, com ruído de pixel
MAT = {
    "pelo_marrom": ("#8a5a34", 18), "barriga_clara": ("#d8c3a0", 12), "chifre_estelar": ("#f2e6a6", 14),
    "olho": ("#141414", 0), "olho_brilho": ("#9ff6ff", 10), "pelo_javali": ("#4a3527", 16), "presa": ("#efe8d4", 6),
    "musgo": ("#4f7d2c", 22), "concha": ("#a2734b", 18), "pele_caracol": ("#c9b48a", 10), "cogumelo_vermelho": ("#c83a2f", 12),
    "ponto_branco": ("#f4f0e6", 4), "vagalume_corpo": ("#2b2d1d", 10), "vagalume_luz": ("#d8ff7a", 12), "asa": ("#cfe8ff", 8),
    "ametista": ("#9a5cc6", 24), "ametista_clara": ("#d6a8ff", 16), "bau_madeira": ("#9c6b30", 14), "bau_ferro": ("#5d5d5d", 10),
    "dente": ("#f2efe6", 4), "lingua": ("#b0243a", 10), "pedra": ("#7d7d80", 16), "pedra_escura": ("#55565a", 12),
    "musgo_pedra": ("#5c7a45", 14), "pele_goblin": ("#6f9a3c", 14), "roupa_trapo": ("#6b4a2b", 14), "saco": ("#b59a62", 10),
    "pena_grifo": ("#c79a46", 20), "pena_branca": ("#f0ece0", 8), "bico": ("#e0a830", 8), "pelo_leao": ("#c08a3e", 16),
    "pelo_lobo": ("#5b5f66", 18), "pelo_lobo_claro": ("#a7abb2", 12), "casca": ("#5a4228", 18), "folhas": ("#3f7f2e", 24),
    "folhas_prata": ("#9fc4b8", 18), "osso": ("#e6dfc8", 10), "manto_lich": ("#2a1f3d", 14), "ouro": ("#e6b93c", 14),
    "gema_verde": ("#4dff9a", 10), "sombra": ("#1a1424", 8), "madeira_clara": ("#b58a55", 12), "madeira_escura": ("#5c3d22", 12),
    "tecido_vermelho": ("#a33030", 12), "ferro": ("#c9ccd1", 10), "vela": ("#f2e8c8", 6), "chama": ("#ffcf4a", 10),
    "cristal_azul": ("#5fd3ff", 14), "cristal_rosa": ("#ff7ad9", 14), "cristal_verde": ("#6dff8f", 14),
    "runa": ("#3a3f52", 10), "runa_luz": ("#7fe9ff", 8), "barril": ("#8b5a2b", 14), "aro": ("#4a4a4a", 8),
    "folha_planta": ("#4f9a32", 18), "tomate": ("#e0362c", 10), "milho": ("#f2c94c", 10), "uva": ("#6a2c8f", 12),
    "terra": ("#5a3c22", 10),
}
# materiais que emitem luz no modelo (light_emission 15)
BRILHAM = {"chifre_estelar", "olho_brilho", "vagalume_luz", "ametista_clara", "gema_verde", "chama", "cristal_azul",
           "cristal_rosa", "cristal_verde", "runa_luz"}


def caixa(de, ate, mat, rot=None):
    return {"de": de, "ate": ate, "mat": mat, "rot": rot}


def pernas(x1, x2, z1, z2, larg, alt, mat):
    """Quatro pernas quadradas: x1/x2 = posição x esquerda/direita, z1/z2 = traseira/dianteira."""
    return [caixa([x, 0, z], [x + larg, alt, z + larg], mat) for x in (x1, x2) for z in (z1, z2)]


def olhos(xe, xd, y, z, mat="olho", tam=1):
    return [caixa([xe, y, z], [xe + tam, y + tam, z + 0.2], mat), caixa([xd, y, z], [xd + tam, y + tam, z + 0.2], mat)]


# ---------------------------------------------------------------- criaturas
# base: entidade vanilla invisível que dá corpo, colisão e IA
# comportamento: passivo | neutro | hostil | montaria | chefe ; extras tratados no plugin por "especial"
CRIATURAS = {
    "cervo_astral": dict(escala_base=1.0,         nome="Cervo Astral", base="HORSE", vida=16, comportamento="passivo", especial=["foge", "brilho_noturno"],
        escala=1.0, altura_modelo=0.0, sons="CAMEL",
        drops=[("chifre_estelar", 1, 1, 0.6), ("LEATHER", 0, 2, 1.0), ("MUTTON", 1, 2, 1.0)],
        spawn=dict(biomas=["reinos_mundo:bosque_prateado", "minecraft:forest", "minecraft:birch_forest", "minecraft:old_growth_birch_forest", "minecraft:meadow", "minecraft:plains"],
                   lugar="superficie", hora="qualquer", peso=10, grupo=[1, 3]),
        modelo=[caixa([4, 9, 2], [12, 15, 14], "pelo_marrom"), caixa([5, 9, 3], [11, 10, 13], "barriga_clara"),
                caixa([6, 13, 12], [10, 19, 15], "pelo_marrom"), caixa([5, 18, 14], [11, 23, 20], "pelo_marrom"),
                caixa([6, 18, 19], [10, 21, 22], "barriga_clara"), caixa([7, 15, 1], [9, 17, 2], "barriga_clara"),
                caixa([5, 23, 16], [6, 29, 17], "chifre_estelar"), caixa([10, 23, 16], [11, 29, 17], "chifre_estelar"),
                caixa([3, 26, 16], [6, 27, 17], "chifre_estelar"), caixa([10, 26, 16], [13, 27, 17], "chifre_estelar"),
                caixa([4, 28, 16], [5, 30, 17], "chifre_estelar"), caixa([11, 28, 16], [12, 30, 17], "chifre_estelar")]
               + pernas(4.5, 9.5, 3, 11, 2, 9, "pelo_marrom") + olhos(5, 10, 20, 20)),
    "javali": dict(escala_base=0.75,         nome="Javali Selvagem", base="HORSE", vida=22, comportamento="montaria", especial=["manada", "domavel:CARROT"],
        escala=1.0, sons="HOGLIN", velocidade=0.24, pulo=0.5,
        drops=[("carne_javali", 1, 3, 1.0), ("LEATHER", 1, 2, 1.0)],
        spawn=dict(biomas=["minecraft:forest", "minecraft:dark_forest", "minecraft:taiga", "minecraft:old_growth_pine_taiga", "minecraft:plains", "reinos_mundo:terras_das_criptas"],
                   lugar="superficie", hora="qualquer", peso=8, grupo=[2, 4]),
        modelo=[caixa([3, 6, 2], [13, 15, 15], "pelo_javali"), caixa([5, 14, 4], [11, 17, 13], "pelo_javali"),
                caixa([4, 7, 14], [12, 14, 21], "pelo_javali"), caixa([6, 8, 20], [10, 11, 23], "barriga_clara"),
                caixa([4, 8, 20], [5, 13, 21], "presa"), caixa([11, 8, 20], [12, 13, 21], "presa"),
                caixa([7, 12, 1], [9, 14, 2], "pelo_javali")]
               + pernas(3.5, 9.5, 3, 11, 3, 7, "pelo_javali") + olhos(5, 10, 12, 21)),
    "caracol_musgo": dict(escala_base=1.5,         nome="Caracol Gigante de Musgo", base="ARMADILLO", vida=20, comportamento="passivo", especial=["tosquiavel_cogumelo"],
        escala=1.0, sons="TURTLE",
        drops=[("RED_MUSHROOM", 1, 3, 1.0), ("BROWN_MUSHROOM", 1, 3, 1.0), ("SLIME_BALL", 0, 1, 0.5)],
        spawn=dict(biomas=["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:dark_forest", "reinos_mundo:pantano_goblin", "reinos_mundo:clareira_das_fadas"],
                   lugar="superficie", hora="qualquer", peso=6, grupo=[1, 2]),
        modelo=[caixa([4, 0, 1], [12, 4, 18], "pele_caracol"), caixa([5, 4, 3], [11, 14, 12], "concha"),
                caixa([6, 5, 2], [10, 13, 3], "concha"), caixa([5, 14, 4], [11, 16, 11], "musgo"),
                caixa([6, 16, 5], [8, 19, 7], "cogumelo_vermelho"), caixa([9, 16, 7], [11, 18, 9], "cogumelo_vermelho"),
                caixa([5, 4, 16], [11, 8, 20], "pele_caracol"), caixa([6, 8, 18], [7, 12, 19], "pele_caracol"),
                caixa([9, 8, 18], [10, 12, 19], "pele_caracol"), caixa([6, 11, 18.5], [7, 12, 19.3], "olho"),
                caixa([9, 11, 18.5], [10, 12, 19.3], "olho")]),
    "vagalume_arcano": dict(escala_base=0.5,         nome="Vaga-lume Arcano", base="BAT", vida=4, comportamento="passivo", especial=["capturavel:GLASS_BOTTLE", "luz"],
        escala=0.6, sons="BEE", brilho=15,
        drops=[("GLOWSTONE_DUST", 1, 1, 0.5)],
        spawn=dict(biomas=["minecraft:swamp", "minecraft:mangrove_swamp", "reinos_mundo:pantano_goblin", "reinos_mundo:clareira_das_fadas", "reinos_mundo:bosque_prateado"],
                   lugar="ar", hora="noite", peso=12, grupo=[3, 6]),
        modelo=[caixa([6, 6, 5], [10, 10, 11], "vagalume_corpo"), caixa([6.5, 5, 1], [9.5, 9, 6], "vagalume_luz"),
                caixa([2, 9, 6], [7, 10, 10], "asa"), caixa([9, 9, 6], [14, 10, 10], "asa"),
                caixa([6.5, 7, 11], [9.5, 10, 13], "vagalume_corpo")] + olhos(6.5, 8.5, 8, 13, "olho")),
    "rastejador_cristal": dict(escala_base=0.5,         nome="Rastejador de Cristal", base="ZOMBIE", vida=24, comportamento="hostil", especial=["reflete_flechas", "explode_estilhacos"],
        escala=1.0, sons="SPIDER", dano=4,
        drops=[("AMETHYST_SHARD", 2, 4, 1.0), ("estilhaco_arcano", 0, 1, 0.35)],
        spawn=dict(biomas=["*"], lugar="caverna", hora="qualquer", peso=7, grupo=[1, 2]),
        modelo=[caixa([4, 4, 2], [12, 10, 10], "ametista"), caixa([5, 4, 9], [11, 9, 15], "ametista"),
                caixa([6, 10, 3], [8, 14, 5], "ametista_clara", ("x", -22.5, [7, 10, 4])),
                caixa([9, 10, 5], [11, 15, 7], "ametista_clara", ("z", 22.5, [10, 10, 6])),
                caixa([5, 10, 7], [7, 13, 9], "ametista_clara", ("z", -22.5, [6, 10, 8])),
                caixa([-4, 5, 4], [4, 6, 5], "ametista"), caixa([12, 5, 4], [20, 6, 5], "ametista"),
                caixa([-4, 5, 8], [4, 6, 9], "ametista"), caixa([12, 5, 8], [20, 6, 9], "ametista"),
                caixa([-4, 5, 12], [4, 6, 13], "ametista"), caixa([12, 5, 12], [20, 6, 13], "ametista"),
                caixa([-4, 0, 4], [-3, 5, 5], "ametista"), caixa([19, 0, 4], [20, 5, 5], "ametista"),
                caixa([-4, 0, 12], [-3, 5, 13], "ametista"), caixa([19, 0, 12], [20, 5, 13], "ametista")]
               + olhos(6, 9, 7, 15, "olho_brilho")),
    "mimic": dict(escala_base=0.55,         nome="Mimic", base="ZOMBIE", vida=40, comportamento="hostil", especial=["disfarce_bau"],
        escala=1.0, sons="ZOMBIE", dano=6,
        drops=[("GOLD_INGOT", 1, 3, 1.0), ("fragmento_filacterio", 1, 1, 0.4), ("EMERALD", 1, 4, 0.8)],
        spawn=dict(biomas=["*"], lugar="caverna", hora="qualquer", peso=2, grupo=[1, 1]),
        modelo=[caixa([1, 0, 1], [15, 10, 15], "bau_madeira"), caixa([1, 10, 1], [15, 14, 15], "bau_madeira"),
                caixa([7, 8, 15], [9, 12, 16], "bau_ferro"), caixa([1, 9.5, 1], [15, 10.5, 15], "bau_ferro")],
        # modelo acordado: tampa aberta, dentes e língua
        modelo_acordado=[caixa([1, 0, 1], [15, 10, 15], "bau_madeira"),
                         caixa([1, 10, -2], [15, 14, 12], "bau_madeira", ("x", -45, [8, 10, 1])),
                         caixa([2, 9, 14], [3, 11, 15], "dente"), caixa([5, 9, 14], [6, 11, 15], "dente"),
                         caixa([10, 9, 14], [11, 11, 15], "dente"), caixa([13, 9, 14], [14, 11, 15], "dente"),
                         caixa([5, 6, 8], [11, 9, 18], "lingua"), caixa([3, 11, 10], [5, 13, 11], "olho_brilho"),
                         caixa([11, 11, 10], [13, 13, 11], "olho_brilho")]),
    "gargula": dict(escala_base=0.8,         nome="Gárgula de Vigia", base="ZOMBIE", vida=30, comportamento="hostil", especial=["estatua_de_dia"],
        escala=1.0, sons="PHANTOM", dano=5,
        drops=[("COBBLESTONE", 2, 5, 1.0), ("fragmento_filacterio", 1, 1, 0.25), ("estilhaco_arcano", 0, 1, 0.3)],
        spawn=dict(biomas=["reinos_mundo:terras_das_criptas", "minecraft:dark_forest", "reinos_mundo:picos_anoes", "minecraft:windswept_hills"],
                   lugar="superficie", hora="qualquer", peso=4, grupo=[1, 1]),
        modelo=[caixa([5, 0, 6], [11, 8, 11], "pedra"), caixa([4, 8, 5], [12, 17, 12], "pedra"),
                caixa([5, 17, 7], [11, 23, 13], "pedra_escura"), caixa([6, 22, 7], [7, 26, 8], "pedra_escura"),
                caixa([9, 22, 7], [10, 26, 8], "pedra_escura"), caixa([-4, 10, 6], [4, 20, 7], "pedra", ("y", 22.5, [4, 15, 6])),
                caixa([12, 10, 6], [20, 20, 7], "pedra", ("y", -22.5, [12, 15, 6])), caixa([4, 8, 4], [6, 10, 6], "musgo_pedra"),
                caixa([7, 18, 12.5], [8, 19, 13.2], "olho_brilho"), caixa([8.5, 18, 12.5], [9.5, 19, 13.2], "olho_brilho")]),
    "duende_ladrao": dict(escala_base=0.6,         nome="Duende Ladrão", base="ZOMBIE", vida=10, comportamento="hostil", especial=["rouba_item", "bebe"],
        escala=1.0, sons="PIGLIN", dano=1, velocidade=0.33,
        drops=[("GOLD_NUGGET", 1, 4, 1.0)],
        spawn=dict(biomas=["reinos_mundo:pantano_goblin", "minecraft:swamp", "minecraft:taiga", "minecraft:forest", "minecraft:plains"],
                   lugar="superficie", hora="noite", peso=5, grupo=[2, 4]),
        modelo=[caixa([5, 0, 6], [7, 5, 9], "roupa_trapo"), caixa([9, 0, 6], [11, 5, 9], "roupa_trapo"),
                caixa([4, 5, 5], [12, 12, 10], "roupa_trapo"), caixa([4, 12, 4], [12, 19, 11], "pele_goblin"),
                caixa([1, 14, 7], [4, 17, 8], "pele_goblin"), caixa([12, 14, 7], [15, 17, 8], "pele_goblin"),
                caixa([7, 14, 11], [9, 16, 13], "pele_goblin"), caixa([9, 6, 1], [14, 12, 5], "saco"),
                caixa([2, 6, 6], [4, 11, 8], "pele_goblin"), caixa([12, 6, 6], [14, 11, 8], "pele_goblin")]
               + olhos(5, 9, 16, 11, "olho_brilho")),
    "grifo": dict(escala_base=1.3,         nome="Grifo", base="HORSE", vida=40, comportamento="montaria", especial=["voa", "domavel:COD", "sem_queda"],
        escala=1.6, sons="PARROT", velocidade=0.3, pulo=0.9,
        drops=[("pena_grifo", 1, 3, 1.0)],
        spawn=dict(biomas=["reinos_mundo:picos_anoes", "minecraft:jagged_peaks", "minecraft:stony_peaks", "minecraft:windswept_hills", "minecraft:meadow"],
                   lugar="superficie", hora="dia", peso=3, grupo=[1, 1]),
        modelo=[caixa([3, 7, 1], [13, 15, 14], "pelo_leao"), caixa([4, 13, 11], [12, 22, 17], "pena_grifo"),
                caixa([5, 20, 14], [11, 26, 20], "pena_branca"), caixa([7, 20, 20], [9, 23, 24], "bico"),
                caixa([5, 26, 15], [6, 29, 16], "pena_branca"), caixa([10, 26, 15], [11, 29, 16], "pena_branca"),
                caixa([-9, 14, 4], [3, 15, 14], "pena_grifo", ("z", 22.5, [3, 14, 9])),
                caixa([13, 14, 4], [25, 15, 14], "pena_grifo", ("z", -22.5, [13, 14, 9])),
                caixa([7, 12, -4], [9, 14, 2], "pelo_leao")]
               + pernas(3.5, 9.5, 2, 11, 3, 7, "pelo_leao") + olhos(5.5, 9.5, 23, 20)),
    "lobo_gigante": dict(escala_base=1.0,         nome="Lobo Gigante", base="HORSE", vida=34, comportamento="montaria", especial=["domavel:BONE", "uiva"],
        escala=1.4, sons="WOLF", velocidade=0.34, pulo=0.75,
        drops=[("LEATHER", 1, 3, 1.0), ("BONE", 1, 2, 1.0)],
        spawn=dict(biomas=["minecraft:taiga", "minecraft:snowy_taiga", "minecraft:old_growth_spruce_taiga", "minecraft:grove", "reinos_mundo:terras_das_criptas"],
                   lugar="superficie", hora="noite", peso=4, grupo=[1, 2]),
        modelo=[caixa([4, 8, 1], [12, 16, 13], "pelo_lobo"), caixa([3, 12, 10], [13, 19, 16], "pelo_lobo"),
                caixa([5, 13, 16], [11, 19, 22], "pelo_lobo"), caixa([6, 13, 21], [10, 16, 25], "pelo_lobo_claro"),
                caixa([5, 19, 17], [7, 22, 19], "pelo_lobo"), caixa([9, 19, 17], [11, 22, 19], "pelo_lobo"),
                caixa([7, 12, -6], [9, 14, 1], "pelo_lobo", ("x", 22.5, [8, 13, 1])), caixa([5, 8, 3], [11, 9, 11], "pelo_lobo_claro")]
               + pernas(4.5, 9.5, 2, 10, 2, 8, "pelo_lobo") + olhos(6, 9, 17, 22, "olho_brilho")),
    "ent_guardiao": dict(escala_base=1.15,         nome="Ent Guardião", base="IRON_GOLEM", vida=80, comportamento="neutro", especial=["protege_floresta"],
        escala=1.6, sons="IRON_GOLEM", dano=10,
        drops=[("casca_ent", 1, 2, 1.0), ("OAK_SAPLING", 1, 3, 1.0)],
        spawn=dict(biomas=["reinos_mundo:bosque_prateado", "minecraft:old_growth_birch_forest", "minecraft:dark_forest"],
                   lugar="superficie", hora="qualquer", peso=1, grupo=[1, 1]),
        modelo=[caixa([4, 0, 5], [7, 10, 9], "casca"), caixa([9, 0, 5], [12, 10, 9], "casca"),
                caixa([3, 10, 4], [13, 22, 11], "casca"), caixa([0, 12, 5], [3, 22, 9], "casca"),
                caixa([13, 12, 5], [16, 22, 9], "casca"), caixa([4, 22, 4], [12, 28, 11], "casca"),
                caixa([1, 26, 2], [15, 30, 13], "folhas_prata"), caixa([3, 29, 4], [13, 32, 11], "folhas"),
                caixa([-2, 20, 6], [1, 26, 9], "folhas"), caixa([15, 20, 6], [18, 26, 9], "folhas")]
               + olhos(5.5, 9.5, 24, 11, "gema_verde")),
    "rei_lich": dict(escala_base=1.5,         nome="Rei Lich", base="EVOKER", vida=420, comportamento="chefe", especial=["invoca_mortos", "teleporta", "barra_chefe"],
        escala=1.5, sons="WITHER", dano=9,
        drops=[("coroa_lich", 1, 1, 1.0), ("essencia_arcana", 4, 8, 1.0), ("DIAMOND", 2, 5, 1.0)],
        spawn=dict(biomas=[], lugar="ritual", hora="noite", peso=0, grupo=[1, 1]),
        modelo=[caixa([4, 0, 5], [12, 14, 11], "manto_lich"), caixa([3, 14, 4], [13, 22, 12], "manto_lich"),
                caixa([1, 12, 6], [3, 22, 10], "osso"), caixa([13, 12, 6], [15, 22, 10], "osso"),
                caixa([5, 22, 5], [11, 28, 11], "osso"), caixa([5, 28, 5], [11, 30, 11], "ouro"),
                caixa([5, 30, 5], [6, 32, 6], "ouro"), caixa([10, 30, 5], [11, 32, 6], "ouro"),
                caixa([7.5, 30, 10], [8.5, 32, 11], "ouro"), caixa([14, 6, 8], [15, 30, 9], "madeira_escura"),
                caixa([13, 29, 7], [16, 32, 10], "gema_verde"), caixa([6, 25, 10.6], [7, 26, 11.2], "gema_verde"),
                caixa([9, 25, 10.6], [10, 26, 11.2], "gema_verde")]),
}

# ---------------------------------------------------------------- biomas das raças
# fonte: bioma vanilla de onde vêm relevo, árvores, minérios e cavernas; substitui: biomas vanilla trocados em parte do mundo
BIOMAS = {
    "bosque_prateado": dict(nome="Bosque Prateado", raca="Elfo", fonte="birch_forest",
        substitui=["forest", "birch_forest", "old_growth_birch_forest"],
        cores=dict(grama="#9cc9b0", folhas="#b4d8cf", agua="#5fb8d9", neblina="#cfe9f2", ceu="#9fd2ff", neblina_agua="#2f6f8f"),
        particulas=[("minecraft:end_rod", 0.0009)], musica="minecraft:music.overworld.forest", superficie=None),
    "pantano_goblin": dict(nome="Pântano Goblin", raca="Goblin", fonte="swamp",
        substitui=["swamp", "mangrove_swamp"],
        cores=dict(grama="#5b7a2a", folhas="#4f6b1f", agua="#4c6b1a", neblina="#8a9a5a", ceu="#93a86a", neblina_agua="#2c3a10"),
        particulas=[("minecraft:spore_blossom_air", 0.004)], musica="minecraft:music.overworld.swamp",
        superficie=[("MUD", 0.35), ("MOSS_BLOCK", 0.25)]),
    "picos_anoes": dict(nome="Picos Anões", raca="Anão", fonte="stony_peaks",
        substitui=["stony_peaks", "jagged_peaks", "windswept_hills", "windswept_gravelly_hills"],
        cores=dict(grama="#7d8f6a", folhas="#6f8a5a", agua="#4a6a8a", neblina="#b7bfc9", ceu="#8fa4c2", neblina_agua="#2d3d52"),
        particulas=[("minecraft:white_ash", 0.002)], musica="minecraft:music.overworld.stony_peaks",
        superficie=[("STONE", 0.45), ("ANDESITE", 0.2), ("GRAVEL", 0.1)]),
    "recife_tritao": dict(nome="Recife dos Tritões", raca="Tritão", fonte="warm_ocean",
        substitui=["warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean"],
        cores=dict(grama="#5fcf8f", folhas="#4fbf7f", agua="#29e0d0", neblina="#c0f0f0", ceu="#8fe0ff", neblina_agua="#1fa0b0"),
        particulas=[], musica=None, superficie=[("SAND", 0.85), ("SMOOTH_SANDSTONE", 0.15)], visibilidade_agua=96),
    "ermos_cinzentos": dict(nome="Ermos Cinzentos", raca="Draconiano", fonte="savanna_plateau",
        substitui=["badlands", "wooded_badlands", "eroded_badlands", "savanna_plateau", "windswept_savanna"],
        cores=dict(grama="#8a7a5a", folhas="#7a6a4a", agua="#6a5a4a", neblina="#c98a5a", ceu="#d9845a", neblina_agua="#4a2a1a"),
        particulas=[("minecraft:ash", 0.02), ("minecraft:lava", 0.00002)], musica="minecraft:music.overworld.badlands",
        superficie=[("COARSE_DIRT", 0.35), ("TUFF", 0.2), ("BLACKSTONE", 0.1), ("MAGMA_BLOCK", 0.02)]),
    "clareira_das_fadas": dict(nome="Clareira das Fadas", raca="Fada", fonte="flower_forest",
        substitui=["flower_forest", "meadow", "cherry_grove"],
        cores=dict(grama="#8fe07a", folhas="#f2a6d9", agua="#9fd0ff", neblina="#f6d6f0", ceu="#b9c8ff", neblina_agua="#6a7fd0"),
        particulas=[("minecraft:cherry_leaves", 0.01), ("minecraft:end_rod", 0.0006)], musica="minecraft:music.overworld.cherry_grove",
        superficie=None),
    "terras_das_criptas": dict(nome="Terras das Criptas", raca="Morto-vivo", fonte="dark_forest",
        substitui=["dark_forest", "pale_garden"],
        cores=dict(grama="#5a5a4a", folhas="#4a4a3f", agua="#3a3a4a", neblina="#3a3042", ceu="#5a5068", neblina_agua="#1a1424"),
        particulas=[("minecraft:ash", 0.01), ("minecraft:soul", 0.00015)], musica="minecraft:music.overworld.deep_dark",
        superficie=[("PODZOL", 0.3), ("COARSE_DIRT", 0.25), ("SOUL_SOIL", 0.06)]),
}

# ---------------------------------------------------------------- itens
# tipo: material | magia | arma | comida | semente | movel | bloco_magico | ritual
# icone: desenho procedural do ícone 16x16 (ver gerar.py)
ITENS = {
    # materiais (drops)
    "chifre_estelar": dict(nome="Chifre Estelar", tipo="material", base="BONE", icone=("chifre", "#f2e6a6", "#fff8c8")),
    "carne_javali": dict(nome="Carne de Javali", tipo="comida", base="PORKCHOP", fome=3, saturacao=1.8, icone=("carne", "#c45a4a", "#f0b0a0")),
    "estilhaco_arcano": dict(nome="Estilhaço Arcano", tipo="material", base="AMETHYST_SHARD", icone=("cristal", "#b77cff", "#efd6ff")),
    "fragmento_filacterio": dict(nome="Fragmento de Filactério", tipo="material", base="ECHO_SHARD", icone=("cristal", "#4dff9a", "#c8ffe0")),
    "pena_grifo": dict(nome="Pena de Grifo", tipo="material", base="FEATHER", icone=("pena", "#c79a46", "#f0ece0")),
    "casca_ent": dict(nome="Casca de Ent", tipo="material", base="OAK_LOG", icone=("tora", "#5a4228", "#9fc4b8")),
    "coroa_lich": dict(nome="Coroa do Rei Lich", tipo="material", base="GOLD_INGOT", icone=("coroa", "#e6b93c", "#4dff9a")),
    "essencia_arcana": dict(nome="Essência Arcana", tipo="material", base="GLOWSTONE_DUST", icone=("orbe", "#7f6bff", "#e0d8ff")),
    "fragmento_celeste": dict(nome="Fragmento Celeste", tipo="material", base="AMETHYST_SHARD", icone=("estrela", "#8fd8ff", "#ffffff")),
    "pote_vagalume": dict(nome="Pote de Vaga-lume", tipo="movel", base="GLASS_BOTTLE", luz=13, icone=("pote", "#d8ff7a", "#e8f4ff")),
    # magia
    "varinha_faiscas": dict(nome="Varinha de Faíscas", tipo="magia", base="STICK", mana=12, recarga=0.6, icone=("varinha", "#8b5a2b", "#ff7a2a")),
    "varinha_brisa": dict(nome="Varinha de Brisa", tipo="magia", base="STICK", mana=18, recarga=2.5, icone=("varinha", "#b58a55", "#bff6ff")),
    "cajado_glacial": dict(nome="Cajado Glacial", tipo="magia", base="STICK", mana=30, recarga=6, icone=("cajado", "#d8e8f0", "#6fd6ff")),
    "cajado_cura": dict(nome="Cajado de Cura Natural", tipo="magia", base="STICK", mana=40, recarga=15, icone=("cajado", "#5c3d22", "#6dff8f")),
    "grimorio_teleporte": dict(nome="Grimório de Teleporte", tipo="magia", base="BOOK", mana=35, recarga=8, icone=("livro", "#3a2a6a", "#bf9fff")),
    # armas novas
    "adaga": dict(nome="Adaga", tipo="arma", base="IRON_SWORD", dano=4.5, velocidade=2.6, alcance=2.6, icone=("adaga", "#c9ccd1", "#5c3d22")),
    "alabarda": dict(nome="Alabarda", tipo="arma", base="IRON_SWORD", dano=7.5, velocidade=0.9, alcance=4.5, icone=("alabarda", "#c9ccd1", "#8b5a2b")),
    "martelo_guerra": dict(nome="Martelo de Guerra", tipo="arma", base="IRON_AXE", dano=10, velocidade=0.7, alcance=3.0, icone=("martelo", "#9a9da3", "#5c3d22")),
    "foice": dict(nome="Foice", tipo="arma", base="IRON_HOE", dano=6.5, velocidade=1.0, alcance=3.2, icone=("foice", "#c9ccd1", "#5c3d22")),
    # comida e plantas
    "semente_tomate": dict(nome="Sementes de Tomate", tipo="semente", base="WHEAT_SEEDS", planta="tomate", icone=("sementes", "#c9a86a", "#e0362c")),
    "semente_milho": dict(nome="Sementes de Milho", tipo="semente", base="WHEAT_SEEDS", planta="milho", icone=("sementes", "#c9a86a", "#f2c94c")),
    "semente_uva": dict(nome="Muda de Uva", tipo="semente", base="WHEAT_SEEDS", planta="uva", icone=("sementes", "#7a5a3a", "#6a2c8f")),
    "tomate": dict(nome="Tomate", tipo="comida", base="APPLE", fome=3, saturacao=2.0, icone=("fruta", "#e0362c", "#4f9a32")),
    "milho": dict(nome="Milho", tipo="comida", base="APPLE", fome=3, saturacao=2.4, icone=("milho", "#f2c94c", "#4f9a32")),
    "uva": dict(nome="Cacho de Uva", tipo="comida", base="APPLE", fome=2, saturacao=1.2, icone=("uva", "#6a2c8f", "#4f9a32")),
    "ensopado_javali": dict(nome="Ensopado de Javali", tipo="comida", base="RABBIT_STEW", fome=10, saturacao=12, efeitos=[("STRENGTH", 120, 0), ("REGENERATION", 30, 0)], icone=("tigela", "#8b5a2b", "#c45a4a")),
    "torta_silvestre": dict(nome="Torta de Frutas Silvestres", tipo="comida", base="PUMPKIN_PIE", fome=8, saturacao=6, efeitos=[("HASTE", 180, 0), ("SPEED", 180, 0)], icone=("torta", "#c99a5a", "#a0304a")),
    "vinho_elfico": dict(nome="Vinho Élfico", tipo="comida", base="HONEY_BOTTLE", fome=2, saturacao=2, efeitos=[("RESISTANCE", 120, 0), ("NAUSEA", 6, 0)], icone=("garrafa", "#6a2c8f", "#e8f4ff")),
    "pao_de_milho": dict(nome="Pão de Milho", tipo="comida", base="BREAD", fome=6, saturacao=7, icone=("pao", "#f2c94c", "#c99a5a")),
    # móveis e blocos mágicos
    "cadeira": dict(nome="Cadeira", tipo="movel", base="OAK_STAIRS", modelo="cadeira", sentar=0.45, icone=("cadeira", "#b58a55", "#8b5a2b")),
    "banco": dict(nome="Banco de Taverna", tipo="movel", base="OAK_SLAB", modelo="banco", sentar=0.35, icone=("banco", "#8b5a2b", "#5c3d22")),
    "mesa": dict(nome="Mesa", tipo="movel", base="OAK_PLANKS", modelo="mesa", icone=("mesa", "#b58a55", "#5c3d22")),
    "barril_taverna": dict(nome="Barril de Taverna", tipo="movel", base="BARREL", modelo="barril_taverna", icone=("barril", "#8b5a2b", "#4a4a4a")),
    "lustre": dict(nome="Lustre de Velas", tipo="movel", base="IRON_CHAIN", modelo="lustre", luz=15, teto=True, icone=("lustre", "#4a4a4a", "#ffcf4a")),
    "cristal_azul": dict(nome="Cristal Luminoso Azul", tipo="movel", base="AMETHYST_CLUSTER", modelo="cristal_azul", luz=12, icone=("cristal", "#5fd3ff", "#d8f6ff")),
    "cristal_rosa": dict(nome="Cristal Luminoso Rosa", tipo="movel", base="AMETHYST_CLUSTER", modelo="cristal_rosa", luz=12, icone=("cristal", "#ff7ad9", "#ffe0f6")),
    "cristal_verde": dict(nome="Cristal Luminoso Verde", tipo="movel", base="AMETHYST_CLUSTER", modelo="cristal_verde", luz=12, icone=("cristal", "#6dff8f", "#e0ffe8")),
    "runa_impulso": dict(nome="Runa de Impulso", tipo="movel", base="POLISHED_ANDESITE_SLAB", modelo="runa_impulso", runa="velocidade", luz=6, icone=("runa", "#3a3f52", "#7fe9ff")),
    "runa_salto": dict(nome="Runa de Salto", tipo="movel", base="POLISHED_ANDESITE_SLAB", modelo="runa_salto", runa="salto", luz=6, icone=("runa", "#3a3f52", "#ffd27f")),
}


# ---------------------------------------------------------------- criaturas com ossos (rigs.py) — novas
CRIATURAS.update({
    "raposa_espiritual": dict(sons="FOX", escala_base=0.9, nome="Raposa Espiritual", base="FOX", vida=14, comportamento="passivo", especial=["luz", "foge"],
        escala=1.0, rig="raposa_espiritual", drops=[("essencia_arcana", 1, 1, 0.35)],
        spawn=dict(biomas=["minecraft:snowy_taiga", "minecraft:grove", "minecraft:snowy_plains", "reinos_mundo:bosque_prateado"], lugar="superficie", hora="noite", peso=6, grupo=[1, 2])),
    "tigre": dict(sons="POLAR_BEAR", escala_base=1.0, nome="Tigre-dente-de-sabre", base="HORSE", vida=30, comportamento="montaria", especial=["domavel:BEEF"],
        escala=1.0, rig="tigre", velocidade=0.36, pulo=0.75, drops=[("LEATHER", 1, 3, 1.0), ("BONE", 0, 2, 1.0)],
        spawn=dict(biomas=["minecraft:jungle", "minecraft:sparse_jungle", "minecraft:savanna", "minecraft:bamboo_jungle"], lugar="superficie", hora="qualquer", peso=4, grupo=[1, 1])),
    "cabra": dict(sons="GOAT", escala_base=0.95, nome="Cabra-Montês Blindada", base="HORSE", vida=26, comportamento="montaria", especial=["domavel:WHEAT", "salto_alto"],
        escala=1.0, rig="cabra", velocidade=0.27, pulo=1.15, drops=[("MUTTON", 1, 2, 1.0), ("IRON_NUGGET", 1, 4, 1.0)],
        spawn=dict(biomas=["reinos_mundo:picos_anoes", "minecraft:jagged_peaks", "minecraft:frozen_peaks", "minecraft:snowy_slopes", "minecraft:meadow"], lugar="superficie", hora="qualquer", peso=6, grupo=[1, 3])),
    "coruja": dict(sons="PARROT", escala_base=1.0, nome="Coruja das Neves", base="PARROT", vida=8, comportamento="passivo", especial=["voa"],
        escala=1.0, rig="coruja", drops=[("FEATHER", 1, 3, 1.0)],
        spawn=dict(biomas=["minecraft:snowy_taiga", "minecraft:snowy_plains", "minecraft:grove", "minecraft:taiga", "minecraft:old_growth_spruce_taiga"], lugar="superficie", hora="noite", peso=6, grupo=[1, 2])),
    "fenix": dict(sons="BLAZE", escala_base=1.0, nome="Fênix Filhote", base="PARROT", vida=12, comportamento="passivo", especial=["voa", "luz", "renasce"],
        escala=1.0, rig="fenix", drops=[("pena_fenix", 1, 1, 1.0)],
        spawn=dict(biomas=["reinos_mundo:ermos_cinzentos", "minecraft:savanna_plateau", "minecraft:badlands"], lugar="superficie", hora="dia", peso=2, grupo=[1, 1])),
    "sapo_boi": dict(sons="FROG", escala_base=1.6, nome="Sapo-Boi", base="FROG", vida=18, comportamento="passivo", especial=[],
        escala=1.0, rig="sapo_boi", drops=[("SLIME_BALL", 1, 2, 1.0)],
        spawn=dict(biomas=["minecraft:swamp", "minecraft:mangrove_swamp", "reinos_mundo:pantano_goblin"], lugar="superficie", hora="qualquer", peso=7, grupo=[1, 3])),
    "escaravelho": dict(sons="SILVERFISH", escala_base=0.45, nome="Escaravelho de Areia", base="ZOMBIE", vida=10, comportamento="hostil", especial=[], dano=3, velocidade=0.3,
        escala=1.0, rig="escaravelho", drops=[("GOLD_NUGGET", 1, 3, 1.0), ("estilhaco_arcano", 1, 1, 0.2)],
        spawn=dict(biomas=["minecraft:desert", "minecraft:badlands", "reinos_mundo:ermos_cinzentos"], lugar="superficie", hora="qualquer", peso=6, grupo=[2, 3])),
    "salamandra": dict(sons="STRIDER", escala_base=1.0, nome="Salamandra de Lava", base="HORSE", vida=32, comportamento="montaria", especial=["domavel:MAGMA_CREAM", "imune_fogo", "salto_alto"],
        escala=1.0, rig="salamandra", velocidade=0.3, pulo=0.6, drops=[("MAGMA_CREAM", 1, 2, 1.0)],
        spawn=dict(biomas=["reinos_mundo:ermos_cinzentos", "minecraft:badlands", "minecraft:eroded_badlands"], lugar="superficie", hora="qualquer", peso=3, grupo=[1, 1])),
    "colosso": dict(sons="IRON_GOLEM", escala_base=1.1, nome="Colosso de Bronze", base="IRON_GOLEM", vida=500, comportamento="chefe", especial=["barra_chefe", "pisao", "cacador"], dano=16,
        escala=1.0, rig="colosso", drops=[("coracao_bronze", 1, 1, 1.0), ("COPPER_BLOCK", 4, 8, 1.0), ("DIAMOND", 2, 4, 1.0)],
        spawn=dict(biomas=["reinos_mundo:picos_anoes"], lugar="superficie", hora="qualquer", peso=1, grupo=[1, 1])),
    "cavaleiro": dict(sons="SKELETON", escala_base=1.0, nome="Cavaleiro Sem Cabeça", base="ZOMBIE", vida=60, comportamento="hostil", especial=["mini_chefe"], dano=8, velocidade=0.27,
        escala=1.0, rig="cavaleiro", drops=[("IRON_INGOT", 2, 5, 1.0), ("fragmento_filacterio", 1, 1, 0.5)],
        spawn=dict(biomas=["*"], lugar="superficie", hora="noite", peso=1, grupo=[1, 1])),
    "espectro": dict(sons="VEX", escala_base=2.0, nome="Espectro", base="VEX", vida=24, comportamento="hostil", especial=["flutua"], dano=5,
        escala=1.0, rig="espectro", drops=[("PHANTOM_MEMBRANE", 1, 2, 1.0), ("essencia_arcana", 1, 1, 0.25)],
        spawn=dict(biomas=["reinos_mundo:terras_das_criptas", "minecraft:dark_forest", "minecraft:pale_garden"], lugar="superficie", hora="noite", peso=4, grupo=[1, 2])),
    "verme": dict(sons="SILVERFISH", escala_base=1.3, nome="Verme Escavador", base="ZOMBIE", vida=40, comportamento="hostil", especial=[], dano=7, velocidade=0.2,
        escala=1.0, rig="verme", drops=[("SAND", 2, 6, 1.0), ("estilhaco_arcano", 1, 2, 0.5)],
        spawn=dict(biomas=["minecraft:desert"], lugar="superficie", hora="qualquer", peso=2, grupo=[1, 1])),
})
for k in ("rastejador_cristal", "gargula", "grifo"):
    CRIATURAS[k]["rig"] = k
CRIATURAS["grifo"]["escala"] = 1.0
CRIATURAS["gargula"]["escala"] = 1.0
CRIATURAS["rastejador_cristal"]["escala"] = 1.0
ITENS.update({
    "pena_fenix": dict(nome="Pena de Fênix", tipo="material", base="FEATHER", icone=("pena", "#ff7a1a", "#ffe066")),
    "coracao_bronze": dict(nome="Coração de Bronze", tipo="material", base="COPPER_INGOT", icone=("orbe", "#b0783e", "#5ff2ff")),
})

# móveis e plantas: modelos de cubos (mesma convenção das criaturas, centro x=8 z=8)
MOVEIS = {
    "cadeira": [caixa([3, 7, 3], [13, 9, 13], "madeira_clara"), caixa([3, 9, 3], [13, 20, 5], "madeira_clara"),
                caixa([3, 0, 3], [5, 7, 5], "madeira_escura"), caixa([11, 0, 3], [13, 7, 5], "madeira_escura"),
                caixa([3, 0, 11], [5, 7, 13], "madeira_escura"), caixa([11, 0, 11], [13, 7, 13], "madeira_escura"),
                caixa([4, 9, 5], [12, 10, 12], "tecido_vermelho")],
    "banco": [caixa([-6, 5, 4], [22, 8, 12], "madeira_escura"), caixa([-5, 0, 5], [-2, 5, 11], "madeira_escura"),
              caixa([18, 0, 5], [21, 5, 11], "madeira_escura")],
    "mesa": [caixa([0, 13, 0], [16, 16, 16], "madeira_clara"), caixa([1, 0, 1], [3, 13, 3], "madeira_escura"),
             caixa([13, 0, 1], [15, 13, 3], "madeira_escura"), caixa([1, 0, 13], [3, 13, 15], "madeira_escura"),
             caixa([13, 0, 13], [15, 13, 15], "madeira_escura")],
    "barril_taverna": [caixa([2, 0, 2], [14, 15, 14], "barril"), caixa([1.5, 2, 1.5], [14.5, 3, 14.5], "aro"),
                       caixa([1.5, 12, 1.5], [14.5, 13, 14.5], "aro"), caixa([7, 6, 14], [9, 8, 16], "madeira_escura")],
    "lustre": [caixa([7.5, 8, 7.5], [8.5, 16, 8.5], "aro"), caixa([1, 6, 7], [15, 7, 9], "aro"), caixa([7, 6, 1], [9, 7, 15], "aro"),
               caixa([1, 7, 7], [3, 10, 9], "vela"), caixa([13, 7, 7], [15, 10, 9], "vela"), caixa([7, 7, 1], [9, 10, 3], "vela"),
               caixa([7, 7, 13], [9, 10, 15], "vela"), caixa([1.5, 10, 7.5], [2.5, 11.5, 8.5], "chama"),
               caixa([13.5, 10, 7.5], [14.5, 11.5, 8.5], "chama"), caixa([7.5, 10, 1.5], [8.5, 11.5, 2.5], "chama"),
               caixa([7.5, 10, 13.5], [8.5, 11.5, 14.5], "chama")],
    "runa_impulso": [caixa([0, 0, 0], [16, 2, 16], "runa"), caixa([3, 2, 7], [13, 2.4, 9], "runa_luz"),
                     caixa([9, 2, 4], [11, 2.4, 12], "runa_luz", ("y", 45, [10, 2, 8]))],
    "runa_salto": [caixa([0, 0, 0], [16, 2, 16], "runa"), caixa([7, 2, 3], [9, 2.4, 13], "runa_luz"),
                   caixa([4, 2, 9], [12, 2.4, 11], "runa_luz")],
}
for cor in ("azul", "rosa", "verde"):
    m = "cristal_" + cor
    MOVEIS[m] = [caixa([6, 0, 6], [10, 12, 10], m), caixa([3, 0, 4], [6, 7, 7], m, ("z", 22.5, [4.5, 0, 5.5])),
                 caixa([10, 0, 9], [13, 8, 12], m, ("z", -22.5, [11.5, 0, 10.5])), caixa([8, 0, 2], [10, 5, 4], m)]

# plantações: 3 estágios cada
PLANTAS = {
    "tomate": dict(fruto="tomate", semente="semente_tomate", minutos=18, rende=[2, 4],
                   estagios=[[caixa([7, 0, 7], [9, 5, 9], "folha_planta")],
                             [caixa([7, 0, 7], [9, 11, 9], "folha_planta"), caixa([4, 6, 7], [12, 8, 9], "folha_planta")],
                             [caixa([7, 0, 7], [9, 14, 9], "folha_planta"), caixa([4, 6, 7], [12, 8, 9], "folha_planta"),
                              caixa([3, 8, 6], [6, 11, 9], "tomate"), caixa([10, 9, 7], [13, 12, 10], "tomate"), caixa([7, 11, 9], [10, 14, 12], "tomate")]]),
    "milho": dict(fruto="milho", semente="semente_milho", minutos=22, rende=[2, 3],
                  estagios=[[caixa([7, 0, 7], [9, 6, 9], "folha_planta")],
                            [caixa([7, 0, 7], [9, 16, 9], "folha_planta"), caixa([3, 8, 7], [13, 9, 9], "folha_planta")],
                            [caixa([7, 0, 7], [9, 26, 9], "folha_planta"), caixa([3, 8, 7], [13, 9, 9], "folha_planta"),
                             caixa([9, 12, 7], [12, 20, 10], "milho"), caixa([4, 14, 7], [7, 21, 10], "milho")]]),
    "uva": dict(fruto="uva", semente="semente_uva", minutos=26, rende=[1, 3],
                estagios=[[caixa([7, 0, 7], [9, 8, 9], "madeira_escura")],
                          [caixa([7, 0, 7], [9, 16, 9], "madeira_escura"), caixa([3, 14, 6], [13, 16, 10], "folha_planta")],
                          [caixa([7, 0, 7], [9, 16, 9], "madeira_escura"), caixa([3, 14, 6], [13, 16, 10], "folha_planta"),
                           caixa([4, 9, 7], [7, 14, 10], "uva"), caixa([10, 8, 7], [13, 14, 10], "uva")]]),
}

# receitas: forma (3 linhas) + legenda; símbolo -> material vanilla ou id do catálogo (minúsculo)
RECEITAS = {
    "varinha_faiscas": (["  B", " S ", "S  "], {"B": "BLAZE_POWDER", "S": "STICK"}),
    "varinha_brisa": (["  P", " S ", "S  "], {"P": "pena_grifo", "S": "STICK"}),
    "cajado_glacial": ([" G ", " S ", " S "], {"G": "estilhaco_arcano", "S": "PACKED_ICE"}),
    "cajado_cura": ([" G ", " S ", " S "], {"G": "essencia_arcana", "S": "casca_ent"}),
    "grimorio_teleporte": (["EEE", "EBE", "EEE"], {"E": "ENDER_PEARL", "B": "BOOK"}),
    "adaga": (["  I", " I ", "S  "], {"I": "IRON_INGOT", "S": "STICK"}),
    "alabarda": ([" II", " SI", "S  "], {"I": "IRON_INGOT", "S": "STICK"}),
    "martelo_guerra": (["III", "ISI", " S "], {"I": "IRON_BLOCK", "S": "STICK"}),
    "foice": (["II ", "  S", "  S"], {"I": "IRON_INGOT", "S": "STICK"}),
    "cadeira": (["P  ", "PPP", "S S"], {"P": "OAK_PLANKS", "S": "STICK"}),
    "banco": (["   ", "PPP", "S S"], {"P": "SPRUCE_PLANKS", "S": "STICK"}),
    "mesa": (["PPP", "S S", "S S"], {"P": "OAK_PLANKS", "S": "STICK"}),
    "barril_taverna": ([" I ", "PBP", " I "], {"I": "IRON_NUGGET", "P": "OAK_PLANKS", "B": "BARREL"}),
    "lustre": ([" C ", "TTT", "III"], {"C": "IRON_CHAIN", "T": "TORCH", "I": "IRON_NUGGET"}),
    "cristal_azul": ([" A ", "AGA", " A "], {"A": "AMETHYST_SHARD", "G": "LIGHT_BLUE_DYE"}),
    "cristal_rosa": ([" A ", "AGA", " A "], {"A": "AMETHYST_SHARD", "G": "PINK_DYE"}),
    "cristal_verde": ([" A ", "AGA", " A "], {"A": "AMETHYST_SHARD", "G": "LIME_DYE"}),
    "runa_impulso": (["   ", "ESE", "AAA"], {"E": "estilhaco_arcano", "S": "SUGAR", "A": "POLISHED_ANDESITE"}),
    "runa_salto": (["   ", "ESE", "AAA"], {"E": "estilhaco_arcano", "S": "SLIME_BALL", "A": "POLISHED_ANDESITE"}),
    "ensopado_javali": (["   ", "CTB", " W "], {"C": "carne_javali", "T": "tomate", "B": "CARROT", "W": "BOWL"}),
    "torta_silvestre": (["   ", "USU", " E "], {"U": "uva", "S": "SUGAR", "E": "EGG"}),
    "vinho_elfico": (["   ", "UUU", " G "], {"U": "uva", "G": "GLASS_BOTTLE"}),
    "pao_de_milho": (["   ", "MMM", "   "], {"M": "milho"}),
    "essencia_arcana": (["FF ", "FF ", "   "], {"F": "fragmento_celeste"}),
}

# ---------------------------------------------------------------- flor de lua (decoração que brilha)
MAT.update({"caule_lua": ("#3f6b4a", 10), "petala_lua": ("#dff4ff", 8), "miolo_lua": ("#9fe8ff", 6)})
BRILHAM.update({"petala_lua", "miolo_lua"})
MOVEIS["flor_de_lua"] = [caixa([7.5, 0, 7.5], [8.5, 9, 8.5], "caule_lua"), caixa([5, 3, 7.5], [7.5, 4, 8.5], "caule_lua"),
                         caixa([5, 9, 5], [11, 10, 11], "petala_lua"), caixa([6, 10, 6], [10, 12, 10], "petala_lua"),
                         caixa([7, 12, 7], [9, 13, 9], "miolo_lua"), caixa([4, 9, 7], [5, 11, 9], "petala_lua"),
                         caixa([11, 9, 7], [12, 11, 9], "petala_lua"), caixa([7, 9, 4], [9, 11, 5], "petala_lua"), caixa([7, 9, 11], [9, 11, 12], "petala_lua")]
ITENS["flor_de_lua"] = dict(nome="Flor de Lua", tipo="movel", base="PAPER", modelo="flor_de_lua", luz=9, icone=("cristal", "#dff4ff", "#9fe8ff"))
RECEITAS["flor_de_lua"] = (["   ", " G ", " F "], {"G": "GLOWSTONE_DUST", "F": "LILY_OF_THE_VALLEY"})

# ---------------------------------------------------------------- sol e hidratação (usados pelas regras de raça do REINOS)
ITENS.update({
    "capuz_sombrio": dict(nome="Capuz das Sombras", tipo="equipamento", base="LEATHER_HELMET", tingir="#2b2238", icone=("capuz", "#3a2d52", "#7f6bff"),
                          descricao="Bloqueia o sol por completo (vampiros, mortos-vivos e elfos sombrios)"),
    "sombrinha": dict(nome="Sombrinha Mágica", tipo="ferramenta", base="PAPER", icone=("sombrinha", "#1c1626", "#c9a14a"),
                      descricao="Na mão secundária: protege do sol. Ocupa o lugar do escudo e impede arcos"),
    "ataduras_mumia": dict(nome="Ataduras de Múmia", tipo="ferramenta", base="PAPER", icone=("faixas", "#e8dcc0", "#a8946a"),
                           descricao="Clique direito: enfaixa o corpo e protege do sol por 20 minutos. Só múmias fazem"),
    "po_de_fada": dict(nome="Pó de Fada", tipo="material", base="GLOWSTONE_DUST", icone=("po", "#ff9fe0", "#fff0ff"),
                       descricao="Ingrediente de toda magia. Só fadas fazem"),
    "cinzas_vampiro": dict(nome="Cinzas de Vampiro", tipo="material", base="GUNPOWDER", icone=("po", "#4a4448", "#a03040"),
                           descricao="Restos de quem queimou no sol. Raras"),
    "elixir_filtro_solar": dict(nome="Elixir de Filtro Solar", tipo="comida", base="HONEY_BOTTLE", fome=0, saturacao=0, efeitos=[], icone=("garrafa", "#ffcf4a", "#fff3c0"),
                                descricao="Imune ao sol por 6 minutos"),
    "elixir_filtro_forte": dict(nome="Elixir de Filtro Solar Forte", tipo="comida", base="HONEY_BOTTLE", fome=0, saturacao=0, efeitos=[], icone=("garrafa", "#a03040", "#ffcf4a"),
                                descricao="Imune ao sol por 20 minutos (um dia inteiro)"),
    "cantil_mares": dict(nome="Cantil das Marés", tipo="ferramenta", base="PAPER", icone=("cantil", "#2fa8a0", "#c9e8f0"),
                         descricao="3 goles: cada um devolve 50% de hidratação. Encha no mar ou num rio"),
    "peitoral_escamas": dict(nome="Peitoral de Escamas de Tritão", tipo="equipamento", base="CHAINMAIL_CHESTPLATE", icone=("peitoral", "#2fa8a0", "#7fe9ff"),
                             descricao="Tritões perdem metade da hidratação em terra"),
    "pocao_pele_anfibia": dict(nome="Poção de Pele Anfíbia", tipo="comida", base="HONEY_BOTTLE", fome=0, saturacao=0, efeitos=[], icone=("garrafa", "#2fa8a0", "#d8fff4"),
                               descricao="Hidratação travada em 100% por 8 minutos"),
})
RECEITAS.update({
    "capuz_sombrio": (["LML", "L L", "   "], {"L": "LEATHER", "M": "PHANTOM_MEMBRANE"}),
    "sombrinha": (["WWW", " S ", " S "], {"W": "BLACK_WOOL", "S": "STICK"}),
    "ataduras_mumia": (["PSP", "SPS", "PSP"], {"P": "PAPER", "S": "STRING"}, 2),
    "po_de_fada": (["GPG", " S ", "   "], {"G": "GLOWSTONE_DUST", "P": "PINK_PETALS", "S": "SUGAR"}, 4),
    "elixir_filtro_solar": ([" F ", "PBP", "   "], {"F": "flor_de_lua", "P": "po_de_fada", "B": "GLASS_BOTTLE"}),
    "elixir_filtro_forte": ([" F ", "PBP", " C "], {"F": "flor_de_lua", "P": "po_de_fada", "B": "GLASS_BOTTLE", "C": "cinzas_vampiro"}),
    "cantil_mares": ([" M ", "PGP", " P "], {"M": "PHANTOM_MEMBRANE", "P": "PRISMARINE_SHARD", "G": "GLASS_BOTTLE"}),
    "peitoral_escamas": (["P P", "PTP", "PCP"], {"P": "PRISMARINE_SHARD", "T": "TURTLE_SCUTE", "C": "PRISMARINE_CRYSTALS"}),
    "pocao_pele_anfibia": ([" K ", "CBC", " U "], {"K": "KELP", "C": "PRISMARINE_CRYSTALS", "B": "GLASS_BOTTLE", "U": "PUFFERFISH"}),
})
