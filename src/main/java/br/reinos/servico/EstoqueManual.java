package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoDuravel;
import br.reinos.dados.MovimentoManualEstoque;
import br.reinos.dados.MovimentoManualEstoque.Recipiente;
import br.reinos.dados.MovimentoManualEstoque.Slot;
import br.reinos.modelo.Dados;
import br.reinos.regras.Regras;
import br.reinos.servico.InventariosArmazem.Deposito;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.DoubleChest;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Movimentos entre inventários reais, com saldo virtual somente para unidades sem variação. */
final class EstoqueManual {
   private final ReinosPlugin plugin;
   private final EstoqueBau estoque;
   private final Path arquivo;
   private final NamespacedKey identidade;
   private final NamespacedKey recibo;
   private MovimentoManualEstoque pendente;
   private long ultimoAviso;

   EstoqueManual(ReinosPlugin plugin, EstoqueBau estoque, NamespacedKey identidade) {
      this.plugin = plugin;
      this.estoque = estoque;
      this.identidade = identidade;
      this.recibo = new NamespacedKey(plugin, "estoque_movimento_manual");
      this.arquivo = plugin.getDataFolder().toPath().resolve("estoque-manual.yml");
      if (Files.exists(this.arquivo)) {
         try {
            var dados = new YamlConfiguration();
            dados.load(this.arquivo.toFile());
            if (!dados.getKeys(false).isEmpty()) this.pendente = MovimentoManualEstoque.ler(dados);
         } catch (IOException | InvalidConfigurationException | RuntimeException erro) {
            throw new IllegalStateException("Diário do estoque manual inválido", erro);
         }
      }
   }

   Reinos.R depositar(Player jogador, Dados.Reino reino) {
      return this.mover(jogador, reino, true, null, 0);
   }

   Reinos.R retirar(Player jogador, Dados.Reino reino, String categoria, int quantidade) {
      if (quantidade <= 0 || EstoqueBau.materialDaCategoria(categoria) == null) {
         return Reinos.R.erro("Informe uma categoria válida e uma quantidade inteira positiva.");
      }
      return this.mover(jogador, reino, false, categoria, quantidade);
   }

   private Reinos.R mover(Player jogador, Dados.Reino reino, boolean deposito, String categoria, int quantidade) {
      if (reino == null || reino.npc || this.plugin.armazem.reinoDe(jogador.getUniqueId()) != reino) {
         return Reinos.R.erro("Você precisa ser membro do reino.");
      }
      if (this.pendente != null || this.plugin.huts != null && this.plugin.huts.reinoEmPagamento(reino)) {
         return Reinos.R.erro("Aguarde a confirmação da operação de estoque em andamento.");
      }
      var transferencia = this.plugin.armazem.depositoPendente();
      if (transferencia != null && transferencia.reino().equals(reino.id)) {
         return Reinos.R.erro("Aguarde a confirmação da entrega ao armazém.");
      }

      try {
         Plano jogadorPlano = new Plano(jogador.getInventory());
         List<Fisico> locais = this.locais(reino);
         Map<String, Integer> virtual = new LinkedHashMap<>();
         Map<String, Integer> movidos = new LinkedHashMap<>();
         if (deposito) this.planejarDeposito(reino, jogadorPlano, locais, virtual, movidos);
         else this.planejarRetirada(reino, categoria, quantidade, jogadorPlano, locais, virtual, movidos);
         if (movidos.isEmpty()) {
            return Reinos.R.erro(deposito
               ? "Nenhum item pôde ser depositado. Confira a categoria, o tipo do item e o espaço do armazém."
               : "Não há quantidade disponível que caiba no seu inventário.");
         }
         List<Recipiente> recipientes = this.identificar(locais);
         var ordem = new MovimentoManualEstoque(UUID.randomUUID(), jogador.getUniqueId(), reino.id, reino.fundadoEm,
            deposito, jogadorPlano.alteracoes(), recipientes, virtual);
         this.plugin.armazem.prepararMovimentoManual(ordem, reino);
         this.gravar(ordem);
         this.concluir(ordem, jogador, reino);
         return Reinos.R.ok((deposito ? "Depositado: " : "Retirado: ") + movidos);
      } catch (IOException | RuntimeException erro) {
         this.avisar(erro);
         return Reinos.R.erro(this.pendente == null ? "O movimento de estoque não foi iniciado."
            : "O movimento de estoque aguarda confirmação. Não repita o comando.");
      }
   }

   private List<Fisico> locais(Dados.Reino reino) {
      var locais = new ArrayList<Fisico>();
      for (Deposito deposito : this.estoque.depositosManuais(reino)) {
         for (Block bloco : deposito.partes()) {
            if (bloco.getState() instanceof Container estado) {
               locais.add(new Fisico(bloco, deposito.categoria(), new Plano(estado.getSnapshotInventory())));
            }
         }
      }
      locais.sort(Comparator.comparing(local -> local.categoria().isEmpty()));
      return locais;
   }

   private void planejarDeposito(Dados.Reino reino, Plano jogador, List<Fisico> locais,
                                 Map<String, Integer> virtual, Map<String, Integer> movidos) {
      for (int slot = 0; slot < jogador.itens.length; slot++) {
         ItemStack item = jogador.itens[slot];
         String categoria = item == null ? null : Regras.categoria(item.getType().name());
         if (categoria == null) continue;
         int falta = item.getAmount();
         for (Fisico local : locais) {
            if (local.categoria().isEmpty() || local.categoria().equals(categoria)) {
               falta -= local.plano().inserir(item, falta);
               if (falta == 0) break;
            }
         }
         if (falta > 0 && item.isSimilar(new ItemStack(EstoqueBau.materialDaCategoria(categoria)))) {
            long saldo = (long) reino.estoque.getOrDefault(categoria, 0) + virtual.getOrDefault(categoria, 0);
            int cabe = (int) Math.min(falta, Integer.MAX_VALUE - saldo);
            if (cabe > 0) {
               virtual.merge(categoria, cabe, Integer::sum);
               falta -= cabe;
            }
         }
         int entrou = item.getAmount() - falta;
         if (entrou > 0) {
            jogador.subtrair(slot, entrou);
            movidos.merge(categoria, entrou, Integer::sum);
         }
      }
   }

   private void planejarRetirada(Dados.Reino reino, String categoria, int quantidade, Plano jogador,
                                 List<Fisico> locais, Map<String, Integer> virtual, Map<String, Integer> movidos) {
      int falta = quantidade;
      for (Fisico local : locais) {
         Plano fonte = local.plano();
         for (int slot = 0; slot < fonte.itens.length && falta > 0; slot++) {
            ItemStack item = fonte.itens[slot];
            if (item == null || !categoria.equals(Regras.categoria(item.getType().name()))) continue;
            int cabe = jogador.inserir(item, Math.min(falta, item.getAmount()));
            fonte.subtrair(slot, cabe);
            falta -= cabe;
         }
         if (falta == 0) break;
      }
      int saldo = Math.max(0, reino.estoque.getOrDefault(categoria, 0));
      int saiuVirtual = jogador.inserir(new ItemStack(EstoqueBau.materialDaCategoria(categoria)), Math.min(falta, saldo));
      if (saiuVirtual > 0) virtual.put(categoria, -saiuVirtual);
      int total = quantidade - falta + saiuVirtual;
      if (total > 0) movidos.put(categoria, total);
   }

   private List<Recipiente> identificar(List<Fisico> locais) throws IOException {
      List<Recipiente> recipientes = new ArrayList<>();
      World mundoAlterado = null;
      for (Fisico local : locais) {
         List<Slot> slots = local.plano().alteracoes();
         if (slots.isEmpty()) continue;
         if (!(local.bloco().getState() instanceof Container estado)) throw new IOException("Depósito indisponível");
         String identidadeAtual = estado.getPersistentDataContainer().get(this.identidade, PersistentDataType.STRING);
         if (identidadeAtual == null) {
            identidadeAtual = UUID.randomUUID().toString();
            estado.getPersistentDataContainer().set(this.identidade, PersistentDataType.STRING, identidadeAtual);
            if (!estado.update(false, false)) throw new IOException("Depósito perdeu a identidade");
            mundoAlterado = local.bloco().getWorld();
         }
         recipientes.add(new Recipiente(InventariosArmazem.coordenadas(local.bloco()), UUID.fromString(identidadeAtual), slots));
      }
      if (mundoAlterado != null) mundoAlterado.save(true);
      return recipientes;
   }

   private void concluir(MovimentoManualEstoque ordem, Player jogador, Dados.Reino reino) throws IOException {
      this.plugin.armazem.verificarMovimentoManual(ordem, reino);
      String id = ordem.id().toString();
      boolean pessoalPendente = !id.equals(jogador.getPersistentDataContainer().get(this.recibo, PersistentDataType.STRING));
      if (pessoalPendente) validar(jogador.getInventory(), ordem.pessoal());
      Map<Container, List<Slot>> pendentes = this.prepararRecipientes(ordem, reino);

      if (ordem.deposito()) this.aplicarAoJogador(ordem, jogador, pessoalPendente);
      this.plugin.armazem.confirmarMovimentoManual(ordem, reino);
      for (var entrada : pendentes.entrySet()) {
         Container estado = entrada.getKey();
         aplicar(estado.getSnapshotInventory(), entrada.getValue());
         estado.getPersistentDataContainer().set(this.recibo, PersistentDataType.STRING, id);
         if (!estado.update(false, false)) throw new IOException("Falha ao gravar um depósito");
      }
      if (!ordem.recipientes().isEmpty()) Bukkit.getWorld(reino.mundo).save(true);
      if (!ordem.deposito()) this.aplicarAoJogador(ordem, jogador, pessoalPendente);
      this.gravar(null);
   }

   private Map<Container, List<Slot>> prepararRecipientes(MovimentoManualEstoque ordem, Dados.Reino reino) throws IOException {
      var pendentes = new LinkedHashMap<Container, List<Slot>>();
      if (ordem.recipientes().isEmpty()) return pendentes;
      World mundo = Bukkit.getWorld(reino.mundo);
      if (mundo == null) throw new IOException("Mundo do armazém indisponível");
      List<Deposito> autorizados = this.estoque.depositosManuais(reino);
      for (Recipiente previsto : ordem.recipientes()) {
         Block bloco = InventariosArmazem.localizar(mundo, previsto.posicao(), ":", false);
         if (bloco == null || !(bloco.getState() instanceof Container estado)
            || !previsto.identidade().toString().equals(estado.getPersistentDataContainer()
               .get(this.identidade, PersistentDataType.STRING))) {
            throw new IOException("Depósito indisponível em " + previsto.posicao());
         }
         if (ordem.id().toString().equals(estado.getPersistentDataContainer().get(this.recibo, PersistentDataType.STRING))) continue;
         if (autorizados.stream().noneMatch(deposito -> deposito.partes().contains(bloco))) {
            throw new IOException("Depósito deixou de estar autorizado");
         }
         validar(estado.getSnapshotInventory(), previsto.slots());
         pendentes.put(estado, previsto.slots());
      }
      return pendentes;
   }

   private void aplicarAoJogador(MovimentoManualEstoque ordem, Player jogador, boolean falta) {
      if (falta) {
         aplicar(jogador.getInventory(), ordem.pessoal());
         jogador.getPersistentDataContainer().set(this.recibo, PersistentDataType.STRING, ordem.id().toString());
      }
      jogador.saveData();
   }

   private static void aplicar(Inventory inventario, List<Slot> slots) {
      for (Slot slot : slots) inventario.setItem(slot.indice(), copiar(slot.depois()));
   }

   private static void validar(Inventory inventario, List<Slot> slots) throws IOException {
      ItemStack[] conteudo = inventario.getStorageContents();
      for (Slot slot : slots) {
         if (slot.indice() < 0 || slot.indice() >= conteudo.length
            || !Objects.equals(copiar(conteudo[slot.indice()]), slot.antes())) {
            throw new IOException("O conteúdo de um inventário mudou antes da confirmação");
         }
      }
   }

   private void gravar(MovimentoManualEstoque ordem) throws IOException {
      var dados = new YamlConfiguration();
      if (ordem != null) ordem.gravar(dados);
      try {
         ArquivoDuravel.salvar(dados, this.arquivo.toFile());
         this.pendente = ordem;
      } catch (ArquivoDuravel.SubstituicaoSemConfirmacao erro) {
         if (ordem != null) this.pendente = ordem;
         throw erro;
      }
   }

   boolean reinoPendente(Dados.Reino reino) {
      return this.pendente != null && this.pendente.reino().equals(reino.id) && this.pendente.fundadoEm() == reino.fundadoEm;
   }

   boolean jogadorPendente(UUID jogador) {
      return this.pendente != null && this.pendente.jogador().equals(jogador);
   }

   boolean bloqueado(Inventory inventario) {
      if (this.pendente == null) return false;
      var holder = inventario.getHolder();
      if (holder instanceof DoubleChest duplo) {
         return duplo.getLeftSide() instanceof Container esquerda && this.bloqueado(esquerda.getBlock())
             || duplo.getRightSide() instanceof Container direita && this.bloqueado(direita.getBlock());
      }
      return holder instanceof Container recipiente && this.bloqueado(recipiente.getBlock());
   }

   boolean bloqueado(Block bloco) {
      if (this.pendente == null) return false;
      Dados.Reino reino = this.plugin.armazem.reinos.get(this.pendente.reino());
      if (reino == null || !bloco.getWorld().getName().equals(reino.mundo)) return false;
      String posicao = InventariosArmazem.coordenadas(bloco);
      return this.pendente.recipientes().stream().anyMatch(r -> r.posicao().equals(posicao));
   }

   void retomar(Player jogador) {
      MovimentoManualEstoque ordem = this.pendente;
      if (ordem == null || jogador == null || !ordem.jogador().equals(jogador.getUniqueId())) return;
      Dados.Reino reino = this.plugin.armazem.reinos.get(ordem.reino());
      if (reino == null) return;
      try {
         this.gravar(ordem);
         this.concluir(ordem, jogador, reino);
         jogador.sendMessage("Movimento do estoque confirmado.");
      } catch (IOException | RuntimeException erro) {
         this.avisar(erro);
      }
   }

   void retomar() {
      if (this.pendente != null) this.retomar(Bukkit.getPlayer(this.pendente.jogador()));
   }

   private void avisar(Exception erro) {
      long agora = System.currentTimeMillis();
      if (agora - this.ultimoAviso >= 30000L) {
         this.ultimoAviso = agora;
         this.plugin.getLogger().warning("Estoque manual: " + erro.getMessage());
      }
   }

   private static ItemStack copiar(ItemStack item) {
      return item == null || item.isEmpty() ? null : item.clone();
   }

   private record Fisico(Block bloco, String categoria, Plano plano) {}

   private static final class Plano {
      final ItemStack[] antes;
      final ItemStack[] itens;
      final int maximo;

      Plano(Inventory inventario) {
         this.antes = java.util.Arrays.stream(inventario.getStorageContents()).map(EstoqueManual::copiar).toArray(ItemStack[]::new);
         this.itens = java.util.Arrays.stream(this.antes).map(EstoqueManual::copiar).toArray(ItemStack[]::new);
         this.maximo = inventario.getMaxStackSize();
      }

      int inserir(ItemStack item, int quantidade) {
         int falta = quantidade;
         int limite = Math.min(this.maximo, item.getMaxStackSize());
         for (int slot = 0; slot < this.itens.length && falta > 0; slot++) {
            ItemStack pilha = this.itens[slot];
            if (pilha == null || !pilha.isSimilar(item)) continue;
            int cabe = Math.min(falta, Math.max(0, limite - pilha.getAmount()));
            pilha.setAmount(pilha.getAmount() + cabe);
            falta -= cabe;
         }
         for (int slot = 0; slot < this.itens.length && falta > 0; slot++) {
            if (this.itens[slot] != null) continue;
            int cabe = Math.min(falta, limite);
            this.itens[slot] = item.asQuantity(cabe);
            falta -= cabe;
         }
         return quantidade - falta;
      }

      void subtrair(int slot, int quantidade) {
         ItemStack pilha = this.itens[slot];
         int sobra = pilha.getAmount() - quantidade;
         this.itens[slot] = sobra == 0 ? null : pilha.asQuantity(sobra);
      }

      List<Slot> alteracoes() {
         var slots = new ArrayList<Slot>();
         for (int slot = 0; slot < this.itens.length; slot++) {
            if (!Objects.equals(this.antes[slot], this.itens[slot])) {
               slots.add(new Slot(slot, this.antes[slot], this.itens[slot]));
            }
         }
         return slots;
      }
   }
}
