<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        Schema::table('materials', function (Blueprint $table) {
            // Tài liệu được nhập trước khi có bộ chọn ngôn ngữ đều thuộc luồng tiếng Anh.
            $table->string('Language', 12)->default('en-US');
        });
    }

    public function down(): void
    {
        Schema::table('materials', fn (Blueprint $table) => $table->dropColumn('Language'));
    }
};
