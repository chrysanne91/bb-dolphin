<!doctype html>
<html lang="vi">
<head>
    <meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>{{ $lesson['title'] }} · BB Dolphin</title>
    <link rel="stylesheet" href="{{ asset('css/pilot-lesson.css') }}">
</head>
<body>
    <main>@include('practice.pilot-controls')</main>
    <p><a href="{{ route('roadmap') }}">← Về lộ trình Cambridge</a></p>
    <script id="study-data" type="application/json">@json($lesson, JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT)</script>
    <script type="module" src="{{ asset('js/pilot-lesson.js') }}"></script>
</body>
</html>
