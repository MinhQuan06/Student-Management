# Student Management App (Android + Firebase Firestore)

Ứng dụng quản lý thông tin sinh viên thời gian thực (Realtime) xây dựng bằng **Java (Android)** và **Google Firebase (Authentication + Cloud Firestore)** cho đồ án giữa kỳ môn *Phát triển ứng dụng di động (503074)*.

---

## 1. Tính năng chính

### Phân quyền 3 vai trò (RBAC)
- **Admin:** Toàn quyền quản lý Người dùng (CRUD + Lịch sử đăng nhập), quản lý Sinh viên & Chứng chỉ (CRUD + Import/Export CSV/Excel), sửa thông tin cá nhân & đổi ảnh đại diện.
- **Manager:** Toàn quyền quản lý Sinh viên & Chứng chỉ (CRUD, tìm kiếm/sắp xếp đa tiêu chí, Import/Export CSV/Excel) và đổi ảnh đại diện. Không truy cập tab quản lý người dùng.
- **Employee:** Chỉ xem danh sách sinh viên, chi tiết sinh viên và chứng chỉ; chỉ được phép đổi ảnh đại diện của bản thân.

### Quản lý Tài khoản & Người dùng
- Đăng nhập bằng Firebase Authentication (chặn đăng nhập nếu trạng thái tài khoản là `Locked`).
- Tự động lưu lịch sử đăng nhập (`user/{uid}/login_history`) và cho phép Admin xem lịch sử đăng nhập từng tài khoản.
- Đổi mật khẩu (có xác thực lại mật khẩu cũ) và đăng xuất.
- Đổi ảnh đại diện (tất cả người dùng) đồng bộ realtime qua Firestore.
- Admin thêm/sửa/xóa người dùng (tạo tài khoản Auth mới qua secondary `FirebaseApp` không làm đăng xuất Admin).

### Quản lý Sinh viên & Chứng chỉ
- Xem danh sách sinh viên realtime từ Firestore.
- Thêm / Sửa / Xóa sinh viên.
- Tìm kiếm đa tiêu chí (theo tên, mã SV, email, SĐT kết hợp lọc theo **Lớp** và **Ngành**).
- Sắp xếp theo nhiều tiêu chí (Tên A–Z / Z–A, GPA Cao–Thấp / Thấp–Cao, Mã SV, Lớp).
- Xem chi tiết sinh viên và quản lý danh sách chứng chỉ (`students/{studentId}/certificates`): Xem / Thêm / Sửa / Xóa.

### Import / Export dữ liệu (CSV tương thích Excel)
- Xuất/nhập danh sách **Sinh viên** và **Chứng chỉ** định dạng CSV (UTF-8 with BOM, mở trực tiếp trên Microsoft Excel không lỗi tiếng Việt).

---

## 2. Cấu trúc dữ liệu Firestore

- `user/{uid}`: `id`, `userID`, `name`, `email`, `phone`, `age`, `role` (`Admin` | `Manager` | `Employee`), `status` (`Normal` | `Locked`), `avatarBase64`
  - `user/{uid}/login_history/{historyId}`: `id`, `userId`, `loginTime` (`Timestamp`), `deviceInfo`
- `students/{studentId}`: `id`, `studentCode`, `fullName`, `email`, `phone`, `className`, `major`, `dateOfBirth`, `gpa`
  - `students/{studentId}/certificates/{certId}`: `id`, `name`, `issuer`, `issuedDate`, `description`

---

## 3. Hướng dẫn chạy ứng dụng

1. Mở thư mục `Student-Management` bằng **Android Studio**.
2. Đảm bảo đã có file `app/google-services.json` kết nối tới Firebase Project đã bật **Firebase Authentication (Email/Password)** và **Cloud Firestore**.
3. Chạy Gradle Sync và build ứng dụng trên Android Emulator hoặc thiết bị thật (Android 7.0 / API 24 trở lên).

### Tài khoản Admin mặc định (Điền trước khi nộp bài)
> ⚠️ Nhớ cập nhật thông tin tài khoản Admin/Manager/Employee thực tế của dự án Firebase của nhóm tại đây trước khi nộp cho giảng viên:
- **Admin:** `<admin-email>` / `<admin-password>`
- **Manager:** `<manager-email>` / `<manager-password>`
- **Employee:** `<employee-email>` / `<employee-password>`

---

## 4. Định dạng file CSV mẫu để Import

### File `students.csv`
```csv
studentCode,fullName,email,phone,className,major,dateOfBirth,gpa
52400001,Nguyen Van A,52400001@student.tdtu.edu.vn,0901234567,220501,Computer Science,15/05/2004,3.65
52400002,Tran Thi B,52400002@student.tdtu.edu.vn,0912345678,220502,Software Engineering,20/08/2004,3.80
```

### File `certificates.csv`
```csv
name,issuer,issuedDate,description
IELTS 7.5,British Council,10/10/2025,Overall 7.5
AWS Cloud Practitioner,Amazon Web Services,12/01/2026,Score 890/1000
```
