package com.example.microware.mission

import com.example.microware.editor.GameEditorPage
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step

/** Plays the finished game, which starts over until it is won. */
internal val PlayStep = Step(
    listOf(
        Cue.Tap(Landmark.CloseEditor),
        Cue.Play(Landmark.RunningGame),
        Cue.Tap(Landmark.EditorTab(GameEditorPage.Play)),
    ),
)
