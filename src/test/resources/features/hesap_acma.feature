# Adım tanımları: tr.edu.sakarya.bil002.bdd.HesapAcmaAdimlari
Feature: Hesap Açma
  Geçerli bilgilerle ACTIVE bir hesap açılır; geçersiz bilgiler reddedilir.

  Scenario Outline: Geçerli bilgilerle hesap açılır
    When ad "<ad>" tür "<tur>" ve bakiye <bakiye> ile hesap açılmaya çalışılır
    Then hesap açılışı başarılı olmalı
    And açılan hesap ACTIVE durumda olmalı
    And açılan hesabın bakiyesi <bakiye> TL olmalı
    And açılan hesabın numarası 10 haneli olmalı

    Examples:
      | ad          | tur      | bakiye |
      | Ali Veli    | STANDARD | 100    |
      | Ayşe Yılmaz | PREMIUM  | 0      |

  Scenario Outline: Geçersiz ad reddedilir
    When ad "<ad>" tür "STANDARD" ve bakiye 100 ile hesap açılmaya çalışılır
    Then hesap açılışı reddedilmeli

    Examples:
      | ad |
      |    |

  Scenario Outline: Geçersiz hesap türü reddedilir
    When ad "Ali" tür "<tur>" ve bakiye 100 ile hesap açılmaya çalışılır
    Then hesap açılışı reddedilmeli

    Examples:
      | tur      |
      | GOLD     |
      | standard |
      | Premium  |

  @hata
  Scenario Outline: Negatif başlangıç bakiyesi reddedilmeli
    When ad "Ali" tür "STANDARD" ve bakiye <bakiye> ile hesap açılmaya çalışılır
    Then hesap açılışı reddedilmeli

    Examples:
      | bakiye |
      | -100   |
      | -0.01  |
