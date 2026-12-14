# Adım tanımları: tr.edu.sakarya.bil002.bdd.TransferAdimlari
Feature: Hesaplar Arası Transfer
  Müşteri aktif iki hesap arasında, bakiyesi yettiği ölçüde para aktarabilir.

  Scenario: Başarılı transfer
    Given gönderen hesapta 500 TL ve alıcı hesapta 100 TL vardır
    When gönderen hesaptan alıcıya 250 TL transfer edilir
    Then gönderen hesabın bakiyesi 250 TL olmalı
    And alıcı hesabın bakiyesi 350 TL olmalı

  Scenario: Bakiyenin tamamı transfer edilebilir
    Given gönderen hesapta 500 TL ve alıcı hesapta 0 TL vardır
    When gönderen hesaptan alıcıya 500 TL transfer edilir
    Then gönderen hesabın bakiyesi 0 TL olmalı
    And alıcı hesabın bakiyesi 500 TL olmalı

  Scenario Outline: Yetersiz bakiyeyle transfer reddedilir
    Given gönderen hesapta <gonderen> TL ve alıcı hesapta <alici> TL vardır
    When gönderen hesaptan alıcıya <tutar> TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And iki hesabın bakiyesi değişmemeli

    Examples:
      | gonderen | alici | tutar |
      | 500      | 100   | 501   |
      | 0        | 0     | 1     |

  Scenario: Gönderen hesap dondurulmuşsa transfer reddedilir
    Given gönderen hesapta 500 TL ve alıcı hesapta 100 TL vardır
    And gönderen hesap dondurulmuştur
    When gönderen hesaptan alıcıya 50 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And iki hesabın bakiyesi değişmemeli

  @hata
  Scenario: Alıcı hesap dondurulmuşsa transfer reddedilmeli
    Given gönderen hesapta 500 TL ve alıcı hesapta 100 TL vardır
    And alıcı hesap dondurulmuştur
    When gönderen hesaptan alıcıya 50 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And iki hesabın bakiyesi değişmemeli

  @hata
  Scenario: Aynı hesaba transfer reddedilmeli
    Given gönderen hesapta 500 TL ve alıcı hesapta 100 TL vardır
    When gönderen hesaptan kendisine 50 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
