package br.reinos.servico;
import br.reinos.ReinosPlugin;
import br.reinos.modelo.*;
import java.util.*;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;

public final class ArmasRaciais implements Listener,CommandExecutor {
    /** Uma arma racial nos três tiers. dano = dano total por golpe (ou do projétil/magia), igual à escala vanilla. Todas inquebráveis. */
    public record Arma(String[] nomes,String[] materiais,double[] dano,double[] velocidade,double alcance,String[] efeitos){
        public String nome(){return nomes[0];}
        public String material(){return materiais[0];}
        public String nome(int t){return nomes[t-1];}
        public String material(int t){return materiais[t-1];}
        public double dano(int t){return dano[t-1];}
        public double velocidade(int t){return velocidade[t-1];}
        public String efeito(int t){return efeitos[t-1];}
        public boolean corpoACorpo(){return velocidade[0]>0;}
    }
    private static String[] s(String... v){return v;}
    private static double[] d(double... v){return v;}
    public static final int VERSAO=2;
    public static Arma perfil(Raca r){return switch(r){
        case HUMANO->new Arma(s("Espada Longa de Milícia","Espada Real de Aço","Lâmina Soberana dos Reinos"),s("IRON_SWORD","IRON_SWORD","DIAMOND_SWORD"),d(7.5,10,14),d(1.6,1.7,1.8),0,
            s("+15% de XP ao abater","+25% de XP e +20% de dano contra monstros","+25% de XP e dano contra monstros; Força I e Resistência I ao abater"));
        case ANAO->new Arma(s("Picareta-Martelo de Forja","Martelo de Guerra Rúnico","Quebra-Montanhas de Oricalco"),s("DIAMOND_PICKAXE","NETHERITE_PICKAXE","NETHERITE_PICKAXE"),d(8.5,11.5,15.5),d(1.15,1.2,1.25),0,
            s("Minera como diamante","Minera como netherite; golpe com repulsão","Minera 3x3 (agache para 1 bloco); atordoa escudos"));
        case GNOMO->new Arma(s("Picareta-Adaga de Garimpo","Pico de Cristal Polido","Sonda Estelar de Ametista"),s("IRON_PICKAXE","DIAMOND_PICKAXE","NETHERITE_PICKAXE"),d(6.5,8.5,11.5),d(2.1,2.2,2.3),0,
            s("Dobra a chance do Olho de Joalheiro","Olho de Joalheiro dobrado; Fortuna II natural","Brilha perto de minérios; golpes lançam estilhaços de ametista"));
        case GOBLIN->new Arma(s("Faca Dentada de Sucata","Cutelo Enferrujado dos Pântanos","Estripadora da Ganância"),s("IRON_SWORD","IRON_SWORD","DIAMOND_SWORD"),d(6,8,11),d(2.3,2.4,2.5),0,
            s("25% de chance de Veneno I","40% de Veneno I; Saque I natural","Rouba pepitas/esmeraldas ao bater; 40% de Veneno II"));
        case ELFO->new Arma(s("Arco Curto de Madeira Viva","Arco Longo de Mithril","Arco Astral da Floresta Antiga"),s("BOW","BOW","BOW"),d(8,11.5,15.5),d(0,0,0),0,
            s("Flecha sem queda; Velocidade I segurando o arco","Linha reta; perfura 1 alvo","Flechas infinitas; rajada de vento no impacto"));
        case ELFO_SOMBRIO->new Arma(s("Adaga de Obsidiana Lascada","Lâmina Crepuscular","Presa do Abismo Subterrâneo"),s("STONE_SWORD","IRON_SWORD","NETHERITE_SWORD"),d(6,8,11),d(2.4,2.5,2.6),0,
            s("Crítico 1.6x pelas costas","Crítico 1.8x pelas costas ou no escuro + Cegueira","Crítico 2.2x; abater reseta o Manto Sombrio"));
        case FADA->new Arma(s("Varinha de Pólen Estelar","Cetro das Flores Silvestres","Cajado da Rainha Feérica"),s("BLAZE_ROD","BLAZE_ROD","BLAZE_ROD"),d(7,10,14),d(0,0,0),0,
            s("Botão direito: disparo mágico (recarga 1.2s)","Disparo teleguiado; cura aliados do reino por perto","3 esferas de luz; acertar adianta a recarga do poder"));
        case ORC->new Arma(s("Machado de Guerra Serrilhado","Machado Duplo de Ferro Negro","Devastador de Clãs"),s("IRON_AXE","IRON_AXE","NETHERITE_AXE"),d(9.5,12.5,16.5),d(1.05,1.1,1.15),0,
            s("Quebra escudos","Quebra escudos; dano em cone + sangramento","Cone + sangramento; cada abate estende a Fúria Orc"));
        case MEIO_GIGANTE->new Arma(s("Clava de Tronco Reforçado","Malho de Granito Maciço","Pilar dos Titãs"),s("WOODEN_AXE","STONE_AXE","NETHERITE_AXE"),d(10.5,13.5,17.5),d(.85,.9,.95),.5,
            s("Lentidão I no alvo","Onda de choque em área","Onda de choque que arremessa inimigos para o alto"));
        case DRACONIANO->new Arma(s("Cimitarra de Escama Quente","Alabarda de Magma","Lâmina do Sopro Ancestral"),s("IRON_SWORD","IRON_SWORD","NETHERITE_SWORD"),d(7.5,10.5,14.5),d(1.6,1.55,1.65),0,
            s("Incendeia por 3s","+1.5 de alcance; incendeia por 5s","+1.5 de alcance; ondas de fogo; regenera no calor"));
        case MORTO_VIVO->new Arma(s("Foice Enferrujada das Criptas","Foice de Osso Negro","Ceifadora das Almas Perdidas"),s("STONE_HOE","IRON_HOE","NETHERITE_HOE"),d(7.5,10,13.5),d(1.55,1.6,1.7),.2,
            s("Cura 1 coração por abate","Varredura ampla; cura 1.5 coração por abate","Varredura; Wither ao bater; abates podem erguer um esqueleto aliado"));
        case TRITAO->new Arma(s("Arpão de Coral e Sílex","Lança de Prismarinho","Tridente do Abismo Oceânico"),s("TRIDENT","TRIDENT","TRIDENT"),d(7.5,10,14),d(1.5,1.6,1.7),1.5,
            s("+1.5 de alcance; +2.5 de dano na água","Arremessável com retorno imediato (Lealdade III)","Raios na água/chuva; impulso aquático"));
        case LICANTROPO->new Arma(s("Garras de Ferro Bruto","Garras de Aço Lunar","Presas da Lua Cheia"),s("IRON_SWORD","IRON_SWORD","NETHERITE_SWORD"),d(6.5,8.5,11.5),d(2.2,2.3,2.4),0,
            s("+2 de dano à noite","+3 de dano à noite; sangramento","+3 à noite, +5 na forma de fera; rouba 15% como vida"));
        case VAMPIRO->new Arma(s("Florete Carmesim","Sabre de Sangue","Lâmina de Nosferatu"),s("IRON_SWORD","IRON_SWORD","NETHERITE_SWORD"),d(6.5,9,12.5),d(2.1,2.2,2.3),0,
            s("Sangramento contínuo","Sangramento; rouba 15% do dano como vida","Rouba 25% como vida; Velocidade II à noite segurando"));
        case MUMIA->new Arma(s("Khopesh de Areia Antiga","Khopesh de Ouro Real","Cetro-Lâmina do Faraó Eterno"),s("IRON_SWORD","GOLDEN_SWORD","NETHERITE_SWORD"),d(7.5,10,14),d(1.5,1.55,1.6),0,
            s("Fome I e Cegueira breve","Fraqueza I e Fome II em área","Área + tempestade de areia que cega e drena"));
        case SACI->new Arma(s("Cajado do Redemoinho","Bordão da Mata Fechada","Vara dos Ventos Travessos"),s("WOODEN_SWORD","IRON_SWORD","NETHERITE_SWORD"),d(6.5,9,12.5),d(2.2,2.3,2.4),0,
            s("Velocidade I após acertar","Repulsão leve e Velocidade I","Rajada de vento e evasão em combate"));
        case ANANSI->new Arma(s("Lâmina de Teia","Foice do Tecelão","Presas de Anansi"),s("IRON_SWORD","IRON_SWORD","NETHERITE_SWORD"),d(7,9.5,13),d(2.0,2.1,2.2),0,
            s("Lentidão I no alvo","Lentidão II e Veneno I","Prende e envenena inimigos em emboscada"));
        case KITSUNE->new Arma(s("Leque de Fogo-Fátuo","Lâmina das Nove Caudas","Orbe Ilusório da Raposa"),s("GOLDEN_SWORD","DIAMOND_SWORD","NETHERITE_SWORD"),d(7,9.5,13.5),d(2.0,2.1,2.2),0,
            s("Velocidade breve ao atacar","Cegueira curta e mobilidade","Ilusão que confunde e incendeia"));
        case VALHALLA->new Arma(s("Machado de Escudeiro","Machado Rúnico de Valhalla","Lâmina dos Einherjar"),s("IRON_AXE","DIAMOND_AXE","NETHERITE_AXE"),d(8.5,11.5,15.5),d(1.2,1.25,1.3),0,
            s("Resistência breve ao abater","Quebra escudos e fortalece aliados","Golpe heroico com aura de proteção"));
        case ARBOREO->new Arma(s("Cajado de Raiz Viva","Bordão do Bosque Antigo","Galho do Coração da Floresta"),s("WOODEN_AXE","IRON_AXE","NETHERITE_AXE"),d(8,11,14.5),d(1.15,1.2,1.25),.5,
            s("Lentidão I no impacto","Raízes e regeneração leve","Controle em área e cura natural"));
    };}
    private final ReinosPlugin p;
    private final NamespacedKey tipo,tier,versao;
    public ArmasRaciais(ReinosPlugin p){this.p=p;tipo=new NamespacedKey(p,"arma_racial");tier=new NamespacedKey(p,"arma_tier");versao=new NamespacedKey(p,"arma_versao");}
    public boolean ehArma(ItemStack it){return it!=null&&!it.isEmpty()&&it.hasItemMeta()&&it.getItemMeta().getPersistentDataContainer().has(tipo,PersistentDataType.STRING);}
    public int nivel(ItemStack it){return ehArma(it)?Math.max(1,Math.min(3,it.getItemMeta().getPersistentDataContainer().getOrDefault(tier,PersistentDataType.INTEGER,1))):0;}
    public Raca raca(ItemStack it){if(!ehArma(it))return null;try{return Raca.valueOf(it.getItemMeta().getPersistentDataContainer().get(tipo,PersistentDataType.STRING));}catch(Exception e){return null;}}
    public ItemStack criar(Raca r,int n){
        n=Math.max(1,Math.min(3,n));Arma a=perfil(r);Material mat=Material.matchMaterial(a.material(n));if(mat==null)mat=Material.IRON_SWORD;
        ItemStack it=new ItemStack(mat);int t=n;
        it.editMeta(m->{m.displayName(Component.text(a.nome(t),List.of(NamedTextColor.GREEN,NamedTextColor.AQUA,NamedTextColor.LIGHT_PURPLE).get(t-1)).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC,false));
            List<Component> lore=new ArrayList<>();
            lore.add(Component.text(List.of("Tier 1 · Inicial Racial","Tier 2 · Forjada Racial","Tier 3 · Relíquia Épica").get(t-1),NamedTextColor.GOLD));
            if(a.corpoACorpo())lore.add(Component.text(fmt(a.dano(t))+" de dano · "+fmt(a.velocidade(t))+" de velocidade"+(a.alcance()>0?" · +"+fmt(a.alcance())+" alcance":""),NamedTextColor.GRAY));
            else lore.add(Component.text(fmt(a.dano(t))+" de dano "+(r==Raca.FADA?"mágico":"por flecha"),NamedTextColor.GRAY));
            lore.add(Component.text("◆ "+a.efeito(t),NamedTextColor.YELLOW));
            lore.add(Component.text("Inquebrável · arma tradicional de "+r.masculino,NamedTextColor.DARK_GRAY));
            if(t<3)lore.add(Component.text("/arma melhorar → tier "+(t+1),NamedTextColor.DARK_GRAY));
            m.lore(lore.stream().map(c->c.decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC,false)).toList());
            m.setUnbreakable(true);
            m.getPersistentDataContainer().set(tipo,PersistentDataType.STRING,r.name());m.getPersistentDataContainer().set(tier,PersistentDataType.INTEGER,t);
            m.getPersistentDataContainer().set(versao,PersistentDataType.INTEGER,VERSAO);
            var mods=com.google.common.collect.HashMultimap.<Attribute,AttributeModifier>create();
            if(a.corpoACorpo()){
                mods.put(Attribute.ATTACK_DAMAGE,new AttributeModifier(new NamespacedKey(p,"arma_dano"),a.dano(t)-1,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
                mods.put(Attribute.ATTACK_SPEED,new AttributeModifier(new NamespacedKey(p,"arma_ritmo"),a.velocidade(t)-4,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
            }
            double alc=a.alcance()+(r==Raca.DRACONIANO&&t>=2?1.5:0);
            if(alc>0)mods.put(Attribute.ENTITY_INTERACTION_RANGE,new AttributeModifier(new NamespacedKey(p,"arma_alcance"),alc,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
            m.setAttributeModifiers(mods.isEmpty()?null:mods);
            if(r==Raca.GNOMO&&t>=2)m.addEnchant(Enchantment.FORTUNE,2,true);
            if(r==Raca.GOBLIN&&t>=2)m.addEnchant(Enchantment.LOOTING,1,true);
            if(r==Raca.TRITAO&&t>=2)m.addEnchant(Enchantment.LOYALTY,3,true);
            if(r==Raca.ELFO&&t>=3)m.addEnchant(Enchantment.INFINITY,1,true);
        });
        // O arco élfico preserva animações vanilla.
        if(r!=Raca.ELFO)it.setData(DataComponentTypes.ITEM_MODEL,Key.key("reinos","armas/"+r.chave()+"_"+n));
        return it;
    }
    private static String fmt(double v){return v==Math.floor(v)?String.valueOf((int)v):String.valueOf(v).replace('.',',');}
    /** Refaz a arma com os números atuais, mantendo tier e encantamentos (armas antigas viram as novas). */
    public ItemStack atualizar(ItemStack it){
        if(!ehArma(it))return it;
        Integer v=it.getItemMeta().getPersistentDataContainer().get(versao,PersistentDataType.INTEGER);
        if(v!=null&&v==VERSAO)return it;
        Raca r=raca(it);if(r==null)return it;
        ItemStack novo=criar(r,nivel(it));
        it.getEnchantments().forEach((e,l)->{if(novo.getEnchantmentLevel(e)<l)novo.addUnsafeEnchantment(e,l);});
        return novo;
    }
    public void atualizarInventario(Player pl){
        var inv=pl.getInventory();
        for(int i=0;i<inv.getSize();i++){ItemStack it=inv.getItem(i);if(ehArma(it)){ItemStack n=atualizar(it);if(n!=it)inv.setItem(i,n);}}
        var ec=pl.getEnderChest();
        for(int i=0;i<ec.getSize();i++){ItemStack it=ec.getItem(i);if(ehArma(it)){ItemStack n=atualizar(it);if(n!=it)ec.setItem(i,n);}}
    }
    @EventHandler public void entrou(PlayerJoinEvent e){Bukkit.getScheduler().runTaskLater(p,()->{if(e.getPlayer().isOnline())atualizarInventario(e.getPlayer());},20);}
    @EventHandler(ignoreCancelled=true) public void abriu(InventoryOpenEvent e){
        for(int i=0;i<e.getInventory().getSize();i++){ItemStack it=e.getInventory().getItem(i);if(ehArma(it)){ItemStack n=atualizar(it);if(n!=it)e.getInventory().setItem(i,n);}}
    }
    public boolean entregar(Player pl){
        Dados.Jogador j=p.armazem.jogador(pl.getUniqueId(),pl.getName());if(j.raca==null||j.armaRecebida)return false;
        if(pl.getInventory().firstEmpty()<0){pl.sendMessage("Libere um espaço e use /arma para receber sua arma inicial.");return false;}
        pl.getInventory().addItem(criar(j.raca,1));j.armaRecebida=true;p.armazem.salvar();pl.sendMessage("Arma tradicional recebida. Você pode usar outras armas e qualquer classe.");return true;
    }
    /** Tier 2: 1 netherite + 8 diamantes (reino nível 3). Tier 3: 2 netherites + 1 troféu de chefe (reino nível 5). */
    public static Map<Material,Integer> receita(int tier){return tier==2?Map.of(Material.NETHERITE_INGOT,1,Material.DIAMOND,8):Map.of(Material.NETHERITE_INGOT,2);}
    public static final Set<String> TROFEUS_MUNDO=Set.of("coroa_lich","coracao_bronze");
    public static String textoReceita(int tier){return tier==2?"1 lingote de netherite + 8 diamantes":"2 lingotes de netherite + 1 troféu de chefe (Estrela do Nether, Coroa do Rei Lich ou Coração de Bronze)";}
    private final NamespacedKey itemMundo=new NamespacedKey("reinosmundo","item");
    private int trofeu(Player pl){
        var inv=pl.getInventory();
        for(int i=0;i<inv.getSize();i++){ItemStack it=inv.getItem(i);if(it==null||it.isEmpty())continue;
            if(it.getType()==Material.NETHER_STAR&&!it.hasItemMeta())return i;
            if(it.hasItemMeta()&&TROFEUS_MUNDO.contains(it.getItemMeta().getPersistentDataContainer().get(itemMundo,PersistentDataType.STRING)))return i;}
        return -1;
    }
    private boolean pagar(Player pl,Map<Material,Integer> custo){for(var e:custo.entrySet())if(!pl.getInventory().containsAtLeast(new ItemStack(e.getKey()),e.getValue()))return false;for(var e:custo.entrySet())pl.getInventory().removeItem(new ItemStack(e.getKey(),e.getValue()));return true;}
    @Override public boolean onCommand(CommandSender s,Command c,String l,String[] a){
        if(!(s instanceof Player pl)){s.sendMessage("Use dentro do jogo.");return true;}Dados.Jogador j=p.armazem.jogador(pl.getUniqueId(),pl.getName());
        if(!p.aventura.jogando(pl)){pl.sendMessage("Conclua sua origem e saia do Salão.");return true;}
        if(!j.armaRecebida){entregar(pl);return true;}
        if(a.length==0){Arma ar=perfil(j.raca);pl.sendMessage("Arma tradicional de "+j.raca.masculino+":");for(int t=1;t<=3;t++)pl.sendMessage(" Tier "+t+" · "+ar.nome(t)+" — "+(ar.corpoACorpo()?fmt(ar.dano(t))+" dano / "+fmt(ar.velocidade(t))+" vel.":fmt(ar.dano(t))+" dano")+" — "+ar.efeito(t));pl.sendMessage("/arma melhorar (segure a arma) · tier 2: reino nível 3 + "+textoReceita(2)+" · tier 3: reino nível 5 + "+textoReceita(3)+". /arma recuperar (2 ferros + 8 troncos de carvalho).");return true;}
        if(p.aventura.emCombate(pl)){pl.sendMessage("Espere sair de combate.");return true;}
        if(a[0].equalsIgnoreCase("recuperar")){
            if(Arrays.stream(pl.getInventory().getContents()).anyMatch(it->raca(it)==j.raca)){pl.sendMessage("Você já está carregando sua arma tradicional.");return true;}
            NamespacedKey kRec=new NamespacedKey(p,"arma_recuperada_em");long ultima=pl.getPersistentDataContainer().getOrDefault(kRec,PersistentDataType.LONG,0L),espera=86400000L-(System.currentTimeMillis()-ultima);
            if(espera>0){pl.sendMessage("Os ferreiros só fabricam outra arma tradicional daqui a "+br.reinos.regras.Regras.duracao(espera)+".");return true;}
            if(pl.getInventory().firstEmpty()<0||!pagar(pl,Map.of(Material.IRON_INGOT,2,Material.OAK_LOG,8))){pl.sendMessage("Requer espaço livre, 2 ferros e 8 troncos de carvalho.");return true;}
            pl.getInventory().addItem(criar(j.raca,1));pl.getPersistentDataContainer().set(new NamespacedKey(p,"arma_recuperada_em"),PersistentDataType.LONG,System.currentTimeMillis());pl.sendMessage("Uma nova versão inicial foi fabricada. A próxima, só em 24 horas.");return true;
        }
        if(!a[0].equalsIgnoreCase("melhorar")){pl.sendMessage("/arma melhorar | recuperar");return true;}
        ItemStack atual=pl.getInventory().getItemInMainHand();int n=nivel(atual);Raca origem=raca(atual);
        if(origem==null||n>=3){pl.sendMessage("Segure uma arma tradicional abaixo do tier 3.");return true;}
        Dados.Reino r=p.armazem.reinoDe(j.id);int alvo=n+1,minimo=alvo==2?3:5;
        if(r==null||r.nivel<minimo){pl.sendMessage("Seu reino precisa ser "+br.reinos.regras.Regras.nomeNivel(minimo)+" (nível "+minimo+"). Materiais: "+textoReceita(alvo)+".");return true;}
        int slotTrofeu=alvo==3?trofeu(pl):-2;
        if(slotTrofeu==-1){pl.sendMessage("Falta o troféu de chefe: Estrela do Nether, Coroa do Rei Lich ou Coração de Bronze.");return true;}
        if(!pagar(pl,receita(alvo))){pl.sendMessage("Entregue no inventário: "+textoReceita(alvo)+".");return true;}
        if(slotTrofeu>=0){ItemStack tr=pl.getInventory().getItem(slotTrofeu);if(tr!=null)tr.setAmount(tr.getAmount()-1);}
        ItemStack novo=criar(origem,alvo);atual.getEnchantments().forEach((en,lv)->{if(novo.getEnchantmentLevel(en)<lv)novo.addUnsafeEnchantment(en,lv);});pl.getInventory().setItemInMainHand(novo);pl.sendMessage("Arma melhorada para tier "+alvo+".");return true;
    }
    @EventHandler public void receita(PrepareItemCraftEvent e){for(ItemStack it:e.getInventory().getMatrix())if(ehArma(it)){e.getInventory().setResult(null);return;}}
    /** Bigorna: renomear e encantar com livro continuam; fundir com outra arma tradicional ou consertar com ela, não. */
    @EventHandler public void bigorna(PrepareAnvilEvent e){ItemStack a=e.getInventory().getFirstItem(),b=e.getInventory().getSecondItem();if(ehArma(b)||(ehArma(a)&&b!=null&&!b.isEmpty()&&b.getType()==a.getType()))e.setResult(null);}
    @EventHandler public void ferraria(PrepareSmithingEvent e){for(ItemStack it:e.getInventory().getContents())if(ehArma(it)){e.setResult(null);return;}}
}
