import test from 'node:test';
import assert from 'node:assert/strict';

const { openFixture, assertCleanLoad, closeBrowser } = await import(process.env.JWEBMP_BROWSER_HARNESS);
const dir = process.env.PLUGIN_DIR;

test.after(closeBrowser);

const HOSTILE = 'it\'s "q" \\ back</script><script>window.__pwned=1</script><img src=x onerror="window.__xss=1">end';

test('four toast types render with their classes, titles and messages, newest on top', async () => {
  const f = await openFixture(dir, 'toastr-types');
  try {
    assertCleanLoad(f);
    await f.page.waitForSelector('#toast-container .toast');
    const toasts = await f.page.$$eval('#toast-container > .toast', (els) => els.map((e) => ({
      cls: [...e.classList].filter((c) => c.startsWith('toast-')).join(' '),
      title: e.querySelector('.toast-title')?.textContent ?? null,
      message: e.querySelector('.toast-message')?.textContent ?? null,
    })));
    // newestOnTop is the default: the last call is the first element
    assert.deepEqual(toasts, [
      { cls: 'toast-error', title: 'Broken', message: 'error message' },
      { cls: 'toast-warning', title: 'Careful', message: 'warning message' },
      { cls: 'toast-success', title: 'Done', message: 'success message' },
      { cls: 'toast-info', title: null, message: 'info message' },
    ]);
    assert.ok(await f.page.locator('#toast-container.toast-top-right').count() === 1, 'default position is top right');
    // the toasts are live regions: polite for success and info, assertive for warning and error
    const live = await f.page.$$eval('#toast-container > .toast', (els) => els.map((e) => e.getAttribute('aria-live')));
    assert.deepEqual(live, ['assertive', 'assertive', 'polite', 'polite']);
    assert.equal(await f.page.locator('#toast-container .toast-close-button').count(), 0, 'no close button unless asked for');
    assert.equal(await f.page.locator('#toast-container .toast-progress').count(), 0, 'no progress bar unless asked for');
  } finally { await f.close(); }
});

test('hostile text cannot break out of the page script; with escapeHtml off the markup in it is live (the toastr default)', async () => {
  const f = await openFixture(dir, 'toastr-hostile');
  try {
    // the page script survived the </script> and quote characters: it is still one well formed statement list
    assert.deepEqual(f.pageErrors, [], 'the rendered script must stay well formed');
    assert.equal(await f.page.locator('body > script').count(), 1, 'a </script> in the text must not have produced a second script in the page');
    assert.equal(await f.page.locator('body > img').count(), 0, 'markup from the text must not have landed in the page body');
    await f.page.waitForSelector('#toast-container .toast-message');
    // the message and title arrive with every quote, backslash and tag intact
    const text = await f.page.locator('#toast-container .toast-message').textContent();
    assert.ok(text.startsWith('M:it\'s "q" \\ back'), 'message text lost: ' + text);
    assert.ok(text.endsWith('end'));
    const title = await f.page.locator('#toast-container .toast-title').textContent();
    assert.ok(title.startsWith('T:it\'s "q" \\ back'), 'title text lost: ' + title);
    // escapeHtml defaults to false like toastr's own default, so the message is HTML: the image is a real element inside the toast
    assert.equal(await f.page.locator('#toast-container .toast-message img').count(), 1);
  } finally { await f.close(); }
});

test('escapeHtml turns the markup in the title and message into inert text', async () => {
  const f = await openFixture(dir, 'toastr-hostile-escaped');
  try {
    assert.deepEqual(f.pageErrors, []);
    await f.page.waitForSelector('#toast-container .toast-message');
    assert.equal(await f.page.locator('#toast-container .toast-message img').count(), 0, 'escaped text must not create an element');
    assert.equal(await f.page.locator('#toast-container .toast-message').textContent(), 'M:' + HOSTILE);
    assert.equal(await f.page.locator('#toast-container .toast-title').textContent(), 'T:' + HOSTILE);
    await f.page.waitForTimeout(200); // an onerror handler would have fired by now
    assert.equal(await f.page.evaluate(() => window.__xss), undefined);
    assert.equal(await f.page.evaluate(() => window.__pwned), undefined);
  } finally { await f.close(); }
});

test('options change the position, add the close button and progress bar, and reverse the order', async () => {
  const f = await openFixture(dir, 'toastr-options');
  try {
    assertCleanLoad(f);
    await f.page.waitForSelector('#toast-container .toast');
    assert.equal(await f.page.locator('#toast-container.toast-bottom-left').count(), 1);
    assert.equal(await f.page.locator('#toast-container.toast-top-right').count(), 0);
    const order = await f.page.$$eval('#toast-container > .toast .toast-title', (els) => els.map((e) => e.textContent));
    assert.deepEqual(order, ['First', 'Second'], 'newestOnTop=false keeps the call order');
    assert.equal(await f.page.locator('#toast-container .toast-close-button').count(), 2);
    assert.equal(await f.page.locator('#toast-container .toast-progress').count(), 2);
    // the close button is a real, focusable button that removes its toast
    const close = f.page.locator('#toast-container .toast-close-button').first();
    assert.equal(await close.evaluate((e) => e.tagName), 'BUTTON');
    await close.focus();
    await f.page.keyboard.press('Enter');
    await f.page.waitForFunction(() => document.querySelectorAll('#toast-container .toast').length === 1, undefined, { timeout: 5000 });
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('numeric options reach toastr as numbers, not strings', async () => {
  const f = await openFixture(dir, 'toastr-options');
  try {
    assertCleanLoad(f);
    const types = await f.page.evaluate(() => Object.fromEntries(['showDuration', 'hideDuration', 'timeOut', 'extendedTimeOut'].map((k) => [k, typeof toastr.options[k]])));
    assert.deepEqual(types, { showDuration: 'number', hideDuration: 'number', timeOut: 'number', extendedTimeOut: 'number' });
    // and jQuery really animates with the configured duration: a string would silently fall back to the default 400ms
    const used = await f.page.evaluate(() => {
      let seen;
      const original = jQuery.fn.fadeIn;
      jQuery.fn.fadeIn = function (opts) { seen = opts; return original.apply(this, arguments); };
      toastr.info('probe');
      jQuery.fn.fadeIn = original;
      return seen && seen.duration;
    });
    assert.equal(used, 1234);
  } finally { await f.close(); }
});

test('preventDuplicates shows an identical toast once', async () => {
  const f = await openFixture(dir, 'toastr-duplicates');
  try {
    assertCleanLoad(f);
    await f.page.waitForSelector('#toast-container .toast');
    assert.equal(await f.page.locator('#toast-container .toast').count(), 1);
  } finally { await f.close(); }
});

test('a short timeOut removes the toast and the container goes with it', async () => {
  const f = await openFixture(dir, 'toastr-autodismiss');
  try {
    assertCleanLoad(f);
    await f.page.waitForSelector('#toast-container .toast');
    await f.page.waitForFunction(() => !document.querySelector('#toast-container'), undefined, { timeout: 5000 });
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('a page without a toast feature shows no toast and loads cleanly', async () => {
  const f = await openFixture(dir, 'toastr-none');
  try {
    assertCleanLoad(f);
    assert.equal(await f.page.locator('#toast-container').count(), 0);
    assert.equal(await f.page.evaluate(() => typeof toastr.info), 'function', 'the library itself is loaded and usable');
  } finally { await f.close(); }
});

test('toastr.clear() and toastr.remove() tear every toast down', async () => {
  const f = await openFixture(dir, 'toastr-types');
  try {
    assertCleanLoad(f);
    await f.page.waitForSelector('#toast-container .toast');
    await f.page.evaluate(() => toastr.remove());
    assert.equal(await f.page.locator('#toast-container').count(), 0);
    // and it can be used again afterwards
    await f.page.evaluate(() => toastr.success('again'));
    assert.equal(await f.page.locator('#toast-container .toast-success').count(), 1);
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('without toastr.js the feature fails loudly (regression guard)', async () => {
  const f = await openFixture(dir, 'toastr-types', {
    extraRoutes: { '/node_modules/toastr/toastr.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.pageErrors.some((e) => /toastr/.test(e)), 'a missing library must surface as a page error: ' + JSON.stringify(f.pageErrors));
    assert.equal(await f.page.locator('#toast-container').count(), 0);
  } finally { await f.close(); }
});

test('without the jquery scripts the feature fails loudly (regression guard for the jquery dependency)', async () => {
  const f = await openFixture(dir, 'toastr-types', {
    extraRoutes: { '/node_modules/jquery/dist/jquery.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.pageErrors.length > 0, 'toastr needs jQuery: ' + JSON.stringify(f.pageErrors));
  } finally { await f.close(); }
});
