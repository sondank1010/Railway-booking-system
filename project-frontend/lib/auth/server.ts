import 'server-only'

import { cookies } from 'next/headers'
import type { AppUser, AuthSession } from './types'

const ACCESS_COOKIE = 'railgo_access'
const REFRESH_COOKIE = 'railgo_refresh'
const REMEMBER_COOKIE = 'railgo_remember'
const REMEMBER_SECONDS = 60 * 60 * 24 * 30

interface Tokens {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

export class BackendError extends Error {
  constructor(public status: number, public code: string, public details?: { message?: string; violations?: { field: string; message: string }[] }) {
    super(code)
  }
}

// Only Spring Boot knows the auth provider credentials and business rules.
export async function backend<T>(path: string, init: RequestInit = {}): Promise<T> {
  const baseUrl = (process.env.BACKEND_API_URL ?? 'http://localhost:8080').replace(/\/+$/, '')
  let response: Response
  try {
    response = await fetch(`${baseUrl}/api/v1${path}`, {
      ...init,
      headers: { 'Content-Type': 'application/json', ...init.headers },
      cache: 'no-store',
      signal: AbortSignal.timeout(15_000),
      redirect: 'error',
    })
  } catch {
    throw new BackendError(503, 'BACKEND_UNAVAILABLE')
  }
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    throw new BackendError(response.status, error?.code ?? 'REQUEST_FAILED', { message: error?.message, violations: error?.violations })
  }
  if (response.status === 204) return undefined as T
  try {
    return await response.json() as T
  } catch {
    throw new BackendError(502, 'INVALID_BACKEND_RESPONSE')
  }
}

async function saveTokens(tokens: Tokens, remember: boolean) {
  if (typeof tokens?.accessToken !== 'string' || !tokens.accessToken
    || typeof tokens.refreshToken !== 'string' || !tokens.refreshToken
    || !Number.isFinite(tokens.expiresIn) || tokens.expiresIn <= 0
    || typeof tokens.tokenType !== 'string' || tokens.tokenType.toLowerCase() !== 'bearer') {
    throw new BackendError(502, 'INVALID_AUTH_RESPONSE')
  }
  const store = await cookies()
  const options = {
    httpOnly: true,
    secure: process.env.NODE_ENV === 'production',
    sameSite: 'lax' as const,
    path: '/',
  }
  store.set(ACCESS_COOKIE, tokens.accessToken, {
    ...options,
    ...(remember ? { maxAge: tokens.expiresIn } : {}),
  })
  store.set(REFRESH_COOKIE, tokens.refreshToken, {
    ...options,
    ...(remember ? { maxAge: REMEMBER_SECONDS } : {}),
  })
  store.set(REMEMBER_COOKIE, remember ? '1' : '0', {
    ...options,
    ...(remember ? { maxAge: REMEMBER_SECONDS } : {}),
  })
}

export async function clearSession() {
  const store = await cookies()
  for (const name of [ACCESS_COOKIE, REFRESH_COOKIE, REMEMBER_COOKIE]) {
    store.delete(name)
  }
}

export async function login(email: string, password: string, remember: boolean) {
  const tokens = await backend<Tokens>('/auth/login', {
    method: 'POST', body: JSON.stringify({ email, password }),
  })
  await saveTokens(tokens, remember)
  return readSession()
}

// Share a refresh in flight within this process; never cache session responses.
const pendingRefreshes = new Map<string, Promise<Tokens>>()

async function refreshAccessToken() {
  const store = await cookies()
  const refreshToken = store.get(REFRESH_COOKIE)?.value
  if (!refreshToken) throw new BackendError(401, 'INVALID_SESSION')
  let pending = pendingRefreshes.get(refreshToken)
  if (!pending) {
    pending = backend<Tokens>('/auth/refresh', {
      method: 'POST', body: JSON.stringify({ refreshToken }),
    })
    pendingRefreshes.set(refreshToken, pending)
  }
  try {
    const tokens = await pending
    await saveTokens(tokens, store.get(REMEMBER_COOKIE)?.value === '1')
    return tokens.accessToken
  } finally {
    if (pendingRefreshes.get(refreshToken) === pending) pendingRefreshes.delete(refreshToken)
  }
}

export async function authenticatedBackend<T>(path: string, init: RequestInit = {}) {
  const store = await cookies()
  let accessToken = store.get(ACCESS_COOKIE)?.value
  if (!accessToken) accessToken = await refreshAccessToken()
  const send = (token: string) => backend<T>(path, {
    ...init, headers: { ...init.headers, Authorization: `Bearer ${token}` },
  })
  try {
    return await send(accessToken)
  } catch (error) {
    if (!(error instanceof BackendError) || error.status !== 401) throw error
    return send(await refreshAccessToken())
  }
}

export async function readSession(): Promise<AuthSession> {
  const store = await cookies()
  if (!store.has(ACCESS_COOKIE) && !store.has(REFRESH_COOKIE)) {
    return { status: 'guest', user: null }
  }
  try {
    const user = await authenticatedBackend<AppUser>('/me')
    return { status: 'authenticated', user }
  } catch (error) {
    if (error instanceof BackendError && error.code === 'PROFILE_NOT_FOUND') {
      return { status: 'profile-required', user: null }
    }
    throw error
  }
}

export async function logout() {
  try {
    const store = await cookies()
    if (store.has(ACCESS_COOKIE) || store.has(REFRESH_COOKIE)) {
      await authenticatedBackend<void>('/auth/logout', { method: 'POST' })
    }
  } catch (error) {
    // An already expired session is also safe to remove locally.
    if (!(error instanceof BackendError) || error.status !== 401) throw error
  } finally {
    await clearSession()
  }
}
