export type Segment = { from: number; to: number }

// Hai mẫu cách nhau quá mức này là người xem vừa tua; 2x tốc độ vẫn nằm trong ngưỡng
const MAX_STEP_SECONDS = 2

/** Gom các mẫu thời gian khi video đang phát thành những đoạn đã thực sự xem (giây nguyên). */
export class SegmentCollector {
  private done: Segment[] = []
  private start: number | null = null
  private last = 0

  tick(time: number) {
    if (this.start !== null && time >= this.last && time - this.last <= MAX_STEP_SECONDS) {
      this.last = time
      return
    }
    this.close()
    this.start = time
    this.last = time
  }

  /** Lấy các đoạn chưa gửi; đoạn đang phát tiếp tục từ điểm vừa lấy. */
  drain(): Segment[] {
    this.close()
    if (this.start !== null) this.start = Math.floor(this.last)
    const result = this.done
    this.done = []
    return result
  }

  private close() {
    if (this.start === null) return
    const segment = { from: Math.floor(this.start), to: Math.floor(this.last) }
    if (segment.to > segment.from) this.done.push(segment)
  }
}
