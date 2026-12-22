package br.reinos;

import br.reinos.modelo.*;
import br.reinos.regras.*;
import br.reinos.servico.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/** Integration checks run against the real target Paper server, not a simulated protocol. */
public final class Verificar {
    private final ReinosPlugin p;
    private final CommandSender s;
    private int ok, falhas;
    public Verificar(ReinosPlugin p,CommandSender s){this.p=p;this.s=s;}
    private void teste(String n,boolean b){if(b)ok++;else falhas++;s.sendMessage((b?"[OK] ":"[FALHOU] ")+n);}
    public void rodar(){
        s.sendMessage("=== REINOS verificação 0.5.0 ===");
        Set<String> tipos=new HashSet<>();
        for(Raca r:Raca.values()){
            boolean valido=true,camas=true,dentro=true,cresce=true;int ultimo=0;
            for(int nivel=1;nivel<=5;nivel++){
                var plano=PlantaAldeia.desenhar(r,nivel);
                int heads=0,feet=0;Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();
                for(var b:plano){
                    mapa.put(b.pos(),b);tipos.add(b.estado());
                    try{Bukkit.createBlockData(b.estado());}catch(IllegalArgumentException ex){valido=false;s.sendMessage("Bloco inválido: "+b.estado());}
                    if(b.estado().contains("_bed[")&&b.estado().contains("part=head"))heads++;
                    if(b.estado().contains("_bed[")&&b.estado().contains("part=foot"))feet++;
                    if(Math.hypot(b.x(),b.z())>Regras.raioTerritorio(nivel))dentro=false;
                }
                camas &= heads==Construtor.casasPara(nivel)&&feet==heads;
                for(var b:plano)if(b.estado().contains("_bed[")&&b.estado().contains("part=foot")){
                    var head=mapa.get(b.x()+","+b.y()+","+(b.z()-1));
                    camas &= head!=null&&head.estado().contains("part=head");
                }
                int solidos=(int)plano.stream().filter(b->!b.estado().equals("air")).count();
                cresce &= solidos>ultimo;ultimo=solidos;
            }
            teste(r.masculino+": todos os blocos dos cinco níveis são válidos",valido);
            teste(r.masculino+": camas completas e pareadas em todos os níveis",camas);
            teste(r.masculino+": aldeia fica dentro do território protegido",dentro);
            teste(r.masculino+": volume construído cresce a cada nível",cresce);
        }
        teste("Território próprio prevalece sobre o tratado",Fronteiras.relacao(true,false,Mundo.Relacao.NEUTRO).equals("Seu reino"));
        teste("Aliança diplomática mostra Aliado",Fronteiras.relacao(false,false,Mundo.Relacao.ALIANCA).equals("Aliado"));
        teste("Guerra tem prioridade sobre afinidade",Fronteiras.relacao(false,true,Mundo.Relacao.GUERRA).equals("Inimigo"));
        teste("Visitante sem tratado é Neutro",Fronteiras.relacao(false,false,Mundo.Relacao.NEUTRO).equals("Neutro"));
        teste("112 skins assinadas de jogador disponíveis (ou mais, com múmia e vampiro)",p.skins.quantas()>=112);
        titulos();
        try(var in=p.getResource("REINOS-pack.zip");var z=new java.util.zip.ZipInputStream(in)){
            int skins=0;java.util.zip.ZipEntry e;
            while((e=z.getNextEntry())!=null)if(e.getName().contains("textures/entity/raca/")&&e.getName().endsWith(".png"))skins++;
            teste("181 texturas de skin no pacote distribuído (com múmia e vampiro)",skins==181);
        }catch(Exception ex){teste("Pacote de texturas pode ser lido",false);}
        // frente do Felipe: comandos, serviços e regras puras
        teste("Comandos /rc e /ac registrados",p.getCommand("rc")!=null&&p.getCommand("ac")!=null);
        teste("Painel lateral ativo",p.painel!=null);
        teste("Comandos /mercado, /perfil, /recompensa e /reino casa ativos",p.getCommand("mercado")!=null&&p.getCommand("perfil")!=null&&p.getCommand("recompensa")!=null&&p.getCommand("carta")!=null&&p.getCommand("duelo")!=null&&p.duelos!=null&&p.casa!=null&&p.perfil!=null);
        teste("Seções protecao, painel e discord no config",p.getConfig().isConfigurationSection("protecao")&&p.getConfig().isConfigurationSection("painel")&&p.getConfig().isConfigurationSection("discord"));
        Dados.Reino rA=new Dados.Reino("vf_a","A");rA.nivel=3;Dados.Reino rB=new Dados.Reino("vf_b","B");rB.nivel=1;rB.tesouro=999;
        teste("Ranking por nível põe o reino maior primeiro",Painel.ordenar(List.of(rB,rA),Painel.Criterio.NIVEL).get(0)==rA);
        teste("Ranking por tesouro põe o mais rico primeiro",Painel.ordenar(List.of(rA,rB),Painel.Criterio.RIQUEZA).get(0)==rB);
        teste("Texto do Discord vira JSON com aspas escapadas",Discord.json("a\"b").equals("\"a\\\"b\""));
        Dados.Reino economia=new Dados.Reino("teste_validacao_041","Economia");
        teste("Imposto NaN é rejeitado sem corromper dados",!p.intrigas.taxa(economia,Double.NaN).ok()&&Double.isFinite(economia.taxa));
        teste("Imposto infinito é rejeitado",!p.intrigas.taxa(economia,Double.POSITIVE_INFINITY).ok());
        World w=Bukkit.getWorlds().get(0);Location l=w.getSpawnLocation();
        Villager v=w.spawn(l,Villager.class);Drowned d=w.spawn(l,Drowned.class);
        try{
            v.getPersistentDataContainer().set(p.vida.kPapel,org.bukkit.persistence.PersistentDataType.STRING,"cidadao");
            EntityDamageByEntityEvent evento=new EntityDamageByEntityEvent(d,v,EntityDamageEvent.DamageCause.ENTITY_ATTACK,4);
            Bukkit.getPluginManager().callEvent(evento);
            teste("Afogado não consegue ferir um cidadão",evento.isCancelled());
        }finally{v.remove();d.remove();}
        s.sendMessage("=== Verificação 0.5.0: "+ok+" ok, "+falhas+" falhas; "+tipos.size()+" estados de bloco validados ===");
    }
    private void titulos(){
        UUID id=UUID.randomUUID();String rid="_verificacao_entrada_041",nid="_verificacao_npc_041";
        Dados.Reino proprio=new Dados.Reino(rid,"Teste da Fronteira");proprio.mundo=Bukkit.getWorlds().get(0).getName();proprio.x=100000;proprio.z=100000;proprio.nivel=2;proprio.dono=id;
        Dados.Reino npc=new Dados.Reino(nid,"Reino da Rainha");npc.mundo=proprio.mundo;npc.x=100200;npc.z=100000;npc.nivel=3;npc.npc=true;npc.nomeRei="Dagna";npc.sexoRei='F';
        Dados.Jogador j=new Dados.Jogador(id,"Teste_Entrada");j.reino=rid;j.sexo='F';
        p.armazem.reinos.put(rid,proprio);p.armazem.reinos.put(nid,npc);p.armazem.jogadores.put(id,j);
        final net.kyori.adventure.title.Title[] mostrado={null};final int[] quantos={0};
        Player falso=(Player)java.lang.reflect.Proxy.newProxyInstance(Player.class.getClassLoader(),new Class<?>[]{Player.class},(obj,m,args)->{
            return switch(m.getName()){
                case "getUniqueId" -> id;
                case "getName" -> "Teste_Entrada";
                case "isOnline" -> true;
                case "showTitle" -> {mostrado[0]=(net.kyori.adventure.title.Title)args[0];quantos[0]++;yield null;}
                case "hashCode" -> id.hashCode();
                case "equals" -> obj==args[0];
                default -> m.getReturnType()==boolean.class?false:m.getReturnType()==int.class?0:null;
            };
        });
        try{
            var fronteira=new Fronteiras(p);var w=Bukkit.getWorlds().get(0);
            Location fora=new Location(w,99900,64,100000),dentro=new Location(w,100000,64,100000),noNpc=new Location(w,100200,64,100000);
            fronteira.teleportar(new org.bukkit.event.player.PlayerTeleportEvent(falso,fora,dentro));
            var plain=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
            teste("Entrada exibe o nome correto do reino",mostrado[0]!=null&&plain.serialize(mostrado[0].title()).equals(proprio.nome));
            teste("Soberana jogadora usa o título Rainha",plain.serialize(mostrado[0].subtitle()).contains("Rainha Teste_Entrada"));
            teste("Entrada inclui nível e relação",plain.serialize(mostrado[0].subtitle()).contains("Vila")&&plain.serialize(mostrado[0].subtitle()).contains("Seu reino"));
            fronteira.mover(new org.bukkit.event.player.PlayerMoveEvent(falso,dentro,dentro.clone().add(1,0,0)));
            teste("Andar dentro do reino não repete o título",quantos[0]==1);
            fronteira.teleportar(new org.bukkit.event.player.PlayerTeleportEvent(falso,dentro,fora));
            fronteira.teleportar(new org.bukkit.event.player.PlayerTeleportEvent(falso,fora,dentro));
            teste("Voltar imediatamente à fronteira respeita o intervalo",quantos[0]==1);
            fronteira.teleportar(new org.bukkit.event.player.PlayerTeleportEvent(falso,dentro,noNpc));
            teste("Outro reino é anunciado mesmo dentro do intervalo",quantos[0]==2);
            teste("Soberana NPC usa Rainha e o nome correto",plain.serialize(mostrado[0].subtitle()).contains("Rainha Dagna"));
            teste("Visita pacífica informa guardas neutros",fronteira.combate(falso,npc).contains("guardas neutros"));
            p.armazem.tratado(rid,nid).relacao=Mundo.Relacao.GUERRA;
            teste("Reino NPC em guerra informa guardas hostis",fronteira.combate(falso,npc).contains("guardas hostis"));
        }catch(Exception ex){teste("Teste de entrada executa sem exceções",false);s.sendMessage(ex.toString());}
        finally {p.armazem.jogadores.remove(id);p.armazem.reinos.remove(rid);p.armazem.reinos.remove(nid);p.armazem.tratados.remove(Dados.chave(rid,nid));}
    }

}
