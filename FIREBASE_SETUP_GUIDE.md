# 🔥 Hướng dẫn kết nối Firebase - SpendingTracker

## Bước 1: Tạo Firebase Project

1. Truy cập [https://console.firebase.google.com](https://console.firebase.google.com)
2. Nhấn **"Add project"** → Đặt tên (ví dụ: `SpendingTracker`)
3. Tắt Google Analytics nếu không cần → **Create project**

---

## Bước 2: Thêm Android App vào Firebase

1. Trong Firebase Console → nhấn biểu tượng **Android**
2. Điền **Package name**: `com.example.spendingtracker`
3. Nhấn **Register app**
4. **Tải file `google-services.json`** → Copy vào thư mục `app/` của project
5. Nhấn Next qua các bước còn lại (dependencies đã có sẵn trong code)

---

## Bước 3: Bật Authentication

1. Firebase Console → **Authentication** → **Get started**
2. Chọn tab **Sign-in method**
3. Bật **Email/Password** → Enable → Save

---

## Bước 4: Tạo Firestore Database

1. Firebase Console → **Firestore Database** → **Create database**
2. Chọn **Start in test mode** (cho phép đọc/ghi tự do trong 30 ngày)
3. Chọn region gần nhất (ví dụ: `asia-southeast1` cho Đông Nam Á)
4. Nhấn **Enable**

### Cấu hình Security Rules (sau khi test):
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
      
      match /expenses/{expenseId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
      
      match /budgets/{budgetId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
  }
}
```

---

## Bước 5: Bật Firebase Storage (cho ảnh hóa đơn)

1. Firebase Console → **Storage** → **Get started**
2. Chọn **Start in test mode** → Next → Done

### Storage Rules:
```
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /expenses/{userId}/{allPaths=**} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

---

## Bước 6: Build & Run

1. Mở project trong **Android Studio**
2. Đảm bảo file `google-services.json` đã nằm trong `app/`
3. **Sync Gradle** (File → Sync Project with Gradle Files)
4. Run app trên emulator hoặc thiết bị thật

---

## Cấu trúc dữ liệu Firestore

```
users/
  {uid}/
    displayName: "Nguyễn Văn A"
    email: "a@gmail.com"
    photoUrl: "https://..."
    currency: "VND"
    createdAt: 1234567890
    
    expenses/
      {docId}/
        title: "Cơm trưa"
        amount: 45000
        category: "Ăn uống"
        type: "expense"
        date: 1234567890
        note: "..."
        imageUrl: "https://storage.googleapis.com/..."
        userId: "{uid}"
    
    budgets/ (còn lưu local Room, sẽ migrate sau)
```

---

## Các tính năng đã nâng cấp

| Tính năng | Trước | Sau |
|-----------|-------|-----|
| Lưu trữ | Room (local) | Firebase Firestore (cloud) |
| Đăng nhập | ❌ | ✅ Email/Password |
| Đăng ký | ❌ | ✅ + lưu profile |
| Tab Cá nhân | ❌ | ✅ Sửa tên, avatar, đổi pass |
| Ảnh hóa đơn | Local file | Firebase Storage URL |
| Sync đa thiết bị | ❌ | ✅ Real-time |
| Reset mật khẩu | ❌ | ✅ qua Email |

---

## Lưu ý

- **Budgets (hũ chi tiêu)** vẫn lưu local Room để tránh phức tạp - có thể migrate lên Firestore sau
- File `google-services.json` **không được commit lên git** (thêm vào `.gitignore`)
- Sau 30 ngày test mode, cần cập nhật Security Rules
