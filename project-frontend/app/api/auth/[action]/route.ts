import { NextResponse } from 'next/server'
import {
  authenticatedBackend, backend, BackendError, clearSession, login, logout, readSession,
} from '@/lib/auth/server'
import type { AppUser } from '@/lib/auth/types'

type Context = { params: Promise<{ action: string }> }

function json(body: unknown, status = 200) {
  return NextResponse.json(body, { status, headers: { 'Cache-Control': 'no-store' } })
}

function checkOrigin(request: Request) {
  const origin = request.headers.get('origin')
  // Next.js may normalize request.url to its bind hostname (e.g. localhost).
  // Browsers send the public hostname in Host, including when using 127.0.0.1.
  const url = new URL(request.url)
  const expectedOrigin = `${url.protocol}//${request.headers.get('host') ?? url.host}`
  if (request.headers.get('sec-fetch-site') === 'cross-site'
    || (origin && origin !== expectedOrigin)) {
    throw new BackendError(403, 'INVALID_ORIGIN')
  }
}

async function errorResponse(error: unknown) {
  if (error instanceof BackendError) {
    if (error.status === 401) await clearSession()
    return json({ code: error.code }, error.status)
  }
  return json({ code: 'REQUEST_FAILED' }, 500)
}

export async function GET(request: Request, context: Context) {
  try {
    checkOrigin(request)
    const { action } = await context.params
    if (action === 'session') return json(await readSession())
    if (action === 'me') {
      const user = await authenticatedBackend<AppUser>('/me')
      return json(user)
    }
    return json({ code: 'NOT_FOUND' }, 404)
  } catch (error) {
    if (error instanceof BackendError && error.status === 401) {
      await clearSession()
      return json({ status: 'guest', user: null })
    }
    return errorResponse(error)
  }
}

export async function POST(request: Request, context: Context) {
  try {
    checkOrigin(request)
    const { action } = await context.params
    if (action === 'logout') {
      await logout()
      return json({ status: 'guest', user: null })
    }
    if (!['login', 'register', 'profile'].includes(action)) return json({ code: 'NOT_FOUND' }, 404)
    if (!request.headers.get('content-type')?.includes('application/json')) {
      return json({ code: 'INVALID_REQUEST' }, 415)
    }
    const body = await request.json().catch(() => null)
    if (!body || typeof body !== 'object' || Array.isArray(body)) {
      return json({ code: 'INVALID_REQUEST' }, 400)
    }
    if (action === 'profile') {
      if (typeof body.firstName !== 'string' || typeof body.lastName !== 'string'
        || (body.phone != null && typeof body.phone !== 'string')) {
        return json({ code: 'INVALID_REQUEST' }, 400)
      }
      const user = await authenticatedBackend<AppUser>('/me/profile', {
        method: 'POST',
        body: JSON.stringify({ firstName: body.firstName, lastName: body.lastName, phone: body.phone ?? null }),
      })
      return json({ status: 'authenticated', user })
    }
    if (typeof body.email !== 'string' || typeof body.password !== 'string') {
      return json({ code: 'INVALID_REQUEST' }, 400)
    }
    const email = body.email.trim().toLowerCase()
    if (action === 'register') {
      await backend('/auth/register', {
        method: 'POST', body: JSON.stringify({ email, password: body.password }),
      })
      return json({ message: 'Vui lòng kiểm tra email để tiếp tục đăng ký.' })
    }
    return json(await login(email, body.password, body.remember === true))
  } catch (error) {
    return errorResponse(error)
  }
}
