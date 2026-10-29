import assert from 'node:assert/strict'
import { spawn, execFileSync } from 'node:child_process'
import { once } from 'node:events'
import { createServer } from 'node:http'
import { fileURLToPath } from 'node:url'
import { setTimeout as delay } from 'node:timers/promises'
import { test } from 'node:test'

// Exercise real Next.js route handlers against a deterministic Spring API contract.
// No requests go to Supabase, PostgreSQL, or an actual account.
test('registration, session and app_user onboarding', { timeout: 180_000 }, async (t) => {
  const calls = []
  const profiles = new Map()
  let backendOffline = false
  let logoutOffline = false
  const user = {
    id: '11111111-1111-4111-8111-111111111111', email: 'existing@example.com',
    firstName: 'An', lastName: 'Nguyễn Văn', phone: null, role: 'USER', status: 'ACTIVE',
  }
  profiles.set('existing@example.com', user)

  const backend = createServer(async (request, response) => {
    let raw = ''
    for await (const chunk of request) raw += chunk
    const body = raw ? JSON.parse(raw) : null
    calls.push({ path: request.url, method: request.method, body, authorization: request.headers.authorization })
    const send = (status, data) => {
      response.writeHead(status, { 'Content-Type': 'application/json' })
      response.end(data === undefined ? undefined : JSON.stringify(data))
    }
    if (backendOffline) return send(503, { code: 'AUTH_PROVIDER_UNAVAILABLE' })
    if (request.url === '/api/v1/auth/register') {
      if (body.email === 'existing@example.com') return send(409, { code: 'ACCOUNT_ALREADY_EXISTS' })
      return send(200, { message: 'Check your email' })
    }
    if (request.url === '/api/v1/auth/login') {
      if (body.password === 'wrong-password') return send(401, { code: 'INVALID_CREDENTIALS' })
      if (body.email === 'unverified@example.com') return send(403, { code: 'EMAIL_NOT_CONFIRMED' })
      return send(200, {
        accessToken: `access:${body.email}`, refreshToken: `refresh:${body.email}`, tokenType: 'Bearer', expiresIn: 3600,
      })
    }
    if (request.url === '/api/v1/auth/refresh') {
      if (!body.refreshToken.startsWith('refresh:')) return send(401, { code: 'INVALID_SESSION' })
      const email = body.refreshToken.slice('refresh:'.length)
      return send(200, { accessToken: `access:${email}`, refreshToken: `refresh:${email}`, tokenType: 'Bearer', expiresIn: 3600 })
    }
    const token = request.headers.authorization?.replace('Bearer ', '') ?? ''
    if (!token.startsWith('access:')) return send(401, { code: 'UNAUTHORIZED' })
    const email = token.slice('access:'.length)
    if (request.url === '/api/v1/me') {
      if (email === 'locked@example.com') return send(403, { code: 'PROFILE_NOT_ACTIVE' })
      return profiles.has(email) ? send(200, profiles.get(email)) : send(404, { code: 'PROFILE_NOT_FOUND' })
    }
    if (request.url === '/api/v1/me/profile') {
      if (!body.firstName.trim() || !body.lastName.trim()) return send(400, { code: 'VALIDATION_FAILED' })
      if (!profiles.has(email)) profiles.set(email, { ...user, ...body, email })
      return send(201, profiles.get(email))
    }
    if (request.url === '/api/v1/auth/logout') {
      return logoutOffline ? send(503, { code: 'AUTH_PROVIDER_UNAVAILABLE' }) : send(204)
    }
    send(404, { code: 'NOT_FOUND' })
  })
  backend.listen(0, '127.0.0.1')
  await once(backend, 'listening')
  t.after(() => backend.close())

  const portProbe = createServer()
  portProbe.listen(0, '127.0.0.1')
  await once(portProbe, 'listening')
  const port = portProbe.address().port
  await new Promise((resolve) => portProbe.close(resolve))
  const origin = `http://127.0.0.1:${port}`
  let logs = ''
  const next = spawn(process.execPath, [fileURLToPath(new URL('../node_modules/next/dist/bin/next', import.meta.url)),
    'dev', '--hostname', '127.0.0.1', '--port', String(port)], {
    cwd: fileURLToPath(new URL('..', import.meta.url)),
    env: {
      ...process.env, NODE_ENV: 'development', NEXT_TELEMETRY_DISABLED: '1', RAILGO_AUTH_TEST: '1',
      BACKEND_API_URL: `http://127.0.0.1:${backend.address().port}`,
      NEXT_FONT_GOOGLE_MOCKED_RESPONSES: fileURLToPath(new URL('./fixtures/google-fonts.cjs', import.meta.url)),
    },
    stdio: ['ignore', 'pipe', 'pipe'], windowsHide: true,
  })
  next.stdout.on('data', (data) => { logs = (logs + data).slice(-30_000) })
  next.stderr.on('data', (data) => { logs = (logs + data).slice(-30_000) })
  t.after(() => {
    if (next.exitCode !== null) return
    if (process.platform === 'win32') {
      try { execFileSync('taskkill.exe', ['/pid', String(next.pid), '/T', '/F'], { stdio: 'ignore', windowsHide: true }) } catch { /* already stopped */ }
    } else next.kill('SIGTERM')
  })
  const deadline = Date.now() + 90_000
  while (true) {
    if (next.exitCode !== null) throw new Error(`Next.js exited: ${logs}`)
    try {
      const response = await fetch(`${origin}/api/auth/session`, { signal: AbortSignal.timeout(10_000) })
      if (response.ok) break
    } catch { /* wait for server startup */ }
    if (Date.now() > deadline) throw new Error(`Next.js did not start: ${logs}`)
    await delay(500)
  }

  function client() {
    const jar = new Map()
    return {
      jar,
      async request(action, body, extraHeaders = {}) {
        const response = await fetch(`${origin}/api/auth/${action}`, {
          method: body === undefined ? 'GET' : 'POST',
          headers: {
            'Content-Type': 'application/json', Origin: origin,
            Cookie: [...jar].map(([key, value]) => `${key}=${value}`).join('; '),
            ...extraHeaders,
          },
          ...(body === undefined ? {} : { body: JSON.stringify(body) }),
        })
        const cookies = response.headers.getSetCookie()
        for (const cookie of cookies) {
          const [name, ...value] = cookie.split(';')[0].split('=')
          if (/Max-Age=0|Expires=Thu, 01 Jan 1970/i.test(cookie)) jar.delete(name)
          else jar.set(name, value.join('='))
        }
        return { status: response.status, data: await response.json(), cookies, headers: response.headers }
      },
    }
  }

  await t.test('registration forwards only credentials and never creates app_user', async () => {
    const before = calls.length
    const response = await client().request('register', { email: '  NEW@example.com ', password: 'password123', firstName: 'Ignored', role: 'ADMIN' })
    assert.equal(response.status, 200)
    assert.deepEqual(calls.slice(before).map(({ path, body }) => ({ path, body })), [
      { path: '/api/v1/auth/register', body: { email: 'new@example.com', password: 'password123' } },
    ])
    assert.equal(response.cookies.length, 0)
    assert.equal(profiles.has('new@example.com'), false)
  })

  await t.test('duplicate registration preserves the conflict code for the email field', async () => {
    const response = await client().request('register', { email: 'existing@example.com', password: 'password123' })
    assert.equal(response.status, 409)
    assert.deepEqual(response.data, { code: 'ACCOUNT_ALREADY_EXISTS' })
    assert.equal(response.cookies.length, 0)
  })

  const newUser = client()
  await t.test('new identity logs in without a profile; tokens stay in HttpOnly session cookies', async () => {
    const response = await newUser.request('login', { email: 'new@example.com', password: 'password123' })
    assert.equal(response.status, 200)
    assert.deepEqual(response.data, { status: 'profile-required', user: null })
    assert.equal(profiles.has('new@example.com'), false)
    assert.equal(response.cookies.length, 3)
    for (const cookie of response.cookies) {
      assert.match(cookie, /HttpOnly/i)
      assert.match(cookie, /SameSite=lax/i)
      assert.doesNotMatch(cookie, /Max-Age|Expires/i)
    }
    assert.match(response.headers.get('cache-control'), /no-store/)
    assert.doesNotMatch(JSON.stringify(response.data), /accessToken|refreshToken/)
    assert.equal((await newUser.request('session')).data.status, 'profile-required')
  })

  await t.test('profile creation is authenticated, strips privileged fields, and survives reload', async () => {
    assert.equal((await client().request('profile', { firstName: 'An', lastName: 'Nguyễn', phone: null })).status, 401)
    const response = await newUser.request('profile', { firstName: 'An', lastName: 'Nguyễn Văn', phone: null, role: 'ADMIN', email: 'forged@example.com' })
    assert.equal(response.status, 200)
    assert.equal(response.data.user.role, 'USER')
    assert.equal(response.data.user.email, 'new@example.com')
    const sent = calls.findLast((call) => call.path === '/api/v1/me/profile')
    assert.deepEqual(sent.body, { firstName: 'An', lastName: 'Nguyễn Văn', phone: null })
    assert.equal(sent.authorization, 'Bearer access:new@example.com')
    assert.equal((await newUser.request('session')).data.status, 'authenticated')
    const duplicate = await newUser.request('profile', { firstName: 'Changed', lastName: 'Changed' })
    assert.equal(duplicate.data.user.firstName, 'An')
  })

  await t.test('existing user skips onboarding; remember login uses persistent cookies', async () => {
    const response = await client().request('login', { email: user.email, password: 'password123', remember: true })
    assert.equal(response.data.status, 'authenticated')
    assert.equal(response.data.user.id, user.id)
    for (const cookie of response.cookies) assert.match(cookie, /Max-Age=/i)
  })

  await t.test('incorrect password, unverified email and locked profiles keep their error codes', async () => {
    assert.equal((await client().request('login', { email: user.email, password: 'wrong-password' })).data.code, 'INVALID_CREDENTIALS')
    assert.equal((await client().request('login', { email: 'unverified@example.com', password: 'password123' })).data.code, 'EMAIL_NOT_CONFIRMED')
    assert.equal((await client().request('login', { email: 'locked@example.com', password: 'password123' })).data.code, 'PROFILE_NOT_ACTIVE')
  })

  await t.test('expired access token refreshes; absent access cookie can also recover', async () => {
    newUser.jar.set('railgo_access', 'expired')
    assert.equal((await newUser.request('session')).data.status, 'authenticated')
    newUser.jar.delete('railgo_access')
    assert.equal((await newUser.request('session')).data.status, 'authenticated')
    assert.ok(calls.some((call) => call.path === '/api/v1/auth/refresh'))
    newUser.jar.set('railgo_access', 'expired')
    newUser.jar.set('railgo_refresh', 'revoked')
    assert.deepEqual((await newUser.request('session')).data, { status: 'guest', user: null })
    assert.equal(newUser.jar.size, 0)
  })

  await t.test('cross-origin writes and malformed input are rejected before reaching backend', async () => {
    const before = calls.length
    const visitor = client()
    assert.equal((await visitor.request('login', { email: user.email, password: 'password123' }, { Origin: 'https://untrusted.example' })).status, 403)
    assert.equal((await visitor.request('register', { email: 42 })).status, 400)
    assert.equal((await visitor.request('profile', { firstName: false })).status, 400)
    assert.equal((await visitor.request('register', null)).status, 400)
    assert.equal((await visitor.request('unknown', {})).status, 404)
    assert.equal(calls.length, before)
  })

  await t.test('backend outages are errors, not fake anonymous sessions', async () => {
    const account = client()
    await account.request('login', { email: user.email, password: 'password123' })
    backendOffline = true
    try {
      const response = await account.request('session')
      assert.equal(response.status, 503)
      assert.equal(response.data.code, 'AUTH_PROVIDER_UNAVAILABLE')
      assert.ok(account.jar.has('railgo_refresh'))
    } finally { backendOffline = false }
  })

  await t.test('logout clears local session even if provider revocation fails', async () => {
    const account = client()
    await account.request('login', { email: user.email, password: 'password123' })
    assert.equal((await account.request('logout', {})).status, 200)
    assert.equal(account.jar.size, 0)
    assert.equal((await account.request('session')).data.status, 'guest')
    await account.request('login', { email: user.email, password: 'password123' })
    logoutOffline = true
    try {
      assert.equal((await account.request('logout', {})).status, 503)
      assert.equal(account.jar.size, 0)
    } finally { logoutOffline = false }
  })

  await t.test('auth pages render with the expected fields and no fake registration name/phone', async () => {
    const register = await fetch(`${origin}/dang-ky`)
    assert.equal(register.status, 200)
    const html = await register.text()
    for (const id of ['register-email', 'register-password', 'register-confirm']) assert.ok(html.includes(`id="${id}"`))
    for (const id of ['register-name', 'register-phone']) assert.ok(!html.includes(`id="${id}"`))
    for (const path of ['/dang-nhap', '/hoan-thien-ho-so']) assert.equal((await fetch(`${origin}${path}`)).status, 200)
  })
})
