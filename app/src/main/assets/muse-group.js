(function (action, data) {
  if (location.origin !== "https://muse.ai" && location.origin !== "https://www.muse.ai") {
    return JSON.stringify({ state: "outside" });
  }

  const chrome = document.querySelector('[data-hatch-composer-chrome]');
  const composer = chrome?.querySelector('textarea[aria-label="Message"]');
  const thread = document.querySelector('#hatch-chat-scroll');
  const stop = chrome?.querySelector('button[aria-label="Stop"]');
  const running = !!stop && !stop.disabled;
  const encode = (state, extra = {}) => JSON.stringify({ state, ...extra });
  const composerText = () => composer?.value ?? "";

  if (action === "probe") {
    if (composer && thread) {
      return encode(running ? "busy" : composerText().trim() ? "draft" : "ready");
    }
    const login = /(?:^|\/)(login|signin|sign-in|auth)(?:\/|$)/i.test(location.pathname);
    return encode(login ? "login" : "loading");
  }

  if (action === "write") {
    if (!thread || !composer || composer.disabled || running || composerText().trim()) {
      return encode("unavailable");
    }
    const setValue = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value").set;
    setValue.call(composer, data.prompt);
    composer.dispatchEvent(new Event("input", { bubbles: true }));
    return encode("written");
  }

  if (action === "send") {
    const button = chrome?.querySelector('button[aria-label="Send"][data-pel-click="chat_send_message"]');
    if (!thread || !composer || composerText() !== data.prompt || !button || button.disabled ||
        button.getAttribute('aria-disabled') === 'true' || running) {
      return encode("unavailable");
    }
    button.click();
    return encode("clicked");
  }

  if (action === "discard") {
    if (composer && composerText() === data.prompt && !running) {
      const setValue = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, "value").set;
      setValue.call(composer, "");
      composer.dispatchEvent(new Event("input", { bubbles: true }));
    }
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
