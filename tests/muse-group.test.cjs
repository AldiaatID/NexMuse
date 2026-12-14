const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const path = require('node:path');
const { test } = require('node:test');
const vm = require('node:vm');

const source = readFileSync(path.join(__dirname, '../app/src/main/assets/muse-group.js'), 'utf8');

function page({
  origin = 'https://muse.ai',
  pathname = '/',
  messages = [],
  draft = '',
  running = false,
  stopHidden = false,
  threadPresent = true,
  composerPresent = true,
  loginForm = false,
  disabledEditor = false,
  localized = false,
  prehydration = false,
  readyState = 'complete',
} = {}) {
  let sent = 0;
  class Composer extends EventTarget {
    get value() { return this.text; }
    set value(value) { this.text = value; }
    getAttribute(name) {
      if (name === 'aria-label') return localized ? 'Pesan' : 'Message';
      return null;
    }
    closest(selector) { return prehydration && selector === 'form' ? chrome : null; }
  }
  const editor = new Composer();
  editor.tagName = 'TEXTAREA';
  editor.disabled = disabledEditor;
  editor.value = draft;
  const chrome = {
    querySelector(selector) {
      if (selector.startsWith('textarea')) {
        if (selector.includes('[aria-label="Message"]') && localized) return null;
        return editor;
      }
      const stopLabel = localized ? '[aria-label="Hentikan"]' : '[aria-label="Stop"]';
      if (selector.includes(stopLabel) && running) {
        return visibleNode({ hidden: stopHidden, disabled: false, getAttribute: () => null });
      }
      const sendLabel = localized ? '[aria-label="Kirim"]' : '[aria-label="Send"]';
      if (selector.includes(sendLabel) && editor.value && !running) {
        return { disabled: false, getAttribute: () => null, click() { sent++; editor.value = ''; } };
      }
      return null;
    },
  };
  const document = {
    readyState,
    querySelector(selector) {
      if (threadPresent && selector.includes('#hatch-chat-scroll')) {
        return { querySelectorAll: () => messages };
      }
      if (composerPresent && !prehydration && selector === '[data-hatch-composer-chrome]') return chrome;
      if (composerPresent && prehydration && selector === 'textarea[data-hatch-composer-prehydration-input]') return editor;
      if (loginForm && selector.includes('autocomplete="current-password"')) return {};
      return null;
    },
  };
  const bridge = vm.runInNewContext(source, {
    document, location: { origin, pathname }, HTMLTextAreaElement: Composer, Event,
    getComputedStyle: () => ({ visibility: 'visible' }),
  });
  return {
    call: (action, data = {}) => JSON.parse(bridge(action, data)),
    count: () => sent,
    showThread: () => { threadPresent = true; },
  };
}

function visibleNode(fields = {}) {
  return {
    getClientRects() { return this.hidden ? [] : [{}]; },
    closest: () => null,
    ...fields,
  };
}

function message(role, text, streaming = false, marked = true) {
  const block = visibleNode({ innerText: text, contains: () => false });
  return {
    dataset: { messageRole: role },
    innerText: text,
    querySelector: selector => selector === '[data-hatch-assistant-message-body]' ? block : null,
    querySelectorAll: selector => selector.endsWith('="true"]')
      ? (streaming ? [block] : [])
      : (marked ? [block] : []),
  };
}

test('only submit through the native Muse composer on its HTTPS origin', () => {
  const foreign = page({ origin: 'https://muse.ai.example.com' });
  assert.equal(foreign.call('write', { prompt: 'private' }).state, 'outside');

  const muse = page();
  assert.equal(muse.call('probe').state, 'ready');
  assert.equal(muse.call('write', { prompt: 'hello' }).state, 'written');
  assert.equal(muse.call('send', { prompt: 'something else' }).state, 'unavailable');
  assert.equal(muse.call('send', { prompt: 'hello' }).state, 'clicked');
  assert.equal(muse.call('send', { prompt: 'hello' }).state, 'unavailable');
  assert.equal(muse.count(), 1);
});

test('preserve a native draft and a turn already in progress', () => {
  const draft = page({ draft: 'my own draft' });
  assert.equal(draft.call('probe').state, 'draft');
  assert.equal(draft.call('write', { prompt: 'other' }).state, 'unavailable');
  assert.equal(draft.call('discard', { prompt: 'other' }).state, 'done');
  assert.equal(draft.call('probe').state, 'draft');
  assert.equal(page({ running: true }).call('probe').state, 'busy');
});

test('streaming starts only after the matching user message has appeared', () => {
  const messages = [message('assistant', 'last week')];
  const muse = page({ messages, running: true });
  assert.equal(muse.call('read', { marker: '[turn-1]' }).state, 'unconfirmed');
  messages.push(message('user', '[turn-1] hello'));
  assert.deepEqual(muse.call('read', { marker: '[turn-1]' }), {
    state: 'observed', generating: true, text: '',
  });
  messages.push(message('assistant', 'hello', true));
  assert.deepEqual(muse.call('read', { marker: '[turn-1]' }), {
    state: 'observed', generating: true, text: 'hello',
  });
});

test('capture the matching reply without mixing in the preceding and next turns', () => {
  const muse = page({ running: true, messages: [
    message('assistant', 'old reply'),
    message('user', '[turn-2] hello'),
    message('assistant', 'first block'),
    message('assistant', 'second block'),
    message('user', '[turn-3] follow-up'),
    message('assistant', 'unrelated streaming text', true),
  ] });
  assert.deepEqual(muse.call('read', { marker: '[turn-2]' }), {
    state: 'observed', generating: false, text: 'first block\n\nsecond block',
  });
});

test('capture a visible Muse reply without markdown or plain-text markers', () => {
  const muse = page({ messages: [
    message('user', '[text-fallback] halo'),
    message('assistant', 'Halo juga', false, false),
  ] });
  assert.deepEqual(muse.call('read', { marker: '[text-fallback]' }), {
    state: 'observed', generating: false, text: 'Halo juga',
  });
});

test('ignore a hidden Stop button after the reply is ready', () => {
  const muse = page({ running: true, stopHidden: true, messages: [
    message('user', '[hidden-stop] halo'),
    message('assistant', 'Selesai'),
  ] });
  assert.deepEqual(muse.call('read', { marker: '[hidden-stop]' }), {
    state: 'observed', generating: false, text: 'Selesai',
  });
});

test('send from the mobile composer before its chat history mounts', () => {
  const currentTurn = [];
  const muse = page({ messages: currentTurn, localized: true, threadPresent: false });
  assert.equal(muse.call('probe').state, 'ready');
  assert.equal(muse.call('write', { prompt: '[new-turn] halo' }).state, 'written');
  assert.equal(muse.call('send', { prompt: '[new-turn] halo' }).state, 'clicked');
  assert.equal(muse.call('read', { marker: '[new-turn]' }).state, 'unconfirmed');

  currentTurn.push(message('user', '[new-turn] halo'), message('assistant', 'Halo juga'));
  muse.showThread();
  assert.deepEqual(muse.call('read', { marker: '[new-turn]' }), {
    state: 'observed', generating: false, text: 'Halo juga',
  });
  assert.equal(muse.count(), 1);
});

test('reuse the marked Muse input and scope Send to its own form', () => {
  const muse = page({ prehydration: true, threadPresent: false });
  assert.equal(muse.call('probe').state, 'ready');
  assert.equal(muse.call('write', { prompt: 'halo' }).state, 'written');
  assert.equal(muse.call('send', { prompt: 'halo' }).state, 'clicked');
  assert.equal(muse.count(), 1);
});

test('distinguish signed-out, non-chat, and still-loading pages', () => {
  const empty = { composerPresent: false, threadPresent: false };
  assert.equal(page({ ...empty, pathname: '/settings' }).call('probe').state, 'off_chat');
  assert.equal(page({ ...empty, pathname: '/settings', readyState: 'interactive' }).call('probe').state, 'loading');
  assert.equal(page({ ...empty, pathname: '/auth/sign-in' }).call('probe').state, 'login');
  assert.equal(page({ ...empty, loginForm: true }).call('probe').state, 'login');
  assert.equal(page(empty).call('probe').state, 'loading');
  assert.equal(page({ disabledEditor: true }).call('probe').state, 'loading');
  assert.equal(page({ ...empty, pathname: '/settings' }).call('write', { prompt: 'halo' }).state, 'unavailable');
});
