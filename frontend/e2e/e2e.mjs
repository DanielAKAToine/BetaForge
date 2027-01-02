// Walks through the site in a real browser, against `docker compose up` and `npm run dev`.
import assert from 'node:assert/strict';
import { chromium } from 'playwright';

const SITE = process.env.SITE || 'http://localhost:5173';
const MAIL = process.env.MAIL || 'http://localhost:8025/api/v1';
const run = Date.now();
const GAME = `Game ${run}`;
const PNG = Buffer.from(
    'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M/wHwAF/gL+3MxZ5wAAAABJRU5ErkJggg==', 'base64');

async function emailToken(to) {
    for (let i = 0; i < 40; i++) {
        const found = await (await fetch(`${MAIL}/search?query=${encodeURIComponent(`to:${to}`)}`)).json();
        if (found.messages?.length) {
            const message = await (await fetch(`${MAIL}/message/${found.messages[0].ID}`)).json();
            return message.Text.match(/token=([\w-]+)/)[1];
        }
        await new Promise(resolve => setTimeout(resolve, 500));
    }
    throw new Error(`No email for ${to}`);
}

async function signUp(browser, type) {
    const context = await browser.newContext({ viewport: { width: 1280, height: 900 } });
    const page = await context.newPage();
    page.setDefaultTimeout(15000);
    const email = `${type}-${run}@example.com`;

    await page.goto(`${SITE}/register`);
    await page.getByPlaceholder('Enter your first name').fill('Test');
    await page.getByPlaceholder('Enter your last name').fill(type);
    await page.getByPlaceholder('example@mail.com').fill(email);
    await page.getByPlaceholder('Minimum 8 characters').fill('Secret123');
    await page.getByPlaceholder('Re-enter your password').fill('Secret123');
    await page.locator('input[type=date]').fill('1990-01-01');
    await page.locator('select').first().selectOption(type);
    await page.getByRole('button', { name: /Register Account/ }).click();
    await page.waitForURL('**/login');

    await page.goto(`${SITE}/verify-email?token=${await emailToken(email)}`);
    await page.getByRole('button', { name: 'Confirm Email' }).click();
    await page.getByText(/confirmed|verified/i).first().waitFor();

    await page.goto(`${SITE}/login`);
    await page.getByPlaceholder('Enter your email').fill(email);
    await page.getByPlaceholder('Enter your password').fill('Secret123');
    await page.getByRole('button', { name: 'Sign In' }).click();
    await page.waitForURL(`${SITE}/`);
    return { page, email };
}

const browser = await chromium.launch();
const errors = [];
try {
    const developer = await signUp(browser, 'developer');
    const player = await signUp(browser, 'player');
    for (const { page } of [developer, player]) page.on('pageerror', error => errors.push(error.message));
    const dev = developer.page;
    const tester = player.page;

    // Publish a project
    await dev.goto(`${SITE}/profile`);
    await dev.getByRole('button', { name: /Create New Project/ }).click();
    await dev.getByPlaceholder('e.g. SuperCars Extreme Racing').fill(GAME);
    await dev.locator('form select').selectOption('PC');
    await dev.getByPlaceholder(/One key per line/).fill(`E2E-${run}`);
    await dev.getByPlaceholder(/GTX 1060/).fill('Any PC');
    await dev.getByPlaceholder(/Gift Card/).fill('A skin');
    await dev.locator('form input[type=date]').fill('2035-01-01');
    await dev.getByPlaceholder(/what the game is about/).fill('A game about falling blocks.');
    await dev.getByLabel(/Screenshots/).setInputFiles({ name: 'shot.png', mimeType: 'image/png', buffer: PNG });
    // A double click must publish once: a second copy would hand out the same keys again.
    await dev.getByRole('button', { name: 'Create', exact: true }).dblclick();
    await dev.getByRole('heading', { name: GAME }).first().waitFor();
    await dev.waitForTimeout(1500);
    assert.equal(await dev.getByRole('heading', { name: GAME }).count(), 1);

    // Apply
    await tester.goto(`${SITE}/explore`);
    await tester.getByLabel('Search projects').fill('nothing like this');
    await tester.getByText('No projects match your search.').waitFor();
    await tester.getByLabel('Search projects').fill(GAME);
    const card = tester.locator('div[class*=projectCard]', { hasText: GAME });
    await card.getByAltText(`${GAME} screenshot`).waitFor();
    await card.getByRole('link', { name: 'View details' }).click();

    // The project has its own page, with the description and the screenshot really loading
    await tester.getByRole('heading', { name: GAME }).waitFor();
    await tester.getByText('A game about falling blocks.').waitFor();
    const shot = tester.getByAltText(`${GAME} screenshot 1`);
    await shot.waitFor();
    await tester.waitForFunction(() => [...document.images].some(i => i.alt.endsWith('screenshot 1') && i.naturalWidth === 1));
    await tester.getByRole('button', { name: /Apply for Playtest/ }).click();
    await tester.locator('#motivation').fill('I love testing.');
    await tester.getByRole('button', { name: /Submit Application/ }).click();
    await tester.getByText(`Application sent for ${GAME}`).waitFor();

    // Approve, and the tester sees the same key
    await dev.goto(`${SITE}/applications`);
    await dev.getByRole('button', { name: /Approve/ }).click();
    const key = await dev.locator('code').innerText();
    assert.equal(key, `E2E-${run}`);
    await tester.goto(`${SITE}/myapplications`);
    assert.equal(await tester.locator('code').innerText(), key);

    // A closed project leaves the list; one with testers cannot be deleted
    await dev.goto(`${SITE}/profile`);
    await dev.getByRole('button', { name: 'Close', exact: true }).click();
    await dev.getByText('Closed', { exact: true }).waitFor();
    await tester.goto(`${SITE}/explore`);
    await tester.getByText('Discover upcoming games').waitFor();
    assert.equal(await tester.getByRole('heading', { name: GAME }).count(), 0);
    dev.on('dialog', dialog => dialog.accept());
    await dev.getByRole('button', { name: 'Delete', exact: true }).click();
    await dev.getByText('Close it instead').waitFor();
    await dev.getByRole('button', { name: 'Reopen', exact: true }).click();
    await dev.getByRole('button', { name: 'Close', exact: true }).waitFor();

    // On a phone the menu is behind a button, and closes after choosing a page
    await tester.setViewportSize({ width: 390, height: 844 });
    await tester.goto(`${SITE}/`);
    const explore = tester.getByRole('link', { name: 'Available Projects' });
    const menu = tester.getByRole('button', { name: 'Menu' });
    await menu.waitFor();
    assert.equal(await explore.isVisible(), false);
    await menu.click();
    await explore.click();
    await tester.waitForURL('**/explore');
    assert.equal(await explore.isVisible(), false);

    assert.deepEqual(errors, []);
    console.log('Browser test passed.');
} finally {
    await browser.close();
}
