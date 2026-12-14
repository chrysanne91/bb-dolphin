<?php

namespace App\Repositories;

use App\Models\CourseContentItem;
use Illuminate\Database\Eloquent\Collection;

final class CourseContentRepository
{
    public function publishedManifest(string $course, string $language): Collection
    {
        return CourseContentItem::query()
            ->where('course_slug', $course)
            ->where('language', $language)
            ->where('status', 'published')
            ->orderBy('sort_order')
            ->orderBy('content_key')
            ->get([
                'id', 'course_slug', 'language', 'content_key', 'content_type',
                'level', 'edition', 'source_book', 'source_unit', 'source_pages',
                'title', 'sort_order', 'content_version',
                'content_hash', 'updated_at',
            ]);
    }

    public function publishedItem(string $course, string $language, string $key): ?CourseContentItem
    {
        return CourseContentItem::query()
            ->with(['assets' => fn ($query) => $query->orderBy('asset_key')])
            ->where('course_slug', $course)
            ->where('language', $language)
            ->where('content_key', $key)
            ->where('status', 'published')
            ->first();
    }
}
