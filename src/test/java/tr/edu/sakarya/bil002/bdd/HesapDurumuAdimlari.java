package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * hesap_durumu.feature adım tanımları (GEREKSINIMLER §4.2 durum geçiş tablosu).
 */
public class HesapDurumuAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    @Given("durum hesabı {word} durumunda ve {int} TL bakiyelidir")
    public void durumHesabiHazirlanir(String durum, int bakiye) {
        hesap = accountService.createAccount("Durum Müşterisi", "STANDARD", (double) bakiye);
        String no = hesap.getAccountNumber();
        if ("FROZEN".equals(durum)) {
            accountService.freezeAccount(no);
        } else if ("CLOSED".equals(durum)) {
            accountService.closeAccount(no);
        }
        assertEquals(AccountStatus.valueOf(durum), accountService.getAccount(no).getStatus(),
                "Başlangıç durumu hazırlanamadı");
    }

    @When("durum hesabına {word} olayı uygulanır")
    public void olayUygulanir(String olay) {
        String no = hesap.getAccountNumber();
        try {
            switch (olay) {
                case "freeze":
                    accountService.freezeAccount(no);
                    break;
                case "unfreeze":
                    accountService.unfreezeAccount(no);
                    break;
                case "close":
                    accountService.closeAccount(no);
                    break;
                default:
                    throw new IllegalStateException("Bilinmeyen olay: " + olay);
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("durum olayı kabul edilmeli")
    public void olayKabulEdilmeli() {
        assertNull(yakalananHata, "Geçişin kabul edilmesi bekleniyordu");
    }

    @Then("durum olayı reddedilmeli")
    public void olayReddedilmeli() {
        assertNotNull(yakalananHata, "Geçişin reddedilmesi bekleniyordu ama kabul edildi");
    }

    @Then("durum hesabının durumu {word} olmalı")
    public void durumOlmali(String beklenen) {
        assertEquals(AccountStatus.valueOf(beklenen),
                accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }
}
