package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class Skins {
   private final ReinosPlugin p;
   private final Map<String, String[]> assinadas = new HashMap<>();
   private final NamespacedKey kOriginal;
   private final NamespacedKey kOriginalAss;
   private final NamespacedKey kPropria;

   public Skins(ReinosPlugin p) {
      this.p = p;
      this.kOriginal = new NamespacedKey(p, "skin_original");
      this.kOriginalAss = new NamespacedKey(p, "skin_original_ass");
      this.kPropria = new NamespacedKey(p, "skin_propria");

      try (InputStream in = p.getResource("skins_assinadas.json")) {
         if (in != null) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();

            for (Entry<String, JsonElement> e : o.entrySet()) {
               JsonObject s = e.getValue().getAsJsonObject();
               this.assinadas.put(e.getKey(), new String[]{s.get("value").getAsString(), s.get("signature").getAsString()});
            }
         }
      } catch (Exception var9) {
         p.getLogger().warning("Não consegui ler as skins assinadas: " + var9.getMessage());
      }
   }

   public int quantas() {
      return this.assinadas.size();
   }

   public String arquivo(Dados.Jogador j, boolean fera) {
      String sexo = j.sexo == 'F' ? "f" : "m";
      if (fera) {
         return "reinos_licantropo_" + sexo + "_fera_v0" + j.variacao;
      } else {
         String propria = "reinos_" + j.raca.chave() + "_" + sexo + "_v0" + j.variacao;
         return this.assinadas.containsKey(propria) || j.raca != Raca.MUMIA && j.raca != Raca.VAMPIRO
            ? propria
            : "reinos_" + Raca.MORTO_VIVO.chave() + "_" + sexo + "_v0" + j.variacao;
      }
   }

   public boolean usaPropria(Player pl) {
      return "sim".equals(pl.getPersistentDataContainer().get(this.kPropria, PersistentDataType.STRING));
   }

   public void usarPropria(Player pl, boolean propria) {
      pl.getPersistentDataContainer().set(this.kPropria, PersistentDataType.STRING, propria ? "sim" : "nao");
      this.aplicar(pl);
   }

   public void aplicar(Player pl) {
      if (this.p.getConfig().getBoolean("skins.ativo", true)) {
         Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
         if (j != null && j.raca != null) {
            PersistentDataContainer pdc = pl.getPersistentDataContainer();
            PlayerProfile perfil = pl.getPlayerProfile();
            if (!pdc.has(this.kOriginal, PersistentDataType.STRING)) {
               for (ProfileProperty pp2 : perfil.getProperties()) {
                  if (pp2.getName().equals("textures")) {
                     pdc.set(this.kOriginal, PersistentDataType.STRING, pp2.getValue());
                     if (pp2.getSignature() != null) {
                        pdc.set(this.kOriginalAss, PersistentDataType.STRING, pp2.getSignature());
                     }
                  }
               }
            }

            String ass;
            String valor;
            if (!this.usaPropria(pl) && this.p.getConfig().getBoolean("skins.usar-skin-da-raca", true)) {
               String[] s = this.assinadas.get(this.arquivo(j, j.raca == Raca.LICANTROPO && Racas.noite(pl)));
               if (s == null) {
                  return;
               }

               valor = s[0];
               ass = s[1];
            } else {
               valor = pdc.get(this.kOriginal, PersistentDataType.STRING);
               ass = pdc.get(this.kOriginalAss, PersistentDataType.STRING);
               if (valor == null) {
                  return;
               }
            }

            if (!perfil.getProperties().stream().anyMatch(pp -> pp.getName().equals("textures") && pp.getValue().equals(valor))) {
               perfil.removeProperty("textures");
               perfil.setProperty(new ProfileProperty("textures", valor, ass));
               pl.setPlayerProfile(perfil);
            }
         }
      }
   }
}
