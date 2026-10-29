import { NextResponse } from 'next/server'
import { cookies } from 'next/headers'
import { authenticatedBackend, backend, BackendError } from '@/lib/auth/server'

export async function POST(request: Request) {
  const json = (body: unknown, status = 200) => NextResponse.json(body, { status, headers: { 'Cache-Control': 'no-store' } })
  if (request.headers.get('origin') !== new URL(request.url).origin) return json({ message: 'Yêu cầu không hợp lệ.' }, 403)
  try {
    const body = await request.json()
    if (typeof body?.code !== 'string' || !/^(TK|BK)-[0-9]{6,19}$/.test(body.code)
      || (body.contact !== undefined && (typeof body.contact !== 'string' || body.contact.length > 255))) {
      return json({ message: 'Vui lòng nhập mã vé TK-… hoặc mã đặt chỗ BK-… hợp lệ.' }, 400)
    }
    const store = await cookies()
    const authenticated = store.has('railgo_access') || store.has('railgo_refresh')
    const send = authenticated ? authenticatedBackend : backend
    return json(await send('/tickets/lookup', {
      method: 'POST', body: JSON.stringify({ code: body.code, ...(authenticated ? {} : { contact: body.contact }) }),
    }))
  } catch (error) {
    if (error instanceof SyntaxError) return json({ message: 'Yêu cầu không hợp lệ.' }, 400)
    if (error instanceof BackendError) {
      const message = error.status === 404 || error.status === 403
        ? 'Không tìm thấy vé phù hợp. Hãy kiểm tra mã và thông tin liên hệ hoặc tài khoản đặt vé.'
        : error.status === 401 ? 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.'
        : error.status === 400 ? 'Thông tin tra cứu không hợp lệ.' : 'Không kết nối được máy chủ. Vui lòng thử lại.'
      return json({ message }, error.status)
    }
    return json({ message: 'Không thể tra cứu lúc này. Vui lòng thử lại.' }, 500)
  }
}
