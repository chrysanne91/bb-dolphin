<?php

namespace App\Services;

use Illuminate\Http\Client\ConnectionException;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Validation\ValidationException;

class AudioTranscriber
{
    public function transcribe(UploadedFile $file, string $ip): string
    {
        $key = config('speech.api_key');
        if (!$key) {
            throw ValidationException::withMessages(['audio' => 'Cần cấu hình OPENAI_API_KEY trên máy chủ để chép lời audio.']);
        }

        $stream = fopen($file->getPathname(), 'rb');
        if (!$stream) {
            throw ValidationException::withMessages(['audio' => 'Không mở được tệp audio.']);
        }

        try {
            // Giới hạn riêng cho chép lời để lượt tải lại không gọi API liên tục.
            $response = RateLimiter::attempt('lesson-audio:' . $ip, 5, function () use ($key, $stream, $file) {
                return Http::withToken($key)->acceptJson()->connectTimeout(10)->timeout(90)
                    ->attach('file', $stream, 'lesson.' . strtolower($file->getClientOriginalExtension()))
                    ->post('https://api.openai.com/v1/audio/transcriptions', [
                        'model' => 'gpt-transcribe',
                    ]);
            }, 60);
        } catch (ConnectionException $exception) {
            throw ValidationException::withMessages(['audio' => 'Không kết nối được dịch vụ chép lời. Vui lòng thử lại.']);
        } finally {
            if (is_resource($stream)) {
                fclose($stream);
            }
        }

        if (!$response || $response->status() === 429) {
            throw ValidationException::withMessages(['audio' => 'Dịch vụ chép lời đang giới hạn lượt gửi. Vui lòng thử lại sau.']);
        }
        if (!$response->successful()) {
            throw ValidationException::withMessages(['audio' => 'Dịch vụ chép lời không xử lý được audio. Hãy kiểm tra tệp và cấu hình OpenAI.']);
        }

        $text = $response->json('text');
        if (!is_string($text) || trim($text) === '') {
            throw ValidationException::withMessages(['audio' => 'Không tìm thấy lời nói trong audio.']);
        }

        return trim($text);
    }
}
