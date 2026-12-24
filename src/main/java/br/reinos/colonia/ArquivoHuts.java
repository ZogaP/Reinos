package br.reinos.colonia;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
public final class ArquivoHuts {
 private ArquivoHuts(){}
 public static RegistroHuts carregar(Path arquivo){
  RegistroHuts registro=new RegistroHuts(); if(!Files.exists(arquivo))return registro;
  YamlConfiguration y=YamlConfiguration.loadConfiguration(arquivo.toFile());
  for(String id:y.getKeys(false)){
   String p=id+".";
   Area area=new Area(y.getInt(p+"minX"),y.getInt(p+"minY"),y.getInt(p+"minZ"),y.getInt(p+"maxX"),y.getInt(p+"maxY"),y.getInt(p+"maxZ"));
   registro.registrar(new Hut(id,y.getString(p+"reino"),y.getString(p+"mundo"),Hut.Tipo.valueOf(y.getString(p+"tipo")),y.getInt(p+"x"),y.getInt(p+"y"),y.getInt(p+"z"),y.getInt(p+"nivel"),area,y.getIntegerList(p+"trabalhadores"),y.getStringList(p+"inventarios")));
  }return registro;
 }
 public static void salvar(Path arquivo,RegistroHuts registro)throws IOException{
  YamlConfiguration y=new YamlConfiguration();
  for(Hut h:registro.todas()){
   String p=h.id()+"."; y.set(p+"reino",h.reinoId());y.set(p+"mundo",h.mundo());y.set(p+"tipo",h.tipo().name());y.set(p+"x",h.x());y.set(p+"y",h.y());y.set(p+"z",h.z());y.set(p+"nivel",h.nivel());
   y.set(p+"minX",h.area().minX());y.set(p+"minY",h.area().minY());y.set(p+"minZ",h.area().minZ());y.set(p+"maxX",h.area().maxX());y.set(p+"maxY",h.area().maxY());y.set(p+"maxZ",h.area().maxZ());y.set(p+"trabalhadores",h.trabalhadores());y.set(p+"inventarios",h.inventarios());
  }
  Files.createDirectories(arquivo.getParent()); Path tmp=arquivo.resolveSibling(arquivo.getFileName()+".tmp");Files.writeString(tmp,y.saveToString());
  try{Files.move(tmp,arquivo,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,arquivo,StandardCopyOption.REPLACE_EXISTING);}
 }
}
