package br.reinos.servico;

import br.reinos.ReinosPlugin;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Horse;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.joml.Matrix4f;

public final class Invocacoes implements Listener {
   public static final NamespacedKey DONO = Objects.requireNonNull(NamespacedKey.fromString("reinos:invocado_dono"));
   private final ReinosPlugin p;
   private final JsonObject modelos;
   private final Map<UUID, Invocacoes.Invocado> vivos = new HashMap<>();
   private int tique;

   public Invocacoes(ReinosPlugin p) {
      this.p = p;

      try {
         try (InputStreamReader in = new InputStreamReader(Objects.requireNonNull(p.getResource("invocacoes.json")), StandardCharsets.UTF_8)) {
            this.modelos = JsonParser.parseReader(in).getAsJsonObject();
         }
      } catch (Exception var7) {
         throw new IllegalStateException("Modelos de invocação inválidos", var7);
      }
   }

   public static boolean invocado(Entity e) {
      return e.getPersistentDataContainer().has(DONO, PersistentDataType.STRING);
   }

   public static UUID dono(Entity e) {
      String id = e.getPersistentDataContainer().get(DONO, PersistentDataType.STRING);

      try {
         return id == null ? null : UUID.fromString(id);
      } catch (IllegalArgumentException var3) {
         return null;
      }
   }

   public void registrar(Mob mob, Player dono, int ticks) {
      this.remover(mob.getUniqueId(), false);
      mob.getPersistentDataContainer().set(DONO, PersistentDataType.STRING, dono.getUniqueId().toString());
      mob.setPersistent(false);
      mob.setRemoveWhenFarAway(false);
      mob.setCanPickupItems(false);
      mob.customName(Component.text("✦ " + mob.getType().name().toLowerCase(Locale.ROOT) + " · " + dono.getName(), NamedTextColor.AQUA));
      mob.setCustomNameVisible(true);
      Invocacoes.Invocado i = new Invocacoes.Invocado(mob, dono.getUniqueId(), System.currentTimeMillis() + Math.max(20, ticks) * 50L);
      this.vivos.put(mob.getUniqueId(), i);
      JsonArray partes = this.modelos.getAsJsonArray(mob.getType().name());
      if (this.p.getConfig().getBoolean("invocacoes.modelo-3d", true)) {
         if (partes == null || partes.isEmpty()) {
            this.p.getLogger().warning("Invocação sem modelo 3D configurado (" + mob.getType() + "); mantendo visual vanilla.");
         } else {
            mob.setInvisible(true);

            for (JsonElement el : partes) {
               JsonObject d = el.getAsJsonObject();
               ItemStack item = new ItemStack(Material.PAPER);
               item.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", d.get("modelo").getAsString()));
               Location l = mob.getLocation();
               l.setYaw(0.0F);
               l.setPitch(0.0F);
               ItemDisplay visual = mob.getWorld().spawn(l, ItemDisplay.class, v -> {
                  v.setItemStack(item);
                  v.setItemDisplayTransform(ItemDisplayTransform.NONE);
                  v.setPersistent(false);
                  v.setInvulnerable(true);
                  v.setTeleportDuration(2);
                  v.setInterpolationDuration(2);
                  v.setViewRange(0.75F);
               });
               i.partes.add(new Invocacoes.Parte(visual, d));
            }
         }
      }

      if (mob.getEquipment() != null) {
         mob.getEquipment().setHelmetDropChance(0.0F);
         mob.getEquipment().setItemInMainHandDropChance(0.0F);
         mob.getEquipment().setItemInOffHandDropChance(0.0F);
      }
   }

   public void tique() {
      this.tique += 2;

      for (Invocacoes.Invocado i : new ArrayList<>(this.vivos.values())) {
         Player dono = Bukkit.getPlayer(i.dono);
         if (i.mob.isValid()
            && !i.mob.isDead()
            && dono != null
            && !dono.isDead()
            && dono.getWorld().equals(i.mob.getWorld())
            && System.currentTimeMillis() < i.ate) {
            Mob m = i.mob;
            Location l = m.getLocation();
            double distancia = l.distance(i.anterior);
            i.anterior = l.clone();
            i.fase = i.fase + Math.min(0.4, distancia) * 3.0;

            for (Invocacoes.Parte parte : i.partes) {
               if (!parte.visual.isValid()) {
                  this.remover(m.getUniqueId(), true);
                  break;
               }

               JsonObject d = parte.dados;
               JsonArray xyz = d.getAsJsonArray("centro");
               String papel = d.get("papel").getAsString();
               float oscilacao = (float)(Math.sin(i.fase + (papel.contains("_d") ? Math.PI : 0.0)) * 0.55 * Math.min(1.0, distancia * 8.0));
               Matrix4f matriz = new Matrix4f()
                  .rotateY((float)Math.toRadians(-m.getBodyYaw()))
                  .translate(xyz.get(0).getAsFloat(), xyz.get(1).getAsFloat(), xyz.get(2).getAsFloat());
               if (papel.startsWith("perna") || papel.startsWith("braco")) {
                  matriz.rotateX(oscilacao);
               }

               if (papel.startsWith("asa")) {
                  matriz.rotateZ((float)Math.sin(this.tique * 0.5) * 0.6F * (papel.endsWith("d") ? -1 : 1));
               }

               if (papel.equals("cabeca")) {
                  matriz.rotateY((float)Math.toRadians(m.getBodyYaw() - l.getYaw())).rotateX((float)Math.toRadians(l.getPitch()));
               }

               Location pos = l.clone();
               pos.setYaw(0.0F);
               pos.setPitch(0.0F);
               parte.visual.teleport(pos);
               parte.visual.setInterpolationDelay(0);
               parte.visual.setTransformationMatrix(matriz);
            }

            if (this.tique % 20 == 0 && (!(m instanceof Horse) || !m.isInsideVehicle()) && m.getPassengers().isEmpty()) {
               LivingEntity atual = m.getTarget();
               if (atual != null && (!this.p.combate.pode(dono, atual) || !m.hasLineOfSight(atual))) {
                  m.setTarget(null);
               }

               if (m.getTarget() == null) {
                  LivingEntity alvo = m.getNearbyEntities(12.0, 6.0, 12.0)
                     .stream()
                     .filter(
                        e -> e instanceof LivingEntity le
                           && (e instanceof Enemy || e instanceof Player)
                           && this.p.combate.pode(dono, le)
                           && m.hasLineOfSight(e)
                     )
                     .map(e -> (LivingEntity)e)
                     .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(l)))
                     .orElse(null);
                  if (alvo != null) {
                     m.setTarget(alvo);
                  } else if (l.distanceSquared(dono.getLocation()) > 16.0) {
                     m.getPathfinder().moveTo(dono.getLocation(), 1.1);
                  }
               }
            }
         } else {
            this.remover(i.mob.getUniqueId(), true);
         }
      }
   }

   private void remover(UUID id, boolean mob) {
      Invocacoes.Invocado i = this.vivos.remove(id);
      if (i != null) {
         i.partes.forEach(v -> v.visual.remove());
         if (mob && i.mob.isValid()) {
            i.mob.remove();
         }
      }
   }

   public void limpar() {
      for (UUID id : new ArrayList<>(this.vivos.keySet())) {
         this.remover(id, true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void alvo(EntityTargetLivingEntityEvent e) {
      UUID id = dono(e.getEntity());
      if (id != null && e.getTarget() != null) {
         Player pl = Bukkit.getPlayer(id);
         if (pl == null || !this.p.combate.pode(pl, e.getTarget())) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void dano(EntityDamageByEntityEvent e) {
      Entity origem = e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Entity at ? at : e.getDamager();
      UUID id = dono(origem);
      if (id != null && e.getEntity() instanceof LivingEntity alvo) {
         Player pl = Bukkit.getPlayer(id);
         if (pl == null || !this.p.combate.pode(pl, alvo)) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler
   public void morreu(EntityDeathEvent e) {
      if (invocado(e.getEntity())) {
         e.getDrops().clear();
         e.setDroppedExp(0);
         this.remover(e.getEntity().getUniqueId(), false);
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      for (Invocacoes.Invocado i : new ArrayList<>(this.vivos.values())) {
         if (i.dono.equals(e.getPlayer().getUniqueId())) {
            this.remover(i.mob.getUniqueId(), true);
         }
      }
   }

   private static final class Invocado {
      final Mob mob;
      final UUID dono;
      final long ate;
      final List<Invocacoes.Parte> partes = new ArrayList<>();
      Location anterior;
      double fase;

      Invocado(Mob mob, UUID dono, long ate) {
         this.mob = mob;
         this.dono = dono;
         this.ate = ate;
         this.anterior = mob.getLocation();
      }
   }

   private record Parte(ItemDisplay visual, JsonObject dados) {
   }
}
