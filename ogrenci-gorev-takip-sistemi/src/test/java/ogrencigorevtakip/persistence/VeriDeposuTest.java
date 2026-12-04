package ogrencigorevtakip.persistence;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.Oncelik;
import ogrencigorevtakip.model.Proje;
import ogrencigorevtakip.service.ProjeYoneticisi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class VeriDeposuTest {

    @TempDir
    Path klasor;

    @Test
    void kaydetVeYukle_ayniVeriyiVerir() throws IOException {
        ProjeYoneticisi y = ProjeYoneticisi.ornekVeriIle(LocalDate.of(2026, 12, 4));
        Proje p2 = y.projeOlustur("Özel\tkarakterli \\ proje", "çok\nsatırlı açıklama", "Grup 2");
        p2.getGrup().uyeEkle("Zeynep");
        p2.getGrup().gorevEkle("Görev\tsekmeli", "a\\b\nc", LocalDate.of(2027, 1, 1), Oncelik.DUSUK, GorevDurumu.BITTI, 1);
        p2.getGrup().gorevSil(p2.getGrup().gorevEkle("silinecek", "", LocalDate.of(2027, 1, 2), Oncelik.ORTA,
                GorevDurumu.BASLAMADI, null).getGorevNo());

        VeriDeposu depo = new VeriDeposu(klasor.resolve("alt/veri.tsv"));
        depo.kaydet(y);
        ProjeYoneticisi okunan = depo.yukle();

        assertEquals(2, okunan.projeSayisi());
        Proje o1 = okunan.getProjeler().get(0);
        Proje orijinal1 = y.getProjeler().get(0);
        assertEquals(orijinal1.getProjeAdi(), o1.getProjeAdi());
        assertEquals(4, o1.getGrup().uyeSayisi());
        assertEquals(orijinal1.getGrup().getSorumlu().getUyeNo(), o1.getGrup().getSorumlu().getUyeNo());
        assertEquals(orijinal1.getGrup().gorevSayisi(), o1.getGrup().gorevSayisi());
        for (Gorev g : orijinal1.getGrup().getGorevler()) {
            Gorev k = o1.getGrup().gorevAra(g.getGorevNo());
            assertNotNull(k);
            assertEquals(g.getGorevAdi(), k.getGorevAdi());
            assertEquals(g.getAciklama(), k.getAciklama());
            assertEquals(g.getTeslimTarihi(), k.getTeslimTarihi());
            assertEquals(g.getOncelik(), k.getOncelik());
            assertEquals(g.getGorevDurumu(), k.getGorevDurumu());
            assertEquals(g.getSorumluNo(), k.getSorumluNo());
        }
        // sorumlu indeksi yeniden kurulmuş olmalı
        assertEquals(orijinal1.getGrup().sorumluyaGoreGorevler(4).size(), o1.getGrup().sorumluyaGoreGorevler(4).size());

        Proje o2 = okunan.projeAra(p2.getProjeNo());
        assertEquals("Özel\tkarakterli \\ proje", o2.getProjeAdi());
        assertEquals("çok\nsatırlı açıklama", o2.getAciklama());
        Gorev sekmeli = o2.getGrup().gorevAra(1);
        assertEquals("Görev\tsekmeli", sekmeli.getGorevAdi());
        assertEquals("a\\b\nc", sekmeli.getAciklama());
        // silinen görevin numarası yeniden kullanılmamalı
        Grup g2 = o2.getGrup();
        assertEquals(3, g2.gorevEkle("yeni", "", LocalDate.of(2027, 2, 1), Oncelik.ORTA, GorevDurumu.BASLAMADI, null).getGorevNo());
        // yeni proje numarası da çakışmamalı
        assertEquals(3, okunan.projeOlustur("P3", "", "G3").getProjeNo());
        // yüklenen veride geri alma geçmişi olmaz
        assertFalse(o1.getGrup().geriAlinabilirMi());
    }

    @Test
    void bozukDosya_anlasilirHataVerir() throws IOException {
        Path dosya = klasor.resolve("bozuk.tsv");
        Files.writeString(dosya, "PROJE\t1\tP\t\tG\t0\t0\nGOREV\tabc\n");
        IOException e = assertThrows(IOException.class, () -> new VeriDeposu(dosya).yukle());
        assertTrue(e.getMessage().contains("satır 2"));
    }

    @Test
    void kacisla_veAyir_tersIslemlerdir() {
        String s = "a\tb\\c\nd\re";
        String[] alanlar = VeriDeposu.ayir(VeriDeposu.kacisla(s) + "\t" + VeriDeposu.kacisla(""));
        assertEquals(2, alanlar.length);
        assertEquals(s, alanlar[0]);
        assertEquals("", alanlar[1]);
    }
}
