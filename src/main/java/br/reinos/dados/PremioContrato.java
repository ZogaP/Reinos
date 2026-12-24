package br.reinos.dados;

import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;

public record PremioContrato(UUID id, String reino, long fundadoEm, int coroas) {
   public PremioContrato {
      if (id == null || reino == null || reino.isBlank() || coroas <= 0) {
         throw new IllegalArgumentException("Prêmio de contrato inválido");
      }
   }

   public static PremioContrato ler(UUID id, ConfigurationSection dados) {
      if (dados == null || !dados.isLong("fundadoEm") && !dados.isInt("fundadoEm")) {
         throw new IllegalArgumentException("Prêmio de contrato sem data de fundação");
      }
      return new PremioContrato(id, dados.getString("reino"), dados.getLong("fundadoEm"), dados.getInt("coroas"));
   }

   public void gravar(ConfigurationSection dados) {
      dados.set("reino", this.reino);
      dados.set("fundadoEm", this.fundadoEm);
      dados.set("coroas", this.coroas);
   }
}
