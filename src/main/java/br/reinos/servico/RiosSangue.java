package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.modelo.Dados;
import br.reinos.regras.PosicaoBloco;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Levelled;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.joml.Matrix4f;

public final class RiosSangue implements Listener {
   private final ReinosPlugin p;
   private final File arquivo;
   private final Map<PosicaoBloco, RiosSangue.Celula> celulas = new LinkedHashMap<>();
   private final Map<PosicaoBloco, ItemDisplay> visuais = new HashMap<>();
   private boolean sujo;
   private int passos;

   public RiosSangue(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "sangue-rios.yml");
      YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

      for (String chave : y.getKeys(false)) {
         try {
            ConfigurationSection s = y.getConfigurationSection(chave);
            if (s != null) {
               this.celulas
                  .put(
                     PosicaoBloco.ler(chave),
                     new RiosSangue.Celula(
                        UUID.fromString(s.getString("dono")), s.getString("reino"), s.getBoolean("fonte"), Math.max(0, Math.min(100, s.getInt("volume")))
                     )
                  );
            }
         } catch (RuntimeException var6) {
            p.getLogger().warning("Célula de sangue inválida preservada no backup: " + chave);
         }
      }
   }

   private static PosicaoBloco pos(Block b) {
      return new PosicaoBloco(b.getWorld().getUID(), b.getX(), b.getY(), b.getZ());
   }

   private Block bloco(PosicaoBloco b) {
      World w = Bukkit.getWorld(b.mundo());
      return w != null && w.isChunkLoaded(b.x() >> 4, b.z() >> 4) ? w.getBlockAt(b.x(), b.y(), b.z()) : null;
   }

   private boolean acesso(Player pl, Block b) {
      return !this.p.noSpawnProtegido(b.getLocation())
         && this.p.reinos.temAcesso(pl.getUniqueId(), this.p.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ()));
   }

   private String reino(Block b) {
      Dados.Reino r = this.p.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ());
      return r == null ? null : r.id;
   }

   private boolean limite(RiosSangue.Celula c) {
      int max = Math.max(1, this.p.getConfig().getInt("sangue.rio-maximo-por-dono", 256));
      return this.celulas.size() < Math.max(1, this.p.getConfig().getInt("sangue.rio-maximo-global", 2048))
         && this.celulas.values().stream().filter(v -> v.dono.equals(c.dono)).count() < max;
   }

   private void remover(PosicaoBloco pos) {
      this.celulas.remove(pos);
      ItemDisplay visual = this.visuais.remove(pos);
      if (visual != null) {
         visual.remove();
      }

      this.sujo = true;
   }

   private void volume(PosicaoBloco pos, int novo) {
      RiosSangue.Celula c = this.celulas.get(pos);
      if (c != null) {
         if (novo <= 0) {
            Block b = this.bloco(pos);
            if (b != null && b.getType() == Material.WATER) {
               b.setType(Material.AIR);
            }

            this.remover(pos);
         } else {
            this.celulas.put(pos, new RiosSangue.Celula(c.dono, c.reino, c.fonte, novo));
            this.sujo = true;
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void usar(PlayerInteractEvent e) {
      if ((e.getAction() == Action.RIGHT_CLICK_BLOCK || e.getAction() == Action.RIGHT_CLICK_AIR) && e.getHand() != null) {
         Player pl = e.getPlayer();
         ItemStack item = e.getItem();
         if (item != null) {
            String id = this.p.itensSistemas.id(item);
            Block b = e.getClickedBlock();
            if ("balde_sangue".equals(id)) {
               if (e.getHand() == EquipmentSlot.HAND && pl.isSneaking() && pl.getInventory().getItemInOffHand().getType() == Material.GLASS_BOTTLE) {
                  e.setCancelled(true);
                  int v = this.p.itensSistemas.sangue(item);
                  if (v < 25) {
                     pl.sendMessage("Faltam 25 de sangue para encher um frasco.");
                  } else {
                     ItemStack frascos = pl.getInventory().getItemInOffHand();
                     frascos.subtract(1);
                     pl.getInventory().setItemInOffHand(frascos);
                     ItensSistemas.entregar(pl, this.p.itensSistemas.criar("frasco_sangue", 25));
                     pl.getInventory().setItemInMainHand(v == 25 ? new ItemStack(Material.BUCKET) : this.p.itensSistemas.criar(id, v - 25));
                  }
               } else if (b != null) {
                  if (pl.isSneaking() || this.p.sangue == null || !this.p.sangue.vampiro(pl) || !(this.p.sangue.nivel(pl) < 100.0)) {
                     e.setCancelled(true);
                     if (this.p.itensSistemas.sangue(item) != 100) {
                        pl.sendMessage("É preciso um balde cheio (100) para criar uma fonte. Agache com um frasco na outra mão para separar sangue.");
                     } else {
                        Block destino = b.getRelative(e.getBlockFace());
                        if (destino.getType().isAir() && this.acesso(pl, destino) && !this.p.salao.dentro(pl)) {
                           RiosSangue.Celula celula = new RiosSangue.Celula(pl.getUniqueId(), this.reino(destino), true, 100);
                           if (!this.limite(celula)) {
                              pl.sendMessage("Limite de sangue colocado atingido. Recolha fontes antigas.");
                           } else {
                              BlockState antes = destino.getState();
                              destino.setType(Material.WATER, true);
                              BlockPlaceEvent evento = new BlockPlaceEvent(destino, antes, b, item, pl, true, e.getHand());
                              Bukkit.getPluginManager().callEvent(evento);
                              if (!evento.isCancelled() && evento.canBuild()) {
                                 this.celulas.put(pos(destino), celula);
                                 this.sujo = true;
                                 pl.getInventory().setItem(e.getHand(), new ItemStack(Material.BUCKET));
                                 this.salvar();
                              } else {
                                 antes.update(true, false);
                              }
                           }
                        }
                     }
                  }
               }
            } else {
               if (item.getType() == Material.BUCKET || item.getType() == Material.GLASS_BOTTLE) {
                  Block alvo = b;
                  if (b == null || !this.celulas.containsKey(pos(b))) {
                     RayTraceResult raio = pl.rayTraceBlocks(5.0, FluidCollisionMode.ALWAYS);
                     if (raio != null && raio.getHitBlock() != null) {
                        alvo = raio.getHitBlock();
                     }
                  }

                  if (alvo != null && this.celulas.containsKey(pos(alvo))) {
                     e.setCancelled(true);
                     this.coletar(pl, alvo, e.getHand(), item);
                  }
               }
            }
         }
      }
   }

   private void coletar(Player pl, Block b, EquipmentSlot mao, ItemStack vazio) {
      PosicaoBloco chave = pos(b);
      RiosSangue.Celula c = this.celulas.get(chave);
      if (c != null && this.acesso(pl, b)) {
         if (!c.fonte) {
            pl.sendMessage("Recolha o sangue na fonte, não na correnteza.");
         } else {
            boolean balde = vazio.getType() == Material.BUCKET;
            int qtd = balde ? c.volume : Math.min(25, c.volume);
            if (qtd > 0) {
               ItemStack cheio = this.p.itensSistemas.criar(balde ? "balde_sangue" : "frasco_sangue", qtd);
               if (vazio.getAmount() > 1) {
                  vazio.subtract(1);
                  pl.getInventory().setItem(mao, vazio);
                  ItensSistemas.entregar(pl, cheio);
               } else {
                  pl.getInventory().setItem(mao, cheio);
               }

               this.volume(chave, c.volume - qtd);
               this.salvar();
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void balde(PlayerBucketFillEvent e) {
      Block b = e.getBlockClicked();
      if (!this.celulas.containsKey(pos(b))) {
         b = e.getBlock();
      }

      if (this.celulas.containsKey(pos(b))) {
         e.setCancelled(true);
         ItemStack item = e.getPlayer().getInventory().getItem(e.getHand());
         if (item.getType() == Material.BUCKET) {
            this.coletar(e.getPlayer(), b, e.getHand(), item);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void fluir(BlockFromToEvent e) {
      RiosSangue.Celula c = this.celulas.get(pos(e.getBlock()));
      if (c != null) {
         Block destino = e.getToBlock();
         PosicaoBloco chave = pos(destino);
         if (!this.celulas.containsKey(chave)) {
            if (destino.getType() != Material.WATER
               && destino.getType().isAir()
               && destino.getWorld().isChunkLoaded(destino.getX() >> 4, destino.getZ() >> 4)
               && !this.p.noSpawnProtegido(destino.getLocation())
               && Objects.equals(c.reino, this.reino(destino))
               && this.limite(c)) {
               this.celulas.put(chave, new RiosSangue.Celula(c.dono, c.reino, false, 0));
               this.sujo = true;
               Bukkit.getScheduler().runTask(this.p, () -> {
                  Block atual = this.bloco(chave);
                  if (atual != null && atual.getType() != Material.WATER) {
                     this.remover(chave);
                  }
               });
            } else {
               e.setCancelled(true);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void fonteNova(BlockFormEvent e) {
      if (e.getNewState().getType() == Material.WATER) {
         if (this.celulas.containsKey(pos(e.getBlock()))
            || Arrays.stream(new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST})
               .anyMatch(f -> this.celulas.containsKey(pos(e.getBlock().getRelative(f))))) {
            e.setCancelled(true);
         }
      }
   }

   public void tique() {
      this.passos++;

      for (Entry<PosicaoBloco, RiosSangue.Celula> entrada : new ArrayList<>(this.celulas.entrySet())) {
         PosicaoBloco pos = entrada.getKey();
         Block b = this.bloco(pos);
         ItemDisplay v = this.visuais.get(pos);
         if (b == null) {
            if (v != null) {
               v.remove();
               this.visuais.remove(pos);
            }
         } else if (b.getType() != Material.WATER) {
            this.remover(pos);
         } else {
            boolean perto = b.getWorld().getNearbyPlayers(b.getLocation(), 48.0).stream().anyMatch(OfflinePlayer::isOnline);
            if (!perto) {
               if (v != null) {
                  v.remove();
                  this.visuais.remove(pos);
               }
            } else {
               if (v == null || !v.isValid()) {
                  ItemStack item = new ItemStack(Material.PAPER);
                  item.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "fluidos/sangue"));
                  v = b.getWorld().spawn(b.getLocation(), ItemDisplay.class, d -> {
                     d.setItemStack(item);
                     d.setItemDisplayTransform(ItemDisplayTransform.NONE);
                     d.setPersistent(false);
                     d.setInvulnerable(true);
                     d.setViewRange(0.75F);
                  });
                  this.visuais.put(pos, v);
               }

               int nivel = b.getBlockData() instanceof Levelled l ? l.getLevel() : 0;
               float altura = b.getRelative(BlockFace.UP).getType() != Material.WATER && nivel < 8 ? (8 - nivel) / 9.0F : 1.0F;
               v.setTransformationMatrix(new Matrix4f().translate(0.5F, altura / 2.0F, 0.5F).scale(1.002F, altura + 0.002F, 1.002F));
            }
         }
      }

      if (this.sujo && this.passos % 40 == 0) {
         this.salvar();
      }
   }

   public void salvar() {
      if (this.sujo) {
         YamlConfiguration y = new YamlConfiguration();
         this.celulas.forEach((pos, c) -> {
            String k = pos.chave() + ".";
            y.set(k + "dono", c.dono.toString());
            y.set(k + "reino", c.reino);
            y.set(k + "fonte", c.fonte);
            y.set(k + "volume", c.volume);
         });

         try {
            ArquivoAtomico.salvar(y, this.arquivo);
            this.sujo = false;
         } catch (IOException var3) {
            this.p.getLogger().severe("Falha ao salvar rios de sangue: " + var3.getMessage());
         }
      }
   }

   public void desligar() {
      this.salvar();
      this.visuais.values().forEach(Entity::remove);
      this.visuais.clear();
   }

   private record Celula(UUID dono, String reino, boolean fonte, int volume) {
   }
}
