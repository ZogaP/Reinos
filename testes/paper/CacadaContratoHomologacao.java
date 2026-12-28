import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.servico.ContratosTorneio.TipoContrato;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Sonda para Paper descartável. Use o mesmo mundo e a pasta de dados por três partidas. */
public final class CacadaContratoHomologacao extends JavaPlugin {
   private static final String REINO = "teste-hunt";
   private static final UUID JOGADOR = UUID.fromString("b067a52e-bfde-4458-8af1-8c85138590f8");
   private ReinosPlugin reinos;
   private World mundo;
   private Location local;

   @Override public void onEnable() {
      this.reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
      this.mundo = Bukkit.getWorlds().getFirst();
      this.local = new Location(this.mundo, 8.5, 145, 8.5);
      this.local.getChunk().addPluginChunkTicket(this);
      Bukkit.getScheduler().runTaskLater(this, this::validar, 20L);
   }

   private void validar() {
      try {
         Path etapa = this.getDataFolder().toPath().resolve("etapa.txt");
         Files.createDirectories(etapa.getParent());
         Path yaml = this.reinos.getDataFolder().toPath().resolve("contratos.yml");
         String fase = Files.exists(etapa) ? Files.readString(etapa).strip() : "";
         if (fase.isEmpty()) {
            Dados.Reino reino = new Dados.Reino(REINO, "Reino de teste");
            reino.dono = JOGADOR;
            reino.tesouro = 100;
            this.reinos.armazem.reinos.put(REINO, reino);
            this.reinos.armazem.jogador(JOGADOR, "Homologacao").reino = REINO;
            var estado = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(yaml.toFile());
            exigir(this.reinos.contratos.contratoAtual == TipoContrato.COLHEITA && pontos() == 0
               && "COLHEITA".equals(estado.getString("atual")) && !estado.contains("abates")
               && !estado.contains("premioPendente"), "rodada CACADA não foi cancelada corretamente");
            Player jogador = jogador(GameMode.SURVIVAL);
            Zombie alvo = zumbi();
            Bukkit.getPluginManager().callEvent(evento(alvo, jogador, jogador, DamageType.PLAYER_ATTACK));
            Bukkit.getPluginManager().callEvent(evento(alvo, jogador, jogador, DamageType.PLAYER_ATTACK));
            Arrow proj = this.mundo.spawn(this.local, Arrow.class);
            Zombie outro = zumbi();
            Bukkit.getPluginManager().callEvent(evento(outro, jogador, proj, DamageType.ARROW));
            alvo.remove();
            outro.remove();
            proj.remove();
            exigir(pontos() == 0 && reino.tesouro == 100, "abates geraram pontos ou prêmio");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "contrato girar");
            exigir(this.reinos.contratos.contratoAtual == TipoContrato.DUELOS && reino.tesouro == 100,
               "pontos antigos geraram prêmio ou rotação incorreta");
            this.reinos.armazem.salvar();
            Files.writeString(etapa, "duelos");
            getLogger().info("HUNTS_PASS migração e abates sem pontos ou prêmio");
         } else if (fase.equals("duelos")) {
            exigir(this.reinos.contratos.contratoAtual == TipoContrato.DUELOS && pontos() == 0
               && reino().tesouro == 100, "estado divergiu após reinício");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "contrato girar");
            exigir(this.reinos.contratos.contratoAtual == TipoContrato.MINERACAO && reino().tesouro == 100,
               "mineração não entrou na rotação");
            Files.writeString(etapa, "mineracao");
            getLogger().info("HUNTS_PASS primeiro reinício, duelos e mineração preservados");
         } else {
            exigir(fase.equals("mineracao") && this.reinos.contratos.contratoAtual == TipoContrato.MINERACAO
               && pontos() == 0 && reino().tesouro == 100, "estado divergiu após segundo reinício");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "contrato girar");
            exigir(this.reinos.contratos.contratoAtual == TipoContrato.COLHEITA && reino().tesouro == 100,
               "caçada voltou à rotação ou prêmio indevido");
            getLogger().info("HUNTS_PASS ciclo completo sem caçada e sem prêmio indevido");
         }
      } catch (Throwable erro) {
         getLogger().log(java.util.logging.Level.SEVERE, "HUNTS_FAIL", erro);
      } finally {
         Bukkit.shutdown();
      }
   }

   private Dados.Reino reino() {
      return this.reinos.armazem.reinos.get(REINO);
   }

   private int pontos() {
      return this.reinos.contratos.pontosReino.getOrDefault(REINO, 0);
   }

   private Zombie zumbi() {
      return this.mundo.spawn(this.local, Zombie.class, z -> {
         z.setAI(false);
         z.setGravity(false);
         z.setPersistent(true);
         z.setRemoveWhenFarAway(false);
      });
   }

   private static Player jogador(GameMode modo) {
      return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
         (obj, metodo, args) -> switch (metodo.getName()) {
            case "getUniqueId" -> JOGADOR;
            case "getGameMode" -> modo;
            default -> throw new UnsupportedOperationException(metodo.getName());
         });
   }

   private static EntityDeathEvent evento(LivingEntity alvo, Entity causador, Entity direto, DamageType tipo) {
      DamageSource origem = (DamageSource) Proxy.newProxyInstance(DamageSource.class.getClassLoader(), new Class<?>[]{DamageSource.class},
         (obj, metodo, args) -> switch (metodo.getName()) {
            case "getCausingEntity" -> causador;
            case "getDirectEntity" -> direto;
            case "getDamageType" -> tipo;
            default -> throw new UnsupportedOperationException(metodo.getName());
         });
      return new EntityDeathEvent(alvo, origem, new ArrayList<>());
   }

   private static void exigir(boolean resultado, String descricao) {
      if (!resultado) throw new IllegalStateException(descricao);
   }
}
