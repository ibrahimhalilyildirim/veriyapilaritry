package ogrencigorevtakip.ui;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.GrupUyesi;
import ogrencigorevtakip.model.Oncelik;
import javafx.scene.control.Label;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Arayüzde ortak kullanılan biçimlendirme yardımcıları. */
final class Bicim {

    static final Locale TR = Locale.forLanguageTag("tr-TR");
    static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy", TR);
    static final DateTimeFormatter UZUN_TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TR);

    private Bicim() {
    }

    static String tarih(LocalDate t) {
        return t == null ? "" : TARIH.format(t);
    }

    static String sorumluAdi(Grup grup, Gorev g) {
        if (g.getSorumluNo() == null) return "—";
        GrupUyesi u = grup.uyeAra(g.getSorumluNo());
        return u == null ? "—" : u.getUyeAdi();
    }

    static String kalanGunMetni(Gorev g, LocalDate bugun) {
        if (g.getGorevDurumu() == GorevDurumu.BITTI) return "Tamamlandı";
        long k = g.kalanGun(bugun);
        if (k == 0) return "Bugün";
        if (k == 1) return "Yarın";
        if (k > 0) return k + " gün kaldı";
        return (-k) + " gün gecikti";
    }

    /** Kalan güne göre stil sınıfı: gecikmiş / yaklaşan / normal. */
    static String kalanGunStili(Gorev g, LocalDate bugun) {
        if (g.getGorevDurumu() == GorevDurumu.BITTI) return "kalan-bitti";
        long k = g.kalanGun(bugun);
        if (k < 0) return "kalan-gecikmis";
        if (k <= 2) return "kalan-yakin";
        return "kalan-normal";
    }

    static String durumStili(GorevDurumu d) {
        return switch (d) {
            case BASLAMADI -> "durum-baslamadi";
            case YAPILIYOR -> "durum-yapiliyor";
            case BITTI -> "durum-bitti";
        };
    }

    static String oncelikStili(Oncelik o) {
        return switch (o) {
            case YUKSEK -> "oncelik-yuksek";
            case ORTA -> "oncelik-orta";
            case DUSUK -> "oncelik-dusuk";
        };
    }

    static Label rozet(String metin, String stil) {
        Label l = new Label(metin);
        l.getStyleClass().addAll("rozet", stil);
        return l;
    }
}
