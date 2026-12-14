# Adım tanımları: tr.edu.sakarya.bil002.bdd.HesapDurumuAdimlari
# Durum geçiş tablosu (GEREKSINIMLER §4.2) senaryolarla sınanır.
Feature: Hesap Durumu Geçişleri
  Hesap ACTIVE, FROZEN ve CLOSED durumları arasında yalnızca izin verilen geçişleri yapar.

  Scenario Outline: İzin verilen ve doğru reddedilen geçişler
    Given durum hesabı <baslangic> durumunda ve <bakiye> TL bakiyelidir
    When durum hesabına <olay> olayı uygulanır
    Then durum olayı <sonuc>
    And durum hesabının durumu <yeni> olmalı

    Examples:
      | baslangic | bakiye | olay     | sonuc          | yeni   |
      | ACTIVE    | 0      | freeze   | kabul edilmeli | FROZEN |
      | ACTIVE    | 100    | unfreeze | reddedilmeli   | ACTIVE |
      | ACTIVE    | 0      | close    | kabul edilmeli | CLOSED |
      | FROZEN    | 100    | unfreeze | kabul edilmeli | ACTIVE |
      | FROZEN    | 0      | close    | kabul edilmeli | CLOSED |
      | CLOSED    | 0      | freeze   | reddedilmeli   | CLOSED |
      | CLOSED    | 0      | unfreeze | reddedilmeli   | CLOSED |
      | CLOSED    | 0      | close    | reddedilmeli   | CLOSED |

  @hata
  Scenario Outline: Gereksinime aykırı kabul edilen geçişler (kasıtlı hatalar)
    Given durum hesabı <baslangic> durumunda ve <bakiye> TL bakiyelidir
    When durum hesabına <olay> olayı uygulanır
    Then durum olayı <sonuc>
    And durum hesabının durumu <yeni> olmalı

    Examples:
      | baslangic | bakiye | olay   | sonuc        | yeni   |
      | ACTIVE    | 100    | close  | reddedilmeli | ACTIVE |
      | FROZEN    | 100    | close  | reddedilmeli | FROZEN |
      | FROZEN    | 0      | freeze | reddedilmeli | FROZEN |
