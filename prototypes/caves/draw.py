"""Draws the sample caves, checks them, and writes maps/<cave>.txt and .png. Run: python prototypes/caves/draw.py"""
import os
from cavegrid import Cave
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, 'maps')
SKEL = ('Fossil skeleton', (11, 11, 12)); LUSH = ('Lush monument', (19, 18, 11)); TRIAL = ('Overgrown trial ruins', (22, 13, 8))
DAIS = ('Ancient dais', (21, 21, 15)); PILLARS = ('Toppled pillars', (21, 27, 18)); STATUE = ('Fallen statue', (19, 13, 15))
SUN = ('Sun stone circle', (21, 21, 6)); MOON = ('Moon stone circle', (21, 21, 6)); STONES = ('Stonjourner circle', (35, 35, 6))
METEOR = ('Meteor battleground', (33, 34, 15)); LONE = ('Lone moon stone', (7, 7, 6))


def tohjo():
    c = Cave('tohjo_falls', 'Tohjo Falls', 22, 15, ['Lower pools', 'Middle ledge', 'Upper lake'])
    c.box(0, 2, 4, 19, 13, tall=3)
    c.box(0, 4, 5, 8, 11, '~'); c.box(0, 12, 5, 16, 10, '~'); c.box(0, 9, 8, 11, 9, '#'); c.box(1, 9, 8, 11, 9, 'o')
    for z in (1, 2): c.box(z, 9, 8, 11, 9, '#')
    for z in (0, 1): c.box(z, 2, 4, 4, 5, '#')
    c.box(0, 17, 4, 19, 8, '#'); c.box(1, 17, 4, 19, 5, '#'); c.box(1, 17, 6, 19, 8)
    c.box(2, 5, 1, 16, 3, '~'); c.box(2, 9, 2, 12, 3, '#')
    c.box(2, 2, 1, 4, 5); c.box(2, 17, 1, 19, 5); c.path(2, (5, 5), (16, 5), ch='=')
    for x in (4, 5, 8, 9, 10, 11, 12, 13, 16):     # the cliff between the falls
        for z in (0, 1, 2): c.g[z][4][x] = '#'
    c.box(2, 2, 4, 4, 4, '.')
    c.stair(0, 18, 9, '^'); c.stair(1, 18, 5, '^')
    c.fall(0, 2, [(6, 4), (7, 4), (14, 4), (15, 4)])
    c.box(0, 7, 3, 8, 3); c.box(0, 9, 2, 12, 3, tall=2)
    c.ruin(0, 11, 2, 11, 3, 'Lone moon stone, behind the falls', (6, 7, 6))
    c.door(0, 1, 12, ''); c.doors.clear(); c.door(0, 0, 12, 'Lower way out'); c.g[0][12][1] = '.'
    c.g[2][2][1] = '.'; c.door(2, 0, 2, 'Upper way out')
    return c


def moon():
    c = Cave('mt_moon', 'Mt. Moon', 24, 20, ['Moon chamber', 'Second floor down', 'First floor down', 'Entrance floor', None])
    c.box(3, 1, 1, 19, 18, tall=2)
    for r in ((6, 1, 7, 8), (10, 5, 16, 6), (10, 7, 10, 12), (3, 11, 9, 12), (14, 9, 14, 14), (6, 15, 7, 18), (10, 15, 11, 18), (16, 13, 16, 17), (18, 13, 18, 16)):
        c.box(3, *r, '#'); c.box(4, *r, '#')
    c.door(3, 0, 10, 'Pewter side'); c.box(3, 21, 8, 22, 13); c.door(3, 23, 10, 'Cerulean side')
    c.item(3, 8, 17); c.ruin(3, 12, 2, 14, 4, *SUN)
    # one floor down: three separate links
    c.path(2, (3, 4), (3, 9), (9, 9)); c.stair(2, 3, 3, '^')
    c.path(2, (12, 9), (13, 9), (13, 3)); c.box(2, 11, 2, 15, 4); c.stair(2, 12, 8, '^'); c.item(2, 11, 2)
    c.path(2, (18, 8), (18, 5), (21, 5), (21, 9)); c.stair(2, 18, 9, 'v')
    c.path(2, (22, 15), (22, 16)); c.stair(2, 22, 14, '^')
    # two floors down: the ring round the moon chamber
    c.box(1, 7, 10, 18, 17); c.box(0, 8, 11, 17, 16, tall=1); c.box(1, 8, 11, 17, 16, 'o'); c.box(2, 8, 11, 17, 16, 'o')
    c.g[1][9][11] = '.'; c.stair(1, 10, 9, '<')
    c.box(1, 12, 1, 19, 6); c.stair(1, 16, 3, '<'); c.path(1, (16, 6), (16, 10)); c.box(1, 12, 1, 16, 2, '#'); c.box(1, 12, 3, 15, 3, '#'); c.box(1, 14, 5, 14, 5, '#')
    c.box(1, 18, 1, 19, 2, tall=2); c.ruin(1, 18, 1, 19, 2, *SKEL)
    c.stair(1, 21, 10, '^'); c.path(1, (21, 11), (21, 14), (18, 14))
    c.stair(1, 22, 17, '^'); c.path(1, (22, 18), (12, 18), (12, 17))
    c.box(1, 1, 2, 9, 7); c.box(1, 5, 3, 7, 5, tall=2); c.path(1, (7, 13), (4, 13), (4, 7)); c.box(1, 1, 2, 2, 3, '~')
    c.ruin(1, 5, 3, 7, 5, *MOON); c.path(1, (4, 13), (2, 13), (2, 17)); c.item(1, 2, 17)
    c.stair(0, 9, 11, '^'); c.stair(0, 16, 16, 'v'); c.g[0][16][16] = 'v'
    c.ruin(0, 11, 12, 14, 15, *METEOR)
    return c


def union():
    c = Cave('union_cave', 'Union Cave', 20, 30, ['Lapras lake', 'Middle floor', 'Entrance floor'])
    # entrance floor
    c.path(2, (17, 1), (17, 3), (4, 3), (4, 11)); c.door(2, 17, 0, 'Route 32'); c.box(2, 7, 4, 12, 5, '~'); c.box(2, 2, 2, 5, 4)
    c.path(2, (4, 7), (12, 7), (12, 10)); c.box(2, 11, 10, 17, 15); c.box(2, 13, 12, 14, 13, '#')
    c.path(2, (11, 15), (2, 15)); c.box(2, 2, 15, 9, 19); c.box(2, 13, 16, 16, 18); c.item(2, 16, 18)
    c.path(2, (9, 19), (11, 19), (11, 22)); c.box(2, 10, 22, 16, 27); c.box(2, 12, 24, 14, 25, '~')
    c.path(2, (10, 24), (3, 24), (3, 28)); c.door(2, 3, 29, 'Route 33'); c.path(2, (6, 24), (6, 27)); c.item(2, 6, 27)
    # middle floor
    c.path(1, (4, 13), (10, 13), (10, 9), (18, 9), (18, 20)); c.stair(1, 4, 12, '^')
    c.box(1, 14, 5, 18, 8, tall=2); c.ruin(1, 15, 5, 17, 6, *TRIAL)
    c.path(1, (10, 9), (8, 9), (8, 6)); c.box(1, 2, 6, 7, 9, '~'); c.item(1, 8, 6)
    # the lake
    c.stair(0, 15, 10, '^'); c.path(0, (15, 11), (15, 13)); c.box(0, 12, 12, 17, 14)
    c.box(0, 3, 15, 11, 20, '~', 2); c.box(0, 5, 16, 7, 18); c.box(0, 12, 14, 12, 23, tall=1); c.box(0, 3, 21, 5, 22, '~', 2)
    c.box(0, 3, 23, 14, 23); c.box(0, 3, 24, 14, 28, '~'); c.box(1, 3, 23, 9, 28, 'o')
    c.path(0, (12, 18), (15, 18)); c.box(0, 15, 17, 16, 18, tall=2)
    for x in (12, 13, 14): c.g[1][24][x] = c.g[1][25][x] = '#'
    c.box(1, 12, 20, 18, 22); c.path(1, (12, 21), (8, 21), (8, 22)); c.stair(1, 9, 22, '>')
    c.ruin(0, 5, 16, 7, 18, *LUSH); c.ruin(0, 15, 17, 16, 18, *SKEL)
    return c


def victory():
    c = Cave('victory_road_sinnoh', 'Victory Road (Sinnoh)', 28, 30, ['Lake floor', 'Upper lake', 'Entrance hall', 'Platforms and bridges', 'Upper floor', 'Way out', None])
    c.box(2, 2, 9, 24, 27, tall=3)
    for x0, y0, x1, y1 in ((4, 22, 8, 24), (15, 21, 20, 25), (8, 17, 11, 19), (16, 15, 19, 18), (4, 11, 6, 14), (13, 10, 16, 12), (20, 9, 23, 12)):
        c.box(2, x0, y0, x1, y1, '#'); c.box(3, x0, y0, x1, y1)
    for p in (((9, 23), (14, 23)), ((17, 20), (17, 19)), ((12, 18), (15, 18)), ((7, 17), (6, 17), (6, 15)), ((7, 12), (12, 12)), ((17, 11), (19, 11))): c.path(3, *p, ch='=')
    c.stair(2, 6, 25, '^'); c.box(2, 10, 28, 12, 28); c.door(2, 11, 29, 'Route 223')
    c.box(4, 17, 2, 25, 8); c.box(4, 17, 2, 25, 8, '.', 2); c.stair(3, 22, 9, '^'); c.item(3, 19, 25); c.item(3, 4, 11)
    c.box(4, 23, 9, 23, 9, 'o')
    c.path(4, (17, 7), (9, 7)); c.box(4, 2, 2, 8, 7, tall=3); c.box(4, 7, 2, 8, 4, '#'); [c.box(q, 7, 2, 8, 4, '#') for q in (5, 6)]
    c.g[4][6][11] = '.'; c.stair(4, 11, 5, '^'); c.path(5, (11, 4), (11, 2), (15, 2), (15, 1)); c.door(5, 15, 0, 'Pokemon League')
    c.ruin(4, 3, 3, 5, 6, *PILLARS); c.ruin(4, 19, 3, 22, 6, *STONES)
    c.ruin(2, 9, 9, 11, 10, *STATUE); c.ruin(2, 22, 15, 23, 16, *SKEL)
    # below
    c.stair(1, 23, 24, '^'); c.box(1, 20, 25, 25, 27); c.path(1, (25, 25), (25, 3), (18, 3)); c.box(1, 18, 2, 20, 6); c.box(1, 6, 2, 17, 6, '~')
    c.path(1, (20, 26), (12, 26), (12, 20)); c.item(1, 25, 27)
    c.box(0, 5, 7, 18, 18, tall=2); c.box(0, 7, 7, 17, 13, '~'); c.fall(0, 1, [(9, 7), (10, 7), (14, 7), (15, 7)])
    for x in list(range(5, 9)) + [11, 12, 13, 16, 17, 18]: c.g[1][7][x] = '#'
    c.box(0, 12, 19, 12, 19); c.stair(0, 12, 19, 'v'); c.ruin(0, 15, 15, 17, 17, *LUSH)
    for y in range(9, 21, 2): c.path(0, (20, y), (26, y))
    for x, y in ((26, 10), (22, 10), (20, 12), (24, 12), (26, 14), (22, 14), (20, 16), (25, 16), (23, 18), (26, 18)): c.g[0][y][x] = '.'
    c.path(0, (18, 13), (20, 13)); c.item(0, 26, 19); c.box(0, 22, 20, 24, 23, tall=2); c.ruin(0, 22, 21, 24, 23, *SUN)
    return c


def mortar():
    c = Cave('mt_mortar', 'Mt. Mortar', 44, 33, ['Basement lake', 'Basement stairs', 'Main hall and lower cave', 'Terraces', 'Upper cave', None, None])
    # main hall: one waterfall down to a river
    c.box(2, 14, 8, 29, 31, tall=4); c.box(2, 18, 8, 25, 22, '~'); c.box(2, 16, 19, 27, 23, '~')
    c.box(4, 16, 2, 27, 7, '~'); c.fall(2, 4, [(x, 8) for x in range(19, 25)])
    for x in (*range(14, 19), *range(25, 30)):
        for z in (2, 3, 4): c.g[z][8][x] = '#'
    c.door(2, 24, 32, 'Route 42, middle'); c.door(2, 0, 30, 'Route 42, west')
    c.box(4, 13, 1, 15, 7); c.box(4, 28, 1, 31, 7); c.path(4, (13, 1), (31, 1))
    c.box(2, 27, 9, 29, 13, '#'); c.box(3, 27, 9, 29, 13); c.stair(2, 28, 14, '^'); c.stair(3, 28, 8, '^')
    # upper cave, east and west
    c.box(4, 32, 2, 42, 18, tall=2); c.box(4, 36, 2, 36, 6, '#'); c.box(4, 33, 4, 34, 6, '~'); c.box(4, 39, 8, 41, 11, '~'); c.box(4, 34, 14, 36, 16, '~')
    c.box(4, 34, 9, 35, 11, '#'); c.box(4, 37, 12, 37, 13, '#'); c.box(4, 38, 14, 41, 17, 'H'); c.g[4][14][39] = 's'; c.item(4, 41, 17)
    c.ruin(4, 38, 3, 41, 6, *STONES)
    c.box(4, 2, 2, 12, 12, tall=3); c.box(4, 7, 4, 7, 8, '#'); c.box(4, 9, 8, 11, 11, '~'); c.box(4, 2, 10, 4, 12, 'H'); c.g[4][10][4] = 's'; c.item(4, 2, 12)
    c.ruin(4, 3, 4, 5, 7, *PILLARS)
    # lower cave, east
    c.path(2, (30, 26), (36, 26), (36, 20), (41, 20), (41, 29), (33, 29), (33, 26)); c.path(2, (36, 20), (36, 15), (32, 15)); c.path(2, (36, 17), (40, 17)); c.item(2, 40, 17)
    c.box(2, 38, 22, 40, 27, tall=3); c.path(2, (41, 24), (38, 24)); c.ruin(2, 38, 23, 40, 25, *DAIS)
    c.stair(2, 32, 14, '^'); c.path(3, (32, 13), (32, 11)); c.stair(3, 32, 10, '^')
    # lower cave, west
    c.path(2, (1, 30), (3, 30), (3, 24), (8, 24), (8, 28), (14, 28)); c.box(2, 2, 14, 11, 21, tall=2); c.path(2, (5, 24), (5, 21)); c.path(2, (8, 24), (8, 21))
    c.box(2, 6, 16, 7, 18, '#'); c.box(3, 6, 16, 7, 18, '#'); c.box(2, 9, 14, 11, 16, 'H'); c.g[2][16][10] = 's'; c.item(2, 11, 14)
    c.path(2, (8, 24), (11, 24), (11, 26)); c.item(2, 11, 26); c.ruin(2, 2, 14, 4, 16, *LUSH)
    # basement
    c.stair(1, 15, 12, '^'); c.path(1, (15, 13), (12, 13), (12, 15)); c.box(0, 2, 17, 13, 31, tall=2); c.stair(0, 12, 16, '^')
    c.box(0, 4, 19, 11, 28, '~'); c.box(0, 7, 22, 9, 24); c.ruin(0, 7, 22, 9, 23, *TRIAL); c.box(0, 2, 28, 3, 28, '#')
    c.path(0, (13, 30), (34, 30), (34, 27)); c.box(0, 20, 26, 26, 31); c.box(0, 20, 25, 21, 26, tall=2); c.box(0, 24, 27, 26, 28, '~'); c.ruin(0, 20, 25, 21, 26, *SKEL)
    c.stair(0, 34, 26, '^'); c.path(1, (34, 25), (34, 23)); c.stair(1, 34, 22, '^'); c.path(2, (34, 21), (36, 21))
    c.path(0, (29, 30), (29, 26)); c.item(0, 29, 26)
    # more ways round: loops and dead ends in the lower cave and basement, and a third way up
    for q in (((36, 17), (32, 17), (32, 19), (30, 19)), ((33, 29), (33, 31), (41, 31), (41, 29)), ((38, 29), (38, 31)),
              ((12, 19), (13, 19)), ((8, 14), (8, 9), (3, 9), (3, 13)), ((8, 9), (12, 9))): c.path(2, *q)
    c.stair(2, 12, 8, '^'); c.path(3, (12, 7), (12, 5)); c.stair(3, 12, 4, '^')
    for q in (((16, 30), (16, 20), (22, 20), (22, 25)), ((18, 20), (18, 16)), ((31, 30), (31, 20), (38, 20), (38, 28), (34, 28)), ((31, 24), (28, 24))): c.path(0, *q)
    c.item(0, 18, 16); c.item(0, 28, 24)
    return c


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True); n = 0
    for f in (tohjo, moon, union, victory, mortar):
        c = f(); bad = c.check(); n += len(bad)
        print(c.title, c.stats, f'{len(c.ruins)} ruins', 'OK' if not bad else f'{len(bad)} problems'); [print('   ', b) for b in bad[:14]]
        c.write(os.path.join(OUT, c.key + '.txt')); c.render(os.path.join(OUT, c.key + '.png'))
    raise SystemExit(n > 0)
