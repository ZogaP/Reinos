package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlantaReferenciasTest {
    private List<PlantaAldeia.Bloco> plano(Raca r,int n,long seed) {
        return PlantaAldeia.desenhar(r,n,VariacaoBase.TRADICIONAL,seed,AmbienteBase.PADRAO,2);
    }
    @Test void projetoAntigoNaoMigraEProjetoFuturoNaoEReinterpretado() {
        for(var r:Raca.values()) {
            assertEquals(PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL,9L,AmbienteBase.PADRAO),PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL,9L,AmbienteBase.PADRAO,1));
            assertEquals(PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL),PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL,null,AmbienteBase.PADRAO,1));
        }
        assertThrows(IllegalArgumentException.class,()->PlantaAldeia.desenhar(Raca.HUMANO,1,VariacaoBase.TRADICIONAL,1L,AmbienteBase.PADRAO,5));
    }
    @Test void camasContinuamPareadasLivresEImoveisNosCincoEstagios() {
        for(var r:Raca.values())for(long seed:new long[]{18,73}) {
            Map<String,String> antigas=new HashMap<>();
            for(int n=1;n<=5;n++) {
                var plano=plano(r,n,seed);Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();Map<String,String> camas=new HashMap<>();
                for(var b:plano){assertNull(mapa.put(b.pos(),b));assertTrue(Math.hypot(b.x(),b.z())<=Regras.raioTerritorio(n));if(b.estado().contains("_bed["))camas.put(b.pos(),b.estado());}
                String contexto=r+" nível "+n+" seed "+seed;
                assertEquals(2*PlantaAldeia.casasPara(n),camas.size(),contexto);
                for(var a:antigas.entrySet())assertEquals(a.getValue(),camas.get(a.getKey()),contexto);
                for(var b:plano)if(b.estado().contains("part=foot")) {
                    assertTrue(mapa.get(b.x()+","+b.y()+","+(b.z()-1)).estado().contains("part=head"),contexto);
                    var acima=mapa.get(b.x()+","+(b.y()+1)+","+b.z());
                    assertTrue(acima==null||acima.estado().equals("air")||acima.estado().equals("water"),contexto+" cama obstruída em "+b.pos());
                    assertNotNull(mapa.get(b.x()+","+(b.y()-1)+","+b.z()),contexto+" cama sem piso");
                }
                antigas=camas;
            }
        }
    }
    @Test void haDiferencaRealEntreAcampamentoVilaEFortaleza() {
        var acampamento=plano(Raca.HUMANO,1,18);var vila=plano(Raca.HUMANO,2,18);var reino=plano(Raca.HUMANO,5,18);
        assertTrue(acampamento.stream().anyMatch(b->b.estado().equals("white_wool")));
        assertFalse(acampamento.stream().anyMatch(b->b.grupo().equals("palacio")));
        assertTrue(vila.stream().anyMatch(b->b.estado().contains("_stairs[")));
        assertTrue(vila.stream().anyMatch(b->b.grupo().equals("oficina")));
        assertTrue(reino.stream().anyMatch(b->b.grupo().equals("palacio")&&b.y()>15));
        assertTrue(reino.stream().anyMatch(b->b.grupo().equals("defesas")&&b.estado().startsWith("ladder")));
        assertTrue(reino.stream().anyMatch(b->b.estado().contains("wall_banner")));
        assertTrue(reino.size()>vila.size()*2);
        assertTrue(plano(Raca.HUMANO,4,18).stream().anyMatch(b->b.grupo().equals("defesas")&&Math.abs(b.x())==32));
    }
    @Test void fachadasPossuemDetalhesConstrutivosEnaoSomenteCubosColoridos() {
        for(var r:Raca.values()) {
            var plano=plano(r,2,18);
            assertTrue(plano.stream().anyMatch(b->b.estado().contains("slab[")),r.toString());
            assertTrue(plano.stream().anyMatch(b->b.estado().contains("glass_pane")),r.toString());
            assertTrue(plano.stream().anyMatch(b->b.estado().contains("wall_banner")),r.toString());
            assertTrue(plano.stream().anyMatch(b->b.grupo().equals("ruas")),r.toString());
        }
        assertTrue(plano(Raca.HUMANO,2,18).stream().anyMatch(b->b.estado().startsWith("dark_prismarine_stairs")));
        assertTrue(plano(Raca.GNOMO,2,18).stream().anyMatch(b->b.estado().equals("grass_block")));
        assertTrue(plano(Raca.ELFO,3,18).stream().anyMatch(b->b.grupo().equals("jardins")&&b.estado().contains("persistent=true")));
        assertTrue(plano(Raca.GOBLIN,2,18).stream().anyMatch(b->b.grupo().equals("casa_1")&&b.y()==0&&b.estado().contains("log")));
    }
    @Test void amostraDeSementesEAlternativasPermaneceDistintaEDeterminista() {
        Set<List<PlantaAldeia.Bloco>> distintos=new HashSet<>();
        for(long seed=0;seed<8;seed++)for(var opcao:VariacaoBase.values()) {
            var a=PlantaAldeia.desenhar(Raca.HUMANO,2,opcao,seed,AmbienteBase.PADRAO,2);
            assertTrue(distintos.add(a));assertEquals(a,PlantaAldeia.desenhar(Raca.HUMANO,2,opcao,seed,AmbienteBase.PADRAO,2));
        }
        assertEquals(24,distintos.size());
    }
    @Test void tritoesUsamPavilhoesMarinhosDesdeOInicio() {
        var a=plano(Raca.TRITAO,1,18);
        assertFalse(a.stream().anyMatch(b->b.estado().contains("wool")||b.estado().contains("campfire")));
        assertTrue(a.stream().anyMatch(b->b.estado().equals("quartz_pillar")));
        assertTrue(a.stream().anyMatch(b->b.estado().equals("sea_lantern")));
        assertTrue(a.stream().anyMatch(b->b.grupo().equals("fazenda")&&b.estado().contains("kelp")));
    }
    @Test void casasElevadasTemPatamarDeAcessoLigadoAoPlanoDeRuas() {
        for(var r:Raca.values())for(int n:new int[]{1,2,5}) {
            var plano=plano(r,n,73);Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();
            for(var b:plano)mapa.put(b.pos(),b);
            boolean tenda=n==1&&r!=Raca.TRITAO&&r!=Raca.MEIO_GIGANTE;
            for(var cama:plano)if(cama.estado().contains("part=foot")) {
                int cx=cama.x()-1,sy=cama.y()-1,cz=cama.z();
                int frente=cz+(n==1?4:5);
                var patamar=mapa.get(cx+","+sy+","+frente);
                assertNotNull(patamar,r+" nível "+n+" sem patamar para "+cama.grupo());
                assertFalse(patamar.estado().equals("air")||patamar.estado().equals("water"));
                if(!tenda)assertNotNull(mapa.get(cx+","+sy+","+(cz+4)),"Alpendre deve fechar o vão até a porta");
            }
        }
    }

}
