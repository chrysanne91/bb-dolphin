<?php

namespace App\Services;

use Illuminate\Validation\ValidationException;
use Smalot\PdfParser\Parser;

class PdfTextExtractor
{
    public function extractText($file): string
    {
        try {
            $pdf = (new Parser())->parseFile($file->getRealPath());
            $pages = $pdf->getPages();
            $texts = array_map(fn ($page) => $this->cleanPage($page->getText()), $pages);
        } catch (\Exception $e) {
            throw ValidationException::withMessages([
                'file' => 'Không đọc được PDF. File có thể bị lỗi hoặc được bảo vệ; hãy xuất lại PDF hoặc tải TXT lên.',
            ]);
        }

        // Một trang chỉ có watermark/số trang không phải là nội dung bài học.
        $needsOcr = !$pages;
        foreach ($texts as $text) {
            if (!preg_match('/\p{L}/u', $text)) {
                $needsOcr = true;
                break;
            }
        }
        if ($needsOcr) {
            return app(OcrSpaceClient::class)->extractText($file, count($pages));
        }

        return trim(implode("\n", $texts));
    }

    private function cleanPage(string $text): string
    {
        // Loại dấu tải xuống có text layer trong sách scan mẫu.
        $text = preg_replace('/^.*\bdownloaded\s+\S+\.pdf\s+at\b[^\r\n]*$/mi', '', $text);
        $text = preg_replace('/^\h*\d+\h*$/m', '', $text);

        return trim($text);
    }
}
