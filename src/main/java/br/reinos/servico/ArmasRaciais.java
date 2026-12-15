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
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;

public final class ArmasRaciais implements Listener,CommandExecutor {
    public record Arma(String nome,String material,double dano,double velocidade,double alcance){}
    public static Arma perfil(Raca r){return switch(r){
        case HUMANO->new Arma("Espada do Viajante","WOODEN_SWORD",4,1.8,0);
        case ANAO->new Arma("Martelo da Montanha","STONE_AXE",5,1,0);
        case GNOMO->new Arma("Chave de Engrenagens","STONE_PICKAXE",3,2.2,0);
        case ELFO->new Arma("Arco do Bosque","BOW",0,0,0);
        case ELFO_SOMBRIO->new Arma("Lâmina da Penumbra","WOODEN_SWORD",3.5,2,0);
        case GOBLIN->new Arma("Besta de Engenhocas","BOW",0,0,0);
        case ORC->new Arma("Machado da Horda","STONE_AXE",5.5,.9,0);
        case MEIO_GIGANTE->new Arma("Clava Monumental","WOODEN_AXE",6,.7,.5);
        case DRACONIANO->new Arma("Lança Dracônica","STONE_SPEAR",4,1.1,.4);
        case MORTO_VIVO->new Arma("Foice Funerária","STONE_HOE",4,1.2,.2);
        case TRITAO->new Arma("Tridente Atlante","TRIDENT",4,1.4,.3);
        case LICANTROPO->new Arma("Garras da Alcateia","WOODEN_SWORD",3,2.3,0);
        case FADA->new Arma("Varinha Feérica","BLAZE_ROD",2.5,2,0);
        case MUMIA->new Arma("Cetro do Faraó","BLAZE_ROD",3.5,1.5,.2);
        case VAMPIRO->new Arma("Rapieira Noturna","WOODEN_SWORD",4,1.8,0);
    };}
    private final ReinosPlugin p;
    private final NamespacedKey tipo,tier;
    public ArmasRaciais(ReinosPlugin p){this.p=p;tipo=new NamespacedKey(p,"arma_racial");tier=new NamespacedKey(p,"arma_tier");}
    public boolean ehArma(ItemStack it){return it!=null&&!it.isEmpty()&&it.hasItemMeta()&&it.getItemMeta().getPersistentDataContainer().has(tipo,PersistentDataType.STRING);}
    public int nivel(ItemStack it){return ehArma(it)?Math.max(1,Math.min(3,it.getItemMeta().getPersistentDataContainer().getOrDefault(tier,PersistentDataType.INTEGER,1))):0;}
    public Raca raca(ItemStack it){if(!ehArma(it))return null;try{return Raca.valueOf(it.getItemMeta().getPersistentDataContainer().get(tipo,PersistentDataType.STRING));}catch(Exception e){return null;}}
    public ItemStack criar(Raca r,int n){
        n=Math.max(1,Math.min(3,n));Arma a=perfil(r);Material mat=Material.matchMaterial(a.material());if(mat==null)mat=Material.WOODEN_SWORD;
        ItemStack it=new ItemStack(mat);int t=n;
        it.editMeta(m->{m.displayName(Component.text(a.nome()+" · "+List.of("Inicial","Cidade","Reino").get(t-1),NamedTextColor.GOLD));
            m.lore(List.of(Component.text("Arma tradicional de "+r.masculino+". Qualquer classe pode usar.",NamedTextColor.GRAY),Component.text("Tier "+t+"/3 · /arma melhorar",NamedTextColor.GRAY)));
            m.getPersistentDataContainer().set(tipo,PersistentDataType.STRING,r.name());m.getPersistentDataContainer().set(tier,PersistentDataType.INTEGER,t);
            if(a.dano()>0){
                var mods=com.google.common.collect.HashMultimap.<Attribute,AttributeModifier>create();
                mods.put(Attribute.ATTACK_DAMAGE,new AttributeModifier(new NamespacedKey(p,"arma_dano"),a.dano()+t-2,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
                mods.put(Attribute.ATTACK_SPEED,new AttributeModifier(new NamespacedKey(p,"arma_ritmo"),a.velocidade()-4,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
                if(a.alcance()>0)mods.put(Attribute.ENTITY_INTERACTION_RANGE,new AttributeModifier(new NamespacedKey(p,"arma_alcance"),a.alcance(),AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
                m.setAttributeModifiers(mods);
            }
        });
        // O arco élfico preserva animações vanilla; goblin usa BOW com visual de besta, sem besta carregada.
        if(r!=Raca.ELFO)it.setData(DataComponentTypes.ITEM_MODEL,Key.key("reinos","armas/"+r.chave()+"_"+n));
        return it;
    }
    public boolean entregar(Player pl){
        Dados.Jogador j=p.armazem.jogador(pl.getUniqueId(),pl.getName());if(j.raca==null||j.armaRecebida)return false;
        if(pl.getInventory().firstEmpty()<0){pl.sendMessage("Libere um espaço e use /arma para receber sua arma inicial.");return false;}
        pl.getInventory().addItem(criar(j.raca,1));j.armaRecebida=true;p.armazem.salvar();pl.sendMessage("Arma tradicional recebida. Você pode usar outras armas e qualquer classe.");return true;
    }
    public static Map<Material,Integer> receita(int tier){return tier==2?Map.of(Material.IRON_INGOT,8,Material.OAK_LOG,4):Map.of(Material.GOLD_INGOT,4,Material.DIAMOND,2);}
    private boolean pagar(Player pl,Map<Material,Integer> custo){for(var e:custo.entrySet())if(!pl.getInventory().containsAtLeast(new ItemStack(e.getKey()),e.getValue()))return false;for(var e:custo.entrySet())pl.getInventory().removeItem(new ItemStack(e.getKey(),e.getValue()));return true;}
    @Override public boolean onCommand(CommandSender s,Command c,String l,String[] a){
        if(!(s instanceof Player pl)){s.sendMessage("Use dentro do jogo.");return true;}Dados.Jogador j=p.armazem.jogador(pl.getUniqueId(),pl.getName());
        if(!p.aventura.jogando(pl)){pl.sendMessage("Conclua sua origem e saia do Salão.");return true;}
        if(!j.armaRecebida){entregar(pl);return true;}
        if(a.length==0){pl.sendMessage("Arma tradicional: "+perfil(j.raca).nome()+". /arma melhorar (segure a arma) ou /arma recuperar (2 ferros + 8 troncos de carvalho).");return true;}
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
        if(r==null||r.nivel<minimo){pl.sendMessage("Seu reino precisa ser "+br.reinos.regras.Regras.nomeNivel(minimo)+". Materiais: "+receita(alvo));return true;}
        if(!pagar(pl,receita(alvo))){pl.sendMessage("Entregue no inventário: "+receita(alvo));return true;}
        ItemStack novo=criar(origem,alvo);atual.getEnchantments().forEach(novo::addUnsafeEnchantment);pl.getInventory().setItemInMainHand(novo);pl.sendMessage("Arma melhorada para tier "+alvo+".");return true;
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void disparo(EntityShootBowEvent e){if(!(e.getProjectile() instanceof AbstractArrow a))return;Raca r=raca(e.getBow());int n=nivel(e.getBow());if(r==Raca.ELFO){a.setVelocity(a.getVelocity().multiply(1.05));a.setDamage(a.getDamage()*(.85+.075*(n-1)));}else if(r==Raca.GOBLIN)a.setDamage(a.getDamage()*(.8+.075*(n-1)));}
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void tridente(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Trident t&&ehArma(t.getItemStack()))e.setDamage(3+nivel(t.getItemStack()));}
    @EventHandler public void receita(PrepareItemCraftEvent e){for(ItemStack it:e.getInventory().getMatrix())if(ehArma(it)){e.getInventory().setResult(null);return;}}
    /** Bigorna: renomear e encantar com livro continuam; fundir com outra arma tradicional ou consertar com ela, não. */
    @EventHandler public void bigorna(PrepareAnvilEvent e){ItemStack a=e.getInventory().getFirstItem(),b=e.getInventory().getSecondItem();if(ehArma(b)||(ehArma(a)&&b!=null&&!b.isEmpty()&&b.getType()==a.getType()))e.setResult(null);}
    @EventHandler public void ferraria(PrepareSmithingEvent e){for(ItemStack it:e.getInventory().getContents())if(ehArma(it)){e.setResult(null);return;}}
}
