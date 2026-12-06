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
                        new Revision("v1", "1 Okt", "Ditolak", "Catatan buyer: fringe kurang panjang dan simpul terlalu rapat."),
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
        return addSample(name, buyer, "Sampel baru dibuat.");
    }

    @Override
    public Sample addSample(String name, String buyer, String note) {
        String code = String.format("SMP-%03d", 15 + samples.size());
        Sample s = new Sample(code, name, "v1", buyer, 1, SampleStatus.DALAM_PENGERJAAN,
                List.of(new Revision("v1", Fmt.date(LocalDate.now()), "Menunggu",
                        (note == null || note.isBlank()) ? "Sampel baru dibuat." : note)));
        samples.add(0, s);
        return s;
    }

    @Override
    public Sample updateSampleRevision(String code, String action, String note, int addDays) {
        for (int i = 0; i < samples.size(); i++) {
            Sample s = samples.get(i);
            if (s.code().equals(code)) {
                List<Revision> revs = new ArrayList<>(s.revisions());
                String today = Fmt.date(LocalDate.now());
                SampleStatus nextStatus = "APPROVE".equalsIgnoreCase(action) ? SampleStatus.DISETUJUI
                        : ("SEND_BUYER".equalsIgnoreCase(action) ? SampleStatus.MENUNGGU_BUYER : SampleStatus.DALAM_PENGERJAAN);
                String nextVer = "NEW_REVISION".equalsIgnoreCase(action) ? "v" + (revs.size() + 1) : s.version();
                revs.add(new Revision(nextVer, today, "APPROVE".equalsIgnoreCase(action) ? "Disetujui" : "Menunggu", note));
                Sample updated = new Sample(s.code(), s.name(), nextVer, s.buyer(), s.workDays() + addDays, nextStatus, revs);
                samples.set(i, updated);
                return updated;
            }
        }
        return null;
    }

    @Override
    public void deleteSample(String code) {
        samples.removeIf(s -> s.code().equals(code));
    }

    @Override
    public List<StockItem> getStock() {
        return new ArrayList<>(stock);
    }

    @Override
    public StockItem addStockItem(String name, int stockQty, int minimum, String unit) {
        StockItem item = new StockItem(name, stockQty, minimum, unit, false);
        stock.add(item);
        return item;
    }

    @Override
    public void orderStock(String name) {
        for (int i = 0; i < stock.size(); i++) {
            StockItem s = stock.get(i);
            if (s.name().equals(name)) {
                stock.set(i, new StockItem(s.name(), s.stock(), s.minimum(), s.unit(), true));
                return;
            }
        }
    }

    @Override
    public void receiveStock(String name, int qty) {
        for (int i = 0; i < stock.size(); i++) {
            StockItem s = stock.get(i);
            if (s.name().equals(name)) {
                stock.set(i, new StockItem(s.name(), s.stock() + Math.max(1, qty), s.minimum(), s.unit(), false));
                return;
            }
        }
    }

    @Override
    public void adjustStock(String name, int stockQty, int minimum) {
        for (int i = 0; i < stock.size(); i++) {
            StockItem s = stock.get(i);
            if (s.name().equals(name)) {
                stock.set(i, new StockItem(s.name(), stockQty, minimum, s.unit(), stockQty < minimum && s.ordered()));
                return;
            }
        }
    }

    @Override
    public void deleteStockItem(String name) {
        stock.removeIf(s -> s.name().equals(name));
    }
}