package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * Beyaz kutu testleri: AccountService ve TransactionService'in kaynak kodu incelenerek her if/else dalı
 * ve koşul için en az bir test yazılmıştır (dal kapsama hedefi >= %80).
 * Her testin yorumunda hedeflenen metot ve dal belirtilmiştir (WB-xx). Rapor: H-xx = bulunan hata.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private TransactionRepository transactionRepository;

    private Account hesap(String tur, double bakiye) {
        return accountService.createAccount("Test Müşteri", tur, bakiye);
    }

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    // ===================== calculateInterest (satır 165-178) =====================

    @Tag("hata")
    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        // WB-01 | calculateInterest, annualRate=3 dalı | R-8.2, R-8.3: 1000 x %3 / 12 = 2,50 -> 1002,50. Rapor: H-13
        Account h = hesap("STANDARD", 1000.0);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(1002.50, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        // WB-02 | calculateInterest, annualRate=5 dalı | R-8.2: 1000 x %5 / 12 = 4,17 -> 1004,17. Rapor: H-13
        Account h = hesap("PREMIUM", 1000.0);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(1004.17, bakiye(h), 0.001);
    }

    @Test
    void calculateInterest_standart12000_tamBolunenFaiz() {
        // WB-03 | 12000 x 0,03 / 12 = 30,00: tam bölünen değerde kesme hatası görünmez
        Account h = hesap("STANDARD", 12000.0);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(12030.0, bakiye(h), 0.001);
        List<Transaction> gecmis = accountService.getTransactionHistory(h.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.INTEREST, gecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
        assertEquals(30.0, gecmis.get(0).getAmount(), 0.001);
    }

    @Test
    void calculateInterest_sifirBakiye_sifirFaiz() {
        // WB-04 | 0 x 0,03 / 12 = 0,00; INTEREST kaydı yine oluşur (R-8.5)
        Account h = hesap("STANDARD", 0.0);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(0.0, bakiye(h), 0.001);
        assertEquals(1, accountService.getTransactionHistory(h.getAccountNumber()).size());
    }

    @Tag("hata")
    @Test
    void calculateInterest_premiumOndalikBakiye_dogruFaiz() {
        // WB-05 | R-8.3 belge örneği: PREMIUM 2.500,50 -> faiz 10,42 -> 2.510,92. Rapor: H-13
        Account h = hesap("PREMIUM", 2500.50);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(2510.92, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void calculateInterest_yarimYukariYuvarlama() {
        // WB-06 | R-8.3: kuruşa yuvarla (yarım yukarı): 10 x 0,03 / 12 = 0,025 -> 0,03. Rapor: H-13
        Account h = hesap("STANDARD", 10.0);
        accountService.calculateInterest(h.getAccountNumber());
        assertEquals(10.03, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void calculateInterest_faizIslemKaydiTutariFaizTutariOlmali() {
        // WB-07 | R-8.5: INTEREST kaydında amount = faiz tutarı (2,50). Rapor: H-13
        Account h = hesap("STANDARD", 1000.0);
        accountService.calculateInterest(h.getAccountNumber());
        Transaction t = accountService.getTransactionHistory(h.getAccountNumber()).get(0);
        assertEquals(2.50, t.getAmount(), 0.001);
        assertEquals(1002.50, t.getBalanceAfter(), 0.001);
    }

    @Test
    void calculateInterest_aktifOlmayanHesap_reddedilir() {
        // WB-08 | requireActive dalı (status != ACTIVE)
        Account h = hesap("STANDARD", 1000.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(h.getAccountNumber()));
    }

    // ===================== withdraw / checkDailyWithdrawalLimit =====================

    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        // WB-09 | checkDailyWithdrawalLimit, STANDARD dalı (total > 5000)
        Account h = hesap("STANDARD", 20000.0);
        accountService.withdraw(h.getAccountNumber(), 5000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 1.0));
        assertEquals(15000.0, bakiye(h), 0.001);
    }

    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        // WB-10 | checkDailyWithdrawalLimit, PREMIUM dalı (limit aşımı)
        Account h = hesap("PREMIUM", 50000.0);
        accountService.withdraw(h.getAccountNumber(), 19000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 2000.0));
        assertEquals(31000.0, bakiye(h), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_dunkuCekimler_bugunkuLimiteSayilmamali() {
        // WB-11 | TransactionService.getDailyWithdrawalTotal: tarih filtresi yok | G-6, §3: yalnızca BUGÜNÜN çekimleri
        // toplanır. Test verisi: 2 gün önce yapılmış 5.000 TL'lik başarılı çekim doğrudan depoya yazılır. Rapor: H-08
        Account h = hesap("STANDARD", 20000.0);
        Transaction eski = new Transaction(h.getAccountNumber(), TransactionType.WITHDRAWAL, 5000.0, 15000.0,
                "Eski çekim (test verisi)", TransactionStatus.SUCCESS);
        eski.setTimestamp(LocalDateTime.now().minusDays(2));
        transactionRepository.save(eski);

        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 1000.0),
                "Önceki günün çekimi bugünkü günlük limite dahil edilmemeli");
        assertEquals(19000.0, bakiye(h), 0.001);
    }

    @Test
    void getDailyWithdrawalTotal_yalnizcaBasariliCekimleriToplar() {
        // WB-12 | TransactionService.getDailyWithdrawalTotal: tip ve durum filtresi
        Account h = hesap("STANDARD", 20000.0);
        accountService.withdraw(h.getAccountNumber(), 100.0);
        accountService.deposit(h.getAccountNumber(), 500.0);
        assertEquals(100.0, transactionService.getDailyWithdrawalTotal(h.getAccountNumber()), 0.001);
        assertEquals(0.0, transactionService.getDailyWithdrawalTotal("0000000000"), 0.001);
    }

    @Test
    void withdraw_tutarNullVeSifirVeNegatif_reddedilir() {
        // WB-13 | withdraw: amount == null, amount <= 0 dalları
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), 0.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), -1.0));
    }

    @Test
    void withdraw_yetersizBakiye_reddedilir() {
        // WB-14 | ensureSufficientBalance (amount > bakiye)
        Account h = hesap("STANDARD", 100.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(h.getAccountNumber(), 200.0));
    }

    @Test
    void withdraw_olmayanHesap_hesapBulunamadi() {
        // WB-15 | getAccount -> orElseThrow dalı
        assertThrows(AccountNotFoundException.class, () -> accountService.withdraw("0000000000", 10.0));
    }

    // ===================== deposit =====================

    @Test
    void deposit_tutarNullVeNegatif_reddedilir() {
        // WB-16 | deposit: amount == null ve amount < 0 dalları
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), -1.0));
    }

    @Test
    void deposit_standartVePremiumLimitDallari() {
        // WB-17 | checkDepositLimit: PREMIUM dalı (50.000) ve STANDARD dalı (10.000), limit aşımı ve kabul
        Account s = hesap("STANDARD", 0.0);
        Account p = hesap("PREMIUM", 0.0);
        accountService.deposit(s.getAccountNumber(), 10000.0);
        accountService.deposit(p.getAccountNumber(), 50000.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(s.getAccountNumber(), 10000.01));
        assertThrows(LimitExceededException.class, () -> accountService.deposit(p.getAccountNumber(), 50000.01));
    }

    @Test
    void deposit_aktifOlmayanHesap_reddedilir() {
        // WB-18 | requireActive dalı (deposit)
        Account h = hesap("STANDARD", 0.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(h.getAccountNumber(), 10.0));
    }

    @Tag("hata")
    @Test
    void deposit_sifirTutar_reddedilmeli() {
        // WB-19 | deposit: koşul "amount < 0" (kod) / "amount <= 0" (gereksinim R-2.2). Rapor: H-03
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), 0.0));
    }

    // ===================== createAccount =====================

    @Test
    void createAccount_tumDogrulamaDallari() {
        // WB-20 | createAccount: ownerName null / blank; accountType STANDARD / PREMIUM / geçersiz; initialBalance
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, "STANDARD", 1.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("  ", "STANDARD", 1.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", null, 1.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "GOLD", 1.0));
        assertEquals("STANDARD", accountService.createAccount("Ali", "STANDARD", 1.0).getAccountType());
        assertEquals("PREMIUM", accountService.createAccount("Ali", "PREMIUM", null).getAccountType());
    }

    @Test
    void createAccount_adBastanVeSondanBosluklarKirpilir() {
        // WB-21 | createAccount: ownerName.trim()
        Account h = accountService.createAccount("  Ali Veli  ", "STANDARD", 0.0);
        assertEquals("Ali Veli", h.getOwnerName());
    }

    @Tag("hata")
    @Test
    void createAccount_negatifBakiye_reddedilmeli() {
        // WB-22 | createAccount: initialBalance için hiçbir koşul yok (R-1.4). Rapor: H-01
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "STANDARD", -0.01));
    }

    @Tag("hata")
    @Test
    void createAccount_ayniNumaraUretilirse_benzersizlikKorunmali() {
        // WB-23 | generateAccountNumber: benzersizlik kontrolü yok (R-1.5). Rastgele sayı üreteci sabit bir değer
        // üretecek şekilde değiştirilir (çakışma durumu simüle edilir). Rapor: H-02
        Object hedef = AopTestUtils.getUltimateTargetObject(accountService);
        Object orijinal = ReflectionTestUtils.getField(hedef, "random");
        Random sabit = new Random() {
            @Override
            public long nextLong(long bound) {
                return 5L;
            }
        };
        ReflectionTestUtils.setField(hedef, "random", sabit);
        try {
            Account ilk = accountService.createAccount("Ali", "STANDARD", 0.0);
            Account ikinci = accountService.createAccount("Veli", "STANDARD", 0.0);
            assertNotEquals(ilk.getAccountNumber(), ikinci.getAccountNumber(),
                    "İki hesap aynı numarayı almamalı (R-1.5)");
        } finally {
            ReflectionTestUtils.setField(hedef, "random", orijinal);
        }
    }

    // ===================== transfer / validateTransferParties =====================

    @Test
    void transfer_tutarNullVeGecersiz_reddedilir() {
        // WB-24 | transfer: amount == null, amount <= 0 dalları
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 0.0));
    }

    @Test
    void transfer_kaynakAktifDegil_reddedilir() {
        // WB-25 | validateTransferParties: source.getStatus() != ACTIVE dalı
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("STANDARD", 0.0);
        accountService.freezeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 10.0));
    }

    @Tag("hata")
    @Test
    void transfer_hedefAktifDegil_reddedilmeli() {
        // WB-26 | validateTransferParties: 'target' parametresi hiç kontrol edilmiyor (R-4.3). Rapor: H-09
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("STANDARD", 0.0);
        accountService.freezeAccount(b.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 10.0));
    }

    @Test
    void transfer_yetersizBakiye_veTamBakiye() {
        // WB-27 | transfer: source.getBalance() < amount dalı (reddet) ve eşitlik (kabul)
        Account a = hesap("STANDARD", 100.0);
        Account b = hesap("STANDARD", 0.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 100.01));
        accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 100.0);
        assertEquals(0.0, bakiye(a), 0.001);
        assertEquals(100.0, bakiye(b), 0.001);
    }

    @Test
    void transfer_hedefYok_hesapBulunamadi() {
        // WB-28 | transfer: ikinci getAccount çağrısı (hedef) orElseThrow dalı
        Account a = hesap("STANDARD", 100.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(a.getAccountNumber(), "0000000000", 10.0));
    }

    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // WB-29 | transfer: fromAccount.equals(toAccount) kontrolü yok (R-4.4). Rapor: H-10
        Account a = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), a.getAccountNumber(), 10.0));
    }

    // ===================== freeze / unfreeze / close =====================

    @Test
    void freezeAccount_kapaliHesap_reddedilir() {
        // WB-30 | freezeAccount: status == CLOSED dalı
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(h.getAccountNumber()));
    }

    @Test
    void freezeAccount_aktifHesap_dondurulur() {
        // WB-31 | freezeAccount: normal akış
        Account h = hesap("STANDARD", 0.0);
        Account sonuc = accountService.freezeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, sonuc.getStatus());
    }

    @Tag("hata")
    @Test
    void freezeAccount_zatenDonduruldu_reddedilmeli() {
        // WB-32 | freezeAccount: yalnızca CLOSED kontrol ediliyor, FROZEN değil (R-5.1). Rapor: H-11
        Account h = hesap("STANDARD", 0.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(h.getAccountNumber()));
    }

    @Test
    void unfreezeAccount_dallari() {
        // WB-33 | unfreezeAccount: status != FROZEN (ACTIVE ve CLOSED) ve normal akış
        Account h = hesap("STANDARD", 0.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(h.getAccountNumber()));
        accountService.freezeAccount(h.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, accountService.unfreezeAccount(h.getAccountNumber()).getStatus());
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(h.getAccountNumber()));
    }

    @Test
    void closeAccount_zatenKapali_reddedilir() {
        // WB-34 | closeAccount: status == CLOSED dalı ve normal akış
        Account h = hesap("STANDARD", 0.0);
        assertEquals(AccountStatus.CLOSED, accountService.closeAccount(h.getAccountNumber()).getStatus());
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
    }

    @Tag("hata")
    @Test
    void closeAccount_bakiyeVarken_reddedilmeli() {
        // WB-35 | closeAccount: bakiye kontrolü hiç yok (R-7.2) -> para kaybı. Rapor: H-12
        Account h = hesap("STANDARD", 750.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
    }

    @Tag("hata")
    @Test
    void withdraw_aktifOlmayanHesap_reddedilmeli() {
        // WB-36 | withdraw: requireActive çağrısı yok (R-3.3). Rapor: H-05
        Account h = hesap("STANDARD", 1000.0);
        accountService.freezeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(h.getAccountNumber(), 10.0));
    }

    @Tag("hata")
    @Test
    void withdraw_tamBakiye_basarili() {
        // WB-37 | ensureSufficientBalance: koşul "amount >= balance" (kod) / "amount > balance" (R-3.4). Rapor: H-06
        Account h = hesap("STANDARD", 100.0);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 100.0));
    }

    // ===================== sorgu metotları =====================

    @Test
    void findAccount_varOlanVeOlmayan() {
        // WB-38 | findAccount: Optional dolu / boş
        Account h = hesap("STANDARD", 0.0);
        Optional<Account> bulunan = accountService.findAccount(h.getAccountNumber());
        assertTrue(bulunan.isPresent());
        assertFalse(accountService.findAccount("0000000000").isPresent());
    }

    @Test
    void getAllAccounts_olusturulanHesapListedeBulunur() {
        // WB-39 | getAllAccounts
        Account h = hesap("STANDARD", 0.0);
        boolean bulundu = accountService.getAllAccounts().stream()
                .anyMatch(a -> a.getAccountNumber().equals(h.getAccountNumber()));
        assertTrue(bulundu);
    }

    @Test
    void getTransactionHistory_hesapYok_hesapBulunamadi() {
        // WB-40 | getTransactionHistory: getAccount çağrısı (olmayan hesap)
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory("0000000000"));
    }

    @Test
    void transactionService_record_veGetHistory() {
        // WB-41 | TransactionService.record ve getHistory: kayıt oluşur, sıralı döner
        Account h = hesap("STANDARD", 500.0);
        transactionService.record(h, TransactionType.DEPOSIT, 10.0, "Birinci");
        transactionService.record(h, TransactionType.DEPOSIT, 20.0, "İkinci");
        List<Transaction> gecmis = transactionService.getHistory(h.getAccountNumber());
        assertEquals(2, gecmis.size());
        assertEquals("İkinci", gecmis.get(0).getDescription());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
    }
}
