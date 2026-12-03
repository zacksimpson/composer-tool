import "./style.css";
import {
  Editor,
  editorViewCtx,
  parserCtx,
  rootCtx,
  serializerCtx,
} from "@milkdown/core";
import { commonmark } from "@milkdown/preset-commonmark";

declare global {
  interface Window {
    composerHost?: { postMessage: (message: string) => void };
    composerBridge: {
      setContent: (markdown: string) => void;
      focus: () => void;
    };
  }
}

function post(message: object) {
  window.composerHost?.postMessage(JSON.stringify(message));
}

let scrollPending = false;

function postScroll() {
  if (scrollPending) return;
  scrollPending = true;
  requestAnimationFrame(() => {
    scrollPending = false;
    post({
      type: "scroll",
      scrollTop: Math.round(window.scrollY),
      scrollHeight: document.documentElement.scrollHeight,
      clientHeight: document.documentElement.clientHeight,
    });
  });
}

function scrollCursorIntoView() {
  const selection = window.getSelection();
  if (!document.activeElement?.closest(".ProseMirror")) return;
  if (!selection || selection.rangeCount === 0) return;
  const range = selection.getRangeAt(0);
  let rect = range.getBoundingClientRect();
  // empty paragraphs give a zero rect, so measure the element instead
  if (rect.top === 0 && rect.bottom === 0) {
    const node = range.startContainer;
    const element =
      node.nodeType === Node.TEXT_NODE ? node.parentElement : (node as Element);
    if (element) rect = element.getBoundingClientRect();
  }
  const visibleBottom = window.innerHeight - 16;
  if (rect.bottom > visibleBottom) {
    window.scrollBy({ top: rect.bottom - visibleBottom, behavior: "instant" });
  }
}

async function main() {
  // the last markdown the host knows about, so loading a note is not an edit
  let known = "";
  let loading = false;

  const editor = await Editor.make()
    .config((ctx) => {
      ctx.set(rootCtx, document.getElementById("app")!);
    })
    .use(commonmark)
    .create();

  // sent on every change, since a delayed send loses the last words when a note is closed
  editor.action((ctx) => {
    const view = ctx.get(editorViewCtx);
    const serialize = ctx.get(serializerCtx);
    view.setProps({
      dispatchTransaction(transaction) {
        const before = view.state.doc;
        view.updateState(view.state.apply(transaction));
        if (loading || view.state.doc === before) return;
        const markdown = serialize(view.state.doc);
        if (markdown === known) return;
        known = markdown;
        post({ type: "change", markdown });
      },
    });
  });

  const prose = document.querySelector<HTMLElement>(".ProseMirror")!;
  // ProseMirror turns spellcheck off, which also turns off keyboard suggestions
  prose.spellcheck = true;

  window.composerBridge = {
    setContent(markdown) {
      editor.action((ctx) => {
        const view = ctx.get(editorViewCtx);
        const doc = ctx.get(parserCtx)(markdown);
        if (!doc) return;
        loading = true;
        view.dispatch(
          view.state.tr.replaceWith(0, view.state.doc.content.size, doc.content)
        );
        loading = false;
        known = ctx.get(serializerCtx)(view.state.doc);
      });
      window.scrollTo(0, 0);
      postScroll();
    },
    focus() {
      prose.focus();
    },
  };

  document.getElementById("app")?.addEventListener("click", (event) => {
    if (!prose.contains(event.target as Node)) prose.focus();
  });

  new MutationObserver(() => {
    requestAnimationFrame(scrollCursorIntoView);
    postScroll();
  }).observe(prose, { childList: true, subtree: true, characterData: true });

  // the view shrinks when the keyboard opens
  window.addEventListener("resize", () => {
    scrollCursorIntoView();
    postScroll();
  });
  document.addEventListener("scroll", postScroll, { passive: true });

  post({ type: "ready" });
}

main();
