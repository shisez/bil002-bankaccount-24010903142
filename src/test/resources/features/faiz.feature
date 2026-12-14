# Adım tanımları: tr.edu.sakarya.bil002.bdd.FaizAdimlari
Feature: Aylık Faiz Hesaplama
  Aylık faiz = bakiye x yıllık oran / 12; kuruşa yarım yukarı yuvarlanır. STANDARD %3, PREMIUM %5.

  Scenario Outline: Tam bölünen bakiyelerde faiz doğru eklenir
    Given <tur> tipinde ve <bakiye> TL bakiyeli faiz hesabı vardır
    When aylık faiz uygulanır
    Then faiz hesabı bakiyesi <yeni> TL olmalı

    Examples:
      | tur      | bakiye | yeni  |
      | STANDARD | 12000  | 12030 |
      | STANDARD | 0      | 0     |

  @hata
  Scenario Outline: Kuruşlu faiz tutarları doğru hesaplanmalı
    Given <tur> tipinde ve <bakiye> TL bakiyeli faiz hesabı vardır
    When aylık faiz uygulanır
    Then faiz hesabı bakiyesi <yeni> TL olmalı

    Examples:
      | tur      | bakiye | yeni    |
      | STANDARD | 1000   | 1002.5  |
      | PREMIUM  | 1000   | 1004.17 |
      | PREMIUM  | 2500.5 | 2510.92 |
      | STANDARD | 10     | 10.03   |

  @hata
  Scenario: Faiz işlem kaydındaki tutar faiz miktarı olmalı
    Given STANDARD tipinde ve 1000 TL bakiyeli faiz hesabı vardır
    When aylık faiz uygulanır
    Then faiz kaydının tutarı 2.5 TL olmalı

  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given STANDARD tipinde ve 1000 TL bakiyeli faiz hesabı vardır
    And faiz hesabı dondurulmuştur
    When aylık faiz uygulanmaya çalışılır
    Then faiz işlemi reddedilmeli
    And faiz hesabı bakiyesi 1000 TL olmalı
