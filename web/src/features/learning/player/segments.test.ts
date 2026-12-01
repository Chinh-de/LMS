import { expect, test } from 'vitest'
import { SegmentCollector } from './segments'

function play(collector: SegmentCollector, from: number, to: number) {
  for (let time = from; time <= to; time += 0.5) collector.tick(time)
}

test('chỉ tính phần phát liên tục, tua đi không được tính là đã xem', () => {
  const collector = new SegmentCollector()
  play(collector, 0, 10)
  play(collector, 90, 100)

  expect(collector.drain()).toEqual([
    { from: 0, to: 10 },
    { from: 90, to: 100 },
  ])
})

test('tua lùi mở một đoạn mới', () => {
  const collector = new SegmentCollector()
  play(collector, 20, 30)
  play(collector, 5, 8)

  expect(collector.drain()).toEqual([
    { from: 20, to: 30 },
    { from: 5, to: 8 },
  ])
})

test('sau khi gửi, đoạn đang phát được nối tiếp mà không gửi lại phần cũ', () => {
  const collector = new SegmentCollector()
  play(collector, 0, 10)
  collector.drain()
  play(collector, 10.5, 15)

  expect(collector.drain()).toEqual([{ from: 10, to: 15 }])
  expect(collector.drain()).toEqual([])
})

test('bỏ đoạn ngắn hơn một giây', () => {
  const collector = new SegmentCollector()
  collector.tick(4.1)
  collector.tick(4.6)

  expect(collector.drain()).toEqual([])
})
