# Adım tanımları: tr.edu.sakarya.bil002.bdd.ParaCekmeAdimlari
Feature: Para Çekme Kuralları
  Müşteri bakiyesi ve günlük limiti dahilinde para çekebilir.

  Scenario: Geçerli tutarda para çekme
    Given STANDARD tipinde ve 1000 TL bakiyeli çekim hesabı vardır
    When çekim hesabından 300 TL çekilir
    Then çekim hesabı bakiyesi 700 TL olmalı

  @hata
  Scenario: Bakiyenin tamamı çekilebilmeli
    Given STANDARD tipinde ve 1000 TL bakiyeli çekim hesabı vardır
    When çekim hesabından 1000 TL çekilir
    Then çekim hesabı bakiyesi 0 TL olmalı

  Scenario: Bakiyeden fazla çekim reddedilir
    Given STANDARD tipinde ve 500 TL bakiyeli çekim hesabı vardır
    When çekim hesabından 501 TL çekilmeye çalışılır
    Then çekim işlemi reddedilmeli
    And çekim hesabı bakiyesi değişmemeli

  Scenario Outline: Günlük limiti aşan çekimler reddedilir
    Given <tur> tipinde ve <bakiye> TL bakiyeli çekim hesabı vardır
    When çekim hesabından <tutar> TL çekilmeye çalışılır
    Then çekim işlemi reddedilmeli
    And çekim hesabı bakiyesi değişmemeli

    Examples:
      | tur      | bakiye | tutar |
      | STANDARD | 20000  | 5001  |
      | PREMIUM  | 50000  | 20001 |

  Scenario Outline: Limit içindeki çekimler gerçekleşir
    Given <tur> tipinde ve <bakiye> TL bakiyeli çekim hesabı vardır
    When çekim hesabından <tutar> TL çekilir
    Then çekim hesabı bakiyesi <kalan> TL olmalı

    Examples:
      | tur      | bakiye | tutar | kalan |
      | STANDARD | 20000  | 5000  | 15000 |
      | PREMIUM  | 50000  | 5001  | 44999 |

  @hata
  Scenario: PREMIUM hesaptan tam günlük limit kadar çekilebilmeli
    Given PREMIUM tipinde ve 50000 TL bakiyeli çekim hesabı vardır
    When çekim hesabından 20000 TL çekilir
    Then çekim hesabı bakiyesi 30000 TL olmalı

  @hata
  Scenario: Dondurulmuş hesaptan çekim reddedilmeli
    Given STANDARD tipinde ve 1000 TL bakiyeli çekim hesabı vardır
    And çekim hesabı dondurulmuştur
    When çekim hesabından 100 TL çekilmeye çalışılır
    Then çekim işlemi reddedilmeli
    And çekim hesabı bakiyesi değişmemeli
