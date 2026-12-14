<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

final class CourseContentItem extends Model
{
    protected $fillable = [
        'course_slug', 'language', 'content_key', 'content_type', 'level', 'edition',
        'source_book', 'source_unit', 'source_pages', 'title', 'sort_order',
        'content_version', 'payload', 'content_hash', 'status', 'published_at',
    ];

    protected $casts = [
        'payload' => 'array',
        'published_at' => 'datetime',
    ];

    public function assets(): HasMany
    {
        return $this->hasMany(CourseMediaAsset::class);
    }
}
