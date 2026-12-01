"""Minimal NBT read/write for structure-block templates (gzipped .nbt).

Reader is a copy of the nbtpeek helper's parser; writer added for the
skyscraper prototypes. Stand-alone, standard library only.
"""
import gzip
import io
import struct
import zipfile

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG, TAG_FLOAT, TAG_DOUBLE = 0, 1, 2, 3, 4, 5, 6
TAG_BYTE_ARRAY, TAG_STRING, TAG_LIST, TAG_COMPOUND, TAG_INT_ARRAY, TAG_LONG_ARRAY = 7, 8, 9, 10, 11, 12


# ---------------------------------------------------------------- reading
def _read(f):
    def u(fmt, n):
        return struct.unpack('>' + fmt, f.read(n))[0]

    def s():
        return f.read(u('H', 2)).decode('utf-8', 'replace')

    def payload(t):
        if t == 1: return u('b', 1)
        if t == 2: return u('h', 2)
        if t == 3: return u('i', 4)
        if t == 4: return u('q', 8)
        if t == 5: return u('f', 4)
        if t == 6: return u('d', 8)
        if t == 7: return f.read(u('i', 4))
        if t == 8: return s()
        if t == 9:
            et = u('b', 1); n = u('i', 4)
            return [payload(et) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                tt = u('b', 1)
                if tt == 0:
                    return d
                k = s(); d[k] = payload(tt)
        if t == 11:
            n = u('i', 4); return [u('i', 4) for _ in range(n)]
        if t == 12:
            n = u('i', 4); return [u('q', 8) for _ in range(n)]
        raise ValueError('bad tag %r' % t)

    t = u('b', 1); s()
    return payload(t)


def read_bytes(raw):
    try:
        raw = gzip.decompress(raw)
    except OSError:
        pass
    return _read(io.BytesIO(raw))


def read_file(path):
    with open(path, 'rb') as fh:
        return read_bytes(fh.read())


def read_zip_member(zip_path, member):
    with zipfile.ZipFile(zip_path) as z:
        return read_bytes(z.read(member))


def voxels(root, skip_air=True):
    """{(x,y,z): (name, props)} for a structure template root."""
    pal = root['palette'] if 'palette' in root else root['palettes'][0]
    out = {}
    for b in root['blocks']:
        p = pal[b['state']]
        n = p['Name']
        if skip_air and n in ('minecraft:air', 'minecraft:cave_air', 'minecraft:structure_void'):
            continue
        out[tuple(b['pos'])] = (n, p.get('Properties', {}))
    return out


# ---------------------------------------------------------------- typed reading
def read_typed_bytes(raw):
    """Like read_bytes, but every value keeps its NBT tag type (Byte, Short, Int,
    Long, Float, Double, List(tag), IntArray, LongArray, ByteArray), so subtrees
    such as entity NBT can be written back unchanged."""
    try:
        raw = gzip.decompress(raw)
    except OSError:
        pass
    f = io.BytesIO(raw)

    def u(fmt, n):
        return struct.unpack('>' + fmt, f.read(n))[0]

    def s():
        return f.read(u('H', 2)).decode('utf-8', 'surrogateescape')   # byte-exact round trip

    def payload(t):
        if t == 1: return Byte(u('b', 1))
        if t == 2: return Short(u('h', 2))
        if t == 3: return Int(u('i', 4))
        if t == 4: return Long(u('q', 8))
        if t == 5: return Float(u('f', 4))
        if t == 6: return Double(u('d', 8))
        if t == 7: return ByteArray(f.read(u('i', 4)))
        if t == 8: return s()
        if t == 9:
            et = u('b', 1); n = u('i', 4)
            return List(et, [payload(et) for _ in range(n)])
        if t == 10:
            d = {}
            while True:
                tt = u('b', 1)
                if tt == 0:
                    return d
                k = s(); d[k] = payload(tt)
        if t == 11:
            n = u('i', 4); return IntArray([u('i', 4) for _ in range(n)])
        if t == 12:
            n = u('i', 4); return LongArray([u('q', 8) for _ in range(n)])
        raise ValueError('bad tag %r' % t)

    t = u('b', 1); s()
    return payload(t)


# ---------------------------------------------------------------- writing
# Typed wrappers so the writer knows which tag to emit.
class Int(int): pass
class Byte(int): pass
class Short(int): pass
class Long(int): pass
class Float(float): pass
class Double(float): pass


class IntArray(list): pass
class LongArray(list): pass
class ByteArray(bytes): pass


class List(list):
    """List with an explicit element tag (needed for empty lists)."""
    def __init__(self, tag, items=()):
        super().__init__(items)
        self.tag = tag


def _tag_of(v):
    if isinstance(v, IntArray): return TAG_INT_ARRAY
    if isinstance(v, LongArray): return TAG_LONG_ARRAY
    if isinstance(v, (ByteArray, bytes)): return TAG_BYTE_ARRAY
    if isinstance(v, Byte): return TAG_BYTE
    if isinstance(v, Short): return TAG_SHORT
    if isinstance(v, Long): return TAG_LONG
    if isinstance(v, Float): return TAG_FLOAT
    if isinstance(v, Double): return TAG_DOUBLE
    if isinstance(v, bool): return TAG_BYTE
    if isinstance(v, int): return TAG_INT
    if isinstance(v, float): return TAG_DOUBLE
    if isinstance(v, str): return TAG_STRING
    if isinstance(v, dict): return TAG_COMPOUND
    if isinstance(v, List): return TAG_LIST
    if isinstance(v, list): return TAG_LIST
    raise TypeError(type(v))


def _w_payload(out, t, v):
    if t == TAG_BYTE: out.write(struct.pack('>b', int(v)))
    elif t == TAG_SHORT: out.write(struct.pack('>h', v))
    elif t == TAG_INT: out.write(struct.pack('>i', v))
    elif t == TAG_LONG: out.write(struct.pack('>q', v))
    elif t == TAG_FLOAT: out.write(struct.pack('>f', v))
    elif t == TAG_DOUBLE: out.write(struct.pack('>d', v))
    elif t == TAG_STRING:
        b = v.encode('utf-8', 'surrogateescape'); out.write(struct.pack('>H', len(b))); out.write(b)
    elif t == TAG_LIST:
        et = v.tag if isinstance(v, List) else (_tag_of(v[0]) if v else TAG_END)
        out.write(struct.pack('>bi', et, len(v)))
        for item in v:
            _w_payload(out, et, item)
    elif t == TAG_INT_ARRAY:
        out.write(struct.pack('>i', len(v)))
        for x in v:
            out.write(struct.pack('>i', x))
    elif t == TAG_LONG_ARRAY:
        out.write(struct.pack('>i', len(v)))
        for x in v:
            out.write(struct.pack('>q', x))
    elif t == TAG_BYTE_ARRAY:
        out.write(struct.pack('>i', len(v))); out.write(bytes(v))
    elif t == TAG_COMPOUND:
        for k, item in v.items():
            it = _tag_of(item)
            out.write(struct.pack('>b', it))
            _w_payload(out, TAG_STRING, k)
            _w_payload(out, it, item)
        out.write(b'\x00')
    else:
        raise ValueError(t)


def write_file(path, root):
    buf = io.BytesIO()
    buf.write(struct.pack('>b', TAG_COMPOUND))
    _w_payload(buf, TAG_STRING, '')
    _w_payload(buf, TAG_COMPOUND, root)
    with open(path, 'wb') as fh:
        fh.write(gzip.compress(buf.getvalue()))
