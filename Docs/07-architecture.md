# Kiến trúc

Kotlin, Compose Multiplatform, Room 3, coroutines và Flow.

```mermaid
flowchart TD
    UI[Compose UI] --> VM[ViewModel]
    VM --> API[Interface trong commonMain]
    API --> DATA[Room repository]
    API --> PLAT[Android: ảnh, khóa, sinh trắc, file]
    DATA --> DB[(SQLite)]
```

## Cấu trúc package (đề xuất)
```
commonMain/
  domain/model/        Note, Tag, AppResult
  domain/repository/   interface
  data/local/          entity, dao, database
  data/repository/     cài đặt Room
  data/backup/         DTO, kiểm tra JSON
  ui/                  screen, component, navigation
androidMain/           DB builder, ImageStore, AppLock, Biometric, chọn file
webMain/               DB builder (web worker driver), không cài đặt ảnh, khóa, sao lưu
```

## Nguyên tắc
- UI không gọi DAO, không dùng API Android trong `commonMain`.
- ViewModel chỉ phụ thuộc interface, để thay được bằng bản fake khi phát triển và test.
- Web ẩn đính kèm ảnh, khóa ứng dụng, sao lưu và khôi phục (phạm vi đã chốt ở [01-requirements.md](01-requirements.md)).
- Branch riêng, Pull Request vào `main`.
