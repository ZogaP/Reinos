import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.servico.EstoqueBau;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class AbastecimentoR09Homologacao extends JavaPlugin {
   private static final String REINO = "sonda-r09";
   private static final UUID AGRICULTOR = UUID.fromString("00000000-0000-0000-0000-000000000009");
   private static final long DIA = 86_400_000L;
   private final Path checkpoint = Path.of("abastecimento-r09.checkpoint");

   @Override
   public void onEnable() {
      Bukkit.getScheduler().runTask(this, () -> {
         try {
            testar();
         } catch (Exception erro) {
            getLogger().log(Level.SEVERE, "ABASTECIMENTO_R09 FAIL", erro);
         } finally {
            Bukkit.shutdown();
         }
      });
   }

   private void testar() throws Exception {
      ReinosPlugin reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
      World mundo = Bukkit.getWorlds().getFirst();
      mundo.getChunkAt(32, 32).addPluginChunkTicket(this);
      Block barril = mundo.getBlockAt(512, 140, 512);
      Material comida = EstoqueBau.materialDaCategoria("comida");
      if (Files.exists(this.checkpoint)) {
         Dados.Reino salvo = reinos.armazem.reinos.get(REINO);
         exigir(salvo != null, "Reino ausente");
         long consumo = Long.parseLong(Files.readString(this.checkpoint));
         exigir(reinos.armazem.receberCarga(salvo, AGRICULTOR, "comida", 1, 2) == 0, "Carga repetida após reinício");
         reinos.intrigas.povo(salvo);
         exigir(salvo.ultimoConsumo == consumo, "Consumo repetido após reinício");
         verificarSaldoFinal(reinos, salvo, barril, comida);
         getLogger().info("ABASTECIMENTO_R09 PERSISTENCIA recibo, reserva, saldo físico e horário conferidos");
         return;
      }

      Dados.Reino r = new Dados.Reino(REINO, REINO);
      r.dono = UUID.randomUUID();
      r.membros.add(r.dono);
      r.mundo = mundo.getName();
      r.x = barril.getX();
      r.y = barril.getY();
      r.z = barril.getZ();
      r.bauEstoque = r.x + "," + r.y + "," + r.z;
      r.fundadoEm = reinos.armazem.agora();
      r.ultimoConsumo = r.fundadoEm - DIA;
      r.ultimaProducao = r.fundadoEm + DIA;
      r.ultimoImposto = r.ultimaProducao;
      r.producao.put("comida", 0.75);
      r.cotaVila = 50;
      r.tesouro = 100;
      reinos.armazem.reinos.put(r.id, r);

      barril.setType(Material.BARREL, false);
      Inventory deposito = ((Container)barril.getState()).getInventory();
      deposito.setItem(0, new ItemStack(comida, 4));
      deposito.setItem(1, new ItemStack(Material.COBBLESTONE, 2));
      exigir(reinos.armazem.receberCarga(r, AGRICULTOR, "comida", 1, 2) == 1, "Rateio da entrega incorreto");
      exigir(reinos.intrigas.comidaDisponivel(r) == 6, "Diagnóstico não reconheceu a entrega e o barril");

      reinos.intrigas.povo(r);
      exigir(deposito.containsAtLeast(new ItemStack(comida), 2) && !deposito.containsAtLeast(new ItemStack(comida), 3),
         "Baixa do barril incorreta");
      exigir(r.estoque.getOrDefault("comida", 0) == 1 && r.reservaCidadaos.getOrDefault("comida", 0) == 0,
         "Consumo da reserva e do estoque incorreto");
      suspenderProducaoPassiva(reinos, r);
      exigir(!reinos.intrigas.festa(r).ok() && r.tesouro == 100, "Festa debitou com saldo insuficiente");
      deposito.setItem(0, new ItemStack(comida, 5));
      suspenderProducaoPassiva(reinos, r);
      exigir(reinos.intrigas.festa(r).ok(), "Festa recusou saldo físico mais virtual");
      verificarSaldoFinal(reinos, r, barril, comida);
      reinos.armazem.salvar();
      Files.writeString(this.checkpoint, Long.toString(r.ultimoConsumo));
      getLogger().info("ABASTECIMENTO_R09 CHECKPOINT refeição 3 unidades, festa 6, fração 0.75 preservada");
   }

   private static void suspenderProducaoPassiva(ReinosPlugin reinos, Dados.Reino r) {
      r.ultimaProducao = reinos.armazem.agora() + DIA;
      r.ultimoImposto = r.ultimaProducao;
   }

   private static void verificarSaldoFinal(ReinosPlugin reinos, Dados.Reino r, Block barril, Material comida) {
      Inventory deposito = ((Container)barril.getState()).getInventory();
      exigir(!deposito.contains(comida) && deposito.containsAtLeast(new ItemStack(Material.COBBLESTONE), 2), "Itens físicos divergentes");
      exigir(reinos.intrigas.comidaDisponivel(r) == 0 && r.producao.get("comida") == 0.75, "Saldo alimentar divergente");
      exigir(r.tesouro == 85, "Tesouro divergente");
   }

   private static void exigir(boolean condicao, String mensagem) {
      if (!condicao) throw new IllegalStateException(mensagem);
   }
}
