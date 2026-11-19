<?php

namespace App\Services;

use Illuminate\Support\Facades\File;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use Symfony\Component\Process\Process;

class PdfImportService
{
    public function directory(string $id): string
    {
        abort_unless(preg_match('/^[a-f0-9]{32}$/D', $id), 404);
        return storage_path('app/pdf-imports/' . $id);
    }

    public function start($file, string $title, string $language = 'en-US'): string
    {
        if (!is_file(config('documents.local.node'))
            || !is_file(base_path('tools/pdf-import/node_modules/tesseract.js/package.json'))
            || !is_file(storage_path('app/ocr-models/eng.traineddata'))
            || !is_file(storage_path('app/ocr-models/vie.traineddata'))) {
            throw ValidationException::withMessages(['file' => 'Bộ OCR local chưa sẵn sàng. Vui lòng kiểm tra cài đặt xử lý PDF.']);
        }
        if ($language === 'ko-KR' && !is_file(storage_path('app/ocr-models/kor.traineddata'))) {
            throw ValidationException::withMessages(['file' => 'Thiếu mô hình OCR tiếng Hàn (kor.traineddata).']);
        }
        $id = str_replace('-', '', (string) Str::uuid());
        $directory = $this->directory($id);
        File::makeDirectory($directory, 0755, true);
        $file->move($directory, 'source.pdf');
        File::put($directory . '/metadata.json', json_encode(['title' => $title, 'language' => $language], JSON_UNESCAPED_UNICODE));
        $this->writeState($id, ['status' => 'queued', 'completed' => 0, 'total' => 0]);

        try {
            $php = PHP_OS_FAMILY === 'Windows' ? dirname(PHP_BINARY) . '/php.exe' : PHP_BINARY;
            // artisan serve lọc biến môi trường; Windows crypto cần SystemRoot khi chạy Node.
            $environment = PHP_OS_FAMILY === 'Windows' ? [
                'SystemRoot' => getenv('SystemRoot') ?: 'C:\\Windows',
                'SYSTEMROOT' => getenv('SystemRoot') ?: 'C:\\Windows',
                'WINDIR' => getenv('SystemRoot') ?: 'C:\\Windows',
                'TEMP' => $directory, 'TMP' => $directory,
            ] : null;
            (new Process([
                config('documents.local.node'), base_path('tools/pdf-import/launch.mjs'),
                $php, base_path('artisan'), $id, $directory,
            ], base_path(), $environment))->mustRun();
        } catch (\Throwable $e) {
            report($e);
            $this->writeState($id, ['status' => 'failed', 'message' => 'Không khởi động được xử lý PDF. Vui lòng thử lại.']);
            throw ValidationException::withMessages(['file' => 'Không khởi động được xử lý PDF. Vui lòng thử lại.']);
        }

        return $id;
    }

    public function state(string $id): array
    {
        $file = $this->directory($id) . '/progress.json';
        abort_unless(is_file($file), 404);
        $state = json_decode(File::get($file), true) ?: ['status' => 'queued'];
        if (in_array($state['status'], ['queued', 'processing', 'extracted']) && time() - filemtime($file) > 600) {
            return ['status' => 'failed', 'message' => 'Tiến trình đã dừng hoặc không phản hồi. Vui lòng tải lại file để thử lại.'];
        }
        return $state;
    }

    public function writeState(string $id, array $state): void
    {
        File::replace($this->directory($id) . '/progress.json', json_encode($state, JSON_UNESCAPED_UNICODE));
    }
}
