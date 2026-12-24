import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import br.reinos.servico.Visuais;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.kyori.adventure.text.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Sonda da integração Renaissance, só para servidor descartável.
 * -Dsonda.fase=retrato grava os itens emitidos pelo JAR em uso; -Dsonda.fase=novo compara com esse retrato e testa o resto.
 */
public final class RenaissanceHomologacao extends JavaPlugin {
   private static final Path SAIDA = Path.of("sonda");
   private ReinosPlugin reinos;

   @Override
   public void onEnable() {
      Bukkit.getScheduler().runTaskLater(this, () -> this.passo(() -> {
         this.reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
         Files.createDirectories(SAIDA);
         if ("cliente".equals(System.getProperty("sonda.fase"))) {
            // comandos entram por arquivo, um por linha, como se viessem do console
            Bukkit.getScheduler().runTaskTimer(this, () -> this.passo(() -> {
               Path fila = SAIDA.resolve("comandos.txt");
               if (Files.exists(fila)) {
                  List<String> linhas = Files.readAllLines(fila);
                  Files.delete(fila);
                  linhas.stream().filter(x -> !x.isBlank()).forEach(x -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), x));
               }
            }), 5, 5);
            this.ok("pronto para o cliente gráfico");
         } else if ("retrato".equals(System.getProperty("sonda.fase"))) {
            this.retrato();
            this.fim();
         } else {
            new Novo().rodar();
         }
      }), 40);
   }

   /** Só na fase cliente: /sonda raca <raça> | armas | cidadaos */
   @Override
   public boolean onCommand(org.bukkit.command.CommandSender s, org.bukkit.command.Command c, String l, String[] a) {
      if (!"cliente".equals(System.getProperty("sonda.fase")) || a.length < 2) return true;
      var pl = Bukkit.getPlayerExact(a[0]);
      if (pl == null) return true;
      var j = this.reinos.armazem.jogador(pl.getUniqueId(), pl.getName());
      switch (a[1]) {
         case "raca" -> { j.raca = Raca.valueOf(a[2]); j.sexo = 'M'; j.armaRecebida = true; if (j.classe == null) j.classe = br.reinos.modelo.Classe.values()[0]; pl.closeInventory(); }
         case "armas" -> {
            pl.getInventory().clear();
            for (int n = 1; n <= 4; n++) pl.getInventory().addItem(this.reinos.armas.criar(Raca.valueOf(a[2]), n));
         }
         case "arcoantigo" -> this.passo(() -> pl.getInventory().addItem(ItemStack.deserializeBytes(Files.readAllBytes(SAIDA.resolve("arco-1")))));
         case "cidadaos" -> {
            for (var m : Bukkit.getWorlds()) for (var b : m.getEntitiesByClass(Mannequin.class)) {
               String t = b.getPersistentDataContainer().get(this.reinos.corpos.kSkin, PersistentDataType.STRING);
               if (t != null) this.getLogger().info("CIDADAO " + t + " " + m.getName() + " " + b.getLocation().toVector());
            }
         }
         case "chat" -> pl.performCommand(String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length)));
         default -> { }
      }
      return true;
   }

   private interface Passo { void rodar() throws Exception; }

   private void passo(Passo p) {
      try {
         p.rodar();
      } catch (Throwable t) {
         this.getLogger().severe("RENAISSANCE_FAIL " + t);
         t.printStackTrace();
         Bukkit.shutdown();
      }
   }

   private void ok(String texto) { this.getLogger().info("RENAISSANCE_PASS " + texto); }

   private void fim() { this.getLogger().info("RENAISSANCE_FIM"); Bukkit.shutdown(); }

   private static void exigir(boolean certo, String erro) { if (!certo) throw new AssertionError(erro); }

   /** Texto dos componentes com os atributos em ordem fixa: o plugin os guarda num mapa sem ordem definida. */
   private static String texto(ItemStack it) {
      ItemStack c = it.clone();
      var at = c.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
      String atributos = "";
      if (at != null) {
         atributos = at.modifiers().stream().map(m -> m.attribute().key() + " " + m.modifier() + " " + m.getGroup()).sorted().toList().toString();
         c.resetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
      }
      return c.getType() + c.getItemMeta().getAsComponentString() + atributos;
   }

   /** Componentes sem o modelo: o que precisa continuar igual quando só a aparência muda. */
   private static String semModelo(ItemStack it) {
      ItemStack c = it.clone();
      c.resetData(DataComponentTypes.ITEM_MODEL);
      return texto(c);
   }

   private void retrato() throws Exception {
      List<String> linhas = new ArrayList<>();
      for (Raca r : Raca.values()) for (int n = 1; n <= 4; n++) linhas.add(r + " " + n + "\t" + texto(this.reinos.armas.criar(r, n)) + "\t" + semModelo(this.reinos.armas.criar(r, n)));
      Files.write(SAIDA.resolve("itens.txt"), linhas);
      for (int n = 1; n <= 4; n++) {
         ItemStack arco = this.reinos.armas.criar(Raca.ELFO, n);
         arco.addUnsafeEnchantment(Enchantment.POWER, 3);
         arco.editMeta(Damageable.class, m -> { m.setDamage(17); m.displayName(Component.text("Arco da família")); });
         arco.editPersistentDataContainer(p -> p.set(new NamespacedKey("outro", "dado"), PersistentDataType.STRING, "preservar"));
         Files.write(SAIDA.resolve("arco-" + n), arco.serializeAsBytes());
      }
      this.ok("retrato de " + linhas.size() + " armas gravado");
   }

   private final class Novo {
      private final Visuais visuais = (Visuais) reinos.getCommand("visual").getExecutor();

      void rodar() throws Exception {
         this.armas();
         this.arcosAntigos();
         this.jogadoresSalvos();
         this.visuais();
         ok("pack Renaissance reconhecido: " + reinos.servidorPack.renaissance() + " (SHA-1 " + reinos.servidorPack.sha1() + ")");
         this.mundo();
      }

      private void armas() throws Exception {
         int iguais = 0;
         List<String> mudou = new ArrayList<>();
         for (String l : Files.readAllLines(SAIDA.resolve("itens.txt"))) {
            String[] c = l.split("\t");
            String[] id = c[0].split(" ");
            ItemStack novo = reinos.armas.criar(Raca.valueOf(id[0]), Integer.parseInt(id[1]));
            if (texto(novo).equals(c[1])) iguais++;
            else {
               Files.writeString(SAIDA.resolve("diferenca-" + c[0].replace(' ', '-') + ".txt"), c[1] + "\n" + texto(novo) + "\n");
               mudou.add(c[0] + (semModelo(novo).equals(c[2]) ? " só modelo" : " OUTROS COMPONENTES"));
            }
         }
         ok("armas idênticas às de produção: " + iguais + "; diferentes: " + mudou);
         exigir(mudou.stream().allMatch(m -> m.startsWith("ELFO ") && m.endsWith("só modelo") || m.startsWith("TRITAO ")), "arma mudou além do esperado: " + mudou);
      }

      private void arcosAntigos() throws Exception {
         for (int n = 1; n <= 4; n++) {
            ItemStack velho = ItemStack.deserializeBytes(Files.readAllBytes(SAIDA.resolve("arco-" + n)));
            exigir(!velho.isDataOverridden(DataComponentTypes.ITEM_MODEL), "o arco antigo já tinha modelo");
            String antes = texto(velho);
            ItemStack novo = reinos.armas.atualizar(velho);
            exigir(novo != velho && semModelo(novo).equals(antes), "o arco antigo perdeu dados");
            exigir(novo.getData(DataComponentTypes.ITEM_MODEL).asString().equals("reinos:armas/elfo_" + Math.min(n, 3)), "modelo errado");
            exigir(reinos.armas.atualizar(novo) == novo, "a atualização se repete");
         }
         ok("arcos élficos antigos ganham o modelo e mantêm encantamento, desgaste, nome e dados");
      }

      /** Itens reais da cópia do mundo, lidos do disco sem gravar nada. */
      private void jogadoresSalvos() throws Exception {
         var registros = ((CraftWorld) Bukkit.getWorlds().getFirst()).getHandle().registryAccess().createSerializationContext(NbtOps.INSTANCE);
         int jogadores = 0, itens = 0, raciais = 0, alterados = 0, visuaisPossiveis = 0;
         try (var arquivos = Files.list(Path.of("world/players/data"))) {
            for (Path f : arquivos.filter(p -> p.toString().endsWith(".dat")).toList()) {
               CompoundTag dados = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
               jogadores++;
               for (String lista : List.of("Inventory", "EnderItems")) {
                  ListTag l = dados.getListOrEmpty(lista);
                  for (int i = 0; i < l.size(); i++) {
                     var lido = net.minecraft.world.item.ItemStack.CODEC.parse(registros, l.getCompoundOrEmpty(i)).result();
                     exigir(lido.isPresent(), "item ilegível em " + lista);
                     ItemStack it = CraftItemStack.asBukkitCopy(lido.get());
                     itens++;
                     if (reinos.armas.ehArma(it)) {
                        raciais++;
                        ItemStack novo = reinos.armas.atualizar(it);
                        if (novo != it) {
                           alterados++;
                           exigir(novo.getEnchantments().entrySet().containsAll(it.getEnchantments().entrySet()) || reinos.armas.raca(it) == Raca.TRITAO, "arma salva perdeu encantamento");
                           exigir(novo.getType() == it.getType() && reinos.armas.nivel(novo) == reinos.armas.nivel(it), "arma salva mudou de tipo ou estágio");
                        }
                        exigir(!this.visuais.comum(novo), "arma racial aceitaria /visual");
                     } else if (it.getType().getMaxDurability() > 0 && this.visuais.comum(it)) {
                        String antes = texto(it);
                        for (var v : this.catalogo().values()) if (this.visuais.aplicar(it, v.id())) {
                           visuaisPossiveis++;
                           this.visuais.remover(it);
                           exigir(texto(it).equals(antes), "visual não reverteu em item salvo: " + it.getType());
                        }
                     }
                  }
               }
            }
         }
         ok("dados salvos: " + jogadores + " jogadores, " + itens + " itens lidos, " + raciais + " armas raciais, " + alterados
            + " atualizadas, " + visuaisPossiveis + " aplicações de visual desfeitas sem perda");
      }

      private Map<String, Visuais.Visual> catalogo() throws Exception {
         try (var in = new java.io.InputStreamReader(reinos.getResource("visuais.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            return Visuais.ler(com.google.gson.JsonParser.parseReader(in).getAsJsonObject());
         }
      }

      private void visuais() throws Exception {
         int testes = 0;
         for (var v : this.catalogo().values()) {
            int aceitos = 0;
            for (Material m : Material.values()) {
               if (m.isLegacy() || !m.isItem() || m.isAir() || !Visuais.serve(v.grupo(), m)) continue;
               ItemStack it = new ItemStack(m);
               it.addUnsafeEnchantment(Enchantment.UNBREAKING, 2);
               if (it.getItemMeta() instanceof Damageable && m.getMaxDurability() > 5) it.editMeta(Damageable.class, d -> d.setDamage(5));
               String antes = texto(it);
               var atributos = it.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
               exigir(this.visuais.aplicar(it, v.id()), v.id() + " recusou " + m);
               exigir(java.util.Objects.equals(atributos, it.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS)), "atributos mudaram em " + m);
               exigir(it.getEnchantmentLevel(Enchantment.UNBREAKING) == 2, "encantamento mudou em " + m);
               exigir(this.visuais.remover(it) && texto(it).equals(antes), "não reverteu em " + m + "\n" + antes + "\n" + texto(it));
               aceitos++;
               testes++;
            }
            exigir(aceitos > 0, v.id() + " não serve para nenhum item");
         }
         for (Material m : List.of(Material.STICK, Material.BLAZE_ROD, Material.PAPER, Material.ELYTRA, Material.CARVED_PUMPKIN))
            for (var v : this.catalogo().values()) exigir(!this.visuais.aplicar(new ItemStack(m), v.id()), v.id() + " aceitou " + m);
         ok("visuais: " + testes + " combinações aplicadas e desfeitas com atributos, desgaste e encantamentos iguais");
      }

      private void mundo() {
         for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) Bukkit.getWorlds().getFirst().getChunkAt((5000 >> 4) + a, (5000 >> 4) + b).addPluginChunkTicket(RenaissanceHomologacao.this);
         Bukkit.getScheduler().runTaskLater(RenaissanceHomologacao.this, () -> passo(this::emJogo), 40);
      }

      private void emJogo() {
         var w = Bukkit.getWorlds().getFirst();
         int x = 5000, z = 5000, y = 200;
         for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) w.getChunkAt((x >> 4) + a, (z >> 4) + b).addPluginChunkTicket(RenaissanceHomologacao.this);
         for (int a = 0; a < 32; a++) for (int b = 0; b < 32; b++) w.getBlockAt(x + a, y - 1, z + b).setType(Material.STONE);
         w.getNearbyEntitiesByType(org.bukkit.entity.Mob.class, new org.bukkit.Location(w, x + 16, y, z + 16), 40).forEach(org.bukkit.entity.Entity::remove);
         w.setTime(18000); // o rastejador tem base de zumbi e queima de dia
         int i = 0;
         for (String k : List.of("javali", "caracol_musgo", "ent_guardiao", "rastejador_cristal"))
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mundo invocar " + k + " " + (x + 6 + 6 * i++) + " " + y + " " + (z + 12));
         for (var r : reinos.armazem.reinos.values()) {
            var m = Bukkit.getWorld(r.mundo);
            if (m != null) for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) m.getChunkAt(((int) r.x >> 4) + a, ((int) r.z >> 4) + b).addPluginChunkTicket(RenaissanceHomologacao.this);
         }
         Bukkit.getScheduler().runTaskLater(RenaissanceHomologacao.this, () -> passo(() -> {
            Map<String, Integer> rigs = new TreeMap<>();
            for (var d : w.getEntitiesByClass(ItemDisplay.class)) {
               var k = d.getItemStack().getData(DataComponentTypes.ITEM_MODEL);
               if (k != null && k.value().startsWith("rig_") && d.getLocation().getX() >= x) rigs.merge(k.value().replaceAll("rig_(javali|caracol_musgo|ent_guardiao|rastejador_cristal)_.*", "$1"), 1, Integer::sum);
            }
            exigir(rigs.equals(Map.of("javali", 8, "caracol_musgo", 3, "ent_guardiao", 6, "rastejador_cristal", 11)), "ossos em jogo: " + rigs);
            ok("criaturas com todos os ossos: " + rigs);
         }), 60);
         Bukkit.getScheduler().runTaskLater(RenaissanceHomologacao.this, () -> passo(() -> {
            Map<String, Integer> skins = new TreeMap<>();
            int corpos = 0;
            for (var m : Bukkit.getWorlds()) for (var c : m.getEntitiesByClass(Mannequin.class)) {
               String s = c.getPersistentDataContainer().get(reinos.corpos.kSkin, PersistentDataType.STRING);
               if (s != null) { corpos++; skins.merge(s.startsWith("oficio/") ? s.substring(s.lastIndexOf('_') + 1) : "pele da raça", 1, Integer::sum); }
            }
            ok("corpos de cidadãos: " + corpos + " " + skins);
            fim();
         }), 500);
      }
   }
}
