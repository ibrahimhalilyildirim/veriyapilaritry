package ogrencigorevtakip.ui;

import ogrencigorevtakip.persistence.VeriDeposu;
import ogrencigorevtakip.service.ProjeYoneticisi;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;

/**
 * JavaFX uygulamasının giriş noktası.
 * <p>
 * Veri dosyası varsayılan olarak {@code ~/.ogrenci-gorev-takip/veri.tsv} konumundadır;
 * {@code -Dgorevtakip.veri=/yol/dosya.tsv} ile değiştirilebilir. Dosya yoksa örnek bir proje oluşturulur.
 */
public class GorevTakipUygulamasi extends Application {

    @Override
    public void start(Stage sahne) {
        Locale.setDefault(Bicim.TR);
        String ozelYol = System.getProperty("gorevtakip.veri");
        VeriDeposu depo = ozelYol == null ? VeriDeposu.varsayilan() : new VeriDeposu(Path.of(ozelYol));

        ProjeYoneticisi yonetici;
        String acilisUyarisi = null;
        if (depo.dosyaVarMi()) {
            try {
                yonetici = depo.yukle();
            } catch (IOException e) {
                acilisUyarisi = e.getMessage() + "\n\nBozuk dosya yedeklendi, örnek veriyle başlanıyor.";
                yedekle(depo.getDosya());
                yonetici = ProjeYoneticisi.ornekVeriIle(LocalDate.now());
            }
        } else {
            yonetici = ProjeYoneticisi.ornekVeriIle(LocalDate.now());
        }
        try {
            depo.kaydet(yonetici);
        } catch (IOException e) {
            acilisUyarisi = "Veri dosyası yazılamıyor: " + e.getMessage();
        }

        AnaPencere ana = new AnaPencere(yonetici, depo, LocalDate::now);
        Scene sahneIcerigi = new Scene(ana.getKok(), 1280, 800);
        var css = getClass().getResource("/ogrencigorevtakip/ui/stil.css");
        if (css != null) sahneIcerigi.getStylesheets().add(css.toExternalForm());
        ana.kisayollariBagla(sahneIcerigi);

        Diyaloglar.setSahip(sahne);
        sahne.setTitle("Öğrenci Proje ve Görev Takip Sistemi");
        sahne.setMinWidth(1050);
        sahne.setMinHeight(640);
        sahne.setScene(sahneIcerigi);
        sahne.show();

        if (acilisUyarisi != null) {
            Alert a = new Alert(Alert.AlertType.WARNING, acilisUyarisi);
            a.initOwner(sahne);
            a.setHeaderText("Veri dosyası");
            a.showAndWait();
        }
    }

    private static void yedekle(Path dosya) {
        try {
            Files.copy(dosya, dosya.resolveSibling(dosya.getFileName() + ".bozuk-" + System.currentTimeMillis()),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // yedek alınamazsa da uygulama açılmaya devam eder
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
