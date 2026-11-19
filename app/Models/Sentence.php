<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class Sentence extends Model
{
    protected $table = 'sentences';
    protected $primaryKey = 'SentenceID';
    public $timestamps = false;

    protected $fillable = ['MaterialID', 'DayNumber', 'TextEn', 'TextVi', 'WordCount', 'OrderIndex', 'CreatedAt'];

    public const SENTENCES_PER_DAY = 10;

    public static function dayForPosition(int $position): int
    {
        // Vị trí bắt đầu từ 0; mỗi nhóm 10 câu là một ngày học.
        return intdiv($position, self::SENTENCES_PER_DAY) + 1;
    }

    public function material()
    {
        return $this->belongsTo(Material::class, 'MaterialID', 'MaterialID');
    }
}