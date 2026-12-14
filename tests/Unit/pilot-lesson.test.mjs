import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { pilotAnswers,pilotCheck,restorePilot } from '../../public/js/pilot-model.mjs';
const data=JSON.parse(readFileSync(new URL('../../resources/lessons/a1-welcome-card.json',import.meta.url)));
const controls=readFileSync(new URL('../../resources/views/practice/pilot-controls.blade.php',import.meta.url),'utf8');

test('pilot speech accepts contractions but preserves the chosen name and card colour',()=>{
    const state={name:'Lina',colour:'green'};
    assert.equal(pilotCheck({kind:'intro'},state,['I am Lina']).correct,true);
    assert.equal(pilotCheck({kind:'intro'},state,['My name is Lina']).correct,true);
    assert.equal(pilotCheck({kind:'intro'},state,['I am An']).correct,false);
    assert.equal(pilotCheck({kind:'apply'},state,["It's green"]).correct,true);
    assert.equal(pilotCheck({kind:'apply'},state,['My card is orange']).correct,false);
    assert.equal(pilotCheck({kind:'apply'},state,['green']).correct,false);
    assert.equal(pilotCheck({kind:'apply'},state,[]),null);
});
test('checkpoint restores safely and does not reuse progress from another lesson',()=>{
    assert.deepEqual(restorePilot('{broken',11),{name:'',colour:'orange',stage:-1});
    assert.deepEqual(restorePilot('{"name":"Lina","colour":"green","stage":8}',11),{name:'Lina',colour:'green',stage:8});
    assert.equal(restorePilot('{"name":"<script>","stage":99}',11).name,'');
    assert.equal(restorePilot('{"stage":99}',11).stage,11);
    assert.equal(restorePilot('{"stage":null}',11).stage,-1);
});
test('pilot has unique stages, valid choices and real audio for every fixed teaching prompt',()=>{
    assert.equal(data.steps.length,17);assert.equal(new Set(data.steps.map(step=>step.id)).size,17);
    for(const step of data.steps){if(step.kind==='choice')assert.ok(step.choices.includes(step.correct));}
    const lines=[data.lesson.audio,...data.dialogue.map(line=>line.text).filter(text=>!text.includes('{{')),
        ...data.steps.flatMap(step=>[step.audio,step.question].filter(Boolean))];
    for(const text of lines){
        const hash=createHash('sha256').update(text).digest('hex')+'.wav';
        assert.equal(data.clips[text],hash);
        const path=new URL('../../public/pilot-audio/'+hash,import.meta.url);assert.ok(existsSync(path));
        const wav=readFileSync(path);assert.equal(wav.toString('ascii',0,4),'RIFF');assert.ok(wav.length>44);
    }
    assert.ok(pilotAnswers({kind:'recall'},{name:'Nguyễn An'}).includes('I am Nguyễn An.'));
    assert.equal(JSON.stringify(data).includes('Mai'),false);
    assert.equal(JSON.stringify(data).includes('Leo'),false);
    assert.ok(data.lesson.example.includes('{{name}}'));
    assert.ok(controls.includes('1 · Bài giảng')&&controls.includes('2 · Luyện tập'));
    assert.equal(controls.includes('Mai'),false);
    assert.equal(controls.includes('Leo'),false);
});
