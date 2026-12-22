"""Writes the customisable sound list (xlsx) and a ready resource pack holding every current sound. Usage: python3 tools/sound_list.py outdir"""
import json,glob,sys,os,subprocess,zipfile,re
from concurrent.futures import ThreadPoolExecutor
from openpyxl import Workbook
from openpyxl.styles import Font,Alignment
out=sys.argv[1]; os.makedirs(out,exist_ok=True); A='src/main/resources/assets/dontmove/'
s=json.load(open(A+'sounds.json')); lang=json.load(open('src/main/lang/audio.json')); d={}
for f in sorted(glob.glob('tools/assets/sounds/*.txt')):
    for l in open(f,encoding='utf8'):
        if '|' in l and l[0]!='#':
            p=[x.strip() for x in l.split('|')]
            if p[0] not in d or not f.endswith('audio.txt'): d[p[0]]=p[1]
pa=[l.strip() for l in open('tools/assets/pa_lines.txt',encoding='utf8') if l.strip()]
def desc(k):
    if k in d: return d[k]
    if k=='pa.chime': return 'chime before a speaker announcement'
    if k.startswith('pa.line_'): return 'speaker announcement: "%s"'%pa[int(k.split('_')[1])]
    if k.startswith('ambient.'): n=k.split('.')[1].replace('_',' '); return 'background loop, '+{'deck':'the whole station','shuttle':'the lobby shuttle'}.get(n,n)
    return ''
G={'alien':'Alien','weapon':'Weapons','item':'Item handling','prop':'Props','player':'Player','step':'Footsteps','body':'Ragdolls','round':'Round and menus','task':'Jobs','station':'Station hazards','ambient':'Ambience','pa':'Announcements','lobby':'Lobby'}
files=sorted({x['name'].split(':')[1] for v in s.values() for x in v['sounds']})
def dur(f): return f,float(subprocess.run(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',A+'sounds/'+f+'.ogg'],capture_output=True,text=True).stdout)
D=dict(ThreadPoolExecutor(4).map(dur,files))
wb=Workbook(); w=wb.active; w.title='Sounds'; w.append(['Group','Sound','What it is','Caption in game','Versions','Seconds','Files to replace'])
for g in G:
    for k in sorted((k for k in s if k.split('.')[0]==g),key=lambda k:[int(x) if x.isdigit() else x for x in re.split(r'(\d+)',k)]):
        fs=[x['name'].split(':')[1] for x in s[k]['sounds']]; t=desc(k); t=t[:1].upper()+t[1:]
        w.append([G[g],k,t,lang.get('subtitles.dontmove.'+k,''),len(fs),round(max(D[f] for f in fs),1),fs[0]+'.ogg'+(' to '+fs[-1].split('/')[-1]+'.ogg' if len(fs)>1 else '')])
        assert t,k
for c in w[1]: c.font=Font(bold=True)
for c,x in zip('ABCDEFG',(17,25,62,30,9,9,44)): w.column_dimensions[c].width=x
for r in w.iter_rows(min_row=2): r[2].alignment=Alignment(wrap_text=True,vertical='top')
w.freeze_panes='A2'; wb.save(out+'/Dont Move sounds.xlsx')
with zipfile.ZipFile(out+'/Dont-Move-sound-pack.zip','w',zipfile.ZIP_STORED) as z:
    z.writestr('pack.mcmeta',json.dumps({'pack':{'description':"Don't Move custom sounds",'pack_format':34}}))
    z.writestr('README.txt',"Don't Move sound pack\n\nEvery sound of the mod is in assets/dontmove/sounds. Replace a file with your own and keep the same name and folder.\nFormat: .ogg (Vorbis), mono. Stereo files play at full volume everywhere instead of from a place.\nDelete the files you do not change; the mod then uses its own.\nPut this zip in .minecraft/resourcepacks, then Options > Resource Packs. Every player needs the pack to hear it.\nWhile the game runs, F3+T reloads your changes if the pack is an unzipped folder.\n")
    for f in files: z.write(A+'sounds/'+f+'.ogg','assets/dontmove/sounds/'+f+'.ogg')
print(w.max_row-1,'sounds',len(files),'files')
