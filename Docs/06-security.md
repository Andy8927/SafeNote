# Bảo mật

## Phạm vi bảo vệ
Chỉ Android; bản Web không có khóa ứng dụng.

Khóa ứng dụng ngăn người cầm máy mở app xem ghi chú. **Không** mã hóa database, ảnh hay file sao lưu, nên không chống được người truy cập được bộ nhớ (ví dụ máy đã root).

## AppSecurity (DataStore trong vùng riêng)
| Trường | Ghi chú |
|---|---|
| `pinHash`, `salt` | Base64 |
| `iterations` | Lưu kèm để sau này tăng được |
| `lockEnabled`, `biometricEnabled` | Boolean |
| `failedAttempts`, `lockedUntil` | Cho BR-18 |

## PIN
- Đúng 6 chữ số (BR-23).
- PBKDF2WithHmacSHA256, salt ngẫu nhiên 16 byte (`SecureRandom`), hash 256 bit. Thuật toán này có sẵn từ Android API 26; kiểm tra `minSdk`.
- Số vòng: đo trên máy thật, chọn mức cao nhất mà mỗi lần kiểm tra dưới khoảng 500 ms, không thấp hơn 100.000.
- So sánh hash bằng `MessageDigest.isEqual`.
- PIN 6 chữ số vẫn dò được nếu lộ hash, nên đây là giới hạn cần nêu trong báo cáo.

## Sinh trắc học
- Dùng `androidx.biometric`, yêu cầu `BIOMETRIC_STRONG`, có nút "Dùng PIN".
- Cần `FragmentActivity`.
- Không khả dụng hoặc chưa đăng ký thì quay về PIN.

## Thời điểm khóa
- Khi mở app lạnh và khi quay lại từ nền.
- Ngoại lệ: đang mở trình chọn ảnh hoặc chọn file do chính app gọi, nếu không người dùng bị khóa giữa lúc đính kèm ảnh hay sao lưu.
- Khi đang khóa, không dựng màn hình ghi chú phía sau.

## Đề xuất thêm
- `android:allowBackup="false"` để hệ thống không tự sao lưu dữ liệu app ra ngoài.
- `FLAG_SECURE` khi bật khóa, để nội dung không hiện ở màn hình đa nhiệm (cũng chặn chụp màn hình).
