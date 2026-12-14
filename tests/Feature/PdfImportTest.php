<?php

namespace Tests\Feature;

use App\Services\BookLessonParser;
use App\Services\PdfImportService;
use Illuminate\Http\UploadedFile;
use Mockery;
use Tests\TestCase;

class PdfImportTest extends TestCase
{
    public function test_whole_pdf_upload_starts_background_import(): void
    {
        $id = str_repeat('a', 32);
        $imports = Mockery::mock(PdfImportService::class);
        $imports->shouldReceive('start')->once()->withArgs(fn ($file, $title) =>
            $file->getSize() === 10886 * 1024 && $title === 'Whole book')->andReturn($id);
        $this->app->instance(PdfImportService::class, $imports);
        $this->post('/upload', [
            'title' => 'Whole book', 'file' => UploadedFile::fake()->create('book.pdf', 10886, 'application/pdf'),
        ])->assertRedirect('/pdf-import/' . $id)->assertSessionHas('pdf_imports.' . $id, true);
    }

    public function test_import_status_requires_own_session(): void
    {
        $this->getJson('/pdf-import/' . str_repeat('a', 32) . '/status')->assertNotFound();
    }

    public function test_completed_status_provides_lesson_url(): void
    {
        $id = str_repeat('a', 32);
        $imports = Mockery::mock(PdfImportService::class);
        $imports->shouldReceive('state')->with($id)->andReturn([
            'status' => 'completed', 'material_id' => 123, 'total' => 190, 'sentences' => 800,
        ]);
        $this->app->instance(PdfImportService::class, $imports);
        $this->withSession(['pdf_imports' => [$id => true]])
            ->getJson('/pdf-import/' . $id . '/status')->assertOk()
            ->assertJsonPath('status', 'completed')
            ->assertJsonPath('url', route('practice.index', ['material_id' => 123, 'day' => 1]));
    }

    public function test_bilingual_entries_keep_wrapped_english_and_existing_translation(): void
    {
        $items = (new BookLessonParser())->parse([['text' =>
            "10 ~ Ông đã câu cá ở đây bao lâu?\nHow long have you been fishing here? - Maybe 3\nmonths.\n"
            . "11 — Cô đã làm thợ may được bao lâu?\nHow long were you a dressmaker? - 6 years.\n"
            . "NOTES:\nHow long means duration.\n127.0.0.1 downloaded 73452.pdf at Sat Jul 14\n8"
        ]]);
        $this->assertCount(2, $items);
        $this->assertSame('How long have you been fishing here? - Maybe 3 months.', $items[0]['text_en']);
        $this->assertSame('Ông đã câu cá ở đây bao lâu?', $items[0]['text_vi']);
        $this->assertStringNotContainsString('NOTES', json_encode($items));
    }

    public function test_watermark_pages_do_not_become_lessons(): void
    {
        $items = (new BookLessonParser())->parse([
            ['text' => '127.0.0.1 downloaded 73452.pdf at Sat Jul 14 12:03:17 ICT 2012'],
            ['text' => 'ownloaded 73452.pdf at Sat Jul 14 12:03:17 ICT 2012'],
        ]);
        $this->assertSame([], $items);
    }
}
