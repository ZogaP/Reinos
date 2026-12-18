package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.menu.Menus;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Sistema 1 — Mascotes / Companheiros de Aventura (/pet):
 *  - 5 Companheiros adotáveis com coroas (nunca morrem de verdade — se caírem, descansam 60s e voltam!).
 *  - Sobem de nível (1..10) junto com você, concedem bônus reais e abrem uma Mochila Portátil (/pet mochila)!
 */
public final class Pets implements Listener, CommandExecutor, TabCompleter {

    public enum TipoPet {
        LOBO("lobo", "Lobo Sombrio", "🐺", EntityType.WOLF, Material.BONE, 250,
                "+5% dano corpo a corpo (sobe com nível) e ajuda contra monstros!"),
        RAPOSA("raposa", "Raposa da Sorte", "🦊", EntityType.FOX, Material.SWEET_BERRIES, 300,
                "Aura de Sorte e +15% coroas extras ao abater monstros!"),
        AXOLOTE("axolote", "Axolote Real", "🦎", EntityType.AXOLOTL, Material.AXOLOTL_BUCKET, 300,
                "Respiração Aquática e Regeneração I automática na água!"),
        GOLEM("golem", "Golem de Minério", "🤖", EntityType.ALLAY, Material.IRON_BLOCK, 400,
                "Pressa I e Visão Noturna automática em cavernas (abaixo de Y=50)!"),
        DRAGAO("dragao", "Dragãozinho de Brasa", "🔥", EntityType.ALLAY, Material.BLAZE_POWDER, 450,
                "Resistência ao Fogo constante e incendeia inimigos próximos!");

        public final String chave;
        public final String nome;
        public final String iconeTxt;
        public final EntityType tipo;
        public final Material icone;
        public final int preco;
        public final String desc;

        TipoPet(String chave, String nome, String iconeTxt, EntityType tipo, Material icone, int preco, String desc) {
            this.chave = chave;
            this.nome = nome;
            this.iconeTxt = iconeTxt;
            this.tipo = tipo;
            this.icone = icone;
            this.preco = preco;
            this.desc = desc;
        }

        public static TipoPet porChave(String s) {
            if (s == null) return null;
            for (TipoPet t : values()) if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) return t;
            return null;
        }
    }

    public static final class DadosPet {
        public final EnumSet<TipoPet> desbloqueados = EnumSet.noneOf(TipoPet.class);
        public TipoPet ativo;
        public int xp;
        public ItemStack[] mochila = new ItemStack[18];
    }

    private static final class HolderMenu implements InventoryHolder {
        Inventory inv;
        @Override public Inventory getInventory() { return inv; }
    }

    private static final class HolderMochila implements InventoryHolder {
        final UUID dono;
        Inventory inv;
        HolderMochila(UUID dono) { this.dono = dono; }
        @Override public Inventory getInventory() { return inv; }
    }

    private final ReinosPlugin p;
    private final File arquivo;
    public final NamespacedKey kPet;
    private final Map<UUID, DadosPet> dados = new HashMap<>();
    private final Map<UUID, UUID> entidadeAtiva = new HashMap<>(); // jogador -> entidade
    private final Map<UUID, Long> descansoAte = new HashMap<>();

    public Pets(ReinosPlugin p) {
        this.p = p;
        this.arquivo = new File(p.getDataFolder(), "pets.yml");
        this.kPet = new NamespacedKey(p, "pet_dono");
    }

    public void iniciar() {
        carregar();
        Bukkit.getPluginManager().registerEvents(this, p);
        Bukkit.getScheduler().runTaskTimer(p, this::tique, 40L, 40L);
    }

    public static int nivelDeXp(int xp) {
        int n = 1;
        while (n < 10 && xp >= n * n * 60) n++;
        return n;
    }

    public DadosPet de(UUID u) {
        return dados.computeIfAbsent(u, k -> new DadosPet());
    }

    private void invocarEntidade(Player dono, TipoPet tipo) {
        dispensarEntidade(dono.getUniqueId());
        DadosPet dp = de(dono.getUniqueId());
        int nv = nivelDeXp(dp.xp);
        Location loc = dono.getLocation().add(1.2, 0.3, 1.2);
        LivingEntity e = (LivingEntity) dono.getWorld().spawnEntity(loc, tipo.tipo);
        e.customName(Component.text(tipo.iconeTxt + " " + tipo.nome + " de " + dono.getName() + " [Nv." + nv + "]", NamedTextColor.GOLD));
        e.setCustomNameVisible(true);
        e.setRemoveWhenFarAway(false);
        e.setPersistent(false);
        e.getPersistentDataContainer().set(kPet, PersistentDataType.STRING, dono.getUniqueId().toString());
        var sc = e.getAttribute(Attribute.SCALE);
        if (sc != null) sc.setBaseValue(tipo == TipoPet.GOLEM || tipo == TipoPet.DRAGAO ? 0.75 : 0.85);
        if (e instanceof Tameable t) {
            t.setOwner(dono);
            t.setTamed(true);
        }
        entidadeAtiva.put(dono.getUniqueId(), e.getUniqueId());
    }

    public void dispensarEntidade(UUID donoId) {
        UUID eid = entidadeAtiva.remove(donoId);
        if (eid != null) {
            Entity en = Bukkit.getEntity(eid);
            if (en != null) en.remove();
        }
    }

    private void ganharXp(Player pl, int qtd) {
        DadosPet dp = dados.get(pl.getUniqueId());
        if (dp == null || dp.ativo == null) return;
        int antes = nivelDeXp(dp.xp);
        dp.xp += qtd;
        int depois = nivelDeXp(dp.xp);
        if (depois > antes) {
            pl.sendMessage(Component.text(dp.ativo.iconeTxt + " Seu pet " + dp.ativo.nome
                    + " subiu para o Nível " + depois + "!", NamedTextColor.GOLD));
            if (depois == 5) {
                pl.sendMessage(Component.text("🎒 Mochila do Pet expandida para 18 slots (/pet mochila)!", NamedTextColor.GREEN));
            }
            UUID eid = entidadeAtiva.get(pl.getUniqueId());
            if (eid != null && Bukkit.getEntity(eid) instanceof LivingEntity le) {
                le.customName(Component.text(dp.ativo.iconeTxt + " " + dp.ativo.nome + " de " + pl.getName() + " [Nv." + depois + "]", NamedTextColor.GOLD));
            }
        }
    }

    private void tique() {
        long agora = System.currentTimeMillis();
        for (Player pl : Bukkit.getOnlinePlayers()) {
            DadosPet dp = dados.get(pl.getUniqueId());
            if (dp == null || dp.ativo == null) continue;
            if (pl.getGameMode() == GameMode.SPECTATOR || pl.isDead()) {
                dispensarEntidade(pl.getUniqueId());
                continue;
            }
            if (descansoAte.getOrDefault(pl.getUniqueId(), 0L) > agora) continue;

            UUID eid = entidadeAtiva.get(pl.getUniqueId());
            Entity en = eid == null ? null : Bukkit.getEntity(eid);
            if (!(en instanceof LivingEntity pet) || !pet.isValid() || pet.isDead()) {
                invocarEntidade(pl, dp.ativo);
                continue;
            }
            // Segue o dono suavemente
            if (!pet.getWorld().equals(pl.getWorld()) || pet.getLocation().distanceSquared(pl.getLocation()) > 18 * 18) {
                pet.teleport(pl.getLocation().add(1.0, 0.3, 1.0));
            } else if (pet instanceof Mob m && pet.getLocation().distanceSquared(pl.getLocation()) > 12) {
                m.getPathfinder().moveTo(pl.getLocation(), 1.25);
            }

            // Aplica passivas do pet ativo!
            switch (dp.ativo) {
                case RAPOSA -> pl.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 80, 0, true, false, false));
                case AXOLOTE -> {
                    pl.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 80, 0, true, false, false));
                    if (pl.isInWater()) pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
                }
                case GOLEM -> {
                    pl.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 80, 0, true, false, false));
                    if (pl.getLocation().getBlockY() < 50) {
                        pl.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 0, true, false, false));
                    }
                }
                case DRAGAO -> {
                    pl.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 80, 0, true, false, false));
                    for (Entity perto : pet.getNearbyEntities(5, 4, 5)) {
                        if (perto instanceof Monster m && m.getFireTicks() <= 0) {
                            m.setFireTicks(60);
                            break;
                        }
                    }
                }
                case LOBO -> {}
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void danoComPet(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player pl) {
            DadosPet dp = dados.get(pl.getUniqueId());
            if (dp != null && dp.ativo == TipoPet.LOBO && entidadeAtiva.containsKey(pl.getUniqueId())) {
                int nv = nivelDeXp(dp.xp);
                e.setDamage(e.getDamage() * (1.0 + 0.04 + nv * 0.008));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void petNuncaMorre(EntityDamageEvent e) {
        String donoStr = e.getEntity().getPersistentDataContainer().get(kPet, PersistentDataType.STRING);
        if (donoStr == null || !(e.getEntity() instanceof LivingEntity le)) return;
        if (e.getFinalDamage() >= le.getHealth()) {
            e.setCancelled(true);
            try {
                UUID u = UUID.fromString(donoStr);
                dispensarEntidade(u);
                descansoAte.put(u, System.currentTimeMillis() + 60_000L);
                Player pl = Bukkit.getPlayer(u);
                if (pl != null) pl.sendMessage(Component.text("🐾 Seu pet ficou cansado e voltou a descansar (retorna em 60s)!", NamedTextColor.YELLOW));
            } catch (Exception ignored) {}
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void xpAbate(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null || !(e.getEntity() instanceof Monster)) return;
        DadosPet dp = dados.get(killer.getUniqueId());
        if (dp == null || dp.ativo == null) return;
        ganharXp(killer, 8);
        if (dp.ativo == TipoPet.RAPOSA) {
            Dados.Jogador j = p.armazem.jogador(killer.getUniqueId(), killer.getName());
            j.coroas += 3;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void xpMinerar(BlockBreakEvent e) {
        if (e.getPlayer().getGameMode() == GameMode.SURVIVAL && e.getBlock().getType().name().endsWith("_ORE")) {
            ganharXp(e.getPlayer(), 4);
        }
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) {
        dispensarEntidade(e.getPlayer().getUniqueId());
        salvar();
    }

    // ------------------------------------------------------------------ Mochila do Pet & GUI /pet

    public void abrirMochila(Player pl) {
        DadosPet dp = de(pl.getUniqueId());
        if (dp.desbloqueados.isEmpty()) {
            pl.sendMessage(Component.text("Adote um pet primeiro em /pet para liberar a Mochila!", NamedTextColor.RED));
            return;
        }
        int slots = nivelDeXp(dp.xp) >= 5 ? 18 : 9;
        HolderMochila h = new HolderMochila(pl.getUniqueId());
        Inventory inv = Bukkit.createInventory(h, slots, Component.text("🎒 Mochila do Pet (" + slots + " slots)"));
        h.inv = inv;
        for (int i = 0; i < slots; i++) {
            if (dp.mochila[i] != null) inv.setItem(i, dp.mochila[i].clone());
        }
        pl.openInventory(inv);
    }

    @EventHandler
    public void fecharMochila(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof HolderMochila h)) return;
        DadosPet dp = de(h.dono);
        int max = Math.min(dp.mochila.length, e.getInventory().getSize());
        for (int i = 0; i < max; i++) {
            ItemStack it = e.getInventory().getItem(i);
            dp.mochila[i] = (it == null || it.getType().isAir()) ? null : it.clone();
        }
        salvar();
    }

    public void abrirMenu(Player pl) {
        DadosPet dp = de(pl.getUniqueId());
        int nv = nivelDeXp(dp.xp);
        HolderMenu h = new HolderMenu();
        Inventory inv = Bukkit.createInventory(h, 27, Menus.titulo(Menus.TALENTOS, "Mascotes · Nível " + nv));
        h.inv = inv;

        int[] slots = {10, 11, 12, 14, 15};
        TipoPet[] vals = TipoPet.values();
        for (int i = 0; i < vals.length; i++) {
            TipoPet t = vals[i];
            boolean tem = dp.desbloqueados.contains(t);
            boolean ativo = dp.ativo == t;
            List<String> lore = new ArrayList<>();
            lore.add(t.desc);
            lore.add("");
            if (ativo) lore.add("✔ ATIVO AGORA (clique para guardar)");
            else if (tem) lore.add("▶ Clique para chamar este pet!");
            else lore.add("💰 Preço para adotar: " + t.preco + " coroas");

            ItemStack it = new ItemStack(t.icone);
            it.setData(DataComponentTypes.ITEM_NAME, Component.text(t.iconeTxt + " " + t.nome, ativo ? NamedTextColor.GREEN : NamedTextColor.GOLD));
            it.setData(DataComponentTypes.LORE, ItemLore.lore(lore.stream()
                    .map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList()));
            if (ativo) it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
            inv.setItem(slots[i], it);
        }

        ItemStack moc = new ItemStack(Material.CHEST);
        moc.setData(DataComponentTypes.ITEM_NAME, Component.text("🎒 Mochila do Pet", NamedTextColor.AQUA));
        moc.setData(DataComponentTypes.LORE, ItemLore.lore(List.of(
                Component.text("Slots disponíveis: " + (nv >= 5 ? "18" : "9 (18 no Nv. 5!)"), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("▶ Clique para abrir!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
        )));
        inv.setItem(22, moc);
        pl.openInventory(inv);
    }

    @EventHandler
    public void clicarMenu(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof HolderMenu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player pl)) return;
        int slot = e.getRawSlot();
        if (slot == 22) { abrirMochila(pl); return; }
        int[] slots = {10, 11, 12, 14, 15};
        int idx = -1;
        for (int i = 0; i < slots.length; i++) if (slots[i] == slot) { idx = i; break; }
        if (idx < 0) return;

        TipoPet t = TipoPet.values()[idx];
        DadosPet dp = de(pl.getUniqueId());
        if (dp.desbloqueados.contains(t)) {
            if (dp.ativo == t) {
                dp.ativo = null;
                dispensarEntidade(pl.getUniqueId());
                pl.sendMessage(Component.text("🐾 " + t.nome + " guardado.", NamedTextColor.YELLOW));
            } else {
                dp.ativo = t;
                invocarEntidade(pl, t);
                pl.sendMessage(Component.text(t.iconeTxt + " " + t.nome + " chamado para sua aventura!", NamedTextColor.GREEN));
            }
            salvar();
            abrirMenu(pl);
            return;
        }
        Dados.Jogador j = p.armazem.jogador(pl.getUniqueId(), pl.getName());
        if (j.coroas < t.preco) {
            pl.sendMessage(Component.text("Faltam coroas! Precisa de " + t.preco + ".", NamedTextColor.RED));
            return;
        }
        j.coroas -= t.preco;
        p.armazem.salvar();
        dp.desbloqueados.add(t);
        dp.ativo = t;
        invocarEntidade(pl, t);
        salvar();
        pl.sendMessage(Component.text(t.iconeTxt + " Você adotou " + t.nome + "! Ele te acompanha e nunca morre de verdade!", NamedTextColor.GOLD));
        pl.playSound(pl.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
        abrirMenu(pl);
    }

    @EventHandler public void arrastarMenu(InventoryDragEvent e) { if (e.getView().getTopInventory().getHolder() instanceof HolderMenu) e.setCancelled(true); }

    // ------------------------------------------------------------------ persistência

    private void carregar() {
        dados.clear();
        if (!arquivo.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(arquivo);
        for (String uStr : y.getKeys(false)) {
            try {
                UUID u = UUID.fromString(uStr);
                ConfigurationSection s = y.getConfigurationSection(uStr);
                if (s == null) continue;
                DadosPet dp = new DadosPet();
                dp.xp = s.getInt("xp", 0);
                dp.ativo = TipoPet.porChave(s.getString("ativo"));
                for (String k : s.getStringList("desbloqueados")) {
                    TipoPet t = TipoPet.porChave(k);
                    if (t != null) dp.desbloqueados.add(t);
                }
                ConfigurationSection ms = s.getConfigurationSection("mochila");
                if (ms != null) {
                    for (String idx : ms.getKeys(false)) {
                        int i = Integer.parseInt(idx);
                        if (i >= 0 && i < dp.mochila.length) dp.mochila[i] = ms.getItemStack(idx);
                    }
                }
                dados.put(u, dp);
            } catch (Exception ignored) {}
        }
    }

    public void salvar() {
        YamlConfiguration y = new YamlConfiguration();
        for (var e : dados.entrySet()) {
            String k = e.getKey().toString() + ".";
            DadosPet dp = e.getValue();
            y.set(k + "xp", dp.xp);
            y.set(k + "ativo", dp.ativo == null ? null : dp.ativo.chave);
            y.set(k + "desbloqueados", dp.desbloqueados.stream().map(t -> t.chave).toList());
            for (int i = 0; i < dp.mochila.length; i++) {
                if (dp.mochila[i] != null) y.set(k + "mochila." + i, dp.mochila[i]);
            }
        }
        try { y.save(arquivo); } catch (IOException ignored) {}
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (!(s instanceof Player pl)) { s.sendMessage("Use dentro do jogo."); return true; }
        if (args.length >= 1 && args[0].equalsIgnoreCase("mochila")) { abrirMochila(pl); return true; }
        if (args.length >= 1 && args[0].equalsIgnoreCase("guardar")) {
            de(pl.getUniqueId()).ativo = null;
            dispensarEntidade(pl.getUniqueId());
            salvar();
            pl.sendMessage(Component.text("🐾 Pet guardado.", NamedTextColor.YELLOW));
            return true;
        }
        abrirMenu(pl);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
        return args.length == 1 ? List.of("mochila", "guardar") : List.of();
    }
}
