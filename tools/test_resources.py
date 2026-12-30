"""Exercise failure paths without modifying the checkout."""
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
from zipfile import ZipFile

import resources


class RequiredResources(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.asset = 'common/src/main/resources/vein/audio/mina0.pcm'
        self.path = self.root / self.asset
        self.path.parent.mkdir(parents=True)
        for name in ('LICENSE', 'THIRD_PARTY.md', 'deepvein.example.ini'):
            (self.root / name).write_bytes(name.encode())
        self.manifest = self.root / 'expected'
        patches = patch.multiple(resources, ROOT=self.root, MANIFEST=self.manifest)
        patches.start()
        self.addCleanup(patches.stop)
        lines = [f'desktop {resources.digest((self.root / p).read_bytes())} {p} {e}'
                 for p, e in resources.entries('desktop')]
        lines.append(f'desktop {resources.digest(b"original")} {self.asset} vein/audio/mina0.pcm')
        self.manifest.write_text('\n'.join(lines), encoding='utf8')

    def test_crlf(self):
        (self.root / 'LICENSE').write_bytes(b'LICENSE\r\n')
        with self.assertRaisesRegex(SystemExit, 'Use LF'):
            resources.verify('desktop')

    def test_missing(self):
        with self.assertRaisesRegex(SystemExit, 'Missing required resource'):
            resources.verify('desktop')

    def test_corrupt(self):
        self.path.write_bytes(b'changed')
        with self.assertRaisesRegex(SystemExit, 'Changed resource'):
            resources.verify('desktop')

    def test_press_files_are_excluded(self):
        self.path.write_bytes(b'original')
        jar = self.root / 'press.jar'
        for entry in ('vein/Capture.class', 'docs/images/play.jpg', 'trailer.mp4'):
            with self.subTest(entry=entry):
                with ZipFile(jar, 'w') as z:
                    z.writestr(entry, b'capture')
                with self.assertRaisesRegex(SystemExit, 'Capture tools'):
                    resources.verify('desktop', jar)

    def test_omitted_from_archive(self):
        self.path.write_bytes(b'original')
        jar = self.root / 'missing.jar'
        with ZipFile(jar, 'w') as z:
            z.writestr('META-INF/MANIFEST.MF', 'Implementation-Version: ' + resources.version())
            for path, entry in resources.entries('desktop'):
                if path != self.asset:
                    z.write(self.root / path, entry)
        with self.assertRaisesRegex(SystemExit, 'Missing JAR resource'):
            resources.verify('desktop', jar)


if __name__ == '__main__':
    unittest.main()
