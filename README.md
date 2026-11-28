# TwistFlow Frontend (Java Swing)

Aplikasi desktop untuk Admin Produksi PT Simpul Tali Indonesia (TwistRope), Bogor.
Delapan layar: Dashboard, Order & Timeline, Sampel & Bahan, Pengrajin, Penugasan,
Distribusi Bahan, QC & Upah, Laporan Pemberdayaan.

## Menjalankan di NetBeans
1. File > Open Project > pilih folder `twistflow-frontend` (ikon Maven).
2. Clean and Build (butuh internet saat pertama kali untuk mengunduh FlatLaf).
3. Run. Kelas utama: `com.twistflow.App`.

## Struktur
- `model`        : data (record dan bean) yang dipakai layar dan Back End.
- `service`      : interface KONTRAK Front End dan Back End (satu per layar).
- `service/mock` : implementasi data tiruan. Back End menggantinya dengan implementasi asli.
- `view`         : layar Swing. `view/component` berisi komponen yang dipakai ulang.
- `util/Fmt`     : format angka dan tanggal gaya Indonesia.

## Serah terima ke Back End
Seluruh layar hanya memanggil interface di `com.twistflow.service`. Back End cukup membuat
kelas yang meng-implements interface itu (misalnya `JdbcOrderService`), lalu mengganti baris
`new MockXxxService()` di `view/MainFrame.java`. Layar tidak perlu diubah.

Aturan bisnis yang saat ini dummy (ada di kelas mock, mudah diubah):
- toleransi susut 3% (MockDistributionService), batas reject 5% (MockQcService)
- tarif Aksen Rp 3.000, Tassel Rp 1.500, bonus Rp 15.000 bila reject <= 2% (MockQcService)
- bobot skor 50/30/20 dan penalti reject (MockAssignmentService)
- faktor tumpang tindih tahap 1,15 untuk estimasi selesai (MockOrderService)

Cetak PDF: dokumen dibuat sebagai HTML, dibuka di browser, lalu dialog cetak muncul
(pilih "Simpan sebagai PDF"). Ekspor Excel: file CSV.
