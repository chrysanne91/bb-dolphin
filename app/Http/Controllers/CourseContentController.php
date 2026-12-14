<?php

namespace App\Http\Controllers;

use App\Repositories\CourseContentRepository;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

final class CourseContentController extends Controller
{
    public function manifest(Request $request, string $course, string $language, CourseContentRepository $content)
    {
        $items = $content->publishedManifest($course, $language);
        $payload = [
            'course' => $course,
            'language' => $language,
            'items' => $items->map(fn ($item) => [
                'key' => $item->content_key,
                'type' => $item->content_type,
                'level' => $item->level,
                'edition' => $item->edition,
                'source' => array_filter([
                    'book' => $item->source_book,
                    'unit' => $item->source_unit,
                    'pages' => $item->source_pages,
                ], fn ($value) => $value !== null),
                'title' => $item->title,
                'order' => $item->sort_order,
                'version' => $item->content_version,
                'hash' => $item->content_hash,
                'updated_at' => $item->updated_at?->toISOString(),
            ])->values(),
        ];
        $etag = hash('sha256', json_encode($payload, JSON_THROW_ON_ERROR));

        return $this->cachedJson($request, $payload, $etag);
    }

    public function show(
        Request $request,
        string $course,
        string $language,
        string $key,
        CourseContentRepository $content
    ) {
        $item = $content->publishedItem($course, $language, $key);
        abort_if($item === null, 404);

        $assets = $item->assets->map(fn ($asset) => [
            'key' => $asset->asset_key,
            'type' => $asset->media_type,
            'url' => $asset->url,
            'mime_type' => $asset->mime_type,
            'duration_ms' => $asset->duration_ms,
            'sha256' => $asset->sha256,
            'language' => $asset->language,
        ])->values();
        $payload = [
            'course' => $item->course_slug,
            'language' => $item->language,
            'key' => $item->content_key,
            'type' => $item->content_type,
            'level' => $item->level,
            'edition' => $item->edition,
            'source' => array_filter([
                'book' => $item->source_book,
                'unit' => $item->source_unit,
                'pages' => $item->source_pages,
            ], fn ($value) => $value !== null),
            'title' => $item->title,
            'version' => $item->content_version,
            'content' => $item->payload,
            'assets' => $assets,
        ];
        $assetVersion = $item->assets->map(fn ($asset) => [
            $asset->asset_key,
            $asset->media_type,
            $asset->url,
            $asset->mime_type,
            $asset->duration_ms,
            $asset->sha256,
            $asset->language,
            $asset->updated_at?->getTimestamp(),
        ])->all();
        $etag = hash('sha256', $item->content_hash.'|'.json_encode($assetVersion, JSON_THROW_ON_ERROR));

        return $this->cachedJson($request, $payload, $etag);
    }

    private function cachedJson(Request $request, array $payload, string $etag): Response
    {
        $response = response()->json($payload)->setEtag($etag)->setPublic()->setMaxAge(300);
        $response->headers->addCacheControlDirective('stale-while-revalidate', 86400);
        $response->isNotModified($request);
        return $response;
    }
}
