import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Villager;
import org.bukkit.plugin.java.JavaPlugin;

/** Verifica a revalidação de um passo planejado no encontro entre água e piso seco. */
public final class RotaTritaoHomologacao extends JavaPlugin {
   @Override
   public void onEnable() {
      Bukkit.getScheduler().runTaskLater(this, this::testar, 60L);
   }

   private void testar() {
      try {
         ReinosPlugin reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
         World mundo = Bukkit.getWorlds().getFirst();
         Location agua = new Location(mundo, 3208.5, 145.015625, 3208.5);
         Location seco = agua.clone().add(1, 0, 0);
         Location piso = seco.clone().subtract(0, 1, 0);
         agua.getChunk().addPluginChunkTicket(this);
         agua.getBlock().setType(Material.WATER, false);
         piso.getBlock().setType(Material.STONE, false);

         Dados.Reino reino = new Dados.Reino("teste-rota-tritao", "Rota tritã");
         reino.dono = UUID.randomUUID();
         reino.mundo = mundo.getName();
         reino.x = agua.getBlockX();
         reino.y = agua.getBlockY();
         reino.z = agua.getBlockZ();
         reinos.armazem.reinos.put(reino.id, reino);
         Villager tritao = mundo.spawn(agua, Villager.class, v -> v.setAI(false));

         Class<?> tipo = Class.forName("br.reinos.servico.NavegacaoTritao", true, reinos.getClass().getClassLoader());
         var construtor = tipo.getDeclaredConstructor(ReinosPlugin.class, Dados.Reino.class, Mob.class, int.class);
         var avancar = tipo.getDeclaredMethod("avancar", Location.class, Location.class);
         construtor.setAccessible(true);
         avancar.setAccessible(true);
         Object rota = construtor.newInstance(reinos, reino, tritao, 0);

         exigir((boolean) avancar.invoke(rota, agua, seco), "a saída da água com piso firme deve ser aceita");
         piso.getBlock().setType(Material.AIR, false);
         exigir(!(boolean) avancar.invoke(rota, agua, seco), "passo seco continuou válido após remover o piso");
         piso.getBlock().setType(Material.STONE, false);
         exigir((boolean) avancar.invoke(rota, agua, seco), "o passo deve ser liberado após restaurar o piso");
         exigir((boolean) avancar.invoke(rota, seco, agua), "a volta à água deve dispensar piso sólido");
         getLogger().info("ROTA_TRITAO PASS retirada e reposição do piso, ida ao seco e volta à água");
      } catch (ReflectiveOperationException | RuntimeException erro) {
         getLogger().log(java.util.logging.Level.SEVERE, "ROTA_TRITAO FAIL", erro);
      } finally {
         Bukkit.shutdown();
      }
   }

   private static void exigir(boolean condicao, String mensagem) {
      if (!condicao) {
         throw new IllegalStateException(mensagem);
      }
   }
}
