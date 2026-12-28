import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

/** Plugin auxiliar para um Paper descartável, sem uso de um mundo existente. */
public final class CorposCicloHomologacao extends JavaPlugin implements Listener {
   private ReinosPlugin reinos;
   private Dados.Reino reino;
   private World mundo;
   private Location agua;
   private Chunk chunk;
   private UUID uuidMorador;
   private Mannequin corpoSemDonoCarregado;
   private Villager guarda;
   private Villager mercador;
   private Villager invasor;
   private Villager comum;
   private Entity corpoGuarda;
   private boolean bloqueouAfogamento;
   private int fase;
   private int tiques;

   @Override
   public void onEnable() {
      this.reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
      Bukkit.getPluginManager().registerEvents(this, this);
      Bukkit.getScheduler().runTaskLater(this, this::iniciar, 100L);
   }

   private void iniciar() {
      this.mundo = Bukkit.getWorlds().getFirst();
      this.agua = new Location(this.mundo, 3208.5, 145.05, 3208.5);
      this.chunk = this.agua.getChunk();
      this.chunk.addPluginChunkTicket(this);
      for (int x = -2; x <= 3; x++) {
         for (int y = 0; y <= 2; y++) {
            this.agua.clone().add(x, y, 0).getBlock().setType(Material.WATER, false);
         }
      }

      this.reino = new Dados.Reino("teste-corpo", "Teste de corpo");
      this.reino.dono = UUID.randomUUID();
      this.reino.mundo = this.mundo.getName();
      this.reinos.armazem.jogador(this.reino.dono, "TesteCorpo").raca = Raca.TRITAO;
      Villager morador = this.mundo.spawn(this.agua, Villager.class, v -> {
         v.setAI(false);
         v.setGravity(false);
         v.setPersistent(true);
      });
      this.uuidMorador = morador.getUniqueId();
      this.reinos.corpos.vestir(morador, this.reino, "cidadao", 0);
      this.corpoSemDonoCarregado = this.mundo.spawn(this.agua.clone().add(3, 0, 0), Mannequin.class, m -> {
         m.setPersistent(false);
         m.setGravity(false);
         m.setHealth(2.0);
         m.setRemainingAir(-19);
         m.getPersistentDataContainer().set(this.reinos.corpos.kDono, PersistentDataType.STRING, UUID.randomUUID().toString());
      });
      new BukkitRunnable() {
         @Override public void run() {
            try {
               verificar();
            } catch (IllegalStateException e) {
               getLogger().severe("CORPOS_CICLO FAIL " + e.getMessage());
               cancel();
               Bukkit.shutdown();
            }
         }
      }.runTaskTimer(this, 5L, 5L);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void dano(EntityDamageEvent evento) {
      if (evento.getEntity().equals(this.corpoSemDonoCarregado)
         && evento.getCause() == EntityDamageEvent.DamageCause.DROWNING && evento.isCancelled()) {
         this.bloqueouAfogamento = true;
      }
   }

   private void verificar() {
      this.tiques += 5;
      exigir(this.tiques <= 240, "o chunk não completou o ciclo de descarga e recarga");
      if (this.fase == 0 && this.tiques >= 40) {
         exigir(this.bloqueouAfogamento && this.corpoSemDonoCarregado.isValid(), "corpo visual perdeu proteção com o dono indisponível");
         this.corpoSemDonoCarregado.remove();
         this.chunk.removePluginChunkTicket(this);
         this.chunk.unload(true);
         this.fase++;
         return;
      }
      if (this.fase == 1 && Bukkit.getEntity(this.uuidMorador) == null) {
         this.chunk = this.agua.getChunk();
         this.chunk.addPluginChunkTicket(this);
         this.fase++;
         return;
      }
      if (this.fase == 2 && Bukkit.getEntity(this.uuidMorador) instanceof Villager morador) {
         exigir(!morador.isInvisible() && !morador.getPersistentDataContainer().has(this.reinos.corpos.kCorpo),
            "o mesmo aldeão voltou invisível ou ainda ligado ao corpo antigo");
         this.reinos.corpos.vestir(morador, this.reino, "cidadao", 0);
         this.reinos.corpos.vestir(morador, this.reino, "cidadao", 0);
         this.fase++;
         return;
      }
      if (this.fase == 3 && Bukkit.getEntity(this.uuidMorador) instanceof Villager morador) {
         long modelos = this.mundo.getNearbyEntities(this.agua, 4.0, 4.0, 4.0).stream()
            .filter(e -> e instanceof Mannequin && e.isValid() && this.uuidMorador.toString().equals(
               e.getPersistentDataContainer().get(this.reinos.corpos.kDono, PersistentDataType.STRING))).count();
         exigir(morador.isInvisible() && modelos == 1, "aparência após recarga, invisível=" + morador.isInvisible() + ", corpos=" + modelos);
         this.prepararExtincao(morador);
         this.fase++;
         return;
      }
      if (this.fase == 4) {
         exigir(this.guarda.isValid() && this.mercador.isValid(), "reino existente perdeu moradores");
         exigir(this.reinos.reinos.sair(this.reino.dono).ok() && !this.reinos.armazem.reinos.containsKey(this.reino.id),
            "o último membro saiu e o reino continuou");
         this.reinos.vida.sincronizar();
         exigir(!this.guarda.isValid() && !this.mercador.isValid(), "moradores de reino extinto ficaram no mundo, guarda="
            + this.guarda.isValid() + ", mercador=" + this.mercador.isValid());
         exigir(this.invasor.isValid() && this.comum.isValid(), "a limpeza removeu quem não é morador");
         this.fase++;
         return;
      }
      if (this.fase == 5) {
         exigir(!this.corpoGuarda.isValid(), "o corpo do guarda extinto ficou no mundo");
         getLogger().info("CORPOS_CICLO PASS proteção contra afogamento, mesmo UUID, um único corpo após recarga, reino extinto sem moradores");
         Bukkit.shutdown();
      }
   }

   /** O morador vira guarda de um reino existente, longe daqui para não gerar moradores novos. */
   private void prepararExtincao(Villager morador) {
      this.reino.x = 100000;
      this.reino.z = 100000;
      this.reino.membros.add(this.reino.dono);
      this.reinos.armazem.reinos.put(this.reino.id, this.reino);
      this.reinos.armazem.jogadores.get(this.reino.dono).reino = this.reino.id;
      this.guarda = morador;
      this.marcar(morador, "guarda");
      this.corpoGuarda = Bukkit.getEntity(this.reinos.corpos.corpoDe(morador));
      this.mercador = this.mundo.spawn(this.agua.clone().add(1, 0, 0), Villager.class, v -> {
         v.setAI(false);
         v.setInvulnerable(true);
         this.marcar(v, "mercador");
      });
      this.invasor = this.mundo.spawn(this.agua.clone().add(1, 0, 0), Villager.class, v -> {
         v.setAI(false);
         this.marcar(v, "raid");
      });
      this.comum = this.mundo.spawn(this.agua.clone().add(1, 0, 0), Villager.class, v -> v.setAI(false));
      this.reinos.vida.sincronizar();
   }

   private void marcar(Villager v, String papel) {
      v.getPersistentDataContainer().set(this.reinos.vida.kReino, PersistentDataType.STRING, this.reino.id);
      v.getPersistentDataContainer().set(this.reinos.vida.kPapel, PersistentDataType.STRING, papel);
   }

   private static void exigir(boolean condicao, String mensagem) {
      if (!condicao) throw new IllegalStateException(mensagem);
   }
}
