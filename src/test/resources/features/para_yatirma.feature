# Adım tanımları: tr.edu.sakarya.bil002.bdd.ParaYatirmaAdimlari (örnek sınıf yeniden kullanılır)
Feature: Para Yatırma Kuralları
  Müşteri aktif hesabına para yatırabilir; limiti aşan ve geçersiz tutarlar reddedilir.

  Scenario Outline: Geçerli tutarlar hesaba yatırılır
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba <tutar> TL yatırılır
    Then bakiye <beklenen> TL olmalı
    And işlem geçmişinde DEPOSIT kaydı bulunmalı

    Examples:
      | tutar | beklenen |
      | 1     | 1001     |
      | 500   | 1500     |
      | 10000 | 11000    |

  Scenario Outline: Limiti aşan veya negatif tutarlar reddedilir
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba <tutar> TL yatırılmaya çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli

    Examples:
      | tutar |
      | 10001 |
      | -5    |

  @hata
  Scenario: Sıfır TL yatırma reddedilmeli
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba 0 TL yatırılmaya çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli

  Scenario: Dondurulmuş hesaba para yatırılamaz
    Given dondurulmuş bir hesap mevcut
    When hesaba 50 TL yatırılmaya çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli
