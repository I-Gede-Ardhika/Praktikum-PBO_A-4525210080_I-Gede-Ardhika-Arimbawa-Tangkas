<?php
declare(strict_types=1);

namespace Perpustakaan\Tests;

use PHPUnit\Framework\TestCase;
use Perpustakaan\Model\Buku;
use Perpustakaan\Model\KoleksiBuku;
use TypeError;

/**
 * Sesi 11 — unit test PHPUnit.
 *
 * Letakkan di tests/ dan pastikan autoload-dev pada composer.json sudah
 * memetakan Perpustakaan\Tests\ ke tests/.
 *
 * Jalankan: ./vendor/bin/phpunit tests
 *
 * CATATAN: kelas Buku tidak disertakan, jadi diasumsikan berbentuk
 *   new Buku(string $isbn, string $judul, float $harga)
 * dengan properti publik (readonly) $isbn, $judul, $harga.
 * Bila berbeda, cukup ubah method bantu buatBuku() di bawah.
 */
final class KoleksiBukuTest extends TestCase
{
    private KoleksiBuku $koleksi;

    protected function setUp(): void
    {
        // Dijalankan ulang sebelum SETIAP pengujian.
        $this->koleksi = new KoleksiBuku();
    }

    /** Satu-satunya tempat yang perlu disesuaikan bila konstruktor Buku berbeda. */
    private function buatBuku(string $isbn, string $judul = 'Judul', float $harga = 0.0): Buku
    {
        return new Buku($isbn, $judul, $harga);
    }

    public function testItemYangDisimpanDapatDitemukanKembali(): void
    {
        $buku = $this->buatBuku('978-1', 'PBO');
        $this->koleksi->simpan($buku);

        $this->assertSame($buku, $this->koleksi->cariByIsbn('978-1'));
    }

    public function testMencariIsbnYangTidakAdaMengembalikanNull(): void
    {
        $this->assertNull($this->koleksi->cariByIsbn('tidak-ada'));
    }

    public function testKoleksiBaruBerisiNolItem(): void
    {
        // count() bekerja karena kelasnya implements Countable.
        $this->assertCount(0, $this->koleksi);
        $this->assertSame(0, count($this->koleksi));
    }

    public function testFilterHanyaMengembalikanYangLolosPredikat(): void
    {
        $this->koleksi->simpan($this->buatBuku('978-1', 'Murah', 30000.0));
        $this->koleksi->simpan($this->buatBuku('978-2', 'Mahal', 90000.0));
        $this->koleksi->simpan($this->buatBuku('978-3', 'Sedang', 60000.0));

        $hasil = $this->koleksi->filter(fn(Buku $b): bool => $b->harga > 50000.0);

        $this->assertCount(2, $hasil);
        $this->assertNull($hasil->cariByIsbn('978-1'));
        $this->assertNotNull($hasil->cariByIsbn('978-2'));
        $this->assertNotNull($hasil->cariByIsbn('978-3'));
    }

    public function testJumlahkanMenghitungTotalDenganBenar(): void
    {
        $this->koleksi->simpan($this->buatBuku('978-1', 'A', 30000.0));
        $this->koleksi->simpan($this->buatBuku('978-2', 'B', 45000.5));

        $total = $this->koleksi->jumlahkan(fn(Buku $b): float => $b->harga);

        $this->assertEqualsWithDelta(75000.5, $total, 0.001);
    }

    // TODO 6: enam skenario tambahan (termasuk satu pengujian exception)

    public function testJumlahkanKoleksiKosongMengembalikanNol(): void
    {
        $this->assertSame(0.0, $this->koleksi->jumlahkan(fn(Buku $b): float => $b->harga));
    }

    public function testSimpanIsbnSamaMenimpaItemLama(): void
    {
        $this->koleksi->simpan($this->buatBuku('978-1', 'Lama'));
        $this->koleksi->simpan($this->buatBuku('978-1', 'Baru'));

        $this->assertCount(1, $this->koleksi);
        $this->assertSame('Baru', $this->koleksi->cariByIsbn('978-1')->judul);
    }

    public function testFilterMengembalikanObjekBaruDanTidakMengubahAsli(): void
    {
        $this->koleksi->simpan($this->buatBuku('978-1', 'A', 10000.0));
        $this->koleksi->simpan($this->buatBuku('978-2', 'B', 90000.0));

        $hasil = $this->koleksi->filter(fn(Buku $b): bool => $b->harga > 50000.0);

        $this->assertNotSame($this->koleksi, $hasil);
        $this->assertCount(2, $this->koleksi);
        $this->assertCount(1, $hasil);
    }

    public function testMapMengembalikanLarikHasilPemetaanBerurutan(): void
    {
        $this->koleksi->simpan($this->buatBuku('978-1', 'PBO'));
        $this->koleksi->simpan($this->buatBuku('978-2', 'Basis Data'));

        $judul = $this->koleksi->map(fn(Buku $b): string => $b->judul);

        $this->assertSame(['PBO', 'Basis Data'], $judul);
    }

    public function testKelompokkanMengelompokkanBerdasarkanKunci(): void
    {
        $this->koleksi->simpan($this->buatBuku('978-1', 'PBO', 30000.0));
        $this->koleksi->simpan($this->buatBuku('978-2', 'Basis Data', 90000.0));
        $this->koleksi->simpan($this->buatBuku('978-3', 'Jaringan', 40000.0));

        $hasil = $this->koleksi->kelompokkan(
            fn(Buku $b): string => $b->harga >= 50000.0 ? 'mahal' : 'murah'
        );

        $this->assertSame(['murah', 'mahal'], array_keys($hasil));
        $this->assertCount(2, $hasil['murah']);
        $this->assertCount(1, $hasil['mahal']);
    }

    public function testMenyimpanBukanBukuMelemparTypeError(): void
    {
        // Inilah gunanya typed collection: isinya divalidasi oleh type hint.
        // (Petunjuk BukuTidakDitemukanException tidak dipakai di sini karena
        // KoleksiBuku tidak pernah melemparkannya; yang dilempar adalah TypeError.)
        $this->expectException(TypeError::class);

        new KoleksiBuku(['ini bukan objek Buku']);
    }
}