package br.reinos.dados;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import org.bukkit.configuration.file.YamlConfiguration;

public final class ArquivoDuravel {
   private ArquivoDuravel() {
   }

   public static void salvar(YamlConfiguration dados, File arquivo) throws IOException {
      Path destino = arquivo.toPath().toAbsolutePath();
      Path pasta = destino.getParent();
      Files.createDirectories(pasta);
      boolean substituido = false;
      // O provedor Windows do JDK não abre diretórios como FileChannel.
      // Mantemos o force do arquivo e a troca atômica em ambos os sistemas.
      try (FileChannel diretorio = File.separatorChar == '\\' ? null : FileChannel.open(pasta, StandardOpenOption.READ)) {
         Path temporario = Files.createTempFile(pasta, arquivo.getName(), ".tmp");
         try {
            ByteBuffer bytes = StandardCharsets.UTF_8.encode(dados.saveToString());
            try (FileChannel saida = FileChannel.open(temporario, StandardOpenOption.WRITE)) {
               while (bytes.hasRemaining()) {
                  saida.write(bytes);
               }
               saida.force(true);
            }

            Files.move(temporario, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            substituido = true;
            if (diretorio != null) diretorio.force(true);
         } finally {
            if (!substituido) {
               Files.deleteIfExists(temporario);
            }
         }
      } catch (IOException erro) {
         if (substituido) {
            throw new SubstituicaoSemConfirmacao(erro);
         }
         throw erro;
      }
   }

   public static final class SubstituicaoSemConfirmacao extends IOException {
      private SubstituicaoSemConfirmacao(IOException causa) {
         super("Arquivo substituído, mas a gravação do diretório não foi confirmada", causa);
      }
   }
}
