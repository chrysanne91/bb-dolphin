<section class="guided" aria-labelledby="guided-title">
    <header class="guided-hero">
        <div class="guided-mascot" aria-hidden="true"></div>
        <div><p>Tiếng Anh · BB Dolphin</p><h1 id="guided-title"></h1></div>
    </header>
    <div class="guided-stages" aria-label="Các phần của bài">
        <span id="guided-teaching-stage" aria-current="step">1 · Bài giảng</span>
        <span id="guided-practice-stage">2 · Luyện tập</span>
    </div>
    <div class="guided-content">
        <div id="guided-teaching">
            <h2 id="guided-grammar"></h2>
            <p id="guided-note"></p>
            <div class="guided-message">
                <strong id="guided-example" lang="en"></strong>
                <p id="guided-meaning"></p>
                <button id="guided-listen" type="button">🔊 Nghe mẫu</button>
            </div>
            <button class="guided-primary" id="guided-start" type="button">Bắt đầu luyện tập →</button>
        </div>
        <div id="guided-practice" hidden>
            <h2 id="guided-step"></h2>
            <p class="guided-message" id="guided-question"></p>
            <p class="guided-answer" id="guided-answer" lang="en" hidden></p>
            <div class="guided-message" id="guided-correction" aria-live="polite" hidden>
                <p id="guided-feedback"></p>
                <strong id="guided-correct-model" lang="en"></strong>
                <button id="guided-replay" type="button">🔊 Nghe câu sửa</button>
            </div>
            <div class="guided-actions">
                <button class="guided-primary" id="guided-mic" type="button">🎙 Nói câu trả lời</button>
                <button id="guided-type" type="button" aria-expanded="false" aria-controls="guided-form">⌨ Gõ</button>
            </div>
            <form id="guided-form" hidden>
                <label for="guided-input">Câu trả lời tiếng Anh</label>
                <div class="guided-actions">
                    <input id="guided-input" lang="en" maxlength="300" autocomplete="off" required>
                    <button type="submit">Gửi</button>
                </div>
            </form>
            <button class="guided-primary" id="guided-next" type="button" hidden>Tiếp theo →</button>
        </div>
        <p id="guided-status" role="status"></p>
        <div id="study-result" hidden>
            <h2>Hoàn thành bài luyện</h2>
            <p>Bạn đã hoàn thành phần ngữ pháp và luyện nói.</p>
            <button id="guided-reset" type="button">Học lại</button>
        </div>
        <details class="guided-settings">
            <summary>Giọng đọc và nhịp đọc</summary>
            <label>Giọng đọc <select id="guided-voice"></select></label>
            <label>Nhịp đọc <select id="guided-speed">
                <option value="paced">Chậm theo cụm</option>
                <option value="steady">Chậm vừa</option>
                <option value="normal">Tự nhiên</option>
            </select></label>
        </details>
    </div>
</section>
