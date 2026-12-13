"""Read-only historical source extraction; generated references stay under build/tmp."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import struct,subprocess,json

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'build/tmp/legacy-terrain-reference'
JAR=Path('E:/另一个PCl/.minecraft/versions/b1.8.1/b1.8.1.jar')
VF=Path('C:/Users/潘迈杰/.gradle/caches/modules-2/files-2.1/org.vineflower/vineflower/1.10.1/4f48c5947b21f9ebc743e7c80215ee839d3dc668/vineflower-1.10.1.jar')
def parent(data):
    s=BytesIO(data);s.read(8);count=struct.unpack('>H',s.read(2))[0];cp=[None]*count;i=1
    while i<count:
        tag=s.read(1)[0]
        if tag==1:cp[i]=s.read(struct.unpack('>H',s.read(2))[0]).decode('utf8',errors='replace')
        elif tag==7:cp[i]=struct.unpack('>H',s.read(2))[0]
        elif tag in (3,4,9,10,11,12,17,18):s.read(4)
        elif tag in (5,6):s.read(8);i+=1
        elif tag in (8,16,19,20):s.read(2)
        elif tag==15:s.read(3)
        else:raise ValueError(tag)
        i+=1
    s.read(4);return cp[cp[struct.unpack('>H',s.read(2))[0]]]
def main():
    OUT.mkdir(parents=True,exist_ok=True)
    with ZipFile(JAR) as source:
        names={n for n in source.namelist() if n.endswith('.class') and parent(source.read(n)) in ['rj','re']}
        names.update(n+'.class' for n in ['rj','adp','lh','ag','vh','ht','tg'])
        target=OUT/'selected-beta-classes.jar'
        with ZipFile(target,'w') as z:
            for n in sorted(names):z.writestr(n,source.read(n))
    print('Selected historical classes:',len(names),flush=True)
    result=subprocess.run(['E:/temurin-21/bin/java.exe','-Xmx1g','-jar',str(VF),'-log=ERROR',str(target),str(OUT/'decompiled')],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
    print(result.stdout[-1500:]);result.check_returncode()
    for archive in (OUT/'decompiled').glob('*.jar'):
        with ZipFile(archive) as z:
            for n in z.namelist():
                if n.endswith('.java'):(OUT/n).write_bytes(z.read(n))
    (OUT/'manifest.json').write_text(json.dumps({'source':str(JAR),'classes':sorted(names)},indent=2),encoding='utf8')
    print('References:',OUT)
if __name__=='__main__':main()
