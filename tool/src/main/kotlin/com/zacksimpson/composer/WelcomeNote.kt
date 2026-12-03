package com.zacksimpson.composer

// the editor drops a blank line unless it holds a non-breaking space
private const val gap = "\u00a0"

val welcomeBody = """
# Welcome to Composer

Composer supports Markdown formatting. Here's what you can use:

**bold**: `**bold**`

*italic*: `*italic*`

$gap

# Heading 1: `# text`

## Heading 2: `## text`

### Heading 3: `### text`

$gap

- List item: `- text`
- Another item

$gap

1. First item: `1. text`
2. Second item

$gap

`inline code`: wrap with backticks

$gap

> Blockquote: `> text`

$gap

---

Divider line: type `---` on its own line
""".removePrefix("\n").removeSuffix("\n")
