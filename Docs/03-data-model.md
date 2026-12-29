# Data model

## Quan hệ
```mermaid
erDiagram
    NOTE ||--o{ NOTE_TAG : has
    TAG ||--o{ NOTE_TAG : has
    NOTE { long id PK
           string title
           string content
           string imagePath "nullable"
           string searchText
           long createdAt
           long updatedAt }
    TAG { long id PK
          string name
          string nameKey UK
          string color }
    NOTE_TAG { long noteId PK
               long tagId PK }
```

## Domain model (`commonMain`)
```kotlin
data class Note(
    val id: Long = 0,            // 0 = chưa lưu
    val title: String,
    val content: String,
    val imagePath: String? = null, // tên file trong thư mục ảnh của app
    val createdAt: Long = 0,     // epoch millis UTC
    val updatedAt: Long = 0,
    val tags: List<Tag> = emptyList(),
)

data class Tag(val id: Long = 0, val name: String, val color: String)
```

## Entity Room 3 (`androidx.room3`)
```kotlin
@Entity(tableName = "notes", indices = [Index("updatedAt")])
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val imagePath: String?,
    val searchText: String,      // (title + "\n" + content).lowercase()
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "tags", indices = [Index(value = ["nameKey"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameKey: String,         // name.trim().lowercase()
    val color: String,
)

@Entity(
    tableName = "note_tags",
    primaryKeys = ["noteId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = NoteEntity::class, parentColumns = ["id"],
            childColumns = ["noteId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"],
            childColumns = ["tagId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("tagId")],
)
data class NoteTagEntity(val noteId: Long, val tagId: Long)
```

`searchText` và `nameKey` được tính trong Kotlin vì SQLite mặc định chỉ bỏ phân biệt hoa thường cho ký tự ASCII, không xử lý được "Đ", "Ơ".

## Truy vấn tìm kiếm
Giữ nguyên dấu tiếng Việt. Nhiều thẻ được lọc theo kiểu "hoặc".

`:q` đã được `lowercase()`; `:hasTags` là `false` khi không lọc thẻ.
```sql
SELECT * FROM notes n
WHERE (:q = ''
       OR instr(n.searchText, :q) > 0
       OR EXISTS (SELECT 1 FROM note_tags nt JOIN tags t ON t.id = nt.tagId
                  WHERE nt.noteId = n.id AND instr(t.nameKey, :q) > 0))
  AND (NOT :hasTags
       OR EXISTS (SELECT 1 FROM note_tags nt
                  WHERE nt.noteId = n.id AND nt.tagId IN (:tagIds)))
ORDER BY n.updatedAt DESC
```

## Lưu ngoài database
- **Ảnh (chỉ Android, tối đa 1 mỗi ghi chú):** file trong bộ nhớ riêng `images/<uuid>.jpg`. Không có bảng `Image`; tên và kích thước đọc từ file.
- **AppSecurity:** xem [06-security.md](06-security.md).

## Migration
Schema bắt đầu từ version 1, bật export schema. Sau khi đã có bản demo, mọi thay đổi schema phải có migration.
