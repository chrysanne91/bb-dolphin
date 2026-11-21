<section class="pilot" aria-labelledby="pilot-title">
    <header class="pilot-hero">
        <img class="pilot-dolphin" src="/mascot/dolphin-still.png" alt="Cá heo hướng dẫn">
        <div><p>BB Dolphin · Bài mẫu Level 1 / A1</p><h1 id="pilot-title"></h1><p id="pilot-audio-note"></p></div>
    </header>
    <p id="pilot-objective"></p>
    <progress id="pilot-progress" value="0" max="17" aria-label="Tiến độ bài"></progress>
    <div class="pilot-scene" aria-label="Mai giữ thẻ cam, Leo giữ thẻ xanh lá">
        <div class="pilot-person"><span aria-hidden="true">👩</span><strong>Mai</strong><div class="pilot-card" data-colour="orange">Mai · Cam</div></div>
        <div class="pilot-person"><span aria-hidden="true">🧑</span><strong>Leo</strong><div class="pilot-card" data-colour="green">Leo · Xanh lá</div></div>
    </div>
    <h2 id="pilot-step"></h2>
    <p class="pilot-coach" id="pilot-coach"></p>
    <form id="pilot-setup">
        <label for="pilot-name">Tên gọi muốn luyện (có thể dùng tên hư cấu)</label>
        <input id="pilot-name" value="Mai" maxlength="30" required autocomplete="off">
        <fieldset><legend>Chọn thẻ cho phần thực hành của bạn</legend>
            <label><input type="radio" name="colour" value="orange" checked> Cam</label>
            <label><input type="radio" name="colour" value="green"> Xanh lá</label>
        </fieldset>
        <button class="pilot-primary" type="submit">Bắt đầu bài học →</button>
    </form>
    <div id="pilot-work" hidden>
        <p id="pilot-counter"></p><div id="pilot-dialogue"></div>
        <div class="pilot-actions"><button id="pilot-listen" type="button">🔊 Nghe mẫu</button><button id="pilot-stop" type="button">Dừng nghe</button></div>
        <div class="pilot-choices" id="pilot-choices"></div>
        <div id="pilot-speaking" hidden>
            <div class="pilot-card" id="pilot-own-card"></div>
            <button class="pilot-primary" id="pilot-mic" type="button">🎙 Thu câu trả lời</button>
            <button id="pilot-replay" type="button">Nghe lại bản thu</button>
            <form id="pilot-form"><label for="pilot-input">Hoặc gõ câu trả lời tiếng Anh</label><input id="pilot-input" maxlength="160" autocomplete="off"><button type="submit">Kiểm tra câu trả lời</button></form>
        </div>
        <p id="pilot-transcript"></p><p class="pilot-feedback" id="pilot-feedback" role="status"></p>
        <button id="pilot-hint" type="button">Gợi ý / xem câu mẫu</button><p id="pilot-model" hidden></p>
        <button class="pilot-primary" id="pilot-next" type="button" hidden>Tiếp theo →</button>
        <button id="pilot-previous" type="button">← Ôn bước trước</button>
    </div>
    <div id="pilot-result" hidden><h2>Bạn đã hoàn thành bài mẫu!</h2><p>Bạn đã luyện nghe, nhận diện từ, ghép câu và tự giới thiệu. Hoàn thành bài được lưu riêng với mục tiêu thời lượng mỗi ngày.</p><button id="pilot-reset" type="button">Học lại với thẻ khác</button></div>
    <p id="pilot-status" role="status"></p>
    <details><summary>Giọng đọc / nhịp đọc</summary><label>Giọng <select id="pilot-voice"></select></label><label>Nhịp <select id="pilot-speed"><option value="paced">Chậm theo cụm</option><option value="steady">Chậm vừa</option><option value="normal">Tự nhiên</option></select></label></details>
</section>
