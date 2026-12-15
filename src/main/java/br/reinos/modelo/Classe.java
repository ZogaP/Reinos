/*
 * Decompiled with CFR 0.152.
 */
package br.reinos.modelo;

import org.bukkit.Material;

public enum Classe {
    GUERREIRO("Guerreiro", "Linha de frente", Material.IRON_SWORD, "Investida", "Grito provocador", "Escudo de ferro"),
    BERSERKER("Berserker", "Dano bruto", Material.IRON_AXE, "F\u00faria", "Giro com machado", "Salto esmagador"),
    PALADINO("Paladino", "Tanque e cura", Material.SHIELD, "Escudo sagrado", "Aura protetora", "Golpe contra mortos-vivos"),
    CAVALEIRO("Cavaleiro", "Combate montado", Material.SADDLE, "Carga", "Chamar o cavalo", "Pisoteio"),
    ARQUEIRO("Arqueiro", "Dano \u00e0 dist\u00e2ncia", Material.BOW, "Chuva de flechas", "Flecha perfurante", "Salto para tr\u00e1s"),
    CACADOR("Ca\u00e7ador", "Pets e rastreio", Material.CROSSBOW, "Lobos de companhia", "Armadilha", "Marcar o inimigo"),
    LADINO("Ladino", "Furtivo", Material.LEATHER_BOOTS, "Invisibilidade curta", "Golpe nas costas", "Arrombar"),
    ASSASSINO("Assassino", "Elimina\u00e7\u00e3o", Material.IRON_SWORD, "Veneno na arma", "Teleporte atr\u00e1s do alvo", "Execu\u00e7\u00e3o"),
    MAGO("Mago", "Controle de \u00e1rea", Material.BLAZE_ROD, "Bola de fogo", "Ra\u00edzes", "Teleporte curto"),
    NECROMANTE("Necromante", "Invoca\u00e7\u00e3o", Material.BONE, "Erguer esqueletos", "Roubar vida", "Servo dos ca\u00eddos"),
    DRUIDA("Druida", "Natureza", Material.OAK_SAPLING, "Abelhas e lobo aliados", "Cura em \u00e1rea", "Crescimento das plantas"),
    XAMA("Xam\u00e3", "Totens", Material.TOTEM_OF_UNDYING, "Totem de cura", "Totem de dano", "Totem de velocidade"),
    CLERIGO("Cl\u00e9rigo", "Suporte", Material.GOLDEN_APPLE, "Cura", "B\u00ean\u00e7\u00e3o de resist\u00eancia", "Sopro de vida"),
    BARDO("Bardo", "Buffs do grupo", Material.NOTE_BLOCK, "Can\u00e7\u00e3o da pressa", "Can\u00e7\u00e3o da for\u00e7a", "Can\u00e7\u00e3o da regenera\u00e7\u00e3o"),
    ALQUIMISTA("Alquimista", "Po\u00e7\u00f5es", Material.BREWING_STAND, "Po\u00e7\u00e3o explosiva", "N\u00e9voa de cura", "Po\u00e7\u00e3o exclusiva"),
    ENGENHEIRO("Engenheiro", "Cerco e defesa", Material.DISPENSER, "Torreta", "Armadilha", "Catapulta");

    public final String nome;
    public final String papel;
    public final Material icone;
    public final String[] habilidades;
    public static final String[] COMANDOS;

    private Classe(String nome, String papel, Material icone, String ... habilidades) {
        this.nome = nome;
        this.papel = papel;
        this.icone = icone;
        this.habilidades = habilidades;
    }

    static {
        COMANDOS = new String[]{"Agachar + clique direito (com algo na m\u00e3o)", "Agachar + F", "Clique direito com uma arma"};
    }
}

