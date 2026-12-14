import { words } from './study-model.mjs';

export function studyWords(language, audio) {
    const panel = document.getElementById('study-word-panel');
    const title = document.getElementById('study-word-title');
    const meaning = document.getElementById('study-word-meaning');
    let dictionary, selection = 0, selectedWord = '';
    const key = text => text.normalize('NFKC').toLocaleLowerCase(language).replace(/’/g, "'");

    async function lookup(word) {
        if (!language.startsWith('en')) return null;
        if (window.BBDolphin) {
            const result = window.BBDolphin.meaning(key(word));
            return result.startsWith('Chưa ') ? null : result;
        }
        // Chỉ tải từ điển một lần, tra từ tại máy để tránh gửi nội dung bài học ra ngoài.
        dictionary ??= fetch('/dictionaries/en-vi.json', { signal: AbortSignal.timeout(20000) })
            .then(response => { if (!response.ok) throw new Error('dictionary'); return response.json(); })
            .catch(error => { dictionary = null; throw error; });
        const data = await dictionary;
        return Object.hasOwn(data, key(word)) ? data[key(word)] : null;
    }
    async function open(word) {
        const request = ++selection;
        selectedWord = word;
        title.textContent = word;
        meaning.textContent = 'Đang tra nghĩa…';
        panel.hidden = false;
        audio.stop();
        audio.play(word);
        try {
            const result = await lookup(word);
            if (request === selection) meaning.textContent = result || 'Chưa có nghĩa của từ này trong từ điển offline.';
        } catch {
            if (request === selection) meaning.textContent = 'Chưa tải được từ điển. Bấm từ để thử lại.';
        }
    }
    function close() { selection++; panel.hidden = true; }
    document.getElementById('study-word-close').addEventListener('click', close);
    document.getElementById('study-word-replay').addEventListener('click', () => audio.play(selectedWord));

    function render(target, text, recognized) {
        target.replaceChildren();
        if (target.hidden) return;
        let offset = 0;
        for (const word of words(text, language)) {
            target.append(document.createTextNode(text.slice(offset, word.index)));
            const button = document.createElement('button');
            button.type = 'button';
            button.className = recognized.length
                ? (recognized.find(item => item.index === word.index)?.matched ? 'matched' : 'unmatched') : '';
            button.setAttribute('data-study-word', '');
            button.setAttribute('aria-label', 'Nghe và xem nghĩa ' + word.text);
            button.textContent = word.text;
            button.addEventListener('click', () => open(word.text));
            target.append(button);
            offset = word.index + word.text.length;
        }
        target.append(document.createTextNode(text.slice(offset)));
    }
    return { render, close, lookup };
}
