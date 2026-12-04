package ogrencigorevtakip.datastructures;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Ayrık zincirleme (separate chaining) yöntemiyle çakışma çözen hash tablosu.
 * <p>
 * Görev numarasına, üye numarasına veya sorumluya göre ortalama O(1) erişim
 * sağlamak için kullanılır. Doluluk oranı 0.75'i geçince tablo iki katına büyütülür.
 *
 * @param <K> anahtar tipi
 * @param <V> değer tipi
 */
public class HashTablosu<K, V> {

    private static final int VARSAYILAN_KAPASITE = 16;
    private static final double MAKS_DOLULUK_ORANI = 0.75;

    private static final class Dugum<K, V> {
        final K anahtar;
        V deger;
        Dugum<K, V> sonraki;

        Dugum(K anahtar, V deger, Dugum<K, V> sonraki) {
            this.anahtar = anahtar;
            this.deger = deger;
            this.sonraki = sonraki;
        }
    }

    private Dugum<K, V>[] tablo;
    private int boyut;

    public HashTablosu() {
        this(VARSAYILAN_KAPASITE);
    }

    @SuppressWarnings("unchecked")
    public HashTablosu(int kapasite) {
        if (kapasite < 1) throw new IllegalArgumentException("Kapasite pozitif olmalı");
        tablo = (Dugum<K, V>[]) new Dugum[kapasite];
    }

    /** Anahtarı tablo indeksine dönüştürür. Negatif hash'lere karşı korunur. */
    private int hashHesapla(Object anahtar, int uzunluk) {
        int h = Objects.hashCode(anahtar);
        h ^= (h >>> 16); // üst bitleri de dağılıma kat
        return Math.floorMod(h, uzunluk);
    }

    /** Ekler ya da günceller. Önceki değeri (yoksa null) döndürür. */
    public V ekle(K anahtar, V deger) {
        int indeks = hashHesapla(anahtar, tablo.length);
        for (Dugum<K, V> d = tablo[indeks]; d != null; d = d.sonraki) {
            if (Objects.equals(d.anahtar, anahtar)) {
                V eski = d.deger;
                d.deger = deger;
                return eski;
            }
        }
        tablo[indeks] = new Dugum<>(anahtar, deger, tablo[indeks]); // zincirin başına ekle
        boyut++;
        if ((double) boyut / tablo.length > MAKS_DOLULUK_ORANI) {
            yenidenBoyutlandir(tablo.length * 2);
        }
        return null;
    }

    /** Anahtara karşılık gelen değeri döndürür; yoksa null. */
    public V ara(K anahtar) {
        int indeks = hashHesapla(anahtar, tablo.length);
        for (Dugum<K, V> d = tablo[indeks]; d != null; d = d.sonraki) {
            if (Objects.equals(d.anahtar, anahtar)) {
                return d.deger;
            }
        }
        return null;
    }

    public boolean anahtarVarMi(K anahtar) {
        int indeks = hashHesapla(anahtar, tablo.length);
        for (Dugum<K, V> d = tablo[indeks]; d != null; d = d.sonraki) {
            if (Objects.equals(d.anahtar, anahtar)) {
                return true;
            }
        }
        return false;
    }

    /** Anahtarı siler, silinen değeri (yoksa null) döndürür. */
    public V sil(K anahtar) {
        int indeks = hashHesapla(anahtar, tablo.length);
        Dugum<K, V> onceki = null;
        for (Dugum<K, V> d = tablo[indeks]; d != null; onceki = d, d = d.sonraki) {
            if (Objects.equals(d.anahtar, anahtar)) {
                if (onceki == null) {
                    tablo[indeks] = d.sonraki;
                } else {
                    onceki.sonraki = d.sonraki;
                }
                boyut--;
                return d.deger;
            }
        }
        return null;
    }

    public List<K> anahtarlar() {
        List<K> liste = new ArrayList<>(boyut);
        for (Dugum<K, V> kova : tablo) {
            for (Dugum<K, V> d = kova; d != null; d = d.sonraki) {
                liste.add(d.anahtar);
            }
        }
        return liste;
    }

    public List<V> degerler() {
        List<V> liste = new ArrayList<>(boyut);
        for (Dugum<K, V> kova : tablo) {
            for (Dugum<K, V> d = kova; d != null; d = d.sonraki) {
                liste.add(d.deger);
            }
        }
        return liste;
    }

    public int boyut() {
        return boyut;
    }

    public boolean bosMu() {
        return boyut == 0;
    }

    public int kapasite() {
        return tablo.length;
    }

    @SuppressWarnings("unchecked")
    public void temizle() {
        tablo = (Dugum<K, V>[]) new Dugum[VARSAYILAN_KAPASITE];
        boyut = 0;
    }

    @SuppressWarnings("unchecked")
    private void yenidenBoyutlandir(int yeniKapasite) {
        Dugum<K, V>[] eskiTablo = tablo;
        tablo = (Dugum<K, V>[]) new Dugum[yeniKapasite];
        for (Dugum<K, V> kova : eskiTablo) {
            Dugum<K, V> d = kova;
            while (d != null) {
                Dugum<K, V> sonraki = d.sonraki;
                int indeks = hashHesapla(d.anahtar, yeniKapasite);
                d.sonraki = tablo[indeks];
                tablo[indeks] = d;
                d = sonraki;
            }
        }
    }
}
