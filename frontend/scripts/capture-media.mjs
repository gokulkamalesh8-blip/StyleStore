import { chromium } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'
import { execFileSync } from 'node:child_process'

const rootDir = path.resolve(process.cwd(), '..')
const screenshotsDir = path.join(rootDir, 'docs', 'screenshots')
const demoDir = path.join(rootDir, 'docs', 'demo')
fs.mkdirSync(screenshotsDir, { recursive: true })
fs.mkdirSync(demoDir, { recursive: true })

async function run() {
  const browser = await chromium.launch({ headless: true })
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    recordVideo: {
      dir: demoDir,
      size: { width: 1280, height: 720 },
    },
  })

  const page = await context.newPage()
  const video = page.video()

  // 1. Landing Hero
  await page.goto('http://localhost:5173/', { waitUntil: 'networkidle' })
  await page.waitForTimeout(1500)
  await page.screenshot({ path: path.join(screenshotsDir, '01-hero.png') })

  // Dismiss cookie banner cleanly if visible
  const acceptCookies = page.getByRole('button', { name: /accept all/i })
  if (await acceptCookies.isVisible().catch(() => false)) {
    await acceptCookies.click()
    await page.waitForTimeout(500)
  }

  // 2. Smooth scroll to Product Catalog
  const catalogHeading = page.getByText('Curated Fashion Archive')
  await catalogHeading.scrollIntoViewIfNeeded()
  await page.waitForTimeout(1800)
  await page.screenshot({ path: path.join(screenshotsDir, '02-catalog.png') })

  // 3. Open Product Details Modal + check PIN delivery estimate
  await page.getByRole('button', { name: /select/i }).first().click()
  await page.waitForSelector('[role="dialog"]', { timeout: 6000 })
  await page.waitForTimeout(1200)

  const pinInput = page.locator('#detail-pin')
  if (await pinInput.isVisible().catch(() => false)) {
    await pinInput.fill('400001')
    await page.getByRole('button', { name: /^check$/i }).click()
    await page.waitForTimeout(1000)
  }
  await page.screenshot({ path: path.join(screenshotsDir, '03-product-modal.png') })

  // 4. Add to Bag -> CartDrawer -> Checkout -> Apply Coupon ATELIER10
  await page.getByRole('button', { name: /add to bag/i }).click()
  await page.waitForTimeout(1200)
  await page.getByRole('button', { name: /proceed to checkout/i }).click()
  await page.waitForTimeout(1000)

  await page.locator('#checkout-name').fill('Aarav Mehta')
  await page.locator('#checkout-phone').fill('9876543210')
  await page.locator('#checkout-guest-email').fill('aarav@stylestore.test').catch(() => {})
  await page.locator('#checkout-pin').fill('400001')
  await page.getByRole('button', { name: /check pin/i }).click()
  await page.waitForTimeout(600)
  await page.locator('#checkout-address').fill('42 Ballard Estate, Fort, Mumbai, Maharashtra 400001')
  await page.locator('#checkout-coupon').fill('ATELIER10')
  await page.getByRole('button', { name: /^apply$/i }).click()
  await page.waitForTimeout(1200)
  await page.screenshot({ path: path.join(screenshotsDir, '04-checkout-coupon.png') })

  // 5. Submit Guest Checkout -> Payment Modal
  await page.getByRole('button', { name: /proceed to payment step/i }).click()
  await page.waitForTimeout(1500)

  // 6. Visit Privacy Policy page
  await page.goto('http://localhost:5173/privacy', { waitUntil: 'networkidle' })
  await page.waitForTimeout(1200)

  await context.close()
  await browser.close()

  const rawWebm = await video.path()
  const finalWebm = path.join(demoDir, 'stylestore-demo.webm')
  if (rawWebm !== finalWebm) {
    fs.renameSync(rawWebm, finalWebm)
  }
  console.log('Saved WebM demo:', finalWebm)
}

run().catch(err => {
  console.error(err)
  process.exit(1)
})
