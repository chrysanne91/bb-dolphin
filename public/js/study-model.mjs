// Dùng cùng cách tách từ cho câu đích, kết quả micro và bộ từ vựng.
export function words(text, language) {
    if (typeof Intl.Segmenter === 'function') {
        return Array.from(new Intl.Segmenter(language, { granularity: 'word' }).segment(text))
            .filter(item => item.isWordLike)
            .map(item => ({ text: item.segment, index: item.index }));
    }
    return Array.from(text.matchAll(/[\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}]|[\p{L}\p{M}\p{N}]+(?:['’][\p{L}\p{M}]+)*/gu),
        item => ({ text: item[0], index: item.index }));
}

const smallNumbers = ['zero', 'one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight', 'nine', 'ten',
    'eleven', 'twelve', 'thirteen', 'fourteen', 'fifteen', 'sixteen', 'seventeen', 'eighteen', 'nineteen', 'twenty'];
const englishSpelling = { colour: 'color', favourite: 'favorite', centre: 'center', theatre: 'theater', grey: 'gray', travelling: 'traveling' };
function normalized(text, language) {
    const value = text.normalize('NFKC').toLocaleLowerCase(language).replace(/['’]/g, '');
    const number = language.startsWith('en') ? smallNumbers.indexOf(value) : -1;
    if (number >= 0) return String(number);
    return language.startsWith('en') && Object.hasOwn(englishSpelling, value) ? englishSpelling[value] : value;
}

// Chỉ mở rộng dạng rút gọn rõ nghĩa, giữ nguyên vị trí từ gốc để tô màu.
const contractions = {
    "i'm": 'i am', "you're": 'you are', "we're": 'we are', "they're": 'they are',
    "i've": 'i have', "you've": 'you have', "we've": 'we have', "they've": 'they have',
    "i'll": 'i will', "you'll": 'you will', "he'll": 'he will', "she'll": 'she will',
    "it'll": 'it will', "we'll": 'we will', "they'll": 'they will',
    "don't": 'do not', "doesn't": 'does not', "didn't": 'did not',
    "isn't": 'is not', "aren't": 'are not', "wasn't": 'was not', "weren't": 'were not',
    "haven't": 'have not', "hasn't": 'has not', "hadn't": 'had not',
    "can't": 'can not', cannot: 'can not', "won't": 'will not', "wouldn't": 'would not',
    "shouldn't": 'should not', "couldn't": 'could not', "mustn't": 'must not',
};
function speechTerms(text, language) {
    const key = text.normalize('NFKC').toLocaleLowerCase(language).replace(/’/g, "'");
    const expanded = language.startsWith('en') && Object.hasOwn(contractions, key) ? contractions[key] : null;
    return (expanded ? expanded.split(' ') : [text]).map(item => normalized(item, language));
}

export function matchWords(target, transcript, language, { strict = false, personalSpeaking = false } = {}) {
    const expected = words(target, language);
    const tokens = expected.flatMap((item, owner) => speechTerms(item.text, language).map(term => ({ term, owner })));
    const terms = tokens.map(item => item.term);
    const fillers = language.startsWith('en') ? new Set(['um', 'uh', 'erm', 'hmm']) : new Set();
    const spoken = words(transcript, language).flatMap(item => speechTerms(item.text, language))
        .filter(item => !fillers.has(item) || terms.includes(item));
    // Ghép theo thứ tự và mỗi từ chỉ khớp một lần, kể cả từ lặp.
    const lengths = Array.from({ length: terms.length + 1 }, () => new Uint32Array(spoken.length + 1));
    for (let i = terms.length - 1; i >= 0; i--) {
        for (let j = spoken.length - 1; j >= 0; j--) {
            lengths[i][j] = terms[i] === spoken[j] ? 1 + lengths[i + 1][j + 1]
                : Math.max(lengths[i + 1][j], lengths[i][j + 1]);
        }
    }
    let i = 0, j = 0;
    const matched = new Set();
    while (i < terms.length && j < spoken.length) {
        if (terms[i] === spoken[j]) {
            matched.add(i++);
            j++;
        } else if (lengths[i + 1][j] >= lengths[i][j + 1]) i++;
        else j++;
    }
    expected.forEach((word, owner) => {
        word.matched = tokens.every((token, index) => token.owner !== owner || matched.has(index));
    });
    const matches = lengths[0][0];
    const score = Math.round(100 * matches / Math.max(1, terms.length, spoken.length));
    // Cho phép thiếu từ phụ ở câu dài, vẫn bắt buộc đúng số và từ phủ định.
    const essential = /^(?:not|no|never|dont|doesnt|didnt|cant|cannot|wont|isnt|arent|wasnt|werent|zero|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|thirteen|fourteen|fifteen|sixteen|seventeen|eighteen|nineteen|twenty|hundred|thousand|million|\p{N}+)$/u;
    // So cả thứ tự và số lần xuất hiện để bắt các lỗi như thêm số hoặc phủ định.
    const sameEssential = terms.filter(item => essential.test(item)).join(' ') === spoken.filter(item => essential.test(item)).join(' ');
    const exact = matches > 0 && matches === terms.length && matches === spoken.length;
    const withoutArticles = items => items.filter(item => !['a', 'an', 'the'].includes(item));
    const core = withoutArticles(terms);
    const sameCore = language.startsWith('en') && core.length >= 2 && core.join(' ') === withoutArticles(spoken).join(' ');
    return {
        expected,
        correct: exact || (!strict && (sameCore || (sameEssential && (personalSpeaking
            ? score >= 70 && terms.length >= 2
            : language.startsWith('en') && terms.length >= 5 && score >= 80)))),
        score: !strict && sameCore ? 100 : score,
    };
}

const common = new Set('the a an and or is are am i you he she it we they to for in at of on was were be this that with as my your can do de le la les un une et en des du je tu il nous vous que el los las y es un una der die das und ist ein eine ich du zu im'.split(' '));

export function dailyTasks(sentences, language) {
    const lines = sentences.filter(item => words(item.text, language).length)
        .map(item => ({ ...item, kind: 'sentence' }));
    const used = new Set();
    const vocabulary = [];
    for (const line of lines) {
        const options = words(line.text, language)
            .filter(item => /\p{L}/u.test(item.text) && !(language.startsWith('en') && item.index > 0 && /^[A-Z]/.test(item.text)))
            .sort((a, b) => b.text.length - a.text.length);
        const selected = options.find(item => {
            const term = normalized(item.text, language);
            return !used.has(term) && !common.has(term);
        });
        if (!selected) continue;
        used.add(normalized(selected.text, language));
        vocabulary.push({
            text: selected.text,
            kind: 'word',
            cue: '',
        });
        if (vocabulary.length === 5) break;
    }
    return [
        ...lines.map(item => ({ ...item, phase: 'Luyện câu', hidden: false })),
        ...vocabulary.map(item => ({ ...item, phase: 'Luyện từ vựng', hidden: false })),
        ...vocabulary.map(item => ({ ...item, phase: 'Nhớ từ · phản xạ', hidden: true })),
        ...lines.map(item => ({ ...item, phase: 'Kiểm tra câu', hidden: true })),
    ];
}

export function dateKey(date = new Date()) {
    return [date.getFullYear(), date.getMonth() + 1, date.getDate()]
        .map((value, index) => index ? String(value).padStart(2, '0') : value).join('-');
}

export function reviewPeriod(mode, date = new Date()) {
    const year = date.getFullYear(), month = date.getMonth(), day = date.getDate();
    let start, end;
    if (mode === 'week') {
        const offset = (date.getDay() + 6) % 7;
        // Cuối tuần mở bài tuần hiện tại, ngày thường giữ bài tuần vừa kết thúc.
        const monday = day - offset - (offset < 5 ? 7 : 0);
        start = new Date(year, month, monday);
        end = new Date(year, month, monday + 6);
    } else {
        const span = mode === 'month' ? 1 : 3;
        const first = Math.floor(month / span) * span;
        const currentEnd = new Date(year, first + span, 0);
        const ready = dateKey(date) === dateKey(currentEnd);
        start = new Date(year, ready ? first : first - span, 1);
        end = ready ? currentEnd : new Date(year, first, 0);
    }
    return { start: dateKey(start), end: dateKey(end) };
}

export function reviewTasks(history, period, language, phase) {
    const unique = new Map();
    for (const lesson of Object.values(history)) {
        if (lesson.language !== language || lesson.date < period.start || lesson.date > period.end) continue;
        for (const item of lesson.items) {
            const key = item.kind + ':' + normalized(item.text, language);
            if (!unique.has(key)) unique.set(key, { ...item, hidden: true, phase });
        }
    }
    return [...unique.values()];
}

export function itemScore(attempts, hinted) {
    return Math.max(0, Math.min(hinted ? 50 : 100, 100 - 5 * Math.max(0, attempts - 3)));
}

export function shortMeaning(meaning) {
    if (!meaning) return null;
    return meaning.split(/[;,\n]/).map(item => item.replace(/\([^)]*\)/g, '').replace(/[.\s]+$/g, '').trim())
        .find(item => item && words(item, 'vi').length <= 7) || null;
}

// Rải câu qua cả khoảng ôn, giới hạn mỗi lượt ở 10 câu.
export function scheduledReview(sentences, language, phase) {
    const unique = [...new Map(sentences.filter(item => item.text.trim()).map(item =>
        [normalized(item.text, language), item])).values()];
    const count = Math.min(10, unique.length);
    return Array.from({ length: count }, (_, index) => ({
        ...unique[Math.floor(index * unique.length / count)], kind: 'sentence', hidden: true, phase,
    }));
}
