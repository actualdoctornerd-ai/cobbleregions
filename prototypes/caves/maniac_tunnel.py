"""The Maniac Tunnel, drawn by hand: one long tunnel (C-31). Run: python prototypes/caves/maniac_tunnel.py"""
from kit import Cave, SMALL, BIG


def maniac_tunnel():
    c = Cave('maniac_tunnel', 'Maniac Tunnel', 96, 15, 4, (0,))
    c.box(0, (2, 2, 12, 12), (12, 5, 89, 8), (84, 2, 93, 11)); c.door(0, 93, 8, 'Route 214'); c.ruin(0, 3, 4, 7, 8, BIG % 'brick_2'); c.ruin(0, 87, 3, 88, 4, SMALL % 'brick_5')
    c.write()


if __name__ == '__main__': maniac_tunnel()
