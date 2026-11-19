<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class Material extends Model
{
    protected $table = 'materials';
    protected $primaryKey = 'MaterialID';
    const CREATED_AT = 'CreatedAt';
    const UPDATED_AT = 'UpdatedAt';

    protected $fillable = ['UserID', 'Title', 'FileType', 'OriginalText', 'Status', 'Language'];

    public function sentences()
    {
        return $this->hasMany(Sentence::class, 'MaterialID', 'MaterialID');
    }
}