const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const app = fs.readFileSync(require('node:path').join(__dirname, '../planner/app.js'), 'utf8');
const existing = { id: 'device-event', date: '2026-12-07', start: '09:00', end: '10:00', title: 'Offline event', category: 'work', notes: '', done: false };
let stored = JSON.stringify([existing]);
let allowWrite = true;

function appInstance() {
  const element = { addEventListener() {}, classList: { add() {}, remove() {} } };
  const context = vm.createContext({
    document: { querySelector: () => element, querySelectorAll: () => [], addEventListener() {} },
    window: { addEventListener() {} },
    location: { hash: '', protocol: 'https:' },
    navigator: {},
    setTimeout() {},
    clearTimeout() {},
    localStorage: { getItem() { assert.fail('Native app touched browser storage'); }, setItem() { assert.fail('Native app touched browser storage'); } },
    StilldayStorage: {
      read: () => stored,
      write(value) {
        if (allowWrite) stored = value;
        return allowWrite;
      },
    },
  });
  vm.runInContext(app, context);
  return expression => vm.runInContext(expression, context);
}

const first = appInstance();
assert.equal(first('events[0].title'), 'Offline event');
assert.equal(first('saveEvents([{ ...events[0], title: "Saved offline" }])'), true);
const reopened = appInstance();
assert.equal(reopened('events[0].title'), 'Saved offline');
allowWrite = false;
assert.equal(reopened('saveEvents([{ ...events[0], title: "Failed write" }])'), false);
assert.equal(reopened('events[0].title'), 'Saved offline');
assert.equal(appInstance()('events[0].title'), 'Saved offline');
console.log('Verified native storage bridge selection, reload, and failed-write behavior.');
