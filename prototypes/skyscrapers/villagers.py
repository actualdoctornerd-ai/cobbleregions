"""Where a villager can walk: shared by the generator (a floor's furniture yields to its ways through, clear_ways) and by
validate.py (cities), so both mean the same thing by "walkable".

A villager needs two clear blocks, steps up one, drops three, opens wooden doors, and can't climb a ladder or pass a closed
fence gate. Furniture is in its way and is nothing it stands on."""
import heapq
from collections import deque

M = 'minecraft:'
FURNITURE_NS = ('cobblefurnies:', 'handcrafted:', 'cobblemon:', 'cozyhome:', 'beautify:')
FLOORS = ('_poke_wool', 'lab_floor')                        # furniture mods' blocks that are floors
THROUGH = {'air', 'cave_air', 'void_air', 'light', 'short_grass', 'fern', 'ladder', 'azure_bluet', 'allium', 'poppy', 'dandelion', 'oxeye_daisy', 'cornflower',
           'blue_orchid', 'lily_of_the_valley', 'structure_void', 'jigsaw', 'sugar_cane', 'tall_grass', 'large_fern', 'rose_bush', 'peony', 'lilac', 'wheat',
           'carrots', 'potatoes', 'beetroots'}
THROUGH_END = ('_carpet', '_door', '_button', '_sign', '_banner', 'torch', '_plaque', '_tulip', '_pressure_plate')
STUFF = {'bookshelf', 'jukebox', 'cauldron', 'water_cauldron', 'composter', 'barrel', 'chest', 'chiseled_quartz_block', 'iron_bars', 'lectern', 'loom',
         'smoker', 'brewing_stand', 'cartography_table', 'chiseled_bookshelf', 'decorated_pot', 'moss_block', 'pumpkin', 'melon', 'hay_block',
         'dried_kelp_block', 'honeycomb_block', 'azalea', 'flowering_azalea', 'cake', 'water', 'lava', 'lantern', 'end_rod', 'chain', 'lily_pad'}
STUFF_END = ('_fence', '_wall', '_pane', '_fence_gate', '_leaves', '_trapdoor', 'candle')
_KIND = {}


def kind(name, props=None):
    """'air' (walked through), 'ground' (stood on) or 'stuff' (in the way)."""
    if name is None:
        return 'air'
    if name.endswith('_fence_gate'):
        return 'air' if (props or {}).get('open') == 'true' else 'stuff'
    k = _KIND.get(name)
    if k is None:
        s = name.split(':', 1)[-1]
        if s == 'iron_door':
            k = 'stuff'
        elif s in THROUGH or s.endswith(THROUGH_END):
            k = 'air'
        elif name.startswith(FURNITURE_NS):
            k = 'ground' if s.endswith(FLOORS) else 'stuff'
        elif s in STUFF or s.endswith(STUFF_END) or s.startswith('potted_') or s.endswith('_stained_glass_pane'):
            k = 'stuff'
        else:
            k = 'ground'
        _KIND[name] = k
    return k


def cells_of(blocks):
    """{(x, y, z): kind} of the blocks that aren't walked through. `blocks` yields ((x, y, z), name, props)."""
    out = {}
    for p, n, pr in blocks:
        k = kind(n, pr)
        if k != 'air':
            out[p] = k
    return out


def stands(solid, x, y, z):
    return solid.get((x, y - 1, z)) == 'ground' and (x, y, z) not in solid and (x, y + 1, z) not in solid


def walk(solid, starts):
    """Every cell a villager's feet can reach from `starts`."""
    seen = {p for p in starts if stands(solid, *p)}
    q = deque(seen)
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            a, c = x + dx, z + dz
            for dy in (0, 1, -1, -2, -3):
                p = (a, y + dy, c)
                if p in seen or not stands(solid, *p):
                    continue
                if dy == 1 and (x, y + 2, z) in solid:
                    continue
                if dy < 0 and any((a, y + k, c) in solid for k in range(dy + 2, 2)):
                    continue
                seen.add(p)
                q.append(p)
    return seen


def roofed(solid, x, y, z, up=9):
    return any((x, y + k, z) in solid for k in range(2, up))


def rooms(solid, rect, reach, y_max):
    """The indoor floor of a building (x, z, w, d) and the parts of it no villager reaches: (cells, [cut-off part, ...])."""
    x0, z0, w, d = rect
    floor = {(x, y, z) for x in range(x0, x0 + w) for z in range(z0, z0 + d) for y in range(1, y_max)
             if stands(solid, x, y, z) and roofed(solid, x, y, z)}
    left = floor - reach
    parts = []
    while left:
        st = [left.pop()]
        part = list(st)
        while st:
            x, y, z = st.pop()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for dy in (0, 1, -1):
                    p = (x + dx, y + dy, z + dz)
                    if p in left:
                        left.remove(p)
                        st.append(p)
                        part.append(p)
        here = set(part)
        if any((x + 1, y, z) in here and (x, y, z + 1) in here and (x + 1, y, z + 1) in here for x, y, z in part):
            parts.append(part)
        else:
            floor -= here                           # a ledge along the facade, a sill: nowhere to go
    return floor, sorted(parts, key=len, reverse=True)


# ------------------------------------------------------------------ a building's furniture yields to its ways through
MOVABLE = ('bookshelf', 'jukebox', 'chiseled_quartz_block', 'moss_block', 'pumpkin', 'melon', 'hay_block', 'dried_kelp_block', 'honeycomb_block', 'azalea',
           'flowering_azalea', 'cake', 'brewing_stand', 'barrel', 'chest', 'lantern')


def movable(name):
    s = name.split(':', 1)[-1]
    return (name.startswith(FURNITURE_NS) and not s.endswith(FLOORS + ('_plaque',))) or s in MOVABLE or s.startswith('potted_')


def take(b, p):
    """Takes a piece of furniture out of a Build whole: what stands on it, its other parts, and a chair left at no table."""
    todo, gone = [p], []
    while todo:
        x, y, z = q = todo.pop()
        n = b.get(x, y, z)
        if n is None or not movable(n):
            continue
        pr = b.b[q][1]
        b.set(x, y, z, 'air')
        gone.append(q)
        todo.append((x, y + 1, z))
        if pr.get('half') == 'upper' or pr.get('part') == 'top' or n.endswith('_freezer'):
            todo.append((x, y - 1, z))
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            r = (x + dx, y, z + dz)
            m = b.get(*r)
            if m == n and n.endswith(('_sofa', ':bench', '_bed')) or (m or '').endswith('_chair') and n.endswith(('_table', '_desk', '_cabinetry')):
                todo.append(r)
            elif n.endswith('_bed') and (m or '').endswith('_bed'):
                todo.append(r)
    return gone


def clear_ways(b, y_top):
    """Furniture that cuts part of a floor off from the front door goes: the fewest pieces that open it."""
    W, _, D = b.size
    solid = cells_of((p, n, pr) for p, (n, pr, _) in b.b.items())
    front = [(x, 1, z) for x in range(W) for z in range(3)]
    bare = {p: k for p, k in solid.items() if not movable(b.b[p][0])}
    for _ in range(6):
        reach = walk(solid, front)
        _, parts = rooms(solid, (0, 0, W, D), reach, y_top)
        parts = [q for q in parts if len(q) >= 3]
        if not parts:
            return
        # the way with the least furniture in it, from the reached floor to every cell
        cost = {p: 0 for p in reach}
        came = {}
        heap = [(0, p) for p in sorted(reach)]
        while heap:
            k, p = heapq.heappop(heap)
            if k > cost[p]:
                continue
            x, y, z = p
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for dy in (0, 1, -1):
                    q = (x + dx, y + dy, z + dz)
                    if not (0 <= q[0] < W and 0 <= q[2] < D) or not stands(bare, *q) or dy == 1 and (x, y + 2, z) in bare:
                        continue
                    c = k + (q in solid) + ((q[0], q[1] + 1, q[2]) in solid)
                    if c < cost.get(q, 99):
                        cost[q] = c
                        came[q] = p
                        heapq.heappush(heap, (c, q))
        done = False
        for part in parts:
            hit = min((p for p in part if p in cost), key=lambda p: (cost[p], p), default=None)
            while hit is not None:
                for i in (0, 1):
                    q = (hit[0], hit[1] + i, hit[2])
                    if q in solid and q not in bare:
                        for g in take(b, q):
                            solid.pop(g, None)
                            done = True
                hit = came.get(hit)
        if not done:
            return
