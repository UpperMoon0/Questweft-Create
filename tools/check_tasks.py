"""Cross-check the task reference with packaged translations and example IDs."""
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
TARGETS = ('forge-1.12.2', 'forge-1.16.5', 'forge-1.20.1', 'neoforge-1.21.1')
PREFIX = 'ftbquests.task.questweft_create.'


def tasks(path):
    if path.suffix == '.json':
        keys = json.loads(path.read_text(encoding='utf-8')).keys()
    else:
        keys = (line.split('=', 1)[0] for line in path.read_text(encoding='utf-8').splitlines())
    return {key[len(PREFIX):] for key in keys if key.startswith(PREFIX)}


def reference():
    rows = {target: set() for target in TARGETS}
    for line in (ROOT / 'docs/tasks.md').read_text(encoding='utf-8').splitlines():
        if not line.startswith('|') or '✓' not in line:
            continue
        keys, *cells = [s.strip() for s in line.strip('|').split('|')]
        if len(cells) != len(TARGETS) or set(cells) - {'✓', '—'}:
            raise ValueError(line)
        names = re.sub(r' \([^)]*\)', '', keys).split(', ')
        for target, present in zip(TARGETS, cells):
            if present == '✓':
                for name in names:
                    if name in rows[target]:
                        raise ValueError(f'{target} duplicate task {name}')
                    rows[target].add(name)
    return rows


def main():
    failures = []
    matrix = reference()
    for target, expected in matrix.items():
        labels = next((ROOT / target).glob('src/main/resources/assets/questweft_create/lang/en_us.*'))
        actual = tasks(labels)
        if not expected or actual != expected:
            failures.append(f'{target} inconsistent IDs {sorted(actual ^ expected)}')
        print(f'{target} {len(actual)} task labels')
    examples = (ROOT / 'examples/processing.snbt').read_text(encoding='utf-8')
    types = re.findall(r'type: "questweft_create:([a-z_]+)"', examples)
    ids = re.findall(r'id: "([A-F0-9]{16})"', examples)
    if not types or len(types) != len(ids) or len(ids) != len(set(ids)) or set(types) - matrix['neoforge-1.21.1']:
        failures.append('Unknown task, invalid ID or duplicate ID in processing examples')
    if failures:
        sys.exit('\n'.join(failures))


if __name__ == '__main__':
    main()
