"""Build the Wusel source distribution without runtime data or cache files."""
import argparse
from pathlib import Path
import re
from zipfile import ZIP_DEFLATED, ZipFile

PROJECT = Path(__file__).resolve().parents[1]
APP = PROJECT / 'wusel'
SKIP = {'__pycache__', '.venv', 'node_modules', '.git', 'work'}

def files():
    android = PROJECT / 'android'
    for name in ('settings.gradle', 'build.gradle', 'gradle.properties', 'gradlew', 'gradlew.bat',
                 'gradle/wrapper/gradle-wrapper.jar', 'gradle/wrapper/gradle-wrapper.properties'):
        yield android / name
    for path in (android / 'src').rglob('*'):
        if path.is_file() and path.suffix in {'.java', '.xml', '.png'}:
            yield path
    for name in ('wusel', 'tests', 'tools', '.github'):
        for path in (PROJECT / name).rglob('*'):
            if path.is_file() and not any(part in SKIP for part in path.relative_to(PROJECT).parts) and path.suffix not in {'.pyc','.sqlite3','.db'}:
                yield path
    for name in ('README.md','README.de.md','VALIDATION.md','agent.md','AGENTS.md','LIVE_UPDATES_PLAN.md','BRANDING.md','requirements-dev.txt','themes-settings.png'):
        path = PROJECT / name
        if path.exists():
            yield path
    yield from PROJECT.glob('theme-*.png')

def build(output=None):
    config = (APP / 'config.yaml').read_text(encoding='utf-8-sig')
    match = re.search(r'^version:\s*[\"\']?([^\"\'\s]+)',config,re.MULTILINE)
    if not match:
        raise ValueError('No app version in wusel/config.yaml')
    version = match.group(1)
    output = (output or PROJECT / 'dist' / f'wusel-{version}.zip').resolve()
    selected = sorted(set(files()))
    output.parent.mkdir(parents=True,exist_ok=True)
    with ZipFile(output,'w',ZIP_DEFLATED) as archive:
        for path in selected:
            archive.write(path,Path('wusel')/path.relative_to(PROJECT))
    with ZipFile(output) as archive:
        if archive.testzip() is not None:
            raise ValueError('ZIP integrity check failed')
        required = ('wusel/wusel/config.yaml','wusel/README.md','wusel/README.de.md','wusel/tools/package.py')
        if any(name not in archive.namelist() for name in required):
            raise ValueError('Required distribution file missing')
    print(f'Created {output.name}: {len(selected)} files ({output.stat().st_size} bytes)')
    return output

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output',type=Path,help='Optional destination ZIP path')
    build(parser.parse_args().output)
