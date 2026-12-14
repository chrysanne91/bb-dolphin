<?php

return [
    'local' => [
        'node' => env('LOCAL_OCR_NODE', PHP_OS_FAMILY === 'Windows' ? 'C:/Program Files/nodejs/node.exe' : '/usr/bin/node'),
    ],
    'ocr' => [
        'endpoint' => env('OCR_SPACE_ENDPOINT', 'https://api.ocr.space/parse/image'),
        'api_key' => env('OCR_SPACE_API_KEY'),
        // Giới hạn mặc định của gói Free; chỉ đổi theo gói đã đăng ký.
        'max_bytes' => (int) env('OCR_SPACE_MAX_BYTES', 1000000),
        'max_pdf_pages' => (int) env('OCR_SPACE_MAX_PDF_PAGES', 3),
        'timeout' => 60,
    ],
];
