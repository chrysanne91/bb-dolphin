<?php

return [
    'enabled' => (bool) env('STUDY_AI_ENABLED', false),
    'api_key' => env('OPENAI_API_KEY', ''),
    'model' => env('OPENAI_GRADE_MODEL', 'gpt-4.1-mini'),
    'mobile_token' => env('STUDY_AI_ACCESS_TOKEN', ''),
    'daily_limit' => (int) env('STUDY_AI_DAILY_LIMIT', 200),
];
