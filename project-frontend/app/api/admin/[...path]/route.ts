import {
  authenticatedBackend,
  BackendError,
  readSession,
} from '@/lib/auth/server'

const uuid =
  '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}'
const resources = [
  { pattern: new RegExp(`^trips/${uuid}/seats$`), methods: ['GET'] },
  { pattern: /^(vehicles|stations|routes)$/, methods: ['GET', 'POST'] },
  { pattern: /^trips$/, methods: ['GET', 'POST'] },
  {
    pattern: new RegExp(
      `^(vehicles|vehicle-sections|seats|stations|routes)/${uuid}$`,
    ),
    methods: ['GET', 'PATCH', 'DELETE'],
  },
  { pattern: new RegExp(`^trips/${uuid}$`), methods: ['GET', 'PATCH'] },
  {
    pattern: new RegExp(`^vehicles/${uuid}/sections$`),
    methods: ['GET', 'POST'],
  },
  {
    pattern: new RegExp(`^vehicle-sections/${uuid}/seats$`),
    methods: ['GET', 'POST'],
  },
  { pattern: new RegExp(`^routes/${uuid}/stops$`), methods: ['PUT'] },
]
async function handle(
  request: Request,
  context: { params: Promise<{ path: string[] }> },
) {
  const json = (data: unknown, status = 200) =>
    Response.json(data, { status, headers: { 'Cache-Control': 'no-store' } })
  const path = (await context.params).path.join('/')
  const resource = resources.find((item) => item.pattern.test(path))
  if (!resource) return json({ message: 'Không tìm thấy tài nguyên.' }, 404)
  if (!resource.methods.includes(request.method))
    return json({ message: 'Thao tác không được hỗ trợ.' }, 405)
  const url = new URL(request.url)
  const expectedOrigin = `${url.protocol}//${request.headers.get('host') ?? url.host}`
  if (
    request.method !== 'GET' &&
    (request.headers.get('origin') !== expectedOrigin ||
      request.headers.get('sec-fetch-site') === 'cross-site')
  )
    return json({ message: 'Nguồn yêu cầu không hợp lệ.' }, 403)
  try {
    const session = await readSession()
    if (session.status !== 'authenticated')
      return json({ message: 'Vui lòng đăng nhập quản trị.' }, 401)
    if (session.user.role !== 'ADMIN')
      return json({ message: 'Bạn không có quyền quản trị.' }, 403)
    let body: string | undefined
    if (['POST', 'PATCH', 'PUT'].includes(request.method)) {
      try {
        body = JSON.stringify(await request.json())
      } catch {
        return json({ message: 'Dữ liệu JSON không hợp lệ.' }, 400)
      }
    }
    const result = await authenticatedBackend<unknown>(
      `/${path}${new URL(request.url).search}`,
      { method: request.method, body },
    )
    return result === undefined
      ? new Response(null, {
          status: 204,
          headers: { 'Cache-Control': 'no-store' },
        })
      : json(result, request.method === 'POST' ? 201 : 200)
  } catch (error) {
    if (error instanceof BackendError)
      return json({ code: error.code, ...error.details }, error.status)
    return json({ message: 'Không thực hiện được yêu cầu.' }, 500)
  }
}
export {
  handle as GET,
  handle as POST,
  handle as PATCH,
  handle as PUT,
  handle as DELETE,
}
