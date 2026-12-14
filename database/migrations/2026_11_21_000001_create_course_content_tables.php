<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('course_content_items', function (Blueprint $table) {
            $table->id();
            $table->string('course_slug', 80);
            $table->string('language', 12);
            $table->string('content_key', 160);
            $table->string('content_type', 32);
            $table->string('level', 32)->nullable();
            $table->string('edition', 80)->nullable();
            $table->string('source_book', 191)->nullable();
            $table->string('source_unit', 120)->nullable();
            $table->string('source_pages', 80)->nullable();
            $table->string('title', 255);
            $table->unsignedInteger('sort_order')->default(0);
            $table->unsignedInteger('content_version')->default(1);
            $table->json('payload');
            $table->char('content_hash', 64);
            $table->string('status', 16)->default('draft');
            $table->timestamp('published_at')->nullable();
            $table->timestamps();

            $table->unique(['course_slug', 'language', 'content_key']);
            $table->index(['course_slug', 'language', 'status', 'sort_order'], 'course_content_manifest_idx');
        });

        Schema::create('course_media_assets', function (Blueprint $table) {
            $table->id();
            $table->foreignId('course_content_item_id')->constrained('course_content_items')->cascadeOnDelete();
            $table->string('asset_key', 160);
            $table->string('media_type', 24);
            $table->text('url');
            $table->string('mime_type', 100)->nullable();
            $table->unsignedInteger('duration_ms')->nullable();
            $table->char('sha256', 64)->nullable();
            $table->string('language', 12)->nullable();
            $table->timestamps();

            $table->unique(['course_content_item_id', 'asset_key']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('course_media_assets');
        Schema::dropIfExists('course_content_items');
    }
};
