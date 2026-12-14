package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmıştır.
 * Her testin başındaki yorumda rapordaki Test ID'si ve ilgili gereksinim kodu yer alır.
 * Kasıtlı bir hatayı yakalayan testler @Tag("hata") ile işaretlidir (Rapor: H-xx).
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    @Autowired
    private AccountService accountService;

    // ----------------------------------------------------------------- yardımcılar

    private Account hesap(String tur, double bakiye) {
        return accountService.createAccount("Test Müşteri", tur, bakiye);
    }

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    private AccountStatus durum(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getStatus();
    }

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    void deposit_gecerliMiktar_basarili() {
        // EP-01 | R-2.5: geçerli tutar, ACTIVE hesap
        Account h = hesap("STANDARD", 100.0);
        accountService.deposit(h.getAccountNumber(), 50.0);
        assertEquals(150.0, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void deposit_sifirMiktar_reddedilmeli() {
        // EP-02 | R-2.2: amount <= 0 (0 dahil) reddedilir. Rapor: H-03
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), 0.0));
        assertEquals(100.0, bakiye(h), 0.001);
    }

    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        // EP-03 | R-2.2, G-4: negatif tutar reddedilir, bakiye değişmez
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), -50.0));
        assertEquals(100.0, bakiye(h), 0.001);
    }

    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        // EP-04 | R-2.3, G-4: FROZEN hesaba yatırma reddedilir
        Account h = hesap("STANDARD", 100.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(h.getAccountNumber(), 50.0));
        assertEquals(100.0, bakiye(h), 0.001);
        assertEquals(AccountStatus.FROZEN, durum(h));
    }

    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        // EP-05 | R-2.3: CLOSED hesaba yatırma reddedilir
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(h.getAccountNumber(), 50.0));
        assertEquals(0.0, bakiye(h), 0.001);
    }

    @Test
    void deposit_olmayanHesap_hesapBulunamadi() {
        // EP-06 | R-2.1: olmayan hesap -> "hesap bulunamadı"
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit("0000000000", 50.0));
    }

    @Test
    void createAccount_gecerliPremium_aktifVeBenzersizNumara() {
        // EP-07 | R-1.2, R-1.3, R-1.6, G / §2.1: 10 haneli, ilk hane 0 değil, ACTIVE, bakiye 0
        Account h = accountService.createAccount("Ayşe Yılmaz", "PREMIUM", null);
        assertTrue(h.getAccountNumber().matches("[1-9][0-9]{9}"), "Hesap no 10 haneli ve ilk hane 0 olmamalı");
        assertEquals(AccountStatus.ACTIVE, h.getStatus());
        assertEquals(0.0, h.getBalance(), 0.001);
        assertEquals("PREMIUM", h.getAccountType());
    }

    @Test
    void createAccount_gecersizHesapTuru_reddedilmeli() {
        // EP-08 | R-1.2: yalnızca "STANDARD" veya "PREMIUM" (büyük harf, birebir)
        for (String tur : new String[] {"GOLD", "standard", "Premium", "", null}) {
            assertThrows(IllegalArgumentException.class,
                    () -> accountService.createAccount("Ali", tur, 100.0), "Reddedilmeliydi: " + tur);
        }
    }

    @Test
    void createAccount_gecersizAd_reddedilmeli() {
        // EP-09 | R-1.1: null, boş veya yalnızca boşluk
        for (String ad : new String[] {null, "", "   "}) {
            assertThrows(IllegalArgumentException.class,
                    () -> accountService.createAccount(ad, "STANDARD", 100.0), "Reddedilmeliydi: '" + ad + "'");
        }
    }

    @Test
    void createAccount_baslangicBakiyesiNull_sifirKabulEdilir() {
        // EP-10 | R-1.3: initialBalance null ise bakiye 0.0
        Account h = accountService.createAccount("Ali", "STANDARD", null);
        assertEquals(0.0, h.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        // EP-11 | R-1.4: negatif initialBalance reddedilir. Rapor: H-01
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "STANDARD", -100.0));
    }

    @Test
    void createAccount_sifirBaslangicBakiyesi_kabulEdilir() {
        // EP-12 | R-1.4: 0 kabul edilir
        Account h = accountService.createAccount("Ali", "STANDARD", 0.0);
        assertEquals(0.0, h.getBalance(), 0.001);
    }

    @Test
    void createAccount_hesapAcilisiIslemKaydiOlusturmaz() {
        // EP-13 | R-1.7, §6: hesap açılışında işlem kaydı yok
        Account h = hesap("STANDARD", 500.0);
        assertTrue(accountService.getTransactionHistory(h.getAccountNumber()).isEmpty());
    }

    @Test
    void deposit_basariliIslem_depositSuccessKaydiOlusur() {
        // EP-14 | R-2.6, §6: DEPOSIT / SUCCESS / balanceAfter = yeni bakiye
        Account h = hesap("STANDARD", 100.0);
        accountService.deposit(h.getAccountNumber(), 50.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(h.getAccountNumber());
        assertEquals(1, gecmis.size());
        Transaction t = gecmis.get(0);
        assertEquals(TransactionType.DEPOSIT, t.getType());
        assertEquals(TransactionStatus.SUCCESS, t.getStatus());
        assertEquals(50.0, t.getAmount(), 0.001);
        assertEquals(150.0, t.getBalanceAfter(), 0.001);
    }

    @Tag("hata")
    @Test
    void deposit_reddedilenDeneme_failedKaydiOlusmali() {
        // EP-15 | R-2.7, §6: reddedilen yatırma için DEPOSIT / FAILED kaydı. Rapor: H-04
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), -5.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(h.getAccountNumber());
        assertEquals(1, gecmis.size(), "Reddedilen yatırma için FAILED kaydı bekleniyordu");
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(100.0, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    @Test
    void withdraw_gecerliMiktar_basarili() {
        // EP-16 | R-3.6: yeni bakiye = eski bakiye - amount
        Account h = hesap("STANDARD", 1000.0);
        accountService.withdraw(h.getAccountNumber(), 300.0);
        assertEquals(700.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_sifirVeNegatifMiktar_reddedilmeli() {
        // EP-17 | R-3.2: amount <= 0 reddedilir
        Account h = hesap("STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), 0.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), -10.0));
        assertEquals(1000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_olmayanHesap_hesapBulunamadi() {
        // EP-18 | R-3.1
        assertThrows(AccountNotFoundException.class, () -> accountService.withdraw("0000000000", 10.0));
    }

    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_reddedilmeli() {
        // EP-19 | R-3.3, §4.3: FROZEN hesaptan çekim reddedilir. Rapor: H-05
        Account h = hesap("STANDARD", 1000.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(h.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_kapaliHesap_reddedilmeli() {
        // EP-20 | R-3.3, §4.3: CLOSED hesaptan çekim reddedilir. Rapor: H-05
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        // Bakiye 0 olduğundan çekimin reddedilme nedeni hesap durumu olmalı (409), bakiye değil.
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(h.getAccountNumber(), 100.0));
    }

    @Tag("hata")
    @Test
    void withdraw_reddedilenDeneme_failedKaydiOlusmali() {
        // EP-21 | R-3.8, §6: reddedilen çekim için WITHDRAWAL / FAILED kaydı. Rapor: H-04
        Account h = hesap("STANDARD", 100.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(h.getAccountNumber(), 100.01));
        List<Transaction> gecmis = accountService.getTransactionHistory(h.getAccountNumber());
        assertEquals(1, gecmis.size(), "Reddedilen çekim için FAILED kaydı bekleniyordu");
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(100.0, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Tag("hata")
    @Test
    void deposit_sifirTL_sinirDegeri() {
        // BVA-01 | R-2.2: sınır 0 -> reddedilmeli (0 dahil). Rapor: H-03
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), 0.0),
                "0 TL yatırma reddedilmeliydi");
    }

    @Test
    void deposit_birKurus_minimumGecerli() {
        // BVA-02 | G-1, R-2.2: 0,01 en küçük geçerli tutar
        Account h = hesap("STANDARD", 100.0);
        accountService.deposit(h.getAccountNumber(), 0.01);
        assertEquals(100.01, bakiye(h), 0.001);
    }

    @Test
    void deposit_standartMaksimum_10000TL() {
        // BVA-03 | §3: STANDARD tek seferlik üst sınır 10.000,00 kapsayıcı
        Account h = hesap("STANDARD", 0.0);
        accountService.deposit(h.getAccountNumber(), 10000.0);
        assertEquals(10000.0, bakiye(h), 0.001);
    }

    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        // BVA-04 | R-2.4: 10.001 reddedilir (422)
        Account h = hesap("STANDARD", 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(h.getAccountNumber(), 10001.0));
        assertEquals(0.0, bakiye(h), 0.001);
    }

    @Test
    void deposit_standartMaksimumunBirKurusUstu_10000_01TL() {
        // BVA-05 | §3: 10.000,01 reddedilir
        Account h = hesap("STANDARD", 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(h.getAccountNumber(), 10000.01));
    }

    @Test
    void deposit_premiumLimitleri_50000SinirDegerleri() {
        // BVA-06 | §3: PREMIUM 50.000,00 kabul; 50.000,01 reddedilir; 10.000,01 kabul (STANDARD limiti uygulanmaz)
        Account h = hesap("PREMIUM", 0.0);
        accountService.deposit(h.getAccountNumber(), 10000.01);
        assertEquals(10000.01, bakiye(h), 0.001);
        Account h2 = hesap("PREMIUM", 0.0);
        accountService.deposit(h2.getAccountNumber(), 50000.0);
        assertEquals(50000.0, bakiye(h2), 0.001);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(h2.getAccountNumber(), 50000.01));
        assertEquals(50000.0, bakiye(h2), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        // BVA-07 | R-3.4: bakiyenin tamamı çekilebilir (çekim sonrası bakiye 0). Rapor: H-06
        Account h = hesap("STANDARD", 1000.0);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 1000.0));
        assertEquals(0.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // BVA-08 | R-3.4, G-4: bakiye + 0,01 reddedilir (422), bakiye değişmez
        Account h = hesap("STANDARD", 1000.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(h.getAccountNumber(), 1000.01));
        assertEquals(1000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_bakiyeninBirKurusAltinda_basarili() {
        // BVA-09 | R-3.4: bakiye - 0,01 geçerli; geriye 0,01 kalır
        Account h = hesap("STANDARD", 1000.0);
        accountService.withdraw(h.getAccountNumber(), 999.99);
        assertEquals(0.01, bakiye(h), 0.001);
    }

    @Test
    void withdraw_birKurus_minimumGecerli() {
        // BVA-10 | G-1, R-3.2
        Account h = hesap("STANDARD", 10.0);
        accountService.withdraw(h.getAccountNumber(), 0.01);
        assertEquals(9.99, bakiye(h), 0.001);
    }

    @Test
    void withdraw_standartGunlukLimit_5000TL_gecerli() {
        // BVA-11 | §3: STANDARD günlük limit 5.000,00 kapsayıcı
        Account h = hesap("STANDARD", 20000.0);
        accountService.withdraw(h.getAccountNumber(), 5000.0);
        assertEquals(15000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_standartGunlukLimit_5000_01TL_reddedilmeli() {
        // BVA-12 | R-3.5: 5.000,01 reddedilir (422)
        Account h = hesap("STANDARD", 20000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 5000.01));
        assertEquals(20000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_standartGunlukToplamLimiti_asilincaReddedilmeli() {
        // BVA-13 | §3: 2.500 + 2.500 geçerli; sonraki 0,01 toplamı 5.000'i aşar -> reddedilir
        Account h = hesap("STANDARD", 20000.0);
        accountService.withdraw(h.getAccountNumber(), 2500.0);
        accountService.withdraw(h.getAccountNumber(), 2500.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 0.01));
        assertEquals(15000.0, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_premiumGunlukLimit_20000TL_tekSeferde_gecerli() {
        // BVA-14 | §3: PREMIUM günlük limit 20.000,00 kapsayıcı. Rapor: H-07
        Account h = hesap("PREMIUM", 50000.0);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 20000.0));
        assertEquals(30000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_premiumGunlukLimit_20000_01TL_reddedilmeli() {
        // BVA-15 | R-3.5: 20.000,01 reddedilir
        Account h = hesap("PREMIUM", 50000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 20000.01));
        assertEquals(50000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_premium_5000_01TL_gecerli() {
        // BVA-16 | §3: STANDARD limitini aşan tutar PREMIUM'da geçerli
        Account h = hesap("PREMIUM", 50000.0);
        accountService.withdraw(h.getAccountNumber(), 5000.01);
        assertEquals(44999.99, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_premiumGunlukToplam_20000TL_gecerli() {
        // BVA-17 | §3: 10.000 + 10.000 = tam 20.000 geçerli. Rapor: H-07
        Account h = hesap("PREMIUM", 50000.0);
        accountService.withdraw(h.getAccountNumber(), 10000.0);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 10000.0));
        assertEquals(30000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_basarisizDeneme_gunlukLimiteSayilmaz() {
        // BVA-18 | §3: başarısız deneme limite dahil edilmez (5.000,01 reddedildi, sonra 5.000 geçerli)
        Account h = hesap("STANDARD", 20000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 5000.01));
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 5000.0));
        assertEquals(15000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_transferGunlukLimiteSayilmaz() {
        // BVA-19 | R-4.8, §3: transfer günlük çekim limitine dahil değildir
        Account kaynak = hesap("STANDARD", 20000.0);
        Account hedef = hesap("STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 6000.0);
        assertDoesNotThrow(() -> accountService.withdraw(kaynak.getAccountNumber(), 5000.0));
        assertEquals(9000.0, bakiye(kaynak), 0.001);
    }

    // ===================== KARAR TABLOSU — Limit kuralları (hesap türü x tutar) =====================

    @ParameterizedTest
    @CsvSource({
        "STANDARD, 10000.0, true",
        "STANDARD, 10000.01, false",
        "PREMIUM, 10000.01, true",
        "PREMIUM, 50000.0, true",
        "PREMIUM, 50000.01, false"
    })
    void karar_yatirmaLimiti_turVeTutar(String tur, double tutar, boolean kabulBeklenir) {
        // KT-L1..KT-L5 | §3, R-2.4
        Account h = hesap(tur, 0.0);
        if (kabulBeklenir) {
            accountService.deposit(h.getAccountNumber(), tutar);
            assertEquals(tutar, bakiye(h), 0.001);
        } else {
            assertThrows(LimitExceededException.class, () -> accountService.deposit(h.getAccountNumber(), tutar));
            assertEquals(0.0, bakiye(h), 0.001);
        }
    }

    @ParameterizedTest
    @CsvSource({
        "STANDARD, 5000.0, true",
        "STANDARD, 5000.01, false",
        "PREMIUM, 5000.01, true",
        "PREMIUM, 19999.99, true",
        "PREMIUM, 20000.01, false"
    })
    void karar_cekimLimiti_turVeTutar(String tur, double tutar, boolean kabulBeklenir) {
        // KT-L6..KT-L10 | §3, R-3.5 (PREMIUM tam 20.000 satırı ayrı: BVA-14, Rapor H-07)
        Account h = hesap(tur, 50000.0);
        if (kabulBeklenir) {
            accountService.withdraw(h.getAccountNumber(), tutar);
            assertEquals(50000.0 - tutar, bakiye(h), 0.001);
        } else {
            assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), tutar));
            assertEquals(50000.0, bakiye(h), 0.001);
        }
    }

    // ===================== DURUM GEÇİŞ TESTLERİ — GEREKSINIMLER §4.2 (11 satır) =====================

    @Test
    void hesap_aktiftenDonduruldu() {
        // ST-01 | R-5.2: ACTIVE --freeze--> FROZEN, bakiye değişmez
        Account h = hesap("STANDARD", 250.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, durum(h));
        assertEquals(250.0, bakiye(h), 0.001);
    }

    @Test
    void hesap_aktifHesapUnfreeze_reddedilmeli() {
        // ST-02 | R-6.1: ACTIVE --unfreeze--> reddedilir
        Account h = hesap("STANDARD", 250.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, durum(h));
    }

    @Test
    void hesap_aktiftenKapali() {
        // ST-03 | R-7.3: ACTIVE (bakiye 0) --close--> CLOSED
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, durum(h));
    }

    @Tag("hata")
    @Test
    void hesap_aktifBakiyeliHesapKapatma_reddedilmeli() {
        // ST-04 | R-7.2: ACTIVE, bakiye != 0 --close--> reddedilir, ACTIVE kalır. Rapor: H-12
        Account h = hesap("STANDARD", 500.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, durum(h));
        assertEquals(500.0, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void hesap_dondurulmusHesapTekrarDondurma_reddedilmeli() {
        // ST-05 | R-5.1: FROZEN --freeze--> reddedilir. Rapor: H-11
        Account h = hesap("STANDARD", 250.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, durum(h));
    }

    @Test
    void hesap_donduruldutanAktife() {
        // ST-06 | R-6.2: FROZEN --unfreeze--> ACTIVE, bakiye değişmez
        Account h = hesap("STANDARD", 250.0);
        accountService.freezeAccount(h.getAccountNumber());
        accountService.unfreezeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, durum(h));
        assertEquals(250.0, bakiye(h), 0.001);
    }

    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // ST-07 | R-7.3: FROZEN (bakiye 0) --close--> CLOSED
        Account h = hesap("STANDARD", 0.0);
        accountService.freezeAccount(h.getAccountNumber());
        accountService.closeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, durum(h));
    }

    @Tag("hata")
    @Test
    void hesap_dondurulmusBakiyeliHesapKapatma_reddedilmeli() {
        // ST-08 | R-7.2: FROZEN, bakiye != 0 --close--> reddedilir, FROZEN kalır. Rapor: H-12
        Account h = hesap("STANDARD", 500.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, durum(h));
    }

    @Test
    void hesap_kapaliHesapDondurma_reddedilmeli() {
        // ST-09 | R-5.1: CLOSED --freeze--> reddedilir
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(h));
    }

    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        // ST-10 | R-7.4, R-6.1: CLOSED --unfreeze--> reddedilir; kapalı hesap tekrar açılamaz
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(h));
    }

    @Test
    void hesap_kapaliHesapTekrarKapatma_reddedilmeli() {
        // ST-11 | R-7.1: CLOSED --close--> reddedilir
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
    }

    @Test
    void hesap_durumDegisiklikleri_islemKaydiOlusturmaz() {
        // ST-12 | §6: dondurma / çözme / kapatma için işlem kaydı oluşmaz
        Account h = hesap("STANDARD", 0.0);
        accountService.freezeAccount(h.getAccountNumber());
        accountService.unfreezeAccount(h.getAccountNumber());
        accountService.closeAccount(h.getAccountNumber());
        assertTrue(accountService.getTransactionHistory(h.getAccountNumber()).isEmpty());
    }

    @Test
    void hesap_durumGecisleri_olmayanHesapta_hesapBulunamadi() {
        // ST-13 | §7: olmayan hesapta freeze / unfreeze / close -> 404
        assertThrows(AccountNotFoundException.class, () -> accountService.freezeAccount("0000000000"));
        assertThrows(AccountNotFoundException.class, () -> accountService.unfreezeAccount("0000000000"));
        assertThrows(AccountNotFoundException.class, () -> accountService.closeAccount("0000000000"));
    }

    @Test
    void hesap_donduruldugundaVeKapandigindaSorgulamaCalisir() {
        // ST-14 | §4.3: sorgulama ve işlem geçmişi her durumda çalışır
        Account frozen = hesap("STANDARD", 10.0);
        accountService.freezeAccount(frozen.getAccountNumber());
        assertEquals(10.0, bakiye(frozen), 0.001);
        assertTrue(accountService.getTransactionHistory(frozen.getAccountNumber()).isEmpty());
        Account closed = hesap("STANDARD", 0.0);
        accountService.closeAccount(closed.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, durum(closed));
        assertTrue(accountService.getTransactionHistory(closed.getAccountNumber()).isEmpty());
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================
    // Koşullar: kaynak ACTIVE? | hedef ACTIVE? | aynı hesap? | bakiye yeterli?   (KT-T1 ... KT-T10)

    @Test
    void transfer_ikisiDeAktif_basarili() {
        // KT-T1 | R-4.6, R-4.7: ikisi ACTIVE, farklı hesap, bakiye yeterli -> başarılı, 2 TRANSFER/SUCCESS kaydı
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 100.0);
        accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 250.0);
        assertEquals(250.0, bakiye(a), 0.001);
        assertEquals(350.0, bakiye(b), 0.001);
        Transaction ta = accountService.getTransactionHistory(a.getAccountNumber()).get(0);
        Transaction tb = accountService.getTransactionHistory(b.getAccountNumber()).get(0);
        assertEquals(TransactionType.TRANSFER, ta.getType());
        assertEquals(TransactionStatus.SUCCESS, ta.getStatus());
        assertEquals(250.0, ta.getBalanceAfter(), 0.001);
        assertEquals(TransactionType.TRANSFER, tb.getType());
        assertEquals(TransactionStatus.SUCCESS, tb.getStatus());
        assertEquals(350.0, tb.getBalanceAfter(), 0.001);
    }

    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // KT-T2 | R-4.3: kaynak FROZEN -> reddedilir, iki bakiye değişmez (G-4, G-5)
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 100.0);
        accountService.freezeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 50.0));
        assertEquals(500.0, bakiye(a), 0.001);
        assertEquals(100.0, bakiye(b), 0.001);
    }

    @Test
    void transfer_kaynakKapali_reddedilmeli() {
        // KT-T3 | R-4.3: kaynak CLOSED -> reddedilir
        Account a = hesap("STANDARD", 0.0);
        Account b = hesap("STANDARD", 100.0);
        accountService.closeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 50.0));
        assertEquals(100.0, bakiye(b), 0.001);
    }

    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        // KT-T4 | R-4.3: hedef FROZEN -> reddedilir, iki bakiye değişmez. Rapor: H-09
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 100.0);
        accountService.freezeAccount(b.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 50.0));
        assertEquals(500.0, bakiye(a), 0.001);
        assertEquals(100.0, bakiye(b), 0.001);
    }

    @Tag("hata")
    @Test
    void transfer_hedefKapali_reddedilmeli() {
        // KT-T5 | R-4.3: hedef CLOSED -> reddedilir. Rapor: H-09
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 0.0);
        accountService.closeAccount(b.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 50.0));
        assertEquals(500.0, bakiye(a), 0.001);
        assertEquals(0.0, bakiye(b), 0.001);
    }

    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // KT-T6 | R-4.4: fromAccount == toAccount reddedilir (400). Rapor: H-10
        Account a = hesap("STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), a.getAccountNumber(), 50.0));
        assertEquals(500.0, bakiye(a), 0.001);
        assertTrue(accountService.getTransactionHistory(a.getAccountNumber()).isEmpty(),
                "Reddedilen aynı-hesap transferi için başarılı TRANSFER kaydı oluşmamalı");
    }

    @Test
    void transfer_bakiyeYetersiz_reddedilmeli() {
        // KT-T7 | R-4.5: bakiyeden fazla -> 422, iki bakiye değişmez
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 100.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 500.01));
        assertEquals(500.0, bakiye(a), 0.001);
        assertEquals(100.0, bakiye(b), 0.001);
    }

    @Test
    void transfer_tamBakiye_gonderilebilir() {
        // KT-T8 / BVA | R-4.5: bakiyenin tamamı transfer edilebilir
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 0.0);
        accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 500.0);
        assertEquals(0.0, bakiye(a), 0.001);
        assertEquals(500.0, bakiye(b), 0.001);
    }

    @Test
    void transfer_hedefHesapYok_kaynakBakiyesiDegismez() {
        // KT-T9 | R-4.2, G-4, G-5: hedef yoksa 404 ve kaynak bakiyesi aynı kalır
        Account a = hesap("STANDARD", 500.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(a.getAccountNumber(), "0000000000", 50.0));
        assertEquals(500.0, bakiye(a), 0.001);
    }

    @Test
    void transfer_kaynakHesapYok_hesapBulunamadi() {
        // KT-T10 | R-4.2
        Account b = hesap("STANDARD", 100.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer("0000000000", b.getAccountNumber(), 50.0));
        assertEquals(100.0, bakiye(b), 0.001);
    }

    @Test
    void transfer_gecersizTutar_reddedilmeli() {
        // BVA | R-4.1: 0 ve negatif tutar reddedilir; 0,01 geçerli
        Account a = hesap("STANDARD", 500.0);
        Account b = hesap("STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), -10.0));
        accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 0.01);
        assertEquals(0.01, bakiye(b), 0.001);
    }

    @Test
    void transfer_premiumdenStandarda_yatirmaLimitiUygulanmaz() {
        // KT-T11 | R-4.8: transfer için ayrı bir limit yoktur (yatırma limiti transferde uygulanmaz)
        Account a = hesap("PREMIUM", 50000.0);
        Account b = hesap("STANDARD", 0.0);
        accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 20000.0);
        assertEquals(20000.0, bakiye(b), 0.001);
    }

    // ===================== İZİN MATRİSİ (§4.3) — faiz, geçmiş =====================

    @Test
    void faiz_dondurulmusVeKapaliHesap_reddedilmeli() {
        // IZ-01 | R-8.1: FROZEN ve CLOSED hesaba faiz uygulanmaz
        Account frozen = hesap("STANDARD", 1000.0);
        accountService.freezeAccount(frozen.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(frozen.getAccountNumber()));
        Account closed = hesap("STANDARD", 0.0);
        accountService.closeAccount(closed.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(closed.getAccountNumber()));
        assertEquals(1000.0, bakiye(frozen), 0.001);
    }

    @Test
    void gecmis_olmayanHesap_hesapBulunamadi() {
        // IZ-02 | R-9.1
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory("0000000000"));
    }

    @Test
    void gecmis_enYeniIslemIlkSirada() {
        // IZ-03 | R-9.3: tarihe göre azalan sıralama
        Account h = hesap("STANDARD", 0.0);
        accountService.deposit(h.getAccountNumber(), 100.0);
        accountService.deposit(h.getAccountNumber(), 200.0);
        accountService.withdraw(h.getAccountNumber(), 50.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(h.getAccountNumber());
        assertEquals(3, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(200.0, gecmis.get(1).getAmount(), 0.001);
        assertEquals(100.0, gecmis.get(2).getAmount(), 0.001);
    }

    @Test
    void gecmis_digerHesabinIslemleriKarismaz() {
        // IZ-04 | R-9.2: yalnızca ilgili hesabın işlemleri döner
        Account a = hesap("STANDARD", 0.0);
        Account b = hesap("STANDARD", 0.0);
        accountService.deposit(a.getAccountNumber(), 100.0);
        accountService.deposit(b.getAccountNumber(), 100.0);
        accountService.deposit(b.getAccountNumber(), 100.0);
        assertEquals(1, accountService.getTransactionHistory(a.getAccountNumber()).size());
        assertEquals(2, accountService.getTransactionHistory(b.getAccountNumber()).size());
    }
}
