<?php
return json_decode(
    file_get_contents(__DIR__ . '/../resources/roadmap.json'),
    true,
    512,
    JSON_THROW_ON_ERROR
);
