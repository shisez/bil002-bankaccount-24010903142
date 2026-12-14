package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * faiz.feature adım tanımları.
 */
public class FaizAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    @Given("{word} tipinde ve {double} TL bakiyeli faiz hesabı vardır")
    public void faizHesabiVardir(String tur, double bakiye) {
        hesap = accountService.createAccount("Faiz Müşterisi", tur, bakiye);
    }

    @Given("faiz hesabı dondurulmuştur")
    public void faizHesabiDondurulmustur() {
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @When("aylık faiz uygulanır")
    public void aylikFaizUygulanir() {
        accountService.calculateInterest(hesap.getAccountNumber());
    }

    @When("aylık faiz uygulanmaya çalışılır")
    public void aylikFaizUygulanmayaCalisilir() {
        try {
            accountService.calculateInterest(hesap.getAccountNumber());
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("faiz hesabı bakiyesi {double} TL olmalı")
    public void faizHesabiBakiyesiOlmali(double beklenen) {
        assertEquals(beklenen, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Then("faiz kaydının tutarı {double} TL olmalı")
    public void faizKaydininTutariOlmali(double beklenen) {
        Transaction kayit = accountService.getTransactionHistory(hesap.getAccountNumber()).stream()
                .filter(t -> t.getType() == TransactionType.INTEREST)
                .findFirst()
                .orElseThrow(() -> new AssertionError("INTEREST kaydı bulunamadı"));
        assertEquals(beklenen, kayit.getAmount(), 0.001);
    }

    @Then("faiz işlemi reddedilmeli")
    public void faizIslemiReddedilmeli() {
        assertNotNull(yakalananHata, "Faizin reddedilmesi bekleniyordu ama uygulandı");
    }
}
