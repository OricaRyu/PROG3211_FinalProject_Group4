---
name: ask-before-new-tech
description: Use before writing or suggesting code in this project that uses any library, API, Kotlin/Compose feature, or pattern that has not appeared in the PROG3211 course materials (chapters, class demos, the prog3211-course-scope list). Stops and asks the user first instead of using it.
---

# Ask before using a technology the course hasn't covered

This is a PROG3211 course project. Every technology in it should be something the course has taught.

## Before you write code
1. List the technologies the change needs: libraries, Android/Jetpack APIs, Kotlin language features, Compose components, patterns (for example caching, DI, Flow operators, `SavedStateHandle`).
2. Check each one against the course materials: the `prog3211-course-scope` skill, the class demo projects, and any course notes in the repo.
3. If every item is covered, go ahead.
4. If any item is NOT covered, do not write the code yet. Ask the user, naming each uncovered item with:
   - what it is and why you'd want it
   - the closest in-scope alternative, and what the alternative costs (more code, less polish)
   Let the user choose. Use AskUserQuestion when it's available.

## Rules
- The user has confirmed that Firebase and coroutines were taught in the course; they don't need asking about.
- "The project already uses it" does not count as covered. Ask anyway if the course didn't teach it.
- A technology the user has already approved in this conversation doesn't need asking again.
- Keep the question short: one question listing all uncovered items, not one per item.
- Extras count: don't add caching, retry logic, state restoration, or similar without asking if the task doesn't need them.
- If the task can't be done at all without an uncovered technology (for example a debounce needs coroutines), say so and ask.
