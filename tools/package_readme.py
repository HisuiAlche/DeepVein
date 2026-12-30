"""Render the repository guide for flat distribution folders without media."""
import re
from pathlib import Path
from resources import version

ROOT = Path(__file__).resolve().parents[1]
ONLINE = 'https://github.com/HisuiAlche/DeepVein/blob/main/'


def render(name, build_path='docs/BUILD.md'):
    text = (ROOT / name).read_text(encoding='utf8')
    text = re.sub(r'<!-- online -->.*?<!-- /online -->', '', text, flags=re.S)
    text = re.sub(r'^!\[.*?\]\(docs/images/[^)]+\)\n', '', text, flags=re.M)
    text = re.sub(r'^## (紹介映像|Watch the game)\s*$', lambda m: '## ' +
                  ('遊び方' if name == 'README.md' else 'How to play')+'\n', text, flags=re.M)
    text = re.sub(r'^正式版は公開準備中です。公開後は\s*', '', text, flags=re.M)
    text = text.replace('The first public release is in preparation. Once available, choose', 'Choose')

    def link(m):
        dest = m[1]
        if dest == 'docs/BUILD.md':
            dest = build_path
        elif dest not in {'README.md', 'README.en.md', 'LICENSE', 'THIRD_PARTY.md'} and not dest.startswith('https://'):
            dest = ONLINE + dest
        return '](' + dest + ')'

    text = re.sub(r'\]\(([^)]+)\)', link, text)
    text = re.sub(r'\n{3,}', '\n\n', text)
    return text.replace('\n',f'\nDeep Vein {version()}\n',1)


if __name__ == '__main__':
    for name in ('README.md','README.en.md'):
        (ROOT/'package'/name).write_text(render(name,'BUILD.md'),encoding='utf8')
