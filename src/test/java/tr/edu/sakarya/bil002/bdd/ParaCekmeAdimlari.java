package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * para_cekme.feature adım tanımları.
 */
public class ParaCekmeAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private double oncekiBakiye;
    private Exception yakalananHata;

    @Given("{word} tipinde ve {int} TL bakiyeli çekim hesabı vardır")
    public void cekimHesabiVardir(String tur, int bakiye) {
        hesap = accountService.createAccount("Çekim Müşterisi", tur, (double) bakiye);
    }

    @Given("çekim hesabı dondurulmuştur")
    public void cekimHesabiDondurulmustur() {
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @When("çekim hesabından {int} TL çekilir")
    public void cekimHesabindanCekilir(int tutar) {
        accountService.withdraw(hesap.getAccountNumber(), (double) tutar);
    }

    @When("çekim hesabından {int} TL çekilmeye çalışılır")
    public void cekimHesabindanCekilmeyeCalisilir(int tutar) {
        oncekiBakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        try {
            accountService.withdraw(hesap.getAccountNumber(), (double) tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("çekim hesabı bakiyesi {int} TL olmalı")
    public void cekimHesabiBakiyesiOlmali(int beklenen) {
        assertEquals(beklenen, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Then("çekim işlemi reddedilmeli")
    public void cekimIslemiReddedilmeli() {
        assertNotNull(yakalananHata, "Çekimin reddedilmesi bekleniyordu ama başarılı oldu");
    }

    @Then("çekim hesabı bakiyesi değişmemeli")
    public void cekimHesabiBakiyesiDegismemeli() {
        assertEquals(oncekiBakiye, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }
}
