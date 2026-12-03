package com.zacksimpson.composer

val welcomeBody = """
# Welcome to Composer

Composer supports Markdown formatting. Here's what you can use:

**bold**: `**bold**`

*italic*: `*italic*`

 

# Heading 1: `# text`

## Heading 2: `## text`

### Heading 3: `### text`

 

- List item: `- text`
- Another item

 

1. First item: `1. text`
2. Second item

 

`inline code`: wrap with backticks

 

> Blockquote: `> text`

 

---

Divider line: type `---` on its own line
""".removePrefix("\n").removeSuffix("\n")
