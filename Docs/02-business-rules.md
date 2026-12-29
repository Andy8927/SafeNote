# Quy tắc nghiệp vụ

Số ảnh, độ dài PIN, cách tìm, lọc và khôi phục đã chốt. Các giới hạn số còn lại là đề xuất.

## Ghi chú
- **BR-01** Ghi chú phải có ít nhất tiêu đề, nội dung hoặc ảnh. Ghi chú trống không được lưu.
- **BR-02** Tiêu đề tối đa 200 ký tự, nội dung tối đa 20.000 ký tự. Tiêu đề được cắt khoảng trắng hai đầu.
- **BR-03** Tiêu đề trống thì danh sách hiển thị "Không có tiêu đề" (không lưu chuỗi này vào database).
- **BR-04** `createdAt` đặt một lần. `updatedAt` đổi khi người dùng lưu thay đổi về tiêu đề, nội dung, ảnh hoặc thẻ của ghi chú. Mở xem không đổi.
- **BR-05** Xóa ghi chú phải xác nhận và là xóa vĩnh viễn.

## Thẻ
- **BR-06** Tên thẻ dài 1–30 ký tự sau khi cắt khoảng trắng.
- **BR-07** Tên thẻ không trùng, không phân biệt hoa thường (`Học` và `học` là một).
- **BR-08** Màu ở dạng `#RRGGBB`, chọn từ bảng màu có sẵn.
- **BR-09** Một ghi chú có nhiều thẻ, một thẻ dùng cho nhiều ghi chú, không gắn trùng.
- **BR-10** Xóa thẻ chỉ gỡ liên kết, không xóa ghi chú và không đổi `updatedAt`.

## Tìm kiếm
- **BR-11** Từ khóa khớp một phần tiêu đề, nội dung hoặc tên thẻ, không phân biệt hoa thường, có phân biệt dấu (`dai` không khớp `Đại`).
- **BR-12** Từ khóa và bộ lọc thẻ áp dụng đồng thời. Từ khóa trống nghĩa là không lọc theo chữ. Chọn nhiều thẻ thì ghi chú chỉ cần có ít nhất một thẻ đã chọn.

## Hình ảnh
- **BR-13** Mỗi ghi chú tối đa 1 ảnh: JPG, PNG hoặc WebP, ảnh gốc tối đa 10 MB. Ảnh chỉ có trên Android.
- **BR-14** App lưu bản sao đã thu nhỏ (cạnh dài tối đa 1600 px, JPEG 80%), không phụ thuộc ảnh gốc.
- **BR-15** Đổi ảnh, gỡ ảnh, xóa ghi chú hoặc hủy chỉnh sửa thì xóa file không còn dùng.

## Khóa ứng dụng
Chỉ áp dụng trên Android.

- **BR-23** PIN gồm đúng 6 chữ số, nhập hai lần khi đặt hoặc đổi.
- **BR-16** Phải đặt PIN trước khi bật khóa hoặc sinh trắc học.
- **BR-17** Đổi PIN hoặc tắt khóa phải nhập PIN hiện tại.
- **BR-18** Sai 5 lần liên tiếp thì khóa nhập 30 giây; số lần sai vẫn giữ khi mở lại app.
- **BR-19** Quên PIN thì không lấy lại được. Cách duy nhất là xóa dữ liệu app rồi khôi phục từ bản sao lưu.

## Sao lưu và khôi phục
Chỉ áp dụng trên Android.

- **BR-20** File sao lưu không chứa PIN, hash, salt hay cài đặt khóa.
- **BR-21** File không hợp lệ thì từ chối toàn bộ, không khôi phục một phần.
- **BR-22** Khôi phục thay toàn bộ ghi chú và thẻ, chỉ thực hiện sau khi người dùng xác nhận.
