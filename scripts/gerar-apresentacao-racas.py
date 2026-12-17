#!/usr/bin/env python3
"""Gera o guia de apresentação a partir de docs/racas/apresentacao.json.

Ferramenta editorial; requer ReportLab e fontes DejaVu. Não gera o JAR.
"""
from pathlib import Path
from html import escape
import argparse
import json
import re

from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import SimpleDocTemplate, Paragraph, Table, TableStyle, Spacer, PageBreak, Flowable
from reportlab.lib import colors
from reportlab.lib.styles import ParagraphStyle

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--saida', type=Path, default=ROOT/'docs/racas/REINOS-PERSONAGENS-E-ARMAS.pdf')
parser.add_argument('--fontes', type=Path, default=Path('/usr/share/fonts/truetype/dejavu'))
args = parser.parse_args()
data = json.loads((ROOT/'docs/racas/apresentacao.json').read_text())
perfis_java = re.findall(r'^    (\w+)\("([^"]+)", Papel\.(\w+), "([^"]+)", "([^"]+)"\)',
    (ROOT/'src/main/java/br/reinos/modelo/PerfilRacial.java').read_text(), re.M)
assert len(data['racas']) == len(perfis_java) == 20, 'Catálogo incompleto'
for r, perfil in zip(data['racas'], perfis_java):
    assert (r['perfil']['chave'], r['nome'], r['perfil']['grupo'], r['perfil']['principal'], r['perfil']['secundario']) == perfil, 'Perfis do PDF e do menu divergiram'
    assert len(r['arma']['tiers']) == 3, 'Arma sem os três tiers'
for name, file in [('Body','DejaVuSans.ttf'),('Bold','DejaVuSans-Bold.ttf'),('Display','DejaVuSerif.ttf'),('Title','DejaVuSerif-Bold.ttf')]:
    pdfmetrics.registerFont(TTFont(name,str(args.fontes/file)))
pdfmetrics.registerFontFamily('Body', normal='Body', bold='Bold', italic='Body', boldItalic='Bold')
NAVY=colors.HexColor('#142B35');TEAL=colors.HexColor('#176962');GOLD=colors.HexColor('#A6782C')
GRAY=colors.HexColor('#596B73');LIGHT=colors.HexColor('#EFF3F3');RED=colors.HexColor('#8B3D3D')
WHITE=colors.white
PW,PH=595.276,841.89; WIDTH=PW-96
styles={
 'title':ParagraphStyle('title',fontName='Title',fontSize=26,leading=33,textColor=NAVY,spaceAfter=12),
 'deck':ParagraphStyle('deck',fontName='Body',fontSize=11,leading=16,textColor=GRAY,spaceAfter=11),
 'body':ParagraphStyle('body',fontName='Body',fontSize=10,leading=14.6,textColor=NAVY,spaceAfter=8),
 'small':ParagraphStyle('small',fontName='Body',fontSize=8.4,leading=12,textColor=GRAY,spaceAfter=6),
 'h':ParagraphStyle('h',fontName='Bold',fontSize=11.5,leading=16,textColor=TEAL,spaceBefore=10,spaceAfter=7,keepWithNext=True),
 'weak':ParagraphStyle('weak',fontName='Bold',fontSize=11.5,leading=16,textColor=RED,spaceBefore=10,spaceAfter=7,keepWithNext=True),
 'tier':ParagraphStyle('tier',fontName='Title',fontSize=16,leading=22,textColor=GOLD,spaceBefore=15,spaceAfter=8,keepWithNext=True),
 'table':ParagraphStyle('table',fontName='Body',fontSize=8.3,leading=11.7,textColor=NAVY),
 'th':ParagraphStyle('th',fontName='Bold',fontSize=8.2,leading=11.7,textColor=WHITE),
 'label':ParagraphStyle('label',fontName='Bold',fontSize=8,leading=12,textColor=GOLD,spaceAfter=7),
}
def p(s,style='body'):return Paragraph(escape(s),styles[style])
def item(label,s):return Paragraph('<b>'+escape(label)+'.</b> '+escape(s),styles['body'])
def table(rows,widths):
    t=Table([[p(str(v),'th' if n==0 else 'table') for v in row] for n,row in enumerate(rows)],colWidths=widths)
    t.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),NAVY),('ROWBACKGROUNDS',(0,1),(-1,-1),[WHITE,LIGHT]),
                          ('VALIGN',(0,0),(-1,-1),'TOP'),('TOPPADDING',(0,0),(-1,-1),6),('BOTTOMPADDING',(0,0),(-1,-1),6),
                          ('LEFTPADDING',(0,0),(-1,-1),8),('RIGHTPADDING',(0,0),(-1,-1),8)]))
    return t
class Anchor(Flowable):
    def __init__(self,key,title):super().__init__();self.key=key;self.title=title;self.width=self.height=0
    def draw(self):self.canv.bookmarkPage(self.key);self.canv.addOutlineEntry(self.title,self.key,0,False)
class Cover(Flowable):
    def __init__(self):super().__init__();self.width=WIDTH;self.height=690
    def draw(self):
        c=self.canv;c.setFillColor(NAVY);c.rect(-48,-100,PW,PH+100,fill=1,stroke=0)
        c.setStrokeColor(GOLD);c.rect(-22,-44,PW-52,PH-67,fill=0,stroke=1)
        c.setFillColor(GOLD);c.setFont('Bold',10);c.drawString(0,638,'GUIA DE PERSONAGENS  /  EDIÇÃO 02')
        c.setFillColor(WHITE);c.setFont('Title',45);c.drawString(0,482,'REINOS')
        c.setFont('Display',24);c.drawString(0,430,'20 raças. Muitos jeitos de jogar.')
        c.setStrokeColor(GOLD);c.line(0,398,WIDTH,398)
        c.setFont('Body',12)
        for y,text in [(354,'Perfis de combate e identidade'),(325,'Pontos fortes, pontos fracos e habilidades'),(296,'Uma arma permanente: tiers 1, 2 e 3'),(267,'Poderes disponíveis desde a entrada no mundo')]:c.drawString(0,y,text)
        c.setFillColor(GOLD);c.setFont('Bold',11);c.drawString(0,157,'ESCOLHA O ESTILO. A CLASSE CONTINUA LIVRE.')
        c.setFillColor(colors.HexColor('#CCD7D9'));c.setFont('Body',9)
        c.drawString(0,108,'Apresentação do design das raças e armas discutido na conversa.')
        c.drawString(0,88,'As propostas pendentes e os limites de validação estão identificados.')
        c.drawString(0,68,'Não contém capturas de jogo ou comprovação de modelos implementados.')
def footer(c,doc):
    if doc.page==1:return
    c.saveState();c.setFillColor(GRAY);c.setFont('Bold',7.5)
    c.drawString(48,PH-29,'REINOS  /  PERSONAGENS E ARMAS')
    c.setFont('Body',7);c.drawRightString(PW-48,PH-29,'GUIA DE DESIGN • EDIÇÃO 02')
    c.setStrokeColor(GOLD);c.line(48,PH-39,PW-48,PH-39)
    c.setStrokeColor(LIGHT);c.line(48,40,PW-48,40)
    c.setFillColor(GRAY);c.drawString(48,26,'1 coração = 2 pontos de vida  •  O perfil não limita a classe')
    c.drawRightString(PW-48,26,str(doc.page));c.restoreState()

story=[Cover(),PageBreak(),Anchor('perfis','Perfis de combate'),p('Encontre seu estilo','title'),
       p('O perfil descreve como a raça se destaca. Você continua livre para escolher classe e equipamento.','deck')]
rows=[['Raça','Perfil principal','Destaque']]
for r in data['racas']:
    rows.append([r['nome'],r['perfil']['principal'],r['perfil']['secundario']])
story.append(table(rows,[WIDTH*.28,WIDTH*.32,WIDTH*.40]))
story += [Spacer(1,10),p('Cada raça tem duas páginas: personagem e arma. As fichas começam na página 4, na ordem da tabela. Use os marcadores do PDF para navegar.','small')]
story += [PageBreak(),Anchor('progressao','Habilidades e evolução'),p('Poderes desde o início','title'),
          p('Você entra no mundo com acesso às habilidades de sua raça e às três habilidades de sua classe. A vila melhora o kit que você já tem.','deck'),
          p('A evolução não exige esperar a Cidade ou o Reino para poder usar uma habilidade. Quem ainda não pertence a uma vila usa os valores do Acampamento.'),
          table([['Nível da vila','Potência','Duração','Recarga']]+[[v['nome'],f"{v['potencia']}%",f"{v['duracao']}%",f"{v['recarga']}%"] for v in data['progressao']], [WIDTH*.37,WIDTH*.21,WIDTH*.21,WIDTH*.21]),
          p('Como interpretar','h'),
          item('Potência','A curva amplia dano e curas quantificáveis das habilidades. Durações de benefícios, controles e invocações também podem crescer; os níveis dos efeitos de poção não sobem automaticamente.'),
          item('Exemplo','Uma habilidade de 8 pontos de dano chega a 11,2 no Reino. Um controle de 1,5 s chega a 1,8 s. Uma recarga de 15 s cai para 12 s, antes de modificadores de talentos.'),
          item('Identidade preservada','Vida base, tamanho, imunidades, gatilhos e fraquezas raciais não desaparecem com a vila. Preparação, alcance e limiares de vida não são ampliados automaticamente pela curva.'),
          item('Armas','Todas as armas começam no tier 1, são inquebráveis e mantêm sua identidade ao evoluir para os tiers 2 e 3. Evoluir a arma é diferente de liberar as habilidades. Os custos e requisitos finais das armas ainda não foram fechados.'),
          p('O que está sendo apresentado','h'),
          p('As fichas descrevem o redesign discutido, não todos os efeitos já disponíveis na versão atual do servidor. O menu deve mostrar as forças e fraquezas realmente ativas na versão instalada. A nova curva está preparada para as habilidades existentes e para receber os novos kits.'),
          p('As armas de Fada, Múmia, Saci, Anansi, Kitsune, Valhalla e Arbóreo ainda são propostas sem confirmação individual registrada. Os cinco novos kits e seus modelos continuam sujeitos à implementação e teste. Nenhum JAR final foi instalado.','small')]

for i,r in enumerate(data['racas'],1):
    profile=r['perfil'];a=r['arma']
    story += [PageBreak(),Anchor('r'+str(i),r['nome']),p(f'PERSONAGEM {i:02d} / 20','label'),p(r['nome'],'title'),
              p(profile['principal']+'  •  '+profile['secundario'],'deck'),
              table([['Vida base','Arma inicial — tier 1'],[r['vida'],a['nome']]],[WIDTH*.25,WIDTH*.75]),
              Spacer(1,9),p(r['identidade']),p('Pontos fortes e passivas','h')]
    for label,text in r['passivas']:story.append(item(label,text))
    if r['ativas']:
        story.append(p('Habilidades ativas','h'))
        for label,text in r['ativas']:story.append(item(label,text))
    story.append(p('Pontos fracos e contrajogo','weak'))
    for text in r['fraquezas']:story.append(p(text))
    if r['nome']=='Saci':story.append(p('Requisito visual: uma perna de verdade, com movimento em saltos e câmera estável. O saltitar cosmético não ativa o Golpe Pererê.','small'))
    story += [PageBreak(),Anchor('arma'+str(i),a['nome']),p(r['nome'].upper()+' / ARMA PERMANENTE','label'),
              p(a['nome'],'title'),p('A mesma arma acompanha o personagem e evolui em três tiers.','deck')]
    danos=re.findall(r'\d+(?:,\d+)?',a['dano'])[:3]
    ritmos=re.findall(r'\d+(?:,\d+)?',a['ritmo'])[:3]
    for tier in range(3):
        story.append(p(f'Tier {tier+1}','tier'))
        stats=f'Dano: {danos[tier]} pontos por acerto'
        if 'mágico' in a['dano']: stats += ' (mágico)'
        if len(ritmos)==3:
            stats+=f"  •  {'Intervalo' if 'disparo' in a['ritmo'] else 'Ataques/s'}: {ritmos[tier]}"+(' s' if 'disparo' in a['ritmo'] else '')
        elif ritmos:
            stats+='  •  '+a['ritmo']
        else:stats+='  •  Carregamento normal de arco'
        story.append(p(stats,'small'));story.append(p(a['tiers'][tier]))
    story += [p('Como usar e limites','h'),p(a['comum']),item('Alcance',a['alcance']),p(a['limites'],'small')]
    if a['status'].startswith('Proposta'):story.append(p('Proposta de arma: confirmação individual ainda pendente.','small'))
    if r['nome']=='Vampiro':story.append(p('Presas Sanguinárias aprovadas em substituição ao Florete Carmesim. Visual e seleção da mordida ainda exigem protótipo no cliente.','small'))

args.saida.parent.mkdir(parents=True,exist_ok=True)
doc=SimpleDocTemplate(str(args.saida),pagesize=(PW,PH),leftMargin=48,rightMargin=48,topMargin=58,bottomMargin=53,
                      title='REINOS — Personagens e armas: 20 raças',author='Projeto REINOS',subject='Perfis, forças, fraquezas, armas tier 1 a 3 e evolução das habilidades')
doc.build(story,onFirstPage=footer,onLaterPages=footer)
print(args.saida)
