#!/usr/bin/env python3
"""Create an RC1 world, upgrade it, then restart it; dedicated server only."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys

from run_modernization_backend import prepare


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('pack', 'java', 'old-jar', 'new-jar', 'checks', 'run-dir'):
        parser.add_argument('--' + name, type=Path, required=True)
    args = parser.parse_args()
    pack, java, old, new, checks, target = (
        getattr(args, name).resolve()
        for name in ('pack', 'java', 'old_jar', 'new_jar', 'checks', 'run_dir'))
    if target.exists():
        parser.error('Use a new disposable directory; existing worlds are never overwritten')
    for path in (pack / 'java9args.txt', java, old, new, checks):
        if not path.is_file():
            parser.error('Missing file: ' + str(path))
    target.mkdir(parents=True)
    server = target / 'server'
    prepare(pack, server, old, 'namespace-migration')
    shutil.copy2(checks, server / 'mods/namespace-checks.jar')
    (server / 'config/structureterminal.cfg').write_text('limits {\n I:controllerReach=13\n}\n')
    prefix = ['nice', '-n', '10'] if shutil.which('nice') else []
    if sys.platform == 'darwin' and shutil.which('taskpolicy'):
        prefix = ['taskpolicy', '-b', *prefix]
    summary = dict(client_launched=False, processors=2, runs=[],
                   old_sha256=hashlib.sha256(old.read_bytes()).hexdigest(),
                   new_sha256=hashlib.sha256(new.read_bytes()).hexdigest())
    for phase in range(3):
        if phase == 1:
            shutil.copy2(new, server / 'mods/gtnh-hn-tests.jar')
        cmd = prefix + [str(java), '-XX:ActiveProcessorCount=2', '-Xms1G', '-Xmx6G',
                        '-XX:+UseG1GC', '-Dhn.namespace.phase=' + str(phase),
                        '-Djava.awt.headless=true', '-Duser.language=en', '-Dfml.readTimeout=180',
                        '@java9args.txt', '-jar', 'lwjgl3ify-forgePatches.jar', 'nogui']
        with (target / f'phase-{phase}.log').open('w') as log:
            result = subprocess.run(cmd, cwd=server, stdout=log, stderr=subprocess.STDOUT, timeout=1200)
        report = server / f'namespace-phase-{phase}.json'
        row = json.loads(report.read_text()) if report.exists() else dict(passed=False, phase=phase)
        row['exit_code'] = result.returncode
        row['passed'] = row['passed'] and result.returncode == 0
        summary['runs'].append(row)
        summary['passed'] = all(r['passed'] for r in summary['runs']) and len(summary['runs']) == 3
        (target / 'summary.json').write_text(json.dumps(summary, indent=2) + '\n')
        print(json.dumps(row), flush=True)
        if not row['passed']:
            raise SystemExit(f'Phase {phase} failed; inspect {target}')


if __name__ == '__main__':
    main()
