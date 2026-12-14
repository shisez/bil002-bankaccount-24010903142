package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * hesap_acma.feature adım tanımları.
 */
public class HesapAcmaAdimlari {

    @Autowired
    private AccountService accountService;

    private Account acilanHesap;
    private Exception yakalananHata;

    @When("ad {string} tür {string} ve bakiye {double} ile hesap açılmaya çalışılır")
    public void hesapAcilmayaCalisilir(String ad, String tur, double bakiye) {
        try {
            acilanHesap = accountService.createAccount(ad, tur, bakiye);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("hesap açılışı başarılı olmalı")
    public void hesapAcilisiBasariliOlmali() {
        assertNull(yakalananHata, "Hesabın açılması bekleniyordu");
        assertNotNull(acilanHesap);
    }

    @Then("hesap açılışı reddedilmeli")
    public void hesapAcilisiReddedilmeli() {
        assertNotNull(yakalananHata, "Hesap açılışının reddedilmesi bekleniyordu ama hesap açıldı");
    }

    @Then("açılan hesap ACTIVE durumda olmalı")
    public void acilanHesapAktifOlmali() {
        assertEquals(AccountStatus.ACTIVE, acilanHesap.getStatus());
    }

    @Then("açılan hesabın bakiyesi {double} TL olmalı")
    public void acilanHesabinBakiyesiOlmali(double beklenen) {
        assertEquals(beklenen, acilanHesap.getBalance(), 0.001);
    }

    @Then("açılan hesabın numarası 10 haneli olmalı")
    public void acilanHesabinNumarasi10HaneliOlmali() {
        assertTrue(acilanHesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Hesap numarası 10 haneli ve ilk hanesi 0 olmayan rakamlardan oluşmalı");
    }
}
