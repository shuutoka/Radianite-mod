"""Generate a static deployment directory and its pinned public source snapshot."""
import argparse, hashlib, json, shutil, zipfile
from pathlib import Path
from urllib.parse import quote
p=argparse.ArgumentParser()
p.add_argument('--archive',type=Path)
p.add_argument('--output',type=Path,required=True)
a=p.parse_args()
root=Path(__file__).resolve().parents[2]
out=a.output.resolve()
if out==root or root in out.parents and out!=root/'website/dist':
    raise SystemExit('Use website/dist or an external output directory.')
if out.exists(): shutil.rmtree(out)
shutil.copytree(root/'website',out,ignore=shutil.ignore_patterns('dist','node_modules','__pycache__','*.pyc','build.py'))
gen=out/'assets/generated';gen.mkdir(parents=True)
# A separate image manifest leaves source kits lightweight even with many full-size captures.
image_root=out/'assets/screenshots';image_root.mkdir(parents=True)
scenes={}
image_files=[]
for source in (root/'website/screenshots',root/'screenshot',root/'screenshots',root/'Screenshots'):
    if not source.is_dir(): continue
    for f in sorted(source.rglob('*')):
        if not f.is_file() or f.suffix.lower() not in {'.jpg','.jpeg','.png','.webp','.avif'}: continue
        rel=source.relative_to(root) / f.relative_to(source)
        dest=image_root/rel
        dest.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(f,dest)
        url='./assets/screenshots/'+quote(rel.as_posix())
        image_files.append(url)
        for key in ('hero','islands','water','villages','depths','vanilla','chocolate'):
            if f.stem.lower().startswith(key) and key not in scenes: scenes[key]=url
# Named scenes are used automatically; unclassified captures stay in the manifest for later selection.
(gen/'screenshots.json').write_text(json.dumps(dict(scenes=scenes,images=image_files),indent=2))
shutil.rmtree(out/'screenshots',ignore_errors=True)
(gen/'forge-bases.json').write_text(json.dumps(dict(bases=[]),indent=2))
(gen/'jars.json').write_text(json.dumps(dict(jars=[]),indent=2))
(gen/'releases.json').write_text(json.dumps(dict(releases=[]),indent=2))
archive=gen/'source.zip'
if a.archive: shutil.copyfile(a.archive,archive)
else:
    patterns=['core/src/**/*','core/variants/**/*','editions/*/src/**/*','editions/*/cooking.json','config/schema/*.json','config/presets/*.json','config/templates/**/*','build-tools/compiler/*.java','build-tools/maintenance/*.py','build-tools/Launcher.java','build-tools/web/**/*','gradle/wrapper/gradle-wrapper.*','compatibility/**/*','gradlew','gradlew.bat','build.gradle','settings.gradle','gradle.properties','README.md','CHANGELOG.md','LICENSE','.github/workflows/*.yml','.gitignore','.gitattributes','BUILD-*','START-HERE.html','docs/*.md','website/**/*']
    paths=sorted({f for pat in patterns for f in root.glob(pat) if f.is_file() and not any(x in {'dist','node_modules','__pycache__','build','.gradle','generated'} for x in f.relative_to(root).parts) and not (f.is_relative_to(root/'website/screenshots') and f.suffix.lower() in {'.jpg','.jpeg','.png','.webp','.avif'}) and f.suffix not in {'.zip','.log','.class','.pyc','.tmp','.bak'}})
    with zipfile.ZipFile(archive,'w',compression=zipfile.ZIP_DEFLATED) as z:
        for f in paths:
            rel=f.relative_to(root).as_posix()
            info=zipfile.ZipInfo('Radianite-mod/'+rel,(2026,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;info.external_attr=((0o100755 if f.name=='gradlew' or f.suffix=='.sh' else 0o100644)<<16)
            z.writestr(info,f.read_bytes())
with zipfile.ZipFile(archive) as z:
    names=[n for n in z.namelist() if not n.endswith('/')]
    assert all(n.startswith('Radianite-mod/') for n in names)
    data={n[len('Radianite-mod/'):]:z.read(n) for n in names}
    dig=hashlib.sha256()
    for path,b in sorted(data.items()):
        if not path.startswith(('config/presets/','website/','build-tools/web/')) and not path.endswith('.md') and path!='START-HERE.html':
            dig.update((path+'\0').encode());dig.update(b)
    revision=dig.hexdigest()
    props=dict(l.split('=',1) for l in data['gradle.properties'].decode().splitlines() if '=' in l and not l.startswith('#'))
    (gen/'settings.json').write_bytes(data['config/schema/settings.json'])
    (gen/'targets.json').write_bytes(data['compatibility/targets.json'])
    (gen/'metadata.json').write_text(json.dumps(dict(forgeFormat=1,revision=revision,archiveSha256=hashlib.sha256(archive.read_bytes()).hexdigest(),schemaSha256=hashlib.sha256(data['config/schema/settings.json']).hexdigest(),versions={k:props[k+'_version'] for k in ['vanilla','chocolate']}),indent=2))
    docs=out/'assets/docs';docs.mkdir()
    for path,b in data.items():
        if path.startswith('docs/') and path.endswith('.md') or path in ['README.md','CHANGELOG.md']:(docs/Path(path).name).write_bytes(b)
(out/'sw.js').write_text((out/'sw.js').read_text().replace('__REVISION__',hashlib.sha256(archive.read_bytes()).hexdigest()[:16]))
(out/'.nojekyll').touch()
print('Static site ready:',out,'source',revision)
