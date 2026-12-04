package ogrencigorevtakip.datastructures;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Bağlı düğümlerle gerçeklenmiş yığın (Stack) — geri alma (undo) mekanizması için.
 * <p>
 * Son yapılan işlem en üstte tutulur (LIFO). İsteğe bağlı bir kapasite verilirse
 * kapasite aşıldığında en eski kayıt atılır; böylece bellek sınırsız büyümez.
 *
 * @param <T> yığında tutulan eleman tipi
 */
public class GeriAlYigini<T> {

    private static final class Dugum<T> {
        final T veri;
        Dugum<T> alttaki;

        Dugum(T veri, Dugum<T> alttaki) {
            this.veri = veri;
            this.alttaki = alttaki;
        }
    }

    private Dugum<T> tepe;
    private int boyut;
    private final int kapasite;

    /** Sınırsız kapasiteli yığın. */
    public GeriAlYigini() {
        this(Integer.MAX_VALUE);
    }

    public GeriAlYigini(int kapasite) {
        if (kapasite < 1) throw new IllegalArgumentException("Kapasite pozitif olmalı");
        this.kapasite = kapasite;
    }

    /** Elemanı tepeye koyar. O(1); kapasite aşılırsa en alttaki atılır. */
    public void push(T veri) {
        tepe = new Dugum<>(veri, tepe);
        boyut++;
        if (boyut > kapasite) {
            enAlttakiniAt();
        }
    }

    /** Tepedeki elemanı çıkarır ve döndürür. O(1) */
    public T pop() {
        if (tepe == null) throw new NoSuchElementException("Yığın boş");
        T veri = tepe.veri;
        tepe = tepe.alttaki;
        boyut--;
        return veri;
    }

    /** Tepedeki elemanı çıkarmadan döndürür. O(1) */
    public T peek() {
        if (tepe == null) throw new NoSuchElementException("Yığın boş");
        return tepe.veri;
    }

    public boolean isEmpty() {
        return tepe == null;
    }

    public int boyut() {
        return boyut;
    }

    public void temizle() {
        tepe = null;
        boyut = 0;
    }

    /** Tepeden alta doğru elemanların listesi (işlem geçmişi görünümü için). */
    public List<T> tepedenListe() {
        List<T> liste = new ArrayList<>(boyut);
        for (Dugum<T> d = tepe; d != null; d = d.alttaki) {
            liste.add(d.veri);
        }
        return liste;
    }

    private void enAlttakiniAt() {
        if (tepe == null || tepe.alttaki == null) return;
        Dugum<T> d = tepe;
        while (d.alttaki.alttaki != null) {
            d = d.alttaki;
        }
        d.alttaki = null;
        boyut--;
    }
}
