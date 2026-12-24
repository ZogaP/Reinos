package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Regras;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class EstoqueBau implements Listener {
   private final ReinosPlugin p;
   private final Map<String, Long> ultimoAvisoSemBau = new HashMap<>();
   private final Map<String, Map<String, Integer>> cacheBau = new HashMap<>();

   public EstoqueBau(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 200L, 200L);
   }

   public static Material materialDaCategoria(String cat) {
      if (cat == null) {
         return null;
      } else {
         String nome = Regras.ITEM_DA_CATEGORIA.get(cat.toLowerCase(Locale.ROOT));
         return nome == null ? null : Material.matchMaterial(nome);
      }
   }

   public Block blocoBau(Dados.Reino r, boolean forcarChunk) {
      if (r != null && !r.npc && r.bauEstoque != null && !r.bauEstoque.isBlank() && r.mundo != null) {
         World w = Bukkit.getWorld(r.mundo);
         if (w == null) {
            return null;
         } else {
            String[] pts = r.bauEstoque.split(",");
            if (pts.length < 3) {
               return null;
            } else {
               try {
                  int x = Integer.parseInt(pts[0].trim());
                  int y = Integer.parseInt(pts[1].trim());
                  int z = Integer.parseInt(pts[2].trim());
                  if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                     if (!forcarChunk) {
                        return null;
                     }

                     w.getChunkAt(x >> 4, z >> 4);
                  }

                  Block b = w.getBlockAt(x, y, z);
                  return b.getState() instanceof Container ? b : null;
               } catch (NumberFormatException var9) {
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   public Block blocoBau(Dados.Reino r) {
      return this.blocoBau(r, false);
   }

   public Inventory inventarioBau(Dados.Reino r, boolean forcarChunk) {
      Block b = this.blocoBau(r, forcarChunk);
      return b != null && b.getState() instanceof Container c ? c.getInventory() : null;
   }

   public Inventory inventarioBau(Dados.Reino r) {
      return this.inventarioBau(r, false);
   }

   public int depositar(Dados.Reino r, String categoria, int qtd) {
      if (r == null || qtd <= 0) {
         return 0;
      } else if (r.npc) {
         r.estoque.merge(categoria, qtd, Integer::sum);
         return qtd;
      } else {
         Material mat = materialDaCategoria(categoria);
         int total = qtd;
         if (mat != null && this.p.huts != null) qtd = this.p.huts.depositarArmazens(r, mat, qtd);
         if (qtd == 0) return total;
         Inventory inv = mat == null ? null : this.inventarioBau(r);
         if (inv == null) {
            r.estoque.merge(categoria, qtd, Integer::sum);
            if (r.bauEstoque == null) {
               this.avisarSemBau(r);
            }

            return total - qtd;
         } else {
            int restante = adicionarAoInventario(inv, mat, qtd);
            int entrou = qtd - restante;
            if (entrou > 0) {
               Block b = this.blocoBau(r);
               if (b != null) {
                  b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, b.getLocation().add(0.5, 1.05, 0.5), 4, 0.25, 0.15, 0.25);
                  b.getWorld().playSound(b.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.35F, 1.15F);
               }
            }

            if (restante > 0) {
               r.estoque.merge(categoria, restante, Integer::sum);
            }

            return total - restante;
         }
      }
   }

   public static int adicionarAoInventario(Inventory inv, Material mat, int qtd) {
      int falta = qtd;
      int max = Math.max(1, mat.getMaxStackSize());

      while (falta > 0) {
         int lote = Math.min(falta, max);
         Map<Integer, ItemStack> sobra = inv.addItem(new ItemStack(mat, lote));
         int naoCoube = 0;

         for (ItemStack it : sobra.values()) {
            naoCoube += it.getAmount();
         }

         falta -= lote - naoCoube;
         if (naoCoube > 0) {
            break;
         }
      }

      return falta;
   }

   public int despejarPendentes(Dados.Reino r) {
      Inventory inv = this.inventarioBau(r);
      if (inv == null) {
         return 0;
      } else {
         int totalEntrou = 0;

         for (String cat : new ArrayList<>(r.estoque.keySet())) {
            int pend = r.estoque.getOrDefault(cat, 0);
            if (pend > 0) {
               Material mat = materialDaCategoria(cat);
               if (mat != null) {
                  int sobra = adicionarAoInventario(inv, mat, pend);
                  int entrou = pend - sobra;
                  if (entrou > 0) {
                     if (sobra <= 0) {
                        r.estoque.remove(cat);
                     } else {
                        r.estoque.put(cat, sobra);
                     }

                     totalEntrou += entrou;
                  }
               }
            }
         }

         if (totalEntrou > 0) {
            this.p.armazem.salvar();
         }

         return totalEntrou;
      }
   }

   public Map<String, Integer> conteudoBau(Dados.Reino r) {
      if (r != null && !r.npc && r.bauEstoque != null && !r.bauEstoque.isBlank()) {
         Inventory inv = this.inventarioBau(r, false);
         if (inv == null) {
            Map<String, Integer> cached = this.cacheBau.get(r.id);
            if (cached != null) {
               return new LinkedHashMap<>(cached);
            }

            inv = this.inventarioBau(r, true);
            if (inv == null) {
               return Map.of();
            }
         }

         Map<String, Integer> map = new LinkedHashMap<>();

         for (ItemStack it : inv.getContents()) {
            if (it != null && !it.getType().isAir()) {
               String cat = Regras.categoria(it.getType().name());
               if (cat != null) {
                  map.merge(cat, it.getAmount(), Integer::sum);
               }
            }
         }

         this.cacheBau.put(r.id, new LinkedHashMap<>(map));
         return map;
      } else {
         return Map.of();
      }
   }

   @EventHandler
   public void fechouBau(InventoryCloseEvent e) {
      if (e.getInventory().getLocation() != null) {
         Location loc = e.getInventory().getLocation();

         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (!r.npc && r.bauEstoque != null) {
               Block b = this.blocoBau(r, false);
               if (b != null && b.getWorld().equals(loc.getWorld()) && b.getLocation().distanceSquared(loc) <= 4.0) {
                  this.conteudoBau(r);
               }
            }
         }
      }
   }

   public int totalDisponivel(Dados.Reino r, String categoria) {
      int pend = r.estoque.getOrDefault(categoria, 0);
      return r.npc ? pend : pend + this.conteudoBau(r).getOrDefault(categoria, 0);
   }

   public boolean depositarItem(Dados.Reino r, ItemStack it) {
      if (r != null && it != null && !it.getType().isAir()) {
         Inventory inv = this.inventarioBau(r, true);
         if (inv == null) {
            return false;
         } else {
            Map<Integer, ItemStack> sobra = inv.addItem(it.clone());
            this.conteudoBau(r);
            return sobra.isEmpty();
         }
      } else {
         return false;
      }
   }

   public boolean temBau(Dados.Reino r) {
      return r != null && !r.npc && r.bauEstoque != null && !r.bauEstoque.isBlank();
   }

   public int retirar(Dados.Reino r, String categoria, int qtd) {
      if (r != null && qtd > 0) {
         int falta = qtd;
         Inventory inv = this.inventarioBau(r, true);
         if (inv != null) {
            for (int i = 0; i < inv.getSize() && falta > 0; i++) {
               ItemStack it = inv.getItem(i);
               if (it != null && !it.getType().isAir() && categoria.equals(Regras.categoria(it.getType().name()))) {
                  int tirar = Math.min(falta, it.getAmount());
                  if (tirar >= it.getAmount()) {
                     inv.setItem(i, null);
                  } else {
                     it.setAmount(it.getAmount() - tirar);
                  }

                  falta -= tirar;
               }
            }

            this.conteudoBau(r);
         }

         if (falta > 0) {
            int pend = r.estoque.getOrDefault(categoria, 0);
            int tirar = Math.min(falta, pend);
            if (tirar > 0) {
               int resto = pend - tirar;
               if (resto <= 0) {
                  r.estoque.remove(categoria);
               } else {
                  r.estoque.put(categoria, resto);
               }

               falta -= tirar;
            }
         }

         return qtd - falta;
      } else {
         return 0;
      }
   }

   private void avisarSemBau(Dados.Reino r) {
      long agora = System.currentTimeMillis();
      if (agora - this.ultimoAvisoSemBau.getOrDefault(r.id, 0L) >= 600000L) {
         this.ultimoAvisoSemBau.put(r.id, agora);
         if (r.dono != null) {
            Player sob = Bukkit.getPlayer(r.dono);
            if (sob != null) {
               sob.sendMessage(
                  Component.text(
                     "\ud83d\udce6 Dica: mire em um baú ou barril da sua vila e use /reino estoque para os trabalhadores guardarem os recursos lá dentro!",
                     NamedTextColor.YELLOW
                  )
               );
            }
         }
      }
   }

   private void tique() {
      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         if (!r.npc && r.bauEstoque != null) {
            this.p.reinos.recolherParaEstoque(r);
            this.despejarPendentes(r);
         }
      }
   }

   public void comando(Player pl, Dados.Reino r, String[] a) {
      if (r == null) {
         pl.sendMessage(Component.text("Você não tem reino.", NamedTextColor.RED));
      } else if (a.length <= 1 || !a[1].equalsIgnoreCase("remover")) {
         Block mirado = pl.getTargetBlockExact(6);
         if (mirado == null || !(mirado.getState() instanceof Container) || a.length != 1 && !a[1].equalsIgnoreCase("definir")) {
            if (r.bauEstoque == null) {
               pl.sendMessage(Component.text("\ud83d\udce6 " + r.nome + " ainda não tem um Baú de Estoque definido.", NamedTextColor.YELLOW));
               pl.sendMessage(Component.text("Mire em um Baú, Baú Duplo ou Barril dentro da vila e use /reino estoque para definir!", NamedTextColor.GRAY));
               if (!r.estoque.isEmpty()) {
                  pl.sendMessage(Component.text("Aguardando baú (pendente): " + r.estoque, NamedTextColor.GRAY));
               }
            } else {
               Block b = this.blocoBau(r);
               Map<String, Integer> noBau = this.conteudoBau(r);
               pl.sendMessage(Component.text("— Baú de Estoque de " + r.nome + " (" + r.bauEstoque + ") —", NamedTextColor.GOLD));
               pl.sendMessage(Component.text("Itens no baú: " + (noBau.isEmpty() ? "vazio (ou chunk longe)" : noBau.toString()), NamedTextColor.YELLOW));
               if (!r.estoque.isEmpty()) {
                  pl.sendMessage(Component.text("Pendente para entrar no baú (se estiver cheio): " + r.estoque, NamedTextColor.GRAY));
               }

               if (b != null && pl.getWorld().equals(b.getWorld()) && pl.getLocation().distanceSquared(b.getLocation()) < 4096.0) {
                  pl.spawnParticle(Particle.END_ROD, b.getLocation().add(0.5, 1.2, 0.5), 12, 0.25, 0.35, 0.25, 0.02);
               }

               pl.sendMessage(Component.text("Para trocar de baú, mire em outro baú/barril e use /reino estoque.", NamedTextColor.DARK_GRAY));
            }
         } else if (!pl.getUniqueId().equals(r.dono)) {
            pl.sendMessage(Component.text("Só o soberano pode definir o Baú de Estoque da vila.", NamedTextColor.RED));
         } else if (this.p.reinos.reinoEm(mirado.getWorld().getName(), mirado.getX(), mirado.getZ()) != r) {
            pl.sendMessage(Component.text("O Baú de Estoque precisa estar dentro do território de " + r.nome + ".", NamedTextColor.RED));
         } else {
            r.bauEstoque = mirado.getX() + "," + mirado.getY() + "," + mirado.getZ();
            this.p.armazem.salvar();
            this.p.reinos.recolherParaEstoque(r);
            int entrou = this.despejarPendentes(r);
            this.conteudoBau(r);
            mirado.getWorld().playSound(mirado.getLocation(), Sound.BLOCK_CHEST_CLOSE, 1.0F, 1.1F);
            mirado.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, mirado.getLocation().add(0.5, 1.1, 0.5), 14, 0.4, 0.3, 0.4);
            pl.sendMessage(
               Component.text(
                  "✔ Baú de Estoque de "
                     + r.nome
                     + " definido em "
                     + r.bauEstoque
                     + "!"
                     + (
                        entrou > 0
                           ? " (" + entrou + " itens que já estavam pendentes foram colocados dentro dele!)"
                           : " Os trabalhadores vão guardar a parte da vila aqui dentro."
                     ),
                  NamedTextColor.GREEN
               )
            );
         }
      } else if (!pl.getUniqueId().equals(r.dono)) {
         pl.sendMessage(Component.text("Só o soberano pode desvincular o Baú de Estoque.", NamedTextColor.RED));
      } else {
         r.bauEstoque = null;
         this.cacheBau.remove(r.id);
         this.p.armazem.salvar();
         pl.sendMessage(
            Component.text("Baú de Estoque desvinculado. Mire em outro baú/barril e use /reino estoque para definir um novo.", NamedTextColor.YELLOW)
         );
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void quebrarBau(BlockBreakEvent e) {
      Block b = e.getBlock();
      if (b.getState() instanceof Container) {
         Dados.Reino r = this.p.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ());
         if (r != null && r.bauEstoque != null) {
            String coords = b.getX() + "," + b.getY() + "," + b.getZ();
            if (coords.equals(r.bauEstoque)) {
               Player pl = e.getPlayer();
               if (!pl.getUniqueId().equals(r.dono) && !pl.hasPermission("reinos.admin")) {
                  e.setCancelled(true);
                  pl.sendMessage(Component.text("Só o soberano pode quebrar o Baú de Estoque de " + r.nome + ".", NamedTextColor.RED));
               } else {
                  r.bauEstoque = null;
                  this.cacheBau.remove(r.id);
                  this.p.armazem.salvar();
                  pl.sendMessage(Component.text("Baú de Estoque removido. Mire em outro baú e use /reino estoque para definir um novo.", NamedTextColor.YELLOW));
               }
            }
         }
      }
   }
}
