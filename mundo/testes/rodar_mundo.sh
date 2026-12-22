#!/bin/sh
# servidor 26.1.2 de teste do zero, com REINOS + REINOS Mundo (variante 26.1) e gerador no mundo novo; roda o teste do Mundo
echo "stop" >> /tmp/srv261_keep; sleep 10; pkill -f "tail -f /tmp/srv261_keep"; sleep 1
for p in $(pgrep -f "server261" ); do kill $p 2>/dev/null; done
sh /home/claude/bot/build261.sh; /home/claude/bot/build_mundo261.sh >/dev/null
cd /home/claude/server261 && rm -rf plugins/Reinos plugins/ReinosMundo plugins/ReinosMundo*.jar world world_nether world_the_end reinos_origens
cp /tmp/pl261/target/Reinos-0.1.0.jar plugins/; cp /tmp/ReinosMundo-261.jar plugins/
python3 - <<'P'
import re
s=open('bukkit.yml').read()
s=re.sub(r'\nworlds:.*?(?=\n\S|\Z)','',s,flags=re.S)
open('bukkit.yml','w').write(s+'\nworlds:\n  world:\n    generator: ReinosMundo\n')
P
: > /tmp/srv261_keep
setsid nohup sh -c 'tail -f /tmp/srv261_keep | /opt/jdk25/bin/java -Xms1G -Xmx3G -jar paper.jar --nogui' > run.log 2>&1 &
for i in $(seq 1 100); do sleep 3; [ $(grep -c "Reino NPC" run.log) -ge 4 ] && break; done
grep -E "ReinosMundo|ERROR" run.log | sed 's/\x1b\[[0-9;]*m//g' | head
sleep 25
cd /home/claude/bot && timeout 600 node mundo.js 2>&1 | grep -vE "^\s+at "
grep -E "has not responded|Exception|ERROR" /home/claude/server261/run.log | head -5
