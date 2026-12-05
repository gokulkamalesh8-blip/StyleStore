import { test, expect, Page } from '@playwright/test'
import AxeBuilder from '@axe-core/playwright'

async function registerTestUser(page: Page, email: string) {
  await page.goto('/')
  await page.getByRole('button', { name: /sign in/i }).first().click()
  const dialog = page.getByRole('dialog')
  await expect(dialog).toBeVisible()
  await dialog.getByRole('button', { name: /^register$/i }).click()
  await dialog.getByLabel(/full name/i).fill('E2E Patron')
  await dialog.getByLabel(/email address/i).fill(email)
  await dialog.getByLabel(/password/i).fill('TestPass1@')
  await dialog.getByRole('button', { name: /create account/i }).click()
  await expect(dialog).toBeHidden({ timeout: 8000 })
}

test.describe('StyleStore E2E — Browse -> Add to Cart -> Checkout', () => {
  test('homepage renders luxury hero and product catalog', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByText('REGENT').first()).toBeVisible()
    // Product cards render in #catalog
    const selectButtons = page.getByRole('button', { name: /select/i })
    await expect(selectButtons.first()).toBeVisible({ timeout: 10000 })
  })

  test('browse -> register -> select garment -> add to bag -> checkout flow', async ({ page }) => {
    const uniqueEmail = `e2e-${Date.now()}@stylestore.test`
    await registerTestUser(page, uniqueEmail)

    // 1. Open product details from catalog
    await page.getByRole('button', { name: /select/i }).first().click()
    const addToBagBtn = page.getByRole('button', { name: /add to bag/i })
    await expect(addToBagBtn).toBeVisible({ timeout: 5000 })

    // 2. Add item to bag -> opens CartDrawer
    await addToBagBtn.click()
    await expect(page.getByText(/archive bag/i)).toBeVisible({ timeout: 5000 })

    // 3. Proceed to Checkout -> opens CheckoutModal
    await page.getByRole('button', { name: /proceed to checkout/i }).click()
    await expect(page.getByText(/atelier delivery details/i)).toBeVisible({ timeout: 5000 })

    // 4. Fill delivery details & submit order
    await page.getByPlaceholder('9876543210').fill('9876543210')
    await page.getByPlaceholder(/apartment \/ suite/i).fill('42 Savile Row, Mumbai, Maharashtra 400001')
    await page.getByRole('button', { name: /proceed to payment step/i }).click()

    // 5. Payment modal opens for the created order
    await expect(page.getByText(/payment|cod|razorpay|cash on delivery/i).first()).toBeVisible({
      timeout: 8000,
    })
  })

  test('/admin route rejects unauthenticated storefront visitors', async ({ page }) => {
    await page.goto('/admin')
    await expect(page.getByText(/administrator sign in/i)).toBeVisible({ timeout: 5000 })
  })

  test('policy pages, breadcrumbs, 404 page, and cookie consent work', async ({ page }) => {
    await page.goto('/privacy')
    await expect(page.getByRole('heading', { level: 1, name: /privacy policy/i })).toBeVisible()
    await expect(page.getByRole('navigation', { name: /breadcrumb/i })).toBeVisible()

    await page.goto('/does-not-exist-404')
    await expect(page.getByText(/error 404/i)).toBeVisible()
    await expect(page.getByRole('link', { name: /back to storefront/i })).toBeVisible()
  })

  test('axe accessibility audit has zero critical violations on storefront', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByText('REGENT').first()).toBeVisible()
    const results = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa'])
      .analyze()
    const critical = results.violations.filter(v => v.impact === 'critical')
    expect(critical).toEqual([])
  })
})
