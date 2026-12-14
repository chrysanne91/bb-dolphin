export function studyGrading(notice = () => {}) {
    const mode = document.getElementById('study-grade-mode');
    const status = document.getElementById('study-ai-status');
    const connect = document.getElementById('study-ai-connect');
    const native = window.BBDolphin;
    let config = {}, generation = 0, pending, request, timeout;
    try { config = JSON.parse(document.getElementById('study-ai-config')?.textContent || '{}'); } catch {}
    const ready = () => native ? native.aiConfigured() : config.ready === true;
    const readMode = () => { try { return localStorage.getItem('bb_grade_mode'); } catch { return null; } };
    mode.value = readMode() || (ready() ? 'semantic' : 'local');

    function update() {
        status.textContent = mode.value === 'semantic'
            ? ready() ? 'AI hiểu ý · Gửi văn bản nhận dạng lên OpenAI để chấm.'
                : native ? 'Thêm địa chỉ máy chủ và mã kết nối để dùng AI.' : 'AI chưa được cấu hình trên máy chủ. Chấm cơ bản vẫn dùng được.'
            : 'Chấm cơ bản · so khớp từ trong lời nói.';
    }
    function cancel() {
        generation++;
        clearTimeout(timeout);
        request?.abort();
        request = null;
        native?.cancelGrade();
        pending?.reject(new DOMException('Cancelled', 'AbortError'));
        pending = null;
    }
    mode.addEventListener('change', () => {
        cancel();
        notice('');
        try { localStorage.setItem('bb_grade_mode', mode.value); } catch {}
        update();
    });
    if (native) {
        connect.hidden = false;
        connect.addEventListener('click', () => native.configureAi());
        window.bbStudyAiConfigured = () => {
            cancel();
            notice('');
            mode.value = 'semantic';
            try { localStorage.setItem('bb_grade_mode', 'semantic'); } catch {}
            update();
        };
        window.bbStudyGrade = (id, result) => {
            if (id !== generation || !pending) return;
            clearTimeout(timeout);
            const callback = pending;
            pending = null;
            if (result.error) callback.reject(new Error(result.error));
            else callback.resolve(result);
        };
    }
    update();

    async function grade(current, language, candidates) {
        if (!ready()) throw new Error('AI chưa được cấu hình. Chọn Chấm cơ bản hoặc mở Kết nối AI.');
        cancel();
        const id = generation;
        const payload = { target: current.text, translation: current.meaning || current.translation || '',
            language, kind: current.kind || 'sentence', candidates: candidates.slice(0, 3) };
        let result;
        if (native) {
            result = await new Promise((resolve, reject) => {
                pending = { resolve, reject };
                timeout = setTimeout(() => {
                    if (id === generation) { pending = null; native.cancelGrade(); reject(new Error('AI phản hồi quá lâu. Hãy thử lại.')); }
                }, 45000);
                native.grade(JSON.stringify(payload), id);
            });
        } else {
            request = new AbortController();
            timeout = setTimeout(() => request?.abort(), 40000);
            try {
                const response = await fetch(config.endpoint, {
                    method: 'POST', credentials: 'same-origin', signal: request.signal,
                    headers: { 'Content-Type': 'application/json', Accept: 'application/json',
                        'X-CSRF-TOKEN': document.querySelector('meta[name="csrf-token"]')?.content || '' },
                    body: JSON.stringify(payload),
                });
                result = await response.json();
                if (!response.ok) throw new Error(result.message || 'AI chưa chấm được. Hãy thử lại.');
            } catch (error) {
                if (id !== generation) throw new DOMException('Cancelled', 'AbortError');
                throw new Error(error.name === 'AbortError' ? 'AI phản hồi quá lâu. Hãy thử lại.' : error.message);
            } finally {
                if (id === generation) { clearTimeout(timeout); request = null; }
            }
        }
        if (id !== generation) throw new DOMException('Cancelled', 'AbortError');
        if (typeof result.correct !== 'boolean' || !Number.isInteger(result.score) || result.score < 0 || result.score > 100
            || !candidates.includes(result.transcript) || typeof result.feedback !== 'string') {
            throw new Error('AI trả kết quả chưa hợp lệ. Hãy thử chấm lại.');
        }
        return { ...result, semantic: true };
    }
    async function assess(current, language, candidates, offline) {
        // Mất mạng/timeout/lỗi dịch vụ vẫn chấm lượt hiện tại, không gửi lại tự động.
        if (mode.value === 'semantic' && ready() && window.navigator?.onLine !== false) {
            try { return await grade(current, language, candidates); }
            catch (error) { if (error.name === 'AbortError') throw error; }
        }
        return { ...offline(), semantic: false, offlineFallback: true };
    }
    return { grade, assess, cancel, online: () => mode.value === 'semantic' };
}
