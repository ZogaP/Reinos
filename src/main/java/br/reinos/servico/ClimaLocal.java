package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.modelo.Dados;
import br.reinos.regras.PosicaoBloco;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class ClimaLocal implements Listener {
   private final ReinosPlugin p;
   private final File arquivo;
   private final Map<PosicaoBloco, ClimaLocal.Dispositivo> dispositivos = new LinkedHashMap<>();
   private final Set<UUID> tempoForcado = new HashSet<>();
   private final Set<UUID> climaForcado = new HashSet<>();
   private boolean sujo;

   public ClimaLocal(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "eclipses.yml");
      this.carregar();
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 20L, 20L);
   }

   public void desligar() {
      this.salvar();

      for (UUID u : new ArrayList<>(this.tempoForcado)) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null) {
            pl.resetPlayerTime();
         }
      }

      for (UUID ux : new ArrayList<>(this.climaForcado)) {
         Player pl = Bukkit.getPlayer(ux);
         if (pl != null) {
            pl.resetPlayerWeather();
         }
      }

      this.tempoForcado.clear();
      this.climaForcado.clear();
   }

   private int raioPadrao() {
      return Math.max(10, Math.min(64, this.p.getConfig().getInt("eclipse.raio-padrao", 36)));
   }

   private static PosicaoBloco pos(Block b) {
      return new PosicaoBloco(b.getWorld().getUID(), b.getX(), b.getY(), b.getZ());
   }

   private void carregar() {
      this.dispositivos.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

         for (String k : y.getKeys(false)) {
            try {
               ConfigurationSection s = y.getConfigurationSection(k);
               if (s != null) {
                  PosicaoBloco pb = PosicaoBloco.ler(k);
                  UUID dono = s.getString("dono") == null ? null : UUID.fromString(s.getString("dono"));
                  String reino = s.getString("reino");

                  ClimaLocal.Modo modo;
                  try {
                     modo = ClimaLocal.Modo.valueOf(s.getString("modo", "NOITE"));
                  } catch (IllegalArgumentException var10) {
                     modo = ClimaLocal.Modo.NOITE;
                  }

                  int raio = Math.max(10, Math.min(64, s.getInt("raio", this.raioPadrao())));
                  this.dispositivos.put(pb, new ClimaLocal.Dispositivo(pb, dono, reino, modo, raio));
               }
            } catch (RuntimeException var11) {
               this.p.getLogger().warning("Eclipse inválido ignorado: " + k);
            }
         }
      }
   }

   public void salvar() {
      if (this.sujo || !this.arquivo.exists()) {
         YamlConfiguration y = new YamlConfiguration();

         for (ClimaLocal.Dispositivo d : this.dispositivos.values()) {
            String k = d.pos.chave() + ".";
            if (d.dono != null) {
               y.set(k + "dono", d.dono.toString());
            }

            if (d.reino != null) {
               y.set(k + "reino", d.reino);
            }

            y.set(k + "modo", d.modo.name());
            y.set(k + "raio", d.raio);
         }

         try {
            ArquivoAtomico.salvar(y, this.arquivo);
            this.sujo = false;
         } catch (IOException var5) {
            this.p.getLogger().log(Level.SEVERE, "Falha ao salvar eclipses.yml", (Throwable)var5);
         }
      }
   }

   public boolean protegidoDoSol(Location l) {
      if (l != null && !this.dispositivos.isEmpty()) {
         for (ClimaLocal.Dispositivo d : this.dispositivos.values()) {
            if (d.cobre(l)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean emNoiteLocal(Location l) {
      if (l != null && !this.dispositivos.isEmpty()) {
         for (ClimaLocal.Dispositivo d : this.dispositivos.values()) {
            if ((d.modo == ClimaLocal.Modo.NOITE || d.modo == ClimaLocal.Modo.AMBOS) && d.cobre(l)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean emChuvaLocal(Location l) {
      if (l != null && !this.dispositivos.isEmpty()) {
         for (ClimaLocal.Dispositivo d : this.dispositivos.values()) {
            if ((d.modo == ClimaLocal.Modo.CHUVA || d.modo == ClimaLocal.Modo.AMBOS) && d.cobre(l)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private ClimaLocal.Dispositivo maisProximo(Location l, double maxDist) {
      ClimaLocal.Dispositivo melhor = null;
      double md2 = maxDist * maxDist;

      for (ClimaLocal.Dispositivo d : this.dispositivos.values()) {
         if (l.getWorld().getUID().equals(d.pos.mundo())) {
            double dx = l.getX() - (d.pos.x() + 0.5);
            double dy = l.getY() - (d.pos.y() + 0.5);
            double dz = l.getZ() - (d.pos.z() + 0.5);
            double dist2 = dx * dx + dy * dy + dz * dz;
            if (dist2 <= md2) {
               md2 = dist2;
               melhor = d;
            }
         }
      }

      return melhor;
   }

   private void tique() {
      for (ClimaLocal.Dispositivo d : new ArrayList<>(this.dispositivos.values())) {
         World w = Bukkit.getWorld(d.pos.mundo());
         if (w != null && w.isChunkLoaded(d.pos.x() >> 4, d.pos.z() >> 4)) {
            Block b = w.getBlockAt(d.pos.x(), d.pos.y(), d.pos.z());
            if (b.getType() != Material.CRYING_OBSIDIAN) {
               this.dispositivos.remove(d.pos);
               this.sujo = true;
            } else {
               Location topo = b.getLocation().add(0.5, 1.15, 0.5);
               if (d.modo == ClimaLocal.Modo.NOITE || d.modo == ClimaLocal.Modo.AMBOS) {
                  w.spawnParticle(Particle.PORTAL, topo, 4, 0.25, 0.2, 0.25, 0.02);
               }

               if (d.modo == ClimaLocal.Modo.CHUVA || d.modo == ClimaLocal.Modo.AMBOS) {
                  w.spawnParticle(Particle.FALLING_WATER, topo.clone().add(0.0, 0.4, 0.0), 4, 0.35, 0.1, 0.35, 0.0);
               }
            }
         }
      }

      for (Player pl : Bukkit.getOnlinePlayers()) {
         boolean noite = this.emNoiteLocal(pl.getLocation());
         boolean chuva = this.emChuvaLocal(pl.getLocation());
         UUID u = pl.getUniqueId();
         if (noite) {
            pl.setPlayerTime(18000L, false);
            this.tempoForcado.add(u);
         } else if (this.tempoForcado.remove(u)) {
            pl.resetPlayerTime();
         }

         if (chuva) {
            pl.setPlayerWeather(WeatherType.DOWNFALL);
            this.climaForcado.add(u);
         } else if (this.climaForcado.remove(u)) {
            pl.resetPlayerWeather();
         }
      }

      if (this.sujo) {
         this.salvar();
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void combustaoSolar(EntityCombustEvent e) {
      if (!(e instanceof EntityCombustByBlockEvent) && !(e instanceof EntityCombustByEntityEvent)) {
         if (this.protegidoDoSol(e.getEntity().getLocation())) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void interagir(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null) {
         Player pl = e.getPlayer();
         Block clicado = e.getClickedBlock();
         PosicaoBloco chaveClicado = pos(clicado);
         ClimaLocal.Dispositivo existente = this.dispositivos.get(chaveClicado);
         if (existente != null) {
            e.setCancelled(true);
            if (!this.podeGerenciar(pl, existente)) {
               pl.sendMessage(Component.text("Este Obelisco do Eclipse pertence a outro jogador/reino.", NamedTextColor.RED));
            } else {
               existente.modo = existente.modo.proximo();
               this.sujo = true;
               this.salvar();
               pl.playSound(clicado.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.1F);
               pl.sendMessage(
                  Component.text(
                     "✦ Obelisco do Eclipse alternado para: " + existente.modo.rotulo + " (raio " + existente.raio + " blocos). Protege do sol dentro da área!",
                     NamedTextColor.LIGHT_PURPLE
                  )
               );
            }
         } else {
            ItemStack mao = e.getItem();
            if (this.p.itensSistemas != null && "obelisco_eclipse".equals(this.p.itensSistemas.id(mao))) {
               e.setCancelled(true);
               Block alvo = clicado.getRelative(e.getBlockFace());
               if (!alvo.isPassable() || alvo.isLiquid()) {
                  pl.sendMessage(Component.text("Sem espaço livre para colocar o Obelisco do Eclipse aqui.", NamedTextColor.RED));
               } else if (this.p.noSpawnProtegido(alvo.getLocation()) && !pl.hasPermission("reinos.admin.territorio")) {
                  pl.sendMessage(Component.text("Não é possível instalar o Obelisco no Spawn protegido.", NamedTextColor.RED));
               } else {
                  Dados.Reino donoTerr = this.p.reinos.reinoEm(alvo.getWorld().getName(), alvo.getX(), alvo.getZ());
                  if (donoTerr != null && !this.p.reinos.temAcesso(pl.getUniqueId(), donoTerr)) {
                     pl.sendMessage(Component.text("Você não pode colocar o Obelisco no território de " + donoTerr.nome + ".", NamedTextColor.RED));
                  } else {
                     int lim = Math.max(1, this.p.getConfig().getInt("eclipse.maximo-por-jogador", 4));
                     long atuais = this.dispositivos.values().stream().filter(d -> pl.getUniqueId().equals(d.dono)).count();
                     if (atuais >= lim && !pl.hasPermission("reinos.admin")) {
                        pl.sendMessage(Component.text("Limite de " + lim + " Obeliscos do Eclipse por jogador atingido.", NamedTextColor.RED));
                     } else {
                        alvo.setType(Material.CRYING_OBSIDIAN, true);
                        int raio = this.raioPadrao();
                        PosicaoBloco pb = pos(alvo);
                        this.dispositivos
                           .put(pb, new ClimaLocal.Dispositivo(pb, pl.getUniqueId(), donoTerr == null ? null : donoTerr.id, ClimaLocal.Modo.NOITE, raio));
                        mao.subtract(1);
                        pl.getInventory().setItemInMainHand(mao);
                        this.sujo = true;
                        this.salvar();
                        alvo.getWorld().playSound(alvo.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, 0.9F, 1.1F);
                        pl.sendMessage(
                           Component.text(
                              "✦ Obelisco do Eclipse ativado em "
                                 + ClimaLocal.Modo.NOITE.rotulo
                                 + " (raio "
                                 + raio
                                 + " blocos)! Clique direito nele para alternar entre Noite, Chuva ou Ambos. Ajuste o raio com /reino eclipse raio <10-64>.",
                              NamedTextColor.LIGHT_PURPLE
                           )
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private boolean podeGerenciar(Player pl, ClimaLocal.Dispositivo d) {
      if (pl.hasPermission("reinos.admin")) {
         return true;
      } else if (pl.getUniqueId().equals(d.dono)) {
         return true;
      } else {
         if (d.reino != null) {
            Dados.Reino r = this.p.armazem.reinos.get(d.reino);
            if (r != null && (pl.getUniqueId().equals(r.dono) || r.membros.contains(pl.getUniqueId()))) {
               return true;
            }
         }

         return false;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void quebrar(BlockBreakEvent e) {
      PosicaoBloco pb = pos(e.getBlock());
      ClimaLocal.Dispositivo d = this.dispositivos.get(pb);
      if (d != null) {
         if (!this.podeGerenciar(e.getPlayer(), d)) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(Component.text("Só o dono ou membro do reino pode remover este Obelisco.", NamedTextColor.RED));
         } else {
            this.dispositivos.remove(pb);
            this.sujo = true;
            this.salvar();
            e.setDropItems(false);
            e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation().add(0.5, 0.5, 0.5), this.p.itensSistemas.criar("obelisco_eclipse"));
            e.getPlayer().sendMessage(Component.text("Obelisco do Eclipse recolhido.", NamedTextColor.YELLOW));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void explosaoEnt(EntityExplodeEvent e) {
      e.blockList().removeIf(b -> this.dispositivos.containsKey(pos(b)));
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void explosaoBl(BlockExplodeEvent e) {
      e.blockList().removeIf(b -> this.dispositivos.containsKey(pos(b)));
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void pistao1(BlockPistonExtendEvent e) {
      if (e.getBlocks().stream().anyMatch(b -> this.dispositivos.containsKey(pos(b)))) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void pistao2(BlockPistonRetractEvent e) {
      if (e.getBlocks().stream().anyMatch(b -> this.dispositivos.containsKey(pos(b)))) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      UUID u = e.getPlayer().getUniqueId();
      this.tempoForcado.remove(u);
      this.climaForcado.remove(u);
   }

   public void comando(Player pl, String[] a) {
      String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "listar";
      switch (sub) {
         case "raio":
            if (a.length < 3) {
               pl.sendMessage(Component.text("Use /reino eclipse raio <10 a 64> perto do Obelisco.", NamedTextColor.YELLOW));
               return;
            }

            ClimaLocal.Dispositivo d = this.maisProximo(pl.getLocation(), 16.0);
            if (d == null || !this.podeGerenciar(pl, d)) {
               pl.sendMessage(Component.text("Fique a até 16 blocos de um Obelisco seu para mudar o raio.", NamedTextColor.RED));
               return;
            }

            try {
               int nr = Math.max(10, Math.min(64, Integer.parseInt(a[2])));
               d.raio = nr;
               this.sujo = true;
               this.salvar();
               pl.sendMessage(Component.text("✔ Raio do Obelisco ajustado para " + nr + " blocos (" + d.modo.rotulo + ").", NamedTextColor.GREEN));
            } catch (NumberFormatException var10) {
               pl.sendMessage(Component.text("Informe um número entre 10 e 64.", NamedTextColor.RED));
            }
            break;
         case "modo":
            ClimaLocal.Dispositivo dm = this.maisProximo(pl.getLocation(), 16.0);
            if (dm == null || !this.podeGerenciar(pl, dm)) {
               pl.sendMessage(Component.text("Fique a até 16 blocos de um Obelisco seu.", NamedTextColor.RED));
               return;
            }

            String m = a.length > 2 ? a[2].toLowerCase(Locale.ROOT) : "";

            dm.modo = switch (m) {
               case "noite" -> ClimaLocal.Modo.NOITE;
               case "chuva" -> ClimaLocal.Modo.CHUVA;
               case "ambos" -> ClimaLocal.Modo.AMBOS;
               default -> dm.modo.proximo();
            };
            this.sujo = true;
            this.salvar();
            pl.sendMessage(Component.text("✦ Modo do Obelisco: " + dm.modo.rotulo + " (raio " + dm.raio + " blocos).", NamedTextColor.LIGHT_PURPLE));
            break;
         default:
            Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
            List<ClimaLocal.Dispositivo> meus = this.dispositivos
               .values()
               .stream()
               .filter(dx -> pl.getUniqueId().equals(dx.dono) || meu != null && meu.id.equals(dx.reino))
               .toList();
            pl.sendMessage(Component.text("— Obeliscos do Eclipse (" + meus.size() + ") —", NamedTextColor.LIGHT_PURPLE));
            if (meus.isEmpty()) {
               pl.sendMessage(
                  Component.text(
                     "Nenhum colocado ainda. Fabrique o Obelisco do Eclipse na bancada (4 Obsidiana + 4 Ametista + 1 Relógio) e coloque no chão!",
                     NamedTextColor.GRAY
                  )
               );
            } else {
               for (ClimaLocal.Dispositivo disp : meus) {
                  pl.sendMessage(
                     Component.text(
                        "• " + disp.pos.x() + "," + disp.pos.y() + "," + disp.pos.z() + " — " + disp.modo.rotulo + " · raio " + disp.raio + " blocos", NamedTextColor.YELLOW
                     )
                  );
               }

               pl.sendMessage(Component.text("Clique direito no Obelisco para trocar Noite/Chuva/Ambos · /reino eclipse raio <10-64>", NamedTextColor.GRAY));
            }
      }
   }

   public static final class Dispositivo {
      public final PosicaoBloco pos;
      public final UUID dono;
      public final String reino;
      public ClimaLocal.Modo modo;
      public int raio;

      Dispositivo(PosicaoBloco pos, UUID dono, String reino, ClimaLocal.Modo modo, int raio) {
         this.pos = pos;
         this.dono = dono;
         this.reino = reino;
         this.modo = modo;
         this.raio = raio;
      }

      public boolean cobre(Location l) {
         if (l != null && l.getWorld() != null && l.getWorld().getUID().equals(this.pos.mundo())) {
            double dx = l.getX() - (this.pos.x() + 0.5);
            double dz = l.getZ() - (this.pos.z() + 0.5);
            return dx * dx + dz * dz <= (double)this.raio * this.raio;
         } else {
            return false;
         }
      }
   }

   public static enum Modo {
      NOITE("Noite Local (Eclipse)"),
      CHUVA("Chuva Local (Nuvem)"),
      AMBOS("Noite + Chuva Local");

      public final String rotulo;

      private Modo(String rotulo) {
         this.rotulo = rotulo;
      }

      public ClimaLocal.Modo proximo() {
         return switch (this) {
            case NOITE -> CHUVA;
            case CHUVA -> AMBOS;
            case AMBOS -> NOITE;
         };
      }
   }
}
