<?php

use Illuminate\Support\Facades\Route;
use App\Http\Controllers\PracticeController;

Route::get('/', [PracticeController::class, 'index'])->name('practice.index');
Route::get('/roadmap/pilot/welcome-card', \App\Http\Controllers\PilotLessonController::class)->name('roadmap.pilot');
Route::get('/roadmap/{topic?}', \App\Http\Controllers\RoadmapController::class)->name('roadmap');
Route::get('/reading/{mode?}/{lesson?}', \App\Http\Controllers\ReadingController::class)
    ->whereIn('mode', ['stories', 'speech'])->name('reading');
Route::post('/speech-grade', [\App\Http\Controllers\SpeechGradeController::class, 'web'])
    ->middleware('throttle:speech-grading')->name('speech.grade');
Route::post('/upload', [PracticeController::class, 'upload'])->name('practice.upload');
Route::delete('/material/{id}', [PracticeController::class, 'destroy'])->name('practice.destroy');
Route::get('/pdf-import/{id}', [\App\Http\Controllers\PdfImportController::class, 'show'])->name('pdf-import.show');
Route::get('/pdf-import/{id}/status', [\App\Http\Controllers\PdfImportController::class, 'status'])->name('pdf-import.status');
