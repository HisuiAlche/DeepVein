"""Verify source assets and their exact packaged bytes against reviewed hashes."""
import argparse
import hashlib
import os
import re
import subprocess
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / 'tools/resources.sha256'
TARGETS = ('desktop', 'forge-1.20.1', 'neoforge-1.21.1', 'neoforge-26.1')


def version():
    value = os.environ.get('DEEPVEIN_VERSION', '0.0.0-local.1')
    if not re.fullmatch(r'[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?', value):
        raise SystemExit('Expected X.Y.Z or X.Y.Z-suffix')
    return value


def digest(data):
    return hashlib.sha256(data).hexdigest()


def resource_hash(path):
    data = (ROOT / path).read_bytes()
    if Path(path).suffix.lower() not in ('.pcm', '.png', '.otf', '.nbt') and b'\r\n' in data:
        raise SystemExit(f'Use LF before hashing {path} to match Git checkout')
    return digest(data)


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
    release = version()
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
        if resource_hash(path) != checksum:
            raise SystemExit(f'Changed resource: {path}')
    extra = set(actual) - set(manifest)
    if extra:
        raise SystemExit(f'Unreviewed resources: {sorted(extra)}')
    if jar:
        with ZipFile(jar) as z:
            if z.testzip() or len(z.namelist()) != len(set(z.namelist())):
                raise SystemExit(f'Corrupt or duplicate entry in {jar}')
            if any(p.endswith(('Game.class','GameSuite.class','SmokeClient.class')) for p in z.namelist()):
                raise SystemExit('Test code found in production JAR')
            if any(p.startswith(('vein/Capture.', 'vein/Capture$', 'docs/images/', 'tools/press/'))
                   or p.lower().endswith(('.mp4', '.mov', '.webm', '.gif')) for p in z.namelist()):
                raise SystemExit('Capture tools or promotional media found in production JAR')
            if target == 'desktop':
                data = z.read('META-INF/MANIFEST.MF')
                if ('Implementation-Version: ' + release).encode() not in data.splitlines():
                    raise SystemExit('Desktop version mismatch')
            for path, (checksum, entry) in manifest.items():
                if entry not in z.namelist():
                    raise SystemExit(f'Missing JAR resource: {entry}')
                data = z.read(entry)
                if entry.endswith('mods.toml'):
                    data = data.replace(b'\r\n',b'\n')
                    marker = ('version="' + release + '"').encode()
                    if marker not in data.splitlines():
                        raise SystemExit(f'Mod version mismatch: {entry}')
                    data = data.replace(marker, b'version="${modVersion}"')
                if digest(data) != checksum:
                    raise SystemExit(f'Incorrect JAR resource: {entry}')
    print(f'{target}: verified {len(manifest)} resources in {jar or "source"}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('target', nargs='+', choices=TARGETS)
    parser.add_argument('--jar', type=Path)
    parser.add_argument('--tracked', action='store_true')
    parser.add_argument('--write', action='store_true', help='Replace the manifest for all listed targets')
    args = parser.parse_args()
    if args.write:
        if sorted(args.target) != sorted(TARGETS):
            parser.error('--write requires every target exactly once')
        lines = [f'{t} {resource_hash(p)} {p} {e}\n'
                 for t in args.target for p, e in entries(t)]
        MANIFEST.write_text(''.join(lines), encoding='utf8', newline='\n')
    for t in args.target:
        verify(t, args.jar, args.tracked)
