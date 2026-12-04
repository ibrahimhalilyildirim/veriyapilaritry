package ogrencigorevtakip.datastructures;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class VeriYapilariTest {

    // ---------------- Çift yönlü bağlı liste ----------------

    @Test
    void bagliListe_ekleSilVeTersSira() {
        CiftYonluBagliListe<Integer> l = new CiftYonluBagliListe<>();
        l.sonaEkle(2);
        l.sonaEkle(3);
        l.basaEkle(1);
        l.arayaEkle(3, 4);
        l.arayaEkle(1, 9);
        assertEquals(List.of(1, 9, 2, 3, 4), l.listeyeDonustur());
        assertEquals(List.of(4, 3, 2, 9, 1), l.tersListe());

        assertTrue(l.sil(9));
        assertFalse(l.sil(42));
        assertEquals(1, l.indekstenSil(0));
        assertEquals(4, l.indekstenSil(2));
        assertEquals(List.of(2, 3), l.listeyeDonustur());
        assertEquals(List.of(3, 2), l.tersListe());
        assertEquals(2, l.ilk());
        assertEquals(3, l.sonuncu());
        assertEquals(2, l.boyut());
    }

    @Test
    void bagliListe_sorgular() {
        CiftYonluBagliListe<String> l = new CiftYonluBagliListe<>();
        for (String s : new String[]{"a", "bb", "ccc", "dd"}) l.sonaEkle(s);
        assertEquals(2, l.indeksBul(s -> s.length() == 3));
        assertEquals("bb", l.bul(s -> s.length() == 2));
        assertEquals(List.of("bb", "dd"), l.filtrele(s -> s.length() == 2).listeyeDonustur());
        assertEquals("ccc", l.getir(2));
        assertEquals("ccc", l.degistir(2, "x"));
        assertEquals("x", l.ilkiniSil(s -> s.equals("x")));
        assertNull(l.ilkiniSil(s -> s.equals("yok")));
        assertThrows(IndexOutOfBoundsException.class, () -> l.getir(10));
        l.temizle();
        assertTrue(l.bosMu());
        assertThrows(NoSuchElementException.class, l::ilk);
    }

    @Test
    void bagliListe_tekElemanliSilme() {
        CiftYonluBagliListe<Integer> l = new CiftYonluBagliListe<>();
        l.sonaEkle(7);
        assertTrue(l.sil(7));
        assertTrue(l.bosMu());
        l.sonaEkle(8);
        assertEquals(List.of(8), l.tersListe());
    }

    // ---------------- Hash tablosu ----------------

    @Test
    void hashTablosu_ekleAraGuncelleSil() {
        HashTablosu<Integer, String> h = new HashTablosu<>(4);
        assertNull(h.ekle(1, "bir"));
        assertNull(h.ekle(5, "beş")); // 4'lük tabloda 1 ile çakışabilir
        assertEquals("bir", h.ekle(1, "BİR"));
        assertEquals("BİR", h.ara(1));
        assertEquals("beş", h.ara(5));
        assertNull(h.ara(99));
        assertEquals(2, h.boyut());
        assertEquals("BİR", h.sil(1));
        assertNull(h.sil(1));
        assertFalse(h.anahtarVarMi(1));
        assertTrue(h.anahtarVarMi(5));
    }

    @Test
    void hashTablosu_buyurVeVeriKaybetmez() {
        HashTablosu<Integer, Integer> h = new HashTablosu<>(2);
        for (int i = -500; i < 500; i++) h.ekle(i, i * 10);
        assertEquals(1000, h.boyut());
        assertTrue(h.kapasite() > 1000);
        for (int i = -500; i < 500; i++) assertEquals(i * 10, h.ara(i));
        for (int i = -500; i < 500; i += 2) h.sil(i);
        assertEquals(500, h.boyut());
        assertNull(h.ara(0));
        assertEquals(10, h.ara(1));
        assertEquals(500, h.anahtarlar().size());
    }

    @Test
    void hashTablosu_nullAnahtar() {
        HashTablosu<String, Integer> h = new HashTablosu<>();
        h.ekle(null, 1);
        assertEquals(1, h.ara(null));
        assertEquals(1, h.sil(null));
    }

    // ---------------- Öncelik kuyruğu (min-heap) ----------------

    @Test
    void oncelikKuyrugu_siraliCikarir() {
        OncelikKuyrugu<Integer> k = new OncelikKuyrugu<>(Comparator.naturalOrder());
        Random r = new Random(42);
        List<Integer> beklenen = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            int x = r.nextInt(1000);
            k.ekle(x);
            beklenen.add(x);
        }
        beklenen.sort(Comparator.naturalOrder());
        assertEquals(beklenen.get(0), k.bak());
        assertEquals(beklenen, k.siraliListe());
        assertEquals(300, k.boyut()); // siraliListe kuyruğu bozmaz
        List<Integer> cikan = new ArrayList<>();
        while (!k.bosMu()) cikan.add(k.cikar());
        assertEquals(beklenen, cikan);
        assertThrows(NoSuchElementException.class, k::cikar);
        assertThrows(NoSuchElementException.class, k::bak);
    }

    @Test
    void oncelikKuyrugu_karsilastiriciyaUyar() {
        OncelikKuyrugu<String> k = new OncelikKuyrugu<>(Comparator.comparingInt(String::length).reversed());
        k.ekle("aa");
        k.ekle("aaaa");
        k.ekle("a");
        assertEquals("aaaa", k.cikar());
        assertEquals("aa", k.cikar());
        assertEquals("a", k.cikar());
    }

    // ---------------- Geri alma yığını ----------------

    @Test
    void yigin_lifo() {
        GeriAlYigini<String> y = new GeriAlYigini<>();
        y.push("1");
        y.push("2");
        y.push("3");
        assertEquals("3", y.peek());
        assertEquals(List.of("3", "2", "1"), y.tepedenListe());
        assertEquals("3", y.pop());
        assertEquals("2", y.pop());
        assertEquals(1, y.boyut());
        assertEquals("1", y.pop());
        assertTrue(y.isEmpty());
        assertThrows(NoSuchElementException.class, y::pop);
    }

    @Test
    void yigin_kapasiteAsilincaEnEskiyiAtar() {
        GeriAlYigini<Integer> y = new GeriAlYigini<>(3);
        for (int i = 1; i <= 5; i++) y.push(i);
        assertEquals(3, y.boyut());
        assertEquals(List.of(5, 4, 3), y.tepedenListe());
    }
}
