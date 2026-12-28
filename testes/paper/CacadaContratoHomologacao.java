import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.servico.ContratosTorneio.TipoContrato;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Cow;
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
         Player jogador = jogador(GameMode.SURVIVAL);
         if (!Files.exists(etapa)) {
            this.mundo.setTime(18000);
            Dados.Reino reino = new Dados.Reino(REINO, "Caçada de teste");
            reino.dono = JOGADOR;
            reino.tesouro = 100;
            this.reinos.armazem.reinos.put(REINO, reino);
            this.reinos.armazem.jogador(JOGADOR, "CacadorHomologacao").reino = REINO;
            exigir(pontos() == 3, "placar legado não carregou");
            Zombie direto = zumbi();
            Zombie flecha = zumbi();
            Zombie retry = zumbi();
            EntityDeathEvent repetido = evento(direto, jogador, jogador, DamageType.PLAYER_ATTACK);
            Bukkit.getPluginManager().callEvent(repetido);
            Bukkit.getPluginManager().callEvent(repetido);
            Arrow proj = this.mundo.spawn(this.local, Arrow.class);
            Bukkit.getPluginManager().callEvent(evento(flecha, jogador, proj, DamageType.ARROW));
            proj.remove();
            Player criativo = jogador(GameMode.CREATIVE);
            Bukkit.getPluginManager().callEvent(evento(zumbi(), criativo, criativo, DamageType.PLAYER_ATTACK));
            Bukkit.getPluginManager().callEvent(evento(zumbi(), null, null, DamageType.FALL));
            Bukkit.getPluginManager().callEvent(evento(zumbi(), zumbi(), null, DamageType.MOB_ATTACK));
            var vaca = this.mundo.spawn(this.local, Cow.class);
            Bukkit.getPluginManager().callEvent(evento(vaca, jogador, jogador, DamageType.PLAYER_ATTACK));
            vaca.remove();
            exigir(pontos() == 5, "autoria ou deduplicação do placar incorreta");
            Path yaml = this.reinos.getDataFolder().toPath().resolve("contratos.yml");
            Path salvo = yaml.resolveSibling("contratos-fixture.yml");
            Files.move(yaml, salvo);
            Files.createDirectory(yaml);
            Files.writeString(yaml.resolve("bloqueio"), "falha de escrita simulada");
            try {
               Bukkit.getPluginManager().callEvent(evento(retry, jogador, jogador, DamageType.PLAYER_ATTACK));
               exigir(pontos() == 5, "abate avançou apesar da falha de escrita");
            } finally {
               Files.delete(yaml.resolve("bloqueio"));
               Files.delete(yaml);
               Files.move(salvo, yaml);
            }
            this.reinos.armazem.salvar();
            Files.write(etapa, List.of(direto.getUniqueId().toString(), retry.getUniqueId().toString()));
            getLogger().info("HUNTS_PASS legado=3 direto+flecha=5 rejeições, replay e rollback de escrita");
         } else if (Files.readAllLines(etapa).size() == 2) {
            var ids = Files.readAllLines(etapa);
            exigir(pontos() == 5 && reino().tesouro == 100, "placar ou tesouro divergiu após reinício");
            for (String id : ids) {
               Entity alvo = Bukkit.getEntity(UUID.fromString(id));
               exigir(alvo instanceof Zombie, "entidade de teste não persistiu");
               Bukkit.getPluginManager().callEvent(evento((Zombie) alvo, jogador, jogador, DamageType.PLAYER_ATTACK));
            }
            exigir(pontos() == 6, "abate reaberto duplicou ou a tentativa anterior foi perdida");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "contrato girar");
            exigir(reino().tesouro == 1600 && this.reinos.contratos.contratoAtual == TipoContrato.COLHEITA && pontos() == 0,
               "fechamento não pagou uma vez e limpou o placar");
            Files.writeString(etapa, "premiado\n");
            getLogger().info("HUNTS_PASS reinício, UUID repetido ignorado, retry aceito e 1500 coroas creditadas");
         } else {
            exigir(this.reinos.contratos.contratoAtual == TipoContrato.COLHEITA && reino().tesouro == 1600 && pontos() == 0
               && this.reinos.contratos.ehCampeaoSemanal(reino()),
               "rodada ou prêmio divergiu após segundo reinício");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "contrato girar");
            exigir(reino().tesouro == 1600, "rodada encerrada pagou novamente");
            getLogger().info("HUNTS_PASS segundo reinício preservou campeão e prêmio único");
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
