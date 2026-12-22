package br.reinos.dados;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.bukkit.configuration.file.YamlConfiguration;

public final class ArquivoAtomico {
   private ArquivoAtomico() {
   }

   public static void salvar(YamlConfiguration dados, File arquivo) throws IOException {
      Path destino = arquivo.toPath().toAbsolutePath();
      Files.createDirectories(destino.getParent());
      Path temp = Files.createTempFile(destino.getParent(), arquivo.getName(), ".tmp");

      try {
         Files.writeString(temp, dados.saveToString(), StandardCharsets.UTF_8);

         try {
            Files.move(temp, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException var8) {
            Files.move(temp, destino, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temp);
      }
   }
}
