<?php

namespace Tests\Feature;

use App\Models\CourseContentItem;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;
use Tests\TestCase;

final class CourseContentApiTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();
        config(['database.default' => 'sqlite', 'database.connections.sqlite.database' => ':memory:']);
        DB::purge('sqlite');
        DB::setDefaultConnection('sqlite');
        Schema::create('course_content_items', function (Blueprint $table) {
            $table->id();
            $table->string('course_slug');
            $table->string('language');
            $table->string('content_key');
            $table->string('content_type');
            $table->string('level')->nullable();
            $table->string('edition')->nullable();
            $table->string('source_book')->nullable();
            $table->string('source_unit')->nullable();
            $table->string('source_pages')->nullable();
            $table->string('title');
            $table->unsignedInteger('sort_order')->default(0);
            $table->unsignedInteger('content_version')->default(1);
            $table->json('payload');
            $table->char('content_hash', 64);
            $table->string('status');
            $table->timestamp('published_at')->nullable();
            $table->timestamps();
        });
        Schema::create('course_media_assets', function (Blueprint $table) {
            $table->id();
            $table->foreignId('course_content_item_id');
            $table->string('asset_key');
            $table->string('media_type');
            $table->text('url');
            $table->string('mime_type')->nullable();
            $table->unsignedInteger('duration_ms')->nullable();
            $table->char('sha256', 64)->nullable();
            $table->string('language')->nullable();
            $table->timestamps();
        });
    }

    public function test_manifest_exposes_only_published_items_for_exact_language(): void
    {
        $this->createItem('en-US', 'published');
        $this->createItem('en-US', 'draft', 'draft-only');
        $this->createItem('zh-CN', 'published', 'chinese-only');

        $this->getJson('/api/curriculum/prepare1/en-US')->assertOk()
            ->assertJsonPath('language', 'en-US')
            ->assertJsonCount(1, 'items')
            ->assertJsonPath('items.0.key', 'welcome')
            ->assertJsonPath('items.0.edition', 'Second Edition');
    }

    public function test_detail_returns_content_and_media_references_without_media_bytes(): void
    {
        $item = $this->createItem('en-US', 'published');
        $item->assets()->create([
            'asset_key' => 'intro-audio',
            'media_type' => 'audio',
            'url' => 'https://cdn.example.test/intro.mp3',
            'mime_type' => 'audio/mpeg',
            'duration_ms' => 1200,
            'sha256' => str_repeat('a', 64),
            'language' => 'en-US',
        ]);

        $this->getJson('/api/curriculum/prepare1/en-US/welcome')->assertOk()
            ->assertJsonPath('content.objective', 'Say hello.')
            ->assertJsonPath('source.book', 'Prepare! Level 1')
            ->assertJsonPath('source.unit', 'Unit 1')
            ->assertJsonPath('assets.0.url', 'https://cdn.example.test/intro.mp3')
            ->assertHeader('Cache-Control', 'public, max-age=300, stale-while-revalidate=86400')
            ->assertHeader('ETag');
    }

    public function test_missing_language_does_not_fall_back_to_english(): void
    {
        $this->createItem('en-US', 'published');
        $this->getJson('/api/curriculum/prepare1/zh-CN/welcome')->assertNotFound();
    }

    public function test_matching_etag_returns_not_modified(): void
    {
        $this->createItem('en-US', 'published');
        $etag = $this->getJson('/api/curriculum/prepare1/en-US/welcome')->assertOk()->headers->get('ETag');

        $this->withHeader('If-None-Match', $etag)
            ->get('/api/curriculum/prepare1/en-US/welcome')
            ->assertStatus(304);
    }

    private function createItem(string $language, string $status, string $key = 'welcome'): CourseContentItem
    {
        return CourseContentItem::query()->create([
            'course_slug' => 'prepare1',
            'language' => $language,
            'content_key' => $key,
            'content_type' => 'lesson',
            'level' => 'A1',
            'edition' => 'Second Edition',
            'source_book' => 'Prepare! Level 1',
            'source_unit' => 'Unit 1',
            'source_pages' => '18-22',
            'title' => 'Welcome',
            'sort_order' => 1,
            'content_version' => 1,
            'payload' => ['objective' => 'Say hello.'],
            'content_hash' => hash('sha256', $language.$key),
            'status' => $status,
            'published_at' => $status === 'published' ? now() : null,
        ]);
    }
}
