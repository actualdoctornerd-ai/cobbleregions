"""Top-down map of a world area from its region files, showing the seabed through the water (like a minimap's
transparent water). usage: seamap.py <world dir> x0 z0 x1 z1 out.png [scale]"""
import sys, os, zlib, struct, io
import numpy as np
from PIL import Image

def nbt(buf):
    f = io.BytesIO(buf)
    def rd(n): return f.read(n)
    def name(): (l,) = struct.unpack('>H', rd(2)); return rd(l).decode('utf-8', 'replace')
    def payload(t):
        if t == 1: return struct.unpack('>b', rd(1))[0]
        if t == 2: return struct.unpack('>h', rd(2))[0]
        if t == 3: return struct.unpack('>i', rd(4))[0]
        if t == 4: return struct.unpack('>q', rd(8))[0]
        if t == 5: return struct.unpack('>f', rd(4))[0]
        if t == 6: return struct.unpack('>d', rd(8))[0]
        if t == 7: (n,) = struct.unpack('>i', rd(4)); return rd(n)
        if t == 8: return name()
        if t == 9:
            et = rd(1)[0]; (n,) = struct.unpack('>i', rd(4)); return [payload(et) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                tt = rd(1)[0]
                if tt == 0: return d
                k = name(); d[k] = payload(tt)
        if t == 11: (n,) = struct.unpack('>i', rd(4)); return np.frombuffer(rd(4 * n), '>i4')
        if t == 12: (n,) = struct.unpack('>i', rd(4)); return np.frombuffer(rd(8 * n), '>i8')
        raise ValueError(t)
    t = rd(1)[0]; name(); return payload(t)

C = {
 'water': 0x4040ff, 'bubble_column': 0x4040ff, 'sand': 0xf7e9a3, 'sandstone': 0xf7e9a3, 'smooth_sandstone': 0xf7e9a3, 'gravel': 0x8a8a8a,
 'clay': 0xa4a8b8, 'calcite': 0xd1b1a1, 'prismarine': 0x4c7f99, 'tube_coral_block': 0x334cb2, 'brain_coral_block': 0xf27fa5,
 'horn_coral_block': 0xe5e533, 'fire_coral_block': 0x993333, 'bubble_coral_block': 0x7f3fb2, 'stone': 0x707070, 'andesite': 0x707070,
 'cobblestone': 0x707070, 'mossy_cobblestone': 0x60705a, 'diorite': 0xfffcf5, 'tuff': 0x392923, 'grass_block': 0x7fb238, 'dirt': 0x976d4d,
 'coarse_dirt': 0x976d4d, 'snow': 0xffffff, 'snow_block': 0xffffff, 'ice': 0xa0a0ff, 'packed_ice': 0xa0a0ff, 'lily_pad': 0x007c00,
 'kelp': 0x007c00, 'kelp_plant': 0x007c00, 'seagrass': 0x007c00, 'tall_seagrass': 0x007c00, 'sea_pickle': 0x7fcc19, 'mud': 0x3a3a3a,
 'red_sand': 0xd87f33, 'magma_block': 0x701c1c, 'deepslate': 0x646464, 'granite': 0x976d4d, 'oak_planks': 0x8f7748, 'spruce_planks': 0x815631,
}
AIR = {'air', 'cave_air', 'void_air'}
WATERY = {'water', 'bubble_column', 'kelp', 'kelp_plant', 'seagrass', 'tall_seagrass'}

def colour(n):
    if n in C: return C[n]
    if 'leaves' in n or 'grass' in n or 'fern' in n or 'flower' in n or 'bush' in n: return 0x007c00
    if 'log' in n or 'wood' in n or 'plank' in n: return 0x8f7748
    if 'coral' in n: return 0xf27fa5
    h = hash(n) & 0x3f; return (0x60 + h) * 0x10101

def main():
    world, x0, z0, x1, z1, out = sys.argv[1], *map(int, sys.argv[2:6]), sys.argv[6]
    scale = int(sys.argv[7]) if len(sys.argv) > 7 else 1
    W, H = x1 - x0 + 1, z1 - z0 + 1
    img = np.zeros((H, W, 3), np.uint8)
    YMIN, YMAX = 0, 128
    ids, cols, air, wet = {}, [], [], []
    def gid(n):
        if n not in ids:
            ids[n] = len(cols); cols.append(colour(n)); air.append(n in AIR); wet.append(n in WATERY)
        return ids[n]
    for rx in range(x0 >> 9, (x1 >> 9) + 1):
        for rz in range(z0 >> 9, (z1 >> 9) + 1):
            p = os.path.join(world, 'region', f'r.{rx}.{rz}.mca')
            if not os.path.exists(p): continue
            data = open(p, 'rb').read()
            for i in range(1024):
                off = struct.unpack('>I', b'\0' + data[i * 4:i * 4 + 3])[0]
                if off == 0: continue
                cx, cz = rx * 32 + i % 32, rz * 32 + i // 32
                bx, bz = cx * 16, cz * 16
                if bx + 15 < x0 or bx > x1 or bz + 15 < z0 or bz > z1: continue
                (ln,) = struct.unpack('>I', data[off * 4096:off * 4096 + 4])
                comp = data[off * 4096 + 4]
                raw = data[off * 4096 + 5:off * 4096 + 4 + ln]
                ch = nbt(zlib.decompress(raw) if comp == 2 else raw)
                if not str(ch.get('Status', '')).endswith('full'): continue
                arr = np.full((YMAX - YMIN, 16, 16), gid('air'), np.int32)
                for sec in ch.get('sections', []):
                    sy = sec['Y'] * 16
                    if sy + 16 <= YMIN or sy >= YMAX or 'block_states' not in sec: continue
                    bs = sec['block_states']
                    pal = [gid(e['Name'].split(':')[-1]) for e in bs['palette']]
                    if len(pal) == 1 or 'data' not in bs:
                        v = np.full(4096, 0, np.int64)
                    else:
                        b = max(4, (len(pal) - 1).bit_length()); per = 64 // b
                        L = bs['data'].astype(np.int64).view(np.uint64)
                        sh = (np.arange(per, dtype=np.uint64) * np.uint64(b))
                        v = ((L[:, None] >> sh[None, :]) & np.uint64((1 << b) - 1)).reshape(-1)[:4096].astype(np.int64)
                    blk = np.array(pal, np.int32)[v].reshape(16, 16, 16)
                    lo, hi = max(sy, YMIN), min(sy + 16, YMAX)
                    arr[lo - YMIN:hi - YMIN] = blk[lo - sy:hi - sy]
                A, Wt, Cc = np.array(air), np.array(wet), np.array(cols)
                rev = arr[::-1]
                top = np.argmax(~A[rev], axis=0)                       # first non-air from the top
                bed = np.argmax(~(A[rev] | Wt[rev]), axis=0)           # first non-air non-water
                topid = np.take_along_axis(rev, top[None], 0)[0]
                bedid = np.take_along_axis(rev, bed[None], 0)[0]
                depth = (bed - top).astype(float)
                tc, bc = Cc[topid], Cc[bedid]
                def rgb(c): return np.stack([(c >> 16) & 255, (c >> 8) & 255, c & 255], -1).astype(float)
                a = np.clip(0.3 + 0.02 * depth, 0.3, 0.7)[..., None]
                water = Wt[topid][..., None]
                col = np.where(water, rgb(bc) * (1 - a) + rgb(np.full_like(bc, 0x3f76e4)) * a, rgb(tc))
                for zz in range(16):
                    for xx in range(16):
                        X, Z = bx + xx, bz + zz
                        if x0 <= X <= x1 and z0 <= Z <= z1: img[Z - z0, X - x0] = col[zz, xx]
    im = Image.fromarray(img)
    if scale > 1: im = im.resize((W * scale, H * scale), Image.NEAREST)
    im.save(out)

if __name__ == "__main__": main()
