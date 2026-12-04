# VY-006 | Öğrenci Proje ve Görev Takip Sistemi

Bir proje grubunun görevlerini **sorumlu, öncelik ve teslim tarihiyle** takip eden JavaFX masaüstü uygulaması.
Görevler **Yapılacak → Devam Ediyor → Tamamlandı** durumları arasında yönetilir.

Bu proje, [veri-yapilari-projesi2026/Veri-Yapilari](https://github.com/veri-yapilari-projesi2026/Veri-Yapilari)
deposundaki kod iskeleti ve UML diyagramı referans alınarak baştan sona tamamlanmış hâlidir.
Dört temel veri yapısı (Çift Yönlü Bağlı Liste, Hash Tablosu, Öncelik Kuyruğu, Yığın) Java Collections
kullanılmadan **sıfırdan yazılmıştır** ve uygulamanın her işleminde gerçekten kullanılır.

![Görev listesi](docs/ekran-goruntuleri/gorev-listesi.png)

---

## Özellikler

| Ekran | Neler yapılabilir |
|---|---|
| **Projeler (sol panel)** | Birden çok proje oluşturma, düzenleme, silme; her projenin ilerleme çubuğu |
| **Özet** | Görev sayaçları, gecikmiş görevler, *sıradaki görev* kartı, acil görev sırası, işlem geçmişi |
| **Görev Listesi** | Görev ekle/düzenle/sil, metin veya `#numara` ile arama, durum/sorumlu filtresi, teslim tarihi veya önceliğe göre sıralama, gecikmiş görevleri kırmızı vurgulama, sağ tık menüsü |
| **Pano (Kanban)** | Üç sütunlu pano; kartları **sürükle-bırak** veya ◀ ▶ ile taşıma |
| **Grup Üyeleri** | 2–4 üye kuralı, grup sorumlusu (★) atama, üyenin görevlerini ve tamamlanma oranını görme |
| **Geri Al** | Ekleme, silme, güncelleme, durum değişikliği, üye işlemleri — hepsi `Ctrl+Z` ile geri alınır |
| **Kalıcılık** | Her değişiklik otomatik olarak `~/.ogrenci-gorev-takip/veri.tsv` dosyasına kaydedilir |

**Klavye kısayolları:** `Ctrl+N` yeni görev · `Ctrl+Z` geri al · `Ctrl+F` arama · `Enter` düzenle · `Delete` sil · `Esc` aramayı temizle

| Özet | Pano |
|---|---|
| ![Özet](docs/ekran-goruntuleri/ozet.png) | ![Pano](docs/ekran-goruntuleri/pano.png) |
| **Grup Üyeleri** | **Görev diyaloğu** |
| ![Üyeler](docs/ekran-goruntuleri/uyeler.png) | ![Diyalog](docs/ekran-goruntuleri/gorev-diyalogu.png) |

---

## Çalıştırma

Gereksinim: **JDK 17 veya üzeri** (Maven kurmanıza gerek yok, depo Maven Wrapper içerir; JavaFX otomatik indirilir).

```bash
# Linux / macOS
./mvnw javafx:run

# Windows
mvnw.cmd javafx:run
```

Testleri çalıştırmak için:

```bash
./mvnw test
```

**IDE'den çalıştırma (IntelliJ / Eclipse / VS Code):** Projeyi *Maven projesi* olarak açın ve
`ogrencigorevtakip.Main` sınıfını çalıştırın. (Bu başlatıcı sınıf `Application`'dan türemediği için
modül yolu ayarı gerektirmez.)

İlk açılışta, referans projedeki ekip ve iş bölümüyle hazırlanmış örnek bir proje oluşturulur.
Farklı bir veri dosyası kullanmak için: `-Dgorevtakip.veri=/yol/veri.tsv`

---

## Veri Yapıları ve Kullanıldıkları Yerler

| Veri yapısı | Sınıf | Uygulamada nerede? | Karmaşıklık |
|---|---|---|---|
| **Çift Yönlü Bağlı Liste** | `CiftYonluBagliListe<T>` | Grubun görev ve üye listeleri (CRUD). Geri almada silinen görev eski konumuna `arayaEkle` ile döner. | Baş/son ekleme O(1), düğüm silme O(1) |
| **Hash Tablosu** (ayrık zincirleme, otomatik büyüme) | `HashTablosu<K,V>` | Görev no → görev, üye no → üye, **sorumlu no → görevleri** indeksleri; `#5` araması, sorumlu filtresi, üyenin görevleri | Ortalama O(1) |
| **Öncelik Kuyruğu** (dizi tabanlı min-heap) | `OncelikKuyrugu<T>` | Teslim tarihi / önceliğe göre sıralama, *Sıradaki Görev*, *Acil Görev Sırası*, Kanban sütun sırası | Ekle/çıkar O(log n), bak O(1) |
| **Yığın** (bağlı düğümler, kapasite 50) | `GeriAlYigini<T>` | Geri alma mekanizması ve *İşlem Geçmişi* (Command deseni: `GeriAlinabilirIslem`) | push/pop O(1) |

---

## Sınıf Diyagramı

Orijinal UML: [`docs/projectUML.jpg`](docs/projectUML.jpg). Uygulamanın son hâli:

```mermaid
classDiagram
    direction TB
    class Proje {
        -int projeNo
        -String projeAdi
        -String aciklama
        +getProjeDurumu() ProjeDurumu
    }
    class Grup {
        -String grupAdi
        -CiftYonluBagliListe~Gorev~ gorevler
        -CiftYonluBagliListe~GrupUyesi~ uyeler
        -HashTablosu~Integer,Gorev~ gorevIndeksi
        -HashTablosu~Integer,GrupUyesi~ uyeIndeksi
        -HashTablosu~Integer,Liste~ sorumluIndeksi
        -GeriAlYigini~GeriAlinabilirIslem~ geriAlYigini
        +gorevEkle(...) Gorev
        +gorevSil(gorevNo) Gorev
        +gorevGuncelle(...)
        +gorevDurumuGuncelle(gorevNo, durum)
        +gorevAra(gorevNo) Gorev
        +gorevAra(metin) List~Gorev~
        +gorevSirala(olcut) List~Gorev~
        +siradakiGorev() Gorev
        +gorevDurumuGeriAl() String
        +uyeEkle(ad) GrupUyesi
        +uyeSil(uyeNo)
        +sorumluAta(uyeNo)
    }
    class Gorev {
        +int gorevNo
        -String gorevAdi
        -String aciklama
        -LocalDate teslimTarihi
        -Oncelik oncelik
        -GorevDurumu gorevDurumu
        -Integer sorumluNo
        +gorevGuncelle(durum)
        +gecikmisMi(bugun) boolean
    }
    class GrupUyesi {
        -int uyeNo
        -String uyeAdi
        +sorumluMu() boolean
    }
    class GrupSorumlusu
    class GorevDurumu {
        <<enumeration>>
        BASLAMADI
        YAPILIYOR
        BITTI
    }
    class ProjeDurumu {
        <<enumeration>>
        BASLAMADI
        YAPILIYOR
        BITTI
    }
    class Oncelik {
        <<enumeration>>
        YUKSEK
        ORTA
        DUSUK
    }
    Proje "1" *-- "1" Grup
    Grup "1" o-- "*" Gorev
    Grup "1" *-- "2..4" GrupUyesi
    GrupUyesi <|-- GrupSorumlusu
    Grup "1" -- "0..1" GrupSorumlusu : sorumlu
    Gorev --> GorevDurumu
    Gorev --> Oncelik
    Proje ..> ProjeDurumu : hesaplanır
```

**Orijinal UML'e göre farklar:**
- `oncelik : int` yerine tip güvenli `Oncelik` enum'u kullanıldı (`getDeger()` ile int değeri korunur: 1 = Yüksek).
- `ProjeDurumu` elle girilmek yerine görevlerin durumlarından otomatik hesaplanır.
- Görevlere `aciklama` ve `sorumluNo` alanları eklendi (README'deki "sorumlu ile takip" gereksinimi için).
- `gorevDurumuGeriAl` yalnız durum değişikliklerini değil, tüm işlemleri geri alabilen genel bir `geriAl()` mekanizmasına genişletildi.

---

## Proje Yapısı

```
ogrenci-gorev-takip-sistemi/
├── docs/                         # Orijinal UML ve ekran görüntüleri
├── pom.xml                       # Maven + JavaFX 21
├── mvnw, mvnw.cmd, .mvn/         # Maven Wrapper
└── src/
    ├── main/java/ogrencigorevtakip/
    │   ├── Main.java             # Başlatıcı
    │   ├── datastructures/       # CiftYonluBagliListe, HashTablosu, OncelikKuyrugu, GeriAlYigini
    │   ├── model/                # Proje, Grup, Gorev, GrupUyesi, GrupSorumlusu, enum'lar
    │   ├── service/              # ProjeYoneticisi (+ örnek veri)
    │   ├── persistence/          # VeriDeposu (dosyaya kaydet / yükle)
    │   └── ui/                   # JavaFX ekranları ve diyaloglar
    ├── main/resources/ogrencigorevtakip/ui/stil.css
    └── test/java/                # JUnit 5 testleri (24 test)
```

---

## Ekip ve İş Bölümü

| Üye | Sorumluluk | İlgili sınıflar |
|---|---|---|
| Ceren Çetin | Görev ve Üye Sorgulama & Hash Table | `HashTablosu`, `Grup.gorevAra`, `Grup.sorumluyaGoreGorevler` |
| Ebrar Gökçe Bahşi | Görev Öncelik/Tarih Sıralaması & Priority Queue | `OncelikKuyrugu`, `SiralamaOlcutu`, `Grup.gorevSirala` |
| Gül Çevik | Geri Alma (Undo) & Stack | `GeriAlYigini`, `GeriAlinabilirIslem`, `Grup.geriAl` |
| İbrahim Halil Yıldırım | Görev Listesi CRUD & Doubly Linked List | `CiftYonluBagliListe`, `Grup.gorevEkle/Sil/Guncelle` |

**Teknolojiler:** Java 17+, JavaFX 21, Maven, JUnit 5, GitHub
