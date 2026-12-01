"""topmap.py <world> outdir : per region file, surface colour / height / water depth (Y -64..320) as .npz."""
import sys, os, zlib, struct
import numpy as np
from multiprocessing import Pool
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from seamap_lib import nbt, colour, AIR

EXTRA = {'oak_leaves': 0x4a7a2c, 'spruce_leaves': 0x3d5e3d, 'birch_leaves': 0x6a8f3e, 'jungle_leaves': 0x3f8a1e, 'acacia_leaves': 0x6b8f2a,
         'dark_oak_leaves': 0x2f5a1e, 'mangrove_leaves': 0x4f7f22, 'cherry_leaves': 0xf0b6cf, 'azalea_leaves': 0x5a8a30, 'pale_oak_leaves': 0xa7ada0,
         'flowering_azalea_leaves': 0x7a8a50, 'short_grass': 0x6fa040, 'tall_grass': 0x6fa040, 'grass_block': 0x7cad4a, 'podzol': 0x7a5a32,
         'stone': 0x8a8a8a, 'andesite': 0x868686, 'diorite': 0xcfcfcf, 'granite': 0x9a6e5a, 'deepslate': 0x5a5a5a, 'tuff': 0x6c6c62,
         'snow': 0xf4f8fc, 'snow_block': 0xf4f8fc, 'powder_snow': 0xf4f8fc, 'sand': 0xe9dcae, 'red_sand': 0xc77a3a, 'terracotta': 0xa4664a,
         'gravel': 0x8d8783, 'water': 0x3f76e4, 'moss_block': 0x5a7a30, 'mud': 0x4a3f3a, 'calcite': 0xe2e2dc, 'basalt': 0x4a4a50,
         'blackstone': 0x2e2a30, 'dirt_path': 0xb39a62, 'packed_ice': 0x9cbcf4, 'blue_ice': 0x80a8f0, 'ice': 0xa8c4f8, 'pale_moss_block': 0xa0a69a}
AIRISH = set(AIR) | {'light', 'barrier', 'structure_void'}
SKIP_PLANTS = ('short_grass', 'tall_grass', 'fern', 'large_fern', 'dead_bush', 'vine', 'glow_lichen', 'snow')   # look through to the block below
WATERY = {'water', 'bubble_column', 'kelp', 'kelp_plant', 'seagrass', 'tall_seagrass'}

def col(n):
    if n in EXTRA: return EXTRA[n]
    if n.endswith('_leaves'): return 0x4a7a2c
    return colour(n)

def do_region(args):
    world, fn, out = args
    rx, rz = map(int, fn.split('.')[1:3])
    dst = os.path.join(out, f'{rx}.{rz}.npz')
    if os.path.exists(dst): return
    data = open(os.path.join(world, 'region', fn), 'rb').read()
    if len(data) < 8192: return
    C = np.zeros((512, 512), np.int32); Hh = np.full((512, 512), -999, np.int16); D = np.zeros((512, 512), np.int16)
    ids, cols, air, wet, thin = {}, [], [], [], []
    def gid(n):
        if n not in ids:
            ids[n] = len(cols); cols.append(col(n)); air.append(n in AIRISH); wet.append(n in WATERY); thin.append(n in SKIP_PLANTS)
        return ids[n]
    gid('air')
    for i in range(1024):
        off = struct.unpack('>I', b'\0' + data[i * 4:i * 4 + 3])[0]
        if off == 0: continue
        (ln,) = struct.unpack('>I', data[off * 4096:off * 4096 + 4])
        comp = data[off * 4096 + 4]
        try:
            raw = data[off * 4096 + 5:off * 4096 + 4 + ln]
            ch = nbt(zlib.decompress(raw) if comp == 2 else raw)
        except Exception: continue
        if not str(ch.get('Status', '')).endswith('full'): continue
        arr = np.zeros((384, 16, 16), np.int32)
        for sec in ch.get('sections', []):
            sy = sec['Y'] * 16
            if sy < -64 or sy >= 320 or 'block_states' not in sec: continue
            bs = sec['block_states']
            pal = [gid(e['Name'].split(':')[-1]) for e in bs['palette']]
            if len(pal) == 1 or 'data' not in bs: v = np.zeros(4096, np.int64)
            else:
                b = max(4, (len(pal) - 1).bit_length()); per = 64 // b
                L = bs['data'].astype(np.int64).view(np.uint64)
                sh = np.arange(per, dtype=np.uint64) * np.uint64(b)
                v = ((L[:, None] >> sh[None, :]) & np.uint64((1 << b) - 1)).reshape(-1)[:4096].astype(np.int64)
            arr[sy + 64:sy + 80] = np.array(pal, np.int32)[v].reshape(16, 16, 16)
        A, Wt, T, Cc = np.array(air), np.array(wet), np.array(thin), np.array(cols)
        rev = arr[::-1]
        top = np.argmax(~(A[rev] | T[rev]), axis=0)
        bed = np.argmax(~(A[rev] | Wt[rev] | T[rev]), axis=0)
        topid = np.take_along_axis(rev, top[None], 0)[0]; bedid = np.take_along_axis(rev, bed[None], 0)[0]
        lx, lz = (i % 32) * 16, (i // 32) * 16
        iswet = Wt[topid]
        C[lz:lz + 16, lx:lx + 16] = np.where(iswet, Cc[bedid], Cc[topid])
        Hh[lz:lz + 16, lx:lx + 16] = (383 - top) - 64
        D[lz:lz + 16, lx:lx + 16] = np.where(iswet, bed - top, 0)
    np.savez_compressed(dst, c=C, h=Hh, d=D)

if __name__ == '__main__':
    world, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    files = [f for f in os.listdir(os.path.join(world, 'region')) if f.endswith('.mca')]
    with Pool(6) as p: p.map(do_region, [(world, f, out) for f in files], chunksize=1)
    print('done', len(files))
