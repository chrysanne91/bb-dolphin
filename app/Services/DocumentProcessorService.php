<?php

namespace App\Services;

use Illuminate\Support\Facades\Http;

class DocumentProcessorService
{
    /**
     * @param mixed $file
     */
    public function extractText($file): string
    {
        $ext = strtolower($file->getClientOriginalExtension());

        if (in_array($ext, ['jpg', 'jpeg', 'png', 'webp'])) {
            return app(OcrSpaceClient::class)->extractText($file);
        }

        if ($ext === 'pdf') {
            return app(PdfTextExtractor::class)->extractText($file);
        }

        if ($ext === 'txt') {
            return file_get_contents($file->getRealPath());
        }

        return '';
    }

    // Tách câu tiếng Anh và dịch nghĩa sang tiếng Việt
    public function processSentencesWithTranslation(string $rawText): array
    {
        $clean = preg_replace('/\s+/u', ' ', trim($rawText));
        $sentences = preg_split('/(?<=[.?!])\s+/u', $clean, -1, PREG_SPLIT_NO_EMPTY);

        if (empty($sentences) && !empty($clean)) {
            $sentences = [$clean];
        }

        $result = [];
        foreach ($sentences as $sentence) {
            $trimmed = trim($sentence);
            if (mb_strlen($trimmed) < 2) continue;

            // Dịch câu này sang tiếng Việt để người dùng hiểu nghĩa
            $vietnamese = '';
            try {
                $response = Http::withoutVerifying()
                    ->withHeaders(['User-Agent' => 'Mozilla/5.0'])
                    ->timeout(8)
                    ->get('https://translate.googleapis.com/translate_a/single', [
                        'client' => 'gtx',
                        'sl' => 'en',
                        'tl' => 'vi',
                        'dt' => 't',
                        'q' => $trimmed,
                    ]);

                if ($response->successful()) {
                    $data = $response->json();
                    if (isset($data[0]) && is_array($data[0])) {
                        foreach ($data[0] as $s) {
                            $vietnamese .= $s[0] ?? '';
                        }
                    }
                }
            } catch (\Throwable $e) {
                $vietnamese = '';
            }

            $result[] = [
                'text_en' => $trimmed,
                'text_vi' => trim($vietnamese),
                'word_count' => count(preg_split('/\s+/u', $trimmed, -1, PREG_SPLIT_NO_EMPTY)),
            ];
        }

        return $result;
    }
}