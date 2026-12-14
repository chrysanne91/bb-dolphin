import { studyAudio } from './study-audio.js';
import { matchWords } from './study-model.mjs';

const element = name => document.getElementById('reading-' + name);
const lines = JSON.parse(element('data').textContent);
const status = element('status');
const language = 'en-US';
const notice = message => { status.textContent = message; };
const audio = studyAudio(language, element('voice'), element('speed'), notice);
const listenButtons = Array.from(document.querySelectorAll('[data-listen]'));
const recordButtons = Array.from(document.querySelectorAll('[data-shadow]'));
let attempt = null;

element('translations').addEventListener('change', event => {
    document.querySelectorAll('.reading-lines .reading-translation').forEach(paragraph => {
        paragraph.hidden = !event.target.checked;
    });
});

document.querySelectorAll('.reading-line').forEach((paragraph, index) => {
    const [english, , glossary] = lines[index];
    if (!glossary) return;
    const expressions = Object.keys(glossary).map(phrase => phrase.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'));
    const matches = english.matchAll(new RegExp('\\b(?:' + expressions.join('|') + ')\\b', 'gi'));
    const gloss = document.createElement('p');
    gloss.className = 'reading-gloss';
    gloss.setAttribute('role', 'status');
    paragraph.after(gloss);
    paragraph.replaceChildren();
    let offset = 0;
    for (const match of matches) {
        paragraph.append(english.slice(offset, match.index));
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'reading-word';
        button.textContent = match[0];
        button.addEventListener('click', () => {
            gloss.textContent = match[0] + ' — ' + glossary[match[0].toLowerCase()];
        });
        paragraph.append(button);
        offset = match.index + match[0].length;
    }
    paragraph.append(english.slice(offset));
});

listenButtons.forEach((button, index) => {
    button.addEventListener('click', () => {
        document.querySelectorAll('.reading-lesson audio').forEach(player => player.pause());
        button.parentElement.append(status);
        notice('');
        audio.play(lines[index][0]);
    });
});

function setRecording(button, active, ready = false) {
    listenButtons.forEach(control => { control.disabled = active; });
    recordButtons.forEach(control => { control.disabled = active && (control !== button || !ready); });
    button.setAttribute('aria-pressed', String(active));
    button.textContent = active ? (ready ? 'Dừng và chấm' : 'Đang xử lý…') : 'Thu âm';
}

function stopTracks(stream) {
    stream.getTracks().forEach(track => track.stop());
}

async function capture(button, target) {
    if (attempt) {
        setRecording(button, true);
        if (audio.isListening()) audio.listen();
        return;
    }

    button.parentElement.append(status);
    if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder !== 'function') {
        notice('Cần trình duyệt hỗ trợ ghi âm trên HTTPS hoặc localhost.');
        return;
    }
    const current = { button, chunks: [], transcript: '' };
    attempt = current;
    audio.stop();
    document.querySelectorAll('.reading-lesson audio').forEach(player => player.pause());
    setRecording(button, true);
    notice('Đang mở micro…');

    const result = button.parentElement.querySelector('[data-result]');
    const player = result.querySelector('audio');
    try {
        current.stream = await navigator.mediaDevices.getUserMedia({ audio: true });
        if (attempt !== current) {
            stopTracks(current.stream);
            return;
        }
        const recorder = new MediaRecorder(current.stream);
        current.recorder = recorder;
        recorder.ondataavailable = event => {
            if (event.data.size) current.chunks.push(event.data);
        };
        recorder.onstop = () => {
            stopTracks(current.stream);
            if (attempt !== current) return;
            attempt = null;
            setRecording(button, false);
            if (player.hasAttribute('src')) URL.revokeObjectURL(player.src);
            player.removeAttribute('src');
            player.hidden = !current.chunks.length;
            if (current.chunks.length) {
                player.src = URL.createObjectURL(new Blob(current.chunks, { type: recorder.mimeType }));
            }
            result.hidden = player.hidden && !current.transcript;
            result.querySelector('[data-score]').textContent = current.transcript
                ? 'Khớp từ ' + matchWords(target, current.transcript, language, { strict: true }).score + '%'
                : 'Chưa có điểm cho câu này.';
            result.querySelector('[data-transcript]').textContent = current.transcript;
            if (current.transcript) notice('');
        };
        recorder.start();
        notice('Đang thu âm. Hãy đọc câu trên.');
        setRecording(button, true, true);
        // Dùng cùng lượt mở micro để có cả bản thu và câu nhận dạng.
        audio.listen(candidates => { current.transcript = candidates[0]; }, () => {
            clearTimeout(current.timer);
            if (recorder.state === 'recording') recorder.stop();
        });
        if (audio.isListening()) {
            current.timer = setTimeout(() => {
                if (attempt !== current || recorder.state !== 'recording') return;
                audio.stop();
                recorder.stop();
                if (!current.transcript) notice('Đã hết thời gian nhận dạng. Bạn có thể nghe lại bản thu.');
            }, 30000);
        }
    } catch {
        if (current.stream) stopTracks(current.stream);
        attempt = null;
        setRecording(button, false);
        notice('Chưa ghi âm được. Kiểm tra quyền micro rồi thử lại.');
    }
}

recordButtons.forEach((button, index) => {
    button.addEventListener('click', () => capture(button, lines[index][0]));
});

window.addEventListener('pagehide', () => {
    const current = attempt;
    attempt = null;
    audio.stop();
    if (!current) return;
    clearTimeout(current.timer);
    if (current.recorder?.state === 'recording') current.recorder.stop();
    if (current.stream) stopTracks(current.stream);
    setRecording(current.button, false);
});
