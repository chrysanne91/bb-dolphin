<?php

use Illuminate\Http\Request;
use Illuminate\Support\Facades\Route;

Route::post('/speech-grade', [\App\Http\Controllers\SpeechGradeController::class, 'mobile'])
    ->middleware('throttle:speech-grading');
Route::get('/curriculum/{course}/{language}', [\App\Http\Controllers\CourseContentController::class, 'manifest'])
    ->where(['course' => '[a-z0-9-]+', 'language' => '[a-z]{2}(?:-[A-Z]{2})?']);
Route::get('/curriculum/{course}/{language}/{key}', [\App\Http\Controllers\CourseContentController::class, 'show'])
    ->where([
        'course' => '[a-z0-9-]+',
        'language' => '[a-z]{2}(?:-[A-Z]{2})?',
        'key' => '[A-Za-z0-9._-]+',
    ]);

/*
|--------------------------------------------------------------------------
| API Routes
|--------------------------------------------------------------------------
|
| Here is where you can register API routes for your application. These
| routes are loaded by the RouteServiceProvider and all of them will
| be assigned to the "api" middleware group. Make something great!
|
*/

Route::middleware('auth:sanctum')->get('/user', function (Request $request) {
    return $request->user();
});
