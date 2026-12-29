# SafeNote – Tài liệu dự án


| File | Nội dung |
|---|---|
| [01-requirements.md](01-requirements.md) | Phạm vi, yêu cầu chức năng và phi chức năng |
| [02-business-rules.md](02-business-rules.md) | Quy tắc nghiệp vụ |
| [03-data-model.md](03-data-model.md) | Model, bảng Room, truy vấn |
| [04-api-contracts.md](04-api-contracts.md) | Interface giữa giao diện và dữ liệu |
| [05-backup-format.md](05-backup-format.md) | Định dạng JSON và luồng khôi phục |
| [06-security.md](06-security.md) | PIN, sinh trắc học, khóa ứng dụng |
| [07-architecture.md](07-architecture.md) | Kiến trúc và cấu trúc mã nguồn |
| [08-test-cases.md](08-test-cases.md) | Ca kiểm thử nghiệm thu |

## Quy ước
- Mã yêu cầu `FR-xx`, `NFR-xx`; mã quy tắc `BR-xx`; mã kiểm thử `TC-xx`.
- Thay đổi interface, schema hoặc định dạng sao lưu phải sửa tài liệu trong cùng Pull Request và được thành viên còn lại duyệt.
- Các tài liệu này chưa đối chiếu với mã nguồn hiện có. Khi khác với code của `NoteRepository` hoặc model đang dùng, hai thành viên thống nhất rồi cập nhật.
