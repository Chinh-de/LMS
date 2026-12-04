// Đo tải: API (p95 < 300 ms) và phát HLS (200 luồng).
// Chạy: k6 run -e SEED_PASSWORD=... -e ASSET_ID=... [-e SCENARIO=api|hls] infra/loadtest/lms.js
import http from 'k6/http'
import { check, sleep } from 'k6'
import { Counter, Trend } from 'k6/metrics'

const BASE = __ENV.BASE_URL || 'http://localhost:8080/api/v1'
const ORIGIN = BASE.replace(/\/api\/v1$/, '')
const segmentBytes = new Counter('hls_bytes')
const segmentTime = new Trend('hls_segment_ms', true)
const stalled = new Counter('hls_stalled')

const all = {
  api: {
    executor: 'constant-vus', vus: Number(__ENV.API_VUS || 50), duration: __ENV.API_DURATION || '2m',
    exec: 'api', tags: { kind: 'api' },
  },
  hls: {
    executor: 'ramping-vus', exec: 'hls', tags: { kind: 'hls' },
    stages: [
      { duration: '30s', target: Number(__ENV.HLS_VUS || 200) },
      { duration: __ENV.HLS_DURATION || '90s', target: Number(__ENV.HLS_VUS || 200) },
      { duration: '10s', target: 0 },
    ],
  },
}
const picked = __ENV.SCENARIO ? { [__ENV.SCENARIO]: all[__ENV.SCENARIO] } : all

export const options = {
  scenarios: picked,
  thresholds: {
    'http_req_duration{kind:api}': ['p(95)<300'],
    'http_req_failed{kind:api}': ['rate<0.01'],
    hls_segment_ms: ['p(95)<2000'],
    hls_stalled: ['count==0'],
  },
}

export function setup() {
  const login = http.post(`${BASE}/auth/login`, JSON.stringify({ email: 'giangvien@lms.test', password: __ENV.SEED_PASSWORD }),
    { headers: { 'Content-Type': 'application/json' } })
  if (login.status !== 200) throw new Error('đăng nhập thất bại: ' + login.status)
  const token = login.json('accessToken')
  const courses = http.get(`${BASE}/courses`)
  return { token, courseId: courses.json('items.0.id') }
}

export function api(data) {
  const auth = { headers: { Authorization: `Bearer ${data.token}` } }
  const pick = Math.random()
  if (pick < 0.4) check(http.get(`${BASE}/courses?q=`), { 'danh sách khóa': (r) => r.status === 200 })
  else if (pick < 0.7) check(http.get(`${BASE}/courses/mine`, auth), { 'khóa của tôi': (r) => r.status === 200 })
  else if (pick < 0.9) check(http.get(`${BASE}/enrollments`, auth), { 'đăng ký': (r) => r.status === 200 })
  else check(http.get(`${BASE}/courses/${data.courseId}/preview`), { 'giới thiệu khóa': (r) => r.status === 200 })
  sleep(0.5 + Math.random())
}

// Một học viên xem video: cấp token, lấy playlist, tải lần lượt từng segment đúng nhịp phát
export function hls(data) {
  const auth = { headers: { Authorization: `Bearer ${data.token}` } }
  const issued = http.post(`${BASE}/media/${__ENV.ASSET_ID}/playback`, null, { ...auth, tags: { kind: 'hls-setup' } })
  if (!check(issued, { 'cấp link': (r) => r.status === 200 })) { sleep(5); return }
  const master = http.get(ORIGIN + issued.json('playlistUrl'), { tags: { kind: 'hls-setup' } })
  const variantName = (master.body.match(/^(v720\.m3u8)$/m) || [])[1]
  const base = ORIGIN + issued.json('playlistUrl').replace(/index\.m3u8$/, '')
  const media = variantName ? http.get(base + variantName, { tags: { kind: 'hls-setup' } }) : master
  const lines = media.body.split('\n')
  let duration = 6
  for (let i = 0; i < lines.length; i++) {
    const line = lines[i].trim()
    const info = line.match(/^#EXTINF:([\d.]+)/)
    if (info) duration = Number(info[1])
    if (line && !line.startsWith('#')) {
      const started = Date.now()
      const segment = http.get(line.startsWith('http') ? line : base + line, { tags: { kind: 'hls-segment' }, responseType: 'binary' })
      const took = Date.now() - started
      segmentTime.add(took)
      if (segment.status !== 200) stalled.add(1)
      else {
        segmentBytes.add(segment.body.byteLength)
        // Tải chậm hơn thời lượng segment nghĩa là người xem bị giật
        if (took > duration * 1000) stalled.add(1)
      }
      sleep(Math.max(0, duration - took / 1000))
    }
  }
}
