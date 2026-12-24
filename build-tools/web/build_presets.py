"""Compile a small public catalog of exact Forge presets; never patch compiled Java.
Run after publish.py from a GitHub Pages build with JDK 25. Failure leaves unavailable variants out.
"""
import argparse
import hashlib
import json
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
parser=argparse.ArgumentParser()
parser.add_argument('--site',type=Path,required=True)
parser.add_argument('--only',nargs='+',help='Limit to named presets (optional)')
args=parser.parse_args()
site=args.site.resolve()
generated=site/'assets/generated'
metadata=json.loads((generated/'metadata.json').read_text())
catalog=json.loads((generated/'settings.json').read_text())
presets=json.loads((site/'data/forge-presets.json').read_text())
target=next(t for t in json.loads((generated/'targets.json').read_text())['targets'] if t['status']=='official')
editions=('vanilla','chocolate')
dest=site/'assets/jars'
dest.mkdir(parents=True,exist_ok=True)
registry=[]

def spec_values(edition,preset):
    specs={k:{**s,**s.get('overrides',{}).get(edition,{})} for k,s in catalog['settings'].items() if edition in s['editions'] and target['minecraft'] in s['minecraft']}
    values={k:s['default'] for k,s in specs.items()}
    for k,v in preset['parameters'].items():
        if k not in specs: continue
        values[k]=v
    return values

def resolve(config,key):
    for part in key.split('.'): config=config[part]
    return config

def verify(path,edition,name,values):
    with zipfile.ZipFile(path) as jar:
        info=json.loads(jar.read('radianite-build.json'))
        config=json.loads(jar.read('radianite-config.json'))
        mod=json.loads(jar.read('fabric.mod.json'))
        if info['edition']!=edition or info['version']!=metadata['versions'][edition] or info['minecraft']!=target['minecraft'] or info['sourceRevision']!=metadata['revision'] or info.get('compatibility')!='official':
            return None
        if any(resolve(config,k)!=v for k,v in values.items()): return None
        if mod['id']!='radiant_isles' or mod['depends']['minecraft']!=target['minecraft'] or mod['version']!=info['version'] or mod['depends']['fabricloader']!='>='+target['loader'] or mod['depends'].get('fabric-api') not in {target['fabricApi'],'>='+target['fabricApi']}: return None
        if not {'fr/lotaku/radiantisles/world/IslandChunkGenerator.class','data/radiant_isles/worldgen/world_preset/floating_islands.json'}.issubset(jar.namelist()): return None
        if info['type'] not in ('official','custom'):return None
        expected='radianite-'+edition+'-'+info['version']+('' if info['type']=='official' else '-mc'+info['minecraft']+'-custom-'+info['fingerprint'][:12])+'.jar'
        if path.name!=expected:return None
    shutil.copyfile(path,dest/path.name)
    return dict(edition=edition,preset=name,version=info['version'],minecraft=info['minecraft'],sourceRevision=info['sourceRevision'],fingerprint=info['fingerprint'],filename=path.name,url='./assets/jars/'+path.name,sha256=hashlib.sha256(path.read_bytes()).hexdigest())

with tempfile.TemporaryDirectory(prefix='radianite-web-presets-') as tmp:
    for name,preset in presets.items():
        if args.only and name not in args.only:continue
        paths={}
        for edition in editions:
            profile=dict(name=f"Forge {preset['name']} {edition}",format=1,edition=edition,sourceVersion=metadata['versions'][edition],minecraft=target['minecraft'],schemaVersion=catalog['schemaVersion'],parameters={k:v for k,v in preset['parameters'].items() if edition in catalog['settings'][k]['editions']})
            path=Path(tmp)/(edition+'.json')
            path.write_text(json.dumps(profile))
            paths[edition]=path
        command=['sh','gradlew','--no-daemon','--stacktrace',f"-Ptarget={target['minecraft']}",*[f'-P{edition}Profile={path}' for edition,path in paths.items()],'buildAllEditions']
        print('Building precompiled preset:',name,flush=True)
        result=subprocess.run(command,cwd=ROOT)
        if result.returncode:
            print('::warning::Preset compilation failed; skipping '+name,flush=True)
            continue
        for edition in editions:
            values=spec_values(edition,preset)
            matches=[]
            for jar in sorted((ROOT/'build/libs').glob(f'radianite-{edition}-*.jar')):
                try: entry=verify(jar,edition,name,values)
                except (KeyError,ValueError,zipfile.BadZipFile) as err:
                    print('Rejected',jar.name,err);continue
                if entry:matches.append(entry)
            if len(matches)==1: registry+=matches
            else:print(f'::warning::Expected one verified JAR for {edition} {name}; found {len(matches)}')
        (generated/'jars.json').write_text(json.dumps(dict(jars=registry),indent=2))
print(f'Available precompiled combinations: {len(registry)} / {len(editions)*len(presets)}')
