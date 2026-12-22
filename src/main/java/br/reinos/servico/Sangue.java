package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.SangueRegras;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Particle.DustOptions;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Sangue implements Listener {
   private final ReinosPlugin p;
   private final NamespacedKey reserva;
   private final NamespacedKey atualizada;
   private int segundo;

   public Sangue(ReinosPlugin p) {
      this.p = p;
      this.reserva = new NamespacedKey(p, "sangue_restante");
      this.atualizada = new NamespacedKey(p, "sangue_atualizado");
   }

   public boolean vampiro(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j != null && j.raca == Raca.VAMPIRO;
   }

   public double nivel(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j == null ? 0.0 : SangueRegras.limitar(j.sangue);
   }

   public void tique() {
      this.segundo++;

      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (this.vampiro(pl) && this.p.aventura.jogando(pl) && !pl.isDead() && pl.getGameMode() != GameMode.CREATIVE && pl.getGameMode() != GameMode.SPECTATOR
            )
          {
            Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
            boolean voo = this.p.morcego != null && this.p.morcego.ativa(pl);
            boolean noiteEfetiva = Racas.noite(pl) || this.p.climaLocal != null && this.p.climaLocal.emNoiteLocal(pl.getLocation());
            double reservaMin = this.p.getConfig().getDouble("sangue.reserva-minutos", 20.0);
            double gasto = SangueRegras.consumo(1.0, reservaMin, voo, !noiteEfetiva);
            if (voo && this.p.arvore != null) {
               double base = SangueRegras.consumo(1.0, reservaMin, false, !noiteEfetiva);
               gasto = base + (gasto - base) * this.p.arvore.multSangueVoo(pl);
            }

            if (this.p.reliquias != null && this.p.reliquias.jogadorPossui(pl, Reliquias.TipoReliquia.CALICE_SANGUE)) {
               gasto *= 0.5;
            }

            if (this.p.pets != null) {
               gasto *= this.p.pets.multSanguePet(pl);
            }

            j.sangue = SangueRegras.limitar(j.sangue - gasto);
            if (j.sangue < 20.0) {
               pl.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40, 0, true, false, false));
            }

            if (j.sangue <= 0.0) {
               if (voo) {
                  this.p.morcego.encerrar(pl);
               }

               pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 0, true, false, false));
               if (this.segundo % 5 == 0 && pl.getHealth() > 2.0) {
                  pl.damage(1.0);
               }
            }

            if (this.segundo % 2 == 0) {
               pl.sendActionBar(
                  Component.text(
                     "\ud83e\ude78 Sangue "
                        + (int)Math.ceil(j.sangue)
                        + "%"
                        + (voo ? (noiteEfetiva ? " · voo noturno" : " · voo diurno") : "")
                        + (j.sangue < 20.0 ? " · alimente-se" : ""),
                     NamedTextColor.DARK_RED
                  )
               );
            }
         }
      }

      if (this.segundo % 30 == 0) {
         this.p.armazem.salvar();
      }
   }

   private boolean fonte(LivingEntity alvo) {
      if (!SangueRegras.fonteValida(alvo.getType().name(), Invocacoes.invocado(alvo))) {
         return false;
      } else {
         if (alvo instanceof Player outro) {
            Dados.Jogador j = this.p.armazem.jogadores.get(outro.getUniqueId());
            if (j != null && j.raca != null && (j.raca.queimaNoSol() || j.raca == Raca.MUMIA)) {
               return false;
            }
         }

         String id = this.p.vida.reinoDe(alvo);
         if (id != null) {
            Dados.Reino r = this.p.armazem.reinos.get(id);
            if (r != null) {
               Raca raça = this.p.vida.racaDo(r);
               if (raça.queimaNoSol() || raça == Raca.MUMIA) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void morder(EntityDamageByEntityEvent e) {
      if (e.getDamager() instanceof Player pl
         && this.vampiro(pl)
         && e.getEntity() instanceof LivingEntity alvo
         && !(e.getFinalDamage() <= 0.0)
         && this.p.combate.pode(pl, alvo)) {
         boolean agachado = pl.isSneaking();
         ItemStack off = pl.getInventory().getItemInOffHand();
         String id = this.p.itensSistemas.id(off);
         int capacidade = ItensSistemas.capacidade(id);
         int conteudo = this.p.itensSistemas.sangue(off);
         if (agachado && off.getType() == Material.GLASS_BOTTLE) {
            id = "frasco_sangue";
            capacidade = 25;
            conteudo = 0;
         }

         if (agachado && off.getType() == Material.BUCKET) {
            id = "balde_sangue";
            capacidade = 100;
            conteudo = 0;
         }

         boolean recipiente = agachado && capacidade > 0;
         if (agachado || !(this.nivel(pl) >= 98.0)) {
            if (!this.fonte(alvo)) {
               if (agachado) {
                  pl.sendActionBar(Component.text("\ud83e\ude78 Esta criatura não possui sangue vivo.", NamedTextColor.GRAY));
               }
            } else {
               int espaco = recipiente ? capacidade - conteudo : (int)Math.ceil(100.0 - this.nivel(pl));
               if (espaco > 0) {
                  PersistentDataContainer dados = alvo.getPersistentDataContainer();
                  long agora = System.currentTimeMillis();
                  double maximo = alvo.getAttribute(Attribute.MAX_HEALTH) == null ? 100.0 : alvo.getAttribute(Attribute.MAX_HEALTH).getValue() * 5.0;
                  double anterior = dados.getOrDefault(this.reserva, PersistentDataType.DOUBLE, maximo);
                  long antes = dados.getOrDefault(this.atualizada, PersistentDataType.LONG, agora);
                  double disponivel = Math.min(maximo, anterior + Math.max(0L, agora - antes) * maximo / 1800000.0);
                  int quantidade = SangueRegras.extrair(e.getFinalDamage(), alvo.getHealth(), disponivel, espaco);
                  if (quantidade <= 0) {
                     if (agachado) {
                        pl.sendActionBar(Component.text("\ud83e\ude78 Sangue desta criatura esgotado no momento.", NamedTextColor.GRAY));
                     }
                  } else {
                     dados.set(this.reserva, PersistentDataType.DOUBLE, disponivel - quantidade);
                     dados.set(this.atualizada, PersistentDataType.LONG, agora);
                     if (recipiente) {
                        ItemStack cheio = this.p.itensSistemas.criar(id, conteudo + quantidade);
                        if (off.getAmount() > 1) {
                           off.subtract(1);
                           pl.getInventory().setItemInOffHand(off);
                           ItensSistemas.entregar(pl, cheio);
                        } else {
                           pl.getInventory().setItemInOffHand(cheio);
                        }

                        pl.sendActionBar(Component.text("\ud83e\ude78 +" + quantidade + " sangue coletado no recipiente!", NamedTextColor.DARK_RED));
                     } else {
                        double novo = SangueRegras.limitar(this.nivel(pl) + quantidade);
                        this.p.armazem.jogadores.get(pl.getUniqueId()).sangue = novo;
                        pl.sendActionBar(
                           Component.text("\ud83e\ude78 +" + quantidade + "% sangue (agora " + (int)Math.ceil(novo) + "%)", NamedTextColor.DARK_RED)
                        );
                     }

                     pl.getWorld().spawnParticle(Particle.DUST, alvo.getEyeLocation(), 8, 0.15, 0.15, 0.15, new DustOptions(Color.fromRGB(140, 5, 20), 1.0F));
                     pl.playSound(pl.getLocation(), Sound.ENTITY_GENERIC_DRINK, 0.7F, 0.8F);
                  }
               }
            }
         }
      }
   }

   private boolean consumirRecipiente(Player pl, EquipmentSlot hand, ItemStack item) {
      String id = this.p.itensSistemas.id(item);
      if (ItensSistemas.capacidade(id) == 0) {
         return false;
      } else if (!this.vampiro(pl)) {
         pl.sendMessage("Apenas vampiros se alimentam desse sangue.");
         return true;
      } else if (this.nivel(pl) >= 100.0) {
         pl.sendMessage("Sua reserva de sangue já está cheia.");
         return true;
      } else {
         int disponivel = this.p.itensSistemas.sangue(item);
         int beber = Math.min(disponivel, Math.min(25, (int)Math.ceil(100.0 - this.nivel(pl))));
         if (beber <= 0) {
            pl.sendMessage("Este recipiente está vazio.");
            return true;
         } else {
            double novo = SangueRegras.limitar(this.nivel(pl) + beber);
            this.p.armazem.jogadores.get(pl.getUniqueId()).sangue = novo;
            ItemStack resto = disponivel > beber
               ? this.p.itensSistemas.criar(id, disponivel - beber)
               : new ItemStack("balde_sangue".equals(id) ? Material.BUCKET : Material.GLASS_BOTTLE);
            PlayerInventory inv = pl.getInventory();
            if (hand == EquipmentSlot.OFF_HAND) {
               inv.setItemInOffHand(resto);
            } else {
               inv.setItemInMainHand(resto);
            }

            this.p.armazem.salvar();
            pl.playSound(pl.getLocation(), Sound.ENTITY_GENERIC_DRINK, 1.0F, 0.8F);
            pl.sendActionBar(Component.text("\ud83e\ude78 Bebeu +" + beber + "% sangue (agora " + (int)Math.ceil(novo) + "%)", NamedTextColor.DARK_RED));
            return true;
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void beberCliqueRapido(PlayerInteractEvent e) {
      if (e.getHand() != null && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) {
         ItemStack item = e.getItem();
         if (item != null) {
            String id = this.p.itensSistemas.id(item);
            if (ItensSistemas.capacidade(id) != 0) {
               Player pl = e.getPlayer();
               if (!"balde_sangue".equals(id) || !pl.isSneaking()) {
                  if (!"balde_sangue".equals(id) || e.getClickedBlock() == null || !(this.nivel(pl) >= 100.0) || this.p.itensSistemas.sangue(item) != 100) {
                     if (this.consumirRecipiente(pl, e.getHand(), item)) {
                        e.setCancelled(true);
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void beber(PlayerItemConsumeEvent e) {
      String id = this.p.itensSistemas.id(e.getItem());
      if (ItensSistemas.capacidade(id) != 0) {
         e.setCancelled(true);
         Player pl = e.getPlayer();
         PlayerInventory inv = pl.getInventory();
         ItemStack atual = e.getHand() == EquipmentSlot.OFF_HAND ? inv.getItemInOffHand() : inv.getItemInMainHand();
         if (ItensSistemas.capacidade(this.p.itensSistemas.id(atual)) != 0) {
            this.consumirRecipiente(pl, e.getHand(), atual);
         }
      }
   }
}
