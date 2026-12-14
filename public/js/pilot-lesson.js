import { studyAudio } from './study-audio.js';
import { studyGrading } from './study-grading.js';
import { pilotAnswers, pilotCheck, restorePilot } from './pilot-model.mjs';

const pilotData = JSON.parse(document.getElementById('study-data').textContent);
const p = id => document.getElementById('pilot-' + id);
const storageKey = 'bb_pilot_v2_' + pilotData.id;
let raw;
try {
    raw = localStorage.getItem(storageKey);
    if (!raw) {
        const previous = JSON.parse(localStorage.getItem('bb_pilot_v1_' + pilotData.id) || '{}') || {};
        raw = JSON.stringify({ colour: previous.colour, stage: previous.stage });
    }
} catch {}
const pilotState = restorePilot(raw,pilotData.steps.length);
let pilotPassed = false, pilotHeard = false, pilotGeneration = 0;
let pilotTab = pilotState.stage === -1 ? 'lesson' : 'practice';
let pilotFilePlayer;
const pilotAudio = studyAudio('en-US',p('voice'),p('speed'),message => p('status').textContent=message,{wholeSample:true});
const pilotGrading = studyGrading(message => p('status').textContent=message);
const profileName = (window.BBDolphin?.learnerName?.() || '').trim();
if (profileName) pilotState.name = profileName;
function stopPilotAudio() {
    pilotAudio.stop();if(pilotFilePlayer){pilotFilePlayer.pause();pilotFilePlayer=null;}
}
function personalize(text) {
    const colour = pilotState.colour === 'green' ? 'green' : 'orange';
    const colourVi = pilotState.colour === 'green' ? 'xanh lá' : 'cam';
    return text.replace(/\{\{name\}\}/g,pilotState.name)
        .replace(/\{\{colour\}\}/g,colour).replace(/\{\{colour_vi\}\}/g,colourVi);
}
function showPilotTab(tab) {
    pilotTab = tab;
    p('lesson-panel').hidden = tab !== 'lesson';
    p('practice-panel').hidden = tab !== 'practice';
    p('lesson-tab').setAttribute('aria-selected',String(tab === 'lesson'));
    p('practice-tab').setAttribute('aria-selected',String(tab === 'practice'));
}
function playPilot(text,done) {
    // Web phát cùng audio mới như APK; giọng được chọn riêng vẫn dùng TTS.
    if(!window.BBDolphin && pilotData.clips?.[text] && !p('voice').value) {
        stopPilotAudio();const player=new Audio('/pilot-audio/'+pilotData.clips[text]);pilotFilePlayer=player;
        player.onended=()=>done();player.onerror=()=>done('Chưa tải được audio. Bấm nghe để thử lại.');
        player.playbackRate=p('speed').value==='normal'?1:.9;
        player.play().catch(()=>done('Trình duyệt chưa cho phát audio. Bấm nghe để thử lại.'));return;
    }
    pilotAudio.play(text,done);
}
function savePilot() { try { localStorage.setItem(storageKey,JSON.stringify(pilotState)); } catch { p('status').textContent='Chưa lưu được trên thiết bị. Hãy giữ bài mở để học tiếp.'; } }
function stepPilot() { return pilotData.steps[pilotState.stage]; }
function passPilot(message) { pilotPassed=true;p('feedback').textContent=message;p('next').hidden=false; }
function showPilot() {
    pilotGeneration++;pilotGrading.cancel();stopPilotAudio();pilotPassed=pilotHeard=false;
    const step=stepPilot();const finished=pilotState.stage===pilotData.steps.length;
    p('setup').hidden=pilotState.stage!==-1;p('work').hidden=!step;p('result').hidden=!finished;
    p('progress').max=pilotData.steps.length;p('progress').value=Math.max(0,pilotState.stage);
    p('step').textContent=step?.title || (finished?'Hoàn thành':'Chọn tên gọi và màu thẻ của bạn');
    p('coach').textContent=step?.coach || (finished?'Cá heo đã lưu tiến độ bài mẫu.':'Bạn đang đến quầy nhận thẻ ở một xưởng sáng tạo. Chọn thẻ, rồi nghe cá heo làm mẫu.');
    p('name').value=pilotState.name;document.querySelectorAll('input[name="colour"]').forEach(input => input.checked=input.value===pilotState.colour);
    p('feedback').textContent=p('status').textContent=p('transcript').textContent='';p('next').hidden=true;p('model').hidden=true;p('input').value='';
    p('dialogue').replaceChildren();p('choices').replaceChildren();p('mic').textContent='🎙 Thu câu trả lời';p('mic').disabled=false;
    window.BBDolphin?.showLessonResult?.(finished);
    showPilotTab(pilotTab);
    if(!step)return;
    p('counter').textContent=(pilotState.stage+1)+'/'+pilotData.steps.length;
    const speaking=['speech','intro','apply','recall'].includes(step.kind);
    p('speaking').hidden=!speaking;p('hint').hidden=step.kind==='dialogue';p('previous').hidden=pilotState.stage===0;
    p('own-card').dataset.colour=pilotState.colour;p('own-card').textContent='Thẻ của '+pilotState.name+' · '+(pilotState.colour==='green'?'Xanh lá':'Cam');
    if(step.kind==='dialogue') {
        pilotData.dialogue.forEach(line => {
            const article=document.createElement('div');article.className='pilot-dialogue-line';
            const en=document.createElement('p');en.lang='en';en.textContent=line.speaker+': '+personalize(line.text);
            const vi=document.createElement('p');vi.textContent=personalize(line.meaning);article.append(en,vi);p('dialogue').append(article);
        });
    }
    p('listen').hidden=false;
    p('listen').textContent=step.kind==='dialogue'||step.id==='gist'?'🔊 Nghe hội thoại':step.question?'🔊 Nghe câu hỏi':'🔊 Nghe mẫu';
    (step.choices||[]).forEach(choice => {
        const button=document.createElement('button');button.type='button';button.textContent=choice;
        button.onclick=() => {
            if(pilotPassed)return;
            if(step.audio&&!pilotHeard){p('feedback').textContent='Nghe mẫu trước rồi chọn nhé.';return;}
            if(choice===step.correct){passPilot('✓ Đúng rồi! '+(step.audio||step.correct));Array.from(p('choices').children).forEach(item=>item.disabled=true);}
            else p('feedback').textContent='Thử lại nhé. '+step.hint;
        };p('choices').append(button);
    });
}
function playPilotDialogue(index,token,unlock) {
    if(token!==pilotGeneration)return;
    Array.from(p('dialogue').children).forEach((line,i)=>line.setAttribute('aria-current',String(i===index)));
    if(index>=pilotData.dialogue.length){pilotHeard=true;if(unlock)passPilot('✓ Đã nghe trọn hội thoại. Cùng kiểm tra điều bạn nghe được nhé.');return;}
    playPilot(personalize(pilotData.dialogue[index].text),error=>{
        if(token!==pilotGeneration)return;
        if(error){p('status').textContent=error;return;}playPilotDialogue(index+1,token,unlock);
    });
}
p('listen').onclick=() => {
    const step=stepPilot();const token=++pilotGeneration;
    if(step.kind==='dialogue'||step.id==='gist'){playPilotDialogue(0,token,step.kind==='dialogue');return;}
    const text=step.question||step.audio||`I'm ${pilotState.name}.`;
    playPilot(text,error=>{if(token!==pilotGeneration)return;if(error){p('status').textContent=error;return;}pilotHeard=true;});
};
p('stop').onclick=()=>{pilotGeneration++;stopPilotAudio();};
p('lesson-tab').onclick=()=>showPilotTab('lesson');
p('practice-tab').onclick=()=>showPilotTab('practice');
p('start-practice').onclick=()=>{showPilotTab('practice');if(pilotState.stage===-1&&!p('name').value)p('name').focus();};
p('setup').onsubmit=event=>{
    event.preventDefault();const name=p('name').value.trim();
    if(!/^[\p{L}\p{M}][\p{L}\p{M} '-]{0,29}$/u.test(name)){p('status').textContent='Nhập tên gọi từ 1–30 ký tự.';return;}
    if(window.BBDolphin?.saveLearnerName && !window.BBDolphin.saveLearnerName(name)){p('status').textContent='Chưa lưu được tên trong Hồ sơ. Hãy thử lại.';return;}
    pilotState.name=name;pilotState.colour=document.querySelector('input[name="colour"]:checked').value;pilotState.stage=0;savePilot();showPilot();
};
async function checkPilot(candidates) {
    if(pilotPassed)return;
    const step=stepPilot(),stage=pilotState.stage,token=pilotGeneration;
    const target=pilotAnswers(step,pilotState)[0]||step.audio||step.question;
    let best;
    try {
        best=await pilotGrading.assess({text:target,meaning:step.hint||step.coach,kind:'sentence'},
            'en-US',candidates,()=>pilotCheck(step,pilotState,candidates));
    } catch(error) {
        if(error.name!=='AbortError')p('feedback').textContent=error.message;
        return;
    }
    if(stage!==pilotState.stage||token!==pilotGeneration)return;
    if(!best){p('feedback').textContent='Chưa nghe rõ. Thử lại hoặc gõ câu trả lời nhé.';return;}
    p('transcript').textContent='Câu trả lời: '+best.transcript;
    if(best.offlineFallback&&pilotGrading.online())p('status').textContent='AI chưa chấm được; lượt này dùng so khớp câu trên thiết bị.';
    if(best.semantic) {
        if(best.correct)passPilot('✓ '+best.feedback);
        else p('feedback').textContent=best.feedback+' '+step.hint;
    } else if(best.correct)passPilot('✓ Đã dùng đúng mẫu và thông tin của lượt luyện này.');
    else p('feedback').textContent='Khớp từ '+best.score+'/100. '+step.hint+' Nếu tên bị nhận sai, bạn có thể gõ lại. Đây là so khớp câu, chưa phải chấm AI hiểu ý.';
}
p('mic').onclick=()=>{
    if(pilotAudio.isListening()){pilotAudio.listen(checkPilot,()=>{});p('mic').textContent='Đang kiểm tra…';return;}
    if(!pilotHeard){p('feedback').textContent='Nghe mẫu hoặc câu hỏi trước rồi nói nhé.';return;}
    stopPilotAudio();const token=pilotGeneration;p('mic').textContent='■ Dừng thu';
    pilotAudio.listen(values=>{if(token===pilotGeneration)checkPilot(values);},()=>{p('mic').textContent='🎙 Thu lại';});
};
p('form').onsubmit=event=>{event.preventDefault();if(!pilotHeard){p('feedback').textContent='Nghe trước rồi thử trả lời nhé.';return;}pilotAudio.stop();checkPilot([p('input').value]);};
p('replay').onclick=()=>pilotAudio.replayRecording();
p('hint').onclick=()=>{p('model').hidden=false;p('model').textContent=pilotAnswers(stepPilot(),pilotState)[0]||stepPilot().hint;};
p('next').onclick=()=>{
    if(!pilotPassed)return;pilotState.stage++;savePilot();
    if(pilotState.stage===pilotData.steps.length){
        try{localStorage.setItem('bb_study_completed_pilot-'+pilotData.id+'_1','1');}catch{}
        window.BBDolphin?.completeDay?.(1);
    }showPilot();
};
p('previous').onclick=()=>{pilotState.stage=Math.max(0,pilotState.stage-1);savePilot();showPilot();};
p('reset').onclick=()=>{pilotState.stage=-1;savePilot();showPilot();};
p('title').textContent=pilotData.title;p('objective').textContent=pilotData.objective;p('audio-note').textContent=pilotData.audio_note;
p('lesson-title').textContent=pilotData.lesson.title;
p('lesson-explanation').textContent=pilotData.lesson.explanation;
p('lesson-example').textContent=personalize(pilotData.lesson.example);
p('lesson-meaning').textContent=personalize(pilotData.lesson.meaning);
p('lesson-listen').onclick=()=>playPilot(pilotData.lesson.audio,error=>{if(error)p('status').textContent=error;});
window.addEventListener('pagehide',()=>{pilotGeneration++;stopPilotAudio();});showPilot();
