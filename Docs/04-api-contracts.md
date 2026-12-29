# API nội bộ

Ứng dụng không có server, "API" là các interface trong `commonMain`. Đây là **đề xuất**; `NoteRepository` đang có trong code cần được đối chiếu trước.

## Kết quả và lỗi
```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

enum class AppError {
    EMPTY_NOTE, TITLE_TOO_LONG, CONTENT_TOO_LONG,
    INVALID_TAG_NAME, DUPLICATE_TAG_NAME, NOT_FOUND,
    IMAGE_UNSUPPORTED, IMAGE_TOO_LARGE, INVALID_PIN_FORMAT,
    INVALID_BACKUP, UNSUPPORTED_BACKUP_VERSION,
    STORAGE, UNKNOWN
}
```

## Repository
```kotlin
interface NoteRepository {
    fun observeNotes(query: String = "", tagIds: Set<Long> = emptySet()): Flow<List<Note>>
    suspend fun getNote(id: Long): AppResult<Note>
    /** id = 0 thì tạo mới. Lưu cả thẻ trong một transaction. Trả về id. */
    suspend fun saveNote(note: Note): AppResult<Long>
    suspend fun deleteNote(id: Long): AppResult<Unit>
}

interface TagRepository {
    fun observeTags(): Flow<List<Tag>>
    suspend fun saveTag(tag: Tag): AppResult<Long>
    suspend fun deleteTag(id: Long): AppResult<Unit>
}
```
Gắn và gỡ thẻ: sửa `note.tags` rồi gọi `saveNote`. Repository tự đặt `createdAt`, `updatedAt`.

## Ảnh
`ImageStore`, khóa ứng dụng và sao lưu chỉ cài đặt trên Android.

```kotlin
interface ImageStore {
    suspend fun import(sourceUri: String): AppResult<String>   // trả tên file
    suspend fun read(path: String): AppResult<ByteArray>
    suspend fun delete(path: String): AppResult<Unit>
}
```
Giao diện mở trình chọn ảnh và đưa URI cho `import`.

## Khóa ứng dụng
```kotlin
data class LockState(val lockEnabled: Boolean, val biometricEnabled: Boolean, val hasPin: Boolean)

sealed interface PinResult {
    data object Ok : PinResult
    data class Wrong(val attemptsLeft: Int) : PinResult
    data class LockedOut(val retryAfterSeconds: Int) : PinResult
    data object Error : PinResult
}

interface AppLockService {
    val state: Flow<LockState>
    suspend fun setPin(newPin: String): AppResult<Unit>        // chưa có PIN; đúng 6 chữ số
    /** Giao diện kiểm tra newPin đủ 6 chữ số; sai định dạng trả PinResult.Error. */
    suspend fun changePin(oldPin: String, newPin: String): PinResult
    suspend fun verifyPin(pin: String): PinResult
    suspend fun setLockEnabled(enabled: Boolean, pin: String): PinResult
    suspend fun setBiometricEnabled(enabled: Boolean, pin: String): PinResult
}

enum class BiometricResult { SUCCESS, USE_PIN, NOT_AVAILABLE, NOT_ENROLLED, ERROR }

interface BiometricAuthenticator {                              // cài đặt ở androidMain
    suspend fun authenticate(): BiometricResult
}
```

## Sao lưu
```kotlin
data class BackupPreview(val noteCount: Int, val tagCount: Int, val exportedAt: Long)

interface BackupService {
    suspend fun export(targetUri: String): AppResult<BackupPreview>
    suspend fun inspect(sourceUri: String): AppResult<BackupPreview>  // chỉ đọc và kiểm tra
    suspend fun restore(sourceUri: String): AppResult<BackupPreview>  // kiểm tra lại, thay toàn bộ
}
```
