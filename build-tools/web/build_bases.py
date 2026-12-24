"""Compile one official base per edition; publish only after differential/JVM qualification.
Use --resolved-libraries only for a trusted existing Minecraft/Fabric dependency cache.
"""
import argparse, hashlib, json, shutil, subprocess, tempfile, zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
p=argparse.ArgumentParser()
p.add_argument('--site',type=Path,required=True)
p.add_argument('--resolved-libraries',type=Path)
p.add_argument('--samples',type=Path,help='Optional output folder for qualified example JARs.')
a=p.parse_args()
site=a.site.resolve();gen=site/'assets/generated'
metadata=json.loads((gen/'metadata.json').read_text())
target=next(t for t in json.loads((gen/'targets.json').read_text())['targets'] if t['status']=='official')
editions=('vanilla','chocolate')
def gradle(profiles={}):
    cmd=['sh','gradlew','--console=plain','--stacktrace']
    if a.resolved_libraries:cmd+=['--offline','-PresolvedLibraries='+str(a.resolved_libraries.resolve())]
    cmd+=[f'-P{e}Profile={profile}' for e,profile in profiles.items()]
    subprocess.run(cmd+['buildAllEditions'],cwd=ROOT,check=True)
def compare(generated, compiled):
    with zipfile.ZipFile(generated) as a,zipfile.ZipFile(compiled) as b:
        names=lambda z:{n for n in z.namelist() if not n.endswith('/')}
        assert names(a)==names(b),(names(a)-names(b),names(b)-names(a))
        for name in names(a):
            first,second=a.read(name),b.read(name)
            if name.endswith('.json'):
                assert json.loads(first)==json.loads(second),name
            else:
                assert first==second,name
        return len(names(a))
# Fail closed: do not advertise stale or partially qualified bases.
(gen/'forge-bases.json').write_text('{"bases": []}\n')
with tempfile.TemporaryDirectory(prefix='radianite-qualification-') as tmp:
    temp=Path(tmp)
    gradle({e:ROOT/'config/presets'/f'{e}.json' for e in editions})
    data={}
    for e in editions:
        jar=ROOT/'build/libs'/f'radianite-{e}-{metadata["versions"][e]}.jar'
        base=temp/jar.name
        shutil.copyfile(jar,base)
        subprocess.run(['node',str(ROOT/'build-tools/web/qualify-forge.mjs'),str(site),tmp,e,str(base)],cwd=ROOT,check=True)
        record=json.loads((temp/f'{e}-qualification.json').read_text())
        record['base']=base
        data[e]=record
    for case in ('default','gameplay','world'):
        selected={e:next(x for x in data[e]['results'] if x['id']==case) for e in editions}
        if case!='default':
            gradle({e:x['profile'] for e,x in selected.items()})
        for e,x in selected.items():
            compiled=data[e]['base'] if case=='default' else ROOT/'build/libs'/x['name']
            count=compare(x['path'],compiled)
            subprocess.run(['java','-cp',x['path'],str(ROOT/'build-tools/web/ForgeProbe.java'),x['path'],x['fingerprint'],x['worldKey'],str(x['official']).lower()],cwd=ROOT,check=True)
            print(f'PASS {e} {case}: {count} JAR entries equivalent to Gradle; JVM fields and world identity verified',flush=True)
            if a.samples:
                a.samples.mkdir(parents=True,exist_ok=True)
                shutil.copyfile(x['path'],a.samples/x['name'])
    dest=site/'assets/jars';dest.mkdir(parents=True,exist_ok=True)
    manifest=[]
    for e,r in data.items():
        base=r['base'];entry=r['entry']
        filename=base.name
        assert hashlib.sha256(base.read_bytes()).hexdigest()==entry['sha256']
        shutil.copyfile(base,dest/filename)
        manifest.append({**entry,'filename':filename,'url':'./assets/jars/'+filename})
    (gen/'forge-bases.json').write_text(json.dumps({'bases':manifest},indent=2)+'\n')
    print('Qualified both browser Forge bases.')
