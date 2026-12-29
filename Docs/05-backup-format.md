# Định dạng sao lưu (version 1)

Chỉ Android. Khôi phục **thay toàn bộ** dữ liệu, không gộp. Mỗi ghi chú tối đa 1 ảnh (`image` là một đối tượng, không phải mảng).

File UTF-8, tên gợi ý `safenote-backup-YYYYMMDD-HHmm.json`.

```json
{
  "version": 1,
  "exportedAt": 1798606800000,
  "tags": [
    { "id": 1, "name": "Học tập", "color": "#4CAF50" }
  ],
  "notes": [
    {
      "id": 1,
      "title": "Ôn SE114",
      "content": "Room, Compose",
      "createdAt": 1798606000000,
      "updatedAt": 1798606500000,
      "tagIds": [1],
      "image": { "fileName": "a1b2.jpg", "base64": "..." }
    }
  ]
}
```
`image` là `null` hoặc vắng mặt khi ghi chú không có ảnh. Chuỗi `base64` ở trên chỉ là chỗ giữ chỗ.

## Kiểm tra trước khi khôi phục
1. File không quá 100 MB (giới hạn đề xuất) và đọc được dưới dạng JSON.
2. `version` = 1. Lớn hơn thì báo `UNSUPPORTED_BACKUP_VERSION`.
3. Đủ trường bắt buộc, đúng kiểu; `id` không trùng.
4. Mọi `tagIds` có trong `tags`, không lặp.
5. Đúng giới hạn BR-01, BR-02, BR-06 đến BR-08.
6. Base64 giải mã được thành ảnh hợp lệ.

## Luồng khôi phục
1. Chọn file, gọi `inspect`.
2. Hiển thị số ghi chú, số thẻ, ngày xuất; cảnh báo dữ liệu hiện tại sẽ bị thay thế.
3. Người dùng xác nhận, gọi `restore`.
4. Ghi ảnh mới với tên file **do app tự sinh**, không dùng `fileName` trong file làm đường dẫn.
5. Trong một transaction: xóa dữ liệu cũ, chèn `tags`, `notes`, `note_tags`.
6. Thành công thì xóa ảnh cũ. Thất bại thì rollback và xóa ảnh vừa ghi.

## Khi xuất
Nếu file ảnh bị thiếu, vẫn xuất ghi chú (không có `image`) và báo cho người dùng. Ghi chú chỉ có ảnh bị thiếu thì thêm tiêu đề "Ảnh bị thiếu" để file vẫn thỏa BR-01.

## Hạn chế
File không mã hóa: ai có file đều đọc được. Giao diện phải cảnh báo trước khi xuất.
