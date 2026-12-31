import { StrictMode, lazy, Suspense } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { AuthProvider } from './context/AuthContext'
import { WishlistProvider } from './context/WishlistContext'
import { CartProvider } from './context/CartContext'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter } from 'react-router-dom'

if (import.meta.env.VITE_SENTRY_DSN) {
  import('@sentry/react').then(Sentry => {
    Sentry.init({
      dsn: import.meta.env.VITE_SENTRY_DSN,
      environment: import.meta.env.MODE,
      tracesSampleRate: 0.2,
    })
  })
}

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 1000 * 60 * 5, // 5 minutes
      retry: 1,
    },
  },
})

const auth0Domain = import.meta.env.VITE_AUTH0_DOMAIN
const auth0ClientId = import.meta.env.VITE_AUTH0_CLIENT_ID
const auth0Audience = import.meta.env.VITE_AUTH0_AUDIENCE || 'https://stylestore-api'

const hasValidAuth0Config = Boolean(
  auth0Domain &&
  auth0ClientId &&
  !auth0Domain.includes('your-tenant') &&
  !auth0ClientId.includes('your-auth0')
)

const LazyAuth0Provider = hasValidAuth0Config
  ? lazy(() =>
      import('@auth0/auth0-react').then(mod => ({
        default: ({ children }) => (
          <mod.Auth0Provider
            domain={auth0Domain}
            clientId={auth0ClientId}
            authorizationParams={{
              redirect_uri: window.location.origin,
              audience: auth0Audience,
            }}
          >
            {children}
          </mod.Auth0Provider>
        ),
      }))
    )
  : null

const appTree = (
  <QueryClientProvider client={queryClient}>
    <AuthProvider>
      <WishlistProvider>
        <CartProvider>
          <App />
        </CartProvider>
      </WishlistProvider>
    </AuthProvider>
  </QueryClientProvider>
)

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      {LazyAuth0Provider ? (
        <Suspense fallback={null}>
          <LazyAuth0Provider>{appTree}</LazyAuth0Provider>
        </Suspense>
      ) : (
        appTree
      )}
    </BrowserRouter>
  </StrictMode>
)
