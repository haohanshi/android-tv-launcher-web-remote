// Run the actual inline browser client against an offline mock TV.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const html = fs.readFileSync(path.join(__dirname, '../launcher/assets/index.html'), 'utf8');
const script = html.match(/<script>([\s\S]+?)<\/script>/)[1];
const elements = {}, calls = [], timers = new Map();
const store = {tvkey: 'mock-session', removeItem(k) { delete this[k]; }};
const responses = [null, [200,'12,100,false'], [401,''], [200,'mock-new'], [200,'8,100,true']];
const ctx = {
  localStorage: store, AbortController,
  window: {addEventListener() {}},
  document: {
    addEventListener() {}, querySelectorAll() { return []; },
    querySelector(k) { return elements[k] ||= {style:{}}; }
  },
  setTimeout(fn,ms) { timers.set(ms,fn); return ms; },
  clearTimeout(id) { timers.delete(id); },
  async fetch(url, options) {
    calls.push([url, options.headers['X-Remote']]);
    const res = responses.shift();
    if (!res) throw Error('offline');
    return {status:res[0], ok:res[0]===200, text:async()=>res[1]};
  }
};
vm.runInNewContext(script, ctx);
setImmediate(async () => {
  assert.equal(elements['#note'].textContent,'连接中断，正在自动重连…');
  await timers.get(3000)();
  assert.equal(elements['#vol'].textContent,'12');
  assert.equal(elements['#note'].textContent,'已连接');
  await ctx.action('state');
  assert.equal(store.tvkey, undefined);
  assert.equal(elements['#pair'].hidden, false);
  elements.input = {value:'123456'};
  await ctx.action('pair');
  assert.equal(store.tvkey,'mock-new');
  assert.equal(elements['#mute'].textContent,'取消静音');
  assert.deepEqual(calls, [['/state','mock-session'],['/state','mock-session'],
    ['/state','mock-session'],['/pair','123456'],['/state','mock-new']]);
  const server = fs.readFileSync(path.join(__dirname, '../launcher/Remote.java'),'utf8');
  for (const [,cmd] of html.matchAll(/data-a="([^"]+)"/g))
    assert.ok(server.includes('case "/'+cmd+'"'), 'Missing route '+cmd);
  console.log('PASS  reconnect, pairing, mute state and button routes');
});
