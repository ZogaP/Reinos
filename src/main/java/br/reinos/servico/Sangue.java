package br.reinos.servico;
import br.reinos.ReinosPlugin;
import br.reinos.modelo.*;
import br.reinos.regras.SangueRegras;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Necessidade online de sangue; extração somente de dano realmente permitido. */
public final class Sangue implements Listener {
    private final ReinosPlugin p;
    private final NamespacedKey reserva,atualizada;
    private int segundo;
    public Sangue(ReinosPlugin p){this.p=p;reserva=new NamespacedKey(p,"sangue_restante");atualizada=new NamespacedKey(p,"sangue_atualizado");}
    public boolean vampiro(Player pl){var j=p.armazem.jogadores.get(pl.getUniqueId());return j!=null&&j.raca==Raca.VAMPIRO;}
    public double nivel(Player pl){var j=p.armazem.jogadores.get(pl.getUniqueId());return j==null?0:SangueRegras.limitar(j.sangue);}
    public void tique(){
        segundo++;
        for(Player pl:Bukkit.getOnlinePlayers()){
            if(!vampiro(pl)||!p.aventura.jogando(pl)||pl.isDead()||pl.getGameMode()==GameMode.CREATIVE||pl.getGameMode()==GameMode.SPECTATOR)continue;
            var j=p.armazem.jogadores.get(pl.getUniqueId());boolean voo=p.morcego!=null&&p.morcego.ativa(pl);
            boolean noiteEfetiva=Racas.noite(pl)||(p.climaLocal!=null&&p.climaLocal.emNoiteLocal(pl.getLocation()));
            double reservaMin=p.getConfig().getDouble("sangue.reserva-minutos",20);
            double gasto=SangueRegras.consumo(1,reservaMin,voo,!noiteEfetiva);
            if(voo&&p.arvore!=null){
                double base=SangueRegras.consumo(1,reservaMin,false,!noiteEfetiva);
                gasto=base+(gasto-base)*p.arvore.multSangueVoo(pl);
            }
            if(p.reliquias!=null&&p.reliquias.jogadorPossui(pl,Reliquias.TipoReliquia.CALICE_SANGUE)){
                gasto*=0.5;
            }
            if(p.pets!=null){
                gasto*=p.pets.multSanguePet(pl);
            }
            j.sangue=SangueRegras.limitar(j.sangue-gasto);
            if(j.sangue<20)pl.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS,40,0,true,false,false));
            if(j.sangue<=0){
                if(voo)p.morcego.encerrar(pl);
                pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,40,0,true,false,false));
                if(segundo%5==0&&pl.getHealth()>2)pl.damage(1);
            }
            if(segundo%2==0)pl.sendActionBar(Component.text("🩸 Sangue "+(int)Math.ceil(j.sangue)+"%"+(voo?noiteEfetiva?" · voo noturno":" · voo diurno":"")+(j.sangue<20?" · alimente-se":""),NamedTextColor.DARK_RED));
        }
        if(segundo%30==0)p.armazem.salvar();
    }
    private boolean fonte(LivingEntity alvo){
        if(!SangueRegras.fonteValida(alvo.getType().name(),Invocacoes.invocado(alvo)))return false;
        if(alvo instanceof Player outro){var j=p.armazem.jogadores.get(outro.getUniqueId());if(j!=null&&j.raca!=null&&(j.raca.queimaNoSol()||j.raca==Raca.MUMIA))return false;}
        String id=p.vida.reinoDe(alvo);
        if(id!=null){var r=p.armazem.reinos.get(id);if(r!=null){Raca raça=p.vida.racaDo(r);if(raça.queimaNoSol()||raça==Raca.MUMIA)return false;}}
        return true;
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void morder(EntityDamageByEntityEvent e){
        if(!(e.getDamager() instanceof Player pl)||!vampiro(pl)||!(e.getEntity() instanceof LivingEntity alvo)
                ||e.getFinalDamage()<=0||!p.combate.pode(pl,alvo))return;
        boolean agachado=pl.isSneaking();
        ItemStack off=pl.getInventory().getItemInOffHand();String id=p.itensSistemas.id(off);
        int capacidade=ItensSistemas.capacidade(id),conteudo=p.itensSistemas.sangue(off);
        if(agachado&&off.getType()==Material.GLASS_BOTTLE){id="frasco_sangue";capacidade=25;conteudo=0;}
        if(agachado&&off.getType()==Material.BUCKET){id="balde_sangue";capacidade=100;conteudo=0;}
        boolean recipiente=agachado&&capacidade>0;
        // Sem agachar: suga sangue direto automaticamente sempre que estiver abaixo de 98% (funciona até voando de morcego!)
        if(!agachado&&nivel(pl)>=98.0)return;
        if(!fonte(alvo)){
            if(agachado)pl.sendActionBar(Component.text("🩸 Esta criatura não possui sangue vivo.",NamedTextColor.GRAY));
            return;
        }
        int espaco=recipiente?capacidade-conteudo:(int)Math.ceil(100-nivel(pl));
        if(espaco<=0)return;
        var dados=alvo.getPersistentDataContainer();long agora=System.currentTimeMillis();
        double maximo=alvo.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH)==null?100:alvo.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()*5;
        double anterior=dados.getOrDefault(reserva,PersistentDataType.DOUBLE,maximo);
        long antes=dados.getOrDefault(atualizada,PersistentDataType.LONG,agora);
        // A reserva da vítima se recupera ao longo de 30 minutos; cura instantânea não duplica sangue.
        double disponivel=Math.min(maximo,anterior+Math.max(0,agora-antes)*maximo/1800000.0);
        int quantidade=SangueRegras.extrair(e.getFinalDamage(),alvo.getHealth(),disponivel,espaco);
        if(quantidade<=0){
            if(agachado)pl.sendActionBar(Component.text("🩸 Sangue desta criatura esgotado no momento.",NamedTextColor.GRAY));
            return;
        }
        dados.set(reserva,PersistentDataType.DOUBLE,disponivel-quantidade);dados.set(atualizada,PersistentDataType.LONG,agora);
        if(recipiente){
            ItemStack cheio=p.itensSistemas.criar(id,conteudo+quantidade);
            if(off.getAmount()>1){off.subtract(1);pl.getInventory().setItemInOffHand(off);ItensSistemas.entregar(pl,cheio);}else pl.getInventory().setItemInOffHand(cheio);
            pl.sendActionBar(Component.text("🩸 +"+quantidade+" sangue coletado no recipiente!",NamedTextColor.DARK_RED));
        }else{
            double novo=SangueRegras.limitar(nivel(pl)+quantidade);
            p.armazem.jogadores.get(pl.getUniqueId()).sangue=novo;
            pl.sendActionBar(Component.text("🩸 +"+quantidade+"% sangue (agora "+(int)Math.ceil(novo)+"%)",NamedTextColor.DARK_RED));
        }
        pl.getWorld().spawnParticle(Particle.DUST,alvo.getEyeLocation(),8,.15,.15,.15,new Particle.DustOptions(Color.fromRGB(140,5,20),1));
        pl.playSound(pl.getLocation(),Sound.ENTITY_GENERIC_DRINK,.7f,.8f);
    }

    private boolean consumirRecipiente(Player pl, EquipmentSlot hand, ItemStack item) {
        String id = p.itensSistemas.id(item);
        if (ItensSistemas.capacidade(id) == 0) return false;
        if (!vampiro(pl)) { pl.sendMessage("Apenas vampiros se alimentam desse sangue."); return true; }
        if (nivel(pl) >= 100) { pl.sendMessage("Sua reserva de sangue já está cheia."); return true; }
        int disponivel = p.itensSistemas.sangue(item);
        int beber = Math.min(disponivel, Math.min(25, (int) Math.ceil(100 - nivel(pl))));
        if (beber <= 0) { pl.sendMessage("Este recipiente está vazio."); return true; }
        double novo = SangueRegras.limitar(nivel(pl) + beber);
        p.armazem.jogadores.get(pl.getUniqueId()).sangue = novo;
        ItemStack resto = disponivel > beber
                ? p.itensSistemas.criar(id, disponivel - beber)
                : new ItemStack("balde_sangue".equals(id) ? Material.BUCKET : Material.GLASS_BOTTLE);
        var inv = pl.getInventory();
        if (hand == EquipmentSlot.OFF_HAND) inv.setItemInOffHand(resto);
        else inv.setItemInMainHand(resto);
        p.armazem.salvar();
        pl.playSound(pl.getLocation(), Sound.ENTITY_GENERIC_DRINK, 1f, .8f);
        pl.sendActionBar(Component.text("🩸 Bebeu +" + beber + "% sangue (agora " + (int) Math.ceil(novo) + "%)", NamedTextColor.DARK_RED));
        return true;
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void beberCliqueRapido(PlayerInteractEvent e){
        if(e.getHand()==null||(e.getAction()!=Action.RIGHT_CLICK_AIR&&e.getAction()!=Action.RIGHT_CLICK_BLOCK))return;
        ItemStack item=e.getItem();if(item==null)return;
        String id=p.itensSistemas.id(item);
        if(ItensSistemas.capacidade(id)==0)return;
        Player pl=e.getPlayer();
        // Se for balde de sangue agachado (separar frasco ou colocar rio de sangue), deixa RiosSangue tratar!
        if("balde_sangue".equals(id)&&pl.isSneaking())return;
        // Se for balde cheio (100) olhando para bloco e o vampiro já está com sangue cheio, deixa RiosSangue colocar fonte!
        if("balde_sangue".equals(id)&&e.getClickedBlock()!=null&&nivel(pl)>=100&&p.itensSistemas.sangue(item)==100)return;
        if(consumirRecipiente(pl,e.getHand(),item)){
            e.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void beber(PlayerItemConsumeEvent e){
        String id=p.itensSistemas.id(e.getItem());if(ItensSistemas.capacidade(id)==0)return;
        e.setCancelled(true);
        Player pl=e.getPlayer();
        var inv=pl.getInventory();
        ItemStack atual=e.getHand()==EquipmentSlot.OFF_HAND?inv.getItemInOffHand():inv.getItemInMainHand();
        if(ItensSistemas.capacidade(p.itensSistemas.id(atual))==0)return;
        consumirRecipiente(pl,e.getHand(),atual);
    }
}
