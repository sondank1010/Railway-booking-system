import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { test } from 'node:test'
import ts from 'typescript'
const source = await readFile(
  new URL('../lib/admin/trip-plan.ts', import.meta.url),
  'utf8',
)
const compiled = ts.transpileModule(source, {
  compilerOptions: {
    module: ts.ModuleKind.ESNext,
    target: ts.ScriptTarget.ES2022,
  },
}).outputText
const { readiness, validateSchedules, buildFares, activeSeatClasses } =
  await import(
    `data:text/javascript;base64,${Buffer.from(compiled).toString('base64')}`
  )
const route = {
  isActive: true,
  transportType: 'RAILWAY',
  stops: [{ stopSequence: 1 }, { stopSequence: 2 }],
}
const vehicle = { status: 'ACTIVE', vehicleType: 'TRAIN' }
const seat = { seatLabel: 'C01-01', seatClass: 'STANDARD', active: true }
test('trip readiness rejects cross-section label collisions but ignores inactive seats', () => {
  assert.throws(
    () => readiness(route, vehicle, [seat, { ...seat, sectionId: 'other' }]),
    /Trùng nhãn/,
  )
  assert.doesNotThrow(() =>
    readiness(route, vehicle, [seat, { ...seat, active: false }]),
  )
  assert.throws(
    () => readiness(route, { ...vehicle, vehicleType: 'BUS' }, [seat]),
    /không phù hợp/,
  )
  assert.throws(
    () => readiness(route, vehicle, [{ ...seat, active: false }]),
    /chưa có ghế/,
  )
  assert.deepEqual(
    activeSeatClasses([seat, { ...seat, seatClass: 'VIP', active: false }]),
    ['STANDARD'],
  )
})
test('schedule validates overnight travel, missing times and reverse chronology', () => {
  const valid = [
    { stopSequence: 1, arriveAt: '', departureAt: '2026-11-01T23:00' },
    { stopSequence: 2, arriveAt: '2026-11-02T01:00', departureAt: '' },
  ]
  assert.doesNotThrow(() => validateSchedules(valid))
  assert.throws(
    () =>
      validateSchedules([
        valid[0],
        { ...valid[1], arriveAt: '2026-11-01T22:00' },
      ]),
    /phải sau/,
  )
  assert.throws(
    () => validateSchedules([valid[0], { ...valid[1], arriveAt: '' }]),
    /Nhập đủ/,
  )
})
test('fare generation uses actual stop sequences and never treats blanks as free tickets', () => {
  const schedules = [
    { stopSequence: 2 },
    { stopSequence: 7 },
    { stopSequence: 10 },
  ]
  assert.deepEqual(
    buildFares(schedules, ['STANDARD'], {
      '2:10:STANDARD': '150000.50',
      '2:7:STANDARD': '',
    }),
    [
      {
        originSequence: 2,
        destinationSequence: 10,
        seatClass: 'STANDARD',
        amount: 150000.5,
      },
    ],
  )
  for (const amount of ['0', '-100', '1.001', 'NaN', '10000000000', '1e5'])
    assert.throws(
      () => buildFares(schedules, ['STANDARD'], { '2:7:STANDARD': amount }),
      /Giá vé/,
    )
  assert.throws(() => buildFares(schedules, ['STANDARD'], {}), /ít nhất một/)
})
