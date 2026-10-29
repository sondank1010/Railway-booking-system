const MESSAGES: Record<string, string> = {
  INVALID_CREDENTIALS: 'Email hoặc mật khẩu không đúng.',
  EMAIL_NOT_CONFIRMED: 'Bạn cần xác nhận email trước khi đăng nhập. Vui lòng kiểm tra hộp thư và thư rác.',
  EMAIL_NOT_VERIFIED: 'Vui lòng xác nhận email trước khi tạo hồ sơ.',
  INVALID_SESSION: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
  UNAUTHORIZED: 'Vui lòng đăng nhập lại để tiếp tục.',
  AUTH_RATE_LIMITED: 'Bạn đã thử quá nhiều lần. Vui lòng đợi một lát rồi thử lại.',
  WEAK_PASSWORD: 'Mật khẩu chưa đáp ứng yêu cầu bảo mật. Hãy dùng mật khẩu mạnh hơn.',
  ACCOUNT_ALREADY_EXISTS: 'Tài khoản đã tồn tại! Vui lòng thử email khác.',
  ACCOUNT_DISABLED: 'Tài khoản hiện không thể sử dụng.',
  PROFILE_NOT_ACTIVE: 'Hồ sơ của bạn đang bị khóa hoặc ngừng hoạt động.',
  PROFILE_EMAIL_CONFLICT: 'Email đã liên kết với một hồ sơ khác. Vui lòng liên hệ hỗ trợ.',
  AUTH_PROVIDER_UNAVAILABLE: 'Dịch vụ đăng nhập tạm thời gián đoạn. Vui lòng thử lại sau.',
  AUTH_CONFIGURATION_ERROR: 'Dịch vụ xác thực chưa sẵn sàng. Vui lòng thử lại sau.',
  BACKEND_UNAVAILABLE: 'Không kết nối được máy chủ. Vui lòng thử lại sau.',
  VALIDATION_FAILED: 'Thông tin chưa hợp lệ. Vui lòng kiểm tra lại các trường đã nhập.',
  INVALID_REQUEST: 'Thông tin gửi lên chưa hợp lệ. Vui lòng kiểm tra lại.',
}

export class AuthError extends Error {
  constructor(public status: number, public code: string) {
    super(MESSAGES[code] ?? 'Không thể hoàn tất yêu cầu. Vui lòng thử lại sau.')
  }
}

export async function authRequest<T>(action: string, body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api/auth/${action}`, {
      method: body === undefined ? 'GET' : 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'same-origin',
      cache: 'no-store',
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    })
  } catch {
    throw new Error('Không kết nối được máy chủ. Vui lòng kiểm tra kết nối mạng và thử lại.')
  }
  const data = await response.json().catch(() => null)
  if (!response.ok) throw new AuthError(response.status, data?.code ?? 'REQUEST_FAILED')
  if (!data) throw new Error('Phản hồi máy chủ không hợp lệ. Vui lòng thử lại.')
  return data as T
}

export function errorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Có lỗi xảy ra. Vui lòng thử lại.'
}

export async function getMe(): Promise<import('./types').AppUser> {
  return authRequest<import('./types').AppUser>('me')
}
