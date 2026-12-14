<?php

namespace App\Http\Controllers;

use App\Services\PdfImportService;
use Illuminate\Http\Request;

class PdfImportController extends Controller
{
    public function show(Request $request, string $id, PdfImportService $imports)
    {
        abort_unless($request->session()->get('pdf_imports.' . $id), 404);
        $state = $imports->state($id);
        return view('practice.pdf-import', compact('id', 'state'));
    }

    public function status(Request $request, string $id, PdfImportService $imports)
    {
        abort_unless($request->session()->get('pdf_imports.' . $id), 404);
        $state = $imports->state($id);
        if ($state['status'] === 'completed') {
            $state['url'] = route('practice.index', ['material_id' => $state['material_id'], 'day' => 1]);
        }
        return response()->json($state)->header('Cache-Control', 'no-store');
    }
}
