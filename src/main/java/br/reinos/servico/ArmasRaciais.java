package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import com.google.common.collect.HashMultimap;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

public final class ArmasRaciais implements Listener, CommandExecutor {
   public static final int MAX_TIER = 4;
   public static final int VERSAO = 4;
   private final ReinosPlugin p;
   private final NamespacedKey tipo;
   private final NamespacedKey tier;
   private final NamespacedKey versao;
   private final NamespacedKey retornoEmergencial;
   private final Set<UUID> tridentesVigiados = new java.util.HashSet<>();
   private final Map<UUID, List<ItemStack>> guardadasMorte = new HashMap<>();
   private final Map<UUID, EquipmentSlot> arremessosPreparados = new HashMap<>();
   public static final Set<String> TROFEUS_MUNDO = Set.of("coroa_lich", "coracao_bronze");
   private final NamespacedKey itemMundo = new NamespacedKey("reinosmundo", "item");

   private static String[] s(String... v) {
      return v;
   }

   private static double[] d(double... v) {
      return v;
   }

   public static ArmasRaciais.Arma perfil(Raca r) {
      return switch (r) {
         case HUMANO -> new ArmasRaciais.Arma(
            s("Espada Longa do Legado", "Espada Longa do Legado II", "Espada Longa do Legado III", "Espada Longa do Legado IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(5.0, 7.0, 9.0, 11.0),
            d(1.6, 1.65, 1.7, 1.8),
            0.0,
            s("Arma inicial equilibrada", "Bônus de XP ao abater", "Bônus crescente contra monstros", "Força e Resistência ao abater")
         );
         case ANAO -> new ArmasRaciais.Arma(
            s("Picareta-Martelo da Forja", "Picareta-Martelo da Forja II", "Picareta-Martelo da Forja III", "Picareta-Martelo da Forja IV"),
            s("IRON_PICKAXE", "DIAMOND_PICKAXE", "NETHERITE_PICKAXE", "NETHERITE_PICKAXE"),
            d(6.0, 8.5, 11.0, 14.0),
            d(1.05, 1.1, 1.15, 1.2),
            0.0,
            s(
               "Minera como ferro; impacto firme",
               "Minera como diamante; impacto pesado",
               "Minera como netherite; repulsão de forja",
               "Mineração 3x3 e atordoa escudos"
            )
         );
         case GNOMO -> new ArmasRaciais.Arma(
            s("Cetro Telúrico", "Cetro Telúrico II", "Cetro Telúrico III", "Cetro Telúrico IV"),
            s("BLAZE_ROD", "BLAZE_ROD", "BLAZE_ROD", "BLAZE_ROD"),
            d(4.5, 6.5, 8.5, 11.0),
            d(0.0, 0.0, 0.0, 0.0),
            0.0,
            s(
               "Projétil mineral (12 blocos)",
               "Projétil mineral + Carga Telúrica (14 blocos)",
               "Carga Telúrica com Lentidão (17 blocos)",
               "Carga Telúrica com fragmentos (20 blocos)"
            )
         );
         case ELFO -> new ArmasRaciais.Arma(
            s("Arco da Madeira Viva", "Arco da Madeira Viva II", "Arco da Madeira Viva III", "Arco da Madeira Viva IV"),
            s("BOW", "BOW", "BOW", "BOW"),
            d(5.0, 7.5, 10.0, 12.0),
            d(0.0, 0.0, 0.0, 0.0),
            0.0,
            s("Flecha leve sem queda", "Flecha precisa com Velocidade segurando", "Flecha veloz perfurante", "Flechas infinitas com rajada de vento")
         );
         case ELFO_SOMBRIO -> new ArmasRaciais.Arma(
            s("Adaga do Crepúsculo", "Adaga do Crepúsculo II", "Adaga do Crepúsculo III", "Adaga do Crepúsculo IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(4.0, 5.5, 7.5, 9.5),
            d(1.8, 1.85, 1.9, 2.0),
            -0.5,
            s(
               "Lâmina rápida de curta distância",
               "Crítico pelas costas ou no escuro",
               "Crítico ampliado nas sombras + cegueira",
               "Eliminação silenciosa; abate reseta manto"
            )
         );
         case GOBLIN -> new ArmasRaciais.Arma(
            s("Faca do Trapaceiro", "Faca do Trapaceiro II", "Faca do Trapaceiro III", "Faca do Trapaceiro IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "DIAMOND_SWORD"),
            d(4.0, 5.5, 7.5, 9.5),
            d(1.85, 1.9, 1.95, 2.0),
            -0.5,
            s("Golpes muito rápidos", "Chance de veneno leve", "Veneno constante e Saque natural", "Veneno aprimorado e saque em combate")
         );
         case ORC -> new ArmasRaciais.Arma(
            s("Machado de Guerra do Clã", "Machado de Guerra do Clã II", "Machado de Guerra do Clã III", "Machado de Guerra do Clã IV"),
            s("STONE_AXE", "IRON_AXE", "DIAMOND_AXE", "NETHERITE_AXE"),
            d(6.5, 9.0, 12.0, 15.5),
            d(0.95, 1.0, 1.05, 1.1),
            0.0,
            s("Golpe pesado de clã", "Quebra escudos com dano bruto", "Dano em cone e sangramento", "Devastação; abates estendem a Fúria")
         );
         case MEIO_GIGANTE -> new ArmasRaciais.Arma(
            s("Clava dos Antigos", "Clava dos Antigos II", "Clava dos Antigos III", "Clava dos Antigos IV"),
            s("WOODEN_AXE", "STONE_AXE", "IRON_AXE", "NETHERITE_AXE"),
            d(7.0, 10.0, 13.5, 17.0),
            d(0.8, 0.85, 0.9, 0.95),
            0.5,
            s("Clava pesada de alcance extra", "Impacto pesado com lentidão", "Onda de choque em área", "Golpe titânico que arremessa inimigos")
         );
         case DRACONIANO -> new ArmasRaciais.Arma(
            s("Cimitarra da Brasa Ancestral", "Cimitarra da Brasa Ancestral II", "Cimitarra da Brasa Ancestral III", "Cimitarra da Brasa Ancestral IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(5.0, 7.5, 10.0, 13.0),
            d(1.55, 1.6, 1.65, 1.7),
            0.0,
            s("Lâmina quente de brasa", "Incendeia o alvo em combate", "Dano extra e alcance em chamas", "Ondas de fogo; regenera no calor")
         );
         case MORTO_VIVO -> new ArmasRaciais.Arma(
            s("Foice das Criptas", "Foice das Criptas II", "Foice das Criptas III", "Foice das Criptas IV"),
            s("STONE_HOE", "IRON_HOE", "DIAMOND_HOE", "NETHERITE_HOE"),
            d(5.0, 7.5, 10.0, 13.0),
            d(1.45, 1.5, 1.55, 1.6),
            0.5,
            s("Foice sombria de alcance extra", "Cura ao abater inimigos", "Varredura ampla com cura por abate", "Wither ao bater e ergue esqueleto aliado")
         );
         case TRITAO -> new ArmasRaciais.Arma(
            s("Tridente das Marés", "Tridente das Marés II", "Tridente das Marés III", "Tridente das Marés IV"),
            s("TRIDENT", "TRIDENT", "TRIDENT", "TRIDENT"),
            d(5.0, 7.5, 10.0, 13.0),
            d(1.45, 1.5, 1.55, 1.6),
            0.5,
            s(
               "Combate aquático e retorno com Lealdade I",
               "Bônus de dano na água e retorno com Lealdade I",
               "Retorno imediato (Lealdade III)",
               "Raios na água/chuva e domínio das marés"
            )
         );
         case LICANTROPO -> new ArmasRaciais.Arma(
            s("Garra da Lua", "Garra da Lua II", "Garra da Lua III", "Garra da Lua IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(4.5, 6.0, 8.0, 10.0),
            d(1.75, 1.8, 1.9, 2.0),
            -0.5,
            s("Garras rápidas de curta distância", "Dano ampliado à noite", "Sangramento em ataques à noite", "Fúria lunar e roubo de vida na fera")
         );
         case FADA -> new ArmasRaciais.Arma(
            s("Varinha do Pólen Estelar", "Varinha do Pólen Estelar II", "Varinha do Pólen Estelar III", "Varinha do Pólen Estelar IV"),
            s("BLAZE_ROD", "BLAZE_ROD", "BLAZE_ROD", "BLAZE_ROD"),
            d(4.5, 6.5, 9.0, 12.0),
            d(0.0, 0.0, 0.0, 0.0),
            0.0,
            s("Disparo mágico feérico leve", "Disparo mágico com mais alcance", "Acertar inimigos cura aliados próximos", "Esferas de luz em cadeia e suporte")
         );
         case VAMPIRO -> new ArmasRaciais.Arma(
            s("Presas Sanguinárias", "Presas Sanguinárias II", "Presas Sanguinárias III", "Presas Sanguinárias IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(5.0, 7.0, 9.5, 12.0),
            d(1.1, 1.15, 1.2, 1.3),
            -1.0,
            s(
               "Mordida curta com sangramento leve",
               "Sangramento contínuo em combate",
               "Roubo de vida em curta distância",
               "Sustentação vampírica e Velocidade à noite"
            )
         );
         case MUMIA -> new ArmasRaciais.Arma(
            s("Khopesh dos Selos Antigos", "Khopesh dos Selos Antigos II", "Khopesh dos Selos Antigos III", "Khopesh dos Selos Antigos IV"),
            s("STONE_SWORD", "IRON_SWORD", "GOLDEN_SWORD", "NETHERITE_SWORD"),
            d(5.0, 7.5, 10.0, 13.5),
            d(1.35, 1.4, 1.45, 1.5),
            0.0,
            s("Lâmina antiga das dunas", "Selo de fome e cegueira breve", "Fraqueza e fome em área", "Maldição e tempestade de areia")
         );
         case SACI -> new ArmasRaciais.Arma(
            s("Bastão de Taquara", "Bastão de Taquara II", "Bastão de Taquara III", "Bastão de Taquara IV"),
            s("WOODEN_SWORD", "STONE_SWORD", "IRON_SWORD", "NETHERITE_SWORD"),
            d(4.5, 6.0, 8.0, 10.0),
            d(1.55, 1.6, 1.7, 1.8),
            0.5,
            s("Bastão leve com mobilidade", "Ataques no salto com Velocidade", "Empurrão de vento e agilidade", "Rajada de vento em campo aberto")
         );
         case ANANSI -> new ArmasRaciais.Arma(
            s("Agulha do Tecelão", "Agulha do Tecelão II", "Agulha do Tecelão III", "Agulha do Tecelão IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(4.0, 5.5, 7.5, 9.5),
            d(1.85, 1.9, 1.95, 2.0),
            -0.5,
            s(
               "Golpes rápidos de curta distância",
               "Aplica Lentidão em emboscada",
               "Lentidão II e Veneno em alvos presos",
               "Perfuração letal contra alvos lentos"
            )
         );
         case KITSUNE -> new ArmasRaciais.Arma(
            s("Leque das Chamas de Raposa", "Leque das Chamas de Raposa II", "Leque das Chamas de Raposa III", "Leque das Chamas de Raposa IV"),
            s("BLAZE_ROD", "BLAZE_ROD", "BLAZE_ROD", "BLAZE_ROD"),
            d(4.5, 6.5, 8.5, 11.0),
            d(0.0, 0.0, 0.0, 0.0),
            0.0,
            s(
               "Disparo mágico de fogo-fátuo (14 blocos)",
               "Disparo ilusório (18 blocos)",
               "Chamas com cegueira breve (21 blocos)",
               "Chamas de raposa incendiárias (24 blocos)"
            )
         );
         case VALHALLA -> new ArmasRaciais.Arma(
            s("Lança do Salão Dourado", "Lança do Salão Dourado II", "Lança do Salão Dourado III", "Lança do Salão Dourado IV"),
            s("STONE_SWORD", "IRON_SWORD", "DIAMOND_SWORD", "NETHERITE_SWORD"),
            d(5.5, 7.5, 10.0, 13.0),
            d(1.25, 1.3, 1.4, 1.5),
            1.0,
            s("Lança de longo alcance (+1 bloco)", "Resistência breve em combate", "Quebra escudos e protege aliados", "Aura heroica de linha de frente")
         );
         case ARBOREO -> new ArmasRaciais.Arma(
            s("Bastão de Seiva Viva", "Bastão de Seiva Viva II", "Bastão de Seiva Viva III", "Bastão de Seiva Viva IV"),
            s("WOODEN_AXE", "STONE_AXE", "IRON_AXE", "NETHERITE_AXE"),
            d(5.0, 7.0, 9.5, 12.0),
            d(1.25, 1.3, 1.4, 1.5),
            0.5,
            s("Bastão natural de alcance extra", "Aplica Lentidão leve no impacto", "Cura atrasada por seiva viva", "Sustentação forte e controle natural")
         );
      };
   }

   public ArmasRaciais(ReinosPlugin p) {
      this.p = p;
      this.tipo = new NamespacedKey(p, "arma_racial");
      this.tier = new NamespacedKey(p, "arma_tier");
      this.versao = new NamespacedKey(p, "arma_versao");
      this.retornoEmergencial = new NamespacedKey(p, "tridente_emergencia");
      // Retenta também após login, recarga de chunk ou reinício limpo; não carrega chunks.
      Bukkit.getScheduler().runTaskTimer(p, this::retentarTridentes, 40L, 40L);
      Bukkit.getScheduler().runTaskTimer(p, this::vigiarVazio, 1L, 1L);
   }

   public boolean ehArma(ItemStack it) {
      return it != null && !it.isEmpty() && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(this.tipo, PersistentDataType.STRING);
   }

   public int nivel(ItemStack it) {
      return this.ehArma(it)
         ? Math.max(1, Math.min(4, it.getItemMeta().getPersistentDataContainer().getOrDefault(this.tier, PersistentDataType.INTEGER, 1)))
         : 0;
   }

   public Raca raca(ItemStack it) {
      if (!this.ehArma(it)) {
         return null;
      } else {
         try {
            return Raca.valueOf(it.getItemMeta().getPersistentDataContainer().get(this.tipo, PersistentDataType.STRING));
         } catch (Exception var3) {
            return null;
         }
      }
   }

   public ItemStack criar(Raca r, int nivel) {
      int n = Math.max(1, Math.min(4, nivel));
      ArmasRaciais.Arma a = perfil(r);
      Material mat = Material.matchMaterial(a.material(n));
      if (mat == null) {
         mat = Material.IRON_SWORD;
      }

      ItemStack it = new ItemStack(mat);
      it.editMeta(
         m -> {
            m.displayName(
               Component.text(a.nome(n), List.of(NamedTextColor.WHITE, NamedTextColor.GREEN, NamedTextColor.AQUA, NamedTextColor.LIGHT_PURPLE).get(n - 1))
                  .decoration(TextDecoration.ITALIC, false)
            );
            List<Component> lore = new ArrayList<>();
            lore.add(
               Component.text(
                  List.of("Estágio 1 · Inicial Racial", "Estágio 2 · Temperada Racial", "Estágio 3 · Forjada Racial", "Estágio 4 · Relíquia Épica").get(n - 1),
                  NamedTextColor.GOLD
               )
            );
            if (a.corpoACorpo()) {
               lore.add(
                  Component.text(
                     fmt(a.dano(n))
                        + " de dano · "
                        + fmt(a.velocidade(n))
                        + " de velocidade"
                        + (a.alcance() > 0.0 ? " · +" + fmt(a.alcance()) + " alcance" : ""),
                     NamedTextColor.GRAY
                  )
               );
            } else {
               lore.add(Component.text(fmt(a.dano(n)) + " de dano " + (r == Raca.ELFO ? "por flecha" : "mágico"), NamedTextColor.GRAY));
            }

            lore.add(Component.text("◆ " + a.efeito(n), NamedTextColor.YELLOW));
            lore.add(Component.text("Inquebrável · Soulbound · arma de " + r.masculino, NamedTextColor.DARK_GRAY));
            if (r == Raca.TRITAO) {
               lore.add(Component.text("Agache e segure o botão de usar para preparar o arremesso.", NamedTextColor.GRAY));
            }
            if (n < 4) {
               lore.add(Component.text("/arma melhorar → estágio " + (n + 1), NamedTextColor.DARK_GRAY));
            }

            m.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
            m.setUnbreakable(true);
            m.getPersistentDataContainer().set(this.tipo, PersistentDataType.STRING, r.name());
            m.getPersistentDataContainer().set(this.tier, PersistentDataType.INTEGER, n);
            m.getPersistentDataContainer().set(this.versao, PersistentDataType.INTEGER, 4);
            HashMultimap<Attribute, AttributeModifier> mods = HashMultimap.create();
            if (a.corpoACorpo()) {
               mods.put(
                  Attribute.ATTACK_DAMAGE,
                  new AttributeModifier(new NamespacedKey(this.p, "arma_dano"), a.dano(n) - 1.0, Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)
               );
               mods.put(
                  Attribute.ATTACK_SPEED,
                  new AttributeModifier(new NamespacedKey(this.p, "arma_ritmo"), a.velocidade(n) - 4.0, Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)
               );
            }

            double alc = a.alcance() + (r == Raca.DRACONIANO && n >= 3 ? 1.5 : 0.0);
            if (alc > 0.0) {
               mods.put(
                  Attribute.ENTITY_INTERACTION_RANGE,
                  new AttributeModifier(new NamespacedKey(this.p, "arma_alcance"), alc, Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)
               );
            }

            m.setAttributeModifiers(mods.isEmpty() ? null : mods);
            if (r == Raca.GNOMO && n >= 3) {
               m.addEnchant(Enchantment.FORTUNE, 2, true);
            }

            if (r == Raca.GOBLIN && n >= 3) {
               m.addEnchant(Enchantment.LOOTING, 1, true);
            }

            if (r == Raca.TRITAO) {
               m.addEnchant(Enchantment.LOYALTY, lealdade(n), true);
            }

            if (r == Raca.ELFO && n >= 4) {
               m.addEnchant(Enchantment.INFINITY, 1, true);
            }
         }
      );
      it.setData(DataComponentTypes.ITEM_MODEL, modelo(r, n));

      if (n >= 4) {
         it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      }

      return it;
   }

   private static Key modelo(Raca r, int nivel) {
      return Key.key("reinos", "armas/" + r.chave() + "_" + Math.min(Math.max(nivel, 1), 3));
   }

   private static String fmt(double v) {
      return v == Math.floor(v) ? String.valueOf((int)v) : String.valueOf(v).replace('.', ',');
   }

   private static int lealdade(int nivel) {
      return nivel >= 3 ? 3 : 1;
   }

   public boolean tridenteRacial(ItemStack it) {
      return it != null && it.getType() == Material.TRIDENT && this.raca(it) == Raca.TRITAO;
   }

   private boolean precisaLealdade(ItemStack it) {
      return !it.containsEnchantment(Enchantment.RIPTIDE) && it.getEnchantmentLevel(Enchantment.LOYALTY) < lealdade(this.nivel(it));
   }

   public ItemStack atualizar(ItemStack it) {
      if (this.tridenteRacial(it)) {
         if (!this.precisaLealdade(it)) {
            return it;
         }
         // O item já emitido pode ter desgaste, atributos e dados de outros plugins.
         ItemStack corrigido = it.clone();
         corrigido.addUnsafeEnchantment(Enchantment.LOYALTY, lealdade(this.nivel(it)));
         return corrigido;
      }
      if (it != null && it.getType() == Material.BOW && this.raca(it) == Raca.ELFO && !it.isDataOverridden(DataComponentTypes.ITEM_MODEL)) {
         // Arcos emitidos antes do modelo 3D: só a aparência entra, o resto do item fica como está.
         ItemStack comModelo = it.clone();
         comModelo.setData(DataComponentTypes.ITEM_MODEL, modelo(Raca.ELFO, this.nivel(it)));
         return comModelo;
      }
      if (!this.ehArma(it)) {
         return it;
      } else {
         Integer v = it.getItemMeta().getPersistentDataContainer().get(this.versao, PersistentDataType.INTEGER);
         if (v != null && v == 4) {
            return it;
         } else {
            Raca r = this.raca(it);
            if (r == null) {
               return it;
            } else {
               ItemStack novo = this.criar(r, this.nivel(it));
               it.getEnchantments().forEach((e, l) -> {
                  if (novo.getEnchantmentLevel(e) < l) {
                     novo.addUnsafeEnchantment(e, l);
                  }
               });
               return novo;
            }
         }
      }
   }

   public void atualizarInventario(Player pl) {
      PlayerInventory inv = pl.getInventory();

      for (int i = 0; i < inv.getSize(); i++) {
         ItemStack it = inv.getItem(i);
         if (this.ehArma(it)) {
            ItemStack n = this.atualizar(it);
            if (n != it) {
               inv.setItem(i, n);
            }
         }
      }

      Inventory ec = pl.getEnderChest();

      for (int ix = 0; ix < ec.getSize(); ix++) {
         ItemStack it = ec.getItem(ix);
         if (this.ehArma(it)) {
            ItemStack n = this.atualizar(it);
            if (n != it) {
               ec.setItem(ix, n);
            }
         }
      }
   }

   @EventHandler
   public void entrou(PlayerJoinEvent e) {
      Bukkit.getScheduler().runTaskLater(this.p, () -> {
         if (e.getPlayer().isOnline()) {
            this.atualizarInventario(e.getPlayer());
         }
      }, 20L);
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void abriu(InventoryOpenEvent e) {
      if (e.getPlayer() instanceof Player pl) {
         this.interromperArremesso(pl);
      }
      for (int i = 0; i < e.getInventory().getSize(); i++) {
         ItemStack it = e.getInventory().getItem(i);
         if (this.ehArma(it)) {
            ItemStack n = this.atualizar(it);
            if (n != it) {
               e.getInventory().setItem(i, n);
            }
         }
      }
   }

   private void interromperArremesso(Player pl) {
      this.arremessosPreparados.remove(pl.getUniqueId());
      if (pl.hasActiveItem() && this.tridenteRacial(pl.getActiveItem())) {
         pl.clearActiveItem();
      }
   }

   private boolean npc(Entity entidade) {
      return entidade != null && (entidade instanceof AbstractVillager
         || this.p.vida.papel(entidade) != null || this.p.corpos != null && this.p.corpos.donoDe(entidade) != null);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void cliqueEmEntidade(PlayerInteractEntityEvent e) {
      // No Paper 26.3, PlayerInteractAtEntityEvent usa a mesma lista de handlers.
      if (e.isCancelled() || this.npc(e.getRightClicked())) {
         this.interromperArremesso(e.getPlayer());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void prepararArremesso(PlayerInteractEvent e) {
      Action acao = e.getAction();
      if (acao != Action.RIGHT_CLICK_AIR && acao != Action.RIGHT_CLICK_BLOCK) {
         return;
      }
      Player pl = e.getPlayer();
      Block bloco = e.getClickedBlock();
      if (bloco != null && bloco.getType().isInteractable()) {
         this.interromperArremesso(pl);
         if (this.tridenteRacial(e.getItem())) {
            e.setUseItemInHand(Event.Result.DENY);
         }
         return;
      }
      ItemStack item = e.getItem();
      if (!this.tridenteRacial(item)) {
         return;
      }
      if (e.useItemInHand() == Event.Result.DENY || !pl.isSneaking() || this.emInterface(pl)
         || acao == Action.RIGHT_CLICK_AIR && (this.npc(pl.getTargetEntity(6, false)) || this.miraBlocoInterativo(pl))) {
         this.interromperArremesso(pl);
         e.setUseItemInHand(Event.Result.DENY);
         return;
      }
      if (pl.hasActiveItem() && e.getHand() != pl.getActiveItemHand()) {
         e.setUseItemInHand(Event.Result.DENY);
         return;
      }
      if (this.precisaLealdade(item)) {
         item.addUnsafeEnchantment(Enchantment.LOYALTY, lealdade(this.nivel(item)));
      }
      this.arremessosPreparados.put(pl.getUniqueId(), e.getHand());
   }

   private boolean miraBlocoInterativo(Player pl) {
      Block alvo = pl.getTargetBlockExact(6);
      return alvo != null && alvo.getType().isInteractable();
   }

   private boolean emInterface(Player pl) {
      InventoryType tipo = pl.getOpenInventory().getTopInventory().getType();
      return tipo != InventoryType.CRAFTING && tipo != InventoryType.CREATIVE;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void lancarTridente(PlayerLaunchProjectileEvent e) {
      if (!(e.getProjectile() instanceof Trident) || !this.tridenteRacial(e.getItemStack())) {
         return;
      }
      Player pl = e.getPlayer();
      EquipmentSlot mao = this.arremessosPreparados.remove(pl.getUniqueId());
      // O Paper ainda não inseriu o projétil nem consumiu o item.
      if (mao == null || this.emInterface(pl) || !pl.hasActiveItem() || mao != pl.getActiveItemHand()
         || !this.tridenteRacial(pl.getActiveItem()) || !e.shouldConsume() && pl.getGameMode() != GameMode.CREATIVE) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void recolherTridente(PlayerPickupArrowEvent e) {
      if (e.getArrow() instanceof Trident tr && this.tridenteRacial(tr.getItemStack())
         && !e.getPlayer().getUniqueId().equals(tr.getOwnerUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.arremessosPreparados.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void vigiarLancamento(PlayerLaunchProjectileEvent e) {
      if (e.getProjectile() instanceof Trident tr && e.shouldConsume()
         && e.getPlayer().getGameMode() != GameMode.CREATIVE && this.tridenteRacial(e.getItemStack())) {
         this.tridentesVigiados.add(tr.getUniqueId());
      }
   }

   private boolean tridenteRecuperavel(Trident tr) {
      return tr.isValid() && !tr.isDead() && tr.getOwnerUniqueId() != null
         && tr.getPickupStatus() == org.bukkit.entity.AbstractArrow.PickupStatus.ALLOWED
         && this.tridenteRacial(tr.getItemStack()) && tr.getItemStack().getAmount() == 1;
   }

   // Só examina UUIDs conhecidos por tique. A descoberta dos carregados continua a cada 40 tiques.
   private void vigiarVazio() {
      var it = this.tridentesVigiados.iterator();
      while (it.hasNext()) {
         if (!(Bukkit.getEntity(it.next()) instanceof Trident tr) || !this.tridenteRecuperavel(tr)) {
            it.remove();
            continue;
         }
         boolean retido = tr.getPersistentDataContainer().has(this.retornoEmergencial, PersistentDataType.BYTE);
         double limite = tr.getWorld().getMinHeight() + 4.0;
         if (!retido && !(tr.getVelocity().getY() < 0
            && tr.getLocation().getY() + 2.0 * tr.getVelocity().getY() <= limite)) continue;
         Player dono = Bukkit.getPlayer(tr.getOwnerUniqueId());
         if (dono != null && this.resgatarTridente(dono, tr, true)) {
            it.remove();
            continue;
         }
         // Sem destino de inventário: conservar a entidade original, não criar um Item nem outra arma.
         tr.getPersistentDataContainer().set(this.retornoEmergencial, PersistentDataType.BYTE, (byte) 1);
         tr.setGravity(false);
         tr.setVelocity(new org.bukkit.util.Vector());
      }
   }

   // Retira apenas o projétil físico do dono. Não fabrica uma cópia a partir do nível.
   private boolean resgatarTridente(Player pl, Trident tr) {
      return this.resgatarTridente(pl, tr, false);
   }

   private boolean resgatarTridente(Player pl, Trident tr, boolean emergencia) {
      if (!pl.isOnline() || pl.isDead() || !this.tridenteRecuperavel(tr)
         || !pl.getUniqueId().equals(tr.getOwnerUniqueId())
         || !emergencia && tr.getTicksLived() < 200) return false;
      int slot = pl.getInventory().firstEmpty();
      if (slot < 0) return false;
      ItemStack arma = this.atualizar(tr.getItemStack().clone());
      if (arma.getAmount() != 1) return false;
      pl.getInventory().setItem(slot, arma);
      tr.remove();
      pl.sendMessage("Seu Tridente das Marés foi recuperado.");
      return true;
   }

   private void retentarTridentes() {
      for (var mundo : Bukkit.getWorlds()) {
         for (Trident tr : mundo.getEntitiesByClass(Trident.class)) {
            UUID dono = tr.getOwnerUniqueId();
            if (!this.tridenteRecuperavel(tr)) continue;
            this.tridentesVigiados.add(tr.getUniqueId());
            Player pl = Bukkit.getPlayer(dono);
            if (pl != null) this.resgatarTridente(pl, tr);
         }
      }
   }

   private Trident tridenteEmVoo(Player pl) {
      for (var mundo : Bukkit.getWorlds()) {
         for (Trident tr : mundo.getEntitiesByClass(Trident.class)) {
            if (pl.getUniqueId().equals(tr.getOwnerUniqueId()) && this.tridenteRacial(tr.getItemStack())) {
               return tr;
            }
         }
      }
      return null;
   }

   public boolean entregar(Player pl) {
      Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
      if (j.raca == null || j.armaRecebida) {
         return false;
      } else if (pl.getInventory().firstEmpty() < 0) {
         pl.sendMessage("Libere um espaço e use /arma para receber sua arma inicial.");
         return false;
      } else {
         pl.getInventory().addItem(new ItemStack[]{this.criar(j.raca, 1)});
         j.armaRecebida = true;
         this.p.armazem.salvar();
         pl.sendMessage("Arma tradicional recebida. Você pode usar outras armas e qualquer classe.");
         return true;
      }
   }

   public static Map<Material, Integer> receita(int tier) {
      return switch (tier) {
         case 2 -> Map.of(Material.IRON_INGOT, 16, Material.GOLD_INGOT, 8);
         case 3 -> Map.of(Material.DIAMOND, 24, Material.GOLD_INGOT, 16);
         default -> Map.of(Material.NETHERITE_INGOT, 4, Material.DIAMOND, 16);
      };
   }

   public static String textoReceita(int tier) {
      return switch (tier) {
         case 2 -> "16 lingotes de ferro + 8 lingotes de ouro";
         case 3 -> "24 diamantes + 16 lingotes de ouro";
         default -> "4 lingotes de netherite + 16 diamantes + 1 troféu de chefe (Estrela do Nether, Coroa do Rei Lich ou Coração de Bronze)";
      };
   }

   private int trofeu(Player pl) {
      PlayerInventory inv = pl.getInventory();

      for (int i = 0; i < inv.getSize(); i++) {
         ItemStack it = inv.getItem(i);
         if (it != null && !it.isEmpty()) {
            if (it.getType() == Material.NETHER_STAR && !it.hasItemMeta()) {
               return i;
            }

            if (this.p.chefes != null && this.p.chefes.ehTrofeuChefe(it)) {
               return i;
            }

            if (it.hasItemMeta() && TROFEUS_MUNDO.contains(it.getItemMeta().getPersistentDataContainer().get(this.itemMundo, PersistentDataType.STRING))) {
               return i;
            }
         }
      }

      return -1;
   }

   private boolean pagar(Player pl, Map<Material, Integer> custo) {
      for (Entry<Material, Integer> e : custo.entrySet()) {
         if (!pl.getInventory().containsAtLeast(new ItemStack(e.getKey()), e.getValue())) {
            return false;
         }
      }

      for (Entry<Material, Integer> ex : custo.entrySet()) {
         pl.getInventory().removeItem(new ItemStack[]{new ItemStack(ex.getKey(), ex.getValue())});
      }

      return true;
   }

   @Override
   public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
      if (s instanceof Player pl) {
         Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
         if (!this.p.aventura.jogando(pl)) {
            pl.sendMessage("Conclua sua origem e saia do Salão.");
            return true;
         } else if (!j.armaRecebida) {
            this.entregar(pl);
            return true;
         } else if (a.length == 0) {
            ArmasRaciais.Arma ar = perfil(j.raca);
            pl.sendMessage("Arma tradicional de " + j.raca.masculino + ":");

            for (int t = 1; t <= 4; t++) {
               pl.sendMessage(
                  " Estágio "
                     + t
                     + " · "
                     + ar.nome(t)
                     + " — "
                     + (ar.corpoACorpo() ? fmt(ar.dano(t)) + " dano / " + fmt(ar.velocidade(t)) + " vel." : fmt(ar.dano(t)) + " dano")
                     + " — "
                     + ar.efeito(t)
               );
            }

            pl.sendMessage(
               "/arma melhorar (segure a arma) · estágio 2: nível 2 + "
                  + textoReceita(2)
                  + " · estágio 3: nível 3 + "
                  + textoReceita(3)
                  + " · estágio 4: nível 5 + "
                  + textoReceita(4)
                  + ". /arma recuperar."
            );
            return true;
         } else if (this.p.aventura.emCombate(pl)) {
            pl.sendMessage("Espere sair de combate.");
            return true;
         } else if (a[0].equalsIgnoreCase("recuperar")) {
            Trident voando = j.raca == Raca.TRITAO ? this.tridenteEmVoo(pl) : null;
            if (voando != null) {
               if (this.resgatarTridente(pl, voando)) return true;
               pl.sendMessage("Seu tridente ainda está em voo. Libere um espaço para recebê-lo.");
               return true;
            }
            if (Arrays.stream(pl.getInventory().getContents()).anyMatch(it -> this.raca(it) == j.raca)) {
               pl.sendMessage("Você já está carregando sua arma tradicional.");
               return true;
            } else if (pl.hasPermission("reinos.admin")) {
               if (pl.getInventory().firstEmpty() < 0) {
                  pl.sendMessage("Libere um espaço no inventário.");
                  return true;
               } else {
                  pl.getInventory().addItem(new ItemStack[]{this.criar(j.raca, 1)});
                  pl.sendMessage("Arma tradicional de " + j.raca.masculino + " entregue.");
                  return true;
               }
            } else {
               NamespacedKey kRec = new NamespacedKey(this.p, "arma_recuperada_em");
               long ultima = pl.getPersistentDataContainer().getOrDefault(kRec, PersistentDataType.LONG, 0L);
               long espera = 86400000L - (System.currentTimeMillis() - ultima);
               if (espera > 0L) {
                  pl.sendMessage("Os ferreiros só fabricam outra arma tradicional daqui a " + Regras.duracao(espera) + ".");
                  return true;
               } else if (pl.getInventory().firstEmpty() >= 0 && this.pagar(pl, Map.of(Material.IRON_INGOT, 2, Material.OAK_LOG, 8))) {
                  pl.getInventory().addItem(new ItemStack[]{this.criar(j.raca, 1)});
                  pl.getPersistentDataContainer().set(new NamespacedKey(this.p, "arma_recuperada_em"), PersistentDataType.LONG, System.currentTimeMillis());
                  pl.sendMessage("Uma nova versão inicial foi fabricada. A próxima, só em 24 horas.");
                  return true;
               } else {
                  pl.sendMessage("Requer espaço livre, 2 ferros e 8 troncos de carvalho.");
                  return true;
               }
            }
         } else if (!a[0].equalsIgnoreCase("melhorar")) {
            pl.sendMessage("/arma melhorar | recuperar");
            return true;
         } else {
            ItemStack atual = pl.getInventory().getItemInMainHand();
            int n = this.nivel(atual);
            Raca origem = this.raca(atual);
            if (origem != null && n < 4) {
               Dados.Reino r = this.p.armazem.reinoDe(j.id);
               int alvo = n + 1;
               int minimo = alvo == 2 ? 2 : (alvo == 3 ? 3 : 5);
               if (r != null && r.nivel >= minimo) {
                  int slotTrofeu = alvo == 4 ? this.trofeu(pl) : -2;
                  if (slotTrofeu == -1) {
                     pl.sendMessage("Falta o troféu de chefe: Estrela do Nether, Coroa do Rei Lich ou Coração de Bronze.");
                     return true;
                  } else if (!this.pagar(pl, receita(alvo))) {
                     pl.sendMessage("Entregue no inventário: " + textoReceita(alvo) + ".");
                     return true;
                  } else {
                     if (slotTrofeu >= 0) {
                        ItemStack tr = pl.getInventory().getItem(slotTrofeu);
                        if (tr != null) {
                           tr.setAmount(tr.getAmount() - 1);
                        }
                     }

                     ItemStack novo = this.criar(origem, alvo);
                     if (origem == Raca.TRITAO && atual.containsEnchantment(Enchantment.RIPTIDE)
                        && !atual.containsEnchantment(Enchantment.LOYALTY)) {
                        novo.removeEnchantment(Enchantment.LOYALTY);
                     }
                     atual.getEnchantments().forEach((en, lv) -> {
                        if (novo.getEnchantmentLevel(en) < lv) {
                           novo.addUnsafeEnchantment(en, lv);
                        }
                     });
                     pl.getInventory().setItemInMainHand(novo);
                     pl.sendMessage("Arma melhorada para estágio " + alvo + ".");
                     return true;
                  }
               } else {
                  pl.sendMessage("Seu reino precisa ser " + Regras.nomeNivel(minimo) + " (nível " + minimo + "). Materiais: " + textoReceita(alvo) + ".");
                  return true;
               }
            } else {
               pl.sendMessage("Segure uma arma tradicional abaixo do estágio 4.");
               return true;
            }
         }
      } else {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
   }

   @EventHandler
   public void receita(PrepareItemCraftEvent e) {
      for (ItemStack it : e.getInventory().getMatrix()) {
         if (this.ehArma(it)) {
            e.getInventory().setResult(null);
            return;
         }
      }
   }

   @EventHandler
   public void bigorna(PrepareAnvilEvent e) {
      ItemStack a = e.getInventory().getFirstItem();
      ItemStack b = e.getInventory().getSecondItem();
      if (this.ehArma(b) || this.ehArma(a) && b != null && !b.isEmpty() && b.getType() == a.getType()) {
         e.setResult(null);
      }
   }

   @EventHandler
   public void ferraria(PrepareSmithingEvent e) {
      for (ItemStack it : e.getInventory().getContents()) {
         if (this.ehArma(it)) {
            e.setResult(null);
            return;
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void naoDropar(PlayerDropItemEvent e) {
      if (this.ehArma(e.getItemDrop().getItemStack())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void naoJogarFora(InventoryClickEvent e) {
      if (e.getSlot() == -999 && this.ehArma(e.getCursor())
         || (e.getClick() == ClickType.DROP || e.getClick() == ClickType.CONTROL_DROP) && this.ehArma(e.getCurrentItem())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void guardarAoMorrer(PlayerDeathEvent e) {
      if (!e.getKeepInventory()) {
         List<ItemStack> salvas = new ArrayList<>();
         e.getDrops().removeIf(it -> {
            if (this.ehArma(it)) {
               salvas.add(it.clone());
               return true;
            } else {
               return false;
            }
         });
         if (!salvas.isEmpty()) {
            this.guardadasMorte.computeIfAbsent(e.getEntity().getUniqueId(), k -> new ArrayList<>()).addAll(salvas);
         }
      }
   }

   @EventHandler
   public void devolverAoRenascer(PlayerRespawnEvent e) {
      List<ItemStack> salvas = this.guardadasMorte.remove(e.getPlayer().getUniqueId());
      if (salvas != null && !salvas.isEmpty()) {
         Bukkit.getScheduler().runTaskLater(this.p, () -> {
            if (e.getPlayer().isOnline()) {
               for (ItemStack it : salvas) {
                  e.getPlayer().getInventory().addItem(new ItemStack[]{it});
               }
            }
         }, 2L);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void imuneADano(EntityDamageEvent e) {
      if (e.getEntity() instanceof Item item && this.ehArma(item.getItemStack())) {
         e.setCancelled(true);
      }
   }

   public record Arma(String[] nomes, String[] materiais, double[] dano, double[] velocidade, double alcance, String[] efeitos) {
      public String nome() {
         return this.nomes[0];
      }

      public String material() {
         return this.materiais[0];
      }

      public String nome(int t) {
         return this.nomes[Math.max(0, Math.min(this.nomes.length - 1, t - 1))];
      }

      public String material(int t) {
         return this.materiais[Math.max(0, Math.min(this.materiais.length - 1, t - 1))];
      }

      public double dano(int t) {
         return this.dano[Math.max(0, Math.min(this.dano.length - 1, t - 1))];
      }

      public double velocidade(int t) {
         return this.velocidade[Math.max(0, Math.min(this.velocidade.length - 1, t - 1))];
      }

      public String efeito(int t) {
         return this.efeitos[Math.max(0, Math.min(this.efeitos.length - 1, t - 1))];
      }

      public boolean corpoACorpo() {
         return this.velocidade[0] > 0.0;
      }
   }
}
