import { describe, it, expect, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import {
  TermsPage,
  PrivacyPolicyPage,
  ShippingReturnsPage,
  ContactPage,
  FaqPage,
  NotFoundPage,
} from '../../components/PolicyPages'
import CookieConsentBanner from '../../components/CookieConsentBanner'

describe('PolicyPages & NotFoundPage', () => {
  it('renders breadcrumbs and content for all policy pages', () => {
    const pages = [
      { Component: TermsPage, heading: /terms of service/i },
      { Component: PrivacyPolicyPage, heading: /privacy policy/i },
      { Component: ShippingReturnsPage, heading: /shipping & returns/i },
      { Component: ContactPage, heading: /contact & grievance officer/i },
      { Component: FaqPage, heading: /frequently asked questions/i },
    ]
    for (const { Component, heading } of pages) {
      const { unmount } = render(
        <MemoryRouter>
          <Component />
        </MemoryRouter>
      )
      expect(screen.getByRole('navigation', { name: /breadcrumb/i })).toBeInTheDocument()
      expect(screen.getByRole('heading', { level: 1, name: heading })).toBeInTheDocument()
      unmount()
    }
  })

  it('renders 404 NotFoundPage with return link', () => {
    render(
      <MemoryRouter>
        <NotFoundPage />
      </MemoryRouter>
    )
    expect(screen.getByText(/error 404/i)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /back to storefront/i })).toHaveAttribute('href', '/')
  })
})

describe('CookieConsentBanner', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('shows banner when consent is not stored and persists acceptance', async () => {
    render(
      <MemoryRouter>
        <CookieConsentBanner />
      </MemoryRouter>
    )
    expect(screen.getByLabelText(/cookie and privacy consent/i)).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: /accept all/i }))
    expect(screen.queryByLabelText(/cookie and privacy consent/i)).not.toBeInTheDocument()
    expect(JSON.parse(localStorage.getItem('stylestore_cookie_consent'))).toMatchObject({
      essential: true,
      analytics: true,
    })
  })
})
