package br.reinos.colonia;
import java.util.*;
public final class RegistroHuts {
 private final Map<String,Hut> huts=new LinkedHashMap<>();
 RegistroHuts copia(){
  RegistroHuts copia=new RegistroHuts();
  copia.huts.putAll(huts);
  return copia;
 }
 public Collection<Hut> todas(){return List.copyOf(huts.values());}
 public Optional<Hut> obter(String id){return Optional.ofNullable(huts.get(id));}
 public List<Hut> doReino(String reino){return huts.values().stream().filter(h->h.reinoId().equals(reino)).toList();}
 public void registrar(Hut hut){
  Objects.requireNonNull(hut);
  for(Hut outra:huts.values()) if(!outra.id().equals(hut.id())){
   if(outra.reinoId().equals(hut.reinoId())&&outra.mundo().equals(hut.mundo())&&outra.area().sobrepoe(hut.area()))throw new IllegalArgumentException("Áreas sobrepostas");
   if(outra.reinoId().equals(hut.reinoId())&&outra.trabalhadores().stream().anyMatch(hut.trabalhadores()::contains))throw new IllegalArgumentException("Trabalhador ocupado");
   if(outra.mundo().equals(hut.mundo())&&outra.inventarios().stream().anyMatch(hut.inventarios()::contains))throw new IllegalArgumentException("Inventário ocupado");
  }
  Hut antiga=huts.get(hut.id());
  if(antiga!=null&&(!antiga.reinoId().equals(hut.reinoId())||antiga.tipo()!=hut.tipo()))throw new IllegalArgumentException("Identidade ocupada");
  huts.put(hut.id(),hut);
 }
 public void apagar(String id){huts.remove(id);}
 public boolean podeEvoluir(String id,int nivelReino,Set<String> presentes,Set<String> requisitos){Hut h=huts.get(id);return h!=null&&h.nivel()<5&&nivelReino>=h.nivel()+1&&presentes.containsAll(requisitos);}
}
