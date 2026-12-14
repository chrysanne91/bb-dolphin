<?php

namespace App\Console\Commands;

use App\Models\CourseContentItem;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;
use JsonException;
use RuntimeException;

final class ImportCourseContent extends Command
{
    protected $signature = 'course-content:import {file : Path to a curated JSON content package}';
    protected $description = 'Import one curated course content item and its external media references into the database';

    public function handle(): int
    {
        $path = $this->argument('file');
        if (!is_file($path) || !is_readable($path)) {
            $this->error('Content package file is not readable.');
            return self::FAILURE;
        }
        try {
            $contents = file_get_contents($path);
            if ($contents === false) {
                throw new RuntimeException('Content package could not be read.');
            }
            $package = json_decode(
                $contents,
                true,
                512,
                JSON_THROW_ON_ERROR
            );
            $this->validatePackage($package);
        } catch (JsonException|RuntimeException|\ValueError $error) {
            $this->error($error->getMessage());
            return self::FAILURE;
        }

        DB::transaction(function () use ($package) {
            $payload = $package['payload'];
            $encoded = json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_THROW_ON_ERROR);
            $identity = [
                'course_slug' => $package['course'],
                'language' => $package['language'],
                'content_key' => $package['key'],
            ];
            $contentHash = hash('sha256', $encoded);
            $existing = CourseContentItem::query()->where($identity)->first();
            $version = $package['version'] ?? ($existing === null
                ? 1
                : $existing->content_version + (hash_equals($existing->content_hash, $contentHash) ? 0 : 1));
            $item = CourseContentItem::query()->updateOrCreate(
                $identity,
                [
                    'content_type' => $package['type'],
                    'level' => $package['level'] ?? null,
                    'edition' => $package['edition'] ?? null,
                    'source_book' => $package['source_book'] ?? null,
                    'source_unit' => $package['source_unit'] ?? null,
                    'source_pages' => $package['source_pages'] ?? null,
                    'title' => $package['title'],
                    'sort_order' => $package['sort_order'] ?? 0,
                    'content_version' => $version,
                    'payload' => $payload,
                    'content_hash' => $contentHash,
                    'status' => $package['status'] ?? 'draft',
                    'published_at' => ($package['status'] ?? 'draft') === 'published' ? now() : null,
                ]
            );

            foreach ($package['assets'] ?? [] as $asset) {
                $item->assets()->updateOrCreate(
                    ['asset_key' => $asset['key']],
                    [
                        'media_type' => $asset['type'],
                        'url' => $asset['url'],
                        'mime_type' => $asset['mime_type'] ?? null,
                        'duration_ms' => $asset['duration_ms'] ?? null,
                        'sha256' => $asset['sha256'] ?? null,
                        'language' => $asset['language'] ?? null,
                    ]
                );
            }
        });

        $this->info('Course content imported. Media files were not copied into the database.');
        return self::SUCCESS;
    }

    private function validatePackage(mixed $package): void
    {
        if (!is_array($package) || array_is_list($package)) {
            throw new RuntimeException('The content package must be a JSON object.');
        }

        foreach (['course', 'language', 'key', 'type', 'title', 'payload'] as $required) {
            if (!array_key_exists($required, $package)) {
                throw new RuntimeException("Missing required field: {$required}.");
            }
        }
        foreach (['course' => 80, 'key' => 160, 'title' => 255] as $field => $limit) {
            if (!is_string($package[$field]) || trim($package[$field]) === ''
                || mb_strlen($package[$field]) > $limit) {
                throw new RuntimeException("Invalid {$field} field.");
            }
        }
        if (!preg_match('/^[a-z0-9-]+$/', $package['course'])
            || !preg_match('/^[a-z]{2}(?:-[A-Z]{2})?$/', (string) $package['language'])
            || !preg_match('/^[A-Za-z0-9._-]+$/', $package['key'])) {
            throw new RuntimeException('Course, language, or key has an invalid format.');
        }
        if (!in_array($package['type'], ['roadmap', 'lesson', 'listening'], true)
            || !is_array($package['payload']) || array_is_list($package['payload'])) {
            throw new RuntimeException('Type or payload is invalid.');
        }
        if (isset($package['status']) && !in_array($package['status'], ['draft', 'published'], true)) {
            throw new RuntimeException('Status must be draft or published.');
        }
        if (str_starts_with($package['course'], 'prepare')
            && ($package['status'] ?? 'draft') === 'published') {
            foreach (['level', 'edition', 'source_book', 'source_unit'] as $sourceField) {
                if (!is_string($package[$sourceField] ?? null) || trim($package[$sourceField]) === '') {
                    throw new RuntimeException("Published PREPARE content requires {$sourceField} source metadata.");
                }
            }
        }
        if (isset($package['sort_order']) && (!is_int($package['sort_order']) || $package['sort_order'] < 0)) {
            throw new RuntimeException('Sort order must be a non-negative integer.');
        }
        if (isset($package['version']) && (!is_int($package['version']) || $package['version'] < 1)) {
            throw new RuntimeException('Version must be a positive integer.');
        }
        if (isset($package['assets']) && !is_array($package['assets'])) {
            throw new RuntimeException('Assets must be a list.');
        }
        if (isset($package['assets']) && !array_is_list($package['assets'])) {
            throw new RuntimeException('Assets must be a list.');
        }
        foreach ($package['assets'] ?? [] as $asset) {
            $this->validateAsset($asset);
        }
    }

    private function validateAsset(mixed $asset): void
    {
        if (!is_array($asset) || !is_string($asset['key'] ?? null)
            || strlen($asset['key']) > 160
            || !preg_match('/^[A-Za-z0-9._-]+$/', $asset['key'])
            || !in_array($asset['type'] ?? null, ['audio', 'image'], true)
            || !is_string($asset['url'] ?? null) || strlen($asset['url']) > 2048) {
            throw new RuntimeException('Invalid media asset metadata.');
        }
        $url = filter_var($asset['url'], FILTER_VALIDATE_URL);
        $parts = $url === false ? false : parse_url($url);
        if ($parts === false || ($parts['scheme'] ?? '') !== 'https'
            || empty($parts['host']) || isset($parts['user']) || isset($parts['pass'])) {
            throw new RuntimeException('Media URLs must use HTTPS and cannot contain credentials.');
        }
        if (isset($asset['duration_ms']) && (!is_int($asset['duration_ms']) || $asset['duration_ms'] < 0)) {
            throw new RuntimeException('Media duration must be a non-negative integer.');
        }
        if (isset($asset['sha256']) && !preg_match('/^[a-f0-9]{64}$/i', (string) $asset['sha256'])) {
            throw new RuntimeException('Media checksum must be a SHA-256 value.');
        }
    }
}
