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
 * transfer.feature adım tanımları.
 */
public class TransferAdimlari {

    @Autowired
    private AccountService accountService;

    private Account gonderen;
    private Account alici;
    private double gonderenOnceki;
    private double aliciOnceki;
    private Exception yakalananHata;

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    @Given("gönderen hesapta {int} TL ve alıcı hesapta {int} TL vardır")
    public void hesaplarVardir(int gonderenBakiye, int aliciBakiye) {
        gonderen = accountService.createAccount("Gönderen", "STANDARD", (double) gonderenBakiye);
        alici = accountService.createAccount("Alıcı", "STANDARD", (double) aliciBakiye);
    }

    @Given("gönderen hesap dondurulmuştur")
    public void gonderenHesapDondurulmustur() {
        accountService.freezeAccount(gonderen.getAccountNumber());
    }

    @Given("alıcı hesap dondurulmuştur")
    public void aliciHesapDondurulmustur() {
        accountService.freezeAccount(alici.getAccountNumber());
    }

    @When("gönderen hesaptan alıcıya {int} TL transfer edilir")
    public void transferEdilir(int tutar) {
        accountService.transfer(gonderen.getAccountNumber(), alici.getAccountNumber(), (double) tutar);
    }

    @When("gönderen hesaptan alıcıya {int} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(int tutar) {
        dene(gonderen.getAccountNumber(), alici.getAccountNumber(), tutar);
    }

    @When("gönderen hesaptan kendisine {int} TL transfer edilmeye çalışılır")
    public void kendisineTransferEdilmeyeCalisilir(int tutar) {
        dene(gonderen.getAccountNumber(), gonderen.getAccountNumber(), tutar);
    }

    private void dene(String kaynak, String hedef, int tutar) {
        gonderenOnceki = bakiye(gonderen);
        aliciOnceki = bakiye(alici);
        try {
            accountService.transfer(kaynak, hedef, (double) tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("gönderen hesabın bakiyesi {int} TL olmalı")
    public void gonderenBakiyesiOlmali(int beklenen) {
        assertEquals(beklenen, bakiye(gonderen), 0.001);
    }

    @Then("alıcı hesabın bakiyesi {int} TL olmalı")
    public void aliciBakiyesiOlmali(int beklenen) {
        assertEquals(beklenen, bakiye(alici), 0.001);
    }

    @Then("transfer reddedilmeli")
    public void transferReddedilmeli() {
        assertNotNull(yakalananHata, "Transferin reddedilmesi bekleniyordu ama başarılı oldu");
    }

    @Then("iki hesabın bakiyesi değişmemeli")
    public void ikiHesabinBakiyesiDegismemeli() {
        assertEquals(gonderenOnceki, bakiye(gonderen), 0.001);
        assertEquals(aliciOnceki, bakiye(alici), 0.001);
    }
}
