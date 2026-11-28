package com.twistflow.service.mock;

import com.twistflow.model.Revision;
import com.twistflow.model.Sample;
import com.twistflow.model.SampleStatus;
import com.twistflow.model.StockItem;
import com.twistflow.service.SampleService;
import com.twistflow.util.Fmt;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Data sampel dan stok bahan tiruan (diambil dari mockup). */
public class MockSampleService implements SampleService {

    private final List<Sample> samples = new ArrayList<>();
    private final List<StockItem> stock = new ArrayList<>();

    public MockSampleService() {
        samples.add(new Sample("SMP-012", "Wall Decor Medium", "v3", "Brand California", 11,
                SampleStatus.DISETUJUI, List.of(
                        new Revision("v1", "3 Okt", "Ditolak", "Catatan buyer: fringe kurang panjang dan simpul terlalu rapat."),
                        new Revision("v2", "9 Okt", "Ditolak", "Catatan buyer: warna benang daur ulang lebih gelap dari gambar referensi."),
                        new Revision("v3", "15 Okt", "Disetujui", "Disetujui. Lanjut produksi massal 500 pcs; sampel jadi acuan master untuk semua pengrajin."))));
        samples.add(new Sample("SMP-013", "Plant Hanger Cotton", "v2", "Brand New York", 6,
                SampleStatus.MENUNGGU_BUYER, List.of(
                        new Revision("v1", "28 Okt", "Ditolak", "Catatan buyer: panjang tali gantung kurang 10 cm."),
                        new Revision("v2", "4 Nov", "Menunggu", "Sudah dikirim ke buyer, menunggu persetujuan."))));
        samples.add(new Sample("SMP-014", "Chunky Bag Aksen", "v1", "Brand California", 3,
                SampleStatus.DALAM_PENGERJAAN, List.of(
                        new Revision("v1", "12 Nov", "Menunggu", "Sampel pertama sedang dikerjakan di kantor Bogor."))));
        samples.add(new Sample("SMP-011", "Tassel Keychain", "v2", "Brand New York", 8,
                SampleStatus.DISETUJUI, List.of(
                        new Revision("v1", "20 Sep", "Ditolak", "Catatan buyer: ukuran tassel terlalu kecil."),
                        new Revision("v2", "28 Sep", "Disetujui", "Disetujui untuk produksi massal."))));

        stock.add(new StockItem("Tali katun 5 mm", 4200, 2000, "m", false));
        stock.add(new StockItem("Benang katun (tassel)", 1800, 1000, "m", false));
        stock.add(new StockItem("Benang fiber daur ulang", 1100, 1500, "m", false));
        stock.add(new StockItem("Kayu penggantung 50 cm", 620, 500, "pcs", false));
    }

    @Override
    public List<Sample> getSamples() {
        return new ArrayList<>(samples);
    }

    @Override
    public Sample addSample(String name, String buyer) {
        int max = 0;
        for (Sample s : samples) {
            max = Math.max(max, Integer.parseInt(s.code().substring(4)));
        }
        Sample s = new Sample(String.format("SMP-%03d", max + 1), name, "v1", buyer, 0,
                SampleStatus.DALAM_PENGERJAAN, List.of(
                        new Revision("v1", Fmt.shortDate(MockOrderService.SIM_TODAY), "Menunggu", "Sampel baru dibuat.")));
        samples.add(0, s);
        return s;
    }

    @Override
    public List<StockItem> getStock() {
        return new ArrayList<>(stock);
    }

    @Override
    public void orderStock(String name) {
        for (int i = 0; i < stock.size(); i++) {
            StockItem s = stock.get(i);
            if (s.name().equals(name)) {
                stock.set(i, new StockItem(s.name(), s.stock(), s.minimum(), s.unit(), true));
            }
        }
    }
}
