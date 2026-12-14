package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akış (MockMvc).
 * Beklenen kodlar docs/API.md ve GEREKSINIMLER §7. Test ID'leri: API-xx. Rapor: H-xx = bulunan hata.
 * Her test kendi hesabını açar; sabit hesap numarasına güvenilmez.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    private static final String OLMAYAN_HESAP = "0000000000";

    @Autowired
    private MockMvc mockMvc;

    // ----------------------------------------------------------------- yardımcılar

    private ResultActions postJson(String url, String govde) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(govde));
    }

    private ResultActions postBos(String url, Object... degiskenler) throws Exception {
        return mockMvc.perform(post(url, degiskenler));
    }

    private String hesapAc(String tur, double bakiye) throws Exception {
        String govde = "{\"ownerName\":\"Test Musteri\",\"accountType\":\"" + tur + "\",\"initialBalance\":"
                + bakiye + "}";
        String cevap = postJson("/api/accounts", govde)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cevap, "$.accountNumber");
    }

    private String tutarGovdesi(double tutar) {
        return "{\"amount\":" + tutar + "}";
    }

    private String transferGovdesi(String kaynak, String hedef, double tutar) {
        return "{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":" + tutar + "}";
    }

    // ===================== POST /api/accounts =====================

    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        // API-01 | R-1.6, R-10.1
        String govde = "{\"ownerName\":\"Ayse Yilmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000.0}";
        postJson("/api/accounts", govde)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").isString())
                .andExpect(jsonPath("$.ownerName").value("Ayse Yilmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"));
    }

    @Test
    void createAccount_baslangicBakiyesiYok_bakiyeSifir() throws Exception {
        // API-02 | R-1.3
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"PREMIUM\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void createAccount_gecersizTur_400Donmeli() throws Exception {
        // API-03 | R-1.2, §7
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"GOLD\",\"initialBalance\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.path").value("/api/accounts"));
    }

    @Test
    void createAccount_bosAd_400Donmeli() throws Exception {
        // API-04 | R-1.1
        postJson("/api/accounts", "{\"ownerName\":\"   \",\"accountType\":\"STANDARD\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void createAccount_bozukJson_400Donmeli() throws Exception {
        // API-05 | §7: bozuk JSON -> 400
        postJson("/api/accounts", "{bozuk json")
                .andExpect(status().isBadRequest());
    }

    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_400Donmeli() throws Exception {
        // API-06 | R-1.4. Rapor: H-01
        postJson("/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-50}")
                .andExpect(status().isBadRequest());
    }

    // ===================== GET /api/accounts, GET /api/accounts/{no} =====================

    @Test
    void getAllAccounts_200VeDiziDonmeli() throws Exception {
        // API-07
        hesapAc("STANDARD", 10.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getAccount_mevcutHesap_200Donmeli() throws Exception {
        // API-08 | R-10.1
        String no = hesapAc("STANDARD", 250.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.balance").value(250.0));
    }

    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // API-09 | R-10.2: hesap yoksa 404. Rapor: H-14
        mockMvc.perform(get("/api/accounts/{no}", OLMAYAN_HESAP))
                .andExpect(status().isNotFound());
    }

    // ===================== POST /api/accounts/{no}/deposit =====================

    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        // API-10 | R-2.5
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(500.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    void deposit_tutarYok_400Donmeli() throws Exception {
        // API-11 | §7: eksik alan -> 400
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/" + no + "/deposit", "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void deposit_negatifTutar_400Donmeli() throws Exception {
        // API-12 | R-2.2
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(-5.0))
                .andExpect(status().isBadRequest());
    }

    @Tag("hata")
    @Test
    void deposit_sifirTutar_400Donmeli() throws Exception {
        // API-13 | R-2.2: 0 reddedilir. Rapor: H-03
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(0.0))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        // API-14 | R-2.1
        postJson("/api/accounts/" + OLMAYAN_HESAP + "/deposit", tutarGovdesi(10.0))
                .andExpect(status().isNotFound());
    }

    @Test
    void deposit_dondurulmusHesap_409Donmeli() throws Exception {
        // API-15 | R-2.3, §7: hata gövdesi formatı
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isOk());
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(10.0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.path").value("/api/accounts/" + no + "/deposit"));
    }

    @Test
    void deposit_limitAsimi_422Donmeli() throws Exception {
        // API-16 | R-2.4: STANDARD için 10.000,01 -> 422
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(10000.01))
                .andExpect(status().isUnprocessableEntity());
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(10000.0))
                .andExpect(status().isOk());
    }

    // ===================== POST /api/accounts/{no}/withdraw =====================

    @Test
    void withdraw_aktifHesap_200Donmeli() throws Exception {
        // API-17 | R-3.6
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/" + no + "/withdraw", tutarGovdesi(200.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    @Test
    void withdraw_gecersizTutar_400Donmeli() throws Exception {
        // API-18 | R-3.2
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/" + no + "/withdraw", tutarGovdesi(0.0)).andExpect(status().isBadRequest());
        postJson("/api/accounts/" + no + "/withdraw", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void withdraw_olmayanHesap_404Donmeli() throws Exception {
        // API-19 | R-3.1
        postJson("/api/accounts/" + OLMAYAN_HESAP + "/withdraw", tutarGovdesi(10.0))
                .andExpect(status().isNotFound());
    }

    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_409Donmeli() throws Exception {
        // API-20 | R-3.3. Rapor: H-05
        String no = hesapAc("STANDARD", 1000.0);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isOk());
        postJson("/api/accounts/" + no + "/withdraw", tutarGovdesi(10.0))
                .andExpect(status().isConflict());
    }

    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        // API-21 | R-3.4
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/" + no + "/withdraw", tutarGovdesi(100.01))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void withdraw_gunlukLimitAsimi_422Donmeli() throws Exception {
        // API-22 | R-3.5: STANDARD 5.000,01 -> 422
        String no = hesapAc("STANDARD", 20000.0);
        postJson("/api/accounts/" + no + "/withdraw", tutarGovdesi(5000.01))
                .andExpect(status().isUnprocessableEntity());
    }

    @Tag("hata")
    @Test
    void withdraw_tumBakiye_200Donmeli() throws Exception {
        // API-23 | R-3.4: bakiyenin tamamı çekilebilir. Rapor: H-06
        String no = hesapAc("STANDARD", 1000.0);
        postJson("/api/accounts/" + no + "/withdraw", tutarGovdesi(1000.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    // ===================== freeze / unfreeze / close =====================

    @Test
    void freeze_aktifHesap_200Donmeli() throws Exception {
        // API-24 | R-5.2
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/freeze", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.balance").value(100.0));
    }

    @Test
    void freeze_olmayanHesap_404Donmeli() throws Exception {
        // API-25
        postBos("/api/accounts/{no}/freeze", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Tag("hata")
    @Test
    void freeze_zatenDonmus_409Donmeli() throws Exception {
        // API-26 | R-5.1. Rapor: H-11
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isOk());
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isConflict());
    }

    @Test
    void unfreeze_dondurulmusHesap_200Donmeli() throws Exception {
        // API-27 | R-6.2
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isOk());
        postBos("/api/accounts/{no}/unfreeze", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void unfreeze_aktifHesap_409Donmeli() throws Exception {
        // API-28 | R-6.1
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/unfreeze", no).andExpect(status().isConflict());
    }

    @Test
    void unfreeze_olmayanHesap_404Donmeli() throws Exception {
        // API-29
        postBos("/api/accounts/{no}/unfreeze", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    @Test
    void close_bakiyeSifir_200Donmeli() throws Exception {
        // API-30 | R-7.3
        String no = hesapAc("STANDARD", 0.0);
        postBos("/api/accounts/{no}/close", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void close_zatenKapali_409Donmeli() throws Exception {
        // API-31 | R-7.1
        String no = hesapAc("STANDARD", 0.0);
        postBos("/api/accounts/{no}/close", no).andExpect(status().isOk());
        postBos("/api/accounts/{no}/close", no).andExpect(status().isConflict());
    }

    @Tag("hata")
    @Test
    void close_bakiyeVarken_409Donmeli() throws Exception {
        // API-32 | R-7.2. Rapor: H-12
        String no = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/close", no).andExpect(status().isConflict());
    }

    @Test
    void close_olmayanHesap_404Donmeli() throws Exception {
        // API-33
        postBos("/api/accounts/{no}/close", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    // ===================== interest =====================

    @Test
    void interest_tamBolunenFaiz_200Donmeli() throws Exception {
        // API-34 | R-8.4: 12000 x %3 / 12 = 30,00
        String no = hesapAc("STANDARD", 12000.0);
        postBos("/api/accounts/{no}/interest", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12030.0));
    }

    @Tag("hata")
    @Test
    void interest_standart1000_2_50Faiz() throws Exception {
        // API-35 | R-8.3: 1000 x %3 / 12 = 2,50 -> 1002,50. Rapor: H-13
        String no = hesapAc("STANDARD", 1000.0);
        postBos("/api/accounts/{no}/interest", no)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1002.5));
    }

    @Test
    void interest_dondurulmusHesap_409Donmeli() throws Exception {
        // API-36 | R-8.1
        String no = hesapAc("STANDARD", 1000.0);
        postBos("/api/accounts/{no}/freeze", no).andExpect(status().isOk());
        postBos("/api/accounts/{no}/interest", no).andExpect(status().isConflict());
    }

    @Test
    void interest_olmayanHesap_404Donmeli() throws Exception {
        // API-37
        postBos("/api/accounts/{no}/interest", OLMAYAN_HESAP).andExpect(status().isNotFound());
    }

    // ===================== transactions =====================

    @Test
    void transactions_islemSonrasi_200VeSiraliListe() throws Exception {
        // API-38 | R-9.2, R-9.3: en yeni ilk sırada
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(100.0)).andExpect(status().isOk());
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(200.0)).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].amount").value(200.0))
                .andExpect(jsonPath("$[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[1].amount").value(100.0));
    }

    @Test
    void transactions_yeniHesap_bosListe() throws Exception {
        // API-39 | R-9.4
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void transactions_olmayanHesap_404Donmeli() throws Exception {
        // API-40 | R-9.1
        mockMvc.perform(get("/api/accounts/{no}/transactions", OLMAYAN_HESAP))
                .andExpect(status().isNotFound());
    }

    @Test
    void transactionsAlternatifYol_ayniSonucuDonmeli() throws Exception {
        // API-41 | GET /api/transactions/{no} == /api/accounts/{no}/transactions
        String no = hesapAc("STANDARD", 0.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(50.0)).andExpect(status().isOk());
        mockMvc.perform(get("/api/transactions/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].amount").value(50.0));
        mockMvc.perform(get("/api/transactions/{no}", OLMAYAN_HESAP))
                .andExpect(status().isNotFound());
    }

    @Tag("hata")
    @Test
    void transactions_reddedilenDeneme_failedKaydiDonmeli() throws Exception {
        // API-42 | R-2.7, §6: reddedilen yatırma sonrası FAILED kaydı. Rapor: H-04
        String no = hesapAc("STANDARD", 100.0);
        postJson("/api/accounts/" + no + "/deposit", tutarGovdesi(-5.0)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("FAILED"));
    }

    // ===================== POST /api/transactions/transfer =====================

    @Test
    void transfer_gecerliIstek_200Donmeli() throws Exception {
        // API-43 | R-4.6: yanıt gövdesi API.md ile uyumlu
        String a = hesapAc("STANDARD", 500.0);
        String b = hesapAc("STANDARD", 100.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 250.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(a))
                .andExpect(jsonPath("$.toAccount").value(b))
                .andExpect(jsonPath("$.amount").value(250.0));
        mockMvc.perform(get("/api/accounts/{no}", a)).andExpect(jsonPath("$.balance").value(250.0));
        mockMvc.perform(get("/api/accounts/{no}", b)).andExpect(jsonPath("$.balance").value(350.0));
    }

    @Test
    void transfer_gecersizTutarVeEksikAlan_400Donmeli() throws Exception {
        // API-44 | R-4.1, §7
        String a = hesapAc("STANDARD", 500.0);
        String b = hesapAc("STANDARD", 100.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 0.0)).andExpect(status().isBadRequest());
        postJson("/api/transactions/transfer", transferGovdesi(a, b, -1.0)).andExpect(status().isBadRequest());
        postJson("/api/transactions/transfer", "{\"fromAccount\":\"" + a + "\",\"amount\":10}")
                .andExpect(status().isBadRequest());
    }

    @Tag("hata")
    @Test
    void transfer_ayniHesap_400Donmeli() throws Exception {
        // API-45 | R-4.4. Rapor: H-10
        String a = hesapAc("STANDARD", 500.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, a, 10.0))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_olmayanHesap_404Donmeli() throws Exception {
        // API-46 | R-4.2
        String a = hesapAc("STANDARD", 500.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, OLMAYAN_HESAP, 10.0))
                .andExpect(status().isNotFound());
        postJson("/api/transactions/transfer", transferGovdesi(OLMAYAN_HESAP, a, 10.0))
                .andExpect(status().isNotFound());
    }

    @Test
    void transfer_kaynakDondurulmus_409Donmeli() throws Exception {
        // API-47 | R-4.3
        String a = hesapAc("STANDARD", 500.0);
        String b = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/freeze", a).andExpect(status().isOk());
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 10.0))
                .andExpect(status().isConflict());
    }

    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_409Donmeli() throws Exception {
        // API-48 | R-4.3. Rapor: H-09
        String a = hesapAc("STANDARD", 500.0);
        String b = hesapAc("STANDARD", 100.0);
        postBos("/api/accounts/{no}/freeze", b).andExpect(status().isOk());
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 10.0))
                .andExpect(status().isConflict());
    }

    @Test
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        // API-49 | R-4.5
        String a = hesapAc("STANDARD", 100.0);
        String b = hesapAc("STANDARD", 0.0);
        postJson("/api/transactions/transfer", transferGovdesi(a, b, 100.01))
                .andExpect(status().isUnprocessableEntity());
    }
}
