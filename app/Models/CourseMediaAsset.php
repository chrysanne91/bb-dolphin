<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

final class CourseMediaAsset extends Model
{
    protected $fillable = [
        'course_content_item_id', 'asset_key', 'media_type', 'url',
        'mime_type', 'duration_ms', 'sha256', 'language',
    ];

    public function contentItem(): BelongsTo
    {
        return $this->belongsTo(CourseContentItem::class);
    }
}
