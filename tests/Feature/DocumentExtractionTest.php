<?php

namespace Tests\Feature;

use App\Services\DocumentProcessorService;
use App\Services\OcrSpaceClient;
use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Http;
use Illuminate\Validation\ValidationException;
use Tests\TestCase;

class DocumentExtractionTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();
        config(['documents.ocr.api_key' => 'test-key']);
        Http::preventStrayRequests();
    }

    public function test_digital_pdf_does_not_need_binary_or_ocr(): void
    {
        Http::fake();
        $text = app(DocumentProcessorService::class)->extractText($this->pdf('Hello world.'));
        $this->assertStringContainsString('Hello world.', $text);
        Http::assertNothingSent();
    }

    public function test_watermark_only_pdf_uses_ocr(): void
    {
        Http::fake(function ($request) {
            $this->assertStringContainsString('name="filetype"', $request->body());
            $this->assertStringContainsString('PDF', $request->body());
            return Http::response($this->ocrResult('A real lesson sentence.'));
        });
        $file = $this->pdf('127.0.0.1 downloaded 73452.pdf at Sat Jul 14 12:03:17 ICT 2012');
        $this->assertSame('A real lesson sentence.', app(DocumentProcessorService::class)->extractText($file));
        Http::assertSent(fn ($request) => $request->hasHeader('apikey', 'test-key'));
    }

    public function test_short_text_is_not_mistaken_for_scan(): void
    {
        Http::fake();
        $this->assertSame('Hi!', app(DocumentProcessorService::class)->extractText($this->pdf('Hi!')));
        Http::assertNothingSent();
    }

    public function test_partial_ocr_is_rejected(): void
    {
        Http::fake(['api.ocr.space/*' => Http::response(array_replace($this->ocrResult('Some text'), ['OCRExitCode' => 2]))]);
        $this->expectException(ValidationException::class);
        app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.pdf', 1), 1);
    }

    public function test_missing_page_is_rejected(): void
    {
        Http::fake(['api.ocr.space/*' => Http::response($this->ocrResult('Only first page'))]);
        $this->expectException(ValidationException::class);
        app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.pdf', 1), 2);
    }

    public function test_size_limit_prevents_upload(): void
    {
        Http::fake();
        try {
            app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.pdf', 1100), 1);
            $this->fail('Expected size validation');
        } catch (ValidationException $e) {
            $this->assertStringContainsString('vượt giới hạn', $e->errors()['file'][0]);
        }
        Http::assertNothingSent();
    }

    public function test_page_limit_prevents_upload(): void
    {
        Http::fake();
        try {
            app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.pdf', 1), 190);
            $this->fail('Expected page validation');
        } catch (ValidationException $e) {
            $this->assertStringContainsString('vượt giới hạn', $e->errors()['file'][0]);
        }
        Http::assertNothingSent();
    }

    public function test_missing_key_prevents_upload(): void
    {
        Http::fake();
        config(['documents.ocr.api_key' => null]);
        $this->expectException(ValidationException::class);
        app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.png', 1));
    }

    public function test_timeout_is_reported_without_leaking_request(): void
    {
        Http::fake(fn () => throw new ConnectionException('Private request details'));
        try {
            app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.png', 1));
            $this->fail('Expected timeout validation');
        } catch (ValidationException $e) {
            $this->assertStringNotContainsString('Private', $e->errors()['file'][0]);
        }
    }

    public function test_rate_limit_is_reported(): void
    {
        Http::fake(['api.ocr.space/*' => Http::response([], 429)]);
        $this->expectExceptionMessage('giới hạn lượt');
        app(OcrSpaceClient::class)->extractText(UploadedFile::fake()->create('scan.png', 1));
    }

    public function test_invalid_pdf_returns_validation_error(): void
    {
        $this->expectException(ValidationException::class);
        app(DocumentProcessorService::class)->extractText(
            UploadedFile::fake()->createWithContent('broken.pdf', '%PDF-1.4 broken')
        );
    }

    private function ocrResult(string $text): array
    {
        return [
            'OCRExitCode' => 1,
            'IsErroredOnProcessing' => false,
            'ParsedResults' => [['FileParseExitCode' => 1, 'ParsedText' => $text]],
        ];
    }

    private function pdf(string $text): UploadedFile
    {
        $stream = 'BT /F1 12 Tf 50 750 Td (' . $text . ') Tj ET';
        $objects = [
            '<< /Type /Catalog /Pages 2 0 R >>',
            '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
            '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>',
            '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
            '<< /Length ' . strlen($stream) . ">>\nstream\n" . $stream . "\nendstream",
        ];
        $pdf = "%PDF-1.4\n";
        $offsets = [0];
        foreach ($objects as $index => $object) {
            $offsets[] = strlen($pdf);
            $pdf .= ($index + 1) . " 0 obj\n" . $object . "\nendobj\n";
        }
        $xref = strlen($pdf);
        $pdf .= "xref\n0 6\n0000000000 65535 f \n";
        foreach (array_slice($offsets, 1) as $offset) {
            $pdf .= sprintf("%010d 00000 n \n", $offset);
        }
        $pdf .= "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" . $xref . "\n%%EOF";

        return UploadedFile::fake()->createWithContent('lesson.pdf', $pdf);
    }
}
