package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.menu.Menus;
import br.reinos.modelo.Dados;
import br.reinos.regras.Intriga;
import br.reinos.regras.Mundo;
import br.reinos.regras.Regras;
import br.reinos.regras.TrocaDiaria;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Raider;
import org.bukkit.entity.TraderLlama;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.server.BroadcastMessageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class Eventos implements Listener {
   private final ReinosPlugin p;
   private final File arquivo;
   private final YamlConfiguration y;
   private final Random rnd = new Random();
   private final NamespacedKey kCaravana;
   private final NamespacedKey kBandido;
   private final NamespacedKey kPedido;
   private final Map<UUID, Eventos.Caravana> caravanas = new HashMap<>();
   private final Map<String, Eventos.OfertaCidadao> ofertasCidadaos = new HashMap<>();
   private int passo;
   private static final List<Eventos.RecompensaEscambo> ESCAMBOS = List.of(
      new Eventos.RecompensaEscambo(Material.WHEAT, "trigo", 6, 14, 1),
      new Eventos.RecompensaEscambo(Material.BREAD, "pão", 3, 7, 1),
      new Eventos.RecompensaEscambo(Material.CARROT, "cenouras", 6, 14, 1),
      new Eventos.RecompensaEscambo(Material.POTATO, "batatas", 6, 14, 1),
      new Eventos.RecompensaEscambo(Material.COOKED_BEEF, "bifes assados", 2, 5, 1),
      new Eventos.RecompensaEscambo(Material.COOKED_MUTTON, "carneiro assado", 3, 6, 1),
      new Eventos.RecompensaEscambo(Material.COOKED_PORKCHOP, "porco assado", 2, 5, 1),
      new Eventos.RecompensaEscambo(Material.WHITE_WOOL, "lã branca", 4, 10, 1),
      new Eventos.RecompensaEscambo(Material.LEATHER, "couro", 2, 6, 1),
      new Eventos.RecompensaEscambo(Material.EGG, "ovos", 4, 10, 1),
      new Eventos.RecompensaEscambo(Material.OAK_LOG, "toras de carvalho", 6, 14, 1),
      new Eventos.RecompensaEscambo(Material.COBBLESTONE, "pedregulhos", 12, 24, 1),
      new Eventos.RecompensaEscambo(Material.APPLE, "maçãs", 3, 8, 1),
      new Eventos.RecompensaEscambo(Material.HONEY_BOTTLE, "frascos de mel", 1, 3, 2),
      new Eventos.RecompensaEscambo(Material.PUMPKIN_PIE, "tortas de abóbora", 2, 4, 2),
      new Eventos.RecompensaEscambo(Material.IRON_INGOT, "barras de ferro", 2, 4, 2),
      new Eventos.RecompensaEscambo(Material.ARROW, "flechas", 8, 20, 2),
      new Eventos.RecompensaEscambo(Material.EXPERIENCE_BOTTLE, "frascos de XP", 2, 4, 3)
   );
   private final List<String[]> cronicaPendente = Collections.synchronizedList(new ArrayList<>());
   private static final PlainTextComponentSerializer PLANO = PlainTextComponentSerializer.plainText();
   private static final List<Eventos.Tipo> TIPOS = List.of(
      new Eventos.Tipo(Material.BREAD, "pão", 4, 10, 1),
      new Eventos.Tipo(Material.TORCH, "tochas", 12, 24, 1),
      new Eventos.Tipo(Material.COAL, "carvão", 6, 16, 1),
      new Eventos.Tipo(Material.WHITE_WOOL, "lã branca", 4, 10, 1),
      new Eventos.Tipo(Material.COOKED_BEEF, "carne assada", 3, 8, 1),
      new Eventos.Tipo(Material.ARROW, "flechas", 12, 32, 1),
      new Eventos.Tipo(Material.LEATHER, "couro", 3, 8, 1),
      new Eventos.Tipo(Material.APPLE, "maçãs", 3, 8, 1),
      new Eventos.Tipo(Material.IRON_INGOT, "barras de ferro", 3, 8, 2),
      new Eventos.Tipo(Material.GLASS, "vidro", 8, 16, 2),
      new Eventos.Tipo(Material.LANTERN, "lanternas", 1, 3, 2),
      new Eventos.Tipo(Material.BOOK, "livros", 2, 4, 2),
      new Eventos.Tipo(Material.CANDLE, "velas", 2, 6, 2),
      new Eventos.Tipo(Material.BRICK, "tijolos", 12, 24, 3),
      new Eventos.Tipo(Material.GOLD_INGOT, "barras de ouro", 2, 5, 3),
      new Eventos.Tipo(Material.SHIELD, "um escudo", 1, 1, 3),
      new Eventos.Tipo(Material.CAKE, "um bolo", 1, 1, 2),
      new Eventos.Tipo(Material.PUMPKIN_PIE, "tortas de abóbora", 2, 4, 2)
   );

   private Eventos.RecompensaEscambo escolherEscambo(Random rng, Material pedidoMat, int nivel) {
      List<Eventos.RecompensaEscambo> cand = ESCAMBOS.stream().filter(e -> e.nivel() <= Math.max(1, nivel) && e.mat() != pedidoMat).toList();
      return cand.isEmpty() ? ESCAMBOS.get(0) : cand.get(rng.nextInt(cand.size()));
   }

   public static String nomeEspecifico(String cat) {
      String var1 = cat == null ? "" : cat;

      return switch (var1) {
         case "madeira" -> "Tora de Carvalho";
         case "pedra" -> "Pedregulho";
         case "comida" -> "Pão";
         case "couro" -> "Couro";
         case "ferro" -> "Lingote de Ferro";
         case "ouro" -> "Lingote de Ouro";
         case "diamante" -> "Diamante";
         default -> cat;
      };
   }

   public Eventos(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "eventos.yml");
      this.y = YamlConfiguration.loadConfiguration(this.arquivo);
      this.kCaravana = new NamespacedKey(p, "caravana");
      this.kBandido = new NamespacedKey(p, "bandido");
      this.kPedido = new NamespacedKey(p, "pedido");
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tiquePedidos, 200L, 600L);
      Bukkit.getScheduler().runTaskTimer(this.p, this::gravarCronicas, 40L, 40L);
      Bukkit.getScheduler().runTaskTimer(this.p, this::salvar, 1200L, 1200L);
   }

   public void desligar() {
      for (Eventos.Caravana c : new ArrayList<>(this.caravanas.values())) {
         c.remover();
      }

      this.caravanas.clear();
      this.gravarCronicas();
      this.salvar();
   }

   public void salvar() {
      try {
         ArquivoAtomico.salvar(this.y, this.arquivo);
      } catch (IOException var2) {
         this.p.getLogger().log(Level.SEVERE, "Falha ao salvar eventos.yml", (Throwable)var2);
      }
   }

   private long dia() {
      return Math.floorDiv(this.p.armazem.agora(), 86400000L);
   }

   private boolean ligado(String chave) {
      return this.p.getConfig().getBoolean("eventos." + chave, true);
   }

   private String pj(UUID u) {
      return "jogadores." + u + ".";
   }

   public int contador(UUID u, String nome) {
      return this.y.getInt(this.pj(u) + nome, 0);
   }

   public void somar(UUID u, String nome) {
      int antes = this.contador(u, nome);
      this.y.set(this.pj(u) + nome, antes + 1);
      Player pl = Bukkit.getPlayer(u);
      Dados.Jogador j = this.p.armazem.jogadores.get(u);
      if (pl != null && j != null) {
         List<String> depois = this.titulos(j);
         this.y.set(this.pj(u) + nome, antes);
         List<String> antesT = this.titulos(j);
         this.y.set(this.pj(u) + nome, antes + 1);

         for (String t : depois) {
            if (!antesT.contains(t)) {
               pl.sendMessage(Component.text("✦ Novo título: " + t + "! Use /titulo para exibir.", NamedTextColor.LIGHT_PURPLE));
               pl.playSound(pl.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7F, 1.2F);
            }
         }
      }
   }

   private static String g(Dados.Jogador j, String m, String f) {
      return j.sexo == 'F' ? f : m;
   }

   public List<String> titulos(Dados.Jogador j) {
      List<String> t = new ArrayList<>();
      Dados.Reino r = this.p.armazem.reinoDe(j.id);
      if (r != null && j.id.equals(r.dono)) {
         t.add(g(j, "Fundador", "Fundadora"));
         if (r.nivel >= 4) {
            t.add(g(j, "Senhor da Fortaleza", "Senhora da Fortaleza"));
         }

         if (r.nivel >= 5) {
            t.add(g(j, "Grande Monarca", "Grande Monarca"));
         }
      }

      if (r != null) {
         boolean aliado = false;
         boolean guerra = false;

         for (Dados.Reino o : this.p.armazem.reinos.values()) {
            if (o != r) {
               Mundo.Relacao rel = this.p.diplomacia.relacao(r, o);
               if (rel == Mundo.Relacao.ALIANCA) {
                  aliado = true;
               }

               if (rel == Mundo.Relacao.GUERRA) {
                  guerra = true;
               }
            }
         }

         if (aliado) {
            t.add(g(j, "Diplomata", "Diplomata"));
         }

         if (guerra) {
            t.add(g(j, "Senhor da Guerra", "Senhora da Guerra"));
         }
      }

      Dados.Casamento c = this.p.armazem.casamentoDe(j.id);
      if (c != null && c.herdeiros.stream().anyMatch(h -> !h.bastardo())) {
         t.add(g(j, "Pai da Dinastia", "Mãe da Dinastia"));
      }

      if (this.contador(j.id, "pedidos") >= 10) {
         t.add(g(j, "Benfeitor do Povo", "Benfeitora do Povo"));
      }

      if (this.contador(j.id, "escoltas") >= 3) {
         t.add(g(j, "Guardião das Estradas", "Guardiã das Estradas"));
      }

      if (this.contador(j.id, "negocios") >= 5) {
         t.add(g(j, "Mercador", "Mercadora"));
      }

      if (this.contador(j.id, "saques") >= 1) {
         t.add(g(j, "Salteador", "Salteadora"));
      }

      if (this.contador(j.id, "bandidos") >= 10) {
         t.add(g(j, "Caçador de Salteadores", "Caçadora de Salteadores"));
      }

      return t;
   }

   public String tituloEscolhido(Dados.Jogador j) {
      String t = this.y.getString(this.pj(j.id) + "titulo");
      return t != null && this.titulos(j).contains(t) ? t : null;
   }

   public void comandoTitulo(Player pl, String[] a) {
      Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
      List<String> lib = this.titulos(j);
      if (a.length == 0) {
         pl.sendMessage(Component.text("— Seus títulos —", NamedTextColor.GOLD));
         if (lib.isEmpty()) {
            pl.sendMessage(
               Component.text("Nenhum ainda. Atenda pedidos dos cidadãos, escolte caravanas, funde e faça crescer seu reino...", NamedTextColor.GRAY)
            );
         }

         String atual = this.tituloEscolhido(j);

         for (String t : lib) {
            pl.sendMessage(Component.text((t.equals(atual) ? " ▶ " : " · ") + t, t.equals(atual) ? NamedTextColor.YELLOW : NamedTextColor.WHITE));
         }

         pl.sendMessage(
            Component.text(
               "Progresso: pedidos "
                  + this.contador(j.id, "pedidos")
                  + "/10 · escoltas "
                  + this.contador(j.id, "escoltas")
                  + "/3 · negócios "
                  + this.contador(j.id, "negocios")
                  + "/5 · salteadores "
                  + this.contador(j.id, "bandidos")
                  + "/10",
               NamedTextColor.DARK_GRAY
            )
         );
         pl.sendMessage(Component.text("/titulo <nome> para exibir · /titulo nenhum para tirar", NamedTextColor.GRAY));
      } else {
         String pedido = String.join(" ", a);
         if (pedido.equalsIgnoreCase("nenhum")) {
            this.y.set(this.pj(j.id) + "titulo", null);
            pl.sendMessage(Component.text("Título removido.", NamedTextColor.GRAY));
         } else {
            for (String t : lib) {
               if (t.equalsIgnoreCase(pedido) || t.toLowerCase(Locale.ROOT).startsWith(pedido.toLowerCase(Locale.ROOT))) {
                  this.y.set(this.pj(j.id) + "titulo", t);
                  pl.sendMessage(Component.text("Agora você é «" + t + "».", NamedTextColor.GOLD));
                  return;
               }
            }

            pl.sendMessage(Component.text("Você ainda não tem esse título. Veja /titulo.", NamedTextColor.RED));
         }
      }
   }

   public List<String> titulosTab(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      List<String> l = new ArrayList<>(j == null ? List.of() : this.titulos(j));
      l.add("nenhum");
      return l;
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void anuncio(BroadcastMessageEvent e) {
      String txt = PLANO.serialize(e.message()).trim();
      if (txt.length() >= 6) {
         this.cronicaPendente.add(new String[]{String.valueOf(System.currentTimeMillis()), txt.replaceFirst("^[»⚔⛨☠✦⚑\\s]+", "")});
      }
   }

   private void gravarCronicas() {
      List<String[]> l;
      synchronized (this.cronicaPendente) {
         l = new ArrayList<>(this.cronicaPendente);
         this.cronicaPendente.clear();
      }

      for (String[] x : l) {
         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (r.nome != null && x[1].contains(r.nome)) {
               this.registrar(r, Long.parseLong(x[0]), x[1]);
            }
         }
      }
   }

   public void registrar(Dados.Reino r, long quando, String texto) {
      String k = "cronicas." + r.id;
      List<String> l = new ArrayList<>(this.y.getStringList(k));
      if (l.isEmpty() || !l.get(l.size() - 1).endsWith("|" + texto)) {
         l.add(quando + "|" + texto);

         while (l.size() > 120) {
            l.remove(0);
         }

         this.y.set(k, l);
      }
   }

   public List<String> cronica(Dados.Reino r) {
      List<String> l = new ArrayList<>();
      SimpleDateFormat f = new SimpleDateFormat("dd/MM");
      l.add(f.format(new Date(r.fundadoEm)) + " — Fundação de " + r.nome + (r.npc ? " (reino de " + r.racaNpc.masculino + "s)" : "") + ".");

      for (String s : this.y.getStringList("cronicas." + r.id)) {
         int i = s.indexOf(124);
         if (i >= 0) {
            l.add(f.format(new Date(Long.parseLong(s.substring(0, i)))) + " — " + s.substring(i + 1));
         }
      }

      return l;
   }

   public ItemStack livroCronica(Dados.Reino r) {
      ItemStack livro = new ItemStack(Material.WRITTEN_BOOK);
      BookMeta m = (BookMeta)livro.getItemMeta();
      String titulo = "Crônica de " + r.nome;
      m.setTitle(titulo.length() > 32 ? titulo.substring(0, 32) : titulo);
      m.setAuthor("Escribas de " + r.nome);
      List<Component> paginas = new ArrayList<>();
      StringBuilder pag = new StringBuilder("§l" + r.nome + "§r\n" + Regras.nomeNivel(r.nivel) + "\n\n");

      for (String linha : this.cronica(r)) {
         if (pag.length() + linha.length() > 230) {
            paginas.add(Component.text(pag.toString()));
            pag = new StringBuilder();
         }

         pag.append(linha).append("\n\n");
      }

      if (pag.length() > 0) {
         paginas.add(Component.text(pag.toString()));
      }

      m.addPages(paginas.subList(Math.max(0, paginas.size() - 90), paginas.size()).toArray(new Component[0]));
      livro.setItemMeta(m);
      return livro;
   }

   public void comandoCronica(Player pl, String[] a) {
      Dados.Reino r = null;
      if (a.length > 1) {
         String nome = String.join(" ", Arrays.copyOfRange(a, 1, a.length));

         for (Dados.Reino o : this.p.armazem.reinos.values()) {
            if (o.nome.equalsIgnoreCase(nome)) {
               r = o;
            }
         }
      } else {
         r = this.p.armazem.reinoDe(pl.getUniqueId());
      }

      if (r == null) {
         pl.sendMessage(Component.text("Use /reino cronica <reino> (ou entre num reino).", NamedTextColor.RED));
      } else {
         this.gravarCronicas();
         Map<Integer, ItemStack> sobra = pl.getInventory().addItem(new ItemStack[]{this.livroCronica(r)});
         sobra.values().forEach(i -> pl.getWorld().dropItem(pl.getLocation(), i));
         pl.sendMessage(Component.text("Os escribas entregam a Crônica de " + r.nome + ".", NamedTextColor.GOLD));
      }
   }

   private String pr(Dados.Reino r) {
      return "pedidos." + r.id;
   }

   public int pedidosPorDia() {
      return Math.max(0, this.p.getConfig().getInt("eventos.pedidos-por-dia", 3));
   }

   private void tiquePedidos() {
      if (this.ligado("pedidos")) {
         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (!r.npc) {
               Location c = this.p.vida.centro(r);
               if (c != null && c.getWorld().isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4)) {
                  List<Entity> cid = this.p.vida.entidades(r, "cidadao");
                  if (!cid.isEmpty()) {
                     long hoje = TrocaDiaria.dia(c.getWorld().getFullTime());
                     if (this.y.getLong(this.pr(r) + ".dia", -1L) != hoje) {
                        this.gerarPedidos(r, cid, hoje);
                     }

                     this.marcar(r, cid);
                  }
               }
            }
         }
      }
   }

   public void gerarPedidos(Dados.Reino r, List<Entity> cid, long hoje) {
      for (Entity e : cid) {
         this.limparNome(e);
      }

      this.y.set(this.pr(r), null);
      this.y.set(this.pr(r) + ".dia", hoje);
      List<Eventos.Tipo> possiveis = TIPOS.stream().filter(t -> t.nivel() <= r.nivel).toList();
      List<Entity> sorteio = new ArrayList<>(cid);
      Collections.shuffle(sorteio, this.rnd);
      int n = Math.min(this.pedidosPorDia(), sorteio.size());

      for (int i = 0; i < n; i++) {
         Eventos.Tipo t = possiveis.get(this.rnd.nextInt(possiveis.size()));
         int q = t.min() + this.rnd.nextInt(t.max() - t.min() + 1);
         Eventos.RecompensaEscambo esc = this.escolherEscambo(this.rnd, t.m(), r.nivel);
         int eq = esc.min() + this.rnd.nextInt(esc.max() - esc.min() + 1);
         String k = this.pr(r) + ".lista." + i;
         this.y.set(k + ".cidadao", sorteio.get(i).getUniqueId().toString());
         this.y.set(k + ".material", t.m().name());
         this.y.set(k + ".nome", t.nome());
         this.y.set(k + ".qtd", q);
         this.y.set(k + ".trocaMat", esc.mat().name());
         this.y.set(k + ".trocaNome", esc.nome());
         this.y.set(k + ".trocaQtd", eq);
         this.y.set(k + ".feito", false);
      }

      this.marcar(r, cid);
      this.salvar();

      for (UUID u : r.membros) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null && n > 0) {
            pl.sendMessage(
               Component.text(
                  "❗ " + n + " cidadãos de " + r.nome + " têm pedidos hoje. Procure o ❗ sobre a cabeça deles (ou /reino pedidos).", NamedTextColor.GOLD
               )
            );
         }
      }
   }

   private ConfigurationSection lista(Dados.Reino r) {
      return this.y.getConfigurationSection(this.pr(r) + ".lista");
   }

   private void marcar(Dados.Reino r, List<Entity> cid) {
      ConfigurationSection l = this.lista(r);
      if (l != null) {
         Set<String> comPedido = new HashSet<>();

         for (String k : l.getKeys(false)) {
            comPedido.add(l.getString(k + ".cidadao"));
         }

         for (String k : l.getKeys(false)) {
            ConfigurationSection s = l.getConfigurationSection(k);
            if (s != null) {
               Entity e = Bukkit.getEntity(UUID.fromString(s.getString("cidadao")));
               if (s.getBoolean("feito")) {
                  if (e != null) {
                     this.limparNome(e);
                  }
               } else {
                  if (e == null || !e.isValid()) {
                     Entity novo = cid.stream().filter(x -> !comPedido.contains(x.getUniqueId().toString())).findFirst().orElse(null);
                     if (novo == null) {
                        continue;
                     }

                     s.set("cidadao", novo.getUniqueId().toString());
                     comPedido.add(novo.getUniqueId().toString());
                     e = novo;
                  }

                  if (!e.getPersistentDataContainer().has(this.kPedido)) {
                     String nome = e.customName() == null ? "Cidadão" : PLANO.serialize(e.customName());
                     e.getPersistentDataContainer().set(this.kPedido, PersistentDataType.STRING, nome);
                     e.customName(Component.text("❗ ", NamedTextColor.GOLD).append(Component.text(nome, NamedTextColor.YELLOW)));
                  }
               }
            }
         }
      }
   }

   private void limparNome(Entity e) {
      String antigo = e.getPersistentDataContainer().get(this.kPedido, PersistentDataType.STRING);
      if (antigo != null) {
         e.getPersistentDataContainer().remove(this.kPedido);
         e.customName(Component.text(antigo, NamedTextColor.YELLOW));
      }
   }

   private String identidadeCidadao(Dados.Reino r, Entity cidadao) {
      int indice = cidadao.getPersistentDataContainer().getOrDefault(this.p.vida.kIndice, PersistentDataType.INTEGER, 0);
      return TrocaDiaria.cidadao(cidadao.getWorld().getUID(), r.id, indice);
   }

   private String registroTroca(Player pl, Dados.Reino r, Entity cidadao) {
      return TrocaDiaria.registro(pl.getUniqueId(), this.identidadeCidadao(r, cidadao));
   }

   private boolean podeTrocarHoje(Player pl, Dados.Reino r, Entity cidadao) {
      return TrocaDiaria.disponivel(this.y.getLong(this.registroTroca(pl, r, cidadao), -1L), TrocaDiaria.dia(cidadao.getWorld().getFullTime()));
   }

   public boolean clicouCidadao(Player pl, Entity en, Dados.Reino r) {
      if (!this.podeTrocarHoje(pl, r, en)) {
         pl.sendMessage(Component.text("Você já negociou com este cidadão hoje. A troca renova ao amanhecer no Minecraft.", NamedTextColor.GRAY));
         return true;
      } else {
         String nomeCid = PLANO.serialize(Objects.requireNonNullElse(en.customName(), Component.text("Cidadão"))).replace("❗ ", "");
         ConfigurationSection l = this.lista(r);
         if (l != null) {
            for (String k : l.getKeys(false)) {
               ConfigurationSection s = l.getConfigurationSection(k);
               if (s != null && !s.getBoolean("feito") && en.getUniqueId().toString().equals(s.getString("cidadao"))) {
                  Material m = Material.matchMaterial(s.getString("material", "BREAD"));
                  if (m == null) {
                     m = Material.BREAD;
                  }

                  int q = Math.max(1, s.getInt("qtd", 1));
                  Material tm = Material.matchMaterial(s.getString("trocaMat", ""));
                  String tn = s.getString("trocaNome");
                  int tq = s.getInt("trocaQtd", 0);
                  if (tm == null || tn == null || tq <= 0) {
                     Eventos.RecompensaEscambo esc = this.escolherEscambo(new Random(k.hashCode() + r.id.hashCode()), m, r.nivel);
                     tm = esc.mat();
                     tn = esc.nome();
                     tq = esc.min();
                     s.set("trocaMat", tm.name());
                     s.set("trocaNome", tn);
                     s.set("trocaQtd", tq);
                  }

                  if (!r.membros.contains(pl.getUniqueId())) {
                     pl.sendMessage(
                        Component.text(
                           nomeCid + " precisa de " + q + "x " + s.getString("nome") + ", mas só negocia este pedido com membros de " + r.nome + ".",
                           NamedTextColor.GRAY
                        )
                     );
                     return true;
                  }

                  this.abrirTrocaCidadao(pl, r, en, k, m, s.getString("nome", m.name()), q, tm, tn, tq, nomeCid);
                  return true;
               }
            }
         }

         if (!r.membros.contains(pl.getUniqueId()) && this.p.diplomacia.relacao(this.p.armazem.reinoDe(pl.getUniqueId()), r) == Mundo.Relacao.GUERRA) {
            pl.sendMessage(Component.text(nomeCid + " se recusa a negociar em tempo de guerra.", NamedTextColor.RED));
            return true;
         } else {
            long hoje = TrocaDiaria.dia(en.getWorld().getFullTime());
            String identidade = this.identidadeCidadao(r, en);
            Eventos.OfertaCidadao of = this.ofertasCidadaos.get(identidade);
            if (of == null || of.dia() != hoje) {
               List<Eventos.Tipo> possiveis = TIPOS.stream().filter(tx -> tx.nivel() <= Math.max(1, r.nivel)).toList();
               Random rCid = new Random(identidade.hashCode() * 31L + hoje);
               Eventos.Tipo t = possiveis.get(rCid.nextInt(possiveis.size()));
               int qx = t.min() + rCid.nextInt(t.max() - t.min() + 1);
               Eventos.RecompensaEscambo esc = this.escolherEscambo(rCid, t.m(), r.nivel);
               int eq = esc.min() + rCid.nextInt(esc.max() - esc.min() + 1);
               of = new Eventos.OfertaCidadao(hoje, t.m(), t.nome(), qx, esc.mat(), esc.nome(), eq);
               this.ofertasCidadaos.put(identidade, of);
            }

            this.abrirTrocaCidadao(pl, r, en, null, of.material(), of.nomeItem(), of.qtd(), of.trocaMat(), of.trocaNome(), of.trocaQtd(), nomeCid);
            return true;
         }
      }
   }

   private static int contarMaterial(Player pl, Material m) {
      int tem = 0;

      for (ItemStack it : pl.getInventory().getStorageContents()) {
         if (it != null && it.getType() == m) {
            tem += it.getAmount();
         }
      }

      return tem;
   }

   private static void removerMaterial(Player pl, Material m, int qtd) {
      int falta = qtd;

      for (ItemStack it : pl.getInventory().getStorageContents()) {
         if (it != null && falta > 0 && it.getType() == m) {
            int tirar = Math.min(falta, it.getAmount());
            it.setAmount(it.getAmount() - tirar);
            falta -= tirar;
         }
      }
   }

   private void abrirTrocaCidadao(
      Player pl,
      Dados.Reino r,
      Entity en,
      String chavePedido,
      Material m,
      String nomeItem,
      int qtd,
      Material trocaMat,
      String trocaNome,
      int trocaQtd,
      String nomeCid
   ) {
      Eventos.TelaTrocaCidadao h = new Eventos.TelaTrocaCidadao(r, en, chavePedido, m, nomeItem, qtd, trocaMat, trocaNome, trocaQtd, nomeCid);
      h.inv = Bukkit.createInventory(h, 27, Component.text("Escambo · " + nomeCid));
      ItemStack vidro = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
      ItemMeta vm = vidro.getItemMeta();
      vm.displayName(Component.text(" "));
      vidro.setItemMeta(vm);

      for (int i = 0; i < 27; i++) {
         h.inv.setItem(i, vidro);
      }

      int tem = contarMaterial(pl, m);
      boolean pode = tem >= qtd;
      ItemStack pedido = new ItemStack(m, Math.min(64, Math.max(1, qtd)));
      ItemMeta pm = pedido.getItemMeta();
      pm.displayName(Component.text("Você entrega: " + qtd + "x " + nomeItem, NamedTextColor.GOLD));
      pm.lore(
         List.of(
            Component.text("Item específico pedido por " + nomeCid, NamedTextColor.GRAY),
            Component.text("Você tem no inventário: " + tem + "/" + qtd, pode ? NamedTextColor.GREEN : NamedTextColor.RED)
         )
      );
      pedido.setItemMeta(pm);
      h.inv.setItem(11, pedido);
      String falaHumor = r.lealdade < 35
         ? "\"A cota de " + r.cotaVila + "% está pesada... mas posso trocar itens.\""
         : "\"Troco " + trocaQtd + "x " + trocaNome + " da minha produção por " + qtd + "x " + nomeItem + "!\"";
      ItemStack seta = new ItemStack(Material.PAPER);
      ItemMeta sm = seta.getItemMeta();
      sm.displayName(Component.text(nomeCid + " de " + r.nome, NamedTextColor.YELLOW));
      sm.lore(
         List.of(
            Component.text(falaHumor, NamedTextColor.WHITE),
            Component.text("Felicidade: " + r.lealdade + "% (" + Intriga.humor(r.lealdade) + ") · Cota da vila: " + r.cotaVila + "%", NamedTextColor.AQUA),
            Component.text("Cidadãos fazem escambo (sem coroas).", NamedTextColor.GRAY),
            Component.text("Coroas vêm dos impostos ou do Mercador da Vila.", NamedTextColor.DARK_GRAY)
         )
      );
      seta.setItemMeta(sm);
      h.inv.setItem(13, seta);
      ItemStack recompensa = new ItemStack(trocaMat, Math.min(64, Math.max(1, trocaQtd)));
      ItemMeta rm = recompensa.getItemMeta();
      rm.displayName(Component.text("Você recebe: " + trocaQtd + "x " + trocaNome, NamedTextColor.GREEN));
      rm.lore(
         chavePedido != null
            ? List.of(
               Component.text("+" + trocaQtd + "x " + trocaNome + " da produção do cidadão", NamedTextColor.GREEN),
               Component.text("+4 felicidade/lealdade para " + r.nome, NamedTextColor.AQUA),
               Component.text("Sem coroas (escambo direto)", NamedTextColor.DARK_GRAY)
            )
            : List.of(
               Component.text("+" + trocaQtd + "x " + trocaNome + " da produção do cidadão", NamedTextColor.GREEN),
               Component.text("+1 felicidade/lealdade para " + r.nome, NamedTextColor.AQUA),
               Component.text("Sem coroas (escambo direto)", NamedTextColor.DARK_GRAY)
            )
      );
      recompensa.setItemMeta(rm);
      h.inv.setItem(15, recompensa);
      ItemStack aceitar = new ItemStack(pode ? Material.LIME_CONCRETE : Material.YELLOW_CONCRETE);
      ItemMeta am = aceitar.getItemMeta();
      am.displayName(Component.text(pode ? "✔ Aceitar escambo" : "✖ Faltam itens (" + tem + "/" + qtd + ")", pode ? NamedTextColor.GREEN : NamedTextColor.RED));
      am.lore(
         List.of(
            Component.text(
               pode
                  ? "Clique para trocar " + qtd + "x " + nomeItem + " por " + trocaQtd + "x " + trocaNome
                  : "Traga " + qtd + "x " + nomeItem + " no inventário",
               NamedTextColor.GRAY
            )
         )
      );
      aceitar.setItemMeta(am);
      h.inv.setItem(21, aceitar);
      ItemStack recusar = new ItemStack(Material.RED_CONCRETE);
      ItemMeta xm = recusar.getItemMeta();
      xm.displayName(Component.text("✖ Recusar / Fechar", NamedTextColor.RED));
      xm.lore(List.of(Component.text("Não faz a troca agora", NamedTextColor.GRAY)));
      recusar.setItemMeta(xm);
      h.inv.setItem(23, recusar);
      pl.openInventory(h.inv);
   }

   @EventHandler
   public void cliqueTrocaCidadao(InventoryClickEvent e) {
      if (e.getInventory().getHolder() instanceof Eventos.TelaTrocaCidadao h) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl && e.getClickedInventory() == e.getInventory()) {
            if (e.getRawSlot() == 23) {
               pl.closeInventory();
            } else if (e.getRawSlot() == 21) {
               if (h.cidadao != null
                  && h.cidadao.isValid()
                  && pl.getWorld().equals(h.cidadao.getWorld())
                  && !(pl.getLocation().distanceSquared(h.cidadao.getLocation()) > 64.0)) {
                  long hoje = TrocaDiaria.dia(h.cidadao.getWorld().getFullTime());
                  if (!TrocaDiaria.ofertaAtual(h.diaAoAbrir, hoje) || !this.podeTrocarHoje(pl, h.reino, h.cidadao)) {
                     pl.sendMessage(Component.text("Essa oferta expirou ou você já negociou hoje. Reabra a conversa com o cidadão.", NamedTextColor.GRAY));
                     pl.closeInventory();
                  } else if (this.p.diplomacia.relacao(this.p.armazem.reinoDe(pl.getUniqueId()), h.reino) == Mundo.Relacao.GUERRA
                     || h.pedidoChave != null && !h.reino.membros.contains(pl.getUniqueId())) {
                     pl.closeInventory();
                  } else if (contarMaterial(pl, h.material) < h.qtd) {
                     pl.sendMessage(Component.text("Você precisa de " + h.qtd + "x " + h.nomeItem + " no inventário.", NamedTextColor.RED));
                     pl.playSound(pl.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0F, 1.0F);
                  } else {
                     if (h.pedidoChave != null) {
                        ConfigurationSection l = this.lista(h.reino);
                        ConfigurationSection s = l == null ? null : l.getConfigurationSection(h.pedidoChave);
                        if (s == null
                           || s.getBoolean("feito")
                           || !h.cidadao.getUniqueId().toString().equals(s.getString("cidadao"))
                           || !h.material.name().equals(s.getString("material"))
                           || h.qtd != s.getInt("qtd")) {
                           pl.sendMessage(Component.text("Esse pedido já foi atendido.", NamedTextColor.GRAY));
                           pl.closeInventory();
                           return;
                        }

                        removerMaterial(pl, h.material, h.qtd);
                        pl.getInventory()
                           .addItem(new ItemStack[]{new ItemStack(h.trocaMat, h.trocaQtd)})
                           .values()
                           .forEach(sobra -> pl.getWorld().dropItem(pl.getLocation(), sobra));
                        s.set("feito", true);
                        if (h.cidadao != null && h.cidadao.isValid()) {
                           this.limparNome(h.cidadao);
                        }

                        h.reino.lealdade = Intriga.clamp(h.reino.lealdade + 4);
                        this.p.armazem.salvar();
                        pl.sendMessage(
                           Component.text(
                              "✔ Escambo feito com "
                                 + h.nomeCidadao
                                 + "! Recebeu "
                                 + h.trocaQtd
                                 + "x "
                                 + h.trocaNome
                                 + " e felicidade de "
                                 + h.reino.nome
                                 + " subiu para "
                                 + h.reino.lealdade
                                 + "%.",
                              NamedTextColor.GREEN
                           )
                        );
                        this.somar(pl.getUniqueId(), "pedidos");
                     } else {
                        Eventos.OfertaCidadao of = h.cidadao == null ? null : this.ofertasCidadaos.get(this.identidadeCidadao(h.reino, h.cidadao));
                        if (of == null
                           || of.dia() != hoje
                           || of.material() != h.material
                           || of.qtd() != h.qtd
                           || of.trocaMat() != h.trocaMat
                           || of.trocaQtd() != h.trocaQtd) {
                           pl.sendMessage(Component.text("Essa troca já foi concluída hoje.", NamedTextColor.GRAY));
                           pl.closeInventory();
                           return;
                        }

                        removerMaterial(pl, h.material, h.qtd);
                        pl.getInventory()
                           .addItem(new ItemStack[]{new ItemStack(h.trocaMat, h.trocaQtd)})
                           .values()
                           .forEach(sobra -> pl.getWorld().dropItem(pl.getLocation(), sobra));
                        h.reino.lealdade = Intriga.clamp(h.reino.lealdade + 1);
                        this.p.armazem.salvar();
                        pl.sendMessage(
                           Component.text(
                              "✔ Você trocou "
                                 + h.qtd
                                 + "x "
                                 + h.nomeItem
                                 + " com "
                                 + h.nomeCidadao
                                 + " por "
                                 + h.trocaQtd
                                 + "x "
                                 + h.trocaNome
                                 + " (+1 felicidade).",
                              NamedTextColor.GREEN
                           )
                        );
                        this.somar(pl.getUniqueId(), "negocios");
                     }

                     this.y.set(this.registroTroca(pl, h.reino, h.cidadao), hoje);
                     this.salvar();
                     pl.playSound(pl.getLocation(), Sound.ENTITY_VILLAGER_YES, 1.0F, 1.0F);
                     if (h.cidadao != null && h.cidadao.isValid()) {
                        h.cidadao.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, h.cidadao.getLocation().add(0.0, 1.8, 0.0), 12, 0.4, 0.4, 0.4);
                     }

                     pl.closeInventory();
                  }
               } else {
                  pl.closeInventory();
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastarTroca(InventoryDragEvent e) {
      if (e.getInventory().getHolder() instanceof Eventos.TelaTrocaCidadao) {
         e.setCancelled(true);
      }
   }

   public void comandoPedidos(Player pl) {
      Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
      if (r == null) {
         pl.sendMessage(Component.text("Você não está em um reino.", NamedTextColor.RED));
      } else {
         ConfigurationSection l = this.lista(r);
         pl.sendMessage(Component.text("— Pedidos de hoje em " + r.nome + " (renovam ao amanhecer no jogo) —", NamedTextColor.GOLD));
         if (l != null && !l.getKeys(false).isEmpty()) {
            for (String k : l.getKeys(false)) {
               ConfigurationSection s = l.getConfigurationSection(k);
               Entity e = Bukkit.getEntity(UUID.fromString(s.getString("cidadao")));
               String quem = e == null
                  ? "um cidadão"
                  : PLANO.serialize(Objects.requireNonNullElse(e.customName(), Component.text("cidadão"))).replace("❗ ", "");
               pl.sendMessage(
                  Component.text(
                     (s.getBoolean("feito") ? " ✔ " : " ❗ ") + quem + ": " + s.getInt("qtd") + " " + s.getString("nome"),
                     s.getBoolean("feito") ? NamedTextColor.DARK_GREEN : NamedTextColor.YELLOW
                  )
               );
            }
         } else {
            pl.sendMessage(Component.text("Nenhum ainda. Os pedidos aparecem quando alguém do reino está perto do centro.", NamedTextColor.GRAY));
         }
      }
   }

   private void tiqueCaravanas() {
      long agora = System.currentTimeMillis();

      for (Eventos.Caravana c : new ArrayList<>(this.caravanas.values())) {
         this.andar(c, agora);
      }

      if (this.ligado("caravanas") && ++this.passo % 15 == 0) {
         long hoje = this.dia();

         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (!r.npc
               && r.mundo != null
               && this.y.getLong("caravanas." + r.id, -1L) != hoje
               && !this.caravanas.values().stream().anyMatch(cx -> cx.destino == r)
               && this.alguemPerto(r, 72.0)
               && !(this.rnd.nextDouble() > this.p.getConfig().getDouble("eventos.chance-caravana", 0.025))) {
               this.enviarCaravana(r, null);
            }
         }
      }
   }

   private boolean alguemPerto(Dados.Reino r, double raio) {
      Location c = this.p.vida.centro(r);
      if (c == null) {
         return false;
      } else {
         for (UUID u : r.membros) {
            Player pl = Bukkit.getPlayer(u);
            if (pl != null && pl.getWorld().equals(c.getWorld()) && pl.getLocation().distanceSquared(c) < raio * raio) {
               return true;
            }
         }

         return false;
      }
   }

   public String enviarCaravana(Dados.Reino destino, Dados.Reino origemForcada) {
      return this.enviarCaravana(destino, origemForcada, 0);
   }

   public String enviarCaravana(Dados.Reino destino, Dados.Reino origemForcada, int distancia) {
      return "Caravanas foram removidas deste servidor.";
   }

   private String enviarCaravanaLegado(Dados.Reino destino, Dados.Reino origemForcada, int distancia) {
      Location centro = this.p.vida.centro(destino);
      if (centro == null) {
         return "Reino sem centro carregado.";
      } else {
         Dados.Reino origem = origemForcada;
         if (origemForcada == null) {
            List<Dados.Reino> npcs = new ArrayList<>(this.p.diplomacia.npcs());
            npcs.removeIf(n -> this.p.diplomacia.relacao(n, destino) == Mundo.Relacao.GUERRA);
            if (npcs.isEmpty()) {
               return "Nenhum reino NPC em paz para mandar caravana.";
            }

            origem = npcs.get(this.rnd.nextInt(npcs.size()));
         }

         double ang = Math.atan2(origem.z - destino.z, origem.x - destino.x);
         Location inicio = null;

         for (int tent = 0; tent < 16 && inicio == null; tent++) {
            double a = ang + (tent == 0 ? 0.0 : (this.rnd.nextDouble() - 0.5) * Math.PI);
            double d = distancia > 0 ? distancia : 48 + this.rnd.nextInt(14);
            inicio = this.seco(centro.getWorld(), (int)(centro.getX() + Math.cos(a) * d), (int)(centro.getZ() + Math.sin(a) * d));
         }

         if (inicio == null) {
            return "Não achei chão seco perto do reino.";
         } else {
            this.y.set("caravanas." + destino.id, this.dia());
            boolean emboscada = this.rnd.nextDouble() < this.p.getConfig().getDouble("eventos.chance-emboscada", 0.45);
            Eventos.Caravana c = new Eventos.Caravana(origem, destino, emboscada);
            Dados.Reino o = origem;
            c.mercador = inicio.getWorld().spawn(inicio, WanderingTrader.class, t -> {
               t.customName(Component.text("Mercador de " + o.nome, NamedTextColor.AQUA));
               t.setCustomNameVisible(true);
               t.setPersistent(false);
               t.setDespawnDelay(36000);
               t.setRemoveWhenFarAway(false);
               t.getPersistentDataContainer().set(this.kCaravana, PersistentDataType.STRING, o.id + "|" + destino.id);
            });

            for (int i = 0; i < 2; i++) {
               TraderLlama l = inicio.getWorld()
                  .spawn(inicio.clone().add(this.rnd.nextDouble() * 2.0 - 1.0, 0.0, this.rnd.nextDouble() * 2.0 - 1.0), TraderLlama.class, ll -> {
                     ll.setPersistent(false);
                     ll.setRemoveWhenFarAway(false);
                     ll.setTamed(true);
                     ll.getPersistentDataContainer().set(this.kCaravana, PersistentDataType.STRING, o.id + "|" + destino.id);
                  });
               l.setLeashHolder(c.mercador);
               c.lhamas.add(l);
            }

            this.p.corpos.vestir(c.mercador, origem, "mercador", this.rnd.nextInt(8));
            c.distInicial = inicio.distance(centro);
            List<String> cats = new ArrayList<>(List.of("madeira", "pedra", "comida", "couro", "ferro", "ouro"));
            Collections.shuffle(cats, this.rnd);
            c.ofertas.addAll(cats.subList(0, 4));
            this.caravanas.put(c.mercador.getUniqueId(), c);

            for (UUID u : destino.membros) {
               Player pl = Bukkit.getPlayer(u);
               if (pl != null) {
                  pl.sendMessage(
                     Component.text(
                        "⚑ Uma caravana de "
                           + origem.nome
                           + " se aproxima de "
                           + destino.nome
                           + " pelo "
                           + rumo(ang)
                           + ". Proteja-a no caminho e negocie quando chegar.",
                        NamedTextColor.AQUA
                     )
                  );
                  pl.playSound(pl.getLocation(), Sound.EVENT_RAID_HORN, 0.25F, 1.6F);
               }
            }

            return null;
         }
      }
   }

   private static String rumo(double ang) {
      String[] r = new String[]{"leste", "sudeste", "sul", "sudoeste", "oeste", "noroeste", "norte", "nordeste"};
      int i = (int)Math.round(ang / (Math.PI / 4));
      return r[Math.floorMod(i, 8)];
   }

   private Location seco(World w, int x, int z) {
      if (!w.isChunkLoaded(x >> 4, z >> 4)) {
         return null;
      } else {
         int yy = w.getHighestBlockYAt(x, z);
         Material m = w.getBlockAt(x, yy, z).getType();
         return m != Material.WATER && m != Material.LAVA && !m.name().endsWith("LEAVES") && m.isSolid() ? new Location(w, x + 0.5, yy + 1, z + 0.5) : null;
      }
   }

   private void andar(Eventos.Caravana c, long agora) {
      if (c.mercador != null && c.mercador.isValid()) {
         Location centro = this.p.vida.centro(c.destino);
         if (centro == null) {
            c.remover();
         } else {
            Location aqui = c.mercador.getLocation();
            double d = aqui.getWorld().equals(centro.getWorld()) ? aqui.distance(centro) : 9999.0;
            if (!c.chegou) {
               if (d < 7.0 || agora - c.inicio > 480000L) {
                  this.chegada(c);
                  return;
               }

               if (d < c.melhor - 1.0) {
                  c.melhor = d;
                  c.ultimoProgresso = agora;
               }

               if (agora - c.ultimoProgresso > 8000L) {
                  Location alvo = aqui.clone().add(centro.clone().subtract(aqui).toVector().normalize().multiply(5));
                  Location chao = this.seco(aqui.getWorld(), alvo.getBlockX(), alvo.getBlockZ());
                  if (chao != null) {
                     c.mercador.teleport(chao);
                     c.lhamas.forEach(l -> l.teleport(chao));
                  }

                  c.ultimoProgresso = agora;
                  c.melhor = Math.min(c.melhor, d);
               }

               boolean atacado = c.bandidosSoltos && c.bandidos.stream().map(Bukkit::getEntity).anyMatch(b -> b != null && b.isValid());
               if (!atacado) {
                  c.mercador.getPathfinder().moveTo(centro, 0.55);
               } else {
                  c.mercador.getPathfinder().moveTo(centro, 0.7);
               }

               if (c.emboscada && !c.bandidosSoltos && d < c.distInicial * 0.7) {
                  this.soltarBandidos(c);
               }
            } else {
               if (d > 8.0) {
                  c.mercador.getPathfinder().moveTo(centro, 0.5);
               }

               if (agora - c.chegouEm > 300000L) {
                  for (UUID u : c.destino.membros) {
                     Player pl = Bukkit.getPlayer(u);
                     if (pl != null) {
                        pl.sendMessage(Component.text("⚑ A caravana de " + c.origem.nome + " partiu.", NamedTextColor.GRAY));
                     }
                  }

                  c.remover();
               }
            }
         }
      } else if (c.mercador == null || !c.mercador.isDead()) {
         c.remover();
      }
   }

   private void soltarBandidos(Eventos.Caravana c) {
      c.bandidosSoltos = true;
      Location m = c.mercador.getLocation();
      int n = 2 + Math.min(3, c.destino.nivel);

      for (int i = 0; i < n; i++) {
         double a = this.rnd.nextDouble() * Math.PI * 2.0;
         Location l = this.seco(m.getWorld(), (int)(m.getX() + Math.cos(a) * 12.0), (int)(m.getZ() + Math.sin(a) * 12.0));
         if (l != null) {
            Class<? extends Mob> tipo = Vindicator.class;
            Mob b = l.getWorld().spawn(l, tipo, mob -> {
               mob.customName(Component.text("Salteador", NamedTextColor.RED));
               mob.setCustomNameVisible(true);
               mob.setPersistent(false);
               mob.setRemoveWhenFarAway(false);
               mob.getPersistentDataContainer().set(this.kBandido, PersistentDataType.STRING, c.mercador.getUniqueId().toString());
               if (mob instanceof Raider r) {
                  r.setPatrolLeader(false);
               }
            });
            b.setTarget(c.mercador);
            c.bandidos.add(b.getUniqueId());
         }
      }

      for (Player pl : m.getWorld().getPlayers()) {
         if (pl.getLocation().distanceSquared(m) < 9216.0) {
            pl.sendMessage(Component.text("⚔ Salteadores atacam a caravana de " + c.origem.nome + "! Defenda o mercador.", NamedTextColor.RED));
            pl.playSound(pl.getLocation(), Sound.EVENT_RAID_HORN, 0.6F, 1.0F);
         }
      }
   }

   private void chegada(Eventos.Caravana c) {
      c.chegou = true;
      c.chegouEm = System.currentTimeMillis();
      long vivos = c.bandidos.stream().map(Bukkit::getEntity).filter(b -> b != null && b.isValid()).count();
      boolean defendida = c.bandidosSoltos && vivos == 0L && c.bandidosMortos > 0;
      String cat = c.ofertas.get(0);
      int qtd = (int)Math.max(8L, Math.round(60.0 / Mundo.PRECO_BASE.getOrDefault(cat, 1.0)));
      if (defendida) {
         qtd *= 2;
      }

      c.destino.estoque.merge(cat, qtd, Integer::sum);
      this.p.diplomacia.mudarRep(c.origem, c.destino, defendida ? 10 : 4);
      String msg = "⚑ A caravana de "
         + c.origem.nome
         + " chegou a "
         + c.destino.nome
         + (defendida ? " sã e salva graças aos defensores" : "")
         + ": presente de "
         + qtd
         + " de "
         + cat
         + ".";
      Bukkit.broadcast(Component.text(msg, NamedTextColor.AQUA));

      for (UUID u : c.defensores) {
         Dados.Jogador j = this.p.armazem.jogadores.get(u);
         if (j != null) {
            j.coroas += 20.0;
            this.somar(u, "escoltas");
            Player pl = Bukkit.getPlayer(u);
            if (pl != null) {
               pl.sendMessage(Component.text("Escolta cumprida: +20 coroas.", NamedTextColor.GREEN));
            }
         }
      }

      for (UUID ux : c.destino.membros) {
         Player pl = Bukkit.getPlayer(ux);
         if (pl != null) {
            pl.sendMessage(Component.text("O mercador fica 5 minutos no centro do reino. Clique nele para negociar.", NamedTextColor.GRAY));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void clique(PlayerInteractEntityEvent e) {
      Entity alvo = e.getRightClicked();
      Entity dono = this.p.corpos.donoDe(alvo);
      if (dono != null) {
         alvo = dono;
      }

      Eventos.Caravana c = this.caravanas.get(alvo.getUniqueId());
      if (c == null) {
         if (alvo.getPersistentDataContainer().has(this.kCaravana)) {
            e.setCancelled(true);
         }
      } else {
         e.setCancelled(true);
         if (e.getHand() == EquipmentSlot.HAND) {
            this.abrirNegocio(e.getPlayer(), c);
         }
      }
   }

   private static Material icone(String cat) {
      return switch (cat) {
         case "madeira" -> Material.OAK_LOG;
         case "pedra" -> Material.COBBLESTONE;
         case "comida" -> Material.BREAD;
         case "couro" -> Material.LEATHER;
         case "ferro" -> Material.IRON_INGOT;
         case "ouro" -> Material.GOLD_INGOT;
         default -> Material.EMERALD;
      };
   }

   private void abrirNegocio(Player pl, Eventos.Caravana c) {
      Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
      if (meu != c.destino) {
         pl.sendMessage(Component.text("O mercador só negocia com quem é de " + c.destino.nome + ".", NamedTextColor.GRAY));
      } else if (!c.chegou) {
         pl.sendMessage(Component.text("\"Primeiro me leve em segurança até o centro do reino!\"", NamedTextColor.AQUA));
      } else {
         Eventos.Balcao b = new Eventos.Balcao(c);
         b.inv = Bukkit.createInventory(b, 27, Menus.titulo(7, "Caravana de " + c.origem.nome));
         int slot = 10;

         for (int i = 0; i < c.ofertas.size(); i++) {
            String cat = c.ofertas.get(i);
            double base = Mundo.PRECO_BASE.getOrDefault(cat, 1.0);
            int lote = (int)Math.max(8L, Math.round(48.0 / base));
            boolean vende = i % 2 == 0;
            int preco = (int)Math.max(1L, Math.round(base * lote * (vende ? 0.75 : 1.3)));
            boolean usado = c.vendidas.contains(i);
            ItemStack it = new ItemStack(usado ? Material.GRAY_DYE : icone(cat));
            ItemMeta m = it.getItemMeta();
            String nomeEsp = nomeEspecifico(cat);
            m.displayName(
               Component.text(
                  (vende ? "Comprar " : "Vender ") + lote + "x " + nomeEsp,
                  usado ? NamedTextColor.DARK_GRAY : (vende ? NamedTextColor.GREEN : NamedTextColor.GOLD)
               )
            );
            m.lore(
               List.of(
                  Component.text(
                     vende ? "Paga " + preco + " coroas do tesouro (25% abaixo do normal)" : "Recebe " + preco + " coroas no tesouro (30% acima do normal)",
                     NamedTextColor.GRAY
                  ),
                  Component.text(
                     vende
                        ? "O estoque do reino recebe " + lote + "x " + nomeEsp
                        : "Sai do estoque do reino (tem " + c.destino.estoque.getOrDefault(cat, 0) + ")",
                     NamedTextColor.GRAY
                  ),
                  Component.text(
                     usado ? "Já negociado nesta visita" : "▶ Clique (uma vez por caravana)", usado ? NamedTextColor.DARK_GRAY : NamedTextColor.WHITE
                  )
               )
            );
            it.setItemMeta(m);
            b.inv.setItem(slot, it);
            b.acoes.put(slot, new Object[]{i, cat, lote, preco, vende});
            slot += 2;
         }

         ItemStack info = new ItemStack(Material.MAP);
         ItemMeta mi = info.getItemMeta();
         mi.displayName(Component.text("Tesouro de " + c.destino.nome + ": " + Diplomacia.fmt(c.destino.tesouro) + " coroas", NamedTextColor.YELLOW));
         info.setItemMeta(mi);
         b.inv.setItem(22, info);
         pl.openInventory(b.inv);
      }
   }

   @EventHandler
   public void cliqueBalcao(InventoryClickEvent e) {
      if (e.getInventory().getHolder() instanceof Eventos.Balcao b) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl && e.getClickedInventory() == e.getInventory()) {
            Object[] a = b.acoes.get(e.getRawSlot());
            if (a != null) {
               int i = (Integer)a[0];
               String cat = (String)a[1];
               int lote = (Integer)a[2];
               int preco = (Integer)a[3];
               boolean vende = (Boolean)a[4];
               Eventos.Caravana c = b.c;
               if (!c.vendidas.contains(i) && this.caravanas.containsValue(c)) {
                  Dados.Reino r = c.destino;
                  if (vende) {
                     if (r.tesouro < preco) {
                        pl.sendMessage(Component.text("O tesouro não tem " + preco + " coroas.", NamedTextColor.RED));
                        return;
                     }

                     r.tesouro -= preco;
                     r.estoque.merge(cat, lote, Integer::sum);
                  } else {
                     int tem = r.estoque.getOrDefault(cat, 0);
                     if (tem < lote) {
                        pl.sendMessage(Component.text("O estoque só tem " + tem + " de " + cat + ".", NamedTextColor.RED));
                        return;
                     }

                     r.estoque.put(cat, tem - lote);
                     r.tesouro += preco;
                  }

                  c.vendidas.add(i);
                  this.p.diplomacia.mudarRep(c.origem, r, 1);
                  this.somar(pl.getUniqueId(), "negocios");
                  if (this.p.aventura != null) {
                     this.p.aventura.evento(pl, "mercado");
                  }

                  pl.playSound(pl.getLocation(), Sound.ENTITY_WANDERING_TRADER_YES, 1.0F, 1.0F);
                  pl.sendMessage(
                     Component.text((vende ? "Comprou " : "Vendeu ") + lote + "x " + nomeEspecifico(cat) + " por " + preco + " coroas.", NamedTextColor.GREEN)
                  );
                  this.abrirNegocio(pl, c);
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void defesa(EntityDamageByEntityEvent e) {
      String dono = e.getEntity().getPersistentDataContainer().get(this.kBandido, PersistentDataType.STRING);
      if (dono != null) {
         Player pl = e.getDamager() instanceof Player x ? x : (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player x2 ? x2 : null);
         if (pl != null) {
            Eventos.Caravana c = this.caravanas.get(UUID.fromString(dono));
            if (c != null) {
               c.defensores.add(pl.getUniqueId());
            }
         }
      }
   }

   @EventHandler
   public void morte(EntityDeathEvent e) {
      Entity en = e.getEntity();
      if (en.getPersistentDataContainer().has(this.kBandido)) {
         e.getDrops().clear();
         e.getDrops().add(new ItemStack(Material.EMERALD, 1 + this.rnd.nextInt(2)));
         Player k = e.getEntity().getKiller();
         if (k != null) {
            this.somar(k.getUniqueId(), "bandidos");
         }

         String m = en.getPersistentDataContainer().get(this.kBandido, PersistentDataType.STRING);
         Eventos.Caravana dela = m == null ? null : this.caravanas.get(UUID.fromString(m));
         if (dela != null) {
            dela.bandidosMortos++;
         }
      } else {
         Eventos.Caravana c = this.caravanas.get(en.getUniqueId());
         if (c != null) {
            e.getDrops().clear();
            Player kx = e.getEntity().getKiller();
            this.caravanas.remove(en.getUniqueId());
            Bukkit.getScheduler().runTaskLater(this.p, c::remover, 40L);
            if (kx == null) {
               Bukkit.broadcast(
                  Component.text(
                     "☠ A caravana de " + c.origem.nome + " foi destruída por salteadores a caminho de " + c.destino.nome + ".", NamedTextColor.DARK_RED
                  )
               );
            } else {
               Dados.Jogador j = this.p.armazem.jogador(kx.getUniqueId(), kx.getName());
               Dados.Reino dele = this.p.armazem.reinoDe(kx.getUniqueId());
               boolean guerra = dele != null && this.p.diplomacia.relacao(c.origem, dele) == Mundo.Relacao.GUERRA;
               int saque = 60 + this.rnd.nextInt(91);
               if (guerra) {
                  saque = saque * 3 / 2;
               }

               j.coroas += saque;
               e.getDrops().add(new ItemStack(Material.EMERALD, 3 + this.rnd.nextInt(4)));
               this.somar(kx.getUniqueId(), "saques");
               if (dele != null && !guerra && dele != c.origem) {
                  this.p.diplomacia.mudarRep(c.origem, dele, -25);
                  c.origem.rumor(this.p.armazem.agora(), kx.getName() + " de " + dele.nome + " saqueou nossa caravana.");
               }

               Bukkit.broadcast(
                  Component.text(
                     "☠ "
                        + kx.getName()
                        + (dele != null ? " de " + dele.nome : "")
                        + " saqueou a caravana de "
                        + c.origem.nome
                        + "!"
                        + (guerra ? " (em guerra: sem perda de reputação)" : ""),
                     NamedTextColor.DARK_RED
                  )
               );
               kx.sendMessage(
                  Component.text(
                     "Saque: +" + saque + " coroas." + (!guerra && dele != null ? " " + c.origem.nome + " não vai esquecer (reputação −25)." : ""),
                     NamedTextColor.GOLD
                  )
               );
            }
         }
      }
   }

   public int caravanasAtivas() {
      return this.caravanas.size();
   }

   public boolean caravanaChegou(Dados.Reino r) {
      return this.caravanas.values().stream().anyMatch(c -> c.destino == r && c.chegou);
   }

   public Entity mercadorDe(Dados.Reino r) {
      return this.caravanas.values().stream().filter(c -> c.destino == r).map(c -> c.mercador).findFirst().orElse(null);
   }

   public boolean bandidosSoltos(Dados.Reino r) {
      return this.caravanas.values().stream().anyMatch(c -> c.destino == r && c.bandidosSoltos);
   }

   private static final class Balcao implements InventoryHolder {
      final Eventos.Caravana c;
      final Map<Integer, Object[]> acoes = new HashMap<>();
      Inventory inv;

      Balcao(Eventos.Caravana c) {
         this.c = c;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   private final class Caravana {
      final Dados.Reino origem;
      final Dados.Reino destino;
      WanderingTrader mercador;
      final List<Entity> lhamas = new ArrayList<>();
      final List<UUID> bandidos = new ArrayList<>();
      final Set<UUID> defensores = new HashSet<>();
      final Set<Integer> vendidas = new HashSet<>();
      final boolean emboscada;
      final long inicio = System.currentTimeMillis();
      double distInicial;
      double melhor = Double.MAX_VALUE;
      long ultimoProgresso = System.currentTimeMillis();
      long chegouEm;
      boolean chegou;
      boolean bandidosSoltos;
      int bandidosMortos;
      final List<String> ofertas = new ArrayList<>();

      Caravana(Dados.Reino origem, Dados.Reino destino, boolean emboscada) {
         this.origem = origem;
         this.destino = destino;
         this.emboscada = emboscada;
      }

      void remover() {
         if (this.mercador != null) {
            Eventos.this.caravanas.remove(this.mercador.getUniqueId());
            this.mercador.remove();
         }

         this.lhamas.forEach(Entity::remove);

         for (UUID u : this.bandidos) {
            Entity b = Bukkit.getEntity(u);
            if (b != null) {
               b.remove();
            }
         }
      }
   }

   private record OfertaCidadao(long dia, Material material, String nomeItem, int qtd, Material trocaMat, String trocaNome, int trocaQtd) {
   }

   private record RecompensaEscambo(Material mat, String nome, int min, int max, int nivel) {
   }

   private static final class TelaTrocaCidadao implements InventoryHolder {
      final Dados.Reino reino;
      final Entity cidadao;
      final String pedidoChave;
      final Material material;
      final String nomeItem;
      final int qtd;
      final Material trocaMat;
      final String trocaNome;
      final int trocaQtd;
      final String nomeCidadao;
      final long diaAoAbrir;
      Inventory inv;

      TelaTrocaCidadao(
         Dados.Reino r, Entity c, String chave, Material m, String nomeItem, int qtd, Material trocaMat, String trocaNome, int trocaQtd, String nomeCidadao
      ) {
         this.reino = r;
         this.cidadao = c;
         this.pedidoChave = chave;
         this.material = m;
         this.nomeItem = nomeItem;
         this.qtd = qtd;
         this.trocaMat = trocaMat;
         this.trocaNome = trocaNome;
         this.trocaQtd = trocaQtd;
         this.nomeCidadao = nomeCidadao;
         this.diaAoAbrir = TrocaDiaria.dia(c.getWorld().getFullTime());
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   private record Tipo(Material m, String nome, int min, int max, int nivel) {
   }
}
