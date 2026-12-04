package ogrencigorevtakip.datastructures;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Dizi tabanlı ikili min-heap ile gerçeklenmiş öncelik kuyruğu.
 * <p>
 * Teslim tarihi yaklaşan veya önceliği yüksek görevlerin O(log n) maliyetle
 * sıraya konup en acil olanın O(1) ile görülmesi / O(log n) ile çekilmesi için kullanılır.
 * Sıralama ölçütü dışarıdan verilen {@link Comparator} ile belirlenir: karşılaştırıcıya
 * göre "en küçük" eleman kuyruğun başındadır.
 *
 * @param <T> eleman tipi
 */
public class OncelikKuyrugu<T> {

    private Object[] heap;
    private int boyut;
    private final Comparator<? super T> karsilastirici;

    public OncelikKuyrugu(Comparator<? super T> karsilastirici) {
        this.karsilastirici = karsilastirici;
        this.heap = new Object[16];
    }

    /** Elemanı ekler ve yukarı doğru kaydırarak heap özelliğini korur. O(log n) */
    public void ekle(T eleman) {
        if (boyut == heap.length) {
            heap = Arrays.copyOf(heap, heap.length * 2);
        }
        heap[boyut] = eleman;
        yukariKaydir(boyut);
        boyut++;
    }

    /** En öncelikli elemanı çıkarmadan döndürür. O(1) */
    public T bak() {
        if (boyut == 0) throw new NoSuchElementException("Kuyruk boş");
        return eleman(0);
    }

    /** En öncelikli elemanı çıkarır ve döndürür. O(log n) */
    public T cikar() {
        if (boyut == 0) throw new NoSuchElementException("Kuyruk boş");
        T kok = eleman(0);
        boyut--;
        heap[0] = heap[boyut];
        heap[boyut] = null;
        if (boyut > 0) {
            asagiKaydir(0);
        }
        return kok;
    }

    public int boyut() {
        return boyut;
    }

    public boolean bosMu() {
        return boyut == 0;
    }

    /**
     * Kuyruğu bozmadan, elemanları öncelik sırasıyla döndürür (heap sort mantığı).
     * Bir kopya heap üzerinden çalışır. O(n log n)
     */
    public List<T> siraliListe() {
        OncelikKuyrugu<T> kopya = new OncelikKuyrugu<>(karsilastirici);
        kopya.heap = Arrays.copyOf(heap, Math.max(heap.length, 1));
        kopya.boyut = boyut;
        List<T> sonuc = new ArrayList<>(boyut);
        while (!kopya.bosMu()) {
            sonuc.add(kopya.cikar());
        }
        return sonuc;
    }

    // ---------------- Heap yardımcıları ----------------

    @SuppressWarnings("unchecked")
    private T eleman(int i) {
        return (T) heap[i];
    }

    private void yukariKaydir(int i) {
        while (i > 0) {
            int ebeveyn = (i - 1) / 2;
            if (karsilastirici.compare(eleman(i), eleman(ebeveyn)) >= 0) {
                break;
            }
            takas(i, ebeveyn);
            i = ebeveyn;
        }
    }

    private void asagiKaydir(int i) {
        while (true) {
            int sol = 2 * i + 1;
            int sag = sol + 1;
            int enKucuk = i;
            if (sol < boyut && karsilastirici.compare(eleman(sol), eleman(enKucuk)) < 0) {
                enKucuk = sol;
            }
            if (sag < boyut && karsilastirici.compare(eleman(sag), eleman(enKucuk)) < 0) {
                enKucuk = sag;
            }
            if (enKucuk == i) {
                return;
            }
            takas(i, enKucuk);
            i = enKucuk;
        }
    }

    private void takas(int a, int b) {
        Object gecici = heap[a];
        heap[a] = heap[b];
        heap[b] = gecici;
    }
}
