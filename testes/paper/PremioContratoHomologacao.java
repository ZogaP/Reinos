import br.reinos.ReinosPlugin;
import br.reinos.dados.PremioContrato;
import br.reinos.modelo.Dados;
import br.reinos.servico.ContratosTorneio.TipoContrato;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Sonda com parada abrupta. Use exclusivamente com um mundo e dados descartáveis. */
public final class PremioContratoHomologacao extends JavaPlugin {
   private static final String REINO = "reino-teste";
   private static final long FUNDACAO = 123L;

   @Override public void onEnable() {
      Bukkit.getScheduler().runTaskLater(this, this::validar, 1L);
   }

   private void validar() {
      try {
         ReinosPlugin plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
         Path pasta = plugin.getDataFolder().toPath();
         Path dados = pasta.resolve("dados.yml");
         Path contratos = pasta.resolve("contratos.yml");
         Path etapa = this.getDataFolder().toPath().resolve("etapa");
         Files.createDirectories(etapa.getParent());
         boolean depoisDoCredito = Boolean.getBoolean("reinos.teste.depoisDoCredito");

         if (!Files.exists(etapa)) {
            Dados.Reino reino = new Dados.Reino(REINO, "Vila de teste");
            reino.fundadoEm = FUNDACAO;
            reino.tesouro = 100;
            plugin.armazem.reinos.put(REINO, reino);
            plugin.armazem.salvar();
            exigir(plugin.contratos.contratoAtual == TipoContrato.COLHEITA && plugin.contratos.pontosReino.isEmpty(), "caçada legada não foi cancelada");
            plugin.contratos.pontosReino.put(REINO, 3);
            plugin.contratos.salvar();
            exigir(yaml(contratos).getInt("pontos." + REINO) == 3, "placar de colheita não persistiu");

            Path salvo = bloquear(contratos);
            plugin.contratos.encerrarEGirarContrato();
            restaurar(contratos, salvo);
            exigir(plugin.contratos.contratoAtual == TipoContrato.COLHEITA && plugin.contratos.pontosReino.get(REINO) == 3
               && reino.tesouro == 100 && !yaml(contratos).contains("premioPendente"), "fechamento falho mudou o contrato");

            salvo = bloquear(dados);
            plugin.contratos.encerrarEGirarContrato();
            restaurar(dados, salvo);
            exigir(reino.tesouro == 100 && yaml(dados).getDouble("reinos." + REINO + ".tesouro") == 100,
               "crédito falho persiste");
            var pendencia = yaml(contratos).getConfigurationSection("premioPendente");
            PremioContrato premio = PremioContrato.ler(UUID.fromString(pendencia.getString("id")), pendencia);
            exigir(plugin.contratos.contratoAtual == TipoContrato.DUELOS && premio.coroas() == 1500,
               "intent da rotação não foi persistido");

            reino.tesouro += 40;
            plugin.armazem.salvar();
            if (depoisDoCredito) {
               // Interrupção deliberada após a gravação real do saldo e antes de confirmar a ordem.
               plugin.armazem.creditarPremioContrato(premio);
               reino.tesouro -= 25;
               plugin.armazem.salvar();
               exigir(yaml(dados).getDouble("reinos." + REINO + ".tesouro") == 1615
                  && yaml(dados).contains("recibosContratos." + premio.id()), "saldo e recibo divergiram");
            }
            Files.writeString(etapa, premio.id().toString());
            exigir(yaml(contratos).contains("premioPendente"), "faltou ordem no ponto de interrupção");
            getLogger().info("HUNTS_PAGAMENTO QUEDA fase=" + (depoisDoCredito ? "depois-do-credito" : "antes-do-credito")
               + " saldo=" + reino.tesouro + " id=" + premio.id());
            Runtime.getRuntime().halt(71);
         }

         String id = Files.readString(etapa);
         double esperado = depoisDoCredito ? 1615 : 1640;
         exigir(plugin.armazem.reinos.get(REINO).tesouro == esperado
            && yaml(dados).getDouble("reinos." + REINO + ".tesouro") == esperado
            && yaml(dados).getConfigurationSection("recibosContratos").getKeys(false).equals(java.util.Set.of(id)),
            "saldo ou recibos incorretos após reinício");
         exigir(plugin.contratos.contratoAtual == TipoContrato.DUELOS && plugin.contratos.pontosReino.isEmpty()
            && REINO.equals(plugin.contratos.reinoCampeaoId) && !yaml(contratos).contains("premioPendente"),
            "recuperação não confirmou o contrato");
         getLogger().info("HUNTS_PAGAMENTO PASS saldo=" + esperado + " recibos=1 pendentes=0 id=" + id);
      } catch (Throwable erro) {
         getLogger().log(java.util.logging.Level.SEVERE, "HUNTS_PAGAMENTO FAIL", erro);
      }
      Bukkit.shutdown();
   }

   private static YamlConfiguration yaml(Path arquivo) {
      return YamlConfiguration.loadConfiguration(arquivo.toFile());
   }

   private static Path bloquear(Path arquivo) throws Exception {
      Path salvo = Files.move(arquivo, arquivo.resolveSibling(arquivo.getFileName() + ".fixture"));
      Files.createDirectory(arquivo);
      Files.writeString(arquivo.resolve("bloqueio"), "simula falha na substituição atômica");
      return salvo;
   }

   private static void restaurar(Path arquivo, Path salvo) throws Exception {
      Files.delete(arquivo.resolve("bloqueio"));
      Files.delete(arquivo);
      Files.move(salvo, arquivo);
   }

   private static void exigir(boolean validado, String mensagem) {
      if (!validado) {
         throw new IllegalStateException(mensagem);
      }
   }
}
