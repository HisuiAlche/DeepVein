"""Validate shared UI, native messages and timing-indexed voice captions."""
from pathlib import Path
import json
import re

ROOT = Path(__file__).resolve().parents[1]
COMMON = ROOT / 'common/src/main/resources/vein'
NATIVE = ROOT / 'src/main/resources/assets/deepvein/lang'
# Identical translations require an explicit exception by key.
SHARED = set()


def entries(rows):
    data = {}
    for k, v in rows:
        if k in data or not k or not v.strip():
            raise ValueError(f'Duplicate or empty translation: {k}')
        data[k] = v
    return data


def read(path):
    text = path.read_text(encoding='utf8')
    if path.suffix == '.json':
        return json.loads(text, object_pairs_hook=entries)
    return entries(line.replace(r'\s', ' ').split('\t') for line in text.splitlines())


def compare(en, ja):
    if en.keys() != ja.keys():
        raise ValueError(f'Different keys: {en.keys() ^ ja.keys()}')
    for k, value in en.items():
        if value == ja[k] and k not in SHARED:
            raise ValueError(f'Unreviewed identical text: {k}')
        if re.search('[ぁ-ヿ一-鿿]', value):
            raise ValueError(f'Japanese in English: {k}')
        if re.findall(r'%(?:\d+\$)?[sdf]', value) != re.findall(r'%(?:\d+\$)?[sdf]', ja[k]):
            raise ValueError(f'Argument mismatch: {k}')
        if k.startswith('chapter.') and (len(value.split('|')) != 10 or not all(value.split('|'))):
            raise ValueError(f'Missing story line: {k}')


def verify():
    en, ja = [read(COMMON/'lang'/f'{code}.tsv') for code in ('en_us','ja_jp')]
    native = [read(NATIVE/f'{code}.json') for code in ('en_us','ja_jp')]
    compare(en, ja)
    compare(*native)
    for data, messages in zip((en, ja), native):
        for k, v in messages.items():
            if k.startswith('message.deepvein.') and data[k.removeprefix('message.deepvein.')] != v:
                raise ValueError(f'Native message differs: {k}')
    lines = (COMMON/'lines.tsv').read_text(encoding='utf8').splitlines()[1:]
    if len(lines) != 69:
        raise ValueError('Expected 69 timed lines')
    for i, line in enumerate(lines):
        fields = line.split('\t')
        if int(fields[0]) != i or ja[f'voice.{i}'] != fields[-1] or int(fields[4]) <= 0:
            raise ValueError(f'Missing or shifted subtitle: {i}')
    for path in ROOT.glob('*/src/main/java/vein/*.java'):
        for key in re.findall(r'Lang\.get\("([^"]+)"\)',path.read_text(encoding='utf8')):
            if key not in en:
                raise ValueError(f'{path.name}: missing {key}')
    print(f'Languages OK: {len(en)} shared, {len(native[0])} native, {len(lines)} timed lines')


if __name__ == '__main__':
    verify()
