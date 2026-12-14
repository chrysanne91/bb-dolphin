<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đang đọc tài liệu · BB Dolphin</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <link rel="stylesheet" href="{{ asset('css/study-game.css') }}">
</head>
<body class="bg-[var(--bb-canvas)] min-h-screen text-slate-800 font-sans">
    <main class="max-w-2xl mx-auto py-8 px-4">
        <h1 class="mb-8"><img src="{{ asset('bb-dolphin-logo.png') }}" width="87" height="112" alt="BB Dolphin"></h1>
        <section id="pdf-import" data-status-url="{{ route('pdf-import.status', $id) }}" class="bg-white rounded-2xl border border-slate-200 p-6">
            <h2 class="text-lg font-bold">Đang đưa nguyên tài liệu vào bài học</h2>
            <p class="text-sm text-slate-500 mt-3">Hệ thống đọc từng trang trên máy này. Bạn không cần tách file. Sách dài có thể mất vài phút; có thể tải lại trang này để xem tiến độ.</p>
            <progress id="pdf-progress" value="{{ $state['completed'] ?? 0 }}" max="{{ max(1, $state['total'] ?? 0) }}" class="w-full h-4 mt-6" aria-label="Tiến độ đọc PDF"></progress>
            <p id="pdf-status" role="status" class="text-sm mt-3">Đang chuẩn bị…</p>
            <a id="pdf-result" hidden class="mt-5 bg-[var(--bb-primary)] text-white rounded-xl px-5 py-3 text-sm font-bold">Mở bài học</a>
            <a href="{{ route('practice.index') }}" class="block mt-5 text-[var(--bb-primary)] text-sm">Về trang luyện tập</a>
        </section>
    </main>
    <script src="{{ asset('js/pdf-import.js') }}" defer></script>
</body>
</html>
