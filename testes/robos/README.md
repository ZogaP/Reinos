# Testes com jogadores-robô

Os robôs são clientes de verdade ([mineflayer](https://github.com/PrismarineJS/mineflayer)): entram, escolhem origem no provador, digitam comandos, clicam em menus, batem e arremessam poções.

**Só em servidor descartável.** O teste avança o relógio do REINOS, funda reinos, declara guerra e invoca monstros.

## Limite de versão

O mineflayer 4.39 conecta até a 26.1. Por isso o teste roda num **Paper 26.1.2** com o mesmo JAR, trocando apenas `api-version` para `'26.1'` no `plugin.yml` de dentro do JAR.

Nesse servidor, `EntityPotionEffectEvent.getEntity()` tem outra assinatura. O passivo **Tenacidade humana** dá `NoSuchMethodError` ali e não pode ser validado pelos robôs. No Paper 26.3 não há esse erro.

## Como rodar

1. Num Paper 26.1.2 de teste com mundo novo:
   - `server.properties`: `online-mode=false`, `server-port=25566`, whitelist desligada;
   - console lido de um arquivo:
     ```
     tail -f /tmp/srv261_keep | java -jar paper.jar --nogui
     ```
2. Aguarde os 4 reinos NPC aparecerem e espere uns 25 s (obras do começo).
3. Na pasta deste README:
   ```
   npm install
   REINOS_CONSOLE=/tmp/srv261_keep node jogabilidade.js
   ```

O resultado sai como `[OK]`/`[FALHOU]` por item, terminando em `=== Jogabilidade 0.5.0: N ok, M falhas ===`.
