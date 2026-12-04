package ogrencigorevtakip.datastructures;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/**
 * Çift yönlü bağlı liste (Doubly Linked List).
 * <p>
 * Görev ve üye listelerinin dinamik yönetimi için kullanılır. Baştan/sondan ekleme
 * ve düğüm referansı bilinen bir elemanı silme O(1) maliyetlidir.
 *
 * @param <T> listede tutulan eleman tipi
 */
public class CiftYonluBagliListe<T> implements Iterable<T> {

    private static final class Dugum<T> {
        T veri;
        Dugum<T> onceki;
        Dugum<T> sonraki;

        Dugum(T veri) {
            this.veri = veri;
        }
    }

    private Dugum<T> bas;
    private Dugum<T> son;
    private int boyut;

    /** Listenin sonuna ekler. O(1) */
    public void sonaEkle(T veri) {
        Dugum<T> yeni = new Dugum<>(veri);
        if (son == null) {
            bas = son = yeni;
        } else {
            yeni.onceki = son;
            son.sonraki = yeni;
            son = yeni;
        }
        boyut++;
    }

    /** Listenin başına ekler. O(1) */
    public void basaEkle(T veri) {
        Dugum<T> yeni = new Dugum<>(veri);
        if (bas == null) {
            bas = son = yeni;
        } else {
            yeni.sonraki = bas;
            bas.onceki = yeni;
            bas = yeni;
        }
        boyut++;
    }

    /**
     * Verilen indekse ekler (0 = baş, boyut = son). Geri alma işleminde silinen
     * elemanı eski konumuna koymak için kullanılır. O(n)
     */
    public void arayaEkle(int indeks, T veri) {
        if (indeks < 0 || indeks > boyut) {
            throw new IndexOutOfBoundsException("Geçersiz indeks: " + indeks);
        }
        if (indeks == 0) {
            basaEkle(veri);
            return;
        }
        if (indeks == boyut) {
            sonaEkle(veri);
            return;
        }
        Dugum<T> hedef = dugumGetir(indeks);
        Dugum<T> yeni = new Dugum<>(veri);
        yeni.onceki = hedef.onceki;
        yeni.sonraki = hedef;
        hedef.onceki.sonraki = yeni;
        hedef.onceki = yeni;
        boyut++;
    }

    /** İndeksteki elemanı döndürür. Baştan ya da sondan (hangisi yakınsa) yürür. */
    public T getir(int indeks) {
        return dugumGetir(indeks).veri;
    }

    /** İlk eşleşen elemanı siler, silindiyse true döner. */
    public boolean sil(T veri) {
        for (Dugum<T> d = bas; d != null; d = d.sonraki) {
            if (d.veri == null ? veri == null : d.veri.equals(veri)) {
                dugumuCikar(d);
                return true;
            }
        }
        return false;
    }

    /** Koşulu sağlayan ilk elemanı siler ve döndürür; yoksa null. */
    public T ilkiniSil(Predicate<T> kosul) {
        for (Dugum<T> d = bas; d != null; d = d.sonraki) {
            if (kosul.test(d.veri)) {
                dugumuCikar(d);
                return d.veri;
            }
        }
        return null;
    }

    /** İndeksteki elemanı siler ve döndürür. */
    public T indekstenSil(int indeks) {
        Dugum<T> d = dugumGetir(indeks);
        dugumuCikar(d);
        return d.veri;
    }

    /** İndeksteki elemanı yenisiyle değiştirir, eskisini döndürür. */
    public T degistir(int indeks, T yeniVeri) {
        Dugum<T> d = dugumGetir(indeks);
        T eski = d.veri;
        d.veri = yeniVeri;
        return eski;
    }

    /** Koşulu sağlayan ilk elemanın indeksini döndürür; yoksa -1. */
    public int indeksBul(Predicate<T> kosul) {
        int i = 0;
        for (Dugum<T> d = bas; d != null; d = d.sonraki, i++) {
            if (kosul.test(d.veri)) {
                return i;
            }
        }
        return -1;
    }

    /** Koşulu sağlayan ilk elemanı döndürür; yoksa null. */
    public T bul(Predicate<T> kosul) {
        for (Dugum<T> d = bas; d != null; d = d.sonraki) {
            if (kosul.test(d.veri)) {
                return d.veri;
            }
        }
        return null;
    }

    /** Koşulu sağlayan tüm elemanları yeni bir listede döndürür. */
    public CiftYonluBagliListe<T> filtrele(Predicate<T> kosul) {
        CiftYonluBagliListe<T> sonuc = new CiftYonluBagliListe<>();
        for (Dugum<T> d = bas; d != null; d = d.sonraki) {
            if (kosul.test(d.veri)) {
                sonuc.sonaEkle(d.veri);
            }
        }
        return sonuc;
    }

    public boolean icerir(T veri) {
        return indeksBul(x -> x == null ? veri == null : x.equals(veri)) >= 0;
    }

    public T ilk() {
        if (bas == null) throw new NoSuchElementException("Liste boş");
        return bas.veri;
    }

    public T sonuncu() {
        if (son == null) throw new NoSuchElementException("Liste boş");
        return son.veri;
    }

    public int boyut() {
        return boyut;
    }

    public boolean bosMu() {
        return boyut == 0;
    }

    public void temizle() {
        bas = son = null;
        boyut = 0;
    }

    /** Elemanları baştan sona java.util.List olarak döndürür (arayüz bağlama için). */
    public List<T> listeyeDonustur() {
        List<T> liste = new ArrayList<>(boyut);
        for (T t : this) {
            liste.add(t);
        }
        return liste;
    }

    /** Elemanları sondan başa doğru döndürür (önceki bağlantıları kullanılarak). */
    public List<T> tersListe() {
        List<T> liste = new ArrayList<>(boyut);
        for (Dugum<T> d = son; d != null; d = d.onceki) {
            liste.add(d.veri);
        }
        return liste;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Dugum<T> simdiki = bas;

            @Override
            public boolean hasNext() {
                return simdiki != null;
            }

            @Override
            public T next() {
                if (simdiki == null) throw new NoSuchElementException();
                T veri = simdiki.veri;
                simdiki = simdiki.sonraki;
                return veri;
            }
        };
    }

    // ---------------- Yardımcı metotlar ----------------

    private Dugum<T> dugumGetir(int indeks) {
        if (indeks < 0 || indeks >= boyut) {
            throw new IndexOutOfBoundsException("Geçersiz indeks: " + indeks + ", boyut: " + boyut);
        }
        Dugum<T> d;
        if (indeks < boyut / 2) {
            d = bas;
            for (int i = 0; i < indeks; i++) d = d.sonraki;
        } else {
            d = son;
            for (int i = boyut - 1; i > indeks; i--) d = d.onceki;
        }
        return d;
    }

    private void dugumuCikar(Dugum<T> d) {
        if (d.onceki == null) {
            bas = d.sonraki;
        } else {
            d.onceki.sonraki = d.sonraki;
        }
        if (d.sonraki == null) {
            son = d.onceki;
        } else {
            d.sonraki.onceki = d.onceki;
        }
        d.onceki = d.sonraki = null;
        boyut--;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (Dugum<T> d = bas; d != null; d = d.sonraki) {
            sb.append(d.veri);
            if (d.sonraki != null) sb.append(" <-> ");
        }
        return sb.append("]").toString();
    }
}
