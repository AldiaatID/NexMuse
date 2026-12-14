const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const path = require('node:path');
const { test } = require('node:test');
const vm = require('node:vm');

const source = readFileSync(path.join(__dirname, '../app/src/main/assets/muse-group.js'), 'utf8');

function page({ origin = 'https://muse.ai', messages = [], draft = '', running = false } = {}) {
  let sent = 0;
  class Composer extends EventTarget {
    get value() { return this.text; }
    set value(value) { this.text = value; }
  }
  const composer = new Composer();
  composer.value = draft;
  const chrome = {
    querySelector(selector) {
      if (selector.startsWith('textarea')) return composer;
      if (selector.includes('Stop')) return running ? { disabled: false } : null;
      if (selector.includes('Send') && composer.value && !running) {
        return { disabled: false, getAttribute: () => null, click() { sent++; composer.value = ''; } };
      }
      return null;
    },
  };
  const document = {
    querySelector(selector) {
      if (selector === '#hatch-chat-scroll') return { querySelectorAll: () => messages };
      if (selector === '[data-hatch-composer-chrome]') return chrome;
      return null;
    },
  };
  const bridge = vm.runInNewContext(source, {
    document, location: { origin, pathname: '/' }, HTMLTextAreaElement: Composer, Event,
  });
  return { call: (action, data = {}) => JSON.parse(bridge(action, data)), count: () => sent };
}

function message(role, text, streaming = false) {
  return {
    dataset: { messageRole: role },
    innerText: text,
    querySelector: () => streaming,
    querySelectorAll: () => [{ innerText: text, contains: () => false }],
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
