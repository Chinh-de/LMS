# shared

**Chủ:** Phúc (@minucedev). **Review chéo:** Huy (@HuyTrieuNg). Phần AI (`infrastructure/ai`) do Định sở hữu.

Kernel và hạ tầng chung, mọi module dùng được. Giữ nhỏ: chỉ đưa vào đây thứ mà **từ hai module trở lên** cần và
không thuộc nghiệp vụ của module nào.

- `kernel/`: `AggregateRoot`, `DomainEvent`, `IntegrationEvent`, các exception (`DomainException`,
  `NotFoundException`, `ForbiddenException`, `ConflictException`, `TooManyRequestsException`), `PageQuery`,
  `PageResult`, `Permission`. Java thuần.
- `application/`: port `UnitOfWork`, `EventPublisher`, `IdempotentConsumer`, `TextGenerator`.
- `infrastructure/`: bản Spring của các port trên, gửi lại event (ADR-0006), `ApiExceptionHandler`, PDF, AI.

Đổi bất cứ gì ở `kernel/` hay `application/` ảnh hưởng mọi module: cần issue `contract-change` và mọi chủ module duyệt.
