import { dailyTasks, itemScore, matchWords, scheduledReview, shortMeaning, words } from './study-model.mjs';
import { studyAudio } from './study-audio.js';
import { studyWords } from './study-words.js';
import { studyGrading } from './study-grading.js';

const lesson = JSON.parse(document.getElementById('study-data').textContent);
const personalSpeaking = lesson.personalSpeaking === true;
const el = id => document.getElementById('study-' + id);
const modeLabels = { week: 'Ôn cuối tuần', month: 'Test cuối tháng', quarter: 'Kiểm tra 3 tháng' };
const prompts = {
    'en-US': 'Talk for one minute about a topic you studied. Explain why it matters and give an example.',
    'ja-JP': '学んだテーマについて、理由と例を挙げながら一分間話してください。',
    'ko-KR': '공부한 주제에 대해 이유와 예를 들어 일 분 동안 이야기하세요.',
    'zh-CN': '请用一分钟谈谈你学过的一个主题，说明原因并举例。',
    'fr-FR': 'Parlez pendant une minute d’un sujet étudié. Expliquez pourquoi il est important et donnez un exemple.',
    'de-DE': 'Sprechen Sie eine Minute über ein gelerntes Thema. Begründen Sie Ihre Meinung und geben Sie ein Beispiel.',
    'es-ES': 'Habla durante un minuto sobre un tema estudiado. Explica por qué es importante y da un ejemplo.',
};
let mode = 'daily', tasks = [], state, sessionKey, advanceTimer;
let choiceSequence = 0;
const audio = studyAudio(lesson.language, el('voice'), el('speed'), notice);
const wordHelp = studyWords(lesson.language, audio);
const grading = studyGrading(notice);
let gradingBusy = false;

function load(key, fallback) {
    try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; }
}
function store(key, value) {
    try { localStorage.setItem(key, JSON.stringify(value)); return true; }
    catch { notice('Trình duyệt không cho lưu tiến độ. Hãy giữ trang mở để tiếp tục lượt này.'); return false; }
}
function notice(message) { el('status').textContent = message; }
function persist() { return store(sessionKey, state); }
function task() { return state ? tasks[state.index] : undefined; }
function micState(listening) {
    const button = el('mic');
    const label = listening ? 'Dừng ghi âm' : 'Bắt đầu nói';
    button.dataset.listening = String(listening);
    button.setAttribute('aria-label', label);
    button.setAttribute('title', label);
}

async function choose(round, restart = false) {
    const sequence = ++choiceSequence;
    grading.cancel();
    gradingBusy = el('mic').disabled = false;
    audio.stop();
    clearTimeout(advanceTimer);
    mode = round;
    const { first, last } = lesson.slot;
    const id = mode === 'daily' ? first : mode + '_' + lesson.day;
    sessionKey = 'bb_study_session_v1_' + lesson.material + '_' + id;
    const available = mode === 'daily' ? dailyTasks(lesson.sentences, lesson.language)
        : scheduledReview(lesson.sentences, lesson.language, modeLabels[mode]);
    const saved = restart ? null : load(sessionKey, null);
    let candidates = saved?.tasks?.length ? saved.tasks : available;
    if (lesson.language.startsWith('en')) {
        notice('Đang chuẩn bị thẻ từ vựng…');
        el('card').hidden = true;
        try {
            candidates = await Promise.all(candidates.map(async item => item.kind === 'word'
                ? { ...item, cue: '', meaning: shortMeaning(await wordHelp.lookup(item.text)) } : item));
        } catch {
            if (sequence === choiceSequence) notice('Chưa tải được nghĩa từ. Chọn lại ngày học để thử lại.');
            return;
        }
    }
    if (sequence !== choiceSequence) return;
    // Lọc từ chưa có nghĩa, đồng thời giữ vị trí và điểm của các mục đã học.
    const keep = item => item.kind !== 'word' || (words(item.text, lesson.language).length === 1
        && (!lesson.language.startsWith('en') || item.meaning));
    tasks = candidates.filter(keep);
    if (saved) {
        const positions = new Map();
        candidates.forEach((item, index) => { if (keep(item)) positions.set(index, positions.size); });
        const pending = saved.retryIndices ?? candidates.flatMap((item, index) =>
            index < saved.index && saved.marks[index] === 0 && item.retryOf === undefined ? [index] : []);
        saved.retryIndices = pending.filter(index => positions.has(index)).map(index => positions.get(index));
        tasks = tasks.map(item => item.retryOf === undefined ? item : { ...item, retryOf: positions.get(item.retryOf) });
        if (candidates[saved.index] && !keep(candidates[saved.index])) {
            saved.attempts = 0;
            saved.passed = saved.hinted = saved.failed = false;
            delete saved.transcript;
        }
        saved.index = candidates.slice(0, saved.index).filter(keep).length;
        saved.marks = candidates.flatMap((item, index) => keep(item) ? [saved.marks[index] ?? null] : []);
        saved.tasks = tasks;
    }
    const summary = document.getElementById('study-day-summary');
    if (summary) summary.textContent = 'Ngày ' + lesson.day + ' · ' + (mode === 'daily'
        ? 'Bài ' + first + ' · ' + lesson.sentences.length + ' câu'
        : modeLabels[mode] + ' · Bài ' + first + '–' + last);
    notice('');
    if (!tasks.length) {
        state = null;
        el('card').hidden = el('result').hidden = true;
        notice('Ngày này chưa có câu phù hợp để luyện.');
        window.BBDolphin?.showLessonResult?.(true);
        return;
    }
    state = saved || { index: 0, attempts: 0, hinted: false, passed: false, marks: [], tasks };
    persist();
    render(true);
}
function render(autoplay = false) {
    if (state && state.index >= tasks.length && !state.retryStarted && state.retryIndices?.length) {
        // Chỉ nối một lượt ôn sai. Lượt này không tự sinh thêm lượt khác.
        state.retryStarted = true;
        const retry = state.retryIndices.map(index => ({ ...tasks[index], retryOf: index, phase: 'Làm lại mục sai' }));
        tasks = tasks.concat(retry);
        state.tasks = tasks;
        persist();
        notice('Ôn lại ' + retry.length + ' mục chưa đúng, một lượt cuối.');
    }
    if (!state || state.index >= tasks.length) {
        finish();
        return;
    }
    const current = task();
    window.BBDolphin?.showLessonResult?.(false);
    const flash = current.kind === 'word' && !!current.meaning;
    el('flashcard').dataset.vocabulary = String(flash);
    el('actions').dataset.vocabulary = String(flash);
    const revealed = state.passed || state.hinted || state.failed;
    wordHelp.close();
    el('card').hidden = false;
    el('result').hidden = true;
    const phaseTasks = tasks.filter(item => item.phase === current.phase);
    const phaseIndex = tasks.slice(0, state.index + 1).filter(item => item.phase === current.phase).length;
    el('step').textContent = current.phase + ' · ' + phaseIndex + '/' + phaseTasks.length;
    el('progress').max = tasks.length;
    el('progress').value = state.index + Number(state.passed);
    const points = tasks.flatMap((item, index) => item.retryOf === undefined && Number.isFinite(state.marks[index])
        ? [state.marks[index]] : []);
    el('live-score').textContent = state.attempts
        ? '🎯 ' + (state.marks[state.index] ?? state.semanticScore ?? matchWords(current.text, state.transcript || '', lesson.language).score)
            + '/100 · ' + (current.kind === 'word' ? 'Từ này' : 'Câu này')
        : '⭐ ' + points.reduce((sum, score) => sum + score, 0) + ' điểm · ' + points.length + ' mục đã chấm';
    el('prompt').textContent = flash ? 'Nói một từ tiếng Anh ứng với nghĩa trên thẻ'
        : current.hidden && current.cue
        ? 'Nghe câu có khoảng trống và nói từ còn thiếu.'
        : current.hidden ? 'Nghe rồi nhắc lại. Sau 2 lần sai sẽ hiện đáp án.'
        : current.kind === 'word' ? 'Nghe và nói từ này.' : 'Nghe và nói câu này.';
    const listeningCard = current.hidden && !revealed;
    el('flashcard').hidden = !flash && !listeningCard;
    el('flashcard-inner').dataset.flipped = String(flash && revealed);
    el('flashcard-front').textContent = flash ? current.meaning.split(';')[0].trim() : listeningCard ? '🔊' : '';
    el('flashcard-front').setAttribute('aria-label', listeningCard ? 'Nghe mẫu rồi nói để mở thẻ' : 'Nghĩa tiếng Việt');
    el('flashcard-back').textContent = flash && revealed ? current.text : '';
    el('flashcard-front').setAttribute('aria-hidden', String(revealed));
    el('flashcard-back').setAttribute('aria-hidden', String(!revealed));
    el('answer').hidden = flash || (current.hidden && !revealed);
    el('bubble').hidden = el('answer').hidden;
    el('mascot').hidden = flash || current.hidden;
    el('answer').dataset.review = String(current.hidden);
    const recognized = state.transcript && !(state.semantic && state.passed)
        ? matchWords(current.text, state.transcript, lesson.language).expected : [];
    showWords(current.text, recognized);
    el('translation').hidden = !current.translation || (current.hidden && !revealed);
    el('translation').textContent = el('translation').hidden ? '' : current.translation;
    el('heard-details').hidden = !state.transcript;
    el('heard').textContent = state.transcript || '';
    el('next').hidden = false;
    const nextLabel = state.index === tasks.length - 1 ? 'Xem điểm' : 'Chuyển sang câu tiếp theo';
    el('next').setAttribute('aria-label', nextLabel);
    el('next').setAttribute('title', nextLabel);
    el('mic').hidden = state.passed || state.failed;
    micState(false);
    el('replay').hidden = (flash && !revealed) || !el('bubble').hidden;
    if ((flash && state.passed) || state.failed) {
        const started = Date.now();
        // Chờ đọc xong đáp án để câu dài không bị ngắt khi tự chuyển.
        advanceTimer = setTimeout(advance, Math.max(2200, words(current.text, lesson.language).length * 600 + 1000));
        audio.play(current.text, () => {
            if (task() !== current) return;
            clearTimeout(advanceTimer);
            advanceTimer = setTimeout(advance, Math.max(600, 2200 - (Date.now() - started)));
        });
    } else if (autoplay && !flash) audio.play(current.hidden && !state.hinted && current.cue ? current.cue : current.text);
}
function showWords(text, recognized) {
    wordHelp.render(el('answer'), text, recognized);
}
function receive(candidates) {
    const current = task();
    if (!current || state.passed || state.failed || gradingBusy) return;
    candidates = candidates.filter(text => typeof text === 'string' && text.trim()).map(text => text.trim()).slice(0, 3);
    if (!candidates.length) { notice('Chưa nghe rõ. Hãy thử nói lại.'); return; }
    const offline = () => candidates.map(transcript => ({ transcript,
        ...matchWords(current.text, transcript, lesson.language, { personalSpeaking }) }))
        .sort((a, b) => Number(b.correct) - Number(a.correct) || b.score - a.score)[0];
    if (grading.online() || personalSpeaking) {
        const sequence = choiceSequence;
        gradingBusy = el('mic').disabled = true;
        notice(grading.online() ? 'AI đang nghe hiểu ý nghĩa câu nói…' : 'Đang so khớp lời nói offline…');
        const assessment = personalSpeaking ? grading.assess(current, lesson.language, candidates, offline)
            : grading.grade(current, lesson.language, candidates);
        assessment.then(best => {
            if (task() === current && choiceSequence === sequence) acceptResult(best);
        }).catch(error => {
            if (error.name !== 'AbortError' && task() === current && choiceSequence === sequence) {
                notice(error.message + ' Lượt thử được giữ nguyên.');
            }
        }).finally(() => {
            if (task() === current && choiceSequence === sequence) gradingBusy = el('mic').disabled = false;
        });
        return;
    }
    acceptResult(offline());
}
function acceptResult(best) {
    const current = task();
    state.attempts++;
    state.transcript = best.transcript;
    state.semantic = !!best.semantic;
    state.semanticScore = best.semantic ? best.score : null;
    state.passed = best.correct;
    if (best.correct) {
        state.marks[state.index] = best.semantic || personalSpeaking ? Math.min(best.score, state.hinted ? 50 : 100) : itemScore(state.attempts, state.hinted);
        if (current.retryOf !== undefined) state.marks[current.retryOf] = state.marks[state.index];
        notice((best.semantic ? 'AI hiểu đúng ý. ' + best.feedback : best.offlineFallback
            ? 'Đạt offline · khớp ' + best.score + '/100 (ngưỡng 70).' : 'Đã khớp lời đọc.') + ' +' + state.marks[state.index] + ' điểm');
    } else if (state.attempts >= 2) {
        state.failed = true;
        state.marks[state.index] = 0;
        queueRetry();
        notice(state.retryStarted ? 'Đáp án ở trên. Đang chuyển sang mục tiếp theo.' : 'Đáp án ở trên. Mục này sẽ được ôn lại cuối bài.');
    } else {
        notice((best.semantic ? 'AI chưa hiểu đúng ý' : (best.offlineFallback ? 'Offline · cần 70/100 và đúng số, phủ định · ' : '') + 'Khớp ' + best.score + '%') + ' · Lần thử ' + state.attempts
            + (current.kind === 'word' && current.meaning ? ' · Thử nói lại từ ứng với nghĩa trên thẻ'
                : current.hidden && !state.hinted ? ' · Câu vẫn đang ẩn' : ' · Thử lại các từ gạch chân'));
    }
    render();
    persist();
}
function queueRetry() {
    if (state.retryStarted) return;
    state.retryIndices ??= [];
    if (!state.retryIndices.includes(state.index)) state.retryIndices.push(state.index);
}
function advance() {
    grading.cancel();
    gradingBusy = el('mic').disabled = false;
    clearTimeout(advanceTimer);
    audio.stop();
    if (!state.passed) {
        state.marks[state.index] = 0;
        queueRetry();
    }
    state.index++;
    state.attempts = 0;
    state.hinted = state.passed = state.failed = false;
    delete state.transcript;
    delete state.semantic;
    delete state.semanticScore;
    persist();
    notice('');
    render(true);
}
function finish() {
    el('card').hidden = true;
    el('result').hidden = false;
    window.BBDolphin?.showLessonResult?.(true);
    el('self-record').textContent = '🎙 Ghi bài nói tự do';
    el('self-replay').hidden = true;
    el('cambridge').hidden = mode !== 'quarter' || lesson.language !== 'en-US';
    const scored = tasks.flatMap((item, index) => item.hidden && item.retryOf === undefined ? [state.marks[index] || 0] : []);
    const points = Math.round(scored.reduce((sum, value) => sum + value, 0) / Math.max(1, scored.length));
    el('score').textContent = '🏆 ' + points + '/100';
    el('history').textContent = mode === 'daily' ? 'Ngày ' + lesson.day + ' · Điểm phần nhớ từ và kiểm tra câu. Mục chuyển qua khi chưa đúng được tính 0 điểm.'
        : 'Ôn bài ' + lesson.slot.first + '–' + lesson.slot.last + ' · ' + tasks.length + ' mục.';
    const id = mode === 'daily' ? lesson.slot.first : mode + '_' + lesson.day;
    if (store('bb_study_completed_' + lesson.material + '_' + id, 1)) {
        if (mode === 'daily') window.BBDolphin?.completeDay(lesson.slot.first);
        for (const link of document.querySelectorAll('[data-study-day]')) {
            if (Number(link.dataset.studyDay) === lesson.day) link.querySelector('[data-completed]').hidden = false;
        }
    }
    for (const input of el('rubric').querySelectorAll('input')) input.checked = (state.selfReview || []).includes(input.value);
}

el('mic').addEventListener('click', () => {
    if (gradingBusy) return;
    if (audio.isListening()) {
        audio.listen(receive, () => {});
        return;
    }
    micState(true);
    audio.listen(receive, () => { micState(false); });
});
function replaySample() {
    audio.stop();
    notice('');
    micState(false);
    audio.play(task().hidden && !state.hinted && task().cue ? task().cue : task().text);
}
el('replay').addEventListener('click', replaySample);
el('bubble-replay').addEventListener('click', replaySample);
el('next').addEventListener('click', advance);
el('restart').addEventListener('click', () => choose(mode, true));
el('open-prompt').addEventListener('click', () => audio.play(prompts[lesson.language]));
el('self-record').addEventListener('click', () => {
    el('self-record').textContent = audio.isListening() ? 'Đang lưu bản ghi…' : '■ Dừng ghi';
    audio.record(saved => {
        el('self-record').textContent = '🎙 Ghi bài nói tự do';
        el('self-replay').hidden = !saved;
    });
});
el('self-replay').addEventListener('click', audio.replayRecording);
if (window.BBDolphin) {
    el('install-voice').hidden = false;
    el('install-voice').addEventListener('click', () => window.BBDolphin.installVoice());
}
el('self-save').addEventListener('click', () => {
    state.selfReview = [...el('rubric').querySelectorAll('input:checked')].map(input => input.value);
    if (persist()) notice('Đã lưu phần tự đánh giá.');
});
let dayRequest;
async function openDay(url, push) {
    dayRequest?.abort();
    const request = new AbortController();
    dayRequest = request;
    try {
        const response = await fetch(url, { headers: { Accept: 'application/json' }, signal: request.signal });
        if (!response.ok) throw new Error('Không mở được ngày học.');
        const next = await response.json();
        if (request.signal.aborted) return;
        if (next.language !== lesson.language || next.material !== lesson.material || !next.sentences.length) {
            window.location.assign(url);
            return;
        }
        if (push && url !== window.location.href) window.history.pushState(null, '', url);
        Object.assign(lesson, next);
        for (const link of document.querySelectorAll('[data-study-day]')) {
            const selected = Number(link.dataset.studyDay) === lesson.day;
            if (selected) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
        }
        // Đổi nội dung tại chỗ để giữ lần bấm mở âm thanh của trình duyệt.
        choose(lesson.slot.mode);
    } catch {
        if (!request.signal.aborted) notice('Chưa mở được ngày học. Hãy bấm ngày đó để thử lại.');
    }
}
if (!window.BBDolphin) {
    for (const link of document.querySelectorAll('[data-study-day]')) {
        link.addEventListener('click', event => {
            if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || event.button !== 0) return;
            event.preventDefault();
            openDay(link.href, true);
        });
    }
    window.addEventListener('popstate', () => openDay(window.location.href, false));
}
window.addEventListener('pagehide', () => {
    grading.cancel();
    clearTimeout(advanceTimer);
    audio.stop();
});
await choose(lesson.slot.mode);
