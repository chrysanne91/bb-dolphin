<?php

// Export DB local bằng mysqldump; credential chỉ truyền qua môi trường tiến trình con.
if (PHP_SAPI !== 'cli') {
    http_response_code(403);
    exit;
}

$root = dirname(__DIR__);
require $root.'/vendor/autoload.php';
$app = require $root.'/bootstrap/app.php';
$app->make(Illuminate\Contracts\Console\Kernel::class)->bootstrap();

try {
    $connection = Illuminate\Support\Facades\DB::connection();
    $config = $connection->getConfig();
    if (($config['driver'] ?? '') !== 'mysql'
        || !in_array($config['host'] ?? '', ['127.0.0.1', 'localhost'], true)) {
        throw new RuntimeException('Script nay chi backup MySQL local.');
    }
    $database = $config['database'] ?? '';
    if (!preg_match('/^[a-zA-Z0-9_]+$/', $database)) {
        throw new RuntimeException('Ten database khong hop le.');
    }
    $dump = getenv('MYSQLDUMP_PATH') ?: 'C:/xampp/mysql/bin/mysqldump.exe';
    if (!is_file($dump)) {
        throw new RuntimeException('Khong tim thay mysqldump. Dat MYSQLDUMP_PATH den file thuc thi.');
    }
    // Kiểm tra kết nối trước khi tạo file, không chạy migration hoặc sửa dữ liệu.
    $tables = $connection->getSchemaBuilder()->getTableListing();
    $directory = $root.'/bk/database';
    if (!is_dir($directory) && !mkdir($directory, 0700, true)) {
        throw new RuntimeException('Khong tao duoc thu muc backup.');
    }
    $stamp = (new DateTimeImmutable('now', new DateTimeZone('Asia/Bangkok')))->format('Ymd_His');
    $base = $directory.'/'.$database.'_'.$stamp;
    $file = $base.'.sql';
    for ($index = 1; file_exists($file) || file_exists($file.'.partial'); $index++) {
        $file = $base.'_'.sprintf('%02d', $index).'.sql';
    }
    $partial = $file.'.partial';
    $arguments = [$dump, '--host='.$config['host'], '--port='.($config['port'] ?? 3306),
        '--user='.$config['username'], '--single-transaction', '--quick', '--skip-lock-tables',
        '--routines', '--events', '--triggers', '--hex-blob', '--default-character-set=utf8mb4',
        '--result-file='.$partial, '--databases', $database];
    $environment = getenv();
    $environment['MYSQL_PWD'] = $config['password'] ?? '';
    $process = proc_open($arguments, [0 => ['pipe', 'r'], 1 => ['pipe', 'w'], 2 => ['pipe', 'w']],
        $pipes, $root, $environment);
    unset($environment['MYSQL_PWD']);
    if (!is_resource($process)) {
        throw new RuntimeException('Khong khoi dong duoc mysqldump.');
    }
    fclose($pipes[0]);
    stream_get_contents($pipes[1]); fclose($pipes[1]);
    stream_get_contents($pipes[2]); fclose($pipes[2]);
    if (proc_close($process) !== 0) {
        throw new RuntimeException('Export that bai. Ban chua hoan tat co duoi .partial; backup cu van duoc giu.');
    }
    $size = filesize($partial);
    $input = fopen($partial, 'rb');
    fseek($input, max(0, $size - 4096));
    $tail = stream_get_contents($input); fclose($input);
    if ($size < 100 || strpos($tail, 'Dump completed') === false) {
        throw new RuntimeException('File export chua hoan tat; chua cong nhan la backup.');
    }
    if (!rename($partial, $file)) {
        throw new RuntimeException('Khong doi ten duoc file backup hoan tat.');
    }
    echo json_encode(['file' => $file, 'bytes' => $size, 'tables' => count($tables),
        'sha256' => hash_file('sha256', $file), 'complete' => true], JSON_UNESCAPED_SLASHES).PHP_EOL;
} catch (Throwable $error) {
    // Không in exception kết nối DB vì có thể chứa thông tin đăng nhập.
    fwrite(STDERR, "Khong tao duoc backup hoan tat. Kiem tra MySQL local, quyen ghi va MYSQLDUMP_PATH. Backup cu khong bi ghi de.\n");
    exit(1);
}
