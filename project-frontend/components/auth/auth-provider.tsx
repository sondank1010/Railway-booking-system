'use client'

import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { AuthError, authRequest, errorMessage } from '@/lib/auth/client'
import { GUEST_SESSION, type AuthSession, type ProfileInput } from '@/lib/auth/types'

interface AuthContextValue {
  session: AuthSession | null
  error: string | null
  reload: () => Promise<void>
  signIn: (email: string, password: string, remember: boolean) => Promise<AuthSession>
  createProfile: (input: ProfileInput) => Promise<void>
  signOut: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)
let pendingSession: Promise<AuthSession> | null = null

function loadSession() {
  if (!pendingSession) {
    const request = authRequest<AuthSession>('session').finally(() => {
      if (pendingSession === request) pendingSession = null
    })
    pendingSession = request
  }
  return pendingSession
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(null)
  const [error, setError] = useState<string | null>(null)
  const revision = useRef(0)

  const reload = useCallback(async () => {
    const startedAt = revision.current
    try {
      const next = await loadSession()
      if (startedAt === revision.current) {
        setSession(next)
        setError(null)
      }
    } catch (error) {
      if (startedAt === revision.current) setError(errorMessage(error))
    }
  }, [])

  useEffect(() => {
    let active = true
    const startedAt = revision.current
    loadSession().then((session) => {
      if (active && startedAt === revision.current) setSession(session)
    }).catch((error) => {
      if (active && startedAt === revision.current) setError(errorMessage(error))
    })
    const onFocus = () => { void reload() }
    window.addEventListener('focus', onFocus)
    return () => {
      active = false
      window.removeEventListener('focus', onFocus)
    }
  }, [reload])

  async function signIn(email: string, password: string, remember: boolean) {
    revision.current++
    try {
      const next = await authRequest<AuthSession>('login', { email, password, remember })
      setSession(next)
      setError(null)
      return next
    } finally {
      revision.current++
      pendingSession = null
    }
  }

  async function createProfile(input: ProfileInput) {
    revision.current++
    try {
      setSession(await authRequest<AuthSession>('profile', input))
      setError(null)
    } catch (error) {
      if (error instanceof AuthError && error.status === 401) setSession(GUEST_SESSION)
      throw error
    } finally {
      revision.current++
      pendingSession = null
    }
  }

  async function signOut() {
    revision.current++
    try {
      await authRequest('logout', {})
      setSession(GUEST_SESSION)
      setError(null)
    } catch (error) {
      // A server error still clears local cookies; a network failure might not.
      if (error instanceof AuthError && error.status >= 500) setSession(GUEST_SESSION)
      throw error
    } finally {
      revision.current++
      pendingSession = null
    }
  }

  return (
    <AuthContext.Provider value={{ session, error, reload, signIn, createProfile, signOut }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within AuthProvider')
  return context
}
