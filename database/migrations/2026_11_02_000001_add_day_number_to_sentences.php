<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        // Giữ câu cũ ở ngày 1, không phân bổ lại dữ liệu đang có.
        Schema::table('sentences', function (Blueprint $table) {
            $table->unsignedInteger('DayNumber')->default(1)->after('MaterialID');
            $table->index(['MaterialID', 'DayNumber', 'OrderIndex'], 'sentences_material_day_order_index');
        });
    }

    public function down(): void
    {
        Schema::table('sentences', function (Blueprint $table) {
            $table->dropIndex('sentences_material_day_order_index');
            $table->dropColumn('DayNumber');
        });
    }
};
