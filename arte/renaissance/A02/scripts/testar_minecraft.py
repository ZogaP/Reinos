"""Abre o cliente 26.3 num diretório isolado (nunca em mundos existentes) com o pack experimental ativo.
   python testar_minecraft.py [nome-do-mundo]   -> entra direto no mundo, se existir no diretório isolado"""
import json, shutil, subprocess, sys
from pathlib import Path
A = Path(__file__).resolve().parents[1]
I = Path(r'C:\Users\Administrator\curseforge\minecraft\Install')       # somente leitura
G = Path(r'D:\REINOS\workspace\mc-teste-a02')                          # diretório isolado
J = Path(r'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot\bin\java.exe')
d = json.load(open(I / 'versions/26.3/26.3.json', encoding='utf8'))
def ok(l):
    r = l.get('rules')
    return 'arm64' not in l['name'] and (not r or any(x['action'] == 'allow' and x.get('os', {}).get('name', 'windows') == 'windows' for x in r))
cp = [str(I / 'libraries' / l['downloads']['artifact']['path']) for l in d['libraries'] if ok(l) and 'artifact' in l.get('downloads', {})] + [str(I / 'versions/26.3/26.3.jar')]
(G / 'resourcepacks').mkdir(parents=True, exist_ok=True); (G / 'nat').mkdir(exist_ok=True)
shutil.copyfile(A / 'resource-pack/REINOS-A02-experimental.zip', G / 'resourcepacks/REINOS-A02-experimental.zip')
if not (G / 'options.txt').exists():
    (G / 'options.txt').write_text('\n'.join(['resourcePacks:["vanilla","file/REINOS-A02-experimental.zip"]', 'lang:pt_br', 'onboardAccessibility:false', 'tutorialStep:none', 'pauseOnLostFocus:false', 'skipMultiplayerWarning:true', 'guiScale:3', 'renderDistance:6', 'maxFps:60', 'soundCategory_master:0.0', 'narrator:0', 'fullscreen:false']) + '\n', encoding='utf8')
n = str(G / 'nat')
args = [str(J), '-Xmx3G', '-XX:StackShadowPages=32', '--enable-native-access=ALL-UNNAMED', '--add-exports', 'java.base/jdk.internal.misc=ALL-UNNAMED', f'-Djava.library.path={n}', f'-Djna.tmpdir={n}', f'-Dorg.lwjgl.system.SharedLibraryExtractPath={n}', f'-Dio.netty.native.workdir={n}',
        '-cp', ';'.join(cp), d['mainClass'], '--username', 'TesteA02', '--version', '26.3', '--gameDir', str(G), '--assetsDir', str(I / 'assets'), '--assetIndex', '34', '--uuid', '0' * 32, '--accessToken', '0', '--versionType', 'teste', '--width', '1600', '--height', '900']
if len(sys.argv) > 1: args += ['--quickPlaySingleplayer', sys.argv[1]]
p = subprocess.Popen(args, cwd=G, stdout=open(G / 'saida.log', 'w'), stderr=subprocess.STDOUT)
(G / 'pid.txt').write_text(str(p.pid)); print('PID', p.pid)
