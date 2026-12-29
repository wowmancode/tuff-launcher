#!/usr/bin/env python3
"""Check AArch64 ELF PT_LOAD alignment and GNU_RELRO ending addresses."""
import struct
import sys
import zipfile
from pathlib import Path


def check(name, data):
    assert data[:6] == b'\x7fELF\x02\x01', name
    assert struct.unpack_from('<H', data, 18)[0] == 183, name
    offset = struct.unpack_from('<Q', data, 32)[0]
    size, count = struct.unpack_from('<HH', data, 54)
    loads = []
    relro = []
    for i in range(count):
        kind, _, off, va, _, _, length, alignment = struct.unpack_from(
            '<IIQQQQQQ', data, offset + size*i)
        if kind == 1:
            loads.append(alignment >= 16384 and (va-off) % 16384 == 0)
        elif kind == 0x6474e552:
            relro.append((va+length) % 16384 == 0)
    ok = bool(loads) and all(loads+relro)
    print('16K' if ok else 'FAIL', name)
    return ok


def inspect(path):
    if path.is_dir():
        for entry in sorted(path.rglob('*.so')):
            yield check(entry.name, entry.read_bytes())
    elif path.suffix == '.apk':
        with zipfile.ZipFile(path) as apk:
            assert 'assets/triangle.jar' in apk.namelist()
            assert 'lib/arm64-v8a/libpojavexec.so' in apk.namelist()
            for name in apk.namelist():
                if name.endswith('.so'):
                    yield check(name, apk.read(name))
    else:
        yield check(path.name, path.read_bytes())


checks = [ok for arg in sys.argv[1:] for ok in inspect(Path(arg))]
sys.exit(0 if checks and all(checks) else 1)
