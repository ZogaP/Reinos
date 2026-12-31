package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Progresso;
import br.reinos.modelo.Raca;
import br.reinos.regras.ArvoreHabilidades;
import br.reinos.regras.SangueRegras;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class ArvoreService implements Listener {
   private static final TextColor OURO = TextColor.color(14725194);
   private final ReinosPlugin p;
   private final Map<UUID, Long> cdRoubo = new HashMap<>();
   private final Map<UUID, Long> cdProc = new HashMap<>();
   private final Map<UUID, Long> cdEmergencia = new HashMap<>();

   public ArvoreService(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getOnlinePlayers().forEach(this::aplicarAtributos);
   }

   public ArvoreHabilidades.Bonus bonus(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j == null ? new ArvoreHabilidades.Bonus() : ArvoreHabilidades.calcular(j.aventura, j.raca, j.classe);
   }

   public double multRecarga(Player pl) {
      return Math.max(0.55, 1.0 - this.bonus(pl).redRecarga);
   }

   public double multSangueVoo(Player pl) {
      return Math.max(0.45, 1.0 - this.bonus(pl).redSangueVoo);
   }

   private void setMod(Player pl, Attribute attr, String sufixo, double valor, Operation op) {
      AttributeInstance inst = pl.getAttribute(attr);
      if (inst != null) {
         NamespacedKey k = new NamespacedKey(this.p, "arvore_" + sufixo);
         inst.getModifiers().stream().filter(m -> m.getKey().equals(k)).toList().forEach(inst::removeModifier);
         if (Math.abs(valor) > 1.0E-6) {
            inst.addModifier(new AttributeModifier(k, valor, op));
         }
      }
   }

   public void aplicarAtributos(Player pl) {
      if (pl != null && pl.isOnline()) {
         ArvoreHabilidades.Bonus b = this.bonus(pl);
         this.setMod(pl, Attribute.MAX_HEALTH, "vida", b.vidaExtra, Operation.ADD_NUMBER);
         this.setMod(pl, Attribute.ARMOR, "armadura", b.armadura, Operation.ADD_NUMBER);
         this.setMod(pl, Attribute.ATTACK_SPEED, "vel_ataque", b.velAtaque, Operation.ADD_SCALAR);
         this.setMod(pl, Attribute.MOVEMENT_SPEED, "vel_mov", b.velMovimento, Operation.ADD_SCALAR);
         this.setMod(pl, Attribute.BLOCK_BREAK_SPEED, "vel_quebra", b.velQuebra, Operation.ADD_SCALAR);
         this.setMod(pl, Attribute.BLOCK_INTERACTION_RANGE, "alcance_bloco", b.alcanceBloco, Operation.ADD_NUMBER);
         this.setMod(pl, Attribute.KNOCKBACK_RESISTANCE, "knockback", b.resistEmpurrao, Operation.ADD_NUMBER);
         this.setMod(pl, Attribute.FALL_DAMAGE_MULTIPLIER, "queda", -b.redDanoQueda, Operation.ADD_NUMBER);
         AttributeInstance maxHp = pl.getAttribute(Attribute.MAX_HEALTH);
         if (maxHp != null && pl.getHealth() > maxHp.getValue()) {
            pl.setHealth(maxHp.getValue());
         }
      }
   }

   @EventHandler
   public void entrou(PlayerJoinEvent e) {
      Bukkit.getScheduler().runTaskLater(this.p, () -> this.aplicarAtributos(e.getPlayer()), 10L);
   }

   @EventHandler
   public void renasceu(PlayerRespawnEvent e) {
      Bukkit.getScheduler().runTaskLater(this.p, () -> this.aplicarAtributos(e.getPlayer()), 5L);
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      UUID u = e.getPlayer().getUniqueId();
      this.cdRoubo.remove(u);
      this.cdProc.remove(u);
      this.cdEmergencia.remove(u);
   }

   private static ItemStack icone(Material m, String nome, TextColor cor, List<String> lore, boolean brilho) {
      ItemStack it = new ItemStack(m == null ? Material.PAPER : m);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text(nome, cor));
      List<Component> l = new ArrayList<>();

      for (String s : lore) {
         l.add(Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
      }

      it.setData(DataComponentTypes.LORE, ItemLore.lore(l));
      it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
      if (brilho) {
         it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      }

      return it;
   }

   public void abrir(Player pl, ArvoreHabilidades.Ramo aba) {
      Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
      if (!j.escolheuOrigem()) {
         pl.sendMessage(Component.text("Escolha sua raça e classe primeiro no Salão das Origens.", NamedTextColor.RED));
      } else {
         Progresso a = j.aventura;
         ArvoreHabilidades.Bonus b = ArvoreHabilidades.calcular(a, j.raca, j.classe);
         ArvoreService.HolderArvore h = new ArvoreService.HolderArvore(pl.getUniqueId(), aba);
         h.inv = Bukkit.createInventory(h, 54, Component.text("Árvore · " + aba.titulo, OURO));
         int[] slotsAba = new int[]{1, 3, 5, 7};
         ArvoreHabilidades.Ramo[] ramos = new ArvoreHabilidades.Ramo[]{
            ArvoreHabilidades.Ramo.RACA, ArvoreHabilidades.Ramo.CLASSE, ArvoreHabilidades.Ramo.COMBATE, ArvoreHabilidades.Ramo.IMPERIO
         };
         Material[] matsAba = new Material[]{Material.AMETHYST_SHARD, j.classe.icone, Material.DIAMOND_SWORD, Material.GOLDEN_PICKAXE};
         String[] nomesAba = new String[]{
            "\ud83e\uddec Raça: " + j.raca.nome(j.sexo), "⚔ Classe: " + j.classe.nome, "\ud83d\udee1 Combate & Guerra", "⚒ Império & Sobrevivência"
         };

         for (int i = 0; i < 4; i++) {
            boolean ativa = ramos[i] == aba;
            List<ArvoreHabilidades.No> listaRamo = ArvoreHabilidades.nosDoRamo(ramos[i], j.raca, j.classe);
            int gastosRamo = listaRamo.stream().mapToInt(nx -> a.nivelNo(nx.id())).sum();
            int maxRamo = listaRamo.stream().mapToInt(ArvoreHabilidades.No::maxNivel).sum();
            h.inv
               .setItem(
                  slotsAba[i],
                  icone(
                     matsAba[i],
                     nomesAba[i],
                     (TextColor)(ativa ? OURO : NamedTextColor.YELLOW),
                     List.of(
                        ramos[i].subtitulo,
                        "Investido neste ramo: " + gastosRamo + "/" + maxRamo,
                        ativa ? "✔ Aba atual aberta" : "▶ Clique para abrir esta árvore"
                     ),
                     ativa
                  )
               );
         }

         List<String> resumo = new ArrayList<>();
         resumo.add("Nível pessoal: " + a.nivel() + "/20 (XP " + a.xp + ")");
         resumo.add("Pontos livres da Árvore: " + a.pontosArvoreLivres() + " (gastos: " + a.pontosArvoreGastos() + "/" + a.pontosArvoreTotais() + ")");
         if (b.vidaExtra > 0.0) {
            resumo.add("• Vida extra: +" + b.vidaExtra / 2.0 + " corações");
         }

         if (b.armadura > 0.0) {
            resumo.add("• Armadura: +" + String.format(Locale.ROOT, "%.1f", b.armadura));
         }

         if (b.danoCorpo > 0.0) {
            resumo.add("• Dano corpo a corpo: +" + Math.round(b.danoCorpo * 100.0) + "%");
         }

         if (b.danoProjetil > 0.0) {
            resumo.add("• Dano projétil/mágico: +" + Math.round(b.danoProjetil * 100.0) + "%");
         }

         if (b.esquiva > 0.0) {
            resumo.add("• Esquiva: +" + Math.round(b.esquiva * 100.0) + "%");
         }

         if (b.redDanoGeral > 0.0) {
            resumo.add("• Redução de dano: -" + Math.round(b.redDanoGeral * 100.0) + "%");
         }

         if (b.redRecarga > 0.0) {
            resumo.add("• Recarga habilidades: -" + Math.round(b.redRecarga * 100.0) + "%");
         }

         if (b.velQuebra > 0.0) {
            resumo.add("• Vel. mineração: +" + Math.round(b.velQuebra * 100.0) + "%");
         }

         if (!b.keystones.isEmpty()) {
            resumo.add("★ Keystones ativas: " + b.keystones.size());
         }

         if (resumo.size() == 2) {
            resumo.add("Clique nos nós abaixo para montar sua build!");
         }

         h.inv.setItem(4, icone(Material.NETHER_STAR, "✦ Sua Build (" + a.pontosArvoreLivres() + " pts)", OURO, resumo, a.pontosArvoreLivres() > 0));
         this.desenharConexoes(h.inv, aba, a, j.raca, j.classe);

         for (ArvoreHabilidades.No n : ArvoreHabilidades.nosDoRamo(aba, j.raca, j.classe)) {
            int nv = a.nivelNo(n.id());
            boolean max = nv >= n.maxNivel();
            String bloq = ArvoreHabilidades.motivoBloqueio(a, n);
            boolean pode = bloq == null;
            Material mat = Material.matchMaterial(n.icone());
            if (mat == null) {
               mat = Material.BOOK;
            }

            TextColor cor = (TextColor)(max ? NamedTextColor.GREEN : (pode ? OURO : (nv > 0 ? NamedTextColor.YELLOW : NamedTextColor.RED)));
            List<String> lore = new ArrayList<>();
            lore.add("Nível: " + nv + "/" + n.maxNivel() + (n.ehKeystone() ? " · KEYSTONE" : ""));
            lore.add(n.descricao());
            if (n.exclusivoCom() != null) {
               ArvoreHabilidades.No ex = ArvoreHabilidades.porId(n.exclusivoCom());
               lore.add("⚡ Escolha exclusiva (bloqueia: " + (ex == null ? "" : ex.nome()) + ")");
            }

            lore.add("");
            if (max) {
               lore.add("✔ Talento no máximo!");
            } else if (pode) {
               lore.add("▶ Clique para investir 1 ponto");
            } else {
               lore.add("✖ " + bloq);
            }

            h.inv.setItem(n.slot(), icone(mat, n.nome() + " [" + nv + "/" + n.maxNivel() + "]", cor, lore, nv > 0));
            h.nos.put(n.slot(), n.id());
         }

         h.inv
            .setItem(
               45,
               icone(
                  Material.ENCHANTED_BOOK,
                  "\ud83d\udcd8 Talentos Clássicos (" + a.pontos(j.classe) + " pts)",
                  NamedTextColor.AQUA,
                  List.of("Ritmo, Alcance, Controle e Prova de " + j.classe.nome, "▶ Clique para abrir os talentos clássicos da classe"),
                  a.pontos(j.classe) > 0
               )
            );
         h.inv
            .setItem(
               49,
               icone(
                  Material.WRITABLE_BOOK,
                  "\ud83d\udcd6 Missões & XP (/missoes)",
                  NamedTextColor.YELLOW,
                  List.of("Complete missões para subir seu nível pessoal", "Cada nível novo dá +1 ponto na Árvore de Habilidades!"),
                  false
               )
            );
         h.inv
            .setItem(
               53,
               icone(
                  Material.GRINDSTONE,
                  "♻ Redistribuir Árvore",
                  NamedTextColor.RED,
                  List.of("Devolve todos os " + a.pontosArvoreGastos() + " pontos gastos na Árvore", "Permite testar outra build (fora de combate)."),
                  false
               )
            );
         pl.openInventory(h.inv);
      }
   }

   private void desenharConexoes(Inventory inv, ArvoreHabilidades.Ramo aba, Progresso a, Raca raca, Classe classe) {
      if (aba == ArvoreHabilidades.Ramo.RACA) {
         this.colocarTrilho(inv, 12, a, "r_" + raca.chave() + "_raiz", 1);
         this.colocarTrilho(inv, 14, a, "r_" + raca.chave() + "_raiz", 1);
         this.colocarTrilho(inv, 29, a, "r_" + raca.chave() + "_a", 2);
         this.colocarTrilho(inv, 33, a, "r_" + raca.chave() + "_b", 2);
      } else if (aba == ArvoreHabilidades.Ramo.CLASSE) {
         String cp = "c_" + classe.name().toLowerCase(Locale.ROOT) + "_";
         this.colocarTrilho(inv, 29, a, cp + "a2", 2);
         this.colocarTrilho(inv, 33, a, cp + "b2", 2);
      } else if (aba == ArvoreHabilidades.Ramo.COMBATE) {
         this.colocarTrilho(inv, 29, a, "cb_dps2", 2);
         this.colocarTrilho(inv, 31, a, "cb_tnk2", 2);
         this.colocarTrilho(inv, 33, a, "cb_mob2", 2);
      } else if (aba == ArvoreHabilidades.Ramo.IMPERIO) {
         this.colocarTrilho(inv, 29, a, "im_min2", 2);
         this.colocarTrilho(inv, 33, a, "im_eco2", 2);
      }
   }

   private void colocarTrilho(Inventory inv, int slot, Progresso a, String reqId, int reqNv) {
      int atual = a.nivelNo(reqId);
      Material mat = atual >= reqNv ? Material.LIME_STAINED_GLASS_PANE : (atual > 0 ? Material.YELLOW_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE);
      inv.setItem(
         slot,
         icone(
            mat,
            atual >= reqNv ? "✦ Desbloqueado" : "· Requisito: " + atual + "/" + reqNv,
            atual >= reqNv ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY,
            List.of(),
            false
         )
      );
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof ArvoreService.HolderArvore h) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl && h.dono.equals(pl.getUniqueId())) {
            if (e.getClickedInventory() == e.getView().getTopInventory()) {
               int slot = e.getRawSlot();
               if (slot == 1) {
                  this.abrir(pl, ArvoreHabilidades.Ramo.RACA);
               } else if (slot == 3) {
                  this.abrir(pl, ArvoreHabilidades.Ramo.CLASSE);
               } else if (slot == 5) {
                  this.abrir(pl, ArvoreHabilidades.Ramo.COMBATE);
               } else if (slot == 7) {
                  this.abrir(pl, ArvoreHabilidades.Ramo.IMPERIO);
               } else if (slot == 45) {
                  this.p.aventura.talentosClassicos(pl);
               } else if (slot == 49) {
                  pl.closeInventory();
                  this.p.aventura.livro(pl);
               } else if (slot != 53) {
                  String noId = h.nos.get(slot);
                  if (noId != null) {
                     if (!this.p.aventura.emCombate(pl) && (this.p.utilidades == null || !this.p.utilidades.emCombatePvp(pl))) {
                        ArvoreHabilidades.No n = ArvoreHabilidades.porId(noId);
                        Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
                        String err = ArvoreHabilidades.motivoBloqueio(j.aventura, n);
                        if (err != null) {
                           pl.sendMessage(Component.text("✖ " + err, NamedTextColor.RED));
                           pl.playSound(pl.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8F, 1.0F);
                        } else {
                           ArvoreHabilidades.investir(j.aventura, n);
                           this.aplicarAtributos(pl);
                           this.p.armazem.salvar();
                           pl.playSound(pl.getLocation(), n.ehKeystone() ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9F, 1.2F);
                           pl.sendMessage(
                              Component.text(
                                 "✦ Habilidade aprimorada: " + n.nome() + " (" + j.aventura.nivelNo(n.id()) + "/" + n.maxNivel() + ")!", NamedTextColor.GOLD
                              )
                           );
                           this.abrir(pl, h.aba);
                        }
                     } else {
                        pl.sendMessage(Component.text("Espere sair de combate para investir pontos.", NamedTextColor.RED));
                     }
                  }
               } else if (!this.p.aventura.emCombate(pl) && (this.p.utilidades == null || !this.p.utilidades.emCombatePvp(pl))) {
                  Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
                  j.aventura.limparArvore();
                  this.aplicarAtributos(pl);
                  this.p.armazem.salvar();
                  pl.playSound(pl.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.8F, 1.1F);
                  pl.sendMessage(Component.text("♻ Todos os pontos da Árvore de Habilidades foram devolvidos!", NamedTextColor.GREEN));
                  this.abrir(pl, h.aba);
               } else {
                  pl.sendMessage(Component.text("Espere sair de combate para redistribuir a árvore.", NamedTextColor.RED));
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof ArvoreService.HolderArvore) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void combate(EntityDamageByEntityEvent e) {
      if (!(e.getFinalDamage() <= 0.0)) {
         Player atk = null;
         boolean projetil = false;
         if (e.getDamager() instanceof Player pl) {
            atk = pl;
         } else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl) {
            atk = pl;
            projetil = true;
         }

         if (atk != null && e.getEntity() instanceof LivingEntity alvo && this.p.aventura.jogando(atk)) {
            ArvoreHabilidades.Bonus b = this.bonus(atk);
            double mult = 1.0;
            if (projetil) {
               mult += b.danoProjetil;
            } else {
               mult += b.danoCorpo;
            }

            boolean noite = Racas.noite(atk) || this.p.climaLocal != null && this.p.climaLocal.emNoiteLocal(atk.getLocation());
            if (noite && b.danoNoite > 0.0) {
               mult += b.danoNoite;
            }

            boolean agua = atk.isInWaterOrRain() || this.p.climaLocal != null && this.p.climaLocal.emChuvaLocal(atk.getLocation());
            if (agua && b.danoAgua > 0.0) {
               mult += b.danoAgua;
            }

            AttributeInstance maxAlvo = alvo.getAttribute(Attribute.MAX_HEALTH);
            if (b.danoBaixaVida > 0.0 && maxAlvo != null && alvo.getHealth() / maxAlvo.getValue() <= 0.4) {
               mult += b.danoBaixaVida;
            }

            if (b.danoCostas > 0.0 && !projetil) {
               Vector dirAlvo = alvo.getLocation().getDirection().setY(0).normalize();
               Vector dirAtk = atk.getLocation().getDirection().setY(0).normalize();
               if (dirAlvo.dot(dirAtk) > 0.35) {
                  mult += b.danoCostas;
               }
            }

            if (mult > 1.0) {
               e.setDamage(e.getDamage() * mult);
            }

            long agora = System.currentTimeMillis();
            if (b.rouboVida > 0.0 && agora >= this.cdRoubo.getOrDefault(atk.getUniqueId(), 0L)) {
               this.cdRoubo.put(atk.getUniqueId(), agora + 1500L);
               AttributeInstance mAtk = atk.getAttribute(Attribute.MAX_HEALTH);
               if (mAtk != null && !atk.isDead()) {
                  atk.setHealth(Math.min(mAtk.getValue(), atk.getHealth() + b.rouboVida));
               }
            }

            if (!b.keystones.isEmpty() && agora >= this.cdProc.getOrDefault(atk.getUniqueId(), 0L)) {
               boolean aplicou = false;
               if (b.keystones.contains("r_elfo_sombrio_ka") && noite
                  || b.keystones.contains("r_anansi_ka")
                  || b.keystones.contains("c_assassino_kb")
                  || b.keystones.contains("c_alquimista_ka")) {
                  alvo.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 80, 0));
                  aplicou = true;
               }

               if (b.keystones.contains("r_draconiano_ka") || b.keystones.contains("r_kitsune_ka") || b.keystones.contains("c_mago_ka")) {
                  alvo.setFireTicks(Math.max(alvo.getFireTicks(), 80));
                  aplicou = true;
               }

               if (b.keystones.contains("r_morto_vivo_ka") || b.keystones.contains("c_necromante_ka")) {
                  alvo.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 0));
                  aplicou = true;
               }

               if (b.keystones.contains("r_tritao_ka")
                  || b.keystones.contains("r_goblin_kb")
                  || b.keystones.contains("r_saci_kb")
                  || b.keystones.contains("r_anansi_ka")
                  || b.keystones.contains("r_arboreo_kb")
                  || b.keystones.contains("c_xama_ka")) {
                  alvo.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0));
                  aplicou = true;
               }

               if (b.keystones.contains("r_elfo_ka") || b.keystones.contains("r_fada_ka") || b.keystones.contains("c_paladino_kb")) {
                  alvo.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0));
                  aplicou = true;
               }

               if (b.keystones.contains("r_mumia_ka")) {
                  alvo.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 0));
                  aplicou = true;
               }

               if (aplicou) {
                  this.cdProc.put(atk.getUniqueId(), agora + 5000L);
               }
            }
         }

         if (e.getEntity() instanceof Player def && this.p.aventura.jogando(def)) {
            ArvoreHabilidades.Bonus bd = this.bonus(def);
            if (bd.esquiva > 0.0 && ThreadLocalRandom.current().nextDouble() < bd.esquiva) {
               e.setCancelled(true);
               def.getWorld().playSound(def.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 0.45F, 1.8F);
               def.getWorld().spawnParticle(Particle.CLOUD, def.getLocation().add(0.0, 1.0, 0.0), 6, 0.3, 0.3, 0.3, 0.04);
               BarraAcao.enviar(def, Component.text("✦ Esquivou!", NamedTextColor.AQUA));
               if (bd.keystones.contains("cb_kmob") || bd.keystones.contains("r_gnomo_kb") || bd.keystones.contains("r_saci_ka")) {
                  def.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1));
                  if (bd.keystones.contains("r_saci_ka")) {
                     def.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 80, 1));
                  }
               }

               return;
            }

            if (bd.redDanoGeral > 0.0) {
               e.setDamage(e.getDamage() * (1.0 - bd.redDanoGeral));
            }

            AttributeInstance mDef = def.getAttribute(Attribute.MAX_HEALTH);
            double apos = def.getHealth() - e.getFinalDamage();
            if (mDef != null && apos > 0.0 && apos / mDef.getValue() <= 0.35 && !bd.keystones.isEmpty()) {
               long agorax = System.currentTimeMillis();
               if (agorax >= this.cdEmergencia.getOrDefault(def.getUniqueId(), 0L)) {
                  boolean ativou = false;
                  if (bd.keystones.contains("r_vampiro_kb")
                     || bd.keystones.contains("r_elfo_sombrio_kb")
                     || bd.keystones.contains("r_kitsune_kb")
                     || bd.keystones.contains("c_ladino_kb")) {
                     def.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 90, 0));
                     def.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 90, 1));
                     if (bd.keystones.contains("r_vampiro_kb")) {
                        def.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
                     }

                     ativou = true;
                  } else if (bd.keystones.contains("r_morto_vivo_kb") || bd.keystones.contains("c_clerigo_kb")) {
                     def.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 1));
                     def.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
                     ativou = true;
                  }

                  if (ativou) {
                     this.cdEmergencia.put(def.getUniqueId(), agorax + 45000L);
                     BarraAcao.enviar(def, Component.text("✦ Keystone ativada!", NamedTextColor.LIGHT_PURPLE));
                     def.playSound(def.getLocation(), Sound.ITEM_TOTEM_USE, 0.45F, 1.4F);
                  }
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void abate(EntityDeathEvent e) {
      Player pl = e.getEntity().getKiller();
      if (pl != null && this.p.aventura.jogando(pl) && e.getEntity() instanceof Monster) {
         ArvoreHabilidades.Bonus b = this.bonus(pl);
         if (b.coroasAbate > 0.0 && ThreadLocalRandom.current().nextDouble() < 0.35) {
            double ganho = Math.round((1.5 + b.coroasAbate * 6.0) * 10.0) / 10.0;
            Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
            j.coroas += ganho;
            BarraAcao.enviar(pl, Component.text("+ " + Diplomacia.fmt(ganho) + " coroas (Árvore)", NamedTextColor.GOLD));
         }

         if (b.keystones.contains("r_vampiro_ka")) {
            Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
            j.sangue = SangueRegras.limitar(j.sangue + 15.0);
            pl.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 120, 0));
         }

         if (b.keystones.contains("r_humano_ka")
            || b.keystones.contains("r_orc_ka")
            || b.keystones.contains("r_licantropo_ka")
            || b.keystones.contains("c_berserker_ka")) {
            pl.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0));
            if (b.keystones.contains("r_orc_ka")) {
               pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 0));
            }

            if (b.keystones.contains("r_licantropo_ka") || b.keystones.contains("c_berserker_ka")) {
               pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 0));
            }
         }

         if (b.keystones.contains("r_elfo_kb")
            || b.keystones.contains("r_fada_ka")
            || b.keystones.contains("r_valhalla_ka")
            || b.keystones.contains("r_arboreo_ka")
            || b.keystones.contains("c_paladino_ka")
            || b.keystones.contains("c_necromante_ka")) {
            AttributeInstance m = pl.getAttribute(Attribute.MAX_HEALTH);
            if (m != null) {
               pl.setHealth(Math.min(m.getValue(), pl.getHealth() + 2.0));
            }
         }

         if ((b.keystones.contains("r_goblin_ka") || b.keystones.contains("im_keco")) && ThreadLocalRandom.current().nextDouble() < 0.25) {
            e.getDrops().add(new ItemStack(Material.GOLD_NUGGET, 2));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void minerar(BlockBreakEvent e) {
      Player pl = e.getPlayer();
      if (this.p.aventura.jogando(pl)) {
         Block b = e.getBlock();
         Material m = b.getType();
         if (m.name().endsWith("_ORE")) {
            ItemStack mao = pl.getInventory().getItemInMainHand();
            if (!mao.containsEnchantment(Enchantment.SILK_TOUCH)) {
               ArvoreHabilidades.Bonus bn = this.bonus(pl);
               if (bn.dropMinerio > 0.0 && ThreadLocalRandom.current().nextDouble() < bn.dropMinerio) {
                  Material extra = switch (m) {
                     case COAL_ORE, DEEPSLATE_COAL_ORE -> Material.COAL;
                     case IRON_ORE, DEEPSLATE_IRON_ORE -> Material.RAW_IRON;
                     case COPPER_ORE, DEEPSLATE_COPPER_ORE -> Material.RAW_COPPER;
                     case GOLD_ORE, DEEPSLATE_GOLD_ORE -> Material.RAW_GOLD;
                     case REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE -> Material.REDSTONE;
                     case LAPIS_ORE, DEEPSLATE_LAPIS_ORE -> Material.LAPIS_LAZULI;
                     case DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE -> Material.DIAMOND;
                     case EMERALD_ORE, DEEPSLATE_EMERALD_ORE -> Material.EMERALD;
                     case NETHER_QUARTZ_ORE -> Material.QUARTZ;
                     case NETHER_GOLD_ORE -> Material.GOLD_NUGGET;
                     default -> null;
                  };
                  if (extra != null) {
                     b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), new ItemStack(extra, 1));
                     BarraAcao.enviar(pl, Component.text("✦ Drop extra de mineração!", NamedTextColor.AQUA));
                  }
               }
            }
         }
      }
   }

   private static final class HolderArvore implements InventoryHolder {
      final UUID dono;
      final ArvoreHabilidades.Ramo aba;
      final Map<Integer, String> nos = new HashMap<>();
      Inventory inv;

      HolderArvore(UUID dono, ArvoreHabilidades.Ramo aba) {
         this.dono = dono;
         this.aba = aba;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }
}
