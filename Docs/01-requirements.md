# Yêu cầu

## 1. Mục tiêu
Sổ tay ghi chú cá nhân có phân loại và khóa bảo vệ, chạy offline, không cần tài khoản. Người dùng: sinh viên và cá nhân.

### Nền tảng
| Nền tảng | Phạm vi |
|---|---|
| Android | Đủ FR-01 đến FR-10 |
| Web | Ghi chú dạng văn bản (FR-01 đến FR-04, FR-08), thẻ (FR-05), tìm kiếm (FR-06). Không có ảnh, khóa ứng dụng, sao lưu, khôi phục |

## 2. Yêu cầu chức năng (MVP)
| Mã | Yêu cầu | Tiêu chí chấp nhận | Chính |
|---|---|---|---|
| FR-01 | Tạo ghi chú (tiêu đề, nội dung, tối đa 1 ảnh) | Lưu xong xuất hiện ở đầu danh sách | Thịnh |
| FR-02 | Xem danh sách | Sắp xếp theo `updatedAt` giảm dần | Thịnh |
| FR-03 | Sửa ghi chú | Đổi được tiêu đề, nội dung, ảnh, thẻ | Thịnh |
| FR-04 | Xóa ghi chú | Có xác nhận; liên kết thẻ và ảnh bị xóa | Cả hai |
| FR-05 | Phân loại bằng thẻ | Tạo, sửa, xóa, gắn, gỡ thẻ | Cả hai |
| FR-06 | Tìm kiếm | Theo tiêu đề, nội dung, tên thẻ (có phân biệt dấu); chọn nhiều thẻ thì hiện ghi chú có ít nhất một thẻ | Cả hai |
| FR-07 | Khóa ứng dụng | PIN 6 chữ số hoặc sinh trắc học; bật, tắt, đổi PIN | Thuận (logic), Thịnh (UI) |
| FR-08 | Lưu dữ liệu | Còn nguyên sau khi đóng và mở lại | Thuận |
| FR-09 | Sao lưu | Xuất JSON gồm ghi chú, thẻ, ảnh | Thuận |
| FR-10 | Khôi phục | Kiểm tra file, xác nhận, rồi thay toàn bộ dữ liệu | Thuận |

## 3. Yêu cầu phi chức năng (đề xuất)
| Mã | Yêu cầu |
|---|---|
| NFR-01 | Mọi chức năng MVP hoạt động không cần Internet |
| NFR-02 | Đọc ghi dữ liệu không chạy trên main thread |
| NFR-03 | Với 500 ghi chú, mở danh sách và tìm kiếm dưới 1 giây |
| NFR-04 | Không lưu hoặc ghi log PIN dạng văn bản thuần; không log nội dung ghi chú |
| NFR-05 | Lỗi đọc ghi hiện thông báo, ứng dụng không crash |
| NFR-06 | Khôi phục thất bại thì dữ liệu cũ vẫn nguyên |

## 4. Ngoài phạm vi MVP
Đăng nhập Google, Google Drive, đồng bộ nhiều thiết bị, khóa từng ghi chú, nhắc nhở, thùng rác, tùy chỉnh giao diện, mã hóa database và ảnh.

## 5. Lưu ý
| # | Nội dung | Quyết định |
|---|---|---|
| 1 | Phạm vi Web | Android đủ MVP; Web chỉ ghi chú, thẻ, tìm kiếm |
| 2 | Số ảnh mỗi ghi chú | 1 |
| 3 | Cách khôi phục | Thay toàn bộ, có xác nhận |
| 4 | Độ dài PIN | 6 chữ số |
| 5 | Tìm kiếm không dấu | Không làm trong MVP |
| 6 | Lọc nhiều thẻ | Ghi chú có ít nhất một thẻ đã chọn |
