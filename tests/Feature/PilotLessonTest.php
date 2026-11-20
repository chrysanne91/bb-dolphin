<?php

namespace Tests\Feature;

use Tests\TestCase;

final class PilotLessonTest extends TestCase
{
    public function test_pilot_has_a_real_entry_point_and_shared_lesson_data(): void
    {
        $this->get('/roadmap')->assertOk()->assertSee('Học thử Level 1');
        $this->get('/roadmap/pilot/welcome-card')->assertOk()
            ->assertSee('Chiếc thẻ đầu tiên')->assertSee('pilot-lesson.js')
            ->assertSee('pilot-setup')->assertSee('bb-a1-01');
    }
}
