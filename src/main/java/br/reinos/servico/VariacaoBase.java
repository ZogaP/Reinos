package br.reinos.servico;

import java.util.Locale;

public enum VariacaoBase {
   TRADICIONAL("Tradicional", "Tendas claras e telhados de duas águas."),
   PAVILHOES("Pavilhões", "Coberturas transversais e tendas de teto amplo."),
   TERRACOS("Terraços", "Coberturas planas com parapeitos e tendas baixas.");

   public final String nome;
   public final String descricao;

   private VariacaoBase(String nome, String descricao) {
      this.nome = nome;
      this.descricao = descricao;
   }

   public VariacaoBase seguinte(int passo) {
      return values()[Math.floorMod(this.ordinal() + passo, values().length)];
   }

   public static VariacaoBase carregar(String id) {
      if (id != null) {
         try {
            return valueOf(id.toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException var2) {
         }
      }

      return TRADICIONAL;
   }
}
