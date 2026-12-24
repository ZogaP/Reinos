import br.reinos.ReinosPlugin;
import br.reinos.colonia.Area;
import br.reinos.colonia.ArquivoHuts;
import br.reinos.colonia.Hut;
import br.reinos.colonia.RegistroHuts;
import br.reinos.dados.TransferenciaEstoque;
import br.reinos.modelo.Dados;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Chest.Type;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Exercita ambos os cortes do diário. Inicie somente com mundo descartável. */
public final class EstoqueR031Homologacao extends JavaPlugin implements Listener {
   private static final String REINO = "vila-estoque-r031";
   private static final int X = 520;
   private static final int Y = 140;
   private static final int Z = 520;
   private static final UUID OPERARIO = UUID.fromString("32366a62-df49-445c-8026-f816302126c5");
   private ReinosPlugin plugin;
   private World mundo;
   private Path dados;
   private boolean bloquearNaGravacao;
   private boolean bloqueou;

   @Override public void onEnable() {
      Bukkit.getPluginManager().registerEvents(this, this);
      Bukkit.getScheduler().runTaskLater(this, this::executar, 1L);
   }

   private void executar() {
      try {
         this.plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
         this.mundo = Bukkit.getWorlds().getFirst();
         this.bloco(0).getChunk().addPluginChunkTicket(this);
         this.dados = this.plugin.getDataFolder().toPath().resolve("dados.yml");
         Path etapa = this.getDataFolder().toPath().resolve("fase");
         Files.createDirectories(etapa.getParent());
         boolean depois = Boolean.getBoolean("reinos.teste.depoisDoCredito");
         if (Files.exists(etapa)) {
            this.reiniciar(depois);
            Bukkit.shutdown();
            return;
         }
         Dados.Reino reino = this.fixtura();
         this.plugin.armazem.receberCarga(reino, OPERARIO, "madeira", 1, 12);
         exigir(reino.estoque.get("madeira") == 9 && reino.reservaCidadaos.get("madeira") == 3, "rateio e estoque incorretos");
         Block destino = this.bloco(2);
         Container estado = (Container)destino.getState();
         UUID identidade = UUID.randomUUID();
         estado.getPersistentDataContainer().set(this.chave("deposito_identidade"), PersistentDataType.STRING, identidade.toString());
         estado.update(false, false);
         this.mundo.save(true);

         TransferenciaEstoque ordem = new TransferenciaEstoque(UUID.randomUUID(), reino.id, reino.fundadoEm, "madeira", 9,
            this.mundo.getUID(), destino.getX(), destino.getY(), destino.getZ(), identidade);
         this.plugin.armazem.reservarDeposito(ordem);
         this.plugin.contratos.pontosReino.put(REINO, 1);
         this.plugin.contratos.encerrarEGirarContrato();
         exigir(reino.tesouro == 1500 && ordem.equals(this.plugin.armazem.depositoPendente()),
            "a rotação das Hunts deve preservar a reserva de estoque");
         if (depois) {
            this.bloquearNaGravacao = true;
            this.plugin.estoqueBau.despejarPendentes(reino);
            exigir(this.bloqueou, "não alcançou a escrita da região após o recibo");
            Files.delete(this.dados.resolve("bloqueio"));
            Files.delete(this.dados);
            Files.move(this.dados.resolveSibling("dados-fixture.yml"), this.dados);
            exigir(ordem.equals(this.plugin.armazem.depositoPendente()) && this.madeira(reino) == 14,
               "não preservou a ordem com os itens já no baú");
         } else {
            exigir(this.madeira(reino) == 5, "a reserva modificou o baú");
         }
         Files.writeString(etapa, ordem.id().toString());
         getLogger().info("ESTOQUE_R031 QUEDA depoisDoCredito=" + depois + " madeiraFisica=" + this.madeira(reino));
         Runtime.getRuntime().halt(71);
      } catch (Throwable erro) {
         getLogger().log(java.util.logging.Level.SEVERE, "ESTOQUE_R031 FAIL", erro);
         Bukkit.shutdown();
      }
   }

   @EventHandler public void gravacao(WorldSaveEvent evento) throws Exception {
      if (this.bloquearNaGravacao && evento.getWorld().equals(this.mundo)) {
         this.bloquearNaGravacao = false;
         Files.move(this.dados, this.dados.resolveSibling("dados-fixture.yml"));
         Files.createDirectory(this.dados);
         Files.writeString(this.dados.resolve("bloqueio"), "falha na confirmação da entrega física");
         this.bloqueou = true;
      }
   }

   private Dados.Reino fixtura() throws Exception {
      var reino = new Dados.Reino(REINO, "Vila da sonda");
      reino.mundo = this.mundo.getName();
      reino.x = X;
      reino.y = Y;
      reino.z = Z;
      reino.dono = UUID.randomUUID();
      reino.fundadoEm = 123;
      reino.cotaVila = 75;
      this.plugin.armazem.reinos.put(reino.id, reino);
      this.bau(1, Type.LEFT);
      this.bau(2, Type.RIGHT);
      this.bloco(4).setType(Material.BARREL, false);
      this.bloco(5).setType(Material.BARREL, false);
      this.bloco(0).setType(Material.LECTERN, false);

      var campo = this.plugin.huts.getClass().getDeclaredField("registro");
      campo.setAccessible(true);
      RegistroHuts registro = (RegistroHuts)campo.get(this.plugin.huts);
      Hut hut = new Hut("hut-paper", REINO, this.mundo.getName(), Hut.Tipo.ARMAZEM, X, Y, Z, 1,
         Area.entre(X, Y, Z, X + 6, Y + 1, Z + 2), List.of(), List.of("521:140:520", "522:140:520", "524:140:520"));
      registro.registrar(hut);
      ArquivoHuts.salvar(this.plugin.getDataFolder().toPath().resolve("huts.yml"), registro);
      List<Block> partes = this.plugin.estoqueBau.validarVinculo(reino, hut, this.bloco(1), "madeira");
      exigir(partes.size() == 2, "baú duplo não identificado");
      this.plugin.estoqueBau.marcarVinculo(hut, partes, "madeira");
      List<Block> barril = this.plugin.estoqueBau.validarVinculo(reino, hut, this.bloco(4), "");
      this.plugin.estoqueBau.marcarVinculo(hut, barril, "");
      try {
         this.plugin.estoqueBau.validarVinculo(reino, hut, this.mundo.getBlockAt(X + 7, Y, Z), "");
         throw new IllegalStateException("autorizou depósito fora da área");
      } catch (IllegalArgumentException esperado) {
         // O vínculo exige o depósito inteiro dentro da área.
      }
      var esquerda = ((Chest)this.bloco(1).getState()).getBlockInventory();
      for (int i = 0; i < esquerda.getSize(); i++) esquerda.setItem(i, new ItemStack(Material.COBBLESTONE, 64));
      exigir(this.plugin.estoqueBau.depositar(reino, "madeira", 8) == 8 && this.madeira(reino) == 8,
         "distribuição, categoria ou deduplicação do baú duplo");
      exigir(this.plugin.estoqueBau.retirar(reino, "madeira", 3) == 3 && this.madeira(reino) == 5,
         "retirada distribuída incorreta");
      exigir(this.plugin.estoqueBau.depositar(reino, "comida", 4) == 4
         && ((Container)this.bloco(4).getState()).getInventory().contains(br.reinos.servico.EstoqueBau.materialDaCategoria("comida")), "a categoria não respeitou o barril");
      this.bloco(4).setType(Material.AIR, false);
      this.bloco(4).setType(Material.BARREL, false);
      exigir(this.plugin.estoqueBau.depositar(reino, "comida", 2) == 0 && reino.estoque.get("comida") == 2
         && ((Container)this.bloco(4).getState()).getInventory().isEmpty()
         && ((Container)this.bloco(5).getState()).getInventory().isEmpty(), "depositou no substituto ou em recipiente particular");
      this.plugin.armazem.salvar();
      return reino;
   }

   private void reiniciar(boolean depois) throws Exception {
      Dados.Reino reino = this.plugin.armazem.reinos.get(REINO);
      TransferenciaEstoque ordem = this.plugin.armazem.depositoPendente();
      if (ordem != null) {
         exigir(this.madeira(reino) == (depois ? 14 : 5), "persistência da região antes da recuperação");
         exigir(this.plugin.estoqueBau.despejarPendentes(reino) == 9, "falha na execução ou reconhecimento do recibo");
      }
      exigir(reino.tesouro == 1500 && REINO.equals(this.plugin.contratos.reinoCampeaoId),
         "o prêmio das Hunts foi perdido ou repetido na recuperação do estoque");
      exigir(this.plugin.armazem.depositoPendente() == null && this.madeira(reino) == 14,
         "crédito físico ausente, duplicado ou em pendência");
      this.plugin.armazem.receberCarga(reino, OPERARIO, "madeira", 1, 12);
      exigir(reino.reservaCidadaos.get("madeira") == 3 && reino.estoque.getOrDefault("madeira", 0) == 0,
         "repetição da carga duplicou o saldo");
      getLogger().info("ESTOQUE_R031 PASS depoisDoCredito=" + depois + " madeiraFisica=14 reserva=3 saldoVirtualMadeira=0 tesouroHunts=1500");
   }

   private int madeira(Dados.Reino r) {
      return this.plugin.estoqueBau.conteudoBau(r).getOrDefault("madeira", 0);
   }

   private NamespacedKey chave(String nome) {
      return new NamespacedKey(this.plugin, nome);
   }

   private Block bloco(int dx) {
      return this.mundo.getBlockAt(X + dx, Y, Z);
   }

   private void bau(int dx, Type tipo) {
      var dados = (org.bukkit.block.data.type.Chest)Material.CHEST.createBlockData();
      dados.setFacing(BlockFace.NORTH);
      dados.setType(tipo);
      this.bloco(dx).setBlockData(dados, false);
   }

   private static void exigir(boolean ok, String problema) {
      if (!ok) throw new IllegalStateException(problema);
   }
}
