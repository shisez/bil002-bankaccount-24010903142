package tr.edu.sakarya.bil002.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Eşzamanlılık testleri: aynı hesaba aynı anda gelen işlemlerde bakiye tutarlılığı (G-4, G-5, R-2.5, R-4.6).
 * JMeter yük testinin (performans/bankaccount-yuk-testi.jmx) servis katmanındaki karşılığıdır.
 */
@SpringBootTest
class EszamanlilikTest {

    private static final int ISLEM_SAYISI = 50;

    @Autowired
    private AccountService accountService;

    private int esZamanliCalistir(Runnable is) throws Exception {
        ExecutorService havuz = Executors.newFixedThreadPool(ISLEM_SAYISI);
        CountDownLatch baslat = new CountDownLatch(1);
        AtomicInteger basarili = new AtomicInteger();
        List<Future<?>> isler = new ArrayList<>();
        for (int i = 0; i < ISLEM_SAYISI; i++) {
            isler.add(havuz.submit(() -> {
                baslat.await();
                is.run();
                basarili.incrementAndGet();
                return null;
            }));
        }
        baslat.countDown();
        for (Future<?> f : isler) {
            try {
                f.get(30, TimeUnit.SECONDS);
            } catch (Exception e) {
                // Reddedilen işlem: başarılı sayılmaz.
            }
        }
        havuz.shutdown();
        return basarili.get();
    }

    @Tag("hata")
    @Test
    void esZamanliYatirma_bakiyeTutarliOlmali() throws Exception {
        // PERF-01 | R-2.5, G-4: 50 eşzamanlı 10 TL yatırma -> bakiye = 10 x başarılı işlem sayısı. Rapor: H-15
        Account h = accountService.createAccount("Eşzamanlı", "STANDARD", 0.0);
        int basarili = esZamanliCalistir(() -> accountService.deposit(h.getAccountNumber(), 10.0));
        double bakiye = accountService.getAccount(h.getAccountNumber()).getBalance();
        assertEquals(basarili * 10.0, bakiye, 0.001,
                "Kaybolan güncelleme: " + basarili + " başarılı yatırmaya rağmen bakiye " + bakiye);
    }

    @Tag("hata")
    @Test
    void esZamanliTransfer_toplamBakiyeKorunmali() throws Exception {
        // PERF-02 | G-5, R-4.6: A -> B 50 eşzamanlı 10 TL transfer -> A + B toplamı 2000 TL sabit kalmalı. Rapor: H-15
        Account a = accountService.createAccount("Eşzamanlı A", "STANDARD", 1000.0);
        Account b = accountService.createAccount("Eşzamanlı B", "STANDARD", 1000.0);
        int basarili = esZamanliCalistir(
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 10.0));
        double bakiyeA = accountService.getAccount(a.getAccountNumber()).getBalance();
        double bakiyeB = accountService.getAccount(b.getAccountNumber()).getBalance();
        assertEquals(2000.0, bakiyeA + bakiyeB, 0.001,
                "Para yaratıldı/kayboldu: A=" + bakiyeA + " B=" + bakiyeB + " başarılı=" + basarili);
        assertEquals(1000.0 - basarili * 10.0, bakiyeA, 0.001, "A bakiyesi başarılı transfer sayısıyla uyumsuz");
    }
}
