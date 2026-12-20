# Hướng dẫn biên dịch (Build) Mod Mochi V2 — Minecraft 1.21.11 (Fabric, Java 21)

## Cách 1: Build trực tiếp trên máy (Khuyến nghị)
1. Cài **Java 21 JDK** (ví dụ: Eclipse Temurin 21).
2. Cài **Gradle 8.14** (hoặc tạo wrapper bằng `gradle wrapper --gradle-version 8.14`).
3. Mở terminal tại thư mục dự án này và chạy:
   ```bash
   gradle build
   ```
   *(hoặc `./gradlew build` sau khi đã tạo wrapper)*
4. Lấy file `.jar` thành phẩm (đã remap sẵn để thả vào thư mục `mods/` của Minecraft Fabric 1.21.11) tại:
   ```
   build/libs/mochi-v2-mod-1.21.11-1.0.0.jar
   ```
   *(Không dùng file `-sources.jar`)*

## Cách 2: Tự động Build qua GitHub Actions (Không cần cài Java/Gradle trên máy)
1. Tạo 1 repository mới trên GitHub và upload toàn bộ thư mục dự án này lên nhánh `main`.
2. Vào tab **Actions** -> chọn workflow **Build Mochi V2 Fabric Mod (1.21.11)**.
3. Khi chạy xong, tải artifact `mochi-v2-mod-1.21.11-jar` về và bỏ vào thư mục `mods/`.

## Cách test nhanh trong game
- Cài **Fabric Loader >= 0.18.0** + **Fabric API (1.21.11)** vào Minecraft 1.21.11.
- Vào game gõ lệnh:
  - `/mochi give` : Nhận Trái Mochi V2 (hoặc kích hoạt thẳng nếu thêm tham số).
  - `/mochi clear` : Xóa năng lực Mochi V2 và reset cooldown.
- Ăn **Trái Mochi V2 (Awakened Dough Fruit)** để kích hoạt năng lực.
- Điều khiển:
  - `Chuột trái (M1)` (khi tay không): Combo 3 nhịp **Unstoppable Donuts**
  - `Z` (giữ ~1.2s rồi thả): **Missile Jab**
  - `X`: **Pastry River**
  - `C`: **Piercing Clothesline** (5 pha: Lăn bánh xe -> Tóm khóa cứng & I-frame -> Xoay lốc xoáy 3D -> Kéo vút & Quật đất -> Impact Frame + Sét Haki + Đá vỡ 3D)
  - `V` (bấm hoặc giữ ~4s): **Dough Fist Fusillade** (Mái vòm 6–8 Donut + 16 Hit liên hoàn + Crater)
  - `F` (giữ hoặc bật/tắt): **Scorching Donut** (Bánh xe gai tốc độ, lướt nước không chìm)
