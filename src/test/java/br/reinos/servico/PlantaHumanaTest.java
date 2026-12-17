package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlantaHumanaTest {
    private List<PlantaAldeia.Bloco> plano(int n,long s,VariacaoBase v){return PlantaAldeia.desenhar(Raca.HUMANO,n,v,s,AmbienteBase.PADRAO,4);}
    @Test void moradoresMantemCamasPareadasLivresDoAbrigoAoReino(){
        for(var v:VariacaoBase.values())for(long seed:new long[]{0,18,73,112,901}){
            Map<String,String> antigas=new HashMap<>();
            for(int n=1;n<=5;n++){
                var p=plano(n,seed,v);Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();Map<String,String> camas=new HashMap<>();String ctx=n+"/"+seed+"/"+v;
                for(var b:p){assertNull(mapa.put(b.pos(),b));assertTrue(Math.hypot(b.x(),b.z())<=Regras.raioTerritorio(n));if(b.estado().contains("_bed["))camas.put(b.pos(),b.estado());}
                assertEquals(2*PlantaAldeia.casasPara(n),camas.size(),ctx);
                antigas.forEach((k,value)->assertEquals(value,camas.get(k),ctx));
                for(var b:p)if(b.estado().contains("part=foot")){
                    int dx=b.estado().contains("facing=east")?1:b.estado().contains("facing=west")?-1:0;
                    int dz=b.estado().contains("facing=south")?1:b.estado().contains("facing=north")?-1:0;
                    var h=mapa.get((b.x()+dx)+","+b.y()+","+(b.z()+dz));assertNotNull(h,ctx);assertTrue(h.estado().contains("part=head"),ctx);
                    for(int dy=1;dy<=2;dy++){var a=mapa.get(b.x()+","+(b.y()+dy)+","+b.z());assertTrue(a==null||a.estado().equals("air"),ctx+" cama bloqueada: "+b.pos());}
                }
                antigas=camas;
            }
        }
    }
    @Test void centroAbertoESilhuetaMonumentalSubstituemRepeticaoDoSalao(){
        var camp=plano(1,73,VariacaoBase.TRADICIONAL);var cidade=plano(3,73,VariacaoBase.TRADICIONAL);var reino=plano(5,73,VariacaoBase.TRADICIONAL);
        assertFalse(camp.stream().anyMatch(b->b.grupo().equals("salao")));
        assertTrue(camp.stream().anyMatch(b->b.estado().contains("campfire")&&b.x()==0&&b.z()==0));
        assertTrue(cidade.stream().anyMatch(b->b.grupo().equals("moinho")&&b.y()>12));
        assertTrue(reino.stream().anyMatch(b->b.grupo().equals("castelo")&&b.y()>=24&&b.z()<-20));
        assertTrue(reino.stream().anyMatch(b->b.grupo().equals("santuario")));
        assertFalse(cidade.stream().anyMatch(b->b.grupo().equals("castelo")));
        long min=reino.stream().filter(b->b.grupo().equals("casa_0")).mapToInt(PlantaAldeia.Bloco::y).max().orElseThrow();
        long max=reino.stream().filter(b->b.grupo().equals("casa_1")).mapToInt(PlantaAldeia.Bloco::y).max().orElseThrow();
        assertTrue(max>min,"Sobrado deve dominar a casa térrea");
    }
    @Test void escadasInternasEBalcoesPossuemEspacoLivreParaOPersonagem(){
        for(var v:VariacaoBase.values())for(long seed:new long[]{18,73}){
            var p=plano(5,seed,v);Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();p.forEach(b->mapa.put(b.pos(),b));
            for(var b:p)if(b.grupo().startsWith("casa_")&&b.estado().equals("oak_stairs[facing=south]")){
                for(int y=b.y()+1;y<=b.y()+2;y++){
                    var teto=mapa.get(b.x()+","+y+","+b.z());assertTrue(teto==null||teto.estado().equals("air"),"Escada bloqueada "+b);
                }
            }
            for(var b:p)if(b.grupo().startsWith("casa_")&&b.estado().contains("oak_door[")&&b.estado().contains("half=lower")&&b.y()>1){
                int dx=b.estado().contains("facing=east")?1:b.estado().contains("facing=west")?-1:0;
                int dz=b.estado().contains("facing=south")?1:b.estado().contains("facing=north")?-1:0;
                assertNotNull(mapa.get((b.x()+dx)+","+(b.y()-1)+","+(b.z()+dz)),"Varanda sem piso");
                for(int y=b.y();y<=b.y()+1;y++){var a=mapa.get((b.x()+dx)+","+y+","+(b.z()+dz));assertTrue(a==null||a.estado().equals("air"),"Varanda bloqueada");}
            }
        }
    }
    @Test void alternativasMudamAImplantacaoENaoSomenteAsCores(){
        Set<Set<String>> plantas=new HashSet<>();
        for(long s=0;s<15;s++)for(var v:VariacaoBase.values()){
            var p=plano(3,s,v);assertEquals(p,plano(3,s,v));
            Set<String> pos=new HashSet<>();p.stream().filter(b->b.estado().contains("_bed[")).forEach(b->pos.add(b.pos()));plantas.add(pos);
        }
        assertEquals(3,plantas.size(),"Três composições autorais de ruas");
    }
    @Test void versoesAnterioresERacasNaoHumanasNaoRecebemAV4(){
        assertEquals(4,PlantaAldeia.versaoNova(Raca.HUMANO));
        for(var r:Raca.values())if(r!=Raca.HUMANO){assertEquals(3,PlantaAldeia.versaoNova(r));assertThrows(IllegalArgumentException.class,()->PlantaAldeia.desenhar(r,1,VariacaoBase.TRADICIONAL,1L,AmbienteBase.PADRAO,4));}
        assertEquals(PlantaComposta.desenhar(Raca.HUMANO,3,VariacaoBase.TRADICIONAL,73,AmbienteBase.PADRAO),PlantaAldeia.desenhar(Raca.HUMANO,3,VariacaoBase.TRADICIONAL,73L,AmbienteBase.PADRAO,3));
    }
    @Test void acessosExternosDasCasasNaoTerminamNumVao(){
        for(var v:VariacaoBase.values())for(long s:new long[]{0,18,73})for(int n:new int[]{2,3,5}){
            var p=plano(n,s,v);Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();p.forEach(b->mapa.put(b.pos(),b));
            for(var b:p)if(b.grupo().startsWith("casa_")&&b.estado().contains("oak_door[")&&b.estado().contains("half=lower")&&b.y()==1){
                int dx=b.estado().contains("facing=east")?1:b.estado().contains("facing=west")?-1:0;
                int dz=b.estado().contains("facing=south")?1:b.estado().contains("facing=north")?-1:0;
                for(int passo=1;passo<=2;passo++){
                    int x=b.x()+passo*dx,z=b.z()+passo*dz;
                    assertNotNull(mapa.get(x+",0,"+z),"Acesso ausente "+s+"/"+n+"/"+b.pos());
                    for(int y=1;y<=2;y++){var obstaculo=mapa.get(x+","+y+","+z);assertTrue(obstaculo==null||obstaculo.estado().equals("air")||obstaculo.estado().contains("_door["),"Porta bloqueada por "+obstaculo+" / seed "+s+" / nível "+n);}
                }
            }
        }
    }
}
