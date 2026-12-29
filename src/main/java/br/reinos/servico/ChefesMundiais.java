package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class ChefesMundiais implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   public final NamespacedKey kChefe;
   public final NamespacedKey kTrofeu;
   private final NamespacedKey kContribuicoes;
   private final File arqTrofeus;
   private final Map<UUID, ChefesMundiais.ChefeAtivo> ativos = new HashMap<>();
   public final Map<String, ChefesMundiais.TrofeuColocado> trofeus = new LinkedHashMap<>();
   private long ultimoEventoNatural = System.currentTimeMillis();
   private float anguloTrofeu = 0.0F;

   public ChefesMundiais(ReinosPlugin p) {
      this.p = p;
      this.kChefe = new NamespacedKey(p, "chefe_mundial");
      this.kTrofeu = new NamespacedKey(p, "trofeu_chefe");
      this.kContribuicoes = new NamespacedKey(p, "chefe_contribuicoes");
      this.arqTrofeus = new File(p.getDataFolder(), "trofeus.yml");
   }

   public void iniciar() {
      this.carregarTrofeus();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tiqueChefes, 20L, 20L);
      Bukkit.getScheduler().runTaskTimer(this.p, this::animarTrofeus, 10L, 4L);
   }

   public boolean ehTrofeuChefe(ItemStack it) {
      return it != null && it.hasItemMeta() ? it.getItemMeta().getPersistentDataContainer().has(this.kTrofeu, PersistentDataType.STRING) : false;
   }

   public ItemStack criarTrofeu(ChefesMundiais.TipoChefe tipo, String heroi) {
      ItemStack it = new ItemStack(tipo.iconeTrofeu);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83c\udfc6 " + tipo.nomeTrofeu, NamedTextColor.GOLD));
      List<Component> lore = List.of(
         Component.text("Troféu 3D de Chefe Mundial", NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false),
         Component.text("Conquistado por: " + heroi, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
         Component.text("• Clique direito num bloco para exibir na Sala do Trono!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
         Component.text("• Também aceito em /arma melhorar (Estágio 4)!", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false)
      );
      it.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
      it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kTrofeu, PersistentDataType.STRING, tipo.chave + "|" + heroi));
      return it;
   }

   public LivingEntity invocar(ChefesMundiais.TipoChefe tipo, Location loc) {
      World w = loc.getWorld();
      if (w == null) {
         return null;
      } else {
         LivingEntity boss = (LivingEntity)w.spawnEntity(loc, tipo.tipoEntidade);
         boss.customName(Component.text(tipo.icone + " " + tipo.nome, NamedTextColor.DARK_RED, TextDecoration.BOLD));
         boss.setCustomNameVisible(true);
         boss.setRemoveWhenFarAway(false);
         boss.setPersistent(true);
         boss.getPersistentDataContainer().set(this.kChefe, PersistentDataType.STRING, tipo.chave);
         AttributeInstance maxHp = boss.getAttribute(Attribute.MAX_HEALTH);
         if (maxHp != null) {
            maxHp.setBaseValue(tipo.vida);
         }

         boss.setHealth(tipo.vida);
         AttributeInstance atk = boss.getAttribute(Attribute.ATTACK_DAMAGE);
         if (atk != null) {
            atk.setBaseValue(tipo.dano);
         }

         AttributeInstance scale = boss.getAttribute(Attribute.SCALE);
         if (scale != null) {
            scale.setBaseValue(1.35);
         }

         AttributeInstance kb = boss.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
         if (kb != null) {
            kb.setBaseValue(0.8);
         }

         if (boss.getEquipment() != null) {
            boss.getEquipment().setItemInMainHand(new ItemStack(tipo.arma));
            boss.getEquipment().setItemInMainHandDropChance(0.0F);
            if (tipo == ChefesMundiais.TipoChefe.LORDE_VAMPIRO) {
               boss.getEquipment().setHelmet(new ItemStack(Material.NETHERITE_HELMET));
               boss.getEquipment().setChestplate(new ItemStack(Material.NETHERITE_CHESTPLATE));
               boss.getEquipment().setHelmetDropChance(0.0F);
               boss.getEquipment().setChestplateDropChance(0.0F);
            } else if (tipo == ChefesMundiais.TipoChefe.LEVIATA_ATLANTE) {
               boss.getEquipment().setHelmet(new ItemStack(Material.DIAMOND_HELMET));
               boss.getEquipment().setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
               boss.getEquipment().setHelmetDropChance(0.0F);
               boss.getEquipment().setChestplateDropChance(0.0F);
            }
         }

         BossBar bar = BossBar.bossBar(
            (Component)Component.text(tipo.icone + " " + tipo.nome + " (" + (int)tipo.vida + "/" + (int)tipo.vida + ")", NamedTextColor.GOLD),
            1.0F,
            tipo.corBarra,
            Overlay.NOTCHED_10
         );
         this.ativos.put(boss.getUniqueId(), new ChefesMundiais.ChefeAtivo(boss.getUniqueId(), tipo, bar));
         w.strikeLightningEffect(loc);
         w.playSound(loc, Sound.ENTITY_WITHER_SPAWN, 1.5F, 0.8F);
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_RED));
         Bukkit.broadcast(Component.text(" ☠ CHEFE MUNDIAL SURGIU: " + tipo.icone + " " + tipo.nome + "!", NamedTextColor.GOLD));
         Bukkit.broadcast(
            Component.text(
               " Coordenadas: "
                  + loc.getBlockX()
                  + ", "
                  + loc.getBlockY()
                  + ", "
                  + loc.getBlockZ()
                  + " ("
                  + w.getName()
                  + ") · Drop: Troféu 3D + Pedra Rúnica + Tesouro!",
               NamedTextColor.YELLOW
            )
         );
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_RED));
         return boss;
      }
   }

   private void tiqueChefes() {
      long agora = System.currentTimeMillis();
      long intervaloMs = Math.max(20, this.p.getConfig().getInt("chefes.intervalo-minutos", 90)) * 60000L;
      if (this.ativos.isEmpty() && !Bukkit.getOnlinePlayers().isEmpty() && agora - this.ultimoEventoNatural >= intervaloMs) {
         this.ultimoEventoNatural = agora;
         World w = Bukkit.getWorlds().stream().filter(x -> x.getEnvironment() == Environment.NORMAL).findFirst().orElse(null);
         if (w != null) {
            Location sp = w.getSpawnLocation();
            double ang = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            int dist = ThreadLocalRandom.current().nextInt(450, 850);
            int x = sp.getBlockX() + (int)Math.round(Math.cos(ang) * dist);
            int z = sp.getBlockZ() + (int)Math.round(Math.sin(ang) * dist);
            int y = w.getHighestBlockYAt(x, z) + 1;
            ChefesMundiais.TipoChefe tipo = ChefesMundiais.TipoChefe.values()[ThreadLocalRandom.current().nextInt(ChefesMundiais.TipoChefe.values().length)];
            this.invocar(tipo, new Location(w, x + 0.5, Math.max(64, y), z + 0.5));
         }
      }

      Iterator<Entry<UUID, ChefesMundiais.ChefeAtivo>> it = this.ativos.entrySet().iterator();

      while (it.hasNext()) {
         ChefesMundiais.ChefeAtivo ca = it.next().getValue();
         if (!(Bukkit.getEntity(ca.entidadeId) instanceof LivingEntity boss && boss.isValid() && !boss.isDead())) {
            for (Player pl : Bukkit.getOnlinePlayers()) {
               pl.hideBossBar(ca.barra);
            }

            it.remove();
         } else if (agora - ca.criadoEm > 2100000L) {
            for (Player pl : Bukkit.getOnlinePlayers()) {
               pl.hideBossBar(ca.barra);
            }

            boss.remove();
            it.remove();
         } else {
            double max = boss.getAttribute(Attribute.MAX_HEALTH) == null ? ca.tipo.vida : boss.getAttribute(Attribute.MAX_HEALTH).getValue();
            float prog = (float)Math.max(0.0, Math.min(1.0, boss.getHealth() / Math.max(1.0, max)));
            ca.barra.progress(prog);
            ca.barra
               .name(
                  (Component)Component.text(
                     ca.tipo.icone + " " + ca.tipo.nome + " (" + (int)Math.ceil(boss.getHealth()) + "/" + (int)max + ")", NamedTextColor.GOLD
                  )
               );
            List<Player> perto = new ArrayList<>();

            for (Player pl : Bukkit.getOnlinePlayers()) {
               if (pl.getWorld().equals(boss.getWorld()) && pl.getLocation().distanceSquared(boss.getLocation()) <= 2304.0) {
                  pl.showBossBar(ca.barra);
                  if (pl.getGameMode() == GameMode.SURVIVAL && !pl.isDead() && pl.getLocation().distanceSquared(boss.getLocation()) <= 400.0) {
                     perto.add(pl);
                  }
               } else {
                  pl.hideBossBar(ca.barra);
               }
            }

            if (!perto.isEmpty() && agora >= ca.proximoPoder) {
               ca.proximoPoder = agora + 10000L;
               this.usarPoderChefe(boss, ca.tipo, perto);
            }
         }
      }
   }

   private void usarPoderChefe(LivingEntity boss, ChefesMundiais.TipoChefe tipo, List<Player> alvos) {
      Location loc = boss.getLocation();
      World w = loc.getWorld();
      switch (tipo) {
         case LORDE_VAMPIRO:
            w.spawnParticle(Particle.CRIMSON_SPORE, loc.clone().add(0.0, 1.2, 0.0), 40, 2.5, 1.2, 2.5, 0.05);
            w.playSound(loc, Sound.ENTITY_PHANTOM_AMBIENT, 1.2F, 0.6F);

            for (Player plx : alvos) {
               if (plx.getLocation().distanceSquared(loc) <= 100.0) {
                  plx.damage(4.0, boss);
                  plx.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0));
                  double max = boss.getAttribute(Attribute.MAX_HEALTH).getValue();
                  boss.setHealth(Math.min(max, boss.getHealth() + 6.0));
               }
            }

            Player alvo = alvos.get(0);
            Vector dash = alvo.getLocation().toVector().subtract(loc.toVector()).normalize().multiply(0.9).setY(0.35);
            boss.setVelocity(dash);
            break;
         case LEVIATA_ATLANTE:
            w.spawnParticle(Particle.SPLASH, loc.clone().add(0.0, 1.0, 0.0), 60, 3.0, 1.0, 3.0, 0.2);
            w.playSound(loc, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.0F, 0.9F);

            for (Player plx : alvos) {
               Vector puxa = loc.toVector().subtract(plx.getLocation().toVector()).normalize().multiply(0.75).setY(0.3);
               plx.setVelocity(puxa);
               w.strikeLightningEffect(plx.getLocation());
               plx.damage(5.0, boss);
            }
            break;
         case COLOSSO_FORJA:
            w.spawnParticle(Particle.LAVA, loc.clone().add(0.0, 1.0, 0.0), 45, 3.0, 1.0, 3.0, 0.1);
            w.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.2F, 0.7F);

            for (Player pl : alvos) {
               if (pl.getLocation().distanceSquared(loc) <= 81.0) {
                  Vector emp = pl.getLocation().toVector().subtract(loc.toVector()).normalize().multiply(1.15).setY(0.55);
                  pl.setVelocity(emp);
                  pl.setFireTicks(80);
                  pl.damage(6.0, boss);
               }
            }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void danoNoChefe(EntityDamageByEntityEvent e) {
      ChefesMundiais.ChefeAtivo ca = e.getEntity() instanceof LivingEntity vitima ? this.chefePersistido(vitima) : null;
      if (ca != null) {
         Player atk = e.getDamager() instanceof Player plx
            ? plx
            : (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null);
         if (atk != null && e.getFinalDamage() > 0) {
            ca.danoPorJogador.merge(atk.getUniqueId(), e.getFinalDamage(), Double::sum);
            e.getEntity().getPersistentDataContainer().set(this.kContribuicoes, PersistentDataType.STRING,
               String.join("\n", ca.danoPorJogador.entrySet().stream()
                  .map(d -> d.getKey() + ":" + d.getValue()).toList()));
         }
      }
   }

   // O mapa de chefes ativos é temporário. A identidade persistente sobrevive ao descarregamento.
   private ChefeAtivo chefePersistido(LivingEntity entidade) {
      UUID id = entidade.getUniqueId();
      ChefeAtivo ativo = this.ativos.get(id);
      if (ativo != null) return ativo;
      TipoChefe tipo = TipoChefe.porChave(entidade.getPersistentDataContainer().get(this.kChefe, PersistentDataType.STRING));
      if (tipo == null) return null;
      BossBar barra = BossBar.bossBar(Component.text(tipo.nome), 1.0F, tipo.corBarra, Overlay.NOTCHED_10);
      ChefeAtivo recuperado = new ChefeAtivo(id, tipo, barra);
      String contribuicoes = entidade.getPersistentDataContainer().get(this.kContribuicoes, PersistentDataType.STRING);
      if (contribuicoes != null) {
         for (String linha : contribuicoes.split("\n")) {
            String[] partes = linha.split(":", 2);
            if (partes.length != 2) continue;
            try {
               double dano = Double.parseDouble(partes[1]);
               if (Double.isFinite(dano) && dano > 0) recuperado.danoPorJogador.put(UUID.fromString(partes[0]), dano);
            } catch (IllegalArgumentException ignorado) { }
         }
      }
      this.ativos.put(id, recuperado);
      return recuperado;
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void morteChefe(EntityDeathEvent e) {
      ChefesMundiais.ChefeAtivo ca = this.chefePersistido(e.getEntity());
      if (ca != null) {
         this.ativos.remove(e.getEntity().getUniqueId());
         e.getEntity().getPersistentDataContainer().remove(this.kChefe);
         e.getEntity().getPersistentDataContainer().remove(this.kContribuicoes);
         for (Player pl : Bukkit.getOnlinePlayers()) {
            pl.hideBossBar(ca.barra);
         }

         e.getDrops().clear();
         e.setDroppedExp(250);
         Location loc = e.getEntity().getLocation();
         Player killer = e.getEntity().getKiller();
         if (killer != null) ca.danoPorJogador.putIfAbsent(killer.getUniqueId(), 0.0);
         UUID topId = ca.danoPorJogador
            .entrySet()
            .stream()
            .max(Entry.comparingByValue())
            .map(Entry::getKey)
            .orElse(killer == null ? null : killer.getUniqueId());
         Player heroi = topId == null ? killer : Bukkit.getPlayer(topId);
         String nomeHeroi = heroi != null ? heroi.getName() : "Herói do Reino";
         ItemStack trofeu = this.criarTrofeu(ca.tipo, nomeHeroi);
         if (heroi != null && !heroi.isDead() && heroi.getWorld().equals(loc.getWorld())
            && heroi.getLocation().distanceSquared(loc) <= 64 * 64 && heroi.getInventory().firstEmpty() >= 0) {
            heroi.getInventory().setItem(heroi.getInventory().firstEmpty(), trofeu);
            heroi.sendMessage(Component.text("Troféu de " + ca.tipo.nome + " entregue no inventário.", NamedTextColor.GOLD));
         } else {
            loc.getWorld().dropItemNaturally(loc, trofeu);
            if (heroi != null) heroi.sendMessage("O troféu ficou no local da derrota do chefe.");
         }
         loc.getWorld().dropItemNaturally(loc, new ItemStack(Material.DIAMOND, 10));
         loc.getWorld().dropItemNaturally(loc, new ItemStack(Material.NETHERITE_SCRAP, 2));
         if (this.p.runas != null) {
            loc.getWorld().dropItemNaturally(loc, this.p.runas.criarPedraAleatoria());
         }

         if (this.p.reliquias != null && heroi != null) {
            this.p.reliquias.tentarConcederLivre(heroi);
         }

         for (UUID u : ca.danoPorJogador.keySet()) {
            Player pl = Bukkit.getPlayer(u);
            if (pl != null) {
               Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
               j.coroas += 180.0;
               pl.sendMessage(Component.text("\ud83c\udfc6 Vitória contra " + ca.tipo.nome + "! +180 coroas e XP de aventura!", NamedTextColor.GOLD));
               if (this.p.aventura != null) {
                  this.p.aventura.atividade(pl, "chefe_" + ca.tipo.chave);
               }
            }
         }

         this.p.armazem.salvar();
         Bukkit.broadcast(
            Component.text(
               "\ud83c\udfc6 " + nomeHeroi + " e seus aliados derrotaram " + ca.tipo.icone + " " + ca.tipo.nome + "! O Troféu 3D foi conquistado!",
               NamedTextColor.GOLD
            )
         );
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void interagir(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
         Block b = e.getClickedBlock();
         if (b != null) {
            Player pl = e.getPlayer();
            ItemStack mao = pl.getInventory().getItemInMainHand();
            String keyPos = posKey(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
            if (pl.isSneaking() && this.trofeus.containsKey(keyPos)) {
               ChefesMundiais.TrofeuColocado tr = this.trofeus.remove(keyPos);
               this.removerEntidadesTrofeu(tr);
               this.salvarTrofeus();
               pl.getInventory().addItem(new ItemStack[]{this.criarTrofeu(tr.tipo, tr.conquistador)});
               pl.sendMessage(Component.text("\ud83c\udfc6 Troféu recolhido: " + tr.tipo.nomeTrofeu, NamedTextColor.GOLD));
               e.setCancelled(true);
            } else if (this.ehTrofeuChefe(mao)) {
               e.setCancelled(true);
               if (this.trofeus.containsKey(keyPos)) {
                  pl.sendMessage(Component.text("Já existe um troféu exibido nesse bloco!", NamedTextColor.RED));
               } else {
                  String raw = mao.getItemMeta().getPersistentDataContainer().get(this.kTrofeu, PersistentDataType.STRING);
                  String[] parts = raw == null ? new String[0] : raw.split("\\|", 2);
                  ChefesMundiais.TipoChefe tipo = ChefesMundiais.TipoChefe.porChave(parts.length > 0 ? parts[0] : "");
                  if (tipo != null) {
                     String heroi = parts.length > 1 ? parts[1] : pl.getName();
                     ChefesMundiais.TrofeuColocado tr = new ChefesMundiais.TrofeuColocado(
                        keyPos, tipo, b.getWorld().getName(), b.getX(), b.getY(), b.getZ(), heroi
                     );
                     this.trofeus.put(keyPos, tr);
                     this.spawnarEntidadesTrofeu(tr);
                     this.salvarTrofeus();
                     mao.setAmount(mao.getAmount() - 1);
                     pl.sendMessage(
                        Component.text(
                           "\ud83c\udfc6 " + tipo.nomeTrofeu + " exibido em 3D! (Agache + clique direito no pedestal para recolher)", NamedTextColor.GOLD
                        )
                     );
                     pl.playSound(b.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
                  }
               }
            } else {
               if (b.getType() == Material.CRYING_OBSIDIAN
                  && mao.getType() == Material.NETHER_STAR
                  && b.getRelative(1, 0, 0).getType() == Material.GOLD_BLOCK
                  && b.getRelative(-1, 0, 0).getType() == Material.GOLD_BLOCK
                  && b.getRelative(0, 0, 1).getType() == Material.GOLD_BLOCK
                  && b.getRelative(0, 0, -1).getType() == Material.GOLD_BLOCK) {
                  e.setCancelled(true);
                  mao.setAmount(mao.getAmount() - 1);
                  ChefesMundiais.TipoChefe tipo = ChefesMundiais.TipoChefe.values()[ThreadLocalRandom.current()
                     .nextInt(ChefesMundiais.TipoChefe.values().length)];
                  this.invocar(tipo, b.getLocation().add(0.5, 1.5, 0.5));
               }
            }
         }
      }
   }

   private static String posKey(String m, int x, int y, int z) {
      return m + "_" + x + "_" + y + "_" + z;
   }

   private void spawnarEntidadesTrofeu(ChefesMundiais.TrofeuColocado tr) {
      World w = Bukkit.getWorld(tr.mundo);
      if (w != null && w.isChunkLoaded(tr.x >> 4, tr.z >> 4)) {
         Location base = new Location(w, tr.x + 0.5, tr.y + 1.55, tr.z + 0.5);
         ItemDisplay id = w.spawn(base, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(tr.tipo.iconeTrofeu));
            d.setTransformation(new Transformation(new Vector3f(0.0F, 0.0F, 0.0F), new AxisAngle4f(), new Vector3f(0.85F, 0.85F, 0.85F), new AxisAngle4f()));
            d.setGlowing(true);
            d.addScoreboardTag("reinos_trofeu_" + tr.id);
         });
         TextDisplay td = w.spawn(
            base.clone().add(0.0, 0.75, 0.0),
            TextDisplay.class,
            d -> {
               d.text(
                  Component.text("\ud83c\udfc6 " + tr.tipo.nomeTrofeu + "\n", NamedTextColor.GOLD)
                     .append(Component.text("Conquistado por " + tr.conquistador, NamedTextColor.YELLOW))
               );
               d.setBillboard(Billboard.CENTER);
               d.setShadowed(true);
               d.addScoreboardTag("reinos_trofeu_" + tr.id);
            }
         );
         tr.itemDisplayId = id.getUniqueId();
         tr.textDisplayId = td.getUniqueId();
      }
   }

   private void removerEntidadesTrofeu(ChefesMundiais.TrofeuColocado tr) {
      if (tr.itemDisplayId != null && Bukkit.getEntity(tr.itemDisplayId) != null) {
         Bukkit.getEntity(tr.itemDisplayId).remove();
      }

      if (tr.textDisplayId != null && Bukkit.getEntity(tr.textDisplayId) != null) {
         Bukkit.getEntity(tr.textDisplayId).remove();
      }

      World w = Bukkit.getWorld(tr.mundo);
      if (w != null && w.isChunkLoaded(tr.x >> 4, tr.z >> 4)) {
         for (Entity en : w.getNearbyEntities(new Location(w, tr.x + 0.5, tr.y + 1.5, tr.z + 0.5), 2.0, 3.0, 2.0)) {
            if (en.getScoreboardTags().contains("reinos_trofeu_" + tr.id)) {
               en.remove();
            }
         }
      }
   }

   private void animarTrofeus() {
      this.anguloTrofeu = (this.anguloTrofeu + 0.14F) % (float) (Math.PI * 2);

      for (ChefesMundiais.TrofeuColocado tr : this.trofeus.values()) {
         World w = Bukkit.getWorld(tr.mundo);
         if (w != null && w.isChunkLoaded(tr.x >> 4, tr.z >> 4)) {
            if ((tr.itemDisplayId == null ? null : Bukkit.getEntity(tr.itemDisplayId)) instanceof ItemDisplay id && id.isValid()) {
               float bob = (float)Math.sin(this.anguloTrofeu * 2.0) * 0.1F;
               id.setTransformation(
                  new Transformation(
                     new Vector3f(0.0F, bob, 0.0F), new AxisAngle4f(this.anguloTrofeu, 0.0F, 1.0F, 0.0F), new Vector3f(0.85F, 0.85F, 0.85F), new AxisAngle4f()
                  )
               );
            } else {
               this.removerEntidadesTrofeu(tr);
               this.spawnarEntidadesTrofeu(tr);
            }
         }
      }
   }

   private void carregarTrofeus() {
      this.trofeus.clear();
      if (this.arqTrofeus.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arqTrofeus);
         ConfigurationSection sec = y.getConfigurationSection("trofeus");
         if (sec != null) {
            for (String id : sec.getKeys(false)) {
               ConfigurationSection s = sec.getConfigurationSection(id);
               if (s != null) {
                  ChefesMundiais.TipoChefe t = ChefesMundiais.TipoChefe.porChave(s.getString("tipo"));
                  if (t != null) {
                     this.trofeus
                        .put(
                           id,
                           new ChefesMundiais.TrofeuColocado(
                              id, t, s.getString("mundo", "world"), s.getInt("x"), s.getInt("y"), s.getInt("z"), s.getString("conquistador", "Herói")
                           )
                        );
                  }
               }
            }
         }
      }
   }

   private void salvarTrofeus() {
      YamlConfiguration y = new YamlConfiguration();

      for (ChefesMundiais.TrofeuColocado tr : this.trofeus.values()) {
         String k = "trofeus." + tr.id + ".";
         y.set(k + "tipo", tr.tipo.chave);
         y.set(k + "mundo", tr.mundo);
         y.set(k + "x", tr.x);
         y.set(k + "y", tr.y);
         y.set(k + "z", tr.z);
         y.set(k + "conquistador", tr.conquistador);
      }

      try {
         y.save(this.arqTrofeus);
      } catch (IOException var5) {
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length >= 1 && args[0].equalsIgnoreCase("gerar")) {
         if (s instanceof Player pl && pl.hasPermission("reinos.admin")) {
            ChefesMundiais.TipoChefe tipo = args.length >= 2 ? ChefesMundiais.TipoChefe.porChave(args[1]) : ChefesMundiais.TipoChefe.LORDE_VAMPIRO;
            if (tipo == null) {
               pl.sendMessage(Component.text("Tipos válidos: lorde_vampiro, leviata_atlante, colosso_forja.", NamedTextColor.RED));
               return true;
            } else {
               this.invocar(tipo, pl.getLocation().add(pl.getLocation().getDirection().multiply(4)));
               return true;
            }
         } else {
            s.sendMessage(Component.text("Apenas administradores podem gerar chefes por comando.", NamedTextColor.RED));
            return true;
         }
      } else {
         s.sendMessage(Component.text("━━━━ ☠ Chefes Mundiais & Troféus 3D ━━━━", NamedTextColor.GOLD));
         if (this.ativos.isEmpty()) {
            s.sendMessage(Component.text("Nenhum Chefe Mundial vivo no momento.", NamedTextColor.GRAY));
         } else {
            for (ChefesMundiais.ChefeAtivo ca : this.ativos.values()) {
               Entity e = Bukkit.getEntity(ca.entidadeId);
               if (e != null) {
                  Location l = e.getLocation();
                  s.sendMessage(
                     Component.text(
                        " " + ca.tipo.icone + " " + ca.tipo.nome + " em " + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ(), NamedTextColor.RED
                     )
                  );
               }
            }
         }

         s.sendMessage(
            Component.text(
               "Altar de Invocação: coloque 1 Obsidiana Chorona cercada por 4 Blocos de Ouro em cruz e clique direito com 1 Estrela do Nether!",
               NamedTextColor.AQUA
            )
         );
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!s.hasPermission("reinos.admin")) {
         return List.of();
      } else if (args.length == 1) {
         return List.of("gerar", "status");
      } else {
         return args.length == 2 && args[0].equalsIgnoreCase("gerar") ? Arrays.stream(ChefesMundiais.TipoChefe.values()).map(t -> t.chave).toList() : List.of();
      }
   }

   private static final class ChefeAtivo {
      final UUID entidadeId;
      final ChefesMundiais.TipoChefe tipo;
      final BossBar barra;
      final Map<UUID, Double> danoPorJogador = new HashMap<>();
      long proximoPoder;
      final long criadoEm = System.currentTimeMillis();

      ChefeAtivo(UUID entidadeId, ChefesMundiais.TipoChefe tipo, BossBar barra) {
         this.entidadeId = entidadeId;
         this.tipo = tipo;
         this.barra = barra;
         this.proximoPoder = System.currentTimeMillis() + 8000L;
      }
   }

   public static enum TipoChefe {
      LORDE_VAMPIRO(
         "lorde_vampiro",
         "Lorde Vampiro Ancestral",
         "\ud83e\udd87",
         EntityType.WITHER_SKELETON,
         340.0,
         11.0,
         Material.WITHER_SKELETON_SKULL,
         Material.NETHERITE_SWORD,
         Color.RED,
         "Troféu: Coroa do Lorde Vampiro"
      ),
      LEVIATA_ATLANTE(
         "leviata_atlante",
         "Leviatã Atlante",
         "\ud83d\udd31",
         EntityType.DROWNED,
         380.0,
         12.0,
         Material.HEART_OF_THE_SEA,
         Material.TRIDENT,
         Color.BLUE,
         "Troféu: Coração do Leviatã"
      ),
      COLOSSO_FORJA(
         "colosso_forja",
         "Colosso da Forja",
         "\ud83d\udd25",
         EntityType.IRON_GOLEM,
         440.0,
         13.0,
         Material.NETHERITE_INGOT,
         Material.MACE,
         Color.YELLOW,
         "Troféu: Bigorna do Colosso"
      );

      public final String chave;
      public final String nome;
      public final String icone;
      public final EntityType tipoEntidade;
      public final double vida;
      public final double dano;
      public final Material iconeTrofeu;
      public final Material arma;
      public final Color corBarra;
      public final String nomeTrofeu;

      private TipoChefe(
         String chave,
         String nome,
         String icone,
         EntityType tipoEntidade,
         double vida,
         double dano,
         Material iconeTrofeu,
         Material arma,
         Color corBarra,
         String nomeTrofeu
      ) {
         this.chave = chave;
         this.nome = nome;
         this.icone = icone;
         this.tipoEntidade = tipoEntidade;
         this.vida = vida;
         this.dano = dano;
         this.iconeTrofeu = iconeTrofeu;
         this.arma = arma;
         this.corBarra = corBarra;
         this.nomeTrofeu = nomeTrofeu;
      }

      public static ChefesMundiais.TipoChefe porChave(String s) {
         if (s == null) {
            return null;
         } else {
            for (ChefesMundiais.TipoChefe t : values()) {
               if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) {
                  return t;
               }
            }

            return null;
         }
      }
   }

   public static final class TrofeuColocado {
      public final String id;
      public final ChefesMundiais.TipoChefe tipo;
      public final String mundo;
      public final int x;
      public final int y;
      public final int z;
      public final String conquistador;
      public UUID itemDisplayId;
      public UUID textDisplayId;

      public TrofeuColocado(String id, ChefesMundiais.TipoChefe tipo, String mundo, int x, int y, int z, String conquistador) {
         this.id = id;
         this.tipo = tipo;
         this.mundo = mundo;
         this.x = x;
         this.y = y;
         this.z = z;
         this.conquistador = conquistador;
      }
   }
}
