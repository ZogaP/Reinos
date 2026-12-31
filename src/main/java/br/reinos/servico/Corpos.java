package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.ExperienciaOficio;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pose;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerTextures.SkinModel;

public final class Corpos implements Listener {
   private final ReinosPlugin p;
   public final NamespacedKey kCorpo;
   public final NamespacedKey kDono;
   public final NamespacedKey kSkin;
   private final Map<UUID, UUID> pares = new HashMap<>();
   private final Map<UUID, UUID> donos = new HashMap<>();

   public Corpos(ReinosPlugin p) {
      this.p = p;
      this.kCorpo = new NamespacedKey(p, "corpo");
      this.kDono = new NamespacedKey(p, "dono");
      this.kSkin = new NamespacedKey(p, "skin");
   }

   public boolean ativo() {
      return this.p.getConfig().getBoolean("cidadaos.corpo-da-raca", true);
   }

   public static String skinCidadao(Raca r, boolean mulher, int variacao) {
      return "reinos_" + r.chave() + "_" + (mulher ? "f" : "m") + "_v0" + (1 + Math.floorMod(variacao, 4));
   }

   private static final Set<String> COM_ROUPA = Set.of("LENHADOR", "FAZENDEIRO", "MINERADOR", "CACADOR", "FERREIRO", "COLETOR", "MERCADOR");

   /** Textura com a roupa do ofício por cima da skin da raça; devolve a própria skin quando não há roupa. */
   public static String comRoupa(String skin, String profissao) {
      return profissao != null && COM_ROUPA.contains(profissao) && skin.matches("reinos_.+_[mf]_v0[1-4]")
         ? "oficio/" + skin + "_" + profissao.toLowerCase(Locale.ROOT) : "raca/" + skin;
   }

   private boolean roupas() {
      return this.p.getConfig().getBoolean("renaissance.roupas-de-oficio", true) && this.p.servidorPack.renaissance();
   }

   private String textura(Mob aldeao, String papel, String skin) {
      if (!this.roupas()) {
         return "raca/" + skin;
      }
      return "mercador".equals(papel) ? comRoupa(skin, "MERCADOR") : "cidadao".equals(papel) ? comRoupa(skin, this.p.vida.profissao(aldeao)) : "raca/" + skin;
   }

   private void aparencia(Mannequin m, Raca raca, String papel, String textura, boolean slim) {
      m.setProfile(perfilTextura(textura, slim));
      m.getPersistentDataContainer().set(this.kSkin, PersistentDataType.STRING, textura);
      // Chapéu só onde a cabeça está livre: as outras raças têm acessório ou rosto próprio.
      if (("cidadao".equals(papel) || "mercador".equals(papel)) && raca == Raca.HUMANO) {
         m.getEquipment().setHelmet(textura.startsWith("oficio/") ? this.chapeu("oficio/" + textura.substring(textura.lastIndexOf('_') + 1)) : null);
      }
   }

   /** Modelo 3D usado na cabeça. */
   private ItemStack chapeu(String modelo) {
      ItemStack it = new ItemStack(Material.PAPER);
      it.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", modelo));
      it.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.HEAD).build());
      return it;
   }

   /** Escudo da raça na coleção Renaissance. */
   public static String escudo(Raca raca) {
      return "visual/" + switch (raca) {
         case HUMANO -> "humano_escudo_guarnicao";
         case ANAO -> "anao_escudo_bastiao";
         case TRITAO -> "tritao_escudo_concha";
         default -> raca.chave() + "_escudo";
      };
   }

   /** Troca só a aparência da armadura e do escudo do guarda; os itens e atributos continuam os mesmos. */
   private void fardar(Mannequin m, Raca raca, boolean elite) {
      var eq = m.getEquipment();
      for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         ItemStack it = eq.getItem(s);
         it.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(s).assetId(Key.key("reinos", elite ? "guarda_elite" : "guarda")).build());
         eq.setItem(s, it);
      }

      ItemStack escudo = eq.getItemInOffHand();
      escudo.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", escudo(raca)));
      eq.setItemInOffHand(escudo);
      if (raca == Raca.HUMANO) {
         eq.setHelmet(this.chapeu(elite ? "visual/humano_elmo_guarda_real" : "oficio/guarda"));
      }
   }

   public static ResolvableProfile perfil(String skin, boolean slim) {
      return perfilTextura("raca/" + skin, slim);
   }

   private static ResolvableProfile perfilTextura(String textura, boolean slim) {
      return ResolvableProfile.resolvableProfile()
         .skinPatch(b -> b.body(Key.key("reinos", "entity/" + textura)).model(slim ? SkinModel.SLIM : SkinModel.CLASSIC))
         .build();
   }

   public UUID corpoDe(Entity aldeao) {
      return this.pares.get(aldeao.getUniqueId());
   }

   public Entity donoDe(Entity corpo) {
      UUID u = this.donos.get(corpo.getUniqueId());
      return u == null ? null : Bukkit.getEntity(u);
   }

   private void atualizarInsignia(Mob aldeao, Mannequin corpo) {
      var oficio = ExperienciaOficio.Oficio.daProfissao(this.p.vida.profissao(aldeao));
      var grau = this.roupas() && this.p.servidorPack.conferePackDoJar()
         ? ExperienciaOficio.grau(this.p.armazem.experienciaOficio(aldeao.getUniqueId(), oficio)) : null;
      ItemStack peito = corpo.getEquipment().getChestplate();
      var componente = peito == null ? null : peito.getData(DataComponentTypes.EQUIPPABLE);
      Key atual = componente == null ? null : componente.assetId();
      Key modelo = grau == null ? null : Key.key("reinos", grau.modelo());
      if (Objects.equals(atual, modelo)) return;
      boolean eraInsignia = atual != null && atual.namespace().equals("reinos") && atual.value().startsWith("insignia_");
      if (modelo == null) {
         if (eraInsignia) corpo.getEquipment().setChestplate(null);
         return;
      }
      if (peito != null && !peito.isEmpty() && !eraInsignia) return;
      var insignia = new ItemStack(Material.LEATHER_CHESTPLATE);
      insignia.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.CHEST)
         .assetId(modelo).swappable(false).equipOnInteract(false).build());
      corpo.getEquipment().setChestplate(insignia);
   }

   public void vestir(Mob aldeao, Dados.Reino r, String papel, int indice) {
      if (this.ativo()) {
         UUID atual = this.pares.get(aldeao.getUniqueId());
         if (atual != null) {
            if (Bukkit.getEntity(atual) instanceof Mannequin corpo) {
               if ("cidadao".equals(papel)) this.atualizarInsignia(aldeao, corpo);
               String skin = aldeao.getPersistentDataContainer().get(this.kSkin, PersistentDataType.STRING);
               String textura = skin == null ? null : this.textura(aldeao, papel, skin);
               if (textura != null && !textura.equals(corpo.getPersistentDataContainer().get(this.kSkin, PersistentDataType.STRING))) {
                  this.aparencia(corpo, r.npc ? r.racaNpc : this.p.vida.racaDo(r), papel, textura, skin.contains("_f_"));
               }
            }
         } else {
            Raca raca = r.npc ? r.racaNpc : this.p.vida.racaDo(r);
            PersistentDataContainer pdc = aldeao.getPersistentDataContainer();
            String skin = pdc.get(this.kSkin, PersistentDataType.STRING);
            if (skin == null) {
               skin = "rei".equals(papel) ? "reinos_rei_" + raca.chave() : skinCidadao(raca, indice % 2 == 1, indice / 2 + Math.floorMod(r.id.hashCode(), 4));
               pdc.set(this.kSkin, PersistentDataType.STRING, skin);
            }

            boolean slim = skin.contains("_f_");
            String textura = this.textura(aldeao, papel, skin);
            Location l = aldeao.getLocation();
            String dono = aldeao.getUniqueId().toString();
            // O chunk anterior pode devolver um corpo antigo depois que o aldeão voltou.
            for (Entity entidade : aldeao.getNearbyEntities(3.0, 3.0, 3.0)) {
               if (entidade instanceof Mannequin anterior
                  && dono.equals(anterior.getPersistentDataContainer().get(this.kDono, PersistentDataType.STRING))) {
                  anterior.remove();
               }
            }
            Mannequin m = aldeao.getWorld().spawn(l, Mannequin.class, mm -> {
               this.aparencia(mm, raca, papel, textura, slim);
               mm.setPersistent(false);
               mm.setImmovable(true);
               mm.setGravity(false);
               mm.setRemainingAir(mm.getMaximumAir());
               mm.setSilent(true);
               mm.setCollidable(false);
               mm.setInvulnerable(false);
               mm.customName(aldeao.customName());
               mm.setCustomNameVisible(true);
               mm.setDescription(Component.empty());
               mm.getPersistentDataContainer().set(this.kDono, PersistentDataType.STRING, dono);
               this.p.vida.escalar(mm, raca.escala);
               String acessorio = "rei".equals(papel) ? "coroa_real" : raca.acessorio;
               if (acessorio != null) {
                  mm.getEquipment().setHelmet(this.p.racas.itemAcessorio(acessorio));
               } else if ("guarda".equals(papel)) {
                  mm.getEquipment().setHelmet(new ItemStack(r.nivel >= 4 ? Material.DIAMOND_HELMET : Material.IRON_HELMET));
               }

               if ("cidadao".equals(papel)) this.atualizarInsignia(aldeao, mm);
               if ("guarda".equals(papel)) {
                  boolean elite = r.nivel >= 4;
                  mm.getEquipment().setChestplate(new ItemStack(elite ? Material.DIAMOND_CHESTPLATE : Material.IRON_CHESTPLATE));
                  mm.getEquipment().setLeggings(new ItemStack(elite ? Material.DIAMOND_LEGGINGS : Material.IRON_LEGGINGS));
                  mm.getEquipment().setBoots(new ItemStack(elite ? Material.DIAMOND_BOOTS : Material.IRON_BOOTS));
                  mm.getEquipment().setItemInOffHand(new ItemStack(Material.SHIELD));
                  if (this.roupas()) {
                     this.fardar(mm, raca, elite);
                  }
               }
            });
            aldeao.setInvisible(true);
            aldeao.setSilent(true);
            aldeao.setCustomNameVisible(false);
            this.pares.put(aldeao.getUniqueId(), m.getUniqueId());
            this.donos.put(m.getUniqueId(), aldeao.getUniqueId());
            pdc.set(this.kCorpo, PersistentDataType.STRING, m.getUniqueId().toString());
         }
      }
   }

   public void tique() {
      Iterator<Entry<UUID, UUID>> it = this.pares.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, UUID> par = it.next();
         Entity a = Bukkit.getEntity(par.getKey());
         Entity c = Bukkit.getEntity(par.getValue());
         if (a != null && a.isValid() && c != null && c.isValid()) {
            Object la = a.getLocation();
            Location lc = c.getLocation();
            if (!((Location)la).getWorld().equals(lc.getWorld()) || ((Location)la).distanceSquared(lc) > 4.0) {
               c.teleport((Location)la);
            } else if (((Location)la).distanceSquared(lc) > 4.0E-4) {
               Location alvo = (Location)la;
               double d2 = alvo.distanceSquared(lc);
               double k = d2 < 0.04 ? 0.5 : (d2 < 0.36 ? 0.75 : 1.0);
               Location nova = lc.clone().add(alvo.clone().subtract(lc).toVector().multiply(k));
               nova.setYaw(lc.getYaw());
               nova.setPitch(lc.getPitch());
               c.teleport(nova);
            }

            if (a instanceof LivingEntity viva && c instanceof Mannequin m) {
               if (m.getRemainingAir() <= 0 && m.isInWater()) {
                  m.setRemainingAir(m.getMaximumAir());
               }
               float yaw = aproximar(lc.getYaw(), ((Location)la).getYaw(), 30.0F);
               float pitch = aproximar(lc.getPitch(), ((Location)la).getPitch(), 15.0F);
               if (Math.abs(yaw - lc.getYaw()) > 0.5F || Math.abs(pitch - lc.getPitch()) > 0.5F) {
                  m.setRotation(yaw, pitch);
               }

               m.setBodyYaw(aproximar(m.getBodyYaw(), viva.getBodyYaw(), 20.0F));
               Villager v;
               boolean dorme = a instanceof Villager && (v = (Villager)a).isSleeping();
               m.setFireTicks(a.getFireTicks());
               boolean nada = !dorme && this.p.rotina != null && this.p.rotina.nadando(a);
               Pose pose = dorme ? Pose.SLEEPING : (nada ? Pose.SWIMMING : Pose.STANDING);
               if (m.getPose() != pose) {
                  m.setPose(pose, true);
               }

               ItemStack atualMao;
               ItemStack mao;
               if (!Objects.equals(
                  (mao = viva.getEquipment() == null ? null : viva.getEquipment().getItemInMainHand()) != null && !mao.isEmpty() ? mao.getType() : null,
                  (atualMao = m.getEquipment().getItemInMainHand()).isEmpty() ? null : atualMao.getType()
               )) {
                  m.getEquipment().setItemInMainHand(mao == null ? null : mao.clone());
               }

               if (!Objects.equals(a.customName(), c.customName())) {
                  c.customName(a.customName());
               }

               c.setGlowing(a.isGlowing());
            }
         } else {
            if (c != null) {
               c.remove();
            }

            if (a instanceof LivingEntity morador && a.isValid()) {
               this.revelar(morador);
            }

            this.donos.remove(par.getValue());
            it.remove();
         }
      }
   }

   private void revelar(LivingEntity morador) {
      morador.setInvisible(false);
      morador.setCustomNameVisible(true);
      morador.getPersistentDataContainer().remove(this.kCorpo);
   }

   @EventHandler
   public void carregar(EntitiesLoadEvent evento) {
      for (Entity entidade : evento.getEntities()) {
         if (entidade instanceof Mannequin modelo && modelo.getPersistentDataContainer().has(this.kDono)
            && !this.donos.containsKey(modelo.getUniqueId())) {
            modelo.remove();
         } else if (entidade instanceof Mob morador && morador.getPersistentDataContainer().has(this.kCorpo)
            && !this.pares.containsKey(morador.getUniqueId())) {
            this.revelar(morador);
         }
      }
   }

   @EventHandler
   public void descarregar(EntitiesUnloadEvent evento) {
      for (Entity entidade : evento.getEntities()) {
         if (entidade instanceof Mannequin modelo && modelo.getPersistentDataContainer().has(this.kDono)) {
            modelo.remove();
         } else if (entidade instanceof Mob morador && morador.getPersistentDataContainer().has(this.kCorpo)) {
            UUID visual = this.pares.remove(morador.getUniqueId());
            if (visual != null) {
               this.donos.remove(visual);
               Entity corpo = Bukkit.getEntity(visual);
               if (corpo instanceof Mannequin) {
                  corpo.remove();
               }
            }
            this.revelar(morador);
         }
      }
   }

   static float aproximar(float de, float para, float passo) {
      float d = ((para - de) % 360.0F + 540.0F) % 360.0F - 180.0F;
      return Math.abs(d) <= passo ? para : de + Math.signum(d) * passo;
   }

   public void balancar(Entity aldeao) {
      UUID u = this.pares.get(aldeao.getUniqueId());
      Entity entity;
      if (u != null && (entity = Bukkit.getEntity(u)) instanceof LivingEntity) {
         LivingEntity le = (LivingEntity)entity;
         le.swingMainHand();
      }
   }

   public void removerTodos() {
      for (UUID u : this.pares.values()) {
         Entity e = Bukkit.getEntity(u);
         if (e != null) {
            e.remove();
         }
      }

      for (UUID ux : this.pares.keySet()) {
         if (Bukkit.getEntity(ux) instanceof LivingEntity le) {
            this.revelar(le);
         }
      }

      this.pares.clear();
      this.donos.clear();
   }

   public int quantos() {
      return this.pares.size();
   }

   @EventHandler
   public void clique(PlayerInteractEntityEvent e) {
      Entity dono = this.donoDe(e.getRightClicked());
      if (dono != null) {
         e.setCancelled(true);
         if (e.getHand() == EquipmentSlot.HAND) {
            this.p.vida.interagirCom(e.getPlayer(), dono);
         }
      }
   }

   @EventHandler
   public void cliqueAt(PlayerInteractAtEntityEvent e) {
      if (this.donoDe(e.getRightClicked()) != null) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void dano(EntityDamageEvent e) {
      if (e.getEntity() instanceof Mannequin modelo && modelo.getPersistentDataContainer().has(this.kDono)) {
         // O corpo visual pode continuar ativo enquanto o aldeão cruza um limite de chunk.
         e.setCancelled(true);
         Entity dono = this.donoDe(e.getEntity());
         if (dono instanceof LivingEntity le && e instanceof EntityDamageByEntityEvent ed) {
            le.damage(e.getDamage(), ed.getDamager());
         }
      }
   }
}
