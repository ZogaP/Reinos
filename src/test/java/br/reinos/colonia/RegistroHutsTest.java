package br.reinos.colonia;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class RegistroHutsTest {
 @Test void registraPersisteEExigeEvolucao() throws Exception {
  Area a=Area.entre(0,0,0,3,3,3);Hut h=new Hut("sede-1","reino","world",Hut.Tipo.SEDE,1,1,1,1,a,List.of(1),List.of("world:1:1:1"));
  RegistroHuts r=new RegistroHuts();r.registrar(h);assertFalse(r.podeEvoluir(h.id(),1,Set.of(),Set.of("casa")));assertTrue(r.podeEvoluir(h.id(),2,Set.of("casa"),Set.of("casa")));
  Path p=Files.createTempDirectory("huts").resolve("huts.yml");ArquivoHuts.salvar(p,r);assertEquals(h,ArquivoHuts.carregar(p).obter(h.id()).orElseThrow());
  assertThrows(IllegalArgumentException.class,()->r.registrar(new Hut("outra","reino","world",Hut.Tipo.LENHADOR,2,1,1,1,a,List.of(),List.of())));
  assertEquals(2,h.evoluir().nivel());
 }
 @Test void apagarLiberaAreaTrabalhadorEDeposito() {
  Area a=Area.entre(0,0,0,3,3,3);
  Hut errada=new Hut("hut-1","reino","world",Hut.Tipo.ARMAZEM,1,1,1,1,a,List.of(1),List.of("1:1:2"));
  Hut nova=new Hut("hut-2","reino","world",Hut.Tipo.ARMAZEM,2,1,1,1,a,List.of(1),List.of("1:1:2"));
  RegistroHuts r=new RegistroHuts();r.registrar(errada);
  assertThrows(IllegalArgumentException.class,()->r.registrar(nova));
  r.apagar("hut-1");
  assertTrue(r.obter("hut-1").isEmpty());
  r.registrar(nova);
  assertEquals(List.of(nova),r.doReino("reino"));
 }
}
