import { NextResponse } from 'next/server'
import type { NextRequest } from 'next/server'

export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl

  // Bảo vệ tất cả các đường dẫn admin ngoại trừ /admin-login
  if (pathname === '/admin' || (pathname.startsWith('/admin/') && !pathname.startsWith('/admin-login'))) {
    const hasAccess = request.cookies.has('railgo_access')
    const hasRefresh = request.cookies.has('railgo_refresh')

    if (!hasAccess && !hasRefresh) {
      const loginUrl = new URL('/admin-login', request.url)
      return NextResponse.redirect(loginUrl)
    }
  }

  return NextResponse.next()
}

export const config = {
  matcher: ['/admin', '/admin/:path*'],
}
