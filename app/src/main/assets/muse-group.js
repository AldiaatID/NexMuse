(function (action, data) {
  if (location.origin !== "https://muse.ai" && location.origin !== "https://www.muse.ai") {
    return JSON.stringify({ state: "outside" });
  }

  const chrome = document.querySelector('[data-hatch-composer-chrome]');
  const thread = document.querySelector(
    '#hatch-chat-scroll, [role="log"][aria-label="Chat messages"], [aria-label="Chat thread"]'
  );
  const editables = 'textarea, [contenteditable="true"][role="textbox"]';
  const composer = chrome?.querySelector(editables)
    ?? document.querySelector('textarea[data-hatch-composer-prehydration-input]');
  const controls = chrome ?? composer?.closest('form');
  const sendButton = controls?.querySelector(
    'button[data-pel-click="chat_send_message"], button[aria-label="Send"], button[aria-label="Kirim"]'
  );
  const stop = controls?.querySelector(
    'button[aria-label="Stop"], button[aria-label="Stop generating"], button[aria-label="Hentikan"]'
  );
  const enabled = element => !!element && !element.disabled &&
    element.getAttribute('aria-disabled') !== 'true';
  const running = enabled(stop);
  const encode = (state, extra = {}) => JSON.stringify({ state, ...extra });
  const composerText = () => composer?.tagName === 'TEXTAREA' ? composer.value : (composer?.innerText ?? '');

  function updateComposer(text) {
    if (composer.tagName === 'TEXTAREA') {
      const setValue = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value").set;
      setValue.call(composer, text);
      composer.dispatchEvent(new Event("input", { bubbles: true }));
    } else {
      composer.textContent = text;
      composer.dispatchEvent(new InputEvent("input", {
        bubbles: true, inputType: text ? "insertText" : "deleteContentBackward", data: text || null
      }));
    }
  }

  if (action === "probe") {
    if (composer && controls) {
      if (running) return encode("busy");
      if (composerText().trim()) return encode("draft");
      return encode(enabled(composer) && !composer.readOnly &&
        document.readyState !== "loading" ? "ready" : "loading");
    }
    const loginPath = /(?:^|\/)(login|signin|sign-in|auth|oauth)(?:\/|$)/i;
    if (loginPath.test(location.pathname) ||
        document.querySelector('form input[autocomplete="username"], form input[autocomplete="current-password"]')) {
      return encode("login");
    }
    if (location.pathname !== '/' && document.readyState === "complete" && !thread) {
      return encode("off_chat");
    }
    return encode("loading");
  }

  if (action === "write") {
    if (!controls || !enabled(composer) || composer.readOnly || running || composerText().trim()) {
      return encode("unavailable");
    }
    updateComposer(data.prompt);
    return encode("written");
  }

  if (action === "send") {
    if (!composer || composerText() !== data.prompt || !enabled(sendButton) || running) {
      return encode("unavailable");
    }
    sendButton.click();
    return encode("clicked");
  }

  if (action === "discard") {
    if (composer && composerText() === data.prompt && !running) updateComposer("");
    return encode("done");
  }

  if (action !== "read" || !thread) return encode("unavailable");
  const messages = Array.from(thread.querySelectorAll('[data-message-item][data-message-role]'));
  const start = messages.findIndex(el => el.dataset.messageRole === "user" &&
    (el.innerText || "").includes(data.marker));
  if (start < 0) return encode("unconfirmed");

  const replies = [];
  let streaming = false;
  let newerUserMessage = false;
  for (const message of messages.slice(start + 1)) {
    if (message.dataset.messageRole === "user") {
      newerUserMessage = true;
      break;
    }
    if (message.dataset.messageRole !== "assistant") continue;
    streaming ||= !!message.querySelector('[data-hatch-markdown-streaming="true"]');
    const blocks = Array.from(message.querySelectorAll('[data-hatch-markdown-streaming], [data-hatch-plain-text]'));
    const text = blocks
      .filter(block => !blocks.some(other => other !== block && other.contains(block)))
      .map(block => (block.innerText || "").trim()).filter(Boolean).join("\n");
    if (text) replies.push(text);
  }

  return encode("observed", {
    generating: streaming || (running && !newerUserMessage),
    text: replies.join("\n\n").slice(0, 16000)
  });
})
