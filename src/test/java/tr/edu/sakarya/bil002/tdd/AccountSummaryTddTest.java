package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * TDD: Yeni özellik — GET /api/accounts/{no}/summary
 * Hesabın toplam yatırılan tutarı, toplam çekilen tutarı ve işlem sayısını döndürür.
 * Kırmızı -> Yeşil -> Yeniden düzenleme adımları ayrı commit'lerde yer alır (Rapor Bölüm 4).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountSummaryTddTest {

    @Autowired
    private MockMvc mockMvc;

    private String hesapAc(double bakiye) throws Exception {
        String cevap = mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ozet\",\"accountType\":\"STANDARD\",\"initialBalance\":"
                                + bakiye + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cevap, "$.accountNumber");
    }

    private void islem(String no, String islem, double tutar) throws Exception {
        mockMvc.perform(post("/api/accounts/" + no + "/" + islem).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + tutar + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void summary_yatirmaVeCekimSonrasi_toplamlarDogru() throws Exception {
        // TDD-01: 500 + 250 yatırıldı, 100 çekildi -> yatırılan 750, çekilen 100, işlem sayısı 3
        String no = hesapAc(0.0);
        islem(no, "deposit", 500.0);
        islem(no, "deposit", 250.0);
        islem(no, "withdraw", 100.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.totalDeposited").value(750.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(100.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    void summary_yeniHesap_sifirDegerler() throws Exception {
        // TDD-02: hiç işlem yoksa toplamlar 0, işlem sayısı 0
        String no = hesapAc(300.0);
        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    void summary_olmayanHesap_404Donmeli() throws Exception {
        // TDD-03: hesap yoksa 404 (GEREKSINIMLER §7)
        mockMvc.perform(get("/api/accounts/{no}/summary", "0000000000"))
                .andExpect(status().isNotFound());
    }
}
