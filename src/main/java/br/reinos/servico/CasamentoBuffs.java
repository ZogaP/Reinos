package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class CasamentoBuffs {
   private final ReinosPlugin p;
   private final Map<UUID, Long> recargaTp = new HashMap<>();

   public CasamentoBuffs(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 60L);
   }

   public Player conjugeOnline(Player pl) {
      Dados.Casamento c = this.p.armazem.casamentoDe(pl.getUniqueId());
      if (c != null && c.nobreNpc == null && c.a != null && c.b != null) {
         UUID outro = pl.getUniqueId().equals(c.a) ? c.b : c.a;
         return Bukkit.getPlayer(outro);
      } else {
         return null;
      }
   }

   public boolean pertoDoConjuge(Player pl) {
      Player par = this.conjugeOnline(pl);
      return par != null && par.getWorld().equals(pl.getWorld()) ? par.getLocation().distanceSquared(pl.getLocation()) <= 576.0 : false;
   }

   public double multXpConjuge(Player pl) {
      return this.pertoDoConjuge(pl) ? 1.1 : 1.0;
   }

   public void teleportarConjuge(Player pl) {
      if (this.p.aventura != null && this.p.aventura.emCombate(pl)) {
         pl.sendMessage(Component.text("Saia de combate antes de usar /casar tp.", NamedTextColor.RED));
      } else {
         Player par = this.conjugeOnline(pl);
         if (par == null) {
            pl.sendMessage(Component.text("Seu cônjuge precisa estar online para teleportar (não vale para casamento NPC).", NamedTextColor.RED));
         } else if (this.p.aventura != null && this.p.aventura.emCombate(par)) {
            pl.sendMessage(Component.text(par.getName() + " está em combate no momento!", NamedTextColor.RED));
         } else {
            long agora = System.currentTimeMillis();
            long falta = this.recargaTp.getOrDefault(pl.getUniqueId(), 0L) - agora;
            if (falta > 0L) {
               pl.sendMessage(Component.text("Aguarde " + (falta / 1000L + 1L) + "s para usar /casar tp novamente.", NamedTextColor.YELLOW));
            } else {
               this.recargaTp.put(pl.getUniqueId(), agora + 180000L);
               pl.teleport(par.getLocation());
               pl.getWorld().spawnParticle(Particle.HEART, par.getLocation().add(0.0, 1.8, 0.0), 10, 0.5, 0.4, 0.5);
               pl.sendMessage(Component.text("\ud83d\udc8d Teleportado até " + par.getName() + "!", NamedTextColor.LIGHT_PURPLE));
               par.sendMessage(Component.text("\ud83d\udc8d " + pl.getName() + " se teleportou até você!", NamedTextColor.LIGHT_PURPLE));
            }
         }
      }
   }

   public void entregarAlianca(Player pl) {
      Dados.Casamento c = this.p.armazem.casamentoDe(pl.getUniqueId());
      if (c == null) {
         pl.sendMessage(Component.text("Você precisa ser casado(a) para forjar a Aliança!", NamedTextColor.RED));
      } else {
         String nomePar;
         if (c.nobreNpc != null) {
            nomePar = c.nobreNpc;
         } else {
            UUID outro = pl.getUniqueId().equals(c.a) ? c.b : c.a;
            Dados.Jogador jPar = this.p.armazem.jogadores.get(outro);
            nomePar = jPar == null ? "Cônjuge" : jPar.nome;
         }

         ItemStack anel = new ItemStack(Material.GOLD_NUGGET);
         anel.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83d\udc8d Aliança de " + pl.getName() + " & " + nomePar, NamedTextColor.LIGHT_PURPLE));
         anel.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(
               List.of(
                  Component.text("Símbolo da união eterna em REINOS.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                  Component.text("• /casar tp: teleporte até seu cônjuge", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
                  Component.text("• Próximos: +10% XP e Regeneração automática!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
               )
            )
         );
         anel.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         pl.getInventory().addItem(new ItemStack[]{anel});
         pl.sendMessage(Component.text("\ud83d\udc8d Você recebeu sua Aliança de Casamento!", NamedTextColor.LIGHT_PURPLE));
      }
   }

   private void tique() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (pl.getGameMode() == GameMode.SURVIVAL && !pl.isDead() && this.pertoDoConjuge(pl)) {
            AttributeInstance max = pl.getAttribute(Attribute.MAX_HEALTH);
            if (max != null && pl.getHealth() < max.getValue() * 0.65) {
               pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
            }
         }
      }
   }
}
