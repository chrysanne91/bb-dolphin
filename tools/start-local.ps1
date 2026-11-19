param(
    [string]$Php = 'C:/xampp/php/php.exe'
)

$project = Split-Path -Parent $PSScriptRoot
$router = Join-Path $project 'vendor/laravel/framework/src/Illuminate/Foundation/resources/server.php'
Push-Location (Join-Path $project 'public')
try {
    # Chừa dung lượng cho dữ liệu biểu mẫu bên ngoài tệp PDF 64 MiB.
    & $Php -d upload_max_filesize=64M -d post_max_size=72M -S 127.0.0.1:8000 $router
} finally {
    Pop-Location
}
