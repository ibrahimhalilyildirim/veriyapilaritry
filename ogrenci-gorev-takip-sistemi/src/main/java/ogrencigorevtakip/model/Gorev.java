package ogrencigorevtakip.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** Grup içindeki tek bir görev. {@code gorevNo} grup içinde benzersizdir (id). */
public class Gorev {

    private final int gorevNo;
    private String gorevAdi;
    private String aciklama;
    private LocalDate teslimTarihi;
    private Oncelik oncelik;
    private GorevDurumu gorevDurumu;
    /** Görevin sorumlusu olan üyenin numarası; atanmamışsa null. */
    private Integer sorumluNo;

    public Gorev(int gorevNo, String gorevAdi, String aciklama, LocalDate teslimTarihi,
                 Oncelik oncelik, GorevDurumu gorevDurumu, Integer sorumluNo) {
        this.gorevNo = gorevNo;
        setGorevAdi(gorevAdi);
        this.aciklama = aciklama == null ? "" : aciklama.trim();
        setTeslimTarihi(teslimTarihi);
        this.oncelik = Objects.requireNonNull(oncelik, "Öncelik boş olamaz");
        this.gorevDurumu = Objects.requireNonNull(gorevDurumu, "Durum boş olamaz");
        this.sorumluNo = sorumluNo;
    }

    /** Görevin durumunu günceller (UML: gorevGuncelle). */
    public void gorevGuncelle(GorevDurumu yeniGorevDurumu) {
        this.gorevDurumu = Objects.requireNonNull(yeniGorevDurumu);
    }

    public boolean gecikmisMi(LocalDate bugun) {
        return gorevDurumu != GorevDurumu.BITTI && teslimTarihi.isBefore(bugun);
    }

    /** Teslim tarihine kalan gün (geçmişse negatif). */
    public long kalanGun(LocalDate bugun) {
        return ChronoUnit.DAYS.between(bugun, teslimTarihi);
    }

    /** Alanların bir kopyası; geri alma işleminde eski hâli saklamak için. */
    public Gorev kopya() {
        return new Gorev(gorevNo, gorevAdi, aciklama, teslimTarihi, oncelik, gorevDurumu, sorumluNo);
    }

    /** Başka bir görevin (aynı numaralı kopyanın) alanlarını bu göreve yazar. */
    void alanlariKopyala(Gorev kaynak) {
        this.gorevAdi = kaynak.gorevAdi;
        this.aciklama = kaynak.aciklama;
        this.teslimTarihi = kaynak.teslimTarihi;
        this.oncelik = kaynak.oncelik;
        this.gorevDurumu = kaynak.gorevDurumu;
        this.sorumluNo = kaynak.sorumluNo;
    }

    // ---------------- Getter / Setter ----------------

    public int getGorevNo() {
        return gorevNo;
    }

    public String getGorevAdi() {
        return gorevAdi;
    }

    public void setGorevAdi(String gorevAdi) {
        if (gorevAdi == null || gorevAdi.isBlank()) {
            throw new IllegalArgumentException("Görev adı boş olamaz");
        }
        this.gorevAdi = gorevAdi.trim();
    }

    public String getAciklama() {
        return aciklama;
    }

    public void setAciklama(String aciklama) {
        this.aciklama = aciklama == null ? "" : aciklama.trim();
    }

    public LocalDate getTeslimTarihi() {
        return teslimTarihi;
    }

    public void setTeslimTarihi(LocalDate teslimTarihi) {
        this.teslimTarihi = Objects.requireNonNull(teslimTarihi, "Teslim tarihi boş olamaz");
    }

    public Oncelik getOncelik() {
        return oncelik;
    }

    public void setOncelik(Oncelik oncelik) {
        this.oncelik = Objects.requireNonNull(oncelik);
    }

    public GorevDurumu getGorevDurumu() {
        return gorevDurumu;
    }

    public Integer getSorumluNo() {
        return sorumluNo;
    }

    public void setSorumluNo(Integer sorumluNo) {
        this.sorumluNo = sorumluNo;
    }

    @Override
    public String toString() {
        return "#" + gorevNo + " " + gorevAdi + " (" + gorevDurumu.getEtiket() + ", " + teslimTarihi + ")";
    }
}
