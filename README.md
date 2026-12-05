# Lịch Âm – widget 5 ngày

Widget Android hiện hôm nay và 4 ngày tới: số dương lịch to ở trên, ngày/tháng âm lịch nhỏ ở dưới.

- Âm lịch tính offline theo thuật toán Hồ Ngọc Đức (GMT+7)
- Hôm nay được tô khung, Chủ nhật màu đỏ, mùng 1 và rằm màu cam
- Tự cập nhật widget sau 0h
- Bấm vào widget để mở app: xem 30 ngày tới, thêm widget bằng một chạm

## Cài đặt

Tải file `LichAm-x.y.z.apk` ở mục **Releases** rồi cài.

## CI/CD

- **Release** (`.github/workflows/release.yml`): mỗi lần push lên `main` → chạy test âm lịch, build APK đã ký, đăng GitHub Release `v0.1.<số commit>`. Giữ 10 bản mới nhất.
- **CI** (`.github/workflows/ci.yml`): mỗi pull request → test, lint, build bản debug.

## Tự cập nhật

Mỗi lần mở app (bấm vào widget), app kiểm tra Release mới nhất của repo này. Có bản mới thì hiện thông báo
**Cập nhật / Để sau**; bấm Cập nhật sẽ tải APK và mở trình cài đặt. Không có bản mới hoặc mất mạng thì không hiện gì.
Repo public nên không cần token. Mọi bản build ký cùng `keystore/release.jks` nên cài đè được.
