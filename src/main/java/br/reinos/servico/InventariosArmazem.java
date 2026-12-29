package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.colonia.Hut;
import br.reinos.modelo.Dados;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Chest.Type;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

final class InventariosArmazem {
   record Deposito(Block entrada, Inventory inventario, String categoria, List<Block> partes) {}

   private final ReinosPlugin plugin;
   private final NamespacedKey vinculo;
   private final NamespacedKey categoria;

   InventariosArmazem(ReinosPlugin plugin) {
      this.plugin = plugin;
      this.vinculo = new NamespacedKey(plugin, "estoque_hut");
      this.categoria = new NamespacedKey(plugin, "estoque_categoria");
   }

   static String coordenadas(Block b) {
      return b.getX() + ":" + b.getY() + ":" + b.getZ();
   }

   static Block localizar(World w, String chave, String separador, boolean carregar) {
      String[] partes = chave.split(separador);
      if (partes.length != 3) {
         return null;
      }
      try {
         int x = Integer.parseInt(partes[0].trim());
         int y = Integer.parseInt(partes[1].trim());
         int z = Integer.parseInt(partes[2].trim());
         if (y < w.getMinHeight() || y >= w.getMaxHeight() || !carregar && !w.isChunkLoaded(x >> 4, z >> 4)) {
            return null;
         }
         return w.getBlockAt(x, y, z);
      } catch (NumberFormatException erro) {
         return null;
      }
   }

   static List<Block> partes(Block b) {
      if (b.getType() == Material.BARREL) {
         return List.of(b);
      }
      if (!(b.getBlockData() instanceof org.bukkit.block.data.type.Chest dados)) {
         return List.of();
      }
      if (dados.getType() == Type.SINGLE) {
         return List.of(b);
      }
      int sinal = dados.getType() == Type.LEFT ? 1 : -1;
      int x = b.getX() - sinal * dados.getFacing().getModZ();
      int z = b.getZ() + sinal * dados.getFacing().getModX();
      World mundo = b.getWorld();
      if (!mundo.isChunkLoaded(x >> 4, z >> 4)) {
         return List.of();
      }
      Block outra = mundo.getBlockAt(x, b.getY(), z);
      if (outra.getType() != b.getType() || !(outra.getBlockData() instanceof org.bukkit.block.data.type.Chest par)
         || par.getType() == Type.SINGLE || par.getType() == dados.getType() || par.getFacing() != dados.getFacing()) {
         return List.of();
      }
      return dados.getType() == Type.LEFT ? List.of(b, outra) : List.of(outra, b);
   }

   boolean permitido(Dados.Reino r, Block b) {
      return b.getWorld().getName().equals(r.mundo) && this.plugin.reinos.reinoEm(r.mundo, b.getX(), b.getZ()) == r
         && !this.plugin.noSpawnProtegido(b.getLocation())
         && !Evolucao.dentroDeCasaPrivada(r, b.getX(), b.getZ());
   }

   List<Block> validar(Dados.Reino r, Hut hut, Block b, String cat) {
      if (b == null || hut.tipo() != Hut.Tipo.ARMAZEM || !hut.reinoId().equals(r.id) || !hut.mundo().equals(r.mundo)
         || !cat.isEmpty() && EstoqueBau.materialDaCategoria(cat) == null) {
         throw new IllegalArgumentException("Selecione um baú do armazém e uma categoria válida");
      }
      List<Block> blocos = partes(b);
      if (blocos.isEmpty() || blocos.stream().anyMatch(parte -> !this.permitido(r, parte))) {
         throw new IllegalArgumentException("Todo o depósito precisa estar no território autorizado");
      }
      if (!blocos.stream().allMatch(parte -> naArea(hut, parte))
         && blocos.stream().filter(parte -> !naArea(hut, parte)).noneMatch(parte ->
            hut.area().adjacenteHorizontal(parte.getX(), parte.getY(), parte.getZ()))) {
         throw new IllegalArgumentException("O anexo precisa tocar horizontalmente a área do armazém");
      }
      return blocos;
   }

   void marcar(Hut hut, List<Block> blocos, String cat) {
      for (Block parte : blocos) {
         Container recipiente = (Container)parte.getState();
         recipiente.getPersistentDataContainer().set(this.vinculo, PersistentDataType.STRING, hut.id());
         recipiente.getPersistentDataContainer().set(this.categoria, PersistentDataType.STRING, cat);
         recipiente.update(false, false);
      }
   }

   void marcarLegado(Dados.Reino reino, List<Block> blocos) {
      for (Block parte : blocos) {
         Container recipiente = (Container)parte.getState();
         if (!recipiente.getPersistentDataContainer().has(this.vinculo, PersistentDataType.STRING)) {
            recipiente.getPersistentDataContainer().set(this.vinculo, PersistentDataType.STRING, this.chaveLegado(reino));
            recipiente.update(false, false);
         }
      }
   }

   /** Tira a marca da hut apagada. O baú principal volta à marca do reino, senão um baú duplo contaria só uma metade. */
   void liberar(Dados.Reino reino, Hut hut, Block principal) {
      this.liberar(reino, hut, principal, hut.inventarios());
   }

   void liberar(Dados.Reino reino, Hut hut, Block principal, List<String> partes) {
      World mundo = Bukkit.getWorld(hut.mundo());
      if (mundo == null) {
         return;
      }
      boolean eraPrincipal = false;
      for (String coordenada : partes) {
         Block b = localizar(mundo, coordenada, ":", true);
         if (b == null || !(b.getState() instanceof Container recipiente)
            || !hut.id().equals(recipiente.getPersistentDataContainer().get(this.vinculo, PersistentDataType.STRING))) {
            continue;
         }
         recipiente.getPersistentDataContainer().remove(this.vinculo);
         recipiente.getPersistentDataContainer().remove(this.categoria);
         recipiente.update(false, false);
         eraPrincipal |= b.equals(principal);
      }
      if (eraPrincipal) {
         this.marcarLegado(reino, partes(principal));
      }
   }

   private String chaveLegado(Dados.Reino reino) {
      return "legado:" + reino.id + ":" + reino.fundadoEm;
   }

   private List<Block> partesLegado(Dados.Reino r, Block b) {
      List<Block> partes = partes(b);
      if (partes.isEmpty()) {
         return List.of();
      }
      return partes.stream().allMatch(parte -> parte.getState() instanceof Container recipiente
         && this.chaveLegado(r).equals(recipiente.getPersistentDataContainer().get(this.vinculo, PersistentDataType.STRING)))
         ? partes : List.of(b);
   }

   private static boolean naArea(Hut hut, Block b) {
      return hut.area().contem(b.getX(), b.getY(), b.getZ());
   }

   private static boolean acessivel(Container recipiente) {
      return !(recipiente instanceof Chest bau) || !bau.isBlocked();
   }

   private boolean registrado(Hut hut, Block b, Container estado) {
      return hut.inventarios().contains(coordenadas(b))
         && hut.id().equals(estado.getPersistentDataContainer().get(this.vinculo, PersistentDataType.STRING));
   }

   boolean ehVinculado(Dados.Reino r, Block b, Container estado, Block legado) {
      return legado != null && this.partesLegado(r, legado).contains(b)
         || this.plugin.huts != null && this.plugin.huts.armazens(r).stream().anyMatch(h -> this.registrado(h, b, estado));
   }

   List<Deposito> listar(Dados.Reino r, Block legado) {
      Map<Block, Deposito> encontrados = new LinkedHashMap<>();
      if (this.plugin.huts != null) {
         for (Hut hut : this.plugin.huts.armazens(r)) {
            World w = Bukkit.getWorld(hut.mundo());
            if (w == null) {
               continue;
            }
            for (String coordenada : hut.inventarios()) {
               Block b = localizar(w, coordenada, ":", false);
               if (b == null || !(b.getState() instanceof Container estado)) {
                  continue;
               }
               String cat = estado.getPersistentDataContainer().getOrDefault(this.categoria, PersistentDataType.STRING, "");
               List<Block> blocos = partes(b);
               List<String> chaves = blocos.stream().map(InventariosArmazem::coordenadas).toList();
               boolean naAreaOuAnexo = blocos.stream().allMatch(parte -> naArea(hut, parte)) || hut.anexos().contains(chaves);
               if (!blocos.isEmpty() && naAreaOuAnexo && blocos.stream().allMatch(parte -> this.permitido(r, parte)
                  && parte.getState() instanceof Container outro && acessivel(outro) && this.registrado(hut, parte, outro)
                  && cat.equals(outro.getPersistentDataContainer().getOrDefault(this.categoria, PersistentDataType.STRING, "")))) {
                  encontrados.putIfAbsent(blocos.getFirst(), new Deposito(blocos.getFirst(), estado.getInventory(), cat, blocos));
               }
            }
         }
      }
      if (legado != null && legado.getState() instanceof Container estado) {
         List<Block> blocos = this.partesLegado(r, legado);
         if (!blocos.isEmpty() && encontrados.values().stream().noneMatch(d -> d.partes.contains(legado))
            && blocos.stream().allMatch(b -> this.permitido(r, b) && b.getState() instanceof Container parte && acessivel(parte))) {
            Inventory inventario = blocos.size() == 1 && estado instanceof Chest bau ? bau.getBlockInventory() : estado.getInventory();
            encontrados.putIfAbsent(blocos.getFirst(), new Deposito(blocos.getFirst(), inventario, "", blocos));
         }
      }
      return List.copyOf(encontrados.values());
   }

   static int capacidade(Inventory inventario, ItemStack item) {
      int maximo = Math.min(inventario.getMaxStackSize(), item.getMaxStackSize());
      int livre = 0;
      for (ItemStack atual : inventario.getStorageContents()) {
         if (atual == null || atual.isEmpty()) {
            livre += maximo;
         } else if (atual.isSimilar(item)) {
            livre += Math.max(0, maximo - atual.getAmount());
         }
      }
      return livre;
   }
}
