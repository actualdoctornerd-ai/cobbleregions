#!/usr/bin/env python3
"""Before/after check for refactors: record what the code produces, then compare with the previous record.

    python tools/snapshot.py [--no-preview]    record build/snapshots/latest (the old one becomes previous), then compare
    python tools/snapshot.py compare A B       compare two snapshots (names under build/snapshots/, or paths)

A snapshot holds, for both atlas scales: the converter output (tools/convert_atlas.py into the snapshot, never into
regions/atlas*), its map renders, and validateRegions' counts, route diagnostics, junction CSVs and road sketches.
Plus the region-plan renders and, unless --no-preview, headless terrain previews of fixed areas on seed 20261127
(./gradlew runSnapshotServer, vanilla + Fabric API only, no chunks generated). The comparison is written to
build/snapshots/compare/ (report.txt and a diff image per changed PNG); exit code 1 means something differed.
Everything runs at below-normal priority."""
import difflib, hashlib, json, os, re, shutil, subprocess, sys, threading, time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SNAPS = ROOT / 'build' / 'snapshots'
RUN = ROOT / 'build' / 'snapshot-run'   # runDir of the snapshotServer run in build.gradle
PLANS = ROOT / 'regions' / 'source' / 'region-plans.json'
SEED = 20261127
AREAS = [   # name, x, z, radius, step: terrain previews (real surface heights plus towns, roads and tunnels)
    ('pallet', -945, 580, 256, 2),
    ('goldenrod', -4440, 200, 256, 2),
    ('hoenn-route-110', -3960, 5240, 256, 2),
    ('sinnoh-oreburgh-gate', -8120, 12280, 160, 2),
]
TEXT = {'.txt', '.json', '.md', '.csv', '.log'}
MC_MARKERS = ('KnotServer', 'fabric-server-launch', 'net.minecraft.server', 'minecraft_server', 'fabric.dli.env=server')
GRADLEW = str(ROOT / ('gradlew.bat' if os.name == 'nt' else 'gradlew'))


def lower_priority(proc=None):
    try:
        import psutil
        p = proc or psutil.Process()
        p.nice(psutil.BELOW_NORMAL_PRIORITY_CLASS if os.name == 'nt' else 10)
    except ImportError:
        if os.name != 'nt' and proc is None: os.nice(10)
    except Exception:
        pass


def run(cmd, log, env=None, timeout=1800):
    with open(log, 'w', encoding='utf-8') as f:
        r = subprocess.run(cmd, cwd=ROOT, stdout=f, stderr=subprocess.STDOUT, env=env, timeout=timeout)
    if r.returncode: sys.exit(f'failed ({r.returncode}): {" ".join(map(str, cmd))}; see {log}')


def other_minecraft():
    try:
        import psutil
    except ImportError:
        return []
    found = []
    for p in psutil.process_iter(['pid', 'name', 'cmdline']):
        try:
            cmd = ' '.join(p.info['cmdline'] or [])
        except Exception:
            continue
        if 'java' in (p.info['name'] or '').lower() and any(m in cmd for m in MC_MARKERS): found.append(p.info['pid'])
    return found


def preview(snap, log):
    """Fresh world on the fixed seed, map from the snapshot's own converter output; renders AREAS and exits."""
    busy = other_minecraft()
    if busy: sys.exit(f'another Minecraft server is running (pid {busy}); try later or use --no-preview')
    eula = RUN / 'eula.txt'
    if not eula.exists():
        src = ROOT / 'run-preview' / 'eula.txt'   # the maintainer's own acceptance for dev runs
        if not (src.exists() and 'eula=true' in src.read_text()):
            sys.exit(f'{eula} is missing: accept the Minecraft EULA there (eula=true), or use --no-preview')
        RUN.mkdir(parents=True, exist_ok=True)
        shutil.copy(src, eula)
    for d in ('world', 'config/cobbleregions'): shutil.rmtree(RUN / d, ignore_errors=True)
    shutil.copytree(snap / 'normal' / 'atlas', RUN / 'config' / 'cobbleregions', ignore=shutil.ignore_patterns('*.png'))
    (RUN / 'server.properties').write_text(f'level-seed={SEED}\nlevel-type=cobbleregions\\:cobble_regions\nlevel-name=world\nserver-port=25591\nonline-mode=false\n')
    (RUN / 'commands.txt').write_text(''.join(
        f'execute positioned {x} 64 {z} run cobbleregions preview terrain {r} {s}\n' for _, x, z, r, s in AREAS))
    stop = threading.Event()

    def watch():   # the server JVM may come from a Gradle daemon started at normal priority
        import psutil
        while not stop.wait(2):
            for p in psutil.process_iter(['name', 'cmdline']):
                try:
                    if 'java' in (p.info['name'] or '').lower() and 'runSnapshotServer' in ' '.join(p.info['cmdline'] or []): lower_priority(p)
                except Exception:
                    pass
    try:
        import psutil  # noqa: F401
        threading.Thread(target=watch, daemon=True).start()
    except ImportError:
        print('  (psutil not installed: the server runs at the Gradle daemon\'s priority)')
    try:
        run([GRADLEW, '-q', '-PnoLibsTest', 'runSnapshotServer'], log)
    finally:
        stop.set()
    out = snap / 'preview'
    out.mkdir()
    names = {f'_{x}_{z}_r{r}': n for n, x, z, r, _ in AREAS}
    for f in sorted((RUN / 'world' / 'cobbleregions').glob('preview_*')):
        n = f.name
        for k, v in names.items(): n = n.replace(k, '-' + v)
        shutil.copy(f, out / n)
    if len(list(out.glob('preview_terrain*.png'))) != len(AREAS): sys.exit(f'preview: expected {len(AREAS)} terrain renders; see {log}')


def normalize(snap):
    """LF line ends, no timestamps or machine paths in logs; then a manifest of hashes."""
    paths = [str(p) for p in (snap, ROOT)]
    paths += [p.replace('\\', '/') for p in paths] + [p.replace('\\', '\\\\') for p in paths]   # JSON escapes \
    for f in snap.rglob('*'):
        if f.suffix in TEXT and f.is_file():
            t = f.read_bytes().decode('utf-8', 'replace').replace('\r\n', '\n')
            if f.suffix == '.log':
                t = re.sub(r'(?m)^\[\d\d:\d\d:\d\d\] ', '', t)
                for p in sorted(paths, key=len, reverse=True): t = t.replace(p, '<dir>')
            f.write_bytes(t.encode('utf-8'))
    manifest = {f.relative_to(snap).as_posix(): hashlib.sha256(f.read_bytes()).hexdigest()
                for f in sorted(snap.rglob('*')) if f.is_file()}
    (snap / 'manifest.json').write_text(json.dumps(manifest, indent=1) + '\n')


def take(no_preview):
    t0 = time.time()
    lower_priority()
    part, rlog = SNAPS / 'latest.partial', SNAPS / 'render.log'
    shutil.rmtree(part, ignore_errors=True)
    env = dict(os.environ, PYTHONIOENCODING='utf-8', PYTHONHASHSEED='0')   # the conversion report sorts ties by set order
    print('converting both atlases...')
    procs = []
    for scale in ('normal', 'test'):
        (part / scale).mkdir(parents=True)
        log = open(part / scale / 'converter.log', 'w', encoding='utf-8')
        procs.append((subprocess.Popen([sys.executable, 'tools/convert_atlas.py', str(PLANS), str(part / scale / 'atlas'), '--scale', scale],
                                       cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, env=env), log))
    for p, log in procs:
        p.wait(); log.close()
        if p.returncode: sys.exit(f'converter failed; see {log.name}')
    print('rendering maps...')
    run([sys.executable, 'tools/render_region_maps.py', str(PLANS), str(part / 'region-maps')], rlog, env)
    for scale in ('normal', 'test'):
        atlas, maps = part / scale / 'atlas', part / scale / 'maps'
        run([sys.executable, 'tools/render_cobbleregions_maps.py', str(atlas), str(PLANS)], rlog, env)
        maps.mkdir()
        for f in atlas.glob('preview-*.png'): f.rename(maps / f.name)
    for scale in ('normal', 'test'):
        print(f'validateRegions ({scale})...')
        d = part / scale
        for sub in ('junctions', 'roadmaps'): (d / sub).mkdir()
        run([GRADLEW, '-q', 'validateRegions', f'-Pdir={d / "atlas"}', f'-Pjunctions={d / "junctions"}',
             f'-ProadMaps={d / "roadmaps"}', '-Pstraightness=true'], d / 'validate.log')
    if not no_preview:
        print('headless preview (seed %d)...' % SEED)
        preview(part, RUN / 'run.log')
    normalize(part)
    latest, prev = SNAPS / 'latest', SNAPS / 'previous'
    if latest.exists():
        shutil.rmtree(prev, ignore_errors=True)
        latest.rename(prev)
    part.rename(latest)
    print(f'snapshot written to {latest.relative_to(ROOT)} in {time.time() - t0:.0f}s')
    if prev.exists(): return compare(prev, latest)
    print('no previous snapshot to compare with')
    return 0


def resolve(name):
    p = Path(name)
    return p if p.is_dir() else SNAPS / name


def compare(a, b):
    a, b = resolve(str(a)), resolve(str(b))
    out = SNAPS / 'compare'
    shutil.rmtree(out, ignore_errors=True)
    out.mkdir(parents=True)
    files = lambda d: {f.relative_to(d).as_posix() for f in d.rglob('*') if f.is_file() and f.name != 'manifest.json'}
    fa, fb = files(a), files(b)
    lines, same, differ = [f'compare {a.name} -> {b.name}'], 0, 0
    for rel in sorted(fa | fb):
        if rel not in fb or rel not in fa:
            lines.append(f'ONLY IN {(a if rel in fa else b).name}: {rel}'); differ += 1; continue
        x, y = (a / rel).read_bytes(), (b / rel).read_bytes()
        if x == y: same += 1; continue
        differ += 1
        if rel.endswith('.png'):
            lines.append(f'DIFFERENT {rel}: {png_diff(a / rel, b / rel, out / rel.replace("/", "__"))}')
        elif Path(rel).suffix in TEXT:
            d = [l for l in difflib.unified_diff(x.decode('utf-8', 'replace').splitlines(), y.decode('utf-8', 'replace').splitlines(), lineterm='', n=0)
                 if l[:1] in '+-' and not l.startswith(('+++', '---'))]
            lines.append(f'DIFFERENT {rel}: {sum(l[0] == "-" for l in d)} lines removed, {sum(l[0] == "+" for l in d)} added')
            lines += ['    ' + l[:160] for l in d[:6]]
        else:
            lines.append(f'DIFFERENT {rel}')
    lines.append(f'{same} files identical, {differ} different or missing')
    report = '\n'.join(lines) + '\n'
    (out / 'report.txt').write_text(report, encoding='utf-8')
    print(report, end='')
    return 1 if differ else 0


def png_diff(pa, pb, out):
    import numpy as np
    from PIL import Image
    ia, ib = Image.open(pa).convert('RGB'), Image.open(pb).convert('RGB')
    if ia.size != ib.size: return f'size {ia.size} -> {ib.size}'
    xa, xb = np.asarray(ia), np.asarray(ib)
    diff = (xa != xb).any(axis=2)
    img = (np.asarray(ib.convert('L'))[..., None] * 0.4).astype(np.uint8).repeat(3, axis=2)
    img[diff] = (255, 0, 0)
    Image.fromarray(img).save(out)
    return f'{int(diff.sum())} of {diff.size} pixels differ (diff image {out.name})'


if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8')   # map letters like 'Ŋ' when output goes to a file
    args = sys.argv[1:]
    if args[:1] == ['compare'] and len(args) == 3: sys.exit(compare(args[1], args[2]))
    if args in ([], ['--no-preview']): sys.exit(take(bool(args)))
    sys.exit(__doc__)
