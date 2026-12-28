package br.reinos.dados;

import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;

public record TransferenciaEstoque(UUID id, String reino, long fundadoEm, String categoria, int quantidade,
                                   UUID mundo, int x, int y, int z, UUID deposito) {
   public TransferenciaEstoque {
      if (id == null || mundo == null || deposito == null || reino == null || reino.isBlank()
         || categoria == null || categoria.isBlank() || quantidade <= 0) {
         throw new IllegalArgumentException("Transferência de estoque inválida");
      }
   }

   static TransferenciaEstoque ler(ConfigurationSection dados) {
      return new TransferenciaEstoque(UUID.fromString(dados.getString("id")), dados.getString("reino"),
         dados.getLong("fundadoEm"), dados.getString("categoria"), dados.getInt("quantidade"),
         UUID.fromString(dados.getString("mundo")), dados.getInt("x"), dados.getInt("y"), dados.getInt("z"),
         UUID.fromString(dados.getString("deposito")));
   }

   void gravar(ConfigurationSection dados) {
      dados.set("id", id.toString());
      dados.set("reino", reino);
      dados.set("fundadoEm", fundadoEm);
      dados.set("categoria", categoria);
      dados.set("quantidade", quantidade);
      dados.set("mundo", mundo.toString());
      dados.set("x", x);
      dados.set("y", y);
      dados.set("z", z);
      dados.set("deposito", deposito.toString());
   }
}
