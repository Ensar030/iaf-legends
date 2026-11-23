"""Minimal NBT reader/writer (gzip structure files) without dependencies.

Values are decoded to Python types; tag types are kept in a parallel form so files can be written back unchanged:
every compound is a dict, every list a TagList, numbers are wrapped in Tag(type, value) only where the type would be ambiguous.
"""
import gzip
import struct

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)


class Tag:
    """A typed scalar or array (so ints keep their NBT type on write)."""
    __slots__ = ("type", "value")

    def __init__(self, type_, value):
        self.type = type_
        self.value = value

    def __repr__(self):
        return f"Tag({self.type},{self.value!r})"


class TagList(list):
    def __init__(self, elem_type, items=()):
        super().__init__(items)
        self.elem_type = elem_type


class Compound(dict):
    pass


def _read(buf, pos, t):
    if t == BYTE:
        return Tag(BYTE, struct.unpack_from(">b", buf, pos)[0]), pos + 1
    if t == SHORT:
        return Tag(SHORT, struct.unpack_from(">h", buf, pos)[0]), pos + 2
    if t == INT:
        return Tag(INT, struct.unpack_from(">i", buf, pos)[0]), pos + 4
    if t == LONG:
        return Tag(LONG, struct.unpack_from(">q", buf, pos)[0]), pos + 8
    if t == FLOAT:
        return Tag(FLOAT, struct.unpack_from(">f", buf, pos)[0]), pos + 4
    if t == DOUBLE:
        return Tag(DOUBLE, struct.unpack_from(">d", buf, pos)[0]), pos + 8
    if t == BYTE_ARRAY:
        n = struct.unpack_from(">i", buf, pos)[0]
        return Tag(BYTE_ARRAY, bytes(buf[pos + 4:pos + 4 + n])), pos + 4 + n
    if t == STRING:
        n = struct.unpack_from(">H", buf, pos)[0]
        return buf[pos + 2:pos + 2 + n].decode("utf-8"), pos + 2 + n
    if t == LIST:
        et, n = struct.unpack_from(">bi", buf, pos)
        pos += 5
        out = TagList(et)
        for _ in range(n):
            v, pos = _read(buf, pos, et)
            out.append(v)
        return out, pos
    if t == COMPOUND:
        out = Compound()
        while True:
            ct = buf[pos]
            pos += 1
            if ct == END:
                return out, pos
            n = struct.unpack_from(">H", buf, pos)[0]
            name = buf[pos + 2:pos + 2 + n].decode("utf-8")
            pos += 2 + n
            out[name], pos = _read(buf, pos, ct)
    if t == INT_ARRAY:
        n = struct.unpack_from(">i", buf, pos)[0]
        return Tag(INT_ARRAY, list(struct.unpack_from(f">{n}i", buf, pos + 4))), pos + 4 + 4 * n
    if t == LONG_ARRAY:
        n = struct.unpack_from(">i", buf, pos)[0]
        return Tag(LONG_ARRAY, list(struct.unpack_from(f">{n}q", buf, pos + 4))), pos + 4 + 8 * n
    raise ValueError(f"bad tag {t}")


def load(path):
    buf = gzip.open(path, "rb").read()
    assert buf[0] == COMPOUND
    n = struct.unpack_from(">H", buf, 1)[0]
    root, _ = _read(buf, 3 + n, COMPOUND)
    return root


def _type_of(v):
    if isinstance(v, Tag):
        return v.type
    if isinstance(v, str):
        return STRING
    if isinstance(v, TagList):
        return LIST
    if isinstance(v, dict):
        return COMPOUND
    if isinstance(v, bool):
        return BYTE
    if isinstance(v, int):
        return INT
    if isinstance(v, float):
        return DOUBLE
    raise TypeError(type(v))


def _write(out, v, t):
    if isinstance(v, Tag):
        v = v.value
    if t == BYTE:
        out += struct.pack(">b", int(v))
    elif t == SHORT:
        out += struct.pack(">h", v)
    elif t == INT:
        out += struct.pack(">i", v)
    elif t == LONG:
        out += struct.pack(">q", v)
    elif t == FLOAT:
        out += struct.pack(">f", v)
    elif t == DOUBLE:
        out += struct.pack(">d", v)
    elif t == BYTE_ARRAY:
        out += struct.pack(">i", len(v)) + bytes(v)
    elif t == STRING:
        b = v.encode("utf-8")
        out += struct.pack(">H", len(b)) + b
    elif t == LIST:
        et = v.elem_type if isinstance(v, TagList) else (_type_of(v[0]) if v else END)
        if v and et == END:
            et = _type_of(v[0])
        out += struct.pack(">bi", et, len(v))
        for item in v:
            _write(out, item, et)
    elif t == COMPOUND:
        for k, item in v.items():
            it = _type_of(item)
            out += bytes([it])
            kb = k.encode("utf-8")
            out += struct.pack(">H", len(kb)) + kb
            _write(out, item, it)
        out += bytes([END])
    elif t == INT_ARRAY:
        out += struct.pack(">i", len(v)) + struct.pack(f">{len(v)}i", *v)
    elif t == LONG_ARRAY:
        out += struct.pack(">i", len(v)) + struct.pack(f">{len(v)}q", *v)


def save(path, root):
    out = bytearray([COMPOUND]) + struct.pack(">H", 0)
    _write(out, root, COMPOUND)
    with gzip.open(path, "wb") as f:
        f.write(bytes(out))


def val(v):
    return v.value if isinstance(v, Tag) else v
