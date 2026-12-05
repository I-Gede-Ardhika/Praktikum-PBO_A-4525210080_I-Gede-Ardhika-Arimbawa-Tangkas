package id.ac.univpancasila.perpustakaan.service;

import id.ac.univpancasila.perpustakaan.model.Anggota;
import id.ac.univpancasila.perpustakaan.model.Buku;
import id.ac.univpancasila.perpustakaan.model.Peminjaman;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/**
 * Lapisan layanan sistem perpustakaan.
 */
public class PerpustakaanService {

    private final List<Buku> daftarKoleksi = new ArrayList<>();
    private final List<Anggota> daftarAnggota = new ArrayList<>();
    private final List<Peminjaman> daftarPeminjaman = new ArrayList<>();
    private int counterPeminjaman = 1;

    public void tambahKoleksi(Buku buku) {
        if (buku != null && cariKoleksi(buku.getNomorInduk()) == null) {
            daftarKoleksi.add(buku);
        }
    }

    public Buku cariKoleksi(String nomorInduk) {
        for (Buku b : daftarKoleksi) {
            if (b.getNomorInduk().equalsIgnoreCase(nomorInduk)) {
                return b;
            }
        }
        return null;
    }

    public List<Buku> getDaftarKoleksi() {
        return Collections.unmodifiableList(daftarKoleksi);
    }

    public void daftarkanAnggota(Anggota anggota) {
        if (anggota != null && cariAnggota(anggota.getNomorAnggota()) == null) {
            daftarAnggota.add(anggota);
        }
    }

    public Anggota cariAnggota(String nomorAnggota) {
        for (Anggota a : daftarAnggota) {
            if (a.getNomorAnggota().equalsIgnoreCase(nomorAnggota)) {
                return a;
            }
        }
        return null;
    }

    public List<Anggota> getDaftarAnggota() {
        return Collections.unmodifiableList(daftarAnggota);
    }

    public Peminjaman pinjam(String nomorAnggota, String nomorInduk, LocalDate tanggalPinjam, int lamaHari) {
        Anggota anggota = cariAnggota(nomorAnggota);
        if (anggota == null) {
            throw new IllegalArgumentException("Anggota tidak ditemukan: " + nomorAnggota);
        }

        Buku buku = cariKoleksi(nomorInduk);
        if (buku == null) {
            throw new IllegalArgumentException("Buku tidak ditemukan: " + nomorInduk);
        }

        if (!buku.tersedia()) {
            throw new IllegalStateException("Stok buku sedang habis: " + buku.getJudul());
        }

        // Batas maksimal 3 pinjaman aktif
        long pinjamanAktif = daftarPeminjaman.stream()
                .filter(p -> p.getAnggota().getNomorAnggota().equals(nomorAnggota) && !p.sudahKembali())
                .count();
        if (pinjamanAktif >= 3) {
            throw new IllegalStateException(
                    "Anggota " + anggota.getNama() + " sudah mencapai batas maksimal 3 peminjaman.");
        }

        buku.kurangiStok();
        String idPeminjaman = String.format("PJ-%03d", counterPeminjaman++);
        Peminjaman peminjaman = new Peminjaman(idPeminjaman, anggota, buku, tanggalPinjam, lamaHari);
        daftarPeminjaman.add(peminjaman);
        return peminjaman;
    }

    public long kembalikan(String idPeminjaman, LocalDate tanggalKembali) {
        Peminjaman peminjaman = daftarPeminjaman.stream()
                .filter(p -> p.getIdPeminjaman().equalsIgnoreCase(idPeminjaman))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Data peminjaman tidak ditemukan: " + idPeminjaman));

        if (peminjaman.sudahKembali()) {
            throw new IllegalStateException("Peminjaman ini sudah dikembalikan sebelumnya.");
        }

        peminjaman.setTanggalKembali(tanggalKembali);
        peminjaman.getBuku().tambahStok();

        return hitungDenda(peminjaman);
    }

    public long hitungDenda(Peminjaman peminjaman) {
        if (peminjaman.getTanggalKembali() == null) {
            return 0;
        }

        long terlambatHari = ChronoUnit.DAYS.between(peminjaman.getTanggalJatuhTempo(), peminjaman.getTanggalKembali());
        if (terlambatHari <= 0) {
            return 0;
        }

        String jenis = peminjaman.getAnggota().getJenisKeanggotaan().toLowerCase();
        long tarifPerHari;
        if (jenis.contains("mahasiswa")) {
            tarifPerHari = 1000;
        } else if (jenis.contains("dosen")) {
            tarifPerHari = 500;
        } else {
            tarifPerHari = 0; // Anggota kehormatan bebas denda
        }

        return terlambatHari * tarifPerHari;
    }

    public List<Peminjaman> getDaftarPeminjaman() {
        return Collections.unmodifiableList(daftarPeminjaman);
    }

    // ====== Handler menu untuk Main (berbasis LibraryService + Scanner) ======

    /** Menu 1: tambah buku (ISBN, judul, jumlah eksemplar). */
    public static void tambahBuku(LibraryService service, Scanner scanner) {
        System.out.print("ISBN             : ");
        String isbn = scanner.nextLine().trim();
        System.out.print("Judul buku       : ");
        String judulBuku = scanner.nextLine().trim();
        System.out.print("Jumlah eksemplar : ");
        String teks = scanner.nextLine().trim();

        if (isbn.isEmpty() || judulBuku.isEmpty()) {
            System.out.println("[Peringatan] ISBN dan judul tidak boleh kosong.");
            return;
        }

        int eksemplar;
        try {
            eksemplar = Integer.parseInt(teks);
        } catch (NumberFormatException e) {
            System.out.println("[Peringatan] Jumlah eksemplar harus berupa angka.");
            return;
        }
        if (eksemplar <= 0) {
            System.out.println("[Peringatan] Jumlah eksemplar harus lebih dari 0.");
            return;
        }

        service.tambahBuku(isbn, judulBuku, eksemplar);
        System.out.println(">> BERHASIL: Buku '" + judulBuku + "' ditambahkan. Stok sekarang: "
                + service.sisaEksemplar(isbn));
    }

    /** Menu 2: daftarkan anggota baru. */
    public static void tambahAnggota(LibraryService service, Scanner scanner) {
        System.out.print("ID anggota : ");
        String idAnggota = scanner.nextLine().trim();

        if (idAnggota.isEmpty()) {
            System.out.println("[Peringatan] ID anggota tidak boleh kosong.");
            return;
        }

        service.daftarkanAnggota(idAnggota);
        System.out.println(">> BERHASIL: Anggota '" + idAnggota + "' terdaftar.");
    }

    /** Menu 3: pinjam buku. Alasan kegagalan ditampilkan dari pesan exception. */
    public static void pinjamBuku(LibraryService service, Scanner scanner) {
        System.out.print("ID anggota : ");
        String idAnggota = scanner.nextLine().trim();
        System.out.print("ISBN buku  : ");
        String isbn = scanner.nextLine().trim();

        try {
            service.pinjam(idAnggota, isbn);
            System.out.println(">> BERHASIL: '" + service.judulDari(isbn) + "' dipinjam oleh "
                    + idAnggota + ". Sisa stok: " + service.sisaEksemplar(isbn));
        } catch (RuntimeException e) {
            // AnggotaTidakDitemukan, BukuTidakDitemukan, BukuSedangDipinjam,
            // BatasPinjamTerlampaui
            System.out.println("[GAGAL] " + e.getMessage());
        }
    }
}