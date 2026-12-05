// src/components/AuthLinkHandler.jsx
import React, { useEffect, useState } from 'react'
import { api } from '../lib/api'

export default function AuthLinkHandler({ onSignIn }) {
  const [notice, setNotice] = useState(null)

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const verifyToken = params.get('verify_token')

    if (verifyToken) {
      api(`/api/auth/verify?token=${verifyToken}`, { auth: false })
        .then(() => {
          setNotice('Your email has been verified successfully! You can now sign in.')
          window.history.replaceState({}, document.title, window.location.pathname)
          if (onSignIn) onSignIn()
        })
        .catch(err => {
          setNotice(`Verification error: ${err.message}`)
        })
    }
  }, [onSignIn])

  if (!notice) return null

  return (
    <div className="bg-neutral-900 border-b border-neutral-800 text-xs text-neutral-300 py-2.5 px-4 text-center">
      {notice}
    </div>
  )
}
