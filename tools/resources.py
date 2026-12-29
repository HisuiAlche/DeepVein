"""Verify source assets and their exact packaged bytes against reviewed hashes."""
import argparse
import hashlib
import subprocess
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / 'tools/resources.sha256'


def digest(data):
    return hashlib.sha256(data).hexdigest()


def entries(target):
    yield 'deepvein.example.ini', 'vein/deepvein.example.ini'
    for name in ('LICENSE', 'THIRD_PARTY.md'):
        yield name, 'META-INF/' + name
    roots = ['common/src/main/resources']
    if target != 'desktop':
        roots.extend(['src/main/resources', target + '/src/main/resources'])
    for root in roots:
        for file in sorted((ROOT / root).rglob('*')):
            if file.is_file():
                entry = file.relative_to(ROOT / root).as_posix()
                if target.startswith('neoforge-'):
                    entry = entry.replace('/loot_tables/', '/loot_table/')
                yield file.relative_to(ROOT).as_posix(), entry


def verify(target, jar=None, tracked=False):
    manifest = {}
    for line in MANIFEST.read_text(encoding='utf8').splitlines():
        key, checksum, path, entry = line.split()
        if key == target:
            manifest[path] = (checksum, entry)
    if not manifest:
        raise SystemExit(f'No resource manifest for {target}')
    actual = dict(entries(target))
    if tracked:
        files = set(subprocess.check_output(['git','ls-files','-z'], cwd=ROOT).decode().split('\0'))
        missing = set(manifest) - files
        if missing:
            raise SystemExit(f'Untracked resources: {sorted(missing)}')
    for path, (checksum, entry) in manifest.items():
        if actual.get(path) != entry:
            raise SystemExit(f'Missing required resource: {path}')
        if digest((ROOT / path).read_bytes()) != checksum:
            raise SystemExit(f'Changed resource: {path}')
    extra = set(actual) - set(manifest)
    if extra:
        raise SystemExit(f'Unreviewed resources: {sorted(extra)}')
    if jar:
        with ZipFile(jar) as z:
            if z.testzip() or len(z.namelist()) != len(set(z.namelist())):
                raise SystemExit(f'Corrupt or duplicate entry in {jar}')
            for path, (checksum, entry) in manifest.items():
                data = z.read(entry)
                if entry.endswith('mods.toml'):
                    data = data.replace(b'\r\n',b'\n')
                    import os
                    version = os.environ.get('DEEPVEIN_VERSION','0.0.0-local.1')
                    data = data.replace(('version="'+version+'"').encode(), b'version="${modVersion}"')
                if digest(data) != checksum:
                    raise SystemExit(f'Incorrect JAR resource: {entry}')
    print(f'{target}: verified {len(manifest)} resources in {jar or "source"}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('target', nargs='+')
    parser.add_argument('--jar', type=Path)
    parser.add_argument('--tracked', action='store_true')
    parser.add_argument('--write', action='store_true', help='Replace the manifest for all listed targets')
    args = parser.parse_args()
    if args.write:
        lines = [f'{t} {digest((ROOT / p).read_bytes())} {p} {e}\n'
                 for t in args.target for p, e in entries(t)]
        MANIFEST.write_text(''.join(lines), encoding='utf8', newline='\n')
    for t in args.target:
        verify(t, args.jar, args.tracked)
