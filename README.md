# Composer

A distraction-free Markdown notes tool for the Light Phone III.

Composer is a minimal writing tool for people who want to capture thoughts, ideas, and notes – using Markdown that renders as you type and makes syntax disappear. Built to feel like a natural extension of the Light Phone notes experience.

![Composer screenshots](assets/images/example.png)


---

## Features

* WYSIWYG Markdown editing: formatting renders in real time as you type
* Organize notes into folders, with bulk move and reorder support
* Notes sorted by most recently edited, always at the top
* Rename notes independently from their body content
* Delete notes individually or in bulk

---

### Supported Markdown

* **Bold**: `**text**`
* *Italic*: `*text*`
* Headings: `# H1`, `## H2`, `### H3`
* Unordered lists: `- item`
* Ordered lists: `1. item`
* Inline code: `` `code` ``
* Blockquotes: `> text`

---

## Installing on the Light Phone III (update Dec 2026) 

>[!NOTE]
> (Specific to the `tool-library` branch, built upon Light SDK v0.3.0)
>
> This build was submitted before Light made the (very understandable and obvious) decision to block WebView as a dependency from the SDK. I've chatted with them about this personally - there are no hard feelings, and they love Composer - and I do agree they're making the right call for the platform in the long run. 

### **This means a few things:** 
1. Composer will not available in the official Tool Library at launch, **but remains available to install from this repo.** If you're a hybrid user, I highly recommend using Obtainium so you can receive updates automatically. 
2. If you're building from source, building against a future version of the Light SDK (later than v0.3.0) will likely fail. 
3. The previous version (based on React Native) still exists, in the `react-native` branch, if that interests you. Features and performance of the editor are identical in each version, since they're both the identical WebView-based markdown rendering from Milkdown. 

I have tried many alternatives to a WebView-based approach to the editor, and none have yet captured the magic (read: speed, low tech expense, and reliability) of this one. But I'm sure there's a solution out there! For now, this repo will remain the place to install Composer.

If you have ideas for a real-time approach to Markdown, [shoot me an email](mailto:zacksimpson24@gmail.com) or [open an Issue](https://github.com/zacksimpson/composer-tool/issues)!

---

## Support

If any of my tools have been useful to you, I'd love to hear from you! Feel free to reach out [here](mailto:zacksimpson24@gmail.com). Another way to support is to [consider sponsoring](https://github.com/sponsors/zacksimpson). Either way, it means a lot!

---

## Credits
* [Milkdown](https://milkdown.dev) – MIT-licensed WYSIWYG Markdown powering the editor screen
* [The Light Phone](https://www.thelightphone.com) – for building a phone worth making apps for, and for the native Notes tool whose design language Composer is directly modeled after
