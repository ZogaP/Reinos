package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Racas {
   private final ReinosPlugin p;
   public final NamespacedKey chave;
   public final NamespacedKey chaveAcessorio;

   public Racas(ReinosPlugin p) {
      this.p = p;
      this.chave = new NamespacedKey(p, "raca");
      this.chaveAcessorio = new NamespacedKey(p, "acessorio");
   }

   private void mod(Player pl, Attribute at, double valor, Operation op) {
      AttributeInstance inst = pl.getAttribute(at);
      if (inst != null) {
         inst.getModifiers().stream().filter(m -> m.getKey().equals(this.chave)).forEach(inst::removeModifier);
         if (valor != 0.0) {
            inst.addModifier(new AttributeModifier(this.chave, valor, op));
         }
      }
   }

   public void aplicar(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      Raca r = j == null ? null : j.raca;
      if (r == null) {
         this.tirarAcessorios(pl);
         pl.getPersistentDataContainer().remove(this.chave);
         pl.getPersistentDataContainer().remove(new NamespacedKey(this.p, "fera"));
         pl.getPersistentDataContainer().remove(new NamespacedKey(this.p, "seco"));

         for (Attribute at : new Attribute[]{
            Attribute.SCALE,
            Attribute.MAX_HEALTH,
            Attribute.MOVEMENT_SPEED,
            Attribute.ATTACK_DAMAGE,
            Attribute.BLOCK_BREAK_SPEED,
            Attribute.JUMP_STRENGTH,
            Attribute.SAFE_FALL_DISTANCE,
            Attribute.WATER_MOVEMENT_EFFICIENCY,
            Attribute.OXYGEN_BONUS,
            Attribute.FALL_DAMAGE_MULTIPLIER,
            Attribute.ENTITY_INTERACTION_RANGE
         }) {
            this.mod(pl, at, 0.0, Operation.ADD_NUMBER);
         }

         if (this.p.arvore != null) {
            this.p.arvore.aplicarAtributos(pl);
         }
      } else {
         boolean fera = r == Raca.LICANTROPO && noite(pl);
         double escala = fera ? 1.3 : r.escala;
         this.mod(pl, Attribute.SCALE, escala - 1.0, Operation.ADD_NUMBER);
         this.mod(pl, Attribute.MAX_HEALTH, r.vidaExtra, Operation.ADD_NUMBER);
         this.mod(pl, Attribute.MOVEMENT_SPEED, r.velocidade + (fera ? 0.15 : 0.0), Operation.ADD_SCALAR);
         this.mod(pl, Attribute.ATTACK_DAMAGE, r.danoExtra + (fera ? 2 : 0), Operation.ADD_NUMBER);
         this.mod(pl, Attribute.BLOCK_BREAK_SPEED, r.quebra, Operation.ADD_SCALAR);
         this.mod(pl, Attribute.JUMP_STRENGTH, r == Raca.ELFO ? 0.1 : 0.0, Operation.ADD_NUMBER);
         this.mod(pl, Attribute.SAFE_FALL_DISTANCE, r == Raca.FADA ? 10.0 : (r == Raca.ELFO ? 2 : 0), Operation.ADD_NUMBER);
         this.mod(pl, Attribute.FALL_DAMAGE_MULTIPLIER, r == Raca.GNOMO ? -0.4 : 0.0, Operation.ADD_NUMBER);
         this.mod(pl, Attribute.ENTITY_INTERACTION_RANGE, r == Raca.GNOMO ? -0.5 : 0.0, Operation.ADD_NUMBER);
         this.mod(pl, Attribute.WATER_MOVEMENT_EFFICIENCY, r == Raca.TRITAO ? 1.0 : 0.0, Operation.ADD_NUMBER);
         this.mod(pl, Attribute.OXYGEN_BONUS, r != Raca.TRITAO && r != Raca.MORTO_VIVO ? 0.0 : 1000.0, Operation.ADD_NUMBER);
         if (pl.getHealth() > pl.getAttribute(Attribute.MAX_HEALTH).getValue()) {
            pl.setHealth(pl.getAttribute(Attribute.MAX_HEALTH).getValue());
         }

         pl.getPersistentDataContainer().set(this.chave, PersistentDataType.STRING, r.name());
         if (this.p.arvore != null) {
            this.p.arvore.aplicarAtributos(pl);
         }
      }
   }

   private static boolean vazio(ItemStack it) {
      return it == null || it.isEmpty();
   }

   public static boolean noite(Player pl) {
      return noite(pl.getWorld());
   }

   public static boolean noite(World w) {
      long t = w.getTime();
      return t > 13000L && t < 23000L;
   }

   private static boolean sobOSol(Player pl) {
      return !noite(pl) && pl.getWorld().getEnvironment() == Environment.NORMAL && pl.getLocation().getBlock().getLightFromSky() >= 14 && !pl.isInWater();
   }

   private void efeito(Player pl, PotionEffectType t, int amp) {
      pl.addPotionEffect(new PotionEffect(t, t == PotionEffectType.NIGHT_VISION ? 300 : 60, amp, true, false, true));
   }

   public void tique(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      if (j != null && j.raca != null) {
         switch (j.raca) {
            case ANAO:
            case DRACONIANO:
               this.efeito(pl, PotionEffectType.FIRE_RESISTANCE, 0);
               break;
            case ELFO:
               this.efeito(pl, PotionEffectType.NIGHT_VISION, 0);
               break;
            case ELFO_SOMBRIO:
               this.efeito(pl, PotionEffectType.NIGHT_VISION, 0);
               if (noite(pl)) {
                  this.efeito(pl, PotionEffectType.STRENGTH, 0);
               }

               if (pl.getLocation().getBlock().getLightLevel() <= 4 && pl.isSneaking()) {
                  this.efeito(pl, PotionEffectType.INVISIBILITY, 0);
               }
               break;
            case MORTO_VIVO:
               this.efeito(pl, PotionEffectType.WATER_BREATHING, 0);
               if (pl.getFoodLevel() < 20) {
                  pl.setFoodLevel(20);
               }
               break;
            case MUMIA:
               if (pl.getFoodLevel() < 20) {
                  pl.setFoodLevel(20);
               }

               this.efeito(pl, PotionEffectType.WATER_BREATHING, 0);
               break;
            case VAMPIRO:
               this.efeito(pl, PotionEffectType.NIGHT_VISION, 0);
               break;
            case TRITAO:
               if (pl.isInWater()) {
                  this.efeito(pl, PotionEffectType.DOLPHINS_GRACE, 0);
                  this.efeito(pl, PotionEffectType.WATER_BREATHING, 0);
                  pl.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 300, 0, true, false, false));
               } else {
                  PotionEffect nv = pl.getPotionEffect(PotionEffectType.NIGHT_VISION);
                  if (nv != null && nv.getDuration() <= 300) {
                     pl.removePotionEffect(PotionEffectType.NIGHT_VISION);
                  }
               }
               break;
            case FADA:
               this.efeito(pl, PotionEffectType.SLOW_FALLING, 0);
               break;
            case LICANTROPO:
               boolean fera = noite(pl);
               String atual = pl.getPersistentDataContainer().getOrDefault(new NamespacedKey(this.p, "fera"), PersistentDataType.STRING, "nao");
               if (fera != atual.equals("sim")) {
                  pl.getPersistentDataContainer().set(new NamespacedKey(this.p, "fera"), PersistentDataType.STRING, fera ? "sim" : "nao");
                  this.aplicar(pl);
                  this.p.skins.aplicar(pl);
                  pl.sendMessage(Component.text(fera ? "A lua nasceu. Você virou fera!" : "O sol voltou. Você voltou à forma humana.", NamedTextColor.GOLD));
               }
         }

         if (j.raca == Raca.DRACONIANO && pl.isInWater()) {
            this.efeito(pl, PotionEffectType.SLOWNESS, 0);
         }
      }
   }

   public ItemStack itemAcessorio(String chave) {
      ItemStack it = new ItemStack(Material.PAPER);
      it.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "acessorios/" + chave));
      it.setData(DataComponentTypes.ITEM_NAME, Component.translatable("item.reinos.acessorios." + chave));
      it.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.HEAD).build());
      it.editMeta(m -> m.getPersistentDataContainer().set(this.chaveAcessorio, PersistentDataType.STRING, chave));
      return it;
   }

   public boolean ehAcessorio(ItemStack it) {
      return !vazio(it) && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(this.chaveAcessorio, PersistentDataType.STRING);
   }

   public void tirarAcessorios(Player pl) {
      PlayerInventory inv = pl.getInventory();
      if (this.ehAcessorio(inv.getHelmet())) {
         inv.setHelmet(null);
      }

      for (int i = 0; i < inv.getSize(); i++) {
         if (this.ehAcessorio(inv.getItem(i))) {
            inv.setItem(i, null);
         }
      }

      if (this.ehAcessorio(pl.getItemOnCursor())) {
         pl.setItemOnCursor(null);
      }
   }

   public void darAcessorio(Player pl, Raca r) {
      this.tirarAcessorios(pl);
      if (r.acessorio != null) {
         pl.getPersistentDataContainer().set(new NamespacedKey(this.p, "acessorio_entregue"), PersistentDataType.STRING, r.acessorio);
         ItemStack it = this.itemAcessorio(r.acessorio);
         if (vazio(pl.getInventory().getHelmet())) {
            pl.getInventory().setHelmet(it);
         } else {
            pl.getInventory().addItem(new ItemStack[]{it});
         }
      }
   }

   public void entregarAcessorioNovo(Player pl, Dados.Jogador j) {
      if (j != null && j.escolheuOrigem() && j.raca.acessorio != null) {
         NamespacedKey k = new NamespacedKey(this.p, "acessorio_entregue");
         if (!j.raca.acessorio.equals(pl.getPersistentDataContainer().get(k, PersistentDataType.STRING))) {
            if (this.temAcessorio(pl, j.raca.acessorio)) {
               pl.getPersistentDataContainer().set(k, PersistentDataType.STRING, j.raca.acessorio);
            } else {
               this.darAcessorio(pl, j.raca);
            }
         }
      }
   }

   public boolean temAcessorio(Player pl, String chave) {
      PlayerInventory inv = pl.getInventory();

      if (this.ehAcessorioDe(inv.getHelmet(), chave) || this.ehAcessorioDe(pl.getItemOnCursor(), chave)) {
         return true;
      }

      for (ItemStack it : inv.getContents()) {
         if (this.ehAcessorioDe(it, chave)) {
            return true;
         }
      }

      return false;
   }

   private boolean ehAcessorioDe(ItemStack it, String chave) {
      return this.ehAcessorio(it) && chave.equals(it.getItemMeta().getPersistentDataContainer().get(this.chaveAcessorio, PersistentDataType.STRING));
   }

   public void anunciar(Player pl, Dados.Jogador j) {
      Bukkit.broadcast(
         Component.text("» ", NamedTextColor.GOLD)
            .append(Component.text(pl.getName() + " chegou ao mundo como " + j.raca.nome(j.sexo) + " " + j.classe.nome + ".", NamedTextColor.YELLOW))
      );
   }
}
