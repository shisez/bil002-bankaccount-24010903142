# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Taha Tabaver Odabaş
**Öğrenci No:** 24010903142
**Tarih:** 14 Aralık 2026
**Kısım 1 Repo URL (BankAccount):** https://github.com/shisez/bil002-bankaccount-24010903142
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/shisez/bil002-selenium-24010903142

> Bu rapor BYS üzerinden teslim edilir (son tarih: 18 Aralık 2026 Cuma). Bölüm 1–10 Kısım 1'i, en sondaki
> Kısım 2 başlığı ise Selenium/Cucumber çalışmasını kapsar.

---

## Özet

| Gösterge | Değer |
|----------|-------|
| Toplam otomatik test (JUnit + Cucumber senaryosu) | **230** |
| `hata` etiketi olmayan testler (CI'da geçmesi zorunlu) | 169 / 169 geçti |
| `@Tag("hata")` / `@hata` testleri (kasıtlı hatayı yakalayan) | 61 / 61 kırmızı |
| Bulunan farklı hata sayısı | **15** (H-01 … H-15) |
| `service` paketi dal kapsamı (branch) | **%98,1** (52 dalın 51'i) |
| `service` paketi satır kapsamı | **%100** (132/132) |
| Checkstyle ihlali | 0 |
| Postman koleksiyonu (yerel + **canlı servis**) | 37 istek, 51 doğrulama; her iki ortamda 41 geçti, 10 başarısız. Başarısızların tamamı `[HATA]` istekleri |
| JMeter yük testi (**canlı servis**) | 34.482 istek, ort. 112 ms, 551 istek/sn; **55.105 TL kayıp** (H-15) |

Test sınıfları ve dosyaları:

| Konum | İçerik | Test sayısı (toplam / hata) |
|-------|--------|------------------------------|
| `blackbox/AccountServiceBlackBoxTest` | EP, BVA, karar tablosu, durum geçişi | 80 / 16 |
| `whitebox/AccountServiceWhiteBoxTest` | Dal kapsama (WB-01 … WB-41) | 41 / 15 |
| `integration/AccountControllerIntegrationTest` | MockMvc, tüm endpoint'ler | 49 / 11 |
| `performance/EszamanlilikTest` | 50 eşzamanlı işlem | 2 / 2 |
| `tdd/AccountSummaryTddTest` | TDD: hesap özeti özelliği | 3 / 0 |
| `src/test/resources/features/*.feature` (7 dosya) | BDD / Cucumber | 55 / 17 |

---

## 1. Statik Test Sonuçları
(SonarQube / Checkstyle bulguları)

`mvn checkstyle:check` (proje kuralları, `checkstyle.xml`) **0 ihlal** ile geçti. Checkstyle yalnızca
kod biçimini denetlediği için kaynak kod ayrıca **elle kod incelemesine (code review)** tabi tutuldu.
Bu incelemede bulunan şüpheli noktalar daha sonra beyaz kutu testleriyle doğrulandı.

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle 10.17 | — | Tüm kurallar (import sırası, girinti, satır uzunluğu, isimlendirme…) | — | 0 ihlal. Biçim açısından kod temiz. |
| 2 | Kod incelemesi | `AccountService.java:80` | `amount < 0` koşulu; gereksinim `amount <= 0` | Orta | 0 TL yatırma kabul ediliyor → **H-03** |
| 3 | Kod incelemesi | `AccountService.java:94` (`withdraw`) | `requireActive(...)` çağrısı yok (deposit ve faizde var) | Yüksek | Donmuş/kapalı hesaptan çekim → **H-05** |
| 4 | Kod incelemesi | `AccountService.java:207` | `amount >= balance` → tam bakiye çekilemiyor (off-by-one) | Orta | **H-06** |
| 5 | Kod incelemesi | `AccountService.java:223` | PREMIUM için `>=`, STANDARD için `>`: tutarsız sınır karşılaştırması | Orta | **H-07** |
| 6 | Kod incelemesi | `TransactionService.java:43-45` | Günlük toplam sorgusunda tarih filtresi yok | Yüksek | Tüm zamanların çekimleri toplanıyor → **H-08** |
| 7 | Kod incelemesi | `AccountService.java:200` | `validateTransferParties(source, target)`: `target` parametresi **kullanılmıyor**; aynı-hesap kontrolü yok | Yüksek | **H-09**, **H-10** (SonarLint "unused parameter" uyarısı da verir) |
| 8 | Kod incelemesi | `AccountService.java:134` | `freezeAccount` yalnızca CLOSED'u kontrol ediyor | Orta | **H-11** |
| 9 | Kod incelemesi | `AccountService.java:156` | `closeAccount` bakiye kontrolü yapmıyor | Kritik | **H-12** |
| 10 | Kod incelemesi | `AccountService.java:172` | `getBalance().longValue() * annualRate / 100 / 12`: kuruşlar atılıyor + tam sayı bölmesi, yuvarlama yok | Kritik | **H-13** |
| 11 | Kod incelemesi | `AccountController.java:51` | `orElse(ResponseEntity.ok(null))`: bulunamayan hesapta 200 | Orta | **H-14** |
| 12 | Kod incelemesi | `AccountService.java:38`, `Account.java:24` | `Random` ile numara üretimi; benzersizlik kontrolü ve `unique` kısıtı yok | Yüksek | **H-02** |
| 13 | Kod incelemesi | `TransactionService.java:31` | Her kayıt `SUCCESS` olarak yazılıyor; `FAILED` kaydı üreten kod yolu yok | Düşük | **H-04** |
| 14 | Kod incelemesi | `AccountService` (tüm bakiye güncellemeleri) | Oku-değiştir-yaz deseni; kilit (`@Lock`/`@Version`) yok | Kritik | Eşzamanlılıkta kaybolan güncelleme → **H-15** |
| 15 | Kod incelemesi | `model/Account.java`, `Transaction.java` | Para tutarları için `Double` kullanımı (kayan nokta hatası riski) | Düşük | Gereksinim `Double` dediği için hata sayılmadı, iyileştirme önerisi (`BigDecimal`). |

---

## 2. Kara Kutu Test Vakaları

Testler yalnızca `docs/GEREKSINIMLER.md` esas alınarak tasarlandı
(`src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java`).
**Sonuç sütunu:** ✔ = uygulama gereksinime uydu, ✘ = sapma bulundu (test `@Tag("hata")` ile etiketli).

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test metodu | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|-------|----------|-------------|-------|
| EP-01 | `deposit_gecerliMiktar_basarili` | ACTIVE, bakiye 100, yatır 50 | Bakiye 150 | 150 | ✔ |
| EP-02 | `deposit_sifirMiktar_reddedilmeli` | yatır 0 | Reddedilir (R-2.2) | Kabul edildi | ✘ H-03 |
| EP-03 | `deposit_negatifMiktar_reddedilmeli` | yatır −50 | Reddedilir, bakiye 100 | Reddedildi | ✔ |
| EP-04 | `deposit_dondurulmusHesap_reddedilmeli` | FROZEN hesaba 50 | Reddedilir (409) | Reddedildi | ✔ |
| EP-05 | `deposit_kapaliHesap_reddedilmeli` | CLOSED hesaba 50 | Reddedilir (409) | Reddedildi | ✔ |
| EP-06 | `deposit_olmayanHesap_hesapBulunamadi` | hesap `0000000000` | Hesap bulunamadı | 404 istisnası | ✔ |
| EP-07 | `createAccount_gecerliPremium_aktifVeBenzersizNumara` | "Ayşe", PREMIUM, null | ACTIVE, bakiye 0, 10 haneli no | Beklendiği gibi | ✔ |
| EP-08 | `createAccount_gecersizHesapTuru_reddedilmeli` | GOLD, standard, Premium, "", null | Hepsi reddedilir | Reddedildi | ✔ |
| EP-09 | `createAccount_gecersizAd_reddedilmeli` | null, "", "   " | Hepsi reddedilir | Reddedildi | ✔ |
| EP-10 | `createAccount_baslangicBakiyesiNull_sifirKabulEdilir` | initialBalance null | Bakiye 0.0 | 0.0 | ✔ |
| EP-11 | `createAccount_negatifBaslangicBakiyesi_reddedilmeli` | initialBalance −100 | Reddedilir (R-1.4) | Hesap −100 bakiyeyle açıldı | ✘ H-01 |
| EP-12 | `createAccount_sifirBaslangicBakiyesi_kabulEdilir` | initialBalance 0 | Kabul | Kabul | ✔ |
| EP-13 | `createAccount_hesapAcilisiIslemKaydiOlusturmaz` | hesap aç | İşlem geçmişi boş | Boş | ✔ |
| EP-14 | `deposit_basariliIslem_depositSuccessKaydiOlusur` | yatır 50 | DEPOSIT/SUCCESS, balanceAfter 150 | Beklendiği gibi | ✔ |
| EP-15 | `deposit_reddedilenDeneme_failedKaydiOlusmali` | yatır −5 (reddedilir) | DEPOSIT/FAILED kaydı (R-2.7) | Hiç kayıt yok | ✘ H-04 |
| EP-16 | `withdraw_gecerliMiktar_basarili` | bakiye 1000, çek 300 | Bakiye 700 | 700 | ✔ |
| EP-17 | `withdraw_sifirVeNegatifMiktar_reddedilmeli` | çek 0 / −10 | Reddedilir | Reddedildi | ✔ |
| EP-18 | `withdraw_olmayanHesap_hesapBulunamadi` | hesap yok | Hesap bulunamadı | 404 istisnası | ✔ |
| EP-19 | `withdraw_dondurulmusHesap_reddedilmeli` | FROZEN, çek 100 | Reddedilir (409) | Çekim yapıldı, bakiye 900 | ✘ H-05 |
| EP-20 | `withdraw_kapaliHesap_reddedilmeli` | CLOSED, çek 100 | Durum hatası (409) | Yetersiz bakiye (422) | ✘ H-05 |
| EP-21 | `withdraw_reddedilenDeneme_failedKaydiOlusmali` | çek 100,01 (bakiye 100) | WITHDRAWAL/FAILED kaydı (R-3.8) | Hiç kayıt yok | ✘ H-04 |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Test metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | `deposit_sifirTL_sinirDegeri` | deposit amount | > 0 | 0 | Red | Kabul | ✘ H-03 |
| BVA-02 | `deposit_birKurus_minimumGecerli` | deposit amount | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-03 | `deposit_standartMaksimum_10000TL` | STANDARD yatırma | ≤ 10.000 | 10.000 | Kabul | Kabul | ✔ |
| BVA-04 | `deposit_standartMaksimumuAsan_10001TL` | STANDARD yatırma | ≤ 10.000 | 10.001 | Red (422) | Red | ✔ |
| BVA-05 | `deposit_standartMaksimumunBirKurusUstu_10000_01TL` | STANDARD yatırma | ≤ 10.000 | 10.000,01 | Red (422) | Red | ✔ |
| BVA-06 | `deposit_premiumLimitleri_50000SinirDegerleri` | PREMIUM yatırma | ≤ 50.000 | 10.000,01 / 50.000 / 50.000,01 | Kabul / Kabul / Red | Aynı | ✔ |
| BVA-07 | `withdraw_tamBakiye_cekilebilmeli` | withdraw amount | ≤ bakiye | 1.000 (= bakiye) | Kabul, bakiye 0 | Red ("Yetersiz bakiye") | ✘ H-06 |
| BVA-08 | `withdraw_bakiyedenFazla_reddedilmeli` | withdraw amount | ≤ bakiye | 1.000,01 | Red (422) | Red | ✔ |
| BVA-09 | `withdraw_bakiyeninBirKurusAltinda_basarili` | withdraw amount | ≤ bakiye | 999,99 | Kabul, kalan 0,01 | Kabul | ✔ |
| BVA-10 | `withdraw_birKurus_minimumGecerli` | withdraw amount | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-11 | `withdraw_standartGunlukLimit_5000TL_gecerli` | STANDARD günlük | ≤ 5.000 | 5.000 | Kabul | Kabul | ✔ |
| BVA-12 | `withdraw_standartGunlukLimit_5000_01TL_reddedilmeli` | STANDARD günlük | ≤ 5.000 | 5.000,01 | Red | Red | ✔ |
| BVA-13 | `withdraw_standartGunlukToplamLimiti_asilincaReddedilmeli` | STANDARD günlük toplam | ≤ 5.000 | 2.500+2.500+0,01 | K, K, Red | Aynı | ✔ |
| BVA-14 | `withdraw_premiumGunlukLimit_20000TL_tekSeferde_gecerli` | PREMIUM günlük | ≤ 20.000 | 20.000 | Kabul | Red (422) | ✘ H-07 |
| BVA-15 | `withdraw_premiumGunlukLimit_20000_01TL_reddedilmeli` | PREMIUM günlük | ≤ 20.000 | 20.000,01 | Red | Red | ✔ |
| BVA-16 | `withdraw_premium_5000_01TL_gecerli` | PREMIUM günlük | ≤ 20.000 | 5.000,01 | Kabul | Kabul | ✔ |
| BVA-17 | `withdraw_premiumGunlukToplam_20000TL_gecerli` | PREMIUM günlük toplam | ≤ 20.000 | 10.000+10.000 | K, K | K, Red | ✘ H-07 |
| BVA-18 | `withdraw_basarisizDeneme_gunlukLimiteSayilmaz` | başarısız deneme | limite dahil değil | 5.000,01 (red) → 5.000 | Red, Kabul | Aynı | ✔ |
| BVA-19 | `withdraw_transferGunlukLimiteSayilmaz` | transfer | limite dahil değil (R-4.8) | 6.000 transfer → 5.000 çek | Kabul | Kabul | ✔ |
| BVA-20 | `transfer_gecersizTutar_reddedilmeli` | transfer amount | > 0 | 0 / −10 / 0,01 | Red / Red / Kabul | Aynı | ✔ |

### 2.3 Karar Tablosu

**a) Transfer kuralları** (R-4.1 … R-4.5) — test metotları `transfer_*`

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 | K10 |
|---------------|----|----|----|----|----|----|----|----|----|-----|
| **Koşul:** Kaynak mevcut | E | E | E | E | E | E | E | E | E | H |
| **Koşul:** Hedef mevcut | E | E | E | E | E | (aynı) | E | E | H | E |
| **Koşul:** Kaynak durumu | ACTIVE | FROZEN | CLOSED | ACTIVE | ACTIVE | ACTIVE | ACTIVE | ACTIVE | ACTIVE | – |
| **Koşul:** Hedef durumu | ACTIVE | ACTIVE | ACTIVE | FROZEN | CLOSED | – | ACTIVE | ACTIVE | – | ACTIVE |
| **Koşul:** Aynı hesap | H | H | H | H | H | E | H | H | H | H |
| **Koşul:** Bakiye yeterli | E | E | – | E | E | E | H | E (tam) | E | – |
| **Eylem:** Beklenen | Transfer + 2 kayıt | 409 | 409 | 409 | 409 | 400 | 422 | Transfer | 404 | 404 |
| Test ID | KT-T1 | KT-T2 | KT-T3 | KT-T4 | KT-T5 | KT-T6 | KT-T7 | KT-T8 | KT-T9 | KT-T10 |
| Sonuç | ✔ | ✔ | ✔ | ✘ H-09 | ✘ H-09 | ✘ H-10 | ✔ | ✔ | ✔ | ✔ |

Ek: KT-T11 `transfer_premiumdenStandarda_yatirmaLimitiUygulanmaz` (20.000 TL transferde yatırma limiti uygulanmaz, R-4.8) ✔.

**b) Limit kuralları** (Bölüm 3, hesap türü × tutar) — parametreli testler `karar_yatirmaLimiti_turVeTutar`, `karar_cekimLimiti_turVeTutar`

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 | L9 | L10 |
|---------------|----|----|----|----|----|----|----|----|----|-----|
| **Koşul:** İşlem | Yatır | Yatır | Yatır | Yatır | Yatır | Çek | Çek | Çek | Çek | Çek |
| **Koşul:** Hesap türü | STD | STD | PRE | PRE | PRE | STD | STD | PRE | PRE | PRE |
| **Koşul:** Tutar | 10.000 | 10.000,01 | 10.000,01 | 50.000 | 50.000,01 | 5.000 | 5.000,01 | 5.000,01 | 19.999,99 | 20.000,01 |
| **Eylem:** Beklenen | Kabul | 422 | Kabul | Kabul | 422 | Kabul | 422 | Kabul | Kabul | 422 |
| Test ID | KT-L1 | KT-L2 | KT-L3 | KT-L4 | KT-L5 | KT-L6 | KT-L7 | KT-L8 | KT-L9 | KT-L10 |
| Sonuç | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |

PREMIUM için tam 20.000 TL satırı BVA-14'te ayrıca test edildi (✘ H-07).

### 2.4 Durum Geçiş Tablosu

GEREKSINIMLER §4.2 tablosunun **11 satırının tamamı** test edildi.

| Test ID | Test metodu | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|-------------|------------------|------|----------------|-------------------|-------|
| ST-01 | `hesap_aktiftenDonduruldu` | ACTIVE | freeze | FROZEN (bakiye aynı) | FROZEN | ✔ |
| ST-02 | `hesap_aktifHesapUnfreeze_reddedilmeli` | ACTIVE | unfreeze | Red, ACTIVE | Red, ACTIVE | ✔ |
| ST-03 | `hesap_aktiftenKapali` | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | `hesap_aktifBakiyeliHesapKapatma_reddedilmeli` | ACTIVE (bakiye 500) | close | Red, ACTIVE | CLOSED (500 TL ile) | ✘ H-12 |
| ST-05 | `hesap_dondurulmusHesapTekrarDondurma_reddedilmeli` | FROZEN | freeze | Red | Kabul (FROZEN) | ✘ H-11 |
| ST-06 | `hesap_donduruldutanAktife` | FROZEN | unfreeze | ACTIVE (bakiye aynı) | ACTIVE | ✔ |
| ST-07 | `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-08 | `hesap_dondurulmusBakiyeliHesapKapatma_reddedilmeli` | FROZEN (bakiye 500) | close | Red, FROZEN | CLOSED | ✘ H-12 |
| ST-09 | `hesap_kapaliHesapDondurma_reddedilmeli` | CLOSED | freeze | Red, CLOSED | Red, CLOSED | ✔ |
| ST-10 | `hesap_kapaliHesapYenidenAcilamaz` | CLOSED | unfreeze | Red, CLOSED | Red, CLOSED | ✔ |
| ST-11 | `hesap_kapaliHesapTekrarKapatma_reddedilmeli` | CLOSED | close | Red | Red | ✔ |
| ST-12 | `hesap_durumDegisiklikleri_islemKaydiOlusturmaz` | ACTIVE | freeze → unfreeze → close | İşlem kaydı yok (§6) | Yok | ✔ |
| ST-13 | `hesap_durumGecisleri_olmayanHesapta_hesapBulunamadi` | (yok) | freeze/unfreeze/close | 404 | 404 | ✔ |
| ST-14 | `hesap_donduruldugundaVeKapandigindaSorgulamaCalisir` | FROZEN / CLOSED | sorgu + geçmiş | İzinli (§4.3) | İzinli | ✔ |

İzin matrisi (§4.3) için ek testler: `faiz_dondurulmusVeKapaliHesap_reddedilmeli` (IZ-01 ✔),
`gecmis_olmayanHesap_hesapBulunamadi` (IZ-02 ✔), `gecmis_enYeniIslemIlkSirada` (IZ-03 ✔),
`gecmis_digerHesabinIslemleriKarismaz` (IZ-04 ✔).

---

## 3. Beyaz Kutu Test Sonuçları
(JaCoCo ekran görüntüsü ve açıklama)

- **Branch Coverage (service paketi): %98,1** (52 dalın 51'i). Tüm proje: %94,6
- **Statement / Line Coverage (service paketi): %100** (132/132 satır, 671/671 komut). Tüm proje: satır %83,6

Kapsama verisi her iki test grubunun (`hata` etiketli ve etiketsiz) birlikte çalıştırılmasıyla
üretildi (CI'daki gibi). Ham veri: [`docs/kapsama/jacoco.csv`](kapsama/jacoco.csv).

![JaCoCo service paketi](img/jacoco-service.png)
![JaCoCo genel](img/jacoco-genel.png)

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `createAccount` | `ownerName == null` / `isBlank()` | `createAccount_tumDogrulamaDallari` | Evet |
| `createAccount` | `accountType` STANDARD / PREMIUM / geçersiz | `createAccount_tumDogrulamaDallari` | Evet |
| `createAccount` | `initialBalance != null` ? : (null dalı) | `createAccount_tumDogrulamaDallari`, `createAccount_negatifBakiye_reddedilmeli` | Evet |
| `getAccount` | hesap var / `orElseThrow` | `withdraw_olmayanHesap_hesapBulunamadi` (WB-15) | Evet |
| `deposit` | `amount == null` / `amount < 0` / geçerli | `deposit_tutarNullVeNegatif_reddedilir` (WB-16), `deposit_sifirTutar_reddedilmeli` (WB-19) | Evet |
| `deposit` → `requireActive` | ACTIVE / değil | `deposit_aktifOlmayanHesap_reddedilir` (WB-18) | Evet |
| `checkDepositLimit` | PREMIUM / STANDARD × limit aşıldı / aşılmadı | `deposit_standartVePremiumLimitDallari` (WB-17) | Evet |
| `withdraw` | `amount == null` / `<= 0` | `withdraw_tutarNullVeSifirVeNegatif_reddedilir` (WB-13) | Evet |
| `ensureSufficientBalance` | `amount >= balance` doğru / yanlış | `withdraw_yetersizBakiye_reddedilir` (WB-14), `withdraw_tamBakiye_basarili` (WB-37) | Evet |
| `checkDailyWithdrawalLimit` | PREMIUM dalı: aşıldı / aşılmadı | `withdraw_gunlukLimitKontrol_premium` (WB-10) | Evet |
| `checkDailyWithdrawalLimit` | STANDARD dalı: aşıldı / aşılmadı | `withdraw_gunlukLimitKontrol_standart` (WB-09) | Evet |
| `getDailyWithdrawalTotal` | tip/durum filtresi; **tarih filtresi yok** | `getDailyWithdrawalTotal_yalnizcaBasariliCekimleriToplar` (WB-12), `withdraw_dunkuCekimler_bugunkuLimiteSayilmamali` (WB-11) | Evet |
| `transfer` | `amount == null` / `<= 0` | `transfer_tutarNullVeGecersiz_reddedilir` (WB-24) | Evet |
| `transfer` | kaynak yok / hedef yok | `transfer_hedefYok_hesapBulunamadi` (WB-28) | Evet |
| `validateTransferParties` | kaynak ACTIVE / değil | `transfer_kaynakAktifDegil_reddedilir` (WB-25) | Evet |
| `transfer` | `source.getBalance() < amount` doğru / yanlış | `transfer_yetersizBakiye_veTamBakiye` (WB-27) | Evet |
| `freezeAccount` | CLOSED / değil | `freezeAccount_kapaliHesap_reddedilir` (WB-30), `freezeAccount_aktifHesap_dondurulur` (WB-31) | Evet |
| `unfreezeAccount` | FROZEN / değil (ACTIVE, CLOSED) | `unfreezeAccount_dallari` (WB-33) | Evet |
| `closeAccount` | CLOSED / değil | `closeAccount_zatenKapali_reddedilir` (WB-34) | Evet |
| `calculateInterest` | PREMIUM (%5) / STANDARD (%3) | WB-01, WB-02, WB-03 | Evet |
| `calculateInterest` → `requireActive` | ACTIVE / değil | `calculateInterest_aktifOlmayanHesap_reddedilir` (WB-08) | Evet |
| `findAccount` / `getAllAccounts` / `getTransactionHistory` | dolu / boş | WB-38, WB-39, WB-40 | Evet |
| `TransactionService.summarize` (TDD) | `status == SUCCESS` **yanlış** dalı | — | **Hayır** |

**Kapsanamayan dal ve nedeni:** `TransactionService.successfulTotal` içindeki
`t.getStatus() == TransactionStatus.SUCCESS` koşulunun *yanlış* dalı hiçbir testte çalışmıyor.
Bunun nedeni uygulamanın hiç `FAILED` kaydı üretmemesi (**H-04**): `TransactionService.record`
her kaydı `SUCCESS` olarak yazıyor. Bu dal ancak H-04 düzeltildiğinde doğal olarak kapsanabilir.
Testte doğrudan depoya `FAILED` kayıt yazılarak da kapsanabilirdi; ancak bu, kasıtlı hatanın
etkisini gizleyeceği için bilinçli olarak yapılmadı.

**Beyaz kutu olmadan bulunamayan iki hata:**

- **H-08 (günlük limitte tarih filtresi yok):** Testte "bir gün beklemek" mümkün olmadığı için
  `TransactionRepository` üzerinden **2 gün önce tarihli** 5.000 TL'lik başarılı bir çekim kaydı
  yazıldı (`withdraw_dunkuCekimler_bugunkuLimiteSayilmamali`). Bugün 1.000 TL çekim reddedildi.
- **H-02 (hesap numarası benzersizliği):** `AccountService` içindeki `Random` nesnesi
  `ReflectionTestUtils` ile sabit değer döndüren bir örnekle değiştirildi ve çakışma durumu
  simüle edildi (`createAccount_ayniNumaraUretilirse_benzersizlikKorunmali`). İki hesap aynı
  numarayı aldı.

---

## 4. TDD Uygulaması
(Hangi özellik için, nasıl uygulandı)

- **Özellik:** `GET /api/accounts/{no}/summary`. Hesabın **toplam yatırılan** (başarılı DEPOSIT),
  **toplam çekilen** (başarılı WITHDRAWAL) tutarlarını ve **işlem sayısını** döndürür. Hesap yoksa
  404 döner. Test sınıfı: `src/test/java/tr/edu/sakarya/bil002/tdd/AccountSummaryTddTest.java`
  (TDD-01 … TDD-03).
- **Kırmızı (Red):** Önce yalnızca test yazıldı. Endpoint olmadığı için testler başarısız oldu:

  ```
  [ERROR] Tests run: 3, Failures: 2, Errors: 0, Skipped: 0 -- in tr.edu.sakarya.bil002.tdd.AccountSummaryTddTest
  [ERROR]   AccountSummaryTddTest.summary_yatirmaVeCekimSonrasi_toplamlarDogru:52 Status expected:<200> but was:<404>
  [ERROR]   AccountSummaryTddTest.summary_yeniHesap_sifirDegerler:64 Status expected:<200> but was:<404>
  ```

  (`summary_olmayanHesap_404Donmeli` tesadüfen geçti, çünkü tanımsız yol da 404 döndürüyor. Gerçek
  anlamını yeşil adımdan sonra kazandı: artık `AccountNotFoundException` ile 404 dönüyor.)
- **Yeşil (Green):** Testi geçiren en küçük kod eklendi: `dto/AccountSummary` (record),
  `AccountController.getSummary` endpoint'i ve `AccountService.getSummary` içinde bir `for` döngüsüyle
  toplam hesaplama. 3/3 test yeşil.
- **Yeniden düzenleme (Refactor):** İşlem toplamlarının hesaplanması, sorumluluğun ait olduğu
  `TransactionService.summarize` metoduna taşındı. Döngü, tekrar eden koşulları ortadan kaldıran
  `successfulTotal(islemler, tip)` yardımcı metoduyla stream'e dönüştürüldü. `AccountService` artık
  yalnızca hesabın varlığını doğrulayıp devrediyor. Testler yeşil kaldı, Checkstyle temiz.
  Mevcut kasıtlı hataların hiçbirine dokunulmadı.
- **İlgili commit'ler:**

  | Adım | Commit | Mesaj |
  |------|--------|-------|
  | Red | `4819133` | `test(red): hesap özeti için başarısız test` |
  | Green | `84244c0` | `feat(green): hesap özeti endpoint'i` |
  | Refactor | `9833e73` | `refactor: özet hesaplamasını TransactionService'e taşı` |

---

## 5. BDD Senaryoları
(Feature dosyalarının listesi ve açıklamaları)

Adım tanımları `tr.edu.sakarya.bil002.bdd` paketinde, her feature için ayrı bir sınıfta
(`ParaCekmeAdimlari`, `TransferAdimlari`, `HesapDurumuAdimlari`, `HesapAcmaAdimlari`, `FaizAdimlari`,
`IslemGecmisiAdimlari`). `para_yatirma.feature` örnek sınıf `ParaYatirmaAdimlari`'nı yeniden kullanır.
Aynı adım cümlesi iki sınıfta tanımlanmadı. "Senaryo sayısı" sütunu, Outline örnekleri dahil
çalıştırılan senaryo sayısıdır.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| `para_yatirma.feature` | 7 (2 Outline) | Geçerli tutarlar, limit aşımı/negatif tutar reddi, dondurulmuş hesap | 6 ✔, 1 ✘ `@hata` (0 TL, H-03) |
| `para_cekme.feature` | 9 (2 Outline) | Geçerli çekim, tam bakiye, yetersiz bakiye, günlük limit (STD/PRE), dondurulmuş hesap | 6 ✔, 3 ✘ `@hata` (H-06, H-07, H-05) |
| `transfer.feature` | 7 (1 Outline) | Başarılı/tam bakiye transferi, yetersiz bakiye, kaynak/hedef donmuş, aynı hesap | 5 ✔, 2 ✘ `@hata` (H-09, H-10) |
| `hesap_durumu.feature` | 11 (2 Outline) | §4.2 durum geçiş tablosu | 8 ✔, 3 ✘ `@hata` (H-12 ×2, H-11) |
| `hesap_acma.feature` | 8 (4 Outline) | Geçerli hesap, geçersiz ad/tür, negatif bakiye | 6 ✔, 2 ✘ `@hata` (H-01) |
| `faiz.feature` | 8 (2 Outline) | Tam bölünen faiz, kuruşlu faiz, faiz kaydı, donmuş hesap | 3 ✔, 5 ✘ `@hata` (H-13) |
| `islem_gecmisi.feature` | 3 | Boş geçmiş, sıralama, FAILED kaydı | 2 ✔, 1 ✘ `@hata` (H-04) |
| `ornek_senaryo.feature` (örnek) | 2 | Hocanın örneği | 2 ✔ |
| **Toplam** | **55** | | **38 ✔, 17 ✘** |

Örnek (iş dilinde, kod ayrıntısı içermeyen) senaryo:

```gherkin
@hata
Scenario: Alıcı hesap dondurulmuşsa transfer reddedilmeli
  Given gönderen hesapta 500 TL ve alıcı hesapta 100 TL vardır
  And alıcı hesap dondurulmuştur
  When gönderen hesaptan alıcıya 50 TL transfer edilmeye çalışılır
  Then transfer reddedilmeli
  And iki hesabın bakiyesi değişmemeli
```

---

## 6. Entegrasyon ve API Testleri
(Postman koleksiyonu özeti)

**MockMvc** (`AccountControllerIntegrationTest`, 49 test): Her endpoint için en az bir başarılı ve
bir hatalı istek; HTTP kodu, JSON gövdesi ve §7 hata formatı (`timestamp, status, error, message, path`)
doğrulandı.

**Postman:** [`docs/postman/bankaccount.postman_collection.json`](postman/bankaccount.postman_collection.json)
(37 istek, 7 klasör, her istekte `pm.test`). Hesap numarası `hesapNo` / `hesapNo2` ortam
değişkenleriyle taşınır. Ortam dosyası: `docs/postman/BIL002-Yerel.postman_environment.json`.
Koleksiyon yerel sunucuda Newman ile çalıştırıldı: **51 doğrulamadan 41'i geçti**. Başarısız 10
doğrulamanın tamamı `[HATA]` etiketli isteklerdir. Çıktı: `docs/postman/newman-sonuc.txt`.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-03 | POST | `/api/accounts` (tür GOLD) | 400 | 400 | ✔ |
| API-05 | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✔ |
| API-06 | POST | `/api/accounts` (bakiye −50) | 400 | 201 | ✘ H-01 |
| API-07 | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-08 | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-09 | GET | `/api/accounts/0000000000` | 404 | 200 (boş gövde) | ✘ H-14 |
| API-10 | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| API-11 | POST | `.../deposit` (`{}`) | 400 | 400 | ✔ |
| API-13 | POST | `.../deposit` (0) | 400 | 200 | ✘ H-03 |
| API-14 | POST | `.../deposit` (hesap yok) | 404 | 404 | ✔ |
| API-15 | POST | `.../deposit` (FROZEN) | 409 | 409 | ✔ |
| API-16 | POST | `.../deposit` (10.000,01) | 422 | 422 | ✔ |
| API-17 | POST | `/api/accounts/{no}/withdraw` | 200 | 200 | ✔ |
| API-20 | POST | `.../withdraw` (FROZEN) | 409 | 200 | ✘ H-05 |
| API-21 | POST | `.../withdraw` (yetersiz) | 422 | 422 | ✔ |
| API-22 | POST | `.../withdraw` (5.000,01) | 422 | 422 | ✔ |
| API-23 | POST | `.../withdraw` (tam bakiye) | 200 | 422 | ✘ H-06 |
| API-24 | POST | `/api/accounts/{no}/freeze` | 200 | 200 | ✔ |
| API-26 | POST | `.../freeze` (zaten FROZEN) | 409 | 200 | ✘ H-11 |
| API-27 | POST | `/api/accounts/{no}/unfreeze` | 200 | 200 | ✔ |
| API-28 | POST | `.../unfreeze` (ACTIVE) | 409 | 409 | ✔ |
| API-30 | POST | `/api/accounts/{no}/close` (bakiye 0) | 200 | 200 | ✔ |
| API-31 | POST | `.../close` (zaten kapalı) | 409 | 409 | ✔ |
| API-32 | POST | `.../close` (bakiye 100) | 409 | 200 | ✘ H-12 |
| API-34 | POST | `/api/accounts/{no}/interest` (12.000) | 200, 12.030 | 200, 12.030 | ✔ |
| API-35 | POST | `.../interest` (1.000) | 200, 1.002,50 | 200, 1.002,00 | ✘ H-13 |
| API-36 | POST | `.../interest` (FROZEN) | 409 | 409 | ✔ |
| API-38 | GET | `/api/accounts/{no}/transactions` | 200, azalan sıra | 200 | ✔ |
| API-40 | GET | `.../transactions` (hesap yok) | 404 | 404 | ✔ |
| API-41 | GET | `/api/transactions/{no}` | 200 | 200 | ✔ |
| API-42 | GET | `.../transactions` (reddedilen deneme sonrası) | FAILED kaydı | Kayıt yok | ✘ H-04 |
| API-43 | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| API-44 | POST | `.../transfer` (0 / eksik alan) | 400 | 400 | ✔ |
| API-45 | POST | `.../transfer` (aynı hesap) | 400 | 200 | ✘ H-10 |
| API-46 | POST | `.../transfer` (hesap yok) | 404 | 404 | ✔ |
| API-47 | POST | `.../transfer` (kaynak FROZEN) | 409 | 409 | ✔ |
| API-48 | POST | `.../transfer` (hedef FROZEN) | 409 | 200 | ✘ H-09 |
| API-49 | POST | `.../transfer` (yetersiz) | 422 | 422 | ✔ |

Tablodaki ID'ler hem MockMvc test metotlarının yorumlarında hem de Postman istek adlarında kullanıldı.
Atlanan ID'ler (ör. API-02, API-04, API-12) kodda bulunur, hepsi ✔.

### 6.1 Canlı Servis Kabul ve Keşif Testi

Canlı Servis Rehberi gereği API kabul testi, sunucuda çalışan örneğe
(`https://lab.mykucukkara.com/s/<TOKEN>`) **yalnızca HTTP API üzerinden** uygulandı. Aynı Postman
koleksiyonu, `BIL002-Canli` ortamıyla (`baseUrl` değişkeni) Postman Collection Runner'da çalıştırıldı
(14.12.2026 12:31, 1 iterasyon, süre 10,2 sn). Token içerdiği için canlı ortam dosyası repoya
eklenmedi. Ekran görüntüsünde token maskelendi.

![Postman canlı servis sonucu](img/postman-canli-sonuc.png)

| Ortam | Araç | İstek | Doğrulama | Geçen | Başarısız | Hata (Errors) |
|-------|------|-------|-----------|-------|-----------|---------------|
| Yerel (`localhost:8080`) | Newman | 37 | 51 | 41 | 10 | 0 |
| **Canlı servis** | Postman Runner | 37 | 51 | **41** | **10** | **0** |

Canlı serviste başarısız olan 10 doğrulamanın tamamı `[HATA H-xx]` etiketli isteklerdir ve yereldeki
sonuçla birebir aynıdır: H-01, H-14, H-03, H-06, H-10, H-11, H-05, H-09, H-12, H-04 (ör. `API-32`:
bakiyeli hesabı kapatma 409 yerine **200**; `API-42`: işlem geçmişinde FAILED kaydı yok). Canlı
servisteki kod ile şablondaki kodun aynı olduğu (Canlı Servis Rehberi) bu sonuçla da doğrulandı.

**Yalnızca canlı servis / eşzamanlılık altında bulunan bulgular:**

| Bulgu | Neden yalnızca bu ortamda görüldü |
|-------|-----------------------------------|
| **H-15** (eşzamanlı işlemlerde bakiye kaybı, canlı serviste 55.105 TL) | Tek istekli hiçbir fonksiyonel test (kara kutu, beyaz kutu, BDD, Postman) bu hatayı göremez. Hata yalnızca aynı hesaba aynı anda çok sayıda istek gelince ortaya çıkar. Yük testinde HTTP hata oranı %0 olduğu için hata ancak bakiye tutarlılığı kontrol edilince fark edildi. |
| Transferlerde HTTP 500 (%2,2-2,5) | Karşılıklı transferler eşzamanlı çalıştığında veritabanı deadlock'u oluşuyor. Sıralı testlerde hiç görülmedi. H-15'in bir parçası olarak raporlandı. |

Postman koleksiyonunun kapsadığı 10 hata (H-01, H-03, H-04, H-05, H-06, H-09, H-10, H-11, H-12, H-14) canlı serviste de
aynen yeniden üretildi. Bu hatalar ortama değil, uygulama koduna bağlı. H-02, H-07, H-08 ve H-13 koleksiyonda
ayrı bir istekle yer almadığından canlı serviste ayrıca denenmedi; yerelde JUnit/BDD testleriyle kanıtlandılar.

---

## 7. Performans Testi Sonuçları
(JMeter raporu özeti, grafik)

Yük testi, Canlı Servis Rehberi §4'e uygun olarak **sunucudaki canlı servise**
(`https://lab.mykucukkara.com/s/<TOKEN>`) karşı Apache JMeter 5.6.3 ile yapıldı (14.12.2026, 12:15-12:17).

**Test planı:** [`performans/bankaccount-yuk-testi.jmx`](../performans/bankaccount-yuk-testi.jmx)

| Thread grubu | Kullanıcı | Süre | İşlem |
|--------------|-----------|------|-------|
| setUp | 1 | 1 kez | 100.000 TL bakiyeli iki PREMIUM hesap (A, B) açar |
| Senaryo 1 | 50 | 60 sn | A'ya 10 TL yatırma + A'nın bakiyesini sorgulama |
| Senaryo 2 | 20 | 60 sn | Aynı iki hesap arasında karşılıklı 1 TL transfer (A→B, B→A) |
| tearDown | 1 | 1 kez | **Tutarlılık kontrolü:** A + B = 200.000 + 10 × (başarılı yatırma sayısı) olmalı |

Çalıştırma komutu (Git Bash; `MSYS_NO_PATHCONV=1`, Git Bash'in `/s/...` yolunu Windows yoluna çevirmesini engeller):

```bash
MSYS_NO_PATHCONV=1 jmeter.bat -n -t performans/bankaccount-yuk-testi.jmx \
  -Jprotocol=https -Jhost=lab.mykucukkara.com -Jport=443 -JbasePath=/s/<TOKEN> \
  -Jjmeter.save.saveservice.url=false \
  -l performans/sonuclar/sonuc.csv -e -o performans/sonuclar/html
```

Sonuçlar: `performans/sonuclar/sonuc.csv`, HTML rapor `performans/sonuclar/html/index.html`.
Token'ın public repoya sızmaması için sonuç dosyasında URL kaydı kapatıldı (`saveservice.url=false`).

![JMeter Statistics](img/jmeter-statistics.png)

**JMeter sonuçları (canlı servis):**

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| Para yatırma (10 TL) | 50 | 112,85 | 127 | 206,09 | 0,00 |
| Bakiye sorgulama | 50 | 109,47 | 121 | 207,01 | 0,00 |
| Transfer A → B (1 TL) | 20 | 114,04 | 131 | 80,98 | 2,49 |
| Transfer B → A (1 TL) | 20 | 113,21 | 129 | 81,21 | 2,18 |
| Tutarlılık kontrolü (tearDown) | 1 | 127 | 127 | – | **100** (doğrulama başarısız) |
| **Toplam** | 70 | **111,88** | **125** | **551,56** | **0,66** |

Toplam 34.482 istek. Medyan 106 ms, 95p 136 ms, 99p 171 ms, en yüksek 1.250 ms.

**Bakiye tutarlılığı (tearDown, `jmeter.log`):**

```
TUTARLILIK: A=168716.0 B=100059.0 toplam=268775.0 beklenen=323880 basariliYatirma=12388
```

| Ölçüt | Değer |
|-------|-------|
| Başarılı (200 OK) yatırma sayısı | 12.388 × 10 TL = 123.880 TL |
| Beklenen toplam bakiye (A + B) | 200.000 + 123.880 = **323.880 TL** |
| Gerçekleşen toplam bakiye | **268.775 TL** |
| **Kaybolan para** | **55.105 TL** (başarılı yatırmaların %44'ü bakiyeye yansımadı) |
| HTTP 500 dönen transfer | 227 (121 A→B, 106 B→A) |

**Yorum:**

- **Yanıt süresi / darboğaz:** 70 eşzamanlı kullanıcıda ortalama 112 ms, 90p 125 ms ve 99p 171 ms
  ölçüldü. Süreler kullanıcı sayısına rağmen dar bir aralıkta kaldı (medyan 106 ms). Sunucu saniyede
  ~550 isteği karşıladı. Ağ gecikmesi (~95 ms en düşük süre) toplam sürenin büyük kısmını oluşturuyor.
  Uygulama tarafında belirgin bir **performans darboğazı yok**.
- **Eşzamanlılık hatası (en önemli bulgu):** Para yatırma isteklerinin hata oranı **%0**. HTTP
  açısından her şey başarılı görünüyor, ama 12.388 başarılı yatırmanın yalnızca bir kısmı bakiyeye
  yansıdı ve **55.105 TL kayboldu**. Yalnızca yanıt kodlarına ve hata yüzdesine bakan bir yük testi bu
  hatayı göremezdi. tearDown'daki tutarlılık doğrulaması bu yüzden eklendi → **H-15 (Kritik)**.
- **Transfer hataları:** Karşılıklı transferlerin %2,2-2,5'i **HTTP 500** ("Beklenmeyen bir hata")
  döndü. Yerelde yapılan aynı denemede sunucu logunda `Deadlock detected ... "ACCOUNTS"` görüldü. Ters
  yönlü iki transfer hesapları ters sırayla kilitlediğinde veritabanı birini geri alıyor.
- **Canlı / yerel karşılaştırması:** Aynı senaryo önce yerelde bir Python betiğiyle denenmişti
  (`performans/sonuclar/on-olcum-python.txt`: ort. 84,6 ms, 90p 171,9 ms, 825,8 istek/sn, 149.830 TL
  kayıp, transferlerde %8,25 hata). Canlı serviste ağ gecikmesi nedeniyle throughput daha düşük,
  ama **aynı hata türleri birebir tekrarlandı**. Hata ortama değil, uygulama koduna (kilitsiz
  oku-değiştir-yaz) bağlı.
- Aynı sorun servis katmanında JUnit ile de kanıtlandı (`EszamanlilikTest`): 50 eşzamanlı 10 TL
  yatırmanın 50'si de başarılı dönmesine rağmen bakiye 500 yerine 70-90 TL oldu.

---

## 8. CI/CD Pipeline
(GitHub Actions ekran görüntüsü)

`.github/workflows/ci.yml` değiştirilmedi. Pipeline sırası: Checkstyle → derleme →
`mvn test -DexcludedGroups=hata` (zorunlu) → `mvn test -Dgroups=hata` (kırmızı olması beklenir) →
JaCoCo raporu.

Yerelde doğrulanan beklenen sonuç:

| Adım | Sonuç |
|------|-------|
| Checkstyle | 0 ihlal |
| Testleri çalıştır (`hata` hariç) | 169 / 169 geçti → **yeşil** |
| Bulunan hata testleri (@hata) Summary | Toplam **61**, hatayı yakalayan (kırmızı) **61**, geçen **0** |

GitHub Actions sonucu (çalışma #2, commit `7d6f40a`): pipeline **yeşil**, süre 1 dk 3 sn.
Summary sayfasındaki özet: **Toplam 61, hatayı yakalayan (kırmızı) 61, geçen 0.**

Summary'deki "Annotations: 1 error — Process completed with exit code 1" uyarısı, `@hata` testlerinin
çalıştığı adımdan gelir. Bu adımın kırmızı olması beklenir (61 test kasıtlı hataları yakaladığı için
başarısız olur). `ci.yml` bu adımı `continue-on-error: true` ile çalıştırdığından pipeline'ın genel
sonucu yeşil kalır.

![CI pipeline](img/ci-pipeline.png)
![@hata özeti](img/ci-hata-ozeti.png)

---

## 9. Bulunan Hatalar

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------------------|---------------|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | EP, BDD, API | Yüksek |
| H-02 | Hesap numarası benzersizliği garanti edilmiyor (kontrol ve DB kısıtı yok) | Beyaz kutu, statik analiz | Yüksek |
| H-03 | 0 TL para yatırma kabul ediliyor | BVA, EP, BDD, API | Orta |
| H-04 | Reddedilen yatırma/çekme denemeleri için FAILED kaydı oluşturulmuyor | EP, BDD, API | Düşük |
| H-05 | FROZEN/CLOSED hesaptan para çekilebiliyor (durum kontrolü yok) | EP, durum geçişi, BDD, API | Yüksek |
| H-06 | Bakiyenin tamamı çekilemiyor | BVA, BDD, API | Orta |
| H-07 | PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor | BVA, BDD | Orta |
| H-08 | Günlük çekim limitinde önceki günlerin çekimleri de sayılıyor | Beyaz kutu | Yüksek |
| H-09 | FROZEN/CLOSED **hedef** hesaba transfer yapılabiliyor | Karar tablosu, beyaz kutu, BDD, API | Kritik |
| H-10 | Bir hesaptan aynı hesaba transfer kabul ediliyor | Karar tablosu, BDD, API | Orta |
| H-11 | Zaten FROZEN olan hesap tekrar dondurulabiliyor | Durum geçişi, BDD, API | Orta |
| H-12 | Bakiyesi olan hesap kapatılabiliyor | Durum geçişi, BDD, API | Kritik |
| H-13 | Aylık faiz yanlış: kuruşlar atılıyor, tam sayı bölmesi yapılıyor | Beyaz kutu, BDD, API | Kritik |
| H-14 | Olmayan hesap sorgusunda 404 yerine 200 dönüyor | API | Orta |
| H-15 | Eşzamanlı işlemlerde bakiye kayboluyor/yaratılıyor | Performans (yük testi), eşzamanlılık testi | Kritik |

### Hata ayrıntıları

**H-01 — Negatif başlangıç bakiyesi kabul ediliyor**
- **İhlal edilen gereksinim:** R-1.4, §7 (negatif başlangıç bakiyesi → 400)
- **Yeniden üretme:** `POST /api/accounts` `{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-50}`
- **Beklenen / Gerçekleşen:** 400 Bad Request, hesap açılmaz / 201 Created, bakiyesi −50 TL olan ACTIVE hesap
- **Yakalayan test:** `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli`, `AccountServiceWhiteBoxTest.createAccount_negatifBakiye_reddedilmeli`, `AccountControllerIntegrationTest.createAccount_negatifBaslangicBakiyesi_400Donmeli`, `hesap_acma.feature` → "Negatif başlangıç bakiyesi reddedilmeli"

**H-02 — Hesap numarası benzersizliği garanti edilmiyor**
- **İhlal edilen gereksinim:** R-1.5, §2.1 ("sistem genelinde benzersiz")
- **Yeniden üretme:** `generateAccountNumber()` rastgele sayı üretir, var olup olmadığını kontrol etmez. `accountNumber` sütununda `unique` kısıtı yoktur. Testte `Random` sabit değer üretecek şekilde değiştirilip iki hesap açıldı.
- **Beklenen / Gerçekleşen:** İki hesap farklı numara almalı / İki hesap da `1000000005` numarasını aldı (para yanlış hesaba gidebilir)
- **Yakalayan test:** `AccountServiceWhiteBoxTest.createAccount_ayniNumaraUretilirse_benzersizlikKorunmali`

**H-03 — 0 TL yatırma kabul ediliyor**
- **İhlal edilen gereksinim:** R-2.2 (`amount <= 0`, 0 dahil, reddedilir)
- **Yeniden üretme:** ACTIVE hesap aç → `POST .../deposit` `{"amount":0}`
- **Beklenen / Gerçekleşen:** 400 / 200, ayrıca tutarı 0 olan DEPOSIT/SUCCESS kaydı oluşuyor
- **Yakalayan test:** `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri`, `...deposit_sifirMiktar_reddedilmeli`, `AccountServiceWhiteBoxTest.deposit_sifirTutar_reddedilmeli`, `AccountControllerIntegrationTest.deposit_sifirTutar_400Donmeli`, `para_yatirma.feature` → "Sıfır TL yatırma reddedilmeli"

**H-04 — FAILED işlem kaydı hiç oluşturulmuyor**
- **İhlal edilen gereksinim:** R-2.7, R-3.8, §6
- **Yeniden üretme:** Bakiyesi 100 olan hesaptan 100,01 çekmeyi dene (422) → `GET .../transactions`
- **Beklenen / Gerçekleşen:** WITHDRAWAL/FAILED kaydı, `balanceAfter` = 100 / Boş liste
- **Yakalayan test:** `AccountServiceBlackBoxTest.deposit_reddedilenDeneme_failedKaydiOlusmali`, `...withdraw_reddedilenDeneme_failedKaydiOlusmali`, `AccountControllerIntegrationTest.transactions_reddedilenDeneme_failedKaydiDonmeli`, `islem_gecmisi.feature` → "Reddedilen yatırma denemesi FAILED olarak kaydedilmeli"

**H-05 — FROZEN/CLOSED hesaptan para çekilebiliyor**
- **İhlal edilen gereksinim:** R-3.3, §4.3
- **Yeniden üretme:** 1.000 TL'li hesap aç → `freeze` → `POST .../withdraw` `{"amount":100}`
- **Beklenen / Gerçekleşen:** 409 Conflict, bakiye 1.000 / 200 OK, bakiye 900. CLOSED hesapta 409 yerine 422 dönüyor. Bakiyeli kapatılmış bir hesaptan ise (H-12 ile birlikte) para çekilebiliyor.
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`, `...withdraw_kapaliHesap_reddedilmeli`, `AccountServiceWhiteBoxTest.withdraw_aktifOlmayanHesap_reddedilmeli`, `AccountControllerIntegrationTest.withdraw_dondurulmusHesap_409Donmeli`, `para_cekme.feature` → "Dondurulmuş hesaptan çekim reddedilmeli"

**H-06 — Bakiyenin tamamı çekilemiyor**
- **İhlal edilen gereksinim:** R-3.4 ("Bakiyenin tamamı çekilebilir")
- **Yeniden üretme:** 1.000 TL'li STANDARD hesap → `POST .../withdraw` `{"amount":1000}`
- **Beklenen / Gerçekleşen:** 200, bakiye 0 / 422 "Yetersiz bakiye" (kodda `amount >= balance`)
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`, `AccountServiceWhiteBoxTest.withdraw_tamBakiye_basarili`, `AccountControllerIntegrationTest.withdraw_tumBakiye_200Donmeli`, `para_cekme.feature` → "Bakiyenin tamamı çekilebilmeli"

**H-07 — PREMIUM günlük limit sınırı hatalı**
- **İhlal edilen gereksinim:** §3 ("toplam tam 20.000,00 TL çekilebilir"), R-3.5
- **Yeniden üretme:** 50.000 TL'li PREMIUM hesap → 20.000 çek (veya 10.000 + 10.000)
- **Beklenen / Gerçekleşen:** Kabul / 422 "Günlük çekim limiti aşıldı" (PREMIUM'da `>=`, STANDARD'da doğru biçimde `>` kullanılmış)
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimit_20000TL_tekSeferde_gecerli`, `...withdraw_premiumGunlukToplam_20000TL_gecerli`, `para_cekme.feature` → "PREMIUM hesaptan tam günlük limit kadar çekilebilmeli"

**H-08 — Günlük limit tüm zamanların çekimlerini topluyor**
- **İhlal edilen gereksinim:** §3 ("yalnızca o gün yapılmış başarılı WITHDRAWAL işlemleri toplanır… Önceki günlerin çekimleri dahil edilmez"), G-6
- **Yeniden üretme:** STANDARD hesapta dün 5.000 TL çekilmiş olsun → bugün 1.000 TL çek
- **Beklenen / Gerçekleşen:** Kabul / 422. Hesaptan ömür boyu toplam 5.000 TL'den fazla çekilemiyor.
- **Yakalayan test:** `AccountServiceWhiteBoxTest.withdraw_dunkuCekimler_bugunkuLimiteSayilmamali`

**H-09 — Hedef hesabın durumu kontrol edilmiyor**
- **İhlal edilen gereksinim:** R-4.3 ("Her iki hesap da ACTIVE olmalıdır"), §4.3 (transfer alma)
- **Yeniden üretme:** A (500, ACTIVE), B (100) → B'yi dondur veya kapat → A→B 50 TL transfer
- **Beklenen / Gerçekleşen:** 409, bakiyeler değişmez / 200, A=450, B=150. Para kapalı bir hesaba gidip erişilemez hale gelebiliyor.
- **Yakalayan test:** `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`, `...transfer_hedefKapali_reddedilmeli`, `AccountServiceWhiteBoxTest.transfer_hedefAktifDegil_reddedilmeli`, `AccountControllerIntegrationTest.transfer_hedefDondurulmus_409Donmeli`, `transfer.feature` → "Alıcı hesap dondurulmuşsa transfer reddedilmeli"

**H-10 — Aynı hesaba transfer kabul ediliyor**
- **İhlal edilen gereksinim:** R-4.4, §7 (aynı hesaba transfer → 400)
- **Yeniden üretme:** `POST /api/transactions/transfer` `{"fromAccount":X,"toAccount":X,"amount":10}`
- **Beklenen / Gerçekleşen:** 400 / 200 "Transfer başarılı", hesapta 2 adet sahte TRANSFER/SUCCESS kaydı oluşuyor
- **Yakalayan test:** `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`, `AccountServiceWhiteBoxTest.transfer_ayniHesap_reddedilmeli`, `AccountControllerIntegrationTest.transfer_ayniHesap_400Donmeli`, `transfer.feature` → "Aynı hesaba transfer reddedilmeli"

**H-11 — FROZEN hesap tekrar dondurulabiliyor**
- **İhlal edilen gereksinim:** R-5.1, §4.2 (FROZEN + freeze → Reddedilir)
- **Yeniden üretme:** Hesap aç → `freeze` → `freeze`
- **Beklenen / Gerçekleşen:** 409 / 200
- **Yakalayan test:** `AccountServiceBlackBoxTest.hesap_dondurulmusHesapTekrarDondurma_reddedilmeli`, `AccountServiceWhiteBoxTest.freezeAccount_zatenDonduruldu_reddedilmeli`, `AccountControllerIntegrationTest.freeze_zatenDonmus_409Donmeli`, `hesap_durumu.feature` (kasıtlı hatalar Outline'ı)

**H-12 — Bakiyesi olan hesap kapatılabiliyor**
- **İhlal edilen gereksinim:** R-7.2 ("müşterinin parası kaybolmamalıdır"), §4.2, §7 (bakiyesi olan hesabı kapatma → 409)
- **Yeniden üretme:** 500 TL'li hesap aç (ACTIVE veya FROZEN) → `close`
- **Beklenen / Gerçekleşen:** 409, durum aynı kalır / 200, hesap 500 TL ile CLOSED oluyor. Para kilitleniyor.
- **Yakalayan test:** `AccountServiceBlackBoxTest.hesap_aktifBakiyeliHesapKapatma_reddedilmeli`, `...hesap_dondurulmusBakiyeliHesapKapatma_reddedilmeli`, `AccountServiceWhiteBoxTest.closeAccount_bakiyeVarken_reddedilmeli`, `AccountControllerIntegrationTest.close_bakiyeVarken_409Donmeli`, `hesap_durumu.feature`

**H-13 — Aylık faiz yanlış hesaplanıyor**
- **İhlal edilen gereksinim:** R-8.3 (kuruşa, yarım yukarı yuvarlama), R-8.5 (`amount` = faiz tutarı), §5.8 örnek tablosu
- **Yeniden üretme:** 1.000 TL'li STANDARD hesap → `POST .../interest`
- **Beklenen / Gerçekleşen:**

  | Hesap | Bakiye | Beklenen faiz → yeni bakiye | Gerçekleşen |
  |-------|-------:|-----------------------------|-------------|
  | STANDARD | 1.000,00 | 2,50 → 1.002,50 | 2 → 1.002,00 |
  | PREMIUM | 1.000,00 | 4,17 → 1.004,17 | 4 → 1.004,00 |
  | PREMIUM | 2.500,50 | 10,42 → 2.510,92 | 10 → 2.510,50 |
  | STANDARD | 10,00 | 0,03 → 10,03 | 0 → 10,00 |
  | STANDARD | 12.000,00 | 30,00 → 12.030,00 | 30 → 12.030,00 ✔ (tam bölündüğü için hata görünmüyor) |

  Neden: `balance.longValue() * oran / 100 / 12` ifadesi kuruşları atıyor ve tam sayı bölmesi yapıyor.
- **Yakalayan test:** `AccountServiceWhiteBoxTest.calculateInterest_standartHesap_dogruFaiz`, `..._premiumHesap_dogruFaiz`, `..._premiumOndalikBakiye_dogruFaiz`, `..._yarimYukariYuvarlama`, `..._faizIslemKaydiTutariFaizTutariOlmali`, `AccountControllerIntegrationTest.interest_standart1000_2_50Faiz`, `faiz.feature` → "Kuruşlu faiz tutarları doğru hesaplanmalı"

**H-14 — Olmayan hesap sorgusunda 404 dönmüyor**
- **İhlal edilen gereksinim:** R-10.2
- **Yeniden üretme:** `GET /api/accounts/0000000000`
- **Beklenen / Gerçekleşen:** 404 Not Found + §7 hata gövdesi / 200 OK, boş gövde
- **Yakalayan test:** `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli`, Postman "API-09"

**H-15 — Eşzamanlı işlemlerde bakiye tutarsızlığı (kaybolan güncelleme)**
- **İhlal edilen gereksinim:** R-2.5 (yeni bakiye = eski + amount), R-4.6, G-4, G-5 (atomiklik)
- **Yeniden üretme:** Bakiyesi 0 olan hesaba aynı anda 50 istekle 10'ar TL yatır
- **Beklenen / Gerçekleşen:** Bakiye 500 TL / 50 isteğin hepsi 200 dönüyor ama bakiye 70-90 TL. **Canlı serviste JMeter ile:** 12.388 başarılı yatırmaya rağmen 55.105 TL kayboldu (yerel ön ölçümde 149.830 TL). Karşılıklı transferlerde %8 oranında 500 (deadlock) ve toplam bakiyede artış görüldü.
- **Yakalayan test:** `EszamanlilikTest.esZamanliYatirma_bakiyeTutarliOlmali`, `EszamanlilikTest.esZamanliTransfer_toplamBakiyeKorunmali`, JMeter planındaki tearDown tutarlılık doğrulaması

---

## 10. Sonuç ve Değerlendirme

**Hangi teknik hangi tür hatayı buldu?**

| Teknik | Bulduğu hatalar | Yorum |
|--------|-----------------|-------|
| Sınır değer analizi | H-03, H-06, H-07 | "Off-by-one" türü karşılaştırma hatalarını (`<` / `<=`, `>` / `>=`) yalnızca sınırın tam üstü test edilince görür. H-07'de STANDARD sınırı doğru, PREMIUM sınırı yanlış: her tür için ayrı sınır testi gerekti. |
| Denklik sınıfı | H-01, H-04, H-05 | Geçersiz sınıfların (negatif bakiye, donmuş hesap) sistematik denenmesi. |
| Karar tablosu | H-09, H-10 | Kaynak/hedef durumu × aynı hesap kombinasyonları. Yalnızca "kaynak donmuş" denenseydi H-09 kaçardı. |
| Durum geçiş testi | H-11, H-12 | §4.2'nin geçersiz geçiş satırları. Yalnızca "mutlu yol" test edilseydi ikisi de kaçardı. |
| Beyaz kutu | **H-02, H-08** (yalnızca bu teknikle), H-13 | Zamana ve rastgeleliğe bağlı kurallar kara kutu ile pratikte test edilemez. Veriyi ve `Random`'ı kontrol etmek kod bilgisi gerektirdi. Faiz hatasının nedeni (`longValue`) kod okunarak anlaşıldı. |
| API / entegrasyon | **H-14** (yalnızca bu teknikle) | Servis katmanı doğru istisnayı fırlattığı halde controller yanlış HTTP kodu dönüyor. Servis testleri bunu göremez. |
| Performans / eşzamanlılık | **H-15** (yalnızca bu teknikle) | Tek istekli hiçbir test bu hatayı göremez. Ayrıca yük testinde hata oranı %0 iken para kayboluyordu: yalnızca yanıt kodlarına bakmak yanıltıcı. |
| BDD | (tekrar doğrulama) | Yeni hata bulmadı, ama bulunan hataları iş diliyle belgeledi. |
| Statik analiz | (tümüne ipucu) | Checkstyle 0 ihlal verdi, biçim kontrolü hata bulmaz. Elle kod incelemesi ise neredeyse tüm hataların yerini gösterdi (ör. kullanılmayan `target` parametresi → H-09). |

**Yalnızca belirli bir teknikle bulunabilen hatalar:** H-02 ve H-08 (beyaz kutu), H-14 (API
katmanı), H-15 (eşzamanlılık / yük testi). H-15 canlı serviste gerçek HTTP ve gerçek yük altında
JMeter ile de kanıtlandı (55.105 TL kayıp). Postman'in kapsadığı 10 hata da canlı serviste aynen tekrarlandı.

**Gözlemler:**
- Bazı örnekler hatayı gizliyor: 12.000 TL'nin faizi tam bölündüğü için doğru çıkıyor. Gereksinimdeki
  örneklerin hepsini (özellikle kuruşlu olanları) denemek gerekiyor.
- Birden fazla hata birleşince etki büyüyor: H-12 (bakiyeli hesabı kapatma) ve H-05 (kapalı hesaptan
  çekim) birlikte, kapalı bir hesaptan para çekilebilmesine yol açıyor.

**Projeye yeniden başlasaydım:**
- Eşzamanlılık testini en başta yapardım. En kritik hata (H-15) fonksiyonel testlerin hepsi
  "yeşil" görünürken ortaya çıktı.
- Her limit için sınır testini hesap türü başına ayrı yazardım (H-07 örneği).
- Kara kutu tablolarını kodu okumadan önce, kod incelemesini ise kara kutu testlerinden sonra
  yapardım. Böylece iki teknik birbirinin bulgularını doğrular.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

> Repo: https://github.com/shisez/bil002-selenium-24010903142 · Ayrıntılı gereksinimler: Kısım 2 — Selenium + Cucumber

### K2.1 Seçilen Uygulama

- **Site / uygulama:** https://www.saucedemo.com (Swag Labs demo mağazası)
- **Neden seçildi:** Sauce Labs'in UI otomasyonu için yayımladığı, herkese açık ve kararlı bir site.
  CAPTCHA, SMS/2FA veya gerçek ödeme adımı yok. Yalnızca sitenin verdiği demo hesaplar kullanıldı
  (`standard_user`, `locked_out_user`, şifre `secret_sauce`). Tek sitede giriş → ürün listesi → sepet →
  ödeme akışı uçtan uca (E2E) test edilebiliyor. Hem pozitif hem negatif senaryo (hatalı giriş,
  eksik form) üretilebiliyor.
- **Test edilen akışlar (en az 2):** 4 sayfa/işlev: (1) giriş ve oturum kapatma, (2) ürün listeleme ve
  sıralama, (3) sepete ekleme/çıkarma, (4) ödeme (teslimat formu, sipariş özeti, sipariş tamamlama).
- **Teknolojiler:** Java 17, Maven, Selenium WebDriver 4.27.0 (sürücü Selenium Manager ile), Cucumber-JVM
  7.18.1, JUnit 5 Platform (`@Suite` koşucu), Google Chrome. Varsayılan headless, görünür mod için
  `-Dheadless=false`.

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|----------------|-----------------|-------------------|---------------|
| `giris.feature` | 6 | 2 P / 4 N | Evet (4 örnek) | Başarılı giriş (başlık + URL); kilitli kullanıcı, yanlış şifre, boş kullanıcı adı ve boş şifre için hata mesajı; oturum kapatma |
| `urunler.feature` | 5 | 5 P | Evet (4 örnek) | 6 ürün listelenir; A→Z, Z→A, fiyat artan/azalan sıralamada ilk ürün ve **tüm listenin** düzeni doğrulanır |
| `sepet.feature` | 3 | 3 P | Hayır | Tek ve çoklu ürün ekleme (sepet rozeti + sepet sayfası), sepetten ürün çıkarma |
| `odeme.feature` | 5 | 2 P / 3 N | Evet (3 örnek) | Sipariş tamamlama ("Thank you for your order!"), iki ürünün ara toplamı 39,98 $; ad / soyad / posta kodu eksikken form hatası |
| **Toplam** | **19** | **12 P / 7 N** | **3 Outline (11 örnek)** | |

Her senaryo en az bir doğrulama içerir (sayfa başlığı, URL, hata/onay metni, sepet sayısı, liste
düzeni, ara toplam). Senaryolar iş diliyle yazıldı, kod ayrıntısı adım tanımlarındadır. Örnek:

```gherkin
Scenario Outline: Eksik teslimat bilgisiyle devam edilemez
  Given "Sauce Labs Bolt T-Shirt" sepete eklenir
  And sepete gidilir
  And ödemeye geçilir
  When teslimat bilgileri ad "<ad>", soyad "<soyad>", posta kodu "<posta>" olarak girilir
  Then ödeme formunda "<mesaj>" hatası görüntülenmeli
```

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| `BasePage` | Ortak temel sınıf: `WebDriverWait` (10 sn), `gorunur` / `tiklanabilir` / `yaz` / `metin` yardımcıları, sayfa başlığını bekleme, "$29.99" tutar ayrıştırma |
| `LoginPage` | Giriş sayfası: kullanıcı adı, şifre, Login butonu, hata mesajı (`[data-test='error']`) |
| `InventoryPage` | Ürünler sayfası: ürün adları ve fiyatları, sıralama menüsü, "Add to cart", sepet rozeti, sepet bağlantısı, yan menü ve Logout |
| `CartPage` | Sepet sayfası: sepetteki ürünler, ürün çıkarma, Checkout |
| `CheckoutInfoPage` | Ödeme adım 1: ad, soyad, posta kodu alanları, Continue, form hata mesajı |
| `CheckoutOverviewPage` | Ödeme adım 2: sipariş özeti, ara toplam (Item total), Finish |
| `CheckoutCompletePage` | Sipariş tamamlandı sayfası: onay mesajı |

Destek sınıfları: `DriverFactory` (Chrome seçenekleri, headless, tarayıcı açma/kapama), `Hooks`
(`@Before` / `@After`, başarısız senaryoda ekran görüntüsü), `CucumberTestRunner`
(`@Suite` + `@SelectClasspathResource("features")`).

**Adım tanımlarında çıplak locator yoktur.** Tüm `By` tanımları page sınıflarında `private static final`
alanlardır. Adım sınıfları (`GirisAdimlari`, `UrunAdimlari`, `SepetAdimlari`, `OdemeAdimlari`) yalnızca page
metotlarını çağırır. Bu, `stepdefs` paketinde `findElement` / `By.` aranarak doğrulandı.

### K2.4 Bekleme (Wait) Stratejisi

Tüm etkileşimler `BasePage` içindeki tek bir `WebDriverWait` (10 sn) ile yapılır. Projede
**`Thread.sleep` kullanılmadı**. Bekleme noktaları:

| Nerede | Kullanılan `ExpectedConditions` |
|--------|---------------------------------|
| Her sayfa geçişi (`yuklenmesiniBekle()`) | `textToBe(.title, "Products" / "Your Cart" / "Checkout: …")` |
| Tıklamalar | `elementToBeClickable` |
| Metin yazma / okuma | `visibilityOfElementLocated` |
| Ürün listesi okuma | `visibilityOfAllElementsLocatedBy` |
| Sıralama seçimi | `attributeToBe(select, "value", seçenek)` |
| Sepete ekleme | Buton metninin `textToBe(…, "Remove")` olması |
| Sepet rozeti | `textToBe(rozet, n)`; 0 ürün için `invisibilityOfElementLocated` |
| Yan menü (Logout) | `attributeToBe(.bm-menu-wrap, "aria-hidden", "false")`: açılma animasyonu bitene kadar |
| Sepetten çıkarma | `invisibilityOfElementLocated(Remove butonu)` |

### K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|-------|-------|
| Chrome, demo şifre `secret_sauce` için "parolanız bir veri ihlalinde görüldü" penceresi açabiliyor ve tıklamaları engelliyor | `ChromeOptions` tercihleri: `credentials_enable_service=false`, `profile.password_manager_enabled=false`, `profile.password_manager_leak_detection=false` |
| Yan menü kayarak açılıyor; animasyon bitmeden Logout'a tıklanınca tıklama boşa gidiyor (zamanlama) | Önce menü panelinin `aria-hidden="false"` olması, sonra Logout'un tıklanabilir olması bekleniyor |
| Ürün butonlarının id'leri ürün adından türetiliyor (`add-to-cart-sauce-labs-backpack`); her ürün için ayrı locator kırılgan olurdu | Ürün adı metnine göre (`normalize-space()`) ürün kartı bulunup içindeki butona gidiliyor; ürün adı Gherkin'den parametre olarak geliyor |
| Sepet rozeti React ile güncelleniyor (dinamik içerik); hemen okununca eski değer gelebiliyor, sepet boşken rozet hiç yok | `sepetSayisi(beklenen)`: rozetin beklenen değere gelmesi (`textToBe`) veya kaybolması (`invisibility`) bekleniyor; süre dolarsa gerçek değer okunup assertion karar veriyor |
| Sıralama sonrası liste yeniden çiziliyor | Seçimin uygulandığı (`value`) beklenip liste `visibilityOfAllElementsLocatedBy` ile okunuyor |
| Konsolda `WARNING: Unable to find CDP implementation matching 159` | Chrome 159, Selenium 4.27'nin DevTools (CDP) modüllerinden daha yeni. Testler DevTools kullanmadığı için sonucu etkilemiyor, uyarı olarak bırakıldı |
| Windows konsolunda Türkçe karakterler bozuk görünüyor (`kullanÄ±cÄ±`) | Konsol kod sayfası kaynaklı. Kaynaklar UTF-8 (`project.build.sourceEncoding`), HTML raporda metinler doğru |
| GitHub Actions'ta ekran yok | Headless Chrome (`--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`), `-Dheadless` parametresiyle açılıp kapanabiliyor |

### K2.6 Çalıştırma Sonucu

`mvn test -Dheadless=false` (Windows 11, Google Chrome 159, OpenJDK 17.0.21):

```
[INFO] Tests run: 19, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 58.26 s -- in tr.edu.sakarya.bil002.ui.runner.CucumberTestRunner
[INFO] BUILD SUCCESS
[INFO] Total time:  01:18 min
```

Cucumber HTML raporu (`target/cucumber-report.html`): **19 senaryo, %100 geçti, 57 sn.**

![Cucumber HTML raporu](img/k2-cucumber-rapor.png)

GitHub Actions ("UI Testleri (Selenium + Cucumber)" #1, commit `d2973b9`): headless Chrome ile **yeşil**, 44 sn.
Cucumber raporu ve varsa ekran görüntüleri çalışmanın Artifacts bölümüne yüklenir.

![GitHub Actions UI testleri](img/k2-actions.png)
