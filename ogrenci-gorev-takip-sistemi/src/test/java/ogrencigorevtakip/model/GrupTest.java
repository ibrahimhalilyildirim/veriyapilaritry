package ogrencigorevtakip.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GrupTest {

    private static final LocalDate BUGUN = LocalDate.of(2026, 12, 4);
    private Grup grup;
    private int ali;
    private int ayse;

    @BeforeEach
    void hazirla() {
        grup = new Grup("Test Grubu");
        ali = grup.uyeEkle("Ali").getUyeNo();
        ayse = grup.uyeEkle("Ayşe").getUyeNo();
        grup.islemGecmisiniTemizle();
    }

    private Gorev ekle(String ad, int gunSonra, Oncelik o, Integer sorumlu) {
        return grup.gorevEkle(ad, "", BUGUN.plusDays(gunSonra), o, GorevDurumu.BASLAMADI, sorumlu);
    }

    @Test
    void gorevEkle_numaraAtarVeAranabilir() {
        Gorev a = ekle("Rapor", 3, Oncelik.ORTA, ali);
        Gorev b = ekle("Sunum", 5, Oncelik.DUSUK, null);
        assertEquals(1, a.getGorevNo());
        assertEquals(2, b.getGorevNo());
        assertSame(b, grup.gorevAra(2));
        assertNull(grup.gorevAra(3));
        assertEquals(List.of(a, b), grup.getGorevler());
    }

    @Test
    void gorevAra_metinVeNumara() {
        Gorev a = ekle("İstatistik ödevi", 3, Oncelik.ORTA, null);
        Gorev b = ekle("Sunum hazırla", 5, Oncelik.DUSUK, null);
        assertEquals(List.of(a), grup.gorevAra("istatistik")); // Türkçe İ/i duyarsız
        assertEquals(List.of(b), grup.gorevAra("#2"));
        assertEquals(List.of(b), grup.gorevAra("SUNUM"));
        assertTrue(grup.gorevAra("yok").isEmpty());
    }

    @Test
    void silindikten_sonraNumaraTekrarKullanilmaz() {
        ekle("A", 1, Oncelik.ORTA, null);
        ekle("B", 1, Oncelik.ORTA, null);
        grup.gorevSil(2);
        assertEquals(3, ekle("C", 1, Oncelik.ORTA, null).getGorevNo());
        assertThrows(IllegalArgumentException.class, () -> grup.gorevSil(99));
    }

    @Test
    void sorumluIndeksi_guncelKalir() {
        Gorev a = ekle("A", 1, Oncelik.ORTA, ali);
        Gorev b = ekle("B", 2, Oncelik.ORTA, ali);
        assertEquals(List.of(a, b), grup.sorumluyaGoreGorevler(ali));
        grup.gorevGuncelle(b.getGorevNo(), "B", "", b.getTeslimTarihi(), Oncelik.ORTA, GorevDurumu.BASLAMADI, ayse);
        assertEquals(List.of(a), grup.sorumluyaGoreGorevler(ali));
        assertEquals(List.of(b), grup.sorumluyaGoreGorevler(ayse));
        grup.gorevSil(a.getGorevNo());
        assertTrue(grup.sorumluyaGoreGorevler(ali).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> ekle("X", 1, Oncelik.ORTA, 999));
    }

    @Test
    void sirala_tarihVeOncelikle() {
        Gorev uzak = ekle("Uzak", 10, Oncelik.YUKSEK, null);
        Gorev yakinDusuk = ekle("Yakın düşük", 1, Oncelik.DUSUK, null);
        Gorev yakinYuksek = ekle("Yakın yüksek", 1, Oncelik.YUKSEK, null);
        Gorev orta = ekle("Orta", 5, Oncelik.ORTA, null);
        assertEquals(List.of(yakinYuksek, yakinDusuk, orta, uzak), grup.gorevSirala(SiralamaOlcutu.TESLIM_TARIHI));
        assertEquals(List.of(yakinYuksek, uzak, orta, yakinDusuk), grup.gorevSirala(SiralamaOlcutu.ONCELIK));
        assertEquals(List.of(uzak, yakinDusuk, yakinYuksek, orta), grup.gorevSirala(SiralamaOlcutu.EKLENME_SIRASI));

        assertSame(yakinYuksek, grup.siradakiGorev());
        grup.gorevDurumuGuncelle(yakinYuksek.getGorevNo(), GorevDurumu.BITTI);
        assertSame(yakinDusuk, grup.siradakiGorev());
        assertEquals(List.of(yakinDusuk, orta, uzak), grup.acilGorevSirasi());
    }

    @Test
    void geriAl_ekleSilGuncelleDurum() {
        Gorev a = ekle("A", 1, Oncelik.ORTA, ali);
        Gorev b = ekle("B", 2, Oncelik.ORTA, null);
        Gorev c = ekle("C", 3, Oncelik.ORTA, null);

        grup.gorevSil(b.getGorevNo());
        grup.gorevDurumuGuncelle(a.getGorevNo(), GorevDurumu.YAPILIYOR);
        grup.gorevGuncelle(a.getGorevNo(), "A2", "açıklama", BUGUN, Oncelik.YUKSEK, GorevDurumu.BITTI, ayse);
        assertEquals(6, grup.islemGecmisi().size()); // 3 ekle + sil + durum + güncelle
        assertTrue(grup.islemGecmisi().get(0).startsWith("Görev güncellendi"));

        grup.geriAl(); // güncellemeyi geri al
        assertEquals("A", a.getGorevAdi());
        assertEquals(GorevDurumu.YAPILIYOR, a.getGorevDurumu());
        assertEquals(ali, a.getSorumluNo());
        assertEquals(List.of(a), grup.sorumluyaGoreGorevler(ali));
        assertTrue(grup.sorumluyaGoreGorevler(ayse).isEmpty());

        grup.geriAl(); // durum değişikliği
        assertEquals(GorevDurumu.BASLAMADI, a.getGorevDurumu());

        grup.geriAl(); // silmeyi geri al: eski konumuna döner
        assertEquals(List.of(a, b, c), grup.getGorevler());
        assertSame(b, grup.gorevAra(b.getGorevNo()));

        grup.geriAl(); // C eklemesini geri al
        assertNull(grup.gorevAra(c.getGorevNo()));
        assertEquals(2, grup.gorevSayisi());

        grup.geriAl();
        grup.geriAl();
        assertEquals(0, grup.gorevSayisi());
        assertFalse(grup.geriAlinabilirMi());
        assertNull(grup.geriAl());
    }

    @Test
    void gecersizGuncelleme_goreviBozmaz() {
        Gorev a = ekle("A", 1, Oncelik.ORTA, null);
        assertThrows(IllegalArgumentException.class,
                () -> grup.gorevGuncelle(a.getGorevNo(), "  ", "", BUGUN, Oncelik.ORTA, GorevDurumu.BITTI, null));
        assertEquals("A", a.getGorevAdi());
        assertEquals(GorevDurumu.BASLAMADI, a.getGorevDurumu());
        assertEquals(1, grup.islemGecmisi().size());
    }

    @Test
    void uyeSiniri_veSorumlu() {
        grup.uyeEkle("Can");
        grup.uyeEkle("Deniz");
        assertTrue(grup.uyeSayisiGecerliMi());
        assertThrows(IllegalStateException.class, () -> grup.uyeEkle("Ece"));

        assertNull(grup.getSorumlu());
        grup.sorumluAta(ali);
        assertEquals(ali, grup.getSorumlu().getUyeNo());
        assertInstanceOf(GrupSorumlusu.class, grup.uyeAra(ali));
        grup.sorumluAta(ayse);
        assertEquals(ayse, grup.getSorumlu().getUyeNo());
        assertFalse(grup.uyeAra(ali).sorumluMu());
        assertEquals(1, grup.getUyeler().stream().filter(GrupUyesi::sorumluMu).count());

        grup.geriAl();
        assertEquals(ali, grup.getSorumlu().getUyeNo());
        grup.geriAl();
        assertNull(grup.getSorumlu());
    }

    @Test
    void uyeSil_gorevleriSorumlusuzBirakirVeGeriAlinir() {
        Gorev a = ekle("A", 1, Oncelik.ORTA, ali);
        grup.sorumluAta(ali);
        grup.uyeSil(ali);
        assertNull(a.getSorumluNo());
        assertNull(grup.uyeAra(ali));
        assertNull(grup.getSorumlu());
        assertEquals(1, grup.uyeSayisi());

        grup.geriAl();
        assertEquals(ali, a.getSorumluNo());
        assertEquals(List.of(a), grup.sorumluyaGoreGorevler(ali));
        assertEquals(ali, grup.getSorumlu().getUyeNo());
        assertEquals("Ali", grup.getUyeler().get(0).getUyeAdi());
    }

    @Test
    void uyeEkle_sorumluAtamasiSonrasiGeriAlinabilir() {
        grup.islemGecmisiniTemizle();
        int can = grup.uyeEkle("Can").getUyeNo();
        grup.sorumluAta(can);      // nesne GrupSorumlusu ile değiştirilir
        grup.uyeAdiGuncelle(can, "Can Yılmaz");
        grup.geriAl();
        assertEquals("Can", grup.uyeAra(can).getUyeAdi());
        grup.geriAl();
        grup.geriAl();             // eklemeyi geri al: değişmiş nesneye rağmen silinmeli
        assertNull(grup.uyeAra(can));
        assertEquals(2, grup.uyeSayisi());
    }

    @Test
    void istatistikVeProjeDurumu() {
        Proje p = new Proje(1, "P", "", grup);
        assertEquals(ProjeDurumu.BASLAMADI, p.getProjeDurumu());
        Gorev a = ekle("A", -2, Oncelik.ORTA, null);
        Gorev b = ekle("B", 3, Oncelik.ORTA, null);
        assertEquals(1, grup.gecikmisGorevSayisi(BUGUN));
        assertEquals(ProjeDurumu.BASLAMADI, p.getProjeDurumu());
        grup.gorevDurumuGuncelle(a.getGorevNo(), GorevDurumu.BITTI);
        assertEquals(ProjeDurumu.YAPILIYOR, p.getProjeDurumu());
        assertEquals(50, grup.ilerlemeYuzdesi());
        assertEquals(0, grup.gecikmisGorevSayisi(BUGUN));
        grup.gorevDurumuGuncelle(b.getGorevNo(), GorevDurumu.BITTI);
        assertEquals(ProjeDurumu.BITTI, p.getProjeDurumu());
        assertEquals(100, grup.ilerlemeYuzdesi());
    }
}
