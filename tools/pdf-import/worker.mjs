import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createWorker, PSM } from 'tesseract.js';
import { getDocument } from 'pdfjs-dist/legacy/build/pdf.mjs';

const directory = path.resolve(process.argv[2]);
const models = path.resolve(process.argv[3]);
const language = process.argv[4] || 'en-US';
const ocrLanguages = {
    'en-US': ['eng', 'vie'],
    'ko-KR': ['kor', 'eng', 'vie'],
}[language];
const moduleDirectory = path.dirname(fileURLToPath(import.meta.url));
const writeJson = (name, value) => {
    const target = path.join(directory, name);
    fs.writeFileSync(`${target}.tmp`, JSON.stringify(value));
    fs.renameSync(`${target}.tmp`, target);
};
let worker;
try {
    const pdf = await getDocument({
        data: new Uint8Array(fs.readFileSync(path.join(directory, 'source.pdf'))),
        standardFontDataUrl: path.join(moduleDirectory, 'node_modules/pdfjs-dist/standard_fonts').replaceAll('\\', '/') + '/',
        cMapUrl: path.join(moduleDirectory, 'node_modules/pdfjs-dist/cmaps').replaceAll('\\', '/') + '/',
        cMapPacked: true,
        useSystemFonts: true,
    }).promise;
    const pages = [];
    writeJson('progress.json', { status: 'processing', completed: 0, total: pdf.numPages });
    for (let number = 1; number <= pdf.numPages; number++) {
        const cache = path.join(directory, `page-${number}.json`);
        if (fs.existsSync(cache)) {
            pages.push(JSON.parse(fs.readFileSync(cache, 'utf8')));
        } else {
            const page = await pdf.getPage(number);
            const content = await page.getTextContent();
            let text = content.items.map(item => item.str + (item.hasEOL ? '\n' : ' ')).join('');
            text = text.replace(/^.*\bdownloaded\s+\S+\.pdf\s+at\b[^\r\n]*$/gmi, '').trim();
            if (!/\p{L}/u.test(text) || (language === 'en-US' && !/[a-z]{2,}/i.test(text))) {
                if (!ocrLanguages) throw new Error('PDF cần lớp chữ cho ngôn ngữ đã chọn.');
                // Khởi tạo một lần, tái sử dụng cho toàn bộ sách; không có upload API.
                worker ??= await createWorker(ocrLanguages, 1, {
                    langPath: models, gzip: false, cacheMethod: 'none',
                });
                await worker.setParameters({ tessedit_pageseg_mode: PSM.AUTO });
                const viewport = page.getViewport({ scale: 2 });
                const canvas = pdf.canvasFactory.create(Math.ceil(viewport.width), Math.ceil(viewport.height));
                await page.render({ canvasContext: canvas.context, viewport }).promise;
                const result = await worker.recognize(canvas.canvas.toBuffer('image/png'));
                text = result.data.text;
                pdf.canvasFactory.destroy(canvas);
            }
            const item = { number, text };
            writeJson(`page-${number}.json`, item);
            pages.push(item);
            page.cleanup();
        }
        writeJson('progress.json', { status: 'processing', completed: number, total: pdf.numPages });
    }
    await worker?.terminate();
    await pdf.destroy();
    writeJson('result.json', pages);
    writeJson('progress.json', { status: 'extracted', completed: pages.length, total: pages.length });
} catch (error) {
    await worker?.terminate();
    // Chi tiết kỹ thuật chỉ ghi ở log local, không đưa đường dẫn máy vào UI.
    console.error(error);
    writeJson('progress.json', { status: 'failed', message: 'Không đọc được PDF. Vui lòng kiểm tra file hoặc thử lại.' });
    process.exitCode = 1;
}
