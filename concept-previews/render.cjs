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
  await new Promise(r => setTimeout(r, 2000));

  const diag = await page.evaluate(() => {
    const out = [];
    document.querySelectorAll('.phone').forEach((ph, i) => {
      const pr = ph.getBoundingClientRect();
      let worst = '';
      ph.querySelectorAll('*').forEach(el => {
        if (el.tagName === 'svg') return;
        const r = el.getBoundingClientRect();
        if (r.height > 0 && r.bottom > pr.bottom + 2) worst = (el.className.baseVal || el.className) + ' +' + Math.round(r.bottom - pr.bottom) + 'px';
      });
      out.push('phone' + i + ' h=' + Math.round(pr.height) + (worst ? ' OVERFLOW ' + worst : ' ok'));
    });
    return out;
  });
  console.log(diag.join('\n'));

  const dir = ws + '/concept-previews';
  const shots = [
    ['theme-sand', 'th01-sand.png'],
    ['theme-porcelain', 'th02-porcelain.png'],
    ['theme-mint', 'th03-mint.png'],
    ['theme-blush', 'th04-blush.png'],
    ['theme-butter', 'th05-butter.png'],
    ['theme-lavender', 'th06-lavender.png'],
    ['theme-sky', 'th07-sky.png'],
    ['theme-peach', 'th08-peach.png'],
    ['theme-sage', 'th09-sage.png'],
    ['theme-papermono', 'th10-papermono.png'],
    ['theme-violet', 'th11-violet.png'],
    ['theme-teal', 'th12-teal.png'],
    ['theme-amber', 'th13-amber.png'],
    ['theme-emerald', 'th14-emerald.png'],
    ['theme-mono', 'th15-mono.png']
  ];
  for (const [cls, file] of shots) {
    const el = await page.$('.' + cls);
    await el.screenshot({ path: dir + '/' + file });
  }
  const nav = await page.$('.mapsec');
  await nav.screenshot({ path: dir + '/cutline-navmap.png' });
  await browser.close();
  console.log('SHOTS DONE');
})().catch(e => { console.error('ERR', e); process.exit(1); });

// trigger: render on push (temp workflow)
