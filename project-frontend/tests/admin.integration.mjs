import assert from 'node:assert/strict'
import { spawn, execFileSync } from 'node:child_process'
import { once } from 'node:events'
import { createServer } from 'node:http'
import { access, mkdir, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { setTimeout as delay } from 'node:timers/promises'
import { test } from 'node:test'

const vehicleId = '11111111-1111-4111-8111-111111111111'
const sectionId = '22222222-2222-4222-8222-222222222222'
const routeId = '33333333-3333-4333-8333-333333333333'
const stationIds = [
  '44444444-4444-4444-8444-444444444444',
  '55555555-5555-4555-8555-555555555555',
]
const tripId = '66666666-6666-4666-8666-666666666666'
const newVehicleId = '77777777-7777-4777-8777-777777777777'
const newSectionId = '88888888-8888-4888-8888-888888888888'
const seatId = '99999999-9999-4999-8999-999999999999'
const root = fileURLToPath(new URL('..', import.meta.url))
const artifactDir = fileURLToPath(
  new URL('../.next/admin-qa/', import.meta.url),
)
async function freePort() {
  const server = createServer()
  server.listen(0, '127.0.0.1')
  await once(server, 'listening')
  const port = server.address().port
  await new Promise((resolve) => server.close(resolve))
  return port
}
function stop(child) {
  if (!child || child.exitCode !== null) return
  if (process.platform === 'win32') {
    try {
      execFileSync('taskkill.exe', ['/pid', String(child.pid), '/T', '/F'], {
        stdio: 'ignore',
        windowsHide: true,
      })
    } catch {}
  } else child.kill('SIGTERM')
}

test(
  'admin API boundary and browser booking setup workflow',
  { timeout: 240_000 },
  async (t) => {
    const calls = []
    const vehicles = [
      {
        id: vehicleId,
        code: 'SE1',
        name: 'Tàu Thống Nhất SE1',
        vehicleType: 'TRAIN',
        operator: 'Đường sắt Việt Nam',
        status: 'ACTIVE',
      },
    ]
    const sections = [
      {
        id: sectionId,
        vehicleId,
        code: 'C01',
        name: 'Toa số 1',
        sectionType: 'COACH',
        displayOrder: 1,
      },
    ]
    const seats = [
      {
        id: seatId,
        sectionId,
        seatLabel: 'C01-01',
        seatClass: 'STANDARD',
        seatType: 'SEAT',
        rowNumber: 1,
        columnNumber: 1,
        active: true,
      },
    ]
    const stations = stationIds.map((id, i) => ({
      id,
      code: i ? 'SGN' : 'HNI',
      name: i ? 'Ga Sài Gòn' : 'Ga Hà Nội',
      stationType: 'RAILWAY',
      city: i ? 'TP. Hồ Chí Minh' : 'Hà Nội',
      isActive: true,
    }))
    const route = {
      id: routeId,
      code: 'HNI-SGN',
      name: 'Hà Nội – Sài Gòn',
      transportType: 'RAILWAY',
      isActive: true,
      stops: stations.map((station, i) => ({
        id: station.id,
        stopSequence: i + 1,
        station: { code: station.code, name: station.name },
      })),
    }
    const trips = []
    const page = (items) => ({
      content: items,
      totalElements: items.length,
      totalPages: 1,
      number: 0,
      last: true,
    })
    const backend = createServer(async (req, res) => {
      let raw = ''
      for await (const chunk of req) raw += chunk
      const body = raw ? JSON.parse(raw) : undefined
      const url = new URL(req.url, 'http://backend')
      const path = url.pathname.replace('/api/v1/', '')
      calls.push({
        path,
        method: req.method,
        body,
        authorization: req.headers.authorization,
      })
      const send = (status, body) => {
        res.writeHead(status, { 'Content-Type': 'application/json' })
        res.end(body === undefined ? undefined : JSON.stringify(body))
      }
      if (path === 'me')
        return send(200, {
          id: vehicleId,
          email: 'admin@example.test',
          firstName: 'An',
          lastName: 'Nguyễn',
          role: req.headers.authorization === 'Bearer admin' ? 'ADMIN' : 'USER',
          status: 'ACTIVE',
        })
      if (path === 'vehicles' && req.method === 'POST') {
        if (body.code === 'DUPLICATE')
          return send(409, {
            code: 'CONFLICT',
            message: 'Vehicle code already exists',
            violations: [],
          })
        const vehicle = { id: newVehicleId, ...body }
        vehicles.push(vehicle)
        return send(201, vehicle)
      }
      if (path === 'vehicles') return send(200, page(vehicles))
      if (/^vehicles\/[^/]+\/sections$/.test(path)) {
        const id = path.split('/')[1]
        if (req.method === 'POST') {
          const section = { id: newSectionId, vehicleId: id, ...body }
          sections.push(section)
          return send(201, section)
        }
        return send(200, {
          sections: page(
            sections.filter((section) => section.vehicleId === id),
          ),
        })
      }
      if (/^vehicles\/[^/]+$/.test(path)) {
        if (req.method === 'DELETE') return send(204)
        return send(
          200,
          vehicles.find((vehicle) => vehicle.id === path.split('/')[1]),
        )
      }
      if (/^vehicle-sections\/[^/]+\/seats$/.test(path)) {
        const id = path.split('/')[1]
        if (req.method === 'POST') {
          const seat = {
            id: seatId,
            sectionId: id,
            ...body,
            active: body.isActive,
          }
          seats.push(seat)
          return send(201, seat)
        }
        return send(200, {
          seats: page(seats.filter((seat) => seat.sectionId === id)),
        })
      }
      if (path === 'stations') return send(200, page(stations))
      if (path === 'routes') return send(200, [route])
      if (path.startsWith('routes/')) return send(200, route)
      if (path === 'trips' && req.method === 'POST') {
        const trip = { id: tripId, ...body }
        trips.push(trip)
        return send(201, trip)
      }
      if (path === 'trips') return send(200, page(trips))
      if (/^trips\/[^/]+\/seats$/.test(path))
        return send(200, {
          tripId,
          seats: seats
            .filter(
              (s) =>
                sections.find((section) => section.id === s.sectionId)
                  ?.vehicleId === newVehicleId,
            )
            .map((s) => ({
              ...s,
              sectionCode: 'C02',
              status: 'ACTIVE',
              occupancy: 'AVAILABLE',
            })),
          fares: trips[0]?.fares ?? [],
          stops: stations.map((s, i) => ({
            sequence: i + 1,
            stationName: s.name,
          })),
        })
      if (path.startsWith('trips/')) return send(200, trips[0])
      return send(404, { code: 'NOT_FOUND' })
    })
    backend.listen(0, '127.0.0.1')
    await once(backend, 'listening')
    t.after(() => backend.close())
    const port = await freePort(),
      origin = `http://127.0.0.1:${port}`
    let logs = ''
    const next = spawn(
      process.execPath,
      [
        fileURLToPath(
          new URL('../node_modules/next/dist/bin/next', import.meta.url),
        ),
        'dev',
        '--webpack',
        '--hostname',
        '127.0.0.1',
        '--port',
        String(port),
      ],
      {
        cwd: root,
        env: {
          ...process.env,
          NODE_ENV: 'development',
          NEXT_TELEMETRY_DISABLED: '1',
          RAILGO_AUTH_TEST: '1',
          BACKEND_API_URL: `http://127.0.0.1:${backend.address().port}`,
          NEXT_FONT_GOOGLE_MOCKED_RESPONSES: fileURLToPath(
            new URL('./fixtures/google-fonts.cjs', import.meta.url),
          ),
        },
        stdio: ['ignore', 'pipe', 'pipe'],
        windowsHide: true,
      },
    )
    for (const stream of [next.stdout, next.stderr])
      stream.on('data', (data) => {
        logs = (logs + data).slice(-20000)
      })
    t.after(() => stop(next))
    const deadline = Date.now() + 90_000
    while (true) {
      if (next.exitCode !== null) throw new Error(logs)
      try {
        if (
          (
            await fetch(`${origin}/api/auth/session`, {
              signal: AbortSignal.timeout(3000),
            })
          ).ok
        )
          break
      } catch {}
      if (Date.now() > deadline) throw new Error(logs)
      await delay(500)
    }
    const request = (path, method = 'GET', body, token = 'admin', extra = {}) =>
      fetch(`${origin}/api/admin/${path}`, {
        method,
        headers: {
          Origin: origin,
          Cookie: token ? `railgo_access=${token}` : '',
          'Content-Type': 'application/json',
          ...extra,
        },
        ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      })
    await t.test(
      'guest and non-admin requests cannot access admin data',
      async () => {
        assert.equal(
          (await request('vehicles', 'GET', undefined, '')).status,
          401,
        )
        assert.equal(
          (await request('vehicles', 'GET', undefined, 'user')).status,
          403,
        )
        assert.equal((await request('auth/logout', 'POST', {})).status, 404)
        assert.equal((await request(`trips/${tripId}`, 'DELETE')).status, 405)
        assert.equal(
          (
            await request('vehicles', 'POST', {}, 'admin', {
              Origin: 'https://untrusted.example',
            })
          ).status,
          403,
        )
        const unauth = await fetch(`${origin}/admin/vehicles`, {
          redirect: 'manual',
        })
        assert.equal(unauth.status, 307)
      },
    )
    await t.test(
      'authenticated proxy preserves filters, validation messages and empty deletions',
      async () => {
        const response = await request(
          'vehicles?vehicleType=TRAIN&page=2&sort=code,asc',
        )
        assert.equal(response.status, 200)
        assert.equal(response.headers.get('cache-control'), 'no-store')
        assert.equal(calls.at(-1).authorization, 'Bearer admin')
        const conflict = await request('vehicles', 'POST', {
          code: 'DUPLICATE',
        })
        assert.equal(conflict.status, 409)
        assert.equal(
          (await conflict.json()).message,
          'Vehicle code already exists',
        )
        assert.equal(
          (await request(`vehicles/${vehicleId}`, 'DELETE')).status,
          204,
        )
      },
    )
    const chromePath = 'C:/Program Files/Google/Chrome/Application/chrome.exe'
    try {
      await access(chromePath)
    } catch {
      t.diagnostic('Chrome unavailable; browser QA skipped.')
      return
    }
    await t.test(
      'browser creates vehicle, section and seat, then creates trip from active templates',
      { timeout: 150_000 },
      async () => {
        await mkdir(artifactDir, { recursive: true })
        const debugPort = await freePort()
        const chrome = spawn(
          chromePath,
          [
            '--headless=new',
            '--disable-gpu',
            '--no-first-run',
            '--no-default-browser-check',
            `--remote-debugging-port=${debugPort}`,
            `--user-data-dir=${artifactDir}/chrome-profile`,
            'about:blank',
          ],
          { windowsHide: true, stdio: 'ignore' },
        )
        t.after(() => stop(chrome))
        let target
        for (let i = 0; i < 100; i++) {
          try {
            target = await (
              await fetch(
                `http://127.0.0.1:${debugPort}/json/new?about:blank`,
                { method: 'PUT' },
              )
            ).json()
            break
          } catch {
            await delay(200)
          }
        }
        assert.ok(target, 'Chrome debugging endpoint started')
        const ws = new WebSocket(target.webSocketDebuggerUrl)
        await once(ws, 'open')
        t.after(() => ws.close())
        let sequence = 0
        const pending = new Map()
        ws.addEventListener('message', (event) => {
          const data = JSON.parse(String(event.data))
          if (data.id) {
            const callback = pending.get(data.id)
            pending.delete(data.id)
            if (data.error) callback.reject(new Error(data.error.message))
            else callback.resolve(data.result)
          }
        })
        const cdp = (method, params = {}) =>
          new Promise((resolve, reject) => {
            const id = ++sequence
            pending.set(id, { resolve, reject })
            ws.send(JSON.stringify({ id, method, params }))
          })
        const evaluate = async (expression) => {
          const result = await cdp('Runtime.evaluate', {
            expression,
            awaitPromise: true,
            returnByValue: true,
          })
          if (result.exceptionDetails)
            throw new Error(JSON.stringify(result.exceptionDetails))
          return result.result.value
        }
        const waitFor = async (expression) => {
          for (let i = 0; i < 140; i++) {
            if (await evaluate(expression)) return
            await delay(150)
          }
          throw new Error(
            `Browser condition timed out: ${expression}\n${await evaluate('document.body.innerText')}\n${logs}`,
          )
        }
        const click = async (text) => {
          await evaluate(
            `(() => { const el = [...document.querySelectorAll('button,a')].find(e => e.textContent.trim() === ${JSON.stringify(text)}); if (!el) throw Error('Missing button: '+${JSON.stringify(text)}); el.click() })()`,
          )
          await delay(100)
        }
        const fill = async (selector, value) => {
          await evaluate(
            `(() => { const el = document.querySelector(${JSON.stringify(selector)}); if (!el) throw Error('Missing input'); Object.getOwnPropertyDescriptor(el.tagName === 'SELECT' ? HTMLSelectElement.prototype : HTMLInputElement.prototype, 'value').set.call(el, ${JSON.stringify(value)}); el.dispatchEvent(new Event(el.tagName === 'SELECT' ? 'change' : 'input', { bubbles: true })); })()`,
          )
          await delay(80)
        }
        const navigate = async (path) => {
          await cdp('Page.navigate', { url: origin + path })
          await waitFor(
            `location.pathname === ${JSON.stringify(path.split('?')[0])} && document.readyState === 'complete' && document.querySelector('.admin-main h1') !== null`,
          )
        }
        const screenshot = async (name) => {
          const result = await cdp('Page.captureScreenshot', {
            format: 'png',
            captureBeyondViewport: false,
          })
          await writeFile(
            `${artifactDir}/${name}.png`,
            Buffer.from(result.data, 'base64'),
          )
        }
        await cdp('Network.enable')
        await cdp('Network.setCookie', {
          name: 'railgo_access',
          value: 'admin',
          url: origin,
          httpOnly: true,
        })
        await cdp('Emulation.setDeviceMetricsOverride', {
          width: 1440,
          height: 1000,
          deviceScaleFactor: 1,
          mobile: false,
        })
        await navigate('/admin')
        await screenshot('overview-desktop')
        assert.equal(
          await evaluate(
            `getComputedStyle(document.querySelector('.admin-shell')).backgroundColor`,
          ),
          'rgb(24, 24, 24)',
        )
        await navigate('/admin/vehicles/new')
        for (const [name, value] of Object.entries({
          code: 'SE2',
          name: 'Tàu SE2',
          operator: 'Đường sắt Việt Nam',
        }))
          await fill(`input[name="${name}"]`, value)
        await click('Tạo & cấu hình ghế')
        await waitFor(
          `location.pathname === '/admin/vehicles/${newVehicleId}' && document.body.innerText.includes('Thêm khu vực')`,
        )
        await click('Thêm khu vực')
        await waitFor(`document.querySelector('dialog[open]') !== null`)
        await fill('dialog input[name="code"]', 'C02')
        await fill('dialog input[name="name"]', 'Toa số 2')
        await click('Lưu thay đổi')
        await waitFor(
          `document.querySelector('dialog[open]') === null && document.querySelector('.visual-cell') !== null`,
        )
        await evaluate(`document.querySelector('.visual-cell').click()`)
        await waitFor(
          `document.querySelector('.visual-cell.has-seat') !== null`,
        )
        await screenshot('vehicle-seats-desktop')
        await navigate(`/admin/trips/new?vehicle=${newVehicleId}`)
        await waitFor(
          `document.querySelector('select[name="routeId"]')?.options.length > 1`,
        )
        assert.equal(
          await evaluate(`document.querySelector('select[name="vehicleId"]')`),
          null,
        )
        await fill('input[maxlength="40"]', 'SE2-20261101')
        await fill('select[name="routeId"]', routeId)
        await fill('select[name="originStationId"]', stationIds[0])
        await fill('select[name="destinationStationId"]', stationIds[1])
        await fill('input[name="departureAt"]', '2026-11-01T08:00')
        await fill('input[name="arrivalAt"]', '2026-11-02T12:00')
        await waitFor(`document.querySelector('input[type="number"]') !== null`)
        await fill('input[type="number"]', '850000')
        await screenshot('trip-review-desktop')
        await click('Tạo chuyến & khởi tạo ghế')
        await waitFor(
          `location.pathname === '/admin/trips/${tripId}' && document.body.innerText.includes('Thông tin & vận hành')`,
        )
        const created = calls.findLast(
          (call) => call.path === 'trips' && call.method === 'POST',
        )
        assert.equal(created.body.vehicleId, newVehicleId)
        assert.equal(created.body.status, 'SCHEDULED')
        assert.equal(created.body.departureAt, '2026-11-01T01:00:00.000Z')
        assert.equal(created.body.stops, undefined)
        assert.equal(created.body.originStationId, stationIds[0])
        assert.equal(created.body.destinationStationId, stationIds[1])
        assert.equal(created.body.fares[0].amount, 850000)
        assert.equal(
          created.body.seats,
          undefined,
          'backend initializes seats; frontend never submits a seat snapshot',
        )
        await click('Ghế trong chuyến')
        await waitFor(`document.body.innerText.includes('Chọn một ghế để xem chi tiết.')`)
        await screenshot('trip-seats-desktop')
        assert.ok(
          await evaluate(
            `document.body.innerText.includes('Chọn một ghế để xem chi tiết.')`,
          ),
        )
        for (const path of [
          '/admin/vehicles',
          '/admin/routes',
          '/admin/stations',
          `/admin/routes/${routeId}`,
          '/admin/trips',
        ])
          await navigate(path)
        await cdp('Emulation.setDeviceMetricsOverride', {
          width: 390,
          height: 844,
          deviceScaleFactor: 1,
          mobile: true,
        })
        await navigate('/admin')
        await screenshot('overview-mobile')
        assert.ok(
          await evaluate('document.documentElement.scrollWidth <= 390'),
          'mobile overview fits viewport',
        )
        await navigate(`/admin/vehicles/${newVehicleId}?tab=sections`)
        await waitFor(
          `document.querySelector('.visual-cell.has-seat') !== null`,
        )
        await screenshot('vehicle-seats-mobile')
        assert.ok(
          await evaluate('document.documentElement.scrollWidth <= 390'),
          'mobile vehicle editor fits viewport',
        )
        t.diagnostic(`Browser screenshots saved in ${artifactDir}`)
      },
    )
  },
)
