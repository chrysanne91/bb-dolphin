import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { pilotAnswers,pilotCheck,restorePilot } from '../../public/js/pilot-model.mjs';
const data=JSON.parse(readFileSync(new URL('../../resources/lessons/a1-welcome-card.json',import.meta.url)));

test('pilot speech accepts contractions but preserves the chosen name and card colour',()=>{
    const state={name:'Lina',colour:'green'};
    assert.equal(pilotCheck({kind:'intro'},state,['I am Lina']).correct,true);
    assert.equal(pilotCheck({kind:'intro'},state,['My name is Lina']).correct,true);
    assert.equal(pilotCheck({kind:'intro'},state,['I am Leo']).correct,false);
    assert.equal(pilotCheck({kind:'apply'},state,["It's green"]).correct,true);
    assert.equal(pilotCheck({kind:'apply'},state,['My card is orange']).correct,false);
    assert.equal(pilotCheck({kind:'apply'},state,['green']).correct,false);
    assert.equal(pilotCheck({kind:'apply'},state,[]),null);
});
test('checkpoint restores safely and does not reuse progress from another lesson',()=>{
    assert.deepEqual(restorePilot('{broken',11),{name:'Mai',colour:'orange',stage:-1});
    assert.deepEqual(restorePilot('{"name":"Lina","colour":"green","stage":8}',11),{name:'Lina',colour:'green',stage:8});
    assert.equal(restorePilot('{"name":"<script>","stage":99}',11).name,'Mai');
    assert.equal(restorePilot('{"stage":99}',11).stage,11);
    assert.equal(restorePilot('{"stage":null}',11).stage,-1);
});
test('pilot has unique stages, valid choices and real audio for every fixed teaching prompt',()=>{
    assert.equal(data.steps.length,11);assert.equal(new Set(data.steps.map(step=>step.id)).size,11);
    for(const step of data.steps){if(step.kind==='choice')assert.ok(step.choices.includes(step.correct));}
    const lines=[...data.dialogue.map(line=>line.text),...data.steps.flatMap(step=>[step.audio,step.question].filter(Boolean))];
    for(const text of lines){
        const hash=createHash('sha256').update(text).digest('hex')+'.wav';
        assert.equal(data.clips[text],hash);
        const path=new URL('../../public/pilot-audio/'+hash,import.meta.url);assert.ok(existsSync(path));
        const wav=readFileSync(path);assert.equal(wav.toString('ascii',0,4),'RIFF');assert.ok(wav.length>44);
    }
    assert.ok(pilotAnswers({kind:'recall'},{name:'Mai'}).includes('I am Mai.'));
});
