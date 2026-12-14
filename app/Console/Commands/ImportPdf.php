<?php

namespace App\Console\Commands;

use App\Models\Material;
use App\Models\Sentence;
use App\Models\User;
use App\Services\BookLessonParser;
use App\Services\PdfImportService;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\File;
use Symfony\Component\Process\Process;

class ImportPdf extends Command
{
    protected $signature = 'pdf:import {id}';
    protected $description = 'Đọc toàn bộ PDF bằng OCR local và tạo lộ trình học';

    public function handle(PdfImportService $imports, BookLessonParser $parser): int
    {
        $id = $this->argument('id');
        $directory = $imports->directory($id);
        $lock = fopen($directory . '/worker.lock', 'c');
        if (!$lock || !flock($lock, LOCK_EX | LOCK_NB)) {
            return self::FAILURE;
        }
        try {
            if (($imports->state($id)['status'] ?? '') === 'completed') {
                return self::SUCCESS;
            }
            $metadata = json_decode(File::get($directory . '/metadata.json'), true, 512, JSON_THROW_ON_ERROR);
            $language = $metadata['language'] ?? 'en-US';
            $log = fopen($directory . '/worker.log', 'ab');
            $process = new Process([
                config('documents.local.node'), base_path('tools/pdf-import/worker.mjs'),
                $directory, storage_path('app/ocr-models'), $language,
            ], base_path());
            $process->setTimeout(null);
            $process->mustRun(function ($type, $output) use ($log) { fwrite($log, $output); });
            fclose($log);
            $pages = json_decode(File::get($directory . '/result.json'), true, 512, JSON_THROW_ON_ERROR);
            $items = $language === 'en-US'
                ? $parser->parse($pages)
                : $parser->plain(implode("\n", array_column($pages, 'text')));
            if (!$items) {
                throw new \RuntimeException('No lesson sentences');
            }
            $material = DB::transaction(function () use ($metadata, $pages, $items, $language) {
                $user = User::firstOrCreate(['email' => 'admin@bbdolphin.com'], [
                    'name' => 'Demo User', 'password' => bcrypt(bin2hex(random_bytes(16))),
                ]);
                $material = Material::create([
                    'UserID' => $user->id, 'Title' => $metadata['title'], 'FileType' => 'pdf', 'Language' => $language,
                    'OriginalText' => implode("\n\n", array_column($pages, 'text')), 'Status' => 'processed',
                ]);
                $rows = [];
                foreach ($items as $index => $item) {
                    $rows[] = [
                        'MaterialID' => $material->MaterialID, 'DayNumber' => Sentence::dayForPosition($index),
                        'TextEn' => $item['text_en'], 'TextVi' => $item['text_vi'],
                        'WordCount' => $item['word_count'], 'OrderIndex' => $index + 1, 'CreatedAt' => now(),
                    ];
                }
                foreach (array_chunk($rows, 250) as $batch) {
                    Sentence::insert($batch);
                }
                return $material;
            });
            $imports->writeState($id, [
                'status' => 'completed', 'completed' => count($pages), 'total' => count($pages),
                'material_id' => $material->MaterialID, 'sentences' => count($items),
            ]);
            return self::SUCCESS;
        } catch (\Throwable $e) {
            report($e);
            $imports->writeState($id, [
                'status' => 'failed', 'message' => 'Chưa tạo được bài học từ PDF. Vui lòng kiểm tra file và thử lại.',
            ]);
            return self::FAILURE;
        } finally {
            flock($lock, LOCK_UN);
            fclose($lock);
        }
    }
}
