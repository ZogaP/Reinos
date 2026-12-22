package br.reinos.modelo;

import org.bukkit.Material;

public enum Classe {
   GUERREIRO("Guerreiro", "Linha de frente", Material.IRON_SWORD, "Investida", "Grito provocador", "Escudo de ferro"),
   BERSERKER("Berserker", "Dano bruto", Material.IRON_AXE, "Fúria", "Giro com machado", "Salto esmagador"),
   PALADINO("Paladino", "Tanque e cura", Material.SHIELD, "Escudo sagrado", "Aura protetora", "Golpe contra mortos-vivos"),
   CAVALEIRO("Cavaleiro", "Combate montado", Material.SADDLE, "Carga", "Chamar o cavalo", "Pisoteio"),
   ARQUEIRO("Arqueiro", "Dano à distância", Material.BOW, "Chuva de flechas", "Flecha perfurante", "Salto para trás"),
   CACADOR("Caçador", "Pets e rastreio", Material.CROSSBOW, "Lobos de companhia", "Armadilha", "Marcar o inimigo"),
   LADINO("Ladino", "Furtivo", Material.LEATHER_BOOTS, "Invisibilidade curta", "Golpe nas costas", "Arrombar"),
   ASSASSINO("Assassino", "Eliminação", Material.IRON_SWORD, "Veneno na arma", "Teleporte atrás do alvo", "Execução"),
   MAGO("Mago", "Controle de área", Material.BLAZE_ROD, "Bola de fogo", "Raízes", "Teleporte curto"),
   NECROMANTE("Necromante", "Invocação", Material.BONE, "Erguer esqueletos", "Roubar vida", "Servo dos caídos"),
   DRUIDA("Druida", "Natureza", Material.OAK_SAPLING, "Abelhas e lobo aliados", "Cura em área", "Crescimento das plantas"),
   XAMA("Xamã", "Totens", Material.TOTEM_OF_UNDYING, "Totem de cura", "Totem de dano", "Totem de velocidade"),
   CLERIGO("Clérigo", "Suporte", Material.GOLDEN_APPLE, "Cura", "Bênção de resistência", "Sopro de vida"),
   BARDO("Bardo", "Buffs do grupo", Material.NOTE_BLOCK, "Canção da pressa", "Canção da força", "Canção da regeneração"),
   ALQUIMISTA("Alquimista", "Poções", Material.BREWING_STAND, "Poção explosiva", "Névoa de cura", "Poção exclusiva"),
   ENGENHEIRO("Engenheiro", "Cerco e defesa", Material.DISPENSER, "Torreta", "Armadilha", "Catapulta");

   public final String nome;
   public final String papel;
   public final Material icone;
   public final String[] habilidades;
   public static final String[] COMANDOS = new String[]{"Agachar + clique direito", "Agachar + F", "Agachar + Q"};

   private Classe(String nome, String papel, Material icone, String... habilidades) {
      this.nome = nome;
      this.papel = papel;
      this.icone = icone;
      this.habilidades = habilidades;
   }
}
