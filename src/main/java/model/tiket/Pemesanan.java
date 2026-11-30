package model.tiket;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

import model.bioskop.Jadwal;
import model.bioskop.Kursi;
import model.bioskop.KursiVIP;
import model.user.Pelanggan;

/**
 * Satu sesi pemesanan tiket oleh seorang {@link Pelanggan} untuk satu {@link Jadwal}.
 * Pemesanan mengelola koleksi polimorfik {@link Tiket}, menghitung total harga,
 * memproses pembayaran melalui {@link MetodePembayaran}, dan mengimplementasikan {@link Printable}.
 *
 * @author Zinedine Zain Arthurio Y. P.
 * @author Aisyah Mahadma Shaquilla Brahmasari Putri
 * @author Ganis Ahmad Darpita
 * @version 2.0
 */
public class Pemesanan implements Printable {
    /**
     * Penghitung bersama semua pemesanan, dipakai untuk membuat kode booking berurutan.
     */
    private static int counter = 0;

    /**
     * Kode booking unik, formatnya {@code BOOK-0001}, {@code BOOK-0002}, dan seterusnya.
     */
    private String kodeBooking;

    /**
     * Pelanggan yang melakukan pemesanan.
     */
    private Pelanggan pelanggan;

    /**
     * Jadwal tayang yang dipesan.
     */
    private Jadwal jadwal;

    /**
     * Daftar tiket polimorfik (TiketReguler atau TiketVIP) yang sudah masuk ke pemesanan ini.
     */
    private ArrayList<Tiket> daftarTiket;

    /**
     * Waktu pemesanan dibuat.
     */
    private LocalDateTime waktuTransaksi;

    /**
     * Total harga seluruh tiket dalam pemesanan ini.
     */
    private double totalHarga;

    /**
     * Metode pembayaran yang digunakan.
     */
    private MetodePembayaran metodePembayaran;

    /**
     * Status pelunasan transaksi.
     */
    private boolean sudahDibayar;

    /**
     * Membuat pemesanan baru dengan kode booking otomatis dan waktu transaksi saat ini.
     *
     * @param pelanggan pelanggan yang memesan
     * @param jadwal    jadwal tayang yang dipesan
     */
    public Pemesanan(Pelanggan pelanggan, Jadwal jadwal) {
        counter++;
        this.kodeBooking = String.format("BOOK-%04d", counter);
        this.pelanggan = pelanggan;
        this.jadwal = jadwal;
        this.daftarTiket = new ArrayList<>();
        this.waktuTransaksi = LocalDateTime.now();
        this.totalHarga = 0.0;
        this.sudahDibayar = false;
    }

    /**
     * Memesan satu kursi berdasarkan kodenya lalu menambahkan tiketnya ke pemesanan.
     * Jenis tiket ditentukan otomatis melalui polimorfisme objek kursi:
     * {@link KursiVIP} menghasilkan {@link TiketVIP}, sedangkan kursi lainnya
     * menghasilkan {@link TiketReguler}. Total harga dihitung secara polimorfik.
     *
     * @param kodeKursi kode kursi, misalnya {@code "A1"}
     * @return {@code true} jika berhasil; {@code false} jika kode kosong, kursi tidak ada, atau sudah terisi
     */
    public boolean tambahKursi(String kodeKursi) {
        if (kodeKursi == null || kodeKursi.isBlank()) {
            System.out.println("[GAGAL] Kode kursi tidak boleh kosong!");
            return false;
        }

        Kursi kursi = jadwal.cariKursi(kodeKursi);
        if (kursi == null) {
            System.out.println("[GAGAL] Kursi " + kodeKursi + " tidak ada di studio " + jadwal.getStudio().getNama());
            return false;
        }

        if (!jadwal.pesanKursi(kursi)) {
            System.out.println("[GAGAL] Kursi " + kodeKursi + " sudah terisi.");
            return false;
        }

        Tiket tiket = (kursi instanceof KursiVIP)
                ? new TiketVIP(jadwal, kursi)
                : new TiketReguler(jadwal, kursi);

        daftarTiket.add(tiket);
        totalHarga += tiket.hitungHarga();
        return true;
    }

    /**
     * Versi overload dari {@link #tambahKursi(String)} yang menerima objek {@link Kursi}.
     *
     * @param kursi kursi yang dipesan
     * @return {@code true} jika berhasil; {@code false} jika kursi {@code null} atau gagal dipesan
     */
    public boolean tambahKursi(Kursi kursi) {
        if (kursi == null) {
            System.out.println("[GAGAL] Objek kursi tidak valid (null)!");
            return false;
        }
        return tambahKursi(kursi.getKode());
    }

    /**
     * Memesan satu kursi (kompatibilitas pemanggil lama).
     * Jenis tiket tetap ditentukan otomatis berdasarkan tipe objek kursi ({@link KursiVIP} atau reguler).
     *
     * @param kodeKursi  kode kursi, misalnya {@code "A1"}
     * @param jenisTiket diabaikan; dipertahankan untuk kompatibilitas API lama
     * @return {@code true} jika berhasil; {@code false} jika kode kosong, kursi tidak ada, atau sudah terisi
     * @deprecated gunakan {@link #tambahKursi(String)}
     */
    @Deprecated
    public boolean tambahKursi(String kodeKursi, String jenisTiket) {
        return tambahKursi(kodeKursi);
    }

    /**
     * Versi overload dari {@link #tambahKursi(String, String)} yang menerima objek {@link Kursi}.
     *
     * @param kursi      kursi yang dipesan
     * @param jenisTiket diabaikan; dipertahankan untuk kompatibilitas API lama
     * @return {@code true} jika berhasil; {@code false} jika kursi {@code null} atau gagal dipesan
     * @deprecated gunakan {@link #tambahKursi(Kursi)}
     */
    @Deprecated
    public boolean tambahKursi(Kursi kursi, String jenisTiket) {
        return tambahKursi(kursi);
    }

    /**
     * Memproses pembayaran menggunakan implementasi polimorfik dari {@link MetodePembayaran}.
     * Total yang ditagihkan mencakup subtotal tiket ditambah biaya admin metode pembayaran.
     *
     * @param metode implementasi metode pembayaran (misal: Tunai atau QRIS)
     * @return {@code true} jika pembayaran sukses
     */
    public boolean bayar(MetodePembayaran metode) {
        if (metode == null) {
            System.out.println("[GAGAL] Metode pembayaran belum dipilih!");
            return false;
        }
        this.metodePembayaran = metode;
        double totalBayar = getTotalBayar();
        this.sudahDibayar = metode.prosesPembayaran(totalBayar);
        return this.sudahDibayar;
    }

    /**
     * Mengambil ringkasan struk pemesanan lengkap dalam bentuk teks.
     * Mencakup detail tiket, rincian biaya, metode pembayaran, dan status pelunasan.
     *
     * @return string ringkasan struk siap cetak atau ditampilkan di dialog
     */
    public String getRingkasanCetak() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("            STRUK PEMESANAN             \n");
        sb.append("========================================\n");
        sb.append("Kode Booking : ").append(kodeBooking).append("\n");
        sb.append("Waktu Pesan  : ").append(waktuTransaksi.format(fmt)).append("\n");
        sb.append("Pelanggan    : ").append(pelanggan.getNama()).append(" (").append(pelanggan.getId()).append(")\n");
        sb.append("Film         : ").append(jadwal.getFilm().getJudul()).append("\n");
        sb.append("Studio       : ").append(jadwal.getStudio().getNama()).append("\n");
        sb.append("Tayang       : ").append(jadwal.getWaktuFormat()).append("\n");
        sb.append("----------------------------------------\n");
        sb.append("Detail Tiket (").append(daftarTiket.size()).append(" tiket):\n");
        for (Tiket t : daftarTiket) {
            sb.append(" - ").append(t.getKodeTiket())
              .append(" | ").append(t.getJenisTiket())
              .append(" | Kursi: ").append(t.getKursi().getKode())
              .append(" | Rp").append(String.format("%,.0f", t.hitungHarga()))
              .append("\n");
        }
        sb.append("----------------------------------------\n");
        sb.append("Subtotal     : Rp").append(String.format("%,.0f", totalHarga)).append("\n");
        sb.append("Biaya Admin  : Rp").append(String.format("%,.0f", getBiayaAdmin())).append("\n");
        sb.append("TOTAL BAYAR  : Rp").append(String.format("%,.0f", getTotalBayar())).append("\n");
        String namaMetode = (metodePembayaran != null) ? metodePembayaran.getNamaMetode() : "-";
        String statusBayar = sudahDibayar ? "LUNAS" : "BELUM BAYAR";
        sb.append("Pembayaran   : ").append(namaMetode).append("\n");
        sb.append("Status       : ").append(statusBayar).append("\n");
        sb.append("========================================");
        return sb.toString();
    }

    /**
     * Mencetak struk pemesanan lengkap (detail tiket, biaya, dan status pembayaran) ke konsol.
     */
    public void cetakStruk() {
        System.out.println(getRingkasanCetak());
    }

    /**
     * Implementasi kontrak antarmuka {@link Printable}.
     */
    @Override
    public void cetak() {
        cetakStruk();
    }

    /**
     * Mengambil kode booking.
     *
     * @return kode booking
     */
    public String getKodeBooking() {
        return kodeBooking;
    }

    /**
     * Mengambil pelanggan pemesan.
     *
     * @return pelanggan pemesan
     */
    public Pelanggan getPelanggan() {
        return pelanggan;
    }

    /**
     * Mengambil jadwal yang dipesan.
     *
     * @return jadwal tayang
     */
    public Jadwal getJadwal() {
        return jadwal;
    }

    /**
     * Mengambil daftar tiket pada pemesanan ini.
     *
     * @return daftar tiket
     */
    public ArrayList<Tiket> getDaftarTiket() {
        return daftarTiket;
    }

    /**
     * Mengambil subtotal harga seluruh tiket (sebelum biaya admin).
     *
     * @return total harga tiket dalam rupiah
     */
    public double getTotalHarga() {
        return totalHarga;
    }

    /**
     * Mengambil biaya administrasi dari metode pembayaran yang dipilih.
     *
     * @return biaya admin dalam rupiah, atau {@code 0} jika metode belum dipilih
     */
    public double getBiayaAdmin() {
        return (metodePembayaran != null) ? metodePembayaran.getBiayaAdmin() : 0.0;
    }

    /**
     * Mengambil total yang harus dibayar (subtotal tiket ditambah biaya admin).
     *
     * @return total bayar dalam rupiah
     */
    public double getTotalBayar() {
        return totalHarga + getBiayaAdmin();
    }

    /**
     * Mengambil waktu transaksi.
     *
     * @return waktu pemesanan dibuat
     */
    public LocalDateTime getWaktuTransaksi() {
        return waktuTransaksi;
    }

    /**
     * Mengambil metode pembayaran yang digunakan.
     *
     * @return metode pembayaran
     */
    public MetodePembayaran getMetodePembayaran() {
        return metodePembayaran;
    }

    /**
     * Menetapkan metode pembayaran untuk pemesanan ini.
     *
     * @param metodePembayaran metode pembayaran yang dipilih
     */
    public void setMetodePembayaran(MetodePembayaran metodePembayaran) {
        this.metodePembayaran = metodePembayaran;
    }

    /**
     * Memeriksa apakah pemesanan sudah dibayar.
     *
     * @return {@code true} jika sudah lunas
     */
    public boolean isSudahDibayar() {
        return sudahDibayar;
    }

    /**
     * Mengambil nama pelanggan untuk ditampilkan di tabel.
     *
     * @return nama pelanggan, atau {@code "-"} jika tidak ada
     */
    public String getNamaPelanggan() {
        return pelanggan != null ? pelanggan.getNama() : "-";
    }

    /**
     * Mengambil nomor telepon pelanggan untuk ditampilkan di tabel.
     *
     * @return nomor telepon, atau {@code "-"} jika tidak ada
     */
    public String getNoTelpPelanggan() {
        return pelanggan != null ? pelanggan.getNoTelp() : "-";
    }

    /**
     * Mengambil judul film yang dipesan.
     *
     * @return judul film, atau {@code "-"} jika tidak ada
     */
    public String getJudulFilm() {
        return (jadwal != null && jadwal.getFilm() != null) ? jadwal.getFilm().getJudul() : "-";
    }

    /**
     * Mengambil nama studio tempat film tayang.
     *
     * @return nama studio, atau {@code "-"} jika tidak ada
     */
    public String getNamaStudio() {
        return (jadwal != null && jadwal.getStudio() != null) ? jadwal.getStudio().getNama() : "-";
    }

    /**
     * Mengambil semua kode kursi dalam satu teks.
     *
     * @return kode kursi dipisah koma (misalnya {@code "A1, A2"}), atau {@code "-"} jika belum ada tiket
     */
    public String getKodeKursiList() {
        if (daftarTiket.isEmpty()) return "-";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < daftarTiket.size(); i++) {
            sb.append(daftarTiket.get(i).getKursi().getKode());
            if (i < daftarTiket.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    /**
     * Mengambil semua jenis tiket dalam satu teks.
     *
     * @return jenis tiket dipisah koma, atau {@code "-"} jika belum ada tiket
     */
    public String getJenisTiketList() {
        if (daftarTiket.isEmpty()) return "-";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < daftarTiket.size(); i++) {
            sb.append(daftarTiket.get(i).getJenisTiket());
            if (i < daftarTiket.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    /**
     * Mengambil waktu transaksi dalam format teks.
     *
     * @return waktu transaksi berformat {@code dd-MM-yyyy HH:mm}
     */
    public String getWaktuFormat() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
        return waktuTransaksi.format(fmt);
    }
}
