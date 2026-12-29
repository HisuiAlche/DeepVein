"""Desktop build. Use ForgeGradle for the full Forge release."""
from pathlib import Path
import argparse, subprocess, tempfile, os
from zipfile import ZipFile, ZIP_DEFLATED
root=Path(__file__).resolve().parents[1]
source=root/'src/main/java/vein'
res=root/'src/main/resources'
v='0.0.0-local.1'
adapters={'House','Tables','Relay','Decor','Exchange','Wallet','ShopScreen','DeepVein','Console'}
manifest=b'Manifest-Version: 1.0\r\nMain-Class: vein.Desktop\r\n\r\n'
def write_jar(path,classes):
    with ZipFile(path,'w',ZIP_DEFLATED) as z:
        z.writestr('META-INF/MANIFEST.MF',manifest)
        for p in sorted(classes.rglob('*.class')):
            assert p.read_bytes()[6:8]==bytes([0,61]), p
            z.write(p,p.relative_to(classes).as_posix())
        for name in ('LICENSE','THIRD_PARTY.md'):z.write(root/name,'META-INF/'+name)
        z.write(root/'deepvein.example.ini','vein/deepvein.example.ini')
        for p in sorted((res/'vein').rglob('*')):
            if p.is_file():z.write(p,p.relative_to(res).as_posix())
    with ZipFile(path) as z:
        assert not z.testzip() and len(z.namelist())==len(set(z.namelist()))
        for i in range(69):assert z.getinfo(f'vein/audio/mina{i}.pcm').file_size>8000
        print(path)
def compile_java(dest,files,*flags):
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-d',dest,*flags,*sorted(files)],check=True)
def build(a,work):
    out=a.out.resolve();out.mkdir(parents=True,exist_ok=True)
    classes=work/'classes'
    compile_java(classes,[p for p in source.glob('*.java') if p.stem not in adapters])
    desktop=out/f'DeepVein-Desktop-{v}.jar'
    write_jar(desktop,classes)
    if a.test:
        tests=work/'tests'
        compile_java(tests,(root/'tests').glob('*.java'),'-cp',desktop)
        for name in 'SeatNotice CounterGap ChipTest PrizeTest DayTest HallTest CustomTest CustomRates KroonTest WatchBench Pacing Seven VoiceSafety VoiceRoutes Spoken AudioTest SoundCheck Flow Economy Promotion Guide Controls Bench WingTest Verify Audit Continuity DigitCheck'.split():
            subprocess.run(['java','-Xmx550m','-Djava.awt.headless=true','-cp',os.pathsep.join(map(str,[tests,desktop])),'vein.'+name],cwd=out,check=True)
    if a.zip:
        if ('java -jar "'+desktop.name+'"') not in (root/'tools/Play.cmd').read_text(encoding='utf-8'):
            raise ValueError('Launcher and Desktop jar names differ')
        with ZipFile(desktop.with_suffix('.zip'),'w',ZIP_DEFLATED) as z:
            z.write(desktop,desktop.name)
            z.write(root/'tools/Play.cmd','Play.cmd')
            z.write(root/'README.md','README.md')
if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--out',type=Path,default=root/'build/dist')
    parser.add_argument('--test',action='store_true')
    parser.add_argument('--zip',action='store_true')
    with tempfile.TemporaryDirectory() as td:build(parser.parse_args(),Path(td))
