import { NextResponse } from 'next/server'
import { authenticatedBackend, BackendError, clearSession } from '@/lib/auth/server'
import type { AppUser } from '@/lib/auth/types'

function json(body: unknown, status = 200) {
  return NextResponse.json(body, { status, headers: { 'Cache-Control': 'no-store' } })
}

export async function GET() {
  try {
    const user = await authenticatedBackend<AppUser>('/me')
    return json(user)
  } catch (error) {
    if (error instanceof BackendError && error.status === 401) {
      await clearSession()
      return json({ code: 'UNAUTHORIZED' }, 401)
    }
    if (error instanceof BackendError) {
      return json({ code: error.code }, error.status)
    }
    return json({ code: 'REQUEST_FAILED' }, 500)
  }
}
