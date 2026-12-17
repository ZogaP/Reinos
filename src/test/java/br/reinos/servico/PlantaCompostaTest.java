package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlantaCompostaTest {
    private List<PlantaAldeia.Bloco> plano(Raca r,int n,long s,VariacaoBase v) {
        return PlantaAldeia.desenhar(r,n,v,s,AmbienteBase.PADRAO,3);
    }
    @Test void camasPareadasLivresEPreservadasEmTodasAsOrientacoes() {
        for(var r:Raca.values())for(var v:VariacaoBase.values())for(long s:new long[]{18,73,112}) {
            Map<String,String> antigas=new HashMap<>();
            for(int n=1;n<=5;n++) {
                var p=plano(r,n,s,v);Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();Map<String,String> camas=new HashMap<>();
                String ctx=r+" / "+n+" / "+s+" / "+v;
                for(var b:p) {
                    assertNull(mapa.put(b.pos(),b),ctx);
                    assertTrue(Math.hypot(b.x(),b.z())<=Regras.raioTerritorio(n),ctx);
                    if(b.estado().contains("_bed["))camas.put(b.pos(),b.estado());
                }
                assertEquals(2*PlantaAldeia.casasPara(n),camas.size(),ctx);
                antigas.forEach((k,value)->assertEquals(value,camas.get(k),ctx+" cama movida "+k));
                for(var b:p)if(b.estado().contains("part=foot")) {
                    int dx=b.estado().contains("facing=east")?1:b.estado().contains("facing=west")?-1:0;
                    int dz=b.estado().contains("facing=south")?1:b.estado().contains("facing=north")?-1:0;
                    var head=mapa.get((b.x()+dx)+","+b.y()+","+(b.z()+dz));
                    assertNotNull(head,ctx+" cabeceira ausente");assertTrue(head.estado().contains("part=head"),ctx);
                    for(int dy=1;dy<=2;dy++) {
                        var acima=mapa.get(b.x()+","+(b.y()+dy)+","+b.z());
                        assertTrue(acima==null||Set.of("air","water").contains(acima.estado()),ctx+" cama obstruída "+b.pos());
                    }
                }
                antigas=camas;
            }
        }
    }
    @Test void portasDasMoradiasTemPatamarConectandoACaminhos() {
        for(var r:Raca.values())for(int n:new int[]{2,3,5})for(long seed:new long[]{18,73}) {
            var plano=plano(r,n,seed,VariacaoBase.TRADICIONAL);
            Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();plano.forEach(b->mapa.put(b.pos(),b));
            for(var b:plano)if(b.grupo().startsWith("casa_")&&b.estado().contains("_door[")&&b.estado().contains("half=lower")) {
                int dx=b.estado().contains("facing=east")?1:b.estado().contains("facing=west")?-1:0;
                int dz=b.estado().contains("facing=south")?1:b.estado().contains("facing=north")?-1:0;
                for(int passo=1;passo<=2;passo++) {
                    var piso=mapa.get((b.x()+passo*dx)+","+(b.y()-1)+","+(b.z()+passo*dz));
                    assertNotNull(piso,r+" nível "+n+" porta sem patamar "+b.pos());
                    assertFalse(Set.of("air","water").contains(piso.estado()));
                }
            }
        }
    }
    @Test void casasPossuemOrientacoesDistintasEProjetosDeterministas() {
        Set<List<PlantaAldeia.Bloco>> projetos=new HashSet<>();
        for(var v:VariacaoBase.values())for(long s=0;s<12;s++) {
            var p=plano(Raca.HUMANO,3,s,v);assertEquals(p,plano(Raca.HUMANO,3,s,v));assertTrue(projetos.add(p));
            assertTrue(p.stream().filter(b->b.estado().contains("part=foot")).map(b->b.estado().split("facing=")[1].split(",")[0]).distinct().count()>=3);
        }
    }
    @Test void geradoresSalvosContinuamSeparadosDaNovaArquitetura() {
        for(var r:Raca.values()) {
            assertEquals(PlantaReferencias.desenhar(r,3,VariacaoBase.TRADICIONAL,18,AmbienteBase.PADRAO),PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL,18L,AmbienteBase.PADRAO,2));
            assertNotEquals(plano(r,3,18,VariacaoBase.TRADICIONAL),PlantaReferencias.desenhar(r,3,VariacaoBase.TRADICIONAL,18,AmbienteBase.PADRAO));
        }
    }
    @Test void familiasPossuemEstruturasPropriasEPerimetroNaoSeMove() {
        assertTrue(plano(Raca.GNOMO,2,18,VariacaoBase.TRADICIONAL).stream().anyMatch(b->b.grupo().startsWith("casa_")&&b.estado().equals("grass_block")&&b.y()>5));
        assertTrue(plano(Raca.ANAO,2,18,VariacaoBase.TRADICIONAL).stream().anyMatch(b->b.grupo().startsWith("casa_")&&b.estado().contains("half=top")));
        assertTrue(plano(Raca.TRITAO,2,18,VariacaoBase.TRADICIONAL).stream().anyMatch(b->b.estado().equals("chiseled_quartz_block")));
        var a=plano(Raca.HUMANO,4,18,VariacaoBase.TRADICIONAL);var b=plano(Raca.HUMANO,5,18,VariacaoBase.TRADICIONAL);
        assertEquals(a.stream().filter(x->x.grupo().equals("defesas")).toList(),b.stream().filter(x->x.grupo().equals("defesas")).toList());
    }
}
