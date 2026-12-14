import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';

const [php, artisan, id, directory] = process.argv.slice(2);
if (!/^[a-f0-9]{32}$/.test(id) || !fs.existsSync(php) || !fs.existsSync(artisan)) {
    process.exit(1);
}
const log = fs.openSync(path.join(directory, 'launch.log'), 'a');
// Detached + unref để OCR tiếp tục sau khi request upload đã trả về.
const child = spawn(php, [artisan, 'pdf:import', id], {
    cwd: path.dirname(artisan), detached: true, windowsHide: true,
    stdio: ['ignore', log, log],
});
child.once('error', () => { process.exitCode = 1; });
child.once('spawn', () => { child.unref(); fs.closeSync(log); });
