package ogrencigorevtakip.persistence;

import ogrencigorevtakip.model.Gorev;
import ogrencigorevtakip.model.GorevDurumu;
import ogrencigorevtakip.model.Grup;
import ogrencigorevtakip.model.GrupSorumlusu;
import ogrencigorevtakip.model.GrupUyesi;
import ogrencigorevtakip.model.Oncelik;
import ogrencigorevtakip.model.Proje;
import ogrencigorevtakip.service.ProjeYoneticisi;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Verileri sekmeyle ayrılmış basit bir metin dosyasına kaydeder ve okur.
 * <pre>
 * SAYAC  projeNoSayac
 * PROJE  no  ad  aciklama  grupAdi  gorevNoSayac  uyeNoSayac
 * UYE    no  ad  sorumlu(1/0)
 * GOREV  no  ad  aciklama  teslimTarihi  oncelik  durum  sorumluNo(- = yok)
 * </pre>
 * UYE ve GOREV satırları kendilerinden önceki son PROJE satırına aittir.
 */
public class VeriDeposu {

    private static final String BASLIK = "# Ogrenci Gorev Takip Sistemi - veri dosyasi v1";

    private final Path dosya;

    public VeriDeposu(Path dosya) {
        this.dosya = dosya;
    }

    /** Kullanıcının ev dizinindeki varsayılan veri dosyası. */
    public static VeriDeposu varsayilan() {
        return new VeriDeposu(Path.of(System.getProperty("user.home"), ".ogrenci-gorev-takip", "veri.tsv"));
    }

    public Path getDosya() {
        return dosya;
    }

    public boolean dosyaVarMi() {
        return Files.exists(dosya);
    }

    public void kaydet(ProjeYoneticisi yonetici) throws IOException {
        Path klasor = dosya.toAbsolutePath().getParent();
        if (klasor != null) Files.createDirectories(klasor);
        Path gecici = dosya.resolveSibling(dosya.getFileName() + ".tmp");
        try (BufferedWriter w = Files.newBufferedWriter(gecici, StandardCharsets.UTF_8)) {
            w.write(BASLIK);
            w.newLine();
            satir(w, "SAYAC", String.valueOf(yonetici.getProjeNoSayac()));
            for (Proje p : yonetici.getProjeler()) {
                Grup g = p.getGrup();
                satir(w, "PROJE", String.valueOf(p.getProjeNo()), p.getProjeAdi(), p.getAciklama(),
                        g.getGrupAdi(), String.valueOf(g.getGorevNoSayac()), String.valueOf(g.getUyeNoSayac()));
                for (GrupUyesi u : g.getUyeler()) {
                    satir(w, "UYE", String.valueOf(u.getUyeNo()), u.getUyeAdi(), u.sorumluMu() ? "1" : "0");
                }
                for (Gorev gr : g.getGorevler()) {
                    satir(w, "GOREV", String.valueOf(gr.getGorevNo()), gr.getGorevAdi(), gr.getAciklama(),
                            gr.getTeslimTarihi().toString(), String.valueOf(gr.getOncelik().getDeger()),
                            gr.getGorevDurumu().name(), gr.getSorumluNo() == null ? "-" : gr.getSorumluNo().toString());
                }
            }
        }
        try {
            Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public ProjeYoneticisi yukle() throws IOException {
        ProjeYoneticisi yonetici = new ProjeYoneticisi();
        Proje aktif = null;
        List<Gorev> bekleyenGorevler = new ArrayList<>();
        int satirNo = 0;
        try (BufferedReader r = Files.newBufferedReader(dosya, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                satirNo++;
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] a = ayir(line);
                try {
                    switch (a[0]) {
                        case "SAYAC" -> yonetici.setProjeNoSayac(Integer.parseInt(a[1]));
                        case "PROJE" -> {
                            gorevleriEkle(aktif, bekleyenGorevler);
                            Grup g = new Grup(a[4]);
                            g.sayaclariAyarla(Integer.parseInt(a[5]), Integer.parseInt(a[6]));
                            aktif = new Proje(Integer.parseInt(a[1]), a[2], a[3], g);
                            yonetici.projeYukle(aktif);
                        }
                        case "UYE" -> {
                            gerekli(aktif);
                            int no = Integer.parseInt(a[1]);
                            aktif.getGrup().uyeYukle("1".equals(a[3]) ? new GrupSorumlusu(no, a[2]) : new GrupUyesi(no, a[2]));
                        }
                        case "GOREV" -> {
                            gerekli(aktif);
                            Integer sorumlu = "-".equals(a[7]) ? null : Integer.valueOf(a[7]);
                            bekleyenGorevler.add(new Gorev(Integer.parseInt(a[1]), a[2], a[3], LocalDate.parse(a[4]),
                                    Oncelik.degerden(Integer.parseInt(a[5])), GorevDurumu.valueOf(a[6]), sorumlu));
                        }
                        default -> throw new IllegalArgumentException("Bilinmeyen kayıt türü: " + a[0]);
                    }
                } catch (RuntimeException e) {
                    throw new IOException("Veri dosyası okunamadı (satır " + satirNo + "): " + e.getMessage(), e);
                }
            }
        }
        gorevleriEkle(aktif, bekleyenGorevler);
        return yonetici;
    }

    /** Üyeler yüklendikten sonra görevler eklenir; olmayan sorumlu numarası temizlenir. */
    private static void gorevleriEkle(Proje proje, List<Gorev> gorevler) {
        if (proje == null) return;
        for (Gorev g : gorevler) {
            if (g.getSorumluNo() != null && proje.getGrup().uyeAra(g.getSorumluNo()) == null) {
                g.setSorumluNo(null);
            }
            proje.getGrup().gorevYukle(g);
        }
        gorevler.clear();
    }

    private static void gerekli(Proje aktif) {
        if (aktif == null) throw new IllegalArgumentException("PROJE satırından önce kayıt bulundu");
    }

    private static void satir(BufferedWriter w, String... alanlar) throws IOException {
        for (int i = 0; i < alanlar.length; i++) {
            if (i > 0) w.write('\t');
            w.write(kacisla(alanlar[i]));
        }
        w.newLine();
    }

    static String kacisla(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\t' -> sb.append("\\t");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    static String[] ayir(String satir) {
        List<String> alanlar = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < satir.length(); i++) {
            char c = satir.charAt(i);
            if (c == '\t') {
                alanlar.add(sb.toString());
                sb.setLength(0);
            } else if (c == '\\' && i + 1 < satir.length()) {
                char n = satir.charAt(++i);
                sb.append(switch (n) {
                    case 't' -> '\t';
                    case 'n' -> '\n';
                    case 'r' -> '\r';
                    default -> n;
                });
            } else {
                sb.append(c);
            }
        }
        alanlar.add(sb.toString());
        return alanlar.toArray(new String[0]);
    }
}
