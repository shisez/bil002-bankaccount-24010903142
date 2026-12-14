# Adım tanımları: tr.edu.sakarya.bil002.bdd.IslemGecmisiAdimlari
Feature: İşlem Geçmişi
  Hesabın işlemleri en yeniden eskiye listelenir; reddedilen denemeler FAILED olarak kaydedilir.

  Scenario: Yeni açılan hesabın işlem geçmişi boştur
    Given geçmiş hesabı 500 TL bakiyeyle açılmıştır
    Then geçmişte 0 kayıt bulunmalı

  Scenario: En yeni işlem listenin başındadır
    Given geçmiş hesabı 0 TL bakiyeyle açılmıştır
    When geçmiş hesabına 300 TL yatırılır
    And geçmiş hesabından 100 TL çekilir
    Then geçmişte 2 kayıt bulunmalı
    And geçmişin ilk kaydı WITHDRAWAL tipinde olmalı

  @hata
  Scenario: Reddedilen yatırma denemesi FAILED olarak kaydedilmeli
    Given geçmiş hesabı 100 TL bakiyeyle açılmıştır
    When geçmiş hesabına -5 TL yatırılmaya çalışılır
    Then geçmişte DEPOSIT tipinde ve FAILED durumunda kayıt bulunmalı
