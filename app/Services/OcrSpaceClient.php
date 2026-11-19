<?php

namespace App\Services;

use Illuminate\Http\Client\ConnectionException;
use Illuminate\Support\Facades\Http;
use Illuminate\Validation\ValidationException;

class OcrSpaceClient
{
    public function extractText($file, ?int $pdfPages = null): string
    {
        $maxBytes = max(1, (int) config('documents.ocr.max_bytes'));
        $maxPages = max(1, (int) config('documents.ocr.max_pdf_pages'));
        if ($file->getSize() > $maxBytes || ($pdfPages !== null && $pdfPages > $maxPages)) {
            $this->fail('Tài liệu cần OCR nhưng vượt giới hạn cấu hình ('
                . number_format($maxBytes / 1000000, 1) . ' MB, ' . $maxPages
                . ' trang/PDF). Hãy tách thành file nhỏ hoặc OCR trước rồi tải TXT lên.');
        }

        $key = config('documents.ocr.api_key');
        if (!$key) {
            $this->fail('Tài liệu cần OCR. Chưa cấu hình OCR_SPACE_API_KEY; hãy thêm key OCR.space vào .env hoặc OCR trước rồi tải TXT lên.');
        }

        $stream = fopen($file->getRealPath(), 'rb');
        if ($stream === false) {
            $this->fail('Không đọc được file tải lên. Vui lòng chọn lại file.');
        }

        try {
            // Không retry upload tự động để tránh tính phí hoặc dùng quota lặp.
            $response = Http::withHeaders(['apikey' => $key])->connectTimeout(10)
                ->timeout(config('documents.ocr.timeout'))
                ->attach('file', $stream, $file->getClientOriginalName())
                ->post(config('documents.ocr.endpoint'), [
                    'OCREngine' => '2',
                    'isOverlayRequired' => 'false',
                    ...($pdfPages !== null ? ['filetype' => 'PDF'] : []),
                ]);
        } catch (ConnectionException $e) {
            $this->fail('Không kết nối được OCR.space hoặc đã hết thời gian chờ. Vui lòng thử lại sau.');
        } finally {
            if (is_resource($stream)) {
                fclose($stream);
            }
        }

        if ($response->status() === 429) {
            $this->fail('OCR.space đã giới hạn lượt xử lý. Vui lòng thử lại sau.');
        }
        if (!$response->successful()) {
            $this->fail('OCR.space không xử lý được yêu cầu. Kiểm tra key, gói dịch vụ và thử lại.');
        }

        $data = $response->json();
        // HTTP 200 vẫn có thể là lỗi hoặc chỉ OCR thành công một phần.
        if (!is_array($data) || ($data['IsErroredOnProcessing'] ?? true)
            || (int) ($data['OCRExitCode'] ?? 0) !== 1) {
            $this->fail('OCR chưa xử lý đầy đủ tài liệu. Không tạo bài học để tránh thiếu nội dung.');
        }
        $results = $data['ParsedResults'] ?? [];
        if (!is_array($results) || !$results || ($pdfPages !== null && count($results) !== $pdfPages)) {
            $this->fail('OCR trả thiếu trang. Hãy tách file nhỏ hơn và thử lại.');
        }
        $pages = [];
        foreach ($results as $result) {
            if ((int) ($result['FileParseExitCode'] ?? 0) !== 1) {
                $this->fail('Có trang OCR bị lỗi. Vui lòng kiểm tra và tải lại tài liệu.');
            }
            $pages[] = $result['ParsedText'] ?? '';
        }
        $text = trim(implode("\n", $pages));
        if ($text === '') {
            $this->fail('OCR không tìm thấy nội dung chữ trong tài liệu.');
        }

        return $text;
    }

    private function fail(string $message): void
    {
        throw ValidationException::withMessages(['file' => $message]);
    }
}
