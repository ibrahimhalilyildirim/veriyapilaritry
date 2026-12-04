package ogrencigorevtakip.model;

import java.util.Map;
import java.util.Objects;

/** Bir proje ve ona bağlı tek grup (UML: Proje 1 — 1 Grup). */
public class Proje {

    private final int projeNo;
    private String projeAdi;
    private String aciklama;
    private final Grup grup;

    public Proje(int projeNo, String projeAdi, String aciklama, Grup grup) {
        this.projeNo = projeNo;
        setProjeAdi(projeAdi);
        setAciklama(aciklama);
        this.grup = Objects.requireNonNull(grup);
    }

    /**
     * Proje durumu görevlerden hesaplanır: hiç görev yoksa veya hiçbiri başlamadıysa BASLAMADI,
     * hepsi bittiyse BITTI, diğer durumlarda YAPILIYOR.
     */
    public ProjeDurumu getProjeDurumu() {
        int toplam = grup.gorevSayisi();
        if (toplam == 0) return ProjeDurumu.BASLAMADI;
        Map<GorevDurumu, Integer> sayilar = grup.durumSayilari();
        if (sayilar.get(GorevDurumu.BITTI) == toplam) return ProjeDurumu.BITTI;
        if (sayilar.get(GorevDurumu.BASLAMADI) == toplam) return ProjeDurumu.BASLAMADI;
        return ProjeDurumu.YAPILIYOR;
    }

    public int getProjeNo() {
        return projeNo;
    }

    public String getProjeAdi() {
        return projeAdi;
    }

    public void setProjeAdi(String projeAdi) {
        if (projeAdi == null || projeAdi.isBlank()) {
            throw new IllegalArgumentException("Proje adı boş olamaz");
        }
        this.projeAdi = projeAdi.trim();
    }

    public String getAciklama() {
        return aciklama;
    }

    public void setAciklama(String aciklama) {
        this.aciklama = aciklama == null ? "" : aciklama.trim();
    }

    public Grup getGrup() {
        return grup;
    }

    @Override
    public String toString() {
        return projeAdi;
    }
}
