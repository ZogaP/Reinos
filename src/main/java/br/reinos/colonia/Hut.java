package br.reinos.colonia;
import java.util.*;
public record Hut(String id,String reinoId,String mundo,Tipo tipo,int x,int y,int z,int nivel,Area area,List<Integer> trabalhadores,List<String> inventarios) {
 public enum Tipo { SEDE,RESIDENCIA,LENHADOR,ARMAZEM,CONSTRUTOR }
 public Hut {
  if(id==null||id.isBlank()||reinoId==null||reinoId.isBlank()||mundo==null||mundo.isBlank()||tipo==null||area==null||nivel<1||nivel>5||!area.contem(x,y,z)) throw new IllegalArgumentException("Hut inválida");
  trabalhadores=List.copyOf(trabalhadores); inventarios=List.copyOf(inventarios);
  if(new HashSet<>(trabalhadores).size()!=trabalhadores.size()||new HashSet<>(inventarios).size()!=inventarios.size()) throw new IllegalArgumentException("Vínculo duplicado");
 }
 public Hut evoluir(){if(nivel==5)throw new IllegalStateException("Nível máximo");return new Hut(id,reinoId,mundo,tipo,x,y,z,nivel+1,area,trabalhadores,inventarios);}
}
