// Temporary renderer: screenshots the concept gallery with the runner's Chrome.
// puppeteer-core is installed by the workflow into /tmp/shot.
const puppeteer = require('/tmp/shot/node_modules/puppeteer-core');
(async () => {
  const browser = await puppeteer.launch({
    executablePath: process.env.CHROME_PATH || '/usr/bin/google-chrome',
    headless: true,
    args: ['--no-sandbox', '--disable-gpu', '--hide-scrollbars', '--force-color-profile=srgb']
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 1500, height: 1100, deviceScaleFactor: 1.5 });
  const ws = process.env.GITHUB_WORKSPACE || '/home/user/Cut-Lines';
  await page.goto('file://' + ws + '/cutline-concept-gallery.html', { waitUntil: 'networkidle2', timeout: 90000 });
  await new Promise(r => setTimeout(r, 1800));

  const diag = await page.evaluate(() => {
    const out = [];
    document.querySelectorAll('.phone').forEach((ph, i) => {
      const pr = ph.getBoundingClientRect();
      let worst = '';
      ph.querySelectorAll('*').forEach(el => {
        if (el.className && el.className.baseVal !== undefined && el.tagName === 'svg') return;
        const r = el.getBoundingClientRect();
        if (r.height > 0 && r.bottom > pr.bottom + 2) worst = (el.className.baseVal || el.className) + ' +' + Math.round(r.bottom - pr.bottom) + 'px';
      });
      out.push('phone' + i + ' h=' + Math.round(pr.height) + (worst ? ' OVERFLOW ' + worst : ' ok'));
    });
    return out;
  });
  console.log(diag.join('\n'));

  const dir = ws + '/concept-previews';
  await page.screenshot({ path: dir + '/cutline-concepts-full.png', fullPage: true });
  for (const cls of ['concept-a', 'concept-b', 'concept-c', 'concept-d']) {
    const el = await page.$('.' + cls);
    await el.screenshot({ path: dir + '/' + cls + '.png' });
  }
  const nav = await page.$('.mapsec');
  await nav.screenshot({ path: dir + '/cutline-navmap.png' });
  await browser.close();
  console.log('SHOTS DONE');
})().catch(e => { console.error('ERR', e); process.exit(1); });

// trigger: render on push (temp workflow)
