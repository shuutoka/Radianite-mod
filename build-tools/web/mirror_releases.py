"""Mirror actual published GitHub release JARs (not custom builds).
The manifest records actual version, release status, size and SHA-256; never create fake files.
"""
import argparse, json, hashlib, re, urllib.request, urllib.parse, zipfile, io
from pathlib import Path
REPO='shuutoka/Radianite-mod'
API=f'https://api.github.com/repos/{REPO}/releases?per_page=30'
p=argparse.ArgumentParser()
p.add_argument('--site',type=Path,required=True)
p.add_argument('--api-json',type=Path)
p.add_argument('--asset-dir',type=Path)
a=p.parse_args()
def request(url,limit):
    req=urllib.request.Request(url,headers={'User-Agent':'Radianite-Website','Accept':'application/vnd.github+json' if url==API else 'application/octet-stream'})
    with urllib.request.urlopen(req,timeout=30) as r:
        data=r.read(limit+1)
        if len(data)>limit:raise ValueError('Response too large')
        return data
def valid_url(url,name):
    u=urllib.parse.urlparse(url)
    path=urllib.parse.unquote(u.path)
    return u.scheme=='https' and u.netloc=='github.com' and path.startswith('/'+REPO+'/releases/download/') and path.endswith('/'+name) and not u.query and not u.fragment
manifest={'releases':[]}
out=a.site/'assets'/'releases';out.mkdir(parents=True,exist_ok=True)
dest=a.site/'assets'/'generated'/'releases.json'
try:
    releases=json.loads(a.api_json.read_bytes() if a.api_json else request(API,4_000_000))
    for edition in ('vanilla','chocolate'):
        candidates=[]
        for r in releases:
            if r.get('draft'): continue
            for asset in r.get('assets',[]):
                name=asset.get('name','')
                if re.fullmatch(r'radianite-'+edition+r'-[0-9][\w.+-]*\.jar',name):candidates.append((r,asset))
        # Select latest published stable if there is one; otherwise newest published prerelease.
        candidates.sort(key=lambda item: (bool(item[0].get('prerelease')),),reverse=False)
        if not candidates:continue
        r,asset=candidates[0]
        try:
            name=asset['name']; url=asset['browser_download_url']; digest=asset.get('digest','')
            if not valid_url(url,name) or not re.fullmatch(r'sha256:[a-f0-9]{64}',digest or ''):raise ValueError('Missing trusted release digest or invalid URL')
            data=(a.asset_dir/name).read_bytes() if a.asset_dir else request(url,15_000_000)
            if len(data)!=asset['size'] or hashlib.sha256(data).hexdigest()!=digest[7:]:raise ValueError('Release SHA-256/size mismatch')
            with zipfile.ZipFile(io.BytesIO(data)) as z:
                fabric=json.loads(z.read('fabric.mod.json'))
                if fabric.get('id')!='radiant_isles': raise ValueError('Unexpected mod id')
                v=str(fabric['version']);deps=fabric['depends']
                if not re.fullmatch(r'[0-9][\w.+-]*',v) or name!=f'radianite-{edition}-{v}.jar':raise ValueError('Filename / embedded version mismatch')
                if not all(k in deps for k in ('minecraft','java','fabricloader','fabric-api')):raise ValueError('Missing dependencies')
            (out/name).write_bytes(data)
            manifest['releases'].append(dict(edition=edition,version=v,filename=name,size=len(data),sha256=digest[7:],url='./assets/releases/'+name,releaseTag=r['tag_name'],publishedAt=r['published_at'],prerelease=bool(r.get('prerelease')),minecraft=deps['minecraft'],java=deps['java'],loader=deps['fabricloader'],fabricApi=deps['fabric-api'],upstream=url))
            print('Verified published release:',name)
        except Exception as e:print('Release not mirrored:',edition,e)
except Exception as e:print('Release catalog unavailable:',e)
dest.write_text(json.dumps(manifest,indent=2))
