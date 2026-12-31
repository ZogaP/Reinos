import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.Openable;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Husk;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Sonda de servidor. Exercita os handlers de pacotes do Paper com uma conexão em memória. */
public final class TridenteRacialHomologacao extends JavaPlugin implements Listener {
   private static final GameProfile PERFIL = new GameProfile(
      UUID.fromString("581791e4-ef42-442d-986d-fddbd465bc47"), "SondaTritao");
   private static final int X = 256;
   private static final int Y = 100;
   private static final int Z = 256;
   private ReinosPlugin reinos;
   private World mundo;
   private ServerPlayer nativo;
   private Player jogador;
   private ItemStack esperado;
   private Villager npc;
   private Husk alvo;
   private boolean atingiuEntidade;
   private String ultimoImpacto = "nenhum";
   private boolean cancelarLancamento;
   private int sequencia;

   @Override
   public void onEnable() {
      Bukkit.getPluginManager().registerEvents(this, this);
      this.depois(2, this::preparar);
   }

   private void preparar() throws Exception {
      this.reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
      this.mundo = Bukkit.getWorlds().getFirst();
      this.mundo.getChunkAt(X >> 4, Z >> 4).addPluginChunkTicket(this);
      var arquivo = this.getDataFolder().toPath().resolve("item-esperado");
      if (Files.exists(arquivo)) {
         this.esperado = ItemStack.deserializeBytes(Files.readAllBytes(arquivo));
         this.entrar();
         exigir(this.projeteis() == 1 && this.quantidadeNoInventario() == 0, "o reinício perdeu ou duplicou o projétil salvo");
         this.depois(2, () -> this.aguardarRetorno(0, "reinício limpo com projétil persistido", this::regressoesRetorno));
         return;
      }
      for (int x = X; x <= X + 10; x++) {
         for (int z = Z; z <= Z + 10; z++) {
            this.mundo.getBlockAt(x, Y - 1, z).setType(Material.STONE);
         }
      }
      this.entrar();
      this.jogador.setGameMode(org.bukkit.GameMode.SURVIVAL);
      this.jogador.setGravity(false);
      this.posicionar(0, 0, false);
      this.depois(6, this::interacoes);
   }

   private void entrar() throws Exception {
      var servidor = ((CraftServer) Bukkit.getServer()).getServer();
      var nivel = ((CraftWorld) this.mundo).getHandle();
      var cookie = CommonListenerCookie.createInitial(PERFIL, false);
      this.nativo = new ServerPlayer(servidor, nivel, PERFIL, ClientInformation.createDefault());
      servidor.getPlayerList().loadPlayerData(new NameAndId(PERFIL))
         .ifPresent(dados -> this.nativo.load(TagValueInput.create(ProblemReporter.DISCARDING, nivel.registryAccess(), dados)));
      Connection conexao = new Connection(PacketFlow.SERVERBOUND);
      conexao.channel = new EmbeddedChannel();
      this.nativo.connection = new ServerGamePacketListenerImpl(servidor, conexao, this.nativo, cookie);
      this.nativo.setPos(X + 3.5, Y, Z + 3.5);
      this.nativo.connection.resetPosition();
      nivel.addNewPlayer(this.nativo);
      servidor.getPlayerList().getPlayers().add(this.nativo);
      servidor.getPlayerList().getPlayersByUUID().put(PERFIL.id(), this.nativo);
      this.nativo.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
      this.jogador = this.nativo.getBukkitEntity();
      var participante = this.nativo;
      Bukkit.getScheduler().runTaskTimer(this, tarefa -> {
         if (this.nativo != participante || participante.isRemoved()) {
            tarefa.cancel();
         } else {
            participante.doTick();
         }
      }, 1, 1);
   }

   private void testarPoderes() {
      var perfil = reinos.armazem.jogador(jogador.getUniqueId(), jogador.getName());
      var velocidade = jogador.getVelocity();
      var alvo = mundo.spawn(jogador.getLocation().add(2, 0, 0), Husk.class);
      var fora = mundo.spawn(jogador.getLocation().add(4, 0, 4), Husk.class);
      try {
         for (Raca r : java.util.List.of(Raca.SACI, Raca.KITSUNE, Raca.VALHALLA, Raca.ARBOREO, Raca.ANANSI)) {
            perfil.raca = r;
            perfil.aventura.recargaRacial = 0;
            exigir(reinos.poderes.usar(jogador), "ativação " + r);
            exigir(perfil.aventura.recargaRacial > System.currentTimeMillis() && !reinos.poderes.usar(jogador), "recarga " + r);
            switch (r) {
               case SACI -> {
                  exigir(jogador.getVelocity().lengthSquared() > 0.5, "impulso");
                  conferirEfeito(jogador, PotionEffectType.SPEED, 100, 1);
               }
               case KITSUNE -> {
                  conferirEfeito(jogador, PotionEffectType.INVISIBILITY, 80, 0);
                  conferirEfeito(jogador, PotionEffectType.SPEED, 80, 1);
                  exigir(!jogador.getPotionEffect(PotionEffectType.SPEED).hasParticles(), "rastro da Kitsune");
               }
               case VALHALLA -> {
                  conferirEfeito(jogador, PotionEffectType.ABSORPTION, 120, 0);
                  conferirEfeito(jogador, PotionEffectType.RESISTANCE, 120, 0);
               }
               case ARBOREO -> {
                  conferirEfeito(jogador, PotionEffectType.REGENERATION, 120, 1);
                  conferirEfeito(jogador, PotionEffectType.RESISTANCE, 120, 0);
               }
               case ANANSI -> {
                  conferirEfeito(alvo, PotionEffectType.SLOWNESS, 80, 2);
                  exigir(!fora.hasPotionEffect(PotionEffectType.SLOWNESS), "teia além do raio");
               }
               default -> throw new AssertionError(r);
            }
            jogador.clearActivePotionEffects();
         }
         getLogger().info("TRIDENTE_PASS cinco poderes raciais e recargas");
      } finally {
         alvo.remove();
         fora.remove();
         jogador.setVelocity(velocidade);
         perfil.raca = Raca.TRITAO;
         perfil.aventura.recargaRacial = 0;
      }
   }

   private void conferirEfeito(org.bukkit.entity.LivingEntity alvo, PotionEffectType tipo, int ticks, int nivel) {
      var efeito = alvo.getPotionEffect(tipo);
      exigir(efeito != null && efeito.getDuration() == ticks && efeito.getAmplifier() == nivel, "efeito " + tipo);
   }

   private void interacoes() {
      this.jogador.getInventory().clear();
      this.reinos.armazem.jogador(this.jogador.getUniqueId(), this.jogador.getName()).raca = Raca.TRITAO;
      // Toda classe usa agachar + usar na primeira habilidade; o arremesso precisa conviver com ela.
      this.reinos.armazem.jogador(this.jogador.getUniqueId(), this.jogador.getName()).classe = br.reinos.modelo.Classe.GUERREIRO;
      this.jogador.addAttachment(this, "reinos.admin.habilidades", true);
      testarPoderes();
      for (int nivel = 1; nivel <= 4; nivel++) {
         exigir(this.reinos.armas.criar(Raca.TRITAO, nivel).getEnchantmentLevel(Enchantment.LOYALTY) == (nivel >= 3 ? 3 : 1),
            "Lealdade incorreta no nível " + nivel);
      }
      ItemStack antigo = this.reinos.armas.criar(Raca.TRITAO, 1);
      antigo.removeEnchantment(Enchantment.LOYALTY);
      antigo.editMeta(Damageable.class, meta -> {
         meta.setDamage(23);
         meta.displayName(net.kyori.adventure.text.Component.text("Tridente de teste"));
      });
      antigo.addUnsafeEnchantment(Enchantment.IMPALING, 2);
      antigo.editPersistentDataContainer(pdc -> pdc.set(new NamespacedKey(this, "exemplo"), PersistentDataType.STRING, "preservar"));
      this.esperado = antigo.clone();
      this.esperado.addEnchantment(Enchantment.LOYALTY, 1);
      exigir(this.esperado.equals(this.reinos.armas.atualizar(antigo)), "a atualização perdeu dados do item");
      this.jogador.getInventory().setItemInMainHand(antigo);
      var reino = new Dados.Reino("sonda-tridente", "Sonda Tridente");
      reino.racaNpc = Raca.TRITAO;
      reino.personalidade = br.reinos.regras.Mundo.Personalidade.values()[0];
      this.reinos.armazem.reinos.put(reino.id, reino);
      this.npc = this.mundo.spawn(new Location(this.mundo, X + 3.5, Y, Z + 5), Villager.class);
      this.npc.setAI(false);
      this.npc.getPersistentDataContainer().set(new NamespacedKey(this.reinos, "papel"), PersistentDataType.STRING, "rei");
      this.npc.getPersistentDataContainer().set(new NamespacedKey(this.reinos, "reino"), PersistentDataType.STRING, reino.id);
      this.nativo.connection.handleInteract(new ServerboundInteractPacket(
         this.npc.getEntityId(), InteractionHand.MAIN_HAND, new Vec3(0, 1, 0), false));
      exigir(this.jogador.getOpenInventory().getTopInventory().getSize() == 54
         && this.jogador.getOpenInventory().getTopInventory().getItem(30).getType() == Material.WRITABLE_BOOK,
         "o clique no NPC não abriu o menu de missões do REINOS");
      this.usar(InteractionHand.MAIN_HAND);
      this.soltar();
      exigir(!this.nativo.isUsingItem() && this.projeteis() == 0, "clique normal do NPC iniciou o arremesso");
      this.posicionar(180, 0, true);
      this.usar(InteractionHand.MAIN_HAND);
      exigir(!this.nativo.isUsingItem(), "interface aberta permitiu armar o tridente longe do NPC");
      this.jogador.closeInventory();
      this.posicionar(0, 0, true);
      this.jogador.getInventory().setItemInOffHand(antigo);
      this.jogador.getInventory().setItemInMainHand(null);
      this.nativo.connection.handleInteract(new ServerboundInteractPacket(
         this.npc.getEntityId(), InteractionHand.OFF_HAND, new Vec3(0, 1, 0), true));
      this.usar(InteractionHand.OFF_HAND);
      exigir(!this.nativo.isUsingItem() && this.projeteis() == 0
         && this.jogador.getOpenInventory().getTopInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING,
         "o clique alternativo do NPC armou o tridente ou reabriu a interface");
      this.npc.remove();
      this.jogador.getInventory().setItemInMainHand(antigo);
      this.jogador.getInventory().setItemInOffHand(null);
      this.posicionar(0, 0, false);
      var comerciante = this.mundo.spawn(new Location(this.mundo, X + 3.5, Y, Z + 5), Villager.class);
      comerciante.setAI(false);
      var receita = new MerchantRecipe(new ItemStack(Material.EMERALD), 10);
      receita.addIngredient(new ItemStack(Material.WHEAT, 5));
      comerciante.setRecipes(java.util.List.of(receita));
      this.nativo.connection.handleInteract(new ServerboundInteractPacket(
         comerciante.getEntityId(), InteractionHand.MAIN_HAND, new Vec3(0, 1, 0), false));
      exigir(this.jogador.getOpenInventory().getTopInventory().getType() == org.bukkit.event.inventory.InventoryType.MERCHANT
         && !this.nativo.isUsingItem(), "a negociação não abriu ou armou o tridente");
      this.jogador.closeInventory();
      comerciante.remove();
      this.getLogger().info("TRIDENTE_PASS NPC, missões, comerciante e fallback nas duas mãos");
      this.depois(2, this::blocos);
   }

   private void blocos() {
      var baú = this.mundo.getBlockAt(X + 3, Y + 1, Z + 5);
      baú.setType(Material.CHEST);
      this.usarBloco(baú.getX(), baú.getY(), baú.getZ());
      exigir(this.jogador.getOpenInventory().getTopInventory().getSize() == 27 && !this.nativo.isUsingItem(),
         "o baú não abriu ou armou o tridente");
      this.jogador.closeInventory();
      baú.setType(Material.AIR);
      var porta = this.mundo.getBlockAt(X + 3, Y, Z + 5);
      porta.setType(Material.OAK_DOOR);
      var topo = this.mundo.getBlockAt(X + 3, Y + 1, Z + 5);
      var dadosTopo = (org.bukkit.block.data.type.Door) porta.getBlockData();
      dadosTopo.setHalf(org.bukkit.block.data.Bisected.Half.TOP);
      topo.setBlockData(dadosTopo);
      this.usarBloco(topo.getX(), topo.getY(), topo.getZ());
      exigir(((Openable) porta.getBlockData()).isOpen() && !this.nativo.isUsingItem(),
         "a porta não abriu ou armou o tridente");
      topo.setType(Material.AIR);
      porta.setType(Material.AIR);
      this.getLogger().info("TRIDENTE_PASS baú e porta");
      this.depois(2, this::outrosEquipamentos);
   }

   private void outrosEquipamentos() {
      ItemStack anterior = this.jogador.getInventory().getItemInMainHand().clone();
      this.jogador.getInventory().setItemInMainHand(new ItemStack(Material.TRIDENT));
      this.usar(InteractionHand.MAIN_HAND);
      exigir(this.nativo.isUsingItem(), "o tridente vanilla perdeu o gesto padrão");
      this.jogador.clearActiveItem();
      this.jogador.getInventory().setItemInMainHand(this.reinos.armas.criar(Raca.ELFO, 1));
      this.jogador.getInventory().setItemInOffHand(new ItemStack(Material.ARROW, 8));
      this.usar(InteractionHand.MAIN_HAND);
      exigir(this.nativo.isUsingItem(), "o arco racial élfico perdeu o uso padrão");
      this.jogador.clearActiveItem();
      this.jogador.getInventory().setItemInOffHand(null);
      this.jogador.getInventory().setItemInMainHand(anterior);
      this.getLogger().info("TRIDENTE_PASS gesto padrão do tridente vanilla e arco élfico");
      this.depois(2, this::toqueRapido);
   }

   /** Agachar + usar: segurar não gasta a habilidade da classe; soltar antes da carga usa a habilidade e não arremessa. */
   private void toqueRapido() {
      var recargas = this.reinos.armazem.jogador(this.jogador.getUniqueId(), this.jogador.getName()).aventura.recargasClasse;
      this.posicionar(0, 0, true);
      this.usar(InteractionHand.MAIN_HAND);
      exigir(this.nativo.isUsingItem() && recargas.isEmpty(), "a habilidade da classe roubou o gesto de arremesso");
      this.depois(3, () -> {
         this.soltar();
         exigir(recargas.containsKey("GUERREIRO_1"), "o toque rápido não usou a habilidade da classe");
         exigir(this.projeteis() == 0 && this.quantidadeNoInventario() == 1, "o toque rápido arremessou o tridente");
         this.jogador.setVelocity(new org.bukkit.util.Vector());
         this.getLogger().info("TRIDENTE_PASS toque rápido usa a habilidade da classe e segurar prepara o arremesso");
         this.depois(2, this::cancelarLancamento); // daqui em diante, o arremesso ocorre com a habilidade em recarga
      });
   }

   private void cancelarLancamento() {
      this.posicionar(0, 0, true);
      this.cancelarLancamento = true;
      this.usar(InteractionHand.MAIN_HAND);
      exigir(this.nativo.isUsingItem(), "a carga para o cancelamento não começou");
      this.depois(14, () -> {
         this.soltar();
         exigir(!this.cancelarLancamento && this.projeteis() == 0 && this.quantidadeNoInventario() == 1,
            "ProjectileLaunchEvent cancelado perdeu ou duplicou o item");
         this.getLogger().info("TRIDENTE_PASS cancelamento de ProjectileLaunchEvent mantém um item na mão");
         this.depois(2, this::arremesso);
      });
   }

   @EventHandler
   public void aoLancar(ProjectileLaunchEvent e) {
      if (this.cancelarLancamento && e.getEntity() instanceof Trident) {
         this.cancelarLancamento = false;
         e.setCancelled(true);
      }
   }

   private void arremesso() {
      this.posicionar(0, 0, true);
      for (int y = Y; y < Y + 4; y++) {
         for (int x = X + 1; x <= X + 6; x++) {
            this.mundo.getBlockAt(x, y, Z + 8).setType(Material.STONE);
         }
      }
      this.usar(InteractionHand.MAIN_HAND);
      exigir(this.nativo.isUsingItem(), "o gesto deliberado não iniciou carga");
      this.depois(14, () -> {
         exigir(this.jogador.getActiveItemUsedTime() >= 10, "a carga do tridente não avançou com os ticks do servidor");
         this.soltar();
         exigir(this.projeteis() == 1 && this.jogador.getInventory().getItemInMainHand().isEmpty(),
            "o arremesso válido não transferiu exatamente um item ao projétil. Projéteis: " + this.projeteis()
               + ", mão: " + this.jogador.getInventory().getItemInMainHand());
         this.jogador.getInventory().setItem(1, new ItemStack(Material.IRON_INGOT, 2));
         this.jogador.getInventory().setItem(2, new ItemStack(Material.OAK_LOG, 8));
         var comando = this.reinos.getCommand("arma");
         this.reinos.armas.onCommand(this.jogador, comando, "arma", new String[]{"recuperar"});
         exigir(this.quantidadeNoInventario() == 0 && this.projeteis() == 1
            && this.jogador.getInventory().getItem(1).getAmount() == 2
            && this.jogador.getInventory().getItem(2).getAmount() == 8,
            "a recuperação recriou ou cobrou o tridente durante o voo");
         this.getLogger().info("TRIDENTE_PASS recuperação bloqueada para voo carregado");
         this.aguardarRetorno(0, "bloco e preservação de atributos, desgaste, PDC e encantamentos", this::arremessoSubmerso);
      });
   }

   private void arremessoSubmerso() {
      for (int x = X + 1; x <= X + 6; x++) {
         for (int y = Y; y < Y + 3; y++) {
            for (int z = Z + 1; z < Z + 8; z++) {
               this.mundo.getBlockAt(x, y, z).setType(Material.WATER);
            }
         }
      }
      // Um husk em cada vinte nasce filhote e fica baixo demais: o tridente passa por cima da cabeça dele.
      this.alvo = this.mundo.spawn(new Location(this.mundo, X + 3.5, Y, Z + 7), Husk.class, husk -> husk.setAdult());
      this.alvo.setAI(false);
      this.alvo.setGravity(false);
      this.jogador.getInventory().setItemInMainHand(null);
      this.jogador.getInventory().setItemInOffHand(this.esperado);
      for (int i = 0; i < this.jogador.getInventory().getStorageContents().length; i++) {
         this.jogador.getInventory().setItem(i, new ItemStack(Material.COBBLESTONE, 64));
      }
      this.posicionar(0, 0, true);
      this.depois(4, () -> {
         exigir(this.jogador.isInWater(), "o jogador não ficou submerso");
         this.usar(InteractionHand.OFF_HAND);
         exigir(this.jogador.getActiveItemHand() == org.bukkit.inventory.EquipmentSlot.OFF_HAND
            && this.nativo.isUsingItem(), "a mão secundária não iniciou a carga");
         this.depois(14, () -> {
            this.soltar();
            exigir(this.projeteis() == 1 && this.quantidadeNoInventario() == 0,
               "o arremesso submerso não transferiu exatamente um item ao projétil");
            this.depois(30, this::testarInventarioCheio);
         });
      });
   }

   @EventHandler
   public void impacto(ProjectileHitEvent e) {
      if (e.getEntity() instanceof Trident tridente) {
         this.ultimoImpacto = tridente.getLocation().toVector() + " em " + (e.getHitEntity() != null ? e.getHitEntity().getType() : e.getHitBlock() == null ? "nada" : e.getHitBlock().getType());
      }
      if (e.getEntity() instanceof Trident && this.alvo != null && this.alvo.equals(e.getHitEntity())) {
         this.atingiuEntidade = true;
      }
   }

   private void testarInventarioCheio() throws Exception {
      exigir(this.atingiuEntidade && this.projeteis() == 1 && this.quantidadeNoInventario() == 0
         && this.jogador.getInventory().firstEmpty() == -1, "impacto na entidade ou retenção com inventário cheio falhou: atingiu=" + this.atingiuEntidade
            + ", projéteis=" + this.projeteis() + ", no inventário=" + this.quantidadeNoInventario() + ", último impacto=" + this.ultimoImpacto
            + ", altura do alvo=" + this.alvo.getHeight());
      this.getLogger().info("TRIDENTE_PASS impacto submerso em entidade e retenção com inventário cheio");
      this.alvo.remove();
      ((CraftServer) Bukkit.getServer()).getServer().getPlayerList().remove(this.nativo);
      this.depois(20, () -> {
         exigir(this.projeteis() == 1, "a desconexão perdeu o tridente em voo");
         this.entrar();
         this.jogador.setGravity(false);
         exigir(this.jogador.getInventory().firstEmpty() == -1, "o inventário cheio não foi recuperado da sessão anterior");
         this.jogador.getInventory().setItem(0, null);
         this.aguardarRetorno(0, "reconexão e liberação de espaço", this::salvarDuranteArremesso);
      });
   }

   private void salvarDuranteArremesso() {
      this.jogador.getInventory().clear();
      this.jogador.getInventory().setItemInMainHand(this.esperado);
      this.posicionar(0, 0, true);
      this.usar(InteractionHand.MAIN_HAND);
      exigir(this.nativo.isUsingItem(), "arremesso para reinício não armou");
      this.depois(14, () -> {
         this.soltar();
         exigir(this.projeteis() == 1 && this.quantidadeNoInventario() == 0, "arremesso para reinício não foi persistível");
         Files.createDirectories(this.getDataFolder().toPath());
         Files.write(this.getDataFolder().toPath().resolve("item-esperado"), this.esperado.serializeAsBytes());
         this.getLogger().info("TRIDENTE_PASS preparado reinício com um projétil e nenhum tridente no jogador");
         Bukkit.shutdown();
      });
   }

   private void regressoesRetorno() throws Exception {
      Location local = new Location(this.mundo, X + 5.5, Y, Z + 5.5);
      // Simula projétil antigo ainda carregado, sem depender da trajetória da Lealdade.
      this.jogador.getInventory().clear();
      Trident preso = this.mundo.spawn(local, Trident.class, tr -> {
         tr.setShooter(this.jogador);
         tr.setItemStack(this.esperado.clone());
         tr.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.ALLOWED);
      });
      preso.setTicksLived(241);
      var comando = this.reinos.getCommand("arma");
      this.reinos.armazem.jogador(this.jogador.getUniqueId(), this.jogador.getName()).raca = Raca.TRITAO;
      var perfil = this.reinos.armazem.jogador(this.jogador.getUniqueId(), this.jogador.getName());
      perfil.classe = br.reinos.modelo.Classe.GUERREIRO;
      perfil.armaRecebida = true;
      this.jogador.setGameMode(org.bukkit.GameMode.SURVIVAL);
      this.reinos.armas.onCommand(this.jogador, comando, "arma", new String[]{"recuperar"});
      exigir(!preso.isValid() && this.quantidadeNoInventario() == 1, "resgate do projétil preso alterou ou perdeu a arma");
      this.reinos.armas.onCommand(this.jogador, comando, "arma", new String[]{"recuperar"});
      exigir(this.quantidadeNoInventario() == 1, "resgate duplicou a arma");

      var vila = new Dados.Reino("teste-piso", "Teste piso");
      vila.dono = this.jogador.getUniqueId();
      vila.mundo = this.mundo.getName();
      vila.x = X + 7; vila.y = Y; vila.z = Z + 7;
      this.reinos.armazem.reinos.put(vila.id, vila);
      for (int dy = -3; dy <= 2; dy++) {
         this.mundo.getBlockAt(X + 7, Y + dy, Z + 7).setType(
            dy < -1 ? Material.WATER : dy == -1 ? Material.STONE : Material.AIR, false);
      }
      Location centro = new Location(this.mundo, X + 7.5, Y, Z + 7.5);
      exigir(this.reinos.vida.pontoNoCentro(vila, centro).getBlockY() == Y,
         "o ponto de reunião atravessou o piso da cúpula");

      var moradores = new java.util.ArrayList<Villager>();
      for (int i = 0; i < 3; i++) {
         final int indice = i;
         moradores.add(this.mundo.spawn(centro.clone().subtract(0, 2, 0), Villager.class, v -> {
            v.getPersistentDataContainer().set(this.reinos.vida.kReino, PersistentDataType.STRING, vila.id);
            v.getPersistentDataContainer().set(this.reinos.vida.kPapel, PersistentDataType.STRING, "cidadao");
            v.getPersistentDataContainer().set(this.reinos.vida.kIndice, PersistentDataType.INTEGER, indice);
         }));
      }
      var chaveCarga = new NamespacedKey(this.reinos, "carga_colheita");
      var chaveSequencia = new NamespacedKey(this.reinos, "carga_colheita_sequencia");
      moradores.get(0).getPersistentDataContainer().set(chaveCarga, PersistentDataType.INTEGER, 2);
      moradores.get(0).getPersistentDataContainer().set(chaveSequencia, PersistentDataType.LONG, 123L);
      exigir(this.reinos.vida.reunirNoCentro(vila) == 3, "reunião não recuperou os três moradores");
      exigir(moradores.stream().allMatch(v -> v.isValid() && v.getLocation().getY() >= Y),
         "moradores recriados ou mantidos abaixo do piso");
      exigir(moradores.stream().map(v -> v.getLocation().toBlockLocation()).distinct().count() == 3,
         "moradores reunidos no mesmo bloco");
      exigir(moradores.get(0).getPersistentDataContainer().getOrDefault(chaveCarga, PersistentDataType.INTEGER, 0) == 2
         && moradores.get(0).getPersistentDataContainer().getOrDefault(chaveSequencia, PersistentDataType.LONG, 0L) == 123L,
         "reunião alterou a carga ou seu recibo");
      // Obra já paga: reproduz a vistoria física sem cobrar novamente.
      this.reinos.getConfig().set("cidadaos.fisicos-maximo", 3);
      this.reinos.getConfig().set("cidadaos.rotina", "desligada");
      this.reinos.getConfig().set("evolucao.exigir-construcoes", false);
      vila.nivel = 2;
      vila.lealdade = 95;
      vila.aldeiaReal = true;
      vila.estoque.putAll(br.reinos.regras.Regras.recursosParaNivel(3));
      exigir(br.reinos.regras.Ampliacao.iniciar(vila), "pagamento inicial da obra");
      var saldo = java.util.Map.copyOf(vila.estoque);
      var exame = new br.reinos.servico.Evolucao.Exame();
      var portas = exame.getClass().getDeclaredField("portasDeCasa");
      portas.setAccessible(true);
      @SuppressWarnings("unchecked") var locais = (java.util.List<int[]>) portas.get(exame);
      locais.add(new int[]{vila.x, vila.y, vila.z});
      var exames = this.reinos.evolucao.getClass().getDeclaredField("exames");
      exames.setAccessible(true);
      @SuppressWarnings("unchecked") var mapa = (java.util.Map<String, br.reinos.servico.Evolucao.Exame>) exames.get(this.reinos.evolucao);
      mapa.put(vila.id, exame);
      this.reinos.materiais.tique();
      exigir(vila.ampliacaoProgresso > 0 && vila.estoque.equals(saldo), "obra paga não avançou ou cobrou novamente: " + this.reinos.materiais.estado(vila));
      exigir(moradores.get(0).getPersistentDataContainer().getOrDefault(chaveCarga, PersistentDataType.INTEGER, 0) == 2,
         "vistoria consumiu a carga que ainda não chegou ao estoque");
      this.getLogger().info("TRIDENTE_PASS obra tritã física com estoque intacto");
      moradores.forEach(Villager::remove);
      this.reinos.armazem.reinos.remove(vila.id);

      // O PDC sobreviveu, mas o mapa volátil de chefes não contém esta entidade.
      var chefe = this.mundo.spawn(local, org.bukkit.entity.Drowned.class);
      chefe.getPersistentDataContainer().set(this.reinos.chefes.kChefe, PersistentDataType.STRING, "leviata_atlante");
      chefe.setHealth(0);
      this.depois(2, () -> {
         long trofeus = this.mundo.getEntitiesByClass(org.bukkit.entity.Item.class).stream()
            .map(org.bukkit.entity.Item::getItemStack)
            .filter(it -> it.getType() == Material.HEART_OF_THE_SEA && this.reinos.chefes.ehTrofeuChefe(it))
            .mapToInt(ItemStack::getAmount).sum();
         exigir(trofeus == 1, "esperava exatamente um troféu de Leviatã sem registro volátil, recebeu " + trofeus);
         this.getLogger().info("TRIDENTE_PASS resgate sem duplicação, reunião e troféu após perda do registro volátil");
         this.jogador.getInventory().clear();
         var chefe2 = this.mundo.spawn(local, org.bukkit.entity.Drowned.class);
         chefe2.getPersistentDataContainer().set(this.reinos.chefes.kChefe, PersistentDataType.STRING, "leviata_atlante");
         chefe2.getPersistentDataContainer().set(new NamespacedKey(this.reinos, "chefe_contribuicoes"),
            PersistentDataType.STRING, this.jogador.getUniqueId() + ":10.0");
         chefe2.setHealth(0);
         this.depois(2, () -> {
            exigir(Arrays.stream(this.jogador.getInventory().getContents())
               .filter(it -> it != null && this.reinos.chefes.ehTrofeuChefe(it)).count() == 1,
               "troféu não entregue ao participante recuperado");
            this.getLogger().info("TRIDENTE_PASS troféu direto de contribuição persistida");
            this.testarRetornoSemLealdade();
         });
      });
   }

   private Trident projetilSemLealdade(Location local) {
      ItemStack semLealdade = this.esperado.clone();
      semLealdade.removeEnchantment(Enchantment.LOYALTY);
      return this.mundo.spawn(local, Trident.class, tr -> {
         tr.setShooter(this.jogador);
         tr.setItemStack(semLealdade);
         tr.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.ALLOWED);
         tr.setGravity(false);
      });
   }

   private void testarRetornoSemLealdade() {
      this.jogador.getInventory().clear();
      var local = new Location(this.mundo, X + 5.5, Y + 4, Z + 5.5);
      Trident tr = this.projetilSemLealdade(local);
      tr.setTicksLived(241);
      for (int i = 0; i < this.jogador.getInventory().getStorageContents().length; i++) {
         this.jogador.getInventory().setItem(i, new ItemStack(Material.COBBLESTONE, 64));
      }
      this.depois(45, () -> {
         exigir(tr.isValid() && this.quantidadeNoInventario() == 0, "retorno automático com inventário cheio perdeu o original");
         this.jogador.getInventory().setItem(0, null);
         this.aguardarRetorno(0, "fallback periódico sem Lealdade", this::testarVazio);
      });
   }

   private void testarVazio() {
      this.jogador.getInventory().clear();
      var local = new Location(this.mundo, X + 5.5, Y + 4, Z + 5.5);
      Trident tr = this.projetilSemLealdade(local);
      // Sem o relógio de 200 tiques: simula queda na borda do mundo depois de descobrir o projétil.
      this.depois(45, () -> {
         exigir(tr.isValid() && this.quantidadeNoInventario() == 0, "projétil retornou prematuramente");
         var baixo = new Location(this.mundo, X + 5.5, this.mundo.getMinHeight() + 2.0, Z + 5.5);
         for (int y = this.mundo.getMinHeight(); y <= this.mundo.getMinHeight() + 6; y++) {
            this.mundo.getBlockAt(baixo.getBlockX(), y, baixo.getBlockZ()).setType(Material.AIR, false);
         }
         for (int i = 0; i < this.jogador.getInventory().getStorageContents().length; i++) {
            this.jogador.getInventory().setItem(i, new ItemStack(Material.COBBLESTONE, 64));
         }
         exigir(tr.teleport(baixo), "não foi possível posicionar projétil no vazio de teste");
         tr.setGravity(true);
         tr.setVelocity(new org.bukkit.util.Vector(0, -1, 0));
         this.depois(10, () -> {
            exigir(tr.isValid() && tr.getPersistentDataContainer().has(new NamespacedKey(this.reinos, "tridente_emergencia"),
               PersistentDataType.BYTE), "retenção emergencial falhou com inventário cheio");
            exigir(this.quantidadeNoInventario() == 0 && tr.getLocation().getY() >= this.mundo.getMinHeight(),
               "projétil entrou no vazio ou foi duplicado");
            this.jogador.getInventory().setItem(0, null);
            this.aguardarRetorno(0, "proteção emergencial do vazio antes de 200 tiques", () -> Bukkit.shutdown());
         });
      });
   }

   private long quantidadeNoInventario() {
      return Arrays.stream(this.jogador.getInventory().getContents()).filter(this.esperado::equals).count();
   }

   private void aguardarRetorno(int espera, String cenario, Etapa proxima) throws Exception {
      if (this.projeteis() > 0 && espera < 100) {
         this.depois(2, () -> this.aguardarRetorno(espera + 2, cenario, proxima));
         return;
      }
      exigir(this.projeteis() == 0 && this.quantidadeNoInventario() == 1,
         "retorno perdeu, duplicou ou alterou o tridente em " + cenario);
      this.getLogger().info("TRIDENTE_PASS retorno real: " + cenario);
      proxima.executar();
   }

   private int projeteis() {
      return this.mundo.getEntitiesByClass(Trident.class).size();
   }

   private void posicionar(float yaw, float pitch, boolean agachar) {
      this.nativo.absSnapRotationTo(yaw, pitch);
      this.nativo.setShiftKeyDown(agachar);
   }

   private void usar(InteractionHand mao) {
      this.nativo.connection.handleUseItem(new ServerboundUseItemPacket(
         mao, ++this.sequencia, this.nativo.getYRot(), this.nativo.getXRot()));
   }

   private void usarBloco(int x, int y, int z) {
      this.nativo.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND,
         new BlockHitResult(new Vec3(x + 0.5, y + 0.5, z), Direction.NORTH, new BlockPos(x, y, z), false), ++this.sequencia));
   }

   private void soltar() {
      this.nativo.connection.handlePlayerAction(new ServerboundPlayerActionPacket(
         ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
   }

   private void depois(long ticks, Etapa etapa) {
      Bukkit.getScheduler().runTaskLater(this, () -> {
         try {
            etapa.executar();
         } catch (Throwable erro) {
            this.getLogger().log(java.util.logging.Level.SEVERE, "TRIDENTE_FAIL", erro);
            Bukkit.shutdown();
         }
      }, ticks);
   }

   private static void exigir(boolean sucesso, String mensagem) {
      if (!sucesso) {
         throw new AssertionError(mensagem);
      }
   }

   @FunctionalInterface
   private interface Etapa {
      void executar() throws Exception;
   }
}
