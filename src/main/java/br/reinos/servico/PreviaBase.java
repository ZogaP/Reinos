package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class PreviaBase implements Listener {
   private final ReinosPlugin p;
   private final Map<UUID, PreviaBase.Vista> vistas = new HashMap<>();
   private static final int LOTE = 512;

   public PreviaBase(ReinosPlugin p) {
      this.p = p;
      Bukkit.getPluginManager().registerEvents(this, p);
      Bukkit.getScheduler().runTaskTimer(p, this::tique, 1L, 1L);
   }

   public void fundar(Player pl, String nome) {
      Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
      if (!j.escolheuOrigem()) {
         this.aviso(pl, "Escolha sua origem antes de escolher a base.");
      } else {
         Location l = pl.getLocation().getBlock().getLocation().subtract(0.0, 1.0, 0.0);
         Reinos.R validacao = this.p
            .reinos
            .validarFundacao(pl.getUniqueId(), pl.getName(), nome, l.getWorld().getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ());
         if (!validacao.ok()) {
            this.aviso(pl, validacao.msg());
         } else {
            this.abrir(pl, new PreviaBase.Sessao(l, null, nome, j.raca, true));
         }
      }
   }

   public void construir(Player pl, Dados.Reino r) {
      if (r == null || !pl.getUniqueId().equals(r.dono)) {
         this.aviso(pl, "Só o soberano pode escolher a base.");
      } else if (!r.aldeiaReal && !this.p.construtor.emObra(r)) {
         World w = Bukkit.getWorld(r.mundo);
         if (w == null) {
            this.aviso(pl, "O mundo do reino não está disponível.");
         } else {
            this.abrir(
               pl,
               new PreviaBase.Sessao(new Location(w, r.x, r.y, r.z), r, null, this.p.vida.racaDo(r), !this.p.construtor.temProjeto(r) && r.casasConstruidas < 0)
            );
         }
      } else {
         this.aviso(pl, "Essa aldeia já existe no mundo ou está em obras.");
      }
   }

   private boolean perto(Player pl, Location centro) {
      return pl.getWorld().equals(centro.getWorld()) && pl.getLocation().distanceSquared(centro) <= 4096.0;
   }

   private void abrir(Player pl, PreviaBase.Sessao s) {
      if (!this.perto(pl, s.centro)) {
         this.aviso(pl, "Aproxime-se do centro do reino para ver a base (até 64 blocos).");
      } else if (!this.vistas.containsKey(pl.getUniqueId()) && this.vistas.size() >= 8) {
         this.aviso(pl, "Há muitas prévias abertas. Tente novamente em instantes.");
      } else {
         PreviaBase.Vista v = this.vistas.computeIfAbsent(pl.getUniqueId(), id -> new PreviaBase.Vista());
         if (!this.desenhar(pl, v, s)) {
            if (v.sessao == null && v.fila.isEmpty()) {
               this.vistas.remove(pl.getUniqueId());
            }
         } else {
            v.sessao = s;
            this.controles(pl, s);
         }
      }
   }

   private Construtor.Projeto projetar(PreviaBase.Sessao s) {
      Dados.Reino r = s.reino;
      if (r == null) {
         r = new Dados.Reino("_previa", s.nome);
         r.mundo = s.centro.getWorld().getName();
         r.x = s.centro.getBlockX();
         r.y = s.centro.getBlockY();
         r.z = s.centro.getBlockZ();
      }

      return this.p.construtor.projetar(r, PlantaAldeia.desenhar(s.raca, s.nivel, s.variacao, s.semente, s.ambiente, s.versao), s.raca, false);
   }

   private boolean desenhar(Player pl, PreviaBase.Vista v, PreviaBase.Sessao s) {
      Construtor.Projeto resolvido;
      try {
         resolvido = this.projetar(s);
      } catch (IllegalArgumentException var13) {
         this.aviso(pl, var13.getMessage());
         return false;
      }

      List<PlantaAldeia.Bloco> planta = resolvido.blocos();
      if (planta.isEmpty()) {
         this.aviso(pl, "Não há espaço livre para esse projeto neste terreno.");
         return false;
      } else {
         World w = s.centro.getWorld();
         Map<Location, BlockData> novos = new LinkedHashMap<>();
         Map<String, BlockData> estados = new HashMap<>();
         Set<Long> chunks = new HashSet<>();

         for (PlantaAldeia.Bloco b : planta) {
            Location l = s.centro.clone().add(b.x(), b.y(), b.z());
            if (l.getBlockY() < w.getMinHeight() || l.getBlockY() >= w.getMaxHeight()) {
               this.aviso(pl, "A base ultrapassa os limites de altura do mundo. Escolha outro lugar.");
               return false;
            }

            if (!w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) {
               this.aviso(pl, "O terreno ainda não está carregado. Aproxime-se e tente novamente.");
               return false;
            }

            chunks.add((long)(l.getBlockX() >> 4) << 32 | l.getBlockZ() >> 4 & 4294967295L);
            novos.put(l, estados.computeIfAbsent(b.estado(), Bukkit::createBlockData));
         }

         if (s.semente != null && s.raca == Raca.TRITAO && !TerrenoBase.submerso(w, s.centro.getBlockX(), s.centro.getBlockY(), s.centro.getBlockZ(), planta)) {
            this.aviso(pl, "A base dos Tritões deve ficar totalmente submersa. Escolha um fundo mais profundo.");
            return false;
         } else {
            s.projeto = List.copyOf(planta);
            if (!resolvido.preservados().isEmpty()) {
               this.aviso(pl, "Áreas preservadas e omitidas da obra/prévia: " + String.join(", ", new TreeSet<>(resolvido.preservados())));
            }

            s.chunks.clear();
            s.chunks.addAll(chunks);
            v.fila.clear();

            for (Location lx : v.pontos) {
               v.fila.put(lx, null);
            }

            v.fila.putAll(novos);
            v.pontos.addAll(novos.keySet());
            return true;
         }
      }
   }

   public void comando(Player pl, String acao) {
      if (acao.equalsIgnoreCase("cancelar")) {
         this.cancelar(pl, true);
      } else {
         PreviaBase.Vista v = this.vistas.get(pl.getUniqueId());
         if (v != null && v.sessao != null) {
            PreviaBase.Sessao s = v.sessao;
            if (!this.valida(pl, s)) {
               this.cancelar(pl, true);
            } else {
               String var5 = acao.toLowerCase(Locale.ROOT);
               switch (var5) {
                  case "proxima":
                  case "anterior":
                     if (!s.podeTrocar) {
                        this.aviso(pl, "Uma base já construída mantém sua variação nas ampliações.");
                        return;
                     }

                     VariacaoBase anterior = s.variacao;
                     s.variacao = s.variacao.seguinte(acao.equalsIgnoreCase("anterior") ? -1 : 1);
                     if (!this.desenhar(pl, v, s)) {
                        s.variacao = anterior;
                     }

                     this.controles(pl, s);
                     break;
                  case "confirmar":
                     this.confirmar(pl, v, s);
                     break;
                  default:
                     this.controles(pl, s);
               }
            }
         } else {
            this.aviso(pl, "Use /reino fundar <nome> ou /reino construir para abrir a prévia.");
         }
      }
   }

   private boolean valida(Player pl, PreviaBase.Sessao s) {
      if (System.nanoTime() - s.criada <= 120000000000L && this.perto(pl, s.centro)) {
         for (long ch : s.chunks) {
            if (!s.centro.getWorld().isChunkLoaded((int)(ch >> 32), (int)ch)) {
               return false;
            }
         }

         Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
         if (j == null || !j.escolheuOrigem()) {
            return false;
         } else if (s.reino == null) {
            return j.reino == null && j.raca == s.raca;
         } else {
            Dados.Reino r = s.reino;
            return this.p.armazem.reinoDe(pl.getUniqueId()) == r
               && pl.getUniqueId().equals(r.dono)
               && !r.aldeiaReal
               && !this.p.construtor.emObra(r)
               && r.nivel == s.nivel
               && this.p.vida.racaDo(r) == s.raca
               && Objects.equals(r.sementeBase, s.sementeOriginal)
               && r.ambienteBase == s.ambienteOriginal
               && r.versaoProjeto == s.versaoOriginal
               && Objects.equals(r.mundo, s.centro.getWorld().getName())
               && r.x == s.centro.getBlockX()
               && r.y == s.centro.getBlockY()
               && r.z == s.centro.getBlockZ()
               && (s.podeTrocar ? !this.p.construtor.temProjeto(r) && r.casasConstruidas < 0 : r.variacaoBase == s.variacao);
         }
      } else {
         return false;
      }
   }

   private void confirmar(Player pl, PreviaBase.Vista v, PreviaBase.Sessao s) {
      if (!v.fila.isEmpty()) {
         this.aviso(pl, "Aguarde a prévia terminar de aparecer antes de confirmar.");
      } else if (s.semente != null
         && s.raca == Raca.TRITAO
         && !TerrenoBase.submerso(
            s.centro.getWorld(),
            s.centro.getBlockX(),
            s.centro.getBlockY(),
            s.centro.getBlockZ(),
            PlantaAldeia.desenhar(s.raca, s.nivel, s.variacao, s.semente, s.ambiente, s.versao)
         )) {
         this.aviso(pl, "O terreno mudou: a base atlante não está totalmente submersa.");
         this.cancelar(pl, false);
      } else {
         try {
            if (!s.projeto.equals(this.projetar(s).blocos())) {
               this.aviso(pl, "O terreno mudou. Confira a prévia atualizada e confirme novamente.");
               if (!this.desenhar(pl, v, s)) {
                  this.cancelar(pl, false);
               }

               return;
            }
         } catch (IllegalArgumentException var7) {
            this.aviso(pl, var7.getMessage());
            this.cancelar(pl, false);
            return;
         }

         Dados.Reino r = s.reino;
         if (r == null) {
            Location l = s.centro;
            Reinos.R resultado = this.p
               .reinos
               .fundar(pl.getUniqueId(), pl.getName(), s.nome, l.getWorld().getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ());
            if (!resultado.ok()) {
               this.aviso(pl, resultado.msg());
               this.cancelar(pl, false);
               return;
            }

            r = this.p.armazem.reinoDe(pl.getUniqueId());
            this.aviso(pl, resultado.msg());
         }

         r.variacaoBase = s.variacao;
         r.sementeBase = s.semente;
         r.ambienteBase = s.ambiente;
         r.versaoProjeto = s.versao;
         this.p.armazem.salvar();
         this.cancelar(pl, false);
         this.p.construtor.construir(r, () -> this.aviso(pl, "Obra finalizada. Áreas dos jogadores foram preservadas."));
         this.aviso(
            pl,
            "Base "
               + (s.semente == null ? s.variacao.nome : PlantaRacial.cultura(s.raca, s.ambiente).nome())
               + " confirmada no local da prévia. Acompanhe com /reino obras."
         );
      }
   }

   private void controles(Player pl, PreviaBase.Sessao s) {
      if (s.semente == null) {
         this.aviso(pl, "Prévia: " + s.variacao.nome + " — " + s.variacao.descricao);
      } else {
         this.aviso(
            pl,
            PlantaRacial.cultura(s.raca, s.ambiente).nome() + " — projeto " + (s.variacao.ordinal() + 1) + ". Distribuição e detalhes próprios desta aldeia."
         );
      }

      this.aviso(pl, "Centro fixo: " + s.centro.getBlockX() + ", " + s.centro.getBlockY() + ", " + s.centro.getBlockZ() + ". Só você vê; expira em 2 minutos.");
      this.aviso(pl, "A prévia inclui fundações e omite áreas protegidas. Mudanças no terreno exigem nova confirmação.");
      Component linha = Component.empty();
      if (s.podeTrocar) {
         linha = linha.append(this.botao("[Anterior] ", "anterior")).append(this.botao("[Próxima] ", "proxima"));
      }

      pl.sendMessage(linha.append(this.botao("[Confirmar construção] ", "confirmar")).append(this.botao("[Cancelar]", "cancelar")));
   }

   private Component botao(String texto, String acao) {
      return Component.text(texto, NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand("/reino base " + acao));
   }

   private void aviso(Player pl, String texto) {
      if (pl.isOnline()) {
         pl.sendMessage(Component.text(texto, NamedTextColor.GOLD));
      }
   }

   public void cancelar(Player pl, boolean avisar) {
      PreviaBase.Vista v = this.vistas.get(pl.getUniqueId());
      if (v != null && v.sessao != null) {
         v.sessao = null;
         v.fila.clear();

         for (Location l : v.pontos) {
            v.fila.put(l, null);
         }

         if (avisar) {
            this.aviso(pl, "Prévia encerrada. Nenhum bloco foi construído pela prévia.");
         }
      }
   }

   private void tique() {
      for (UUID id : new ArrayList<>(this.vistas.keySet())) {
         Player pl = Bukkit.getPlayer(id);
         PreviaBase.Vista v = this.vistas.get(id);
         if (pl != null && pl.isOnline()) {
            if (v.sessao != null && !this.valida(pl, v.sessao)) {
               this.cancelar(pl, true);
            }

            boolean enviando = !v.fila.isEmpty();
            Iterator<Entry<Location, BlockData>> it = v.fila.entrySet().iterator();

            for (int n = 0; n < 512 && it.hasNext(); n++) {
               Entry<Location, BlockData> e = it.next();
               Location l = e.getKey();
               if (pl.getWorld().equals(l.getWorld()) && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) {
                  pl.sendBlockChange(l, e.getValue() == null ? l.getBlock().getBlockData() : e.getValue());
               }

               it.remove();
            }

            if (v.fila.isEmpty()) {
               if (v.sessao == null) {
                  this.vistas.remove(id);
               } else if (enviando) {
                  BarraAcao.enviar(pl, Component.text("Prévia pronta. Escolha outra variação ou confirme pelo chat.", NamedTextColor.GREEN));
               }
            }
         } else {
            this.vistas.remove(id);
         }
      }
   }

   public void fecharTodos() {
      for (Entry<UUID, PreviaBase.Vista> e : this.vistas.entrySet()) {
         Player pl = Bukkit.getPlayer(e.getKey());
         if (pl != null) {
            for (Location l : e.getValue().pontos) {
               if (pl.getWorld().equals(l.getWorld()) && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) {
                  pl.sendBlockChange(l, l.getBlock().getBlockData());
               }
            }
         }
      }

      this.vistas.clear();
   }

   private boolean projetado(Player pl, Location l) {
      PreviaBase.Vista v = this.vistas.get(pl.getUniqueId());
      return v != null && v.sessao != null && v.pontos.contains(l);
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void quebrar(BlockBreakEvent e) {
      if (this.projetado(e.getPlayer(), e.getBlock().getLocation())) {
         e.setCancelled(true);
         this.aviso(e.getPlayer(), "Cancele a prévia antes de editar esse terreno.");
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void colocar(BlockPlaceEvent e) {
      if (this.projetado(e.getPlayer(), e.getBlockPlaced().getLocation())) {
         e.setCancelled(true);
         this.aviso(e.getPlayer(), "Cancele a prévia antes de editar esse terreno.");
      }
   }

   @EventHandler
   public void interagir(PlayerInteractEvent e) {
      if (e.getClickedBlock() != null && this.projetado(e.getPlayer(), e.getClickedBlock().getLocation())) {
         e.setUseInteractedBlock(Result.DENY);
         e.setUseItemInHand(Result.DENY);
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void teleportar(PlayerTeleportEvent e) {
      this.cancelar(e.getPlayer(), false);
   }

   @EventHandler
   public void morrer(PlayerDeathEvent e) {
      this.cancelar(e.getEntity(), false);
   }

   @EventHandler
   public void sair(PlayerQuitEvent e) {
      this.vistas.remove(e.getPlayer().getUniqueId());
   }

   private static final class Sessao {
      final Location centro;
      final Dados.Reino reino;
      final String nome;
      final Raca raca;
      final int nivel;
      final boolean podeTrocar;
      final Long semente;
      final Long sementeOriginal;
      final AmbienteBase ambiente;
      final AmbienteBase ambienteOriginal;
      final int versao;
      final int versaoOriginal;
      final long criada = System.nanoTime();
      final Set<Long> chunks = new HashSet<>();
      VariacaoBase variacao;
      List<PlantaAldeia.Bloco> projeto = List.of();

      Sessao(Location centro, Dados.Reino reino, String nome, Raca raca, boolean podeTrocar) {
         this.centro = centro;
         this.reino = reino;
         this.nome = nome;
         this.raca = raca;
         this.podeTrocar = podeTrocar;
         this.nivel = reino == null ? 1 : reino.nivel;
         this.versaoOriginal = reino == null ? 1 : reino.versaoProjeto;
         this.versao = reino != null && !podeTrocar ? reino.versaoProjeto : PlantaAldeia.versaoNova(raca);
         this.ambienteOriginal = reino == null ? AmbienteBase.PADRAO : reino.ambienteBase;
         this.ambiente = reino != null && !podeTrocar ? reino.ambienteBase : AmbienteBase.detectar(centro.getBlock().getBiome().getKey().toString());
         this.sementeOriginal = reino == null ? null : reino.sementeBase;
         this.semente = reino != null && (!podeTrocar || reino.sementeBase != null) ? reino.sementeBase : UUID.randomUUID().getMostSignificantBits();
         this.variacao = reino == null ? VariacaoBase.TRADICIONAL : reino.variacaoBase;
      }
   }

   private static final class Vista {
      PreviaBase.Sessao sessao;
      final Set<Location> pontos = new HashSet<>();
      final Map<Location, BlockData> fila = new LinkedHashMap<>();
   }
}
