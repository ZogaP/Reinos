import br.reinos.ReinosPlugin;
import br.reinos.colonia.Area;
import br.reinos.colonia.ArquivoHuts;
import br.reinos.colonia.Hut;
import br.reinos.colonia.RegistroHuts;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Exercita /reino hut melhorar com um baú real. Inicie somente com mundo descartável. */
public final class HutMelhorarHomologacao extends JavaPlugin {
   private static final String REINO = "vila-hut-melhorar";
   private static final String HUT = "hut-sonda";
   private static final int X = 520;
   private static final int Y = 140;
   private static final int Z = 520;
   private final UUID dono = UUID.randomUUID();
   private ReinosPlugin plugin;
   private Dados.Reino reino;
   private RegistroHuts registro;
   private Path arquivo;
   private Block barril;
   private String resposta;
   private Dados.Jogador jogador;
   private Hut.Tipo tipo = Hut.Tipo.LENHADOR;

   private interface Caso {
      void rodar() throws Exception;
   }

   @Override public void onEnable() {
      Bukkit.getScheduler().runTaskLater(this, this::executar, 1L);
   }

   private void executar() {
      try {
         this.fixtura();
         this.caso("so-no-bau", () -> {
            this.preparar(3, true, 0, new ItemStack(Material.OAK_LOG, 40));
            this.melhorar();
            this.conferir(2, 24, 0);
         });
         this.caso("so-pendente-sem-bau", () -> {
            this.preparar(3, false, 20);
            this.melhorar();
            this.conferir(2, 0, 4);
         });
         this.caso("so-pendente-com-bau-vazio", () -> {
            this.preparar(3, true, 16);
            this.melhorar();
            this.conferir(2, 0, 0);
         });
         this.caso("dividida-e-troncos-diferentes", () -> {
            this.preparar(3, true, 10, new ItemStack(Material.BIRCH_LOG, 4), new ItemStack(Material.SPRUCE_PLANKS, 6));
            this.melhorar();
            this.conferir(2, 0, 4);
         });
         this.caso("custo-do-segundo-nivel", () -> {
            this.preparar(3, true, 0, new ItemStack(Material.OAK_LOG, 50));
            this.melhorar();
            this.melhorar();
            this.conferir(3, 2, 0);
         });
         this.caso("insuficiente", () -> {
            this.preparar(3, true, 7, new ItemStack(Material.OAK_LOG, 8));
            this.melhorar();
            this.conferir(1, 8, 7);
            exigir(this.resposta.startsWith("Operação recusada"), "não avisou a recusa: " + this.resposta);
         });
         this.caso("reino-sem-nivel", () -> {
            this.preparar(1, true, 20, new ItemStack(Material.OAK_LOG, 40));
            this.melhorar();
            this.conferir(1, 40, 20);
         });
         this.caso("falha-ao-gravar", () -> {
            this.preparar(3, true, 20, new ItemStack(Material.OAK_LOG, 40));
            Files.delete(this.arquivo);
            Files.createDirectory(this.arquivo);
            Files.writeString(this.arquivo.resolve("bloqueio"), "impede a gravação de huts.yml");
            try {
               this.melhorar();
            } finally {
               Files.delete(this.arquivo.resolve("bloqueio"));
               Files.delete(this.arquivo);
               ArquivoHuts.salvar(this.arquivo, this.registro);
            }
            this.conferir(1, 40, 20);
            exigir(this.resposta.startsWith("Operação recusada"), "não avisou a recusa: " + this.resposta);
         });
         for (Hut.Tipo tipo : new Hut.Tipo[]{Hut.Tipo.SEDE, Hut.Tipo.RESIDENCIA}) {
            this.caso("sem-ganho-" + tipo.name().toLowerCase(java.util.Locale.ROOT), () -> this.semGanho(tipo, Raca.HUMANO));
         }
         this.caso("sem-ganho-lenhador-tritao", () -> this.semGanho(Hut.Tipo.LENHADOR, Raca.TRITAO));
         for (Hut.Tipo tipo : new Hut.Tipo[]{Hut.Tipo.ARMAZEM, Hut.Tipo.CONSTRUTOR}) {
            this.caso("com-ganho-tritao-" + tipo.name().toLowerCase(java.util.Locale.ROOT), () -> {
               this.jogador.raca = Raca.TRITAO;
               this.tipo = tipo;
               this.preparar(3, true, 0, new ItemStack(Material.OAK_LOG, 40));
               this.melhorar();
               this.conferir(2, 24, 0);
            });
         }
      } catch (Throwable erro) {
         getLogger().log(java.util.logging.Level.SEVERE, "HUT_MELHORAR FAIL preparo", erro);
      }
      Bukkit.shutdown();
   }

   /** Nada é cobrado, nem do baú nem do saldo, e a recusa diz o motivo. */
   private void semGanho(Hut.Tipo tipo, Raca raca) throws Exception {
      this.jogador.raca = raca;
      this.tipo = tipo;
      this.preparar(3, true, 20, new ItemStack(Material.OAK_LOG, 40));
      this.melhorar();
      this.conferir(1, 40, 20);
      exigir(this.resposta.startsWith("Operação recusada") && this.resposta.contains("sem efeito"), "motivo da recusa: " + this.resposta);
   }

   private void caso(String nome, Caso caso) {
      try {
         caso.rodar();
         getLogger().info("HUT_MELHORAR PASS " + nome);
      } catch (Throwable erro) {
         getLogger().severe("HUT_MELHORAR FAIL " + nome + ": " + erro.getMessage() + " | resposta: " + this.resposta);
      }
   }

   private void fixtura() throws Exception {
      this.plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
      World mundo = Bukkit.getWorlds().getFirst();
      this.barril = mundo.getBlockAt(X + 1, Y, Z);
      this.barril.getChunk().addPluginChunkTicket(this);
      this.barril.setType(Material.BARREL, false);
      this.arquivo = this.plugin.getDataFolder().toPath().resolve("huts.yml");
      this.reino = new Dados.Reino(REINO, "Vila da sonda");
      this.reino.mundo = mundo.getName();
      this.reino.x = X;
      this.reino.y = Y;
      this.reino.z = Z;
      this.reino.dono = this.dono;
      this.reino.fundadoEm = 123;
      this.plugin.armazem.reinos.put(REINO, this.reino);
      this.jogador = new Dados.Jogador(this.dono, "Sonda");
      this.jogador.reino = REINO;
      this.plugin.armazem.jogadores.put(this.dono, this.jogador);
      var campo = this.plugin.huts.getClass().getDeclaredField("registro");
      campo.setAccessible(true);
      this.registro = (RegistroHuts)campo.get(this.plugin.huts);
   }

   private void preparar(int nivelReino, boolean comBau, int pendente, ItemStack... noBau) throws Exception {
      this.reino.nivel = nivelReino;
      this.reino.bauEstoque = comBau ? this.barril.getX() + "," + this.barril.getY() + "," + this.barril.getZ() : null;
      this.reino.estoque.clear();
      if (pendente > 0) this.reino.estoque.put("madeira", pendente);
      Inventory inventario = this.inventario();
      inventario.clear();
      inventario.addItem(noBau);
      this.registro.apagar(HUT);
      this.registro.registrar(new Hut(HUT, REINO, this.reino.mundo, this.tipo, X, Y, Z, 1,
         Area.entre(X, Y, Z, X + 6, Y + 1, Z + 2), List.of(), List.of()));
      ArquivoHuts.salvar(this.arquivo, this.registro);
      this.resposta = null;
   }

   private void melhorar() {
      Player jogador = (Player)Proxy.newProxyInstance(this.getClassLoader(), new Class<?>[]{Player.class}, (alvo, metodo, args) -> {
         if (metodo.getName().equals("getUniqueId")) return this.dono;
         if (metodo.getName().equals("sendMessage") && args[0] instanceof String texto) {
            this.resposta = texto;
            return null;
         }
         throw new UnsupportedOperationException(metodo.toString());
      });
      this.plugin.huts.comando(jogador, new String[]{"hut", "melhorar", HUT});
   }

   private void conferir(int nivel, int noBau, int pendente) {
      int fisico = 0;
      for (ItemStack item : this.inventario().getContents()) if (item != null) fisico += item.getAmount();
      String obtido = "nível " + this.registro.obter(HUT).orElseThrow().nivel()
         + ", gravado " + ArquivoHuts.carregar(this.arquivo).obter(HUT).orElseThrow().nivel()
         + ", baú " + fisico + ", pendente " + this.reino.estoque.getOrDefault("madeira", 0);
      String esperado = "nível " + nivel + ", gravado " + nivel + ", baú " + noBau + ", pendente " + pendente;
      exigir(esperado.equals(obtido), "esperado [" + esperado + "], obtido [" + obtido + "]");
   }

   private Inventory inventario() {
      return ((Container)this.barril.getState()).getInventory();
   }

   private static void exigir(boolean ok, String problema) {
      if (!ok) throw new IllegalStateException(problema);
   }
}
