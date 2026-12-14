package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * islem_gecmisi.feature adım tanımları.
 */
public class IslemGecmisiAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception sonHata;

    private List<Transaction> gecmis() {
        return accountService.getTransactionHistory(hesap.getAccountNumber());
    }

    @Given("geçmiş hesabı {int} TL bakiyeyle açılmıştır")
    public void gecmisHesabiAcilmistir(int bakiye) {
        hesap = accountService.createAccount("Geçmiş Müşterisi", "STANDARD", (double) bakiye);
    }

    @When("geçmiş hesabına {int} TL yatırılır")
    public void gecmisHesabinaYatirilir(int tutar) {
        accountService.deposit(hesap.getAccountNumber(), (double) tutar);
    }

    @When("geçmiş hesabından {int} TL çekilir")
    public void gecmisHesabindanCekilir(int tutar) {
        accountService.withdraw(hesap.getAccountNumber(), (double) tutar);
    }

    @When("geçmiş hesabına {int} TL yatırılmaya çalışılır")
    public void gecmisHesabinaYatirilmayaCalisilir(int tutar) {
        try {
            accountService.deposit(hesap.getAccountNumber(), (double) tutar);
        } catch (Exception e) {
            // Reddedilmesi beklenir; FAILED kaydının oluşup oluşmadığı sonraki adımda kontrol edilir.
            sonHata = e;
        }
    }

    @Then("geçmişte {int} kayıt bulunmalı")
    public void gecmisteKayitBulunmali(int adet) {
        assertEquals(adet, gecmis().size());
    }

    @Then("geçmişin ilk kaydı {word} tipinde olmalı")
    public void gecmisinIlkKaydiTipindeOlmali(String tip) {
        assertEquals(TransactionType.valueOf(tip), gecmis().get(0).getType());
    }

    @Then("geçmişte {word} tipinde ve {word} durumunda kayıt bulunmalı")
    public void gecmisteTipVeDurumdaKayitBulunmali(String tip, String durum) {
        boolean varMi = gecmis().stream().anyMatch(t -> t.getType() == TransactionType.valueOf(tip)
                && t.getStatus() == TransactionStatus.valueOf(durum));
        assertTrue(varMi, "Geçmişte " + tip + "/" + durum + " kaydı bulunamadı (son hata: " + sonHata + ")");
    }
}
