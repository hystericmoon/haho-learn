package com.example.data

import com.example.audio.SpeechUnits
import com.example.data.model.PracticeItem

/**
 * Marks a generated item with its speech parts (fixed template pieces plus number clips).
 * [lang] is the language of the prompt; the explanation is always spoken in Indonesian.
 * Display text ([PracticeItem.audioText], [PracticeItem.explanation]) is left as it is.
 */
fun PracticeItem.withLiveParts(lang: String): PracticeItem = copy(
    audioParts = SpeechUnits.liveParts(audioText, lang),
    explanationParts = SpeechUnits.liveParts(explanation, SpeechUnits.ID)
)
