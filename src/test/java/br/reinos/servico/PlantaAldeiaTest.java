package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlantaAldeiaTest {
    @Test void persistenciaAntigaEFuturaTemFallbackSeguro() {
        assertEquals(VariacaoBase.TRADICIONAL,VariacaoBase.carregar(null));
        assertEquals(VariacaoBase.TRADICIONAL,VariacaoBase.carregar("formato_desconhecido"));
        for(var v:VariacaoBase.values()) {
            assertEquals(v,VariacaoBase.carregar(v.name()));
            assertEquals(v,v.seguinte(1).seguinte(-1));
        }
        assertEquals(VariacaoBase.TERRACOS,VariacaoBase.TRADICIONAL.seguinte(-1));
    }
    @Test void todasAsRacasENiveisGeramVariacoesDistintasEDeterministas() {
        for(var r:Raca.values())for(int n=1;n<=5;n++) {
            Set<List<PlantaAldeia.Bloco>> distintos=new HashSet<>();
            for(var v:VariacaoBase.values()) {
                var plano=PlantaAldeia.desenhar(r,n,v);
                assertFalse(plano.isEmpty());
                assertEquals(plano,PlantaAldeia.desenhar(r,n,v));
                distintos.add(plano);
            }
            assertEquals(3,distintos.size(),r+" nível "+n);
        }
    }
    @Test void plantasNaoDuplicamCoordenadasNemInvademForaDoTerritorio() {
        for(var r:Raca.values())for(int n=1;n<=5;n++)for(var v:VariacaoBase.values()) {
            var plano=PlantaAldeia.desenhar(r,n,v);
            Set<String> posicoes=new HashSet<>();
            for(var b:plano) {
                assertTrue(posicoes.add(b.pos()),b.pos());
                assertTrue(Math.hypot(b.x(),b.z())<=Regras.raioTerritorio(n));
                assertNotNull(b.grupo());
            }
        }
    }
    @Test void variacoesPreservamCamasPareadasEPontosDeTrabalho() {
        for(var r:Raca.values())for(int n=1;n<=5;n++) {
            var original=PlantaAldeia.desenhar(r,n);
            for(var v:VariacaoBase.values()) {
                Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();
                var plano=PlantaAldeia.desenhar(r,n,v);
                for(var b:plano)mapa.put(b.pos(),b);
                long camas=plano.stream().filter(b->b.estado().contains("_bed[")&&b.estado().contains("part=head")).count();
                assertEquals(PlantaAldeia.casasPara(n),camas,r+" "+n+" "+v);
                for(var b:original)if(b.y()==0||b.grupo().equals("fazenda")||b.grupo().equals("pedreira")||b.estado().contains("_bed["))
                    assertEquals(b,mapa.get(b.pos()),r+" "+n+" "+v+" "+b.pos());
                for(var b:plano)if(b.estado().contains("_bed[")&&b.estado().contains("part=foot")) {
                    var head=mapa.get(b.x()+","+b.y()+","+(b.z()-1));
                    assertNotNull(head);assertTrue(head.estado().contains("part=head"));
                }
            }
        }
    }
    @Test void coordenadasDasCasasNaoPodemSerMutadasPorQuemConsulta() {
        int[] casa=PlantaAldeia.casa(0);int x=casa[0];casa[0]=999;
        assertEquals(x,PlantaAldeia.casa(0)[0]);
    }
    @Test void arquiteturaTradicionalPermaneceIgualAReferencia041() throws Exception {
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        for(var r:Raca.values()){
            if(r==Raca.MUMIA||r==Raca.VAMPIRO)continue;
            for(int n=1;n<=5;n++)
                for(var b:PlantaAldeia.desenhar(r,n))md.update((r.name()+":"+n+":"+b.toString()+"\n").getBytes(StandardCharsets.UTF_8));
        }
        assertEquals("857f908e88073ae495d0d71ac01451840fe0a475917fd8b315a7cc97968739a3",HexFormat.of().formatHex(md.digest()));
    }
    private String assinatura(List<PlantaAldeia.Bloco> plano) throws Exception {
        var digest=MessageDigest.getInstance("SHA-256");
        for(var b:plano)digest.update((b.toString()+"\n").getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest.digest());
    }
    @Test void culturasPossuemSilhuetasPropriasEProjetosDaMesmaRacaNaoSaoClones() throws Exception {
        Set<PlantaRacial.Forma> formas=new HashSet<>();
        for(var r:Raca.values()) {
            if(r!=Raca.MUMIA&&r!=Raca.VAMPIRO) assertTrue(formas.add(PlantaRacial.cultura(r).forma()));
            Set<String> exemplos=new HashSet<>();
            for(long seed=0;seed<32;seed++) {
                var plano=PlantaAldeia.desenhar(r,1,VariacaoBase.TRADICIONAL,seed);
                assertTrue(exemplos.add(assinatura(plano)),r+" duplicou a semente "+seed);
                assertEquals(plano,PlantaAldeia.desenhar(r,1,VariacaoBase.TRADICIONAL,seed));
            }
        }
        assertEquals(13,formas.size());
    }
    @Test void opcaoMudaDistribuicaoENaoSomenteOTelhado() {
        for(var r:Raca.values()) {
            Set<Set<String>> distribuicoes=new HashSet<>();
            for(var v:VariacaoBase.values()) {
                Set<String> camas=new TreeSet<>();
                for(var b:PlantaAldeia.desenhar(r,1,v,42L))if(b.estado().contains("part=head"))camas.add(b.pos());
                distribuicoes.add(camas);
            }
            assertEquals(3,distribuicoes.size(),r.toString());
        }
    }
    @Test void projetosRaciaisPreservamCamasNoCrescimentoEAsMantemDentroDoTerritorio() {
        for(var r:Raca.values())for(var v:VariacaoBase.values())for(long seed:new long[]{0,1,42,-8}) {
            Map<String,String> camasAnteriores=new HashMap<>();
            for(int n=1;n<=5;n++) {
                var plano=PlantaAldeia.desenhar(r,n,v,seed);
                Map<String,PlantaAldeia.Bloco> mapa=new HashMap<>();
                Map<String,String> camas=new HashMap<>();
                for(var b:plano) {
                    assertNull(mapa.put(b.pos(),b));
                    assertTrue(Math.hypot(b.x(),b.z())<=Regras.raioTerritorio(n));
                    if(b.estado().contains("_bed["))camas.put(b.pos(),b.estado());
                }
                String contexto=r+" "+v+" semente "+seed+" nível "+n;
                assertEquals(2*PlantaAldeia.casasPara(n),camas.size(),contexto);
                for(var e:camasAnteriores.entrySet())assertEquals(e.getValue(),camas.get(e.getKey()),contexto);
                for(var b:plano)if(b.estado().contains("part=foot")) {
                    assertTrue(mapa.get(b.x()+","+b.y()+","+(b.z()-1)).estado().contains("part=head"),contexto);
                    assertEquals("air",mapa.get(b.x()+",2,"+b.z()).estado(),contexto+" cama obstruída");
                }
                camasAnteriores=camas;
            }
        }
    }
    @Test void savesSemSementeMantemExatamenteOGeradorAnterior() {
        for(var r:Raca.values())for(var v:VariacaoBase.values())
            assertEquals(PlantaAldeia.desenhar(r,2,v),PlantaAldeia.desenhar(r,2,v,null));
    }
    @Test void aldeiasAtlantesPossuemCupulasEMateriaisMarinhos() {
        var plano=PlantaAldeia.desenhar(Raca.TRITAO,1,VariacaoBase.TRADICIONAL,99L);
        assertTrue(plano.stream().anyMatch(b->b.estado().equals("light_blue_stained_glass")&&b.y()>4));
        assertTrue(plano.stream().anyMatch(b->b.estado().equals("kelp[age=0]")));
        assertFalse(plano.stream().anyMatch(b->b.estado().startsWith("wheat")||b.estado().startsWith("farmland")));
    }

    @Test void ambienteReconheceBiomasVanillaEChavesComNamespace() {
        assertEquals(AmbienteBase.CEREJEIRA,AmbienteBase.detectar("minecraft:cherry_grove"));
        assertEquals(AmbienteBase.CEREJEIRA,AmbienteBase.detectar("terralith:sakura_valley"));
        assertEquals(AmbienteBase.TAIGA,AmbienteBase.detectar("minecraft:old_growth_spruce_taiga"));
        assertEquals(AmbienteBase.CAVERNA_EXUBERANTE,AmbienteBase.detectar("minecraft:lush_caves"));
        assertEquals(AmbienteBase.PROFUNDEZAS,AmbienteBase.detectar("minecraft:deep_dark"));
        assertEquals(AmbienteBase.PADRAO,AmbienteBase.detectar("outro:bioma_desconhecido"));
        assertEquals(AmbienteBase.PADRAO,AmbienteBase.carregar(null));
        assertEquals(AmbienteBase.PADRAO,AmbienteBase.carregar("VERSAO_FUTURA"));
        for(var a:AmbienteBase.values())assertEquals(a,AmbienteBase.carregar(a.name()));
    }
    @Test void adaptacaoAmbientalMudaMateriaisSemMudarCamasNemFamiliaArquitetonica() {
        for(var r:new Raca[]{Raca.ELFO,Raca.ANAO}) {
            Set<List<PlantaAldeia.Bloco>> distintos=new HashSet<>();
            var contextos=r==Raca.ELFO?List.of(AmbienteBase.PADRAO,AmbienteBase.CEREJEIRA,AmbienteBase.TAIGA):List.of(AmbienteBase.PADRAO,AmbienteBase.CAVERNA_EXUBERANTE,AmbienteBase.PROFUNDEZAS);
            Set<String> camasBase=new TreeSet<>();
            for(var a:contextos) {
                var plano=PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL,9L,a);
                distintos.add(plano);
                Set<String> camas=new TreeSet<>();
                for(var b:plano)if(b.estado().contains("_bed["))camas.add(b.pos()+b.estado());
                if(camasBase.isEmpty())camasBase.addAll(camas);else assertEquals(camasBase,camas);
                assertEquals(PlantaRacial.cultura(r).forma(),PlantaRacial.cultura(r,a).forma());
                assertEquals(plano,PlantaAldeia.desenhar(r,3,VariacaoBase.TRADICIONAL,9L,a));
            }
            assertEquals(3,distintos.size());
        }
        assertEquals(PlantaAldeia.desenhar(Raca.HUMANO,2,VariacaoBase.TRADICIONAL,9L),PlantaAldeia.desenhar(Raca.HUMANO,2,VariacaoBase.TRADICIONAL,9L,AmbienteBase.CEREJEIRA));
    }
    @Test void modulosDeConvivioDefesaECultoAparecemNosNiveisPrevistos() {
        for(var r:Raca.values())for(int n=1;n<=5;n++) {
            var plano=PlantaAldeia.desenhar(r,n,VariacaoBase.TRADICIONAL,22L);
            Set<String> grupos=new HashSet<>();for(var b:plano)grupos.add(b.grupo());
            assertEquals(n>=3,grupos.contains("taverna"));
            assertEquals(n>=4,grupos.contains("vigia"));
            assertEquals(n>=5,grupos.contains("santuario"));
            if(n>=3)assertTrue(plano.stream().anyMatch(b->b.grupo().equals("taverna")&&b.estado().startsWith("barrel")));
            if(n>=4)assertTrue(plano.stream().anyMatch(b->b.grupo().equals("vigia")&&b.estado().startsWith("ladder")));
            if(n>=5)assertTrue(plano.stream().anyMatch(b->b.grupo().equals("santuario")&&b.estado().startsWith("lectern")));
        }
    }

}
