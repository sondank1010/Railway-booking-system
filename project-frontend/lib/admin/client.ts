import type { Page, Seat, Section } from './types'

export async function adminRequest<T>(
  path: string,
  method = 'GET',
  body?: unknown,
  signal?: AbortSignal,
): Promise<T> {
  const response = await fetch(`/api/admin/${path}`, {
    method,
    signal,
    cache: 'no-store',
    headers: { 'Content-Type': 'application/json' },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  })
  if (response.status === 204) return undefined as T
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    const fallback: Record<number, string> = {
      401: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
      403: 'Bạn không có quyền quản trị.',
      409: 'Dữ liệu bị trùng hoặc đang được sử dụng. Vui lòng kiểm tra lại.',
      503: 'Không kết nối được máy chủ. Vui lòng thử lại.',
    }
    const violations = data?.violations
      ?.map(
        (v: { field: string; message: string }) => `${v.field}: ${v.message}`,
      )
      .join('; ')
    throw new Error(
      violations ||
        data?.message ||
        fallback[response.status] ||
        'Không thực hiện được yêu cầu.',
    )
  }
  return data as T
}

// Exhaust paginated resources before presenting a complete layout or validating trip readiness.
export async function allPages<T>(
  path: string,
  key?: string,
  signal?: AbortSignal,
): Promise<T[]> {
  const items: T[] = []
  for (let page = 0; ; page++) {
    const result = await adminRequest<Page<T> | Record<string, Page<T>>>(
      `${path}${path.includes('?') ? '&' : '?'}size=100&page=${page}`,
      'GET',
      undefined,
      signal,
    )
    const data = (
      key ? (result as Record<string, Page<T>>)[key] : result
    ) as Page<T>
    items.push(...data.content)
    if (data.last || page + 1 >= data.totalPages) return items
  }
}
export async function vehicleLayout(id: string, signal?: AbortSignal) {
  const sections = await allPages<Section>(
    `vehicles/${id}/sections`,
    'sections',
    signal,
  )
  const groups = await Promise.all(
    sections.map(async (section) => ({
      section,
      seats: await allPages<Seat>(
        `vehicle-sections/${section.id}/seats`,
        'seats',
        signal,
      ),
    })),
  )
  return { sections, groups, seats: groups.flatMap((group) => group.seats) }
}
export function localDate(value: string | null) {
  if (!value) return ''
  const date = new Date(value)
  const parts = new Intl.DateTimeFormat('sv-SE', {
    timeZone: 'Asia/Ho_Chi_Minh',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).format(date)
  return parts.replace(' ', 'T')
}
export function instant(value: string) {
  return new Date(`${value}+07:00`).toISOString()
}
export function displayDate(value: string) {
  return new Intl.DateTimeFormat('vi-VN', {
    timeZone: 'Asia/Ho_Chi_Minh',
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(new Date(value))
}
