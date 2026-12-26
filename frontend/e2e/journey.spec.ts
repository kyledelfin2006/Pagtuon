import AxeBuilder from '@axe-core/playwright'
import { expect, type Page, test } from '@playwright/test'

/** Presses Tab until the wanted element has focus, as someone without a mouse would. */
async function tabTo(page: Page, role: Parameters<Page['getByRole']>[0], name: string | RegExp) {
  // The first one, because the landing page repeats its main link at the end.
  const target = page.getByRole(role, { name }).first()
  await expect(target).toBeVisible()
  for (let i = 0; i < 40; i++) {
    if (await target.evaluate((element) => element === document.activeElement)) return
    await page.keyboard.press('Tab')
  }
  throw new Error(`Tab never reached ${role} ${name}`)
}

async function press(page: Page, role: 'button' | 'link', name: string | RegExp) {
  await tabTo(page, role, name)
  await page.keyboard.press('Enter')
}

/** Tab enters a radio group at its first option. The arrow keys move from there. */
async function pick(page: Page, first: string | RegExp, stepsDown: number) {
  await tabTo(page, 'radio', first)
  await page.keyboard.press('Space')
  for (let i = 0; i < stepsDown; i++) await page.keyboard.press('ArrowDown')
}

async function expectAccessible(page: Page) {
  const { violations } = await new AxeBuilder({ page }).analyze()
  expect(violations.map((violation) => `${violation.id}: ${violation.nodes[0]?.html}`)).toEqual([])
}

async function register(page: Page) {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Train for the job, not just the exam.' })).toBeVisible()
  await expectAccessible(page)
  await press(page, 'link', 'Start learning')
  await expect(page).toHaveURL(/\/register$/)
  await expectAccessible(page)
  await tabTo(page, 'textbox', 'Name')
  await page.keyboard.type('<script>alert(1)</script>')
  await page.keyboard.press('Tab')
  await page.keyboard.type(`e2e-${crypto.randomUUID()}@example.com`)
  await page.keyboard.press('Tab')
  await page.keyboard.type('correct horse')
  await page.keyboard.press('Enter')
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()
}

test('a new user finishes scenario 001 with the keyboard, three hints and 50 XP', async ({ page }) => {
  const problems: string[] = []
  page.on('pageerror', (error) => problems.push(error.message))
  page.on('console', (message) => {
    // The first visit is signed out, so its 401 responses are expected.
    if (message.type() === 'error' && !message.text().includes('401')) problems.push(message.text())
  })
  page.on('dialog', (dialog) => problems.push(`dialog: ${dialog.message()}`))

  await register(page)
  await expectAccessible(page)
  await press(page, 'link', /Something went wrong/)

  await expect(page.getByRole('log', { name: 'Messages in Something went wrong' })).toContainText(
    'Check the logs before you touch anything.',
  )
  await press(page, 'button', 'How this works')
  await expect(page.getByRole('dialog', { name: 'How this works' })).toBeVisible()
  await expectAccessible(page)
  await page.keyboard.press('Escape')
  await expect(page.getByRole('dialog')).toHaveCount(0)
  await expect(page.getByRole('button', { name: 'How this works' })).toBeFocused()
  await expectAccessible(page)

  await pick(page, 'The server is down', 0)
  await press(page, 'button', 'Submit answer')
  await expect(page.getByText('The server received the request and replied.')).toBeVisible()
  await pick(page, 'The server is down', 1)
  await press(page, 'button', 'Submit answer')
  await page.getByRole('button', { name: 'Continue' }).waitFor()
  await page.keyboard.press('Enter') // Continue has focus already.

  await expect(page.getByRole('heading', { name: 'HTTP status codes' })).toBeVisible()
  await expectAccessible(page)
  const questions = page.getByRole('region', { name: 'Your task' }).getByRole('group')
  await questions.nth(0).getByRole('radio', { name: '2xx' }).focus()
  await page.keyboard.press('Space')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Tab')
  await page.keyboard.press('Space')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Tab')
  await page.keyboard.press('Space')
  await press(page, 'button', 'Check answers')
  await page.getByRole('button', { name: 'Continue' }).waitFor()
  await expectAccessible(page)
  await page.keyboard.press('Enter')

  await pick(page, 'Line 1: try {', 3)
  await expectAccessible(page)
  await press(page, 'button', 'Submit answer')
  await page.getByRole('button', { name: 'Continue' }).waitFor()
  await page.keyboard.press('Enter')

  await expect(page.getByText('What should the API return for a low balance?')).toBeVisible()
  for (const cost of [10, 15, 25]) {
    await press(page, 'button', new RegExp(`Ask Kuya Migs for a hint Costs ${cost} XP`))
  }
  await expect(page.getByRole('log', { name: 'Messages in Kuya Migs' })).toContainText('Which status fits?')
  await expect(page.getByRole('button', { name: /for a hint/ })).toHaveCount(0)
  await expectAccessible(page)

  await pick(page, '200 with an error message', 1)
  await press(page, 'button', 'Submit answer')
  await page.getByRole('button', { name: 'Continue' }).waitFor()
  await page.keyboard.press('Enter')
  await pick(page, 'InsufficientBalanceException in PaymentService, line 42', 2)
  await press(page, 'button', 'Submit answer')
  await page.getByRole('button', { name: 'Continue' }).waitFor()
  await page.keyboard.press('Enter')
  await pick(page, 'Return 422, as for a low balance', 2)
  await press(page, 'button', 'Submit answer')
  await page.getByRole('button', { name: 'Continue' }).waitFor()
  await page.keyboard.press('Enter')
  await pick(page, '500, because the payment failed', 1)
  await press(page, 'button', 'Submit answer')

  await expect(page.getByRole('heading', { name: 'Scenario complete. You earned 50 XP.' })).toBeVisible()
  await expectAccessible(page)
  await press(page, 'link', 'See your progress')
  await expect(page.getByText('Can return useful API errors')).toBeVisible()
  await expect(page.getByText('250 XP to level 2')).toBeVisible()
  await expectAccessible(page)

  await press(page, 'link', 'Your profile')
  await expect(page.getByText('250 XP to level 2')).toBeVisible()
  await expectAccessible(page)

  await press(page, 'button', 'Log out')
  await expect(page).toHaveURL(/\/login$/)
  await page.goto('/progress')
  await expect(page).toHaveURL(/\/login$/)

  expect(problems).toEqual([])
})

test('the policy header is set and stops injected scripts', async ({ page }) => {
  const response = await page.goto('/login')
  const policy = response!.headers()['content-security-policy']!
  expect(policy).toContain("script-src 'self'")
  expect(policy).not.toContain('unsafe')

  const ran = await page.evaluate(async () => {
    const script = document.createElement('script')
    script.textContent = 'window.injected = true'
    document.body.append(script)
    return 'injected' in window
  })
  expect(ran).toBe(false)
})

test('the scenario fits a phone in one column', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 640 })
  await register(page)
  await expect(page.getByRole('link', { name: /^Start/ })).toBeInViewport({ ratio: 1 })
  await expectAccessible(page)
  await press(page, 'link', /Something went wrong/)

  const fits = async () => {
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    )
    expect(overflow).toBe(0)
    await expectAccessible(page)
  }
  const question = page.getByText('What is the actual problem?')

  // The story comes first, with the way to the task in sight.
  await expect(page.getByRole('log')).toBeVisible()
  await expect(question).toBeHidden()
  await expect(page.getByRole('button', { name: 'Go to the task' })).toBeInViewport({ ratio: 1 })
  await fits()
  await press(page, 'button', 'Evidence')
  await expect(page.getByText('InsufficientBalanceException').first()).toBeVisible()
  await fits()
  await press(page, 'button', 'Go to the task')
  await expect(question).toBeInViewport()
  await expect(page.getByRole('button', { name: 'Submit answer' })).toBeInViewport({ ratio: 1 })
  await fits()

  await pick(page, 'The server is down', 0)
  await press(page, 'button', 'Submit answer')
  await expect(page.getByText('The server received the request and replied.')).toBeInViewport()

  await press(page, 'link', 'Dashboard')
  await press(page, 'link', 'Lessons')
  await expect(page.getByText('0 of 4 passed')).toBeVisible()
  await fits()
  await press(page, 'link', 'HTTP status codes')
  await expect(page.getByRole('heading', { name: 'The essentials' })).toBeVisible()
  await expect(page.getByText('Received, still working.')).toBeHidden()
  await page.locator('summary', { hasText: 'The five classes' }).focus()
  await page.keyboard.press('Enter')
  await expect(page.getByText('Received, still working.')).toBeVisible()
  await fits()
})

for (const [width, height] of [
  [1366, 768],
  [360, 640],
] as const) {
  test(`a visitor sees how to start without scrolling at ${width}x${height}`, async ({ page }) => {
    await page.setViewportSize({ width, height })
    await page.goto('/')

    await expect(page.getByRole('link', { name: 'Start learning' }).first()).toBeInViewport({ ratio: 1 })
    await expect(page.getByRole('link', { name: 'Log in' })).toBeInViewport({ ratio: 1 })
    await expect(page.getByRole('link', { name: 'Create account' })).toBeInViewport({ ratio: 1 })
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    )
    expect(overflow).toBe(0)
    await page.getByRole('button', { name: 'The server is down' }).click()
    await expectAccessible(page)

    await press(page, 'button', /An expected case/)
    await press(page, 'button', 'Next question')
    await expect(page.getByRole('heading', { name: 'Which line hides the real reason?' })).toBeFocused()
    await pick(page, 'Line 1: try {', 3)
    await press(page, 'button', 'Submit answer')
    await expectAccessible(page)
    await press(page, 'button', 'See what changes for Aling Nena')
    await expect(page.getByRole('link', { name: 'Create an account to finish the scenario' })).toBeVisible()
    await expectAccessible(page)
  })
}

test('the account forms fit a small phone and explain what is wrong', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 640 })
  await page.goto('/register')
  await expect(page.getByRole('button', { name: 'Create account' })).toBeInViewport({ ratio: 1 })

  await press(page, 'button', 'Create account')
  await expect(page.getByText('Enter your email.')).toBeVisible()
  await expect(page.getByRole('textbox', { name: 'Name' })).toBeFocused()
  await expectAccessible(page)

  await press(page, 'link', 'Log in')
  await expect(page.getByRole('button', { name: 'Log in' })).toBeInViewport({ ratio: 1 })
  await page.getByLabel('Email').fill('nobody@example.com')
  await page.getByRole('textbox', { name: 'Password' }).fill('not the password')
  await press(page, 'button', 'Show password')
  await expect(page.getByRole('textbox', { name: 'Password' })).toHaveAttribute('type', 'text')
  await press(page, 'button', 'Log in')
  await expect(page.getByText('Wrong email or password.')).toBeVisible()
  const overflow = await page.evaluate(
    () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
  )
  expect(overflow).toBe(0)
  await expectAccessible(page)
})

test('the dark theme is readable and remembered', async ({ page }, testInfo) => {
  await page.emulateMedia({ colorScheme: 'dark' })
  const dark = page.locator('html[data-theme="dark"]')
  const check = async (name: string) => {
    await expect(dark).toHaveCount(1)
    await expect(page.getByRole('status').filter({ hasText: 'Loading' })).toHaveCount(0)
    await page.screenshot({ path: testInfo.outputPath(`${name}.png`), fullPage: true })
    await expectAccessible(page)
  }

  await page.goto('/')
  await check('landing')
  await page.goto('/login')
  await check('login')
  await register(page)
  await check('dashboard')
  await press(page, 'link', /Something went wrong/)
  await expect(page.getByRole('log').first()).toBeVisible()
  await check('scenario')
  await page.goto('/lessons')
  await expect(page.getByText('0 of 4 passed')).toBeVisible()
  await check('lessons')
  await press(page, 'link', 'HTTP status codes')
  await expect(page.getByRole('heading', { name: 'The essentials' })).toBeVisible()
  await check('lesson')
  await page.goto('/progress')
  await expect(page.getByText('to level 2')).toBeVisible()
  await check('progress')
  await page.goto('/profile')
  await expect(page.getByText('to level 2')).toBeVisible()
  await check('profile')

  await page.setViewportSize({ width: 360, height: 640 })
  await check('profile-phone')
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
  expect(overflow).toBe(0)

  await press(page, 'button', 'Dark theme')
  await page.reload()
  await expect(page.locator('html[data-theme="light"]')).toHaveCount(1)
})

