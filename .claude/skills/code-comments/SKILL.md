---
name: code-comments
description: Use whenever writing, editing or reviewing comments in this project's code (Kotlin, tests, XML). Sets the comment style: // only, short, plain words, no reasoning.
---

# Comment style

- Use `//` for every comment. The only exception is the block at the top of a file that has the line "Kind: ... Owner: ...", for example "Kind: @Composable function. Owner: Track D (Daniel)." That block may use `/** */`.
- Keep comments short, ideally one line. Use plain words; no technical jargon where a simple word works.
- Say what the code does, not why it was chosen. Leave out reasoning, history, and "so that..." explanations unless the code would be confusing without them.
- If a comment needs more than 3 lines (not counting the top-of-file block), write it, then tell the user after finishing the code so they can review it. Don't stop to ask first.
- Don't comment what the code already says. Test comments describe the case, as a short name or phrase.

Examples:
- "a plain street address: no name, so it is not a venue" -> `// street address, not a venue`
- "address_line2: the address without the venue name (formatted would repeat "Starbucks")" -> `// address that comes with a named venue`
