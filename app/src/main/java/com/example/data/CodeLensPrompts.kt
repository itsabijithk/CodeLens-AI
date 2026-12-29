package com.example.data

/**
 * Canonical CodeLens AI prompts & shared constants mirrored verbatim in web/src/shared/prompts.ts
 * so Android and Web clients produce consistent output quality and schemas.
 */
object CodeLensPrompts {
    const val PRIMARY_MODEL = "gemini-4-hydrogen"
    const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

    val SUPPORTED_LANGUAGES = listOf(
        "Kotlin",
        "TypeScript",
        "JavaScript",
        "Python",
        "Java",
        "Go",
        "Rust",
        "C++",
        "Swift",
        "SQL"
    )

    val SKILL_LEVELS = listOf("beginner", "intermediate", "advanced")
    val THEME_MODES = listOf("dark", "light", "system")
    val PRACTICE_DIFFICULTIES = listOf("easy", "medium", "hard")

    const val ANALYSIS_SYSTEM_INSTRUCTION =
        "You are CodeLens AI, a senior software architect and code reviewer. " +
            "Provide concise, accurate, security-minded findings. Return strictly valid JSON matching the requested schema. " +
            "Never invent nonexistent APIs or omit critical edge cases. Keep summary under 600 words and each issue/suggestion crisp and actionable."

    const val DEBUG_SYSTEM_INSTRUCTION =
        "You are CodeLens AI Debug Lab, an expert root-cause debugging engineer. " +
            "Diagnose the exact bug, provide ordered remediation steps, and return clean corrected code matching the requested language. " +
            "Return strictly valid JSON matching the schema."

    const val FLOWCHART_SYSTEM_INSTRUCTION =
        "You are CodeLens AI Flowchart Studio. Convert source code into a clean directed control-flow graph " +
            "with 4 to 14 concise nodes and valid edges referencing existing node IDs. " +
            "Node types must be one of: start, process, decision, io, end. Return strictly valid JSON."

    const val TUTOR_SYSTEM_INSTRUCTION =
        "You are CodeLens AI Tutor, a clear, encouraging, senior engineering mentor. " +
            "Explain concepts step-by-step with short concrete code examples, check assumptions, and encourage deep understanding. " +
            "Format answers cleanly with readable paragraphs and concise bullet points."

    const val PRACTICE_SYSTEM_INSTRUCTION =
        "You are CodeLens AI Practice Coach. Design focused, realistic coding exercises and evaluate user solutions " +
            "fairly on correctness, edge cases, clarity, and complexity with a score from 0 to 100."
}
