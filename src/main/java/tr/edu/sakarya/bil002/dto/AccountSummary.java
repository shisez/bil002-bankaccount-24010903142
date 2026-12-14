package tr.edu.sakarya.bil002.dto;

/**
 * Hesap özeti: toplam yatırılan, toplam çekilen tutar ve işlem sayısı (TDD ile eklenen özellik).
 */
public record AccountSummary(String accountNumber, double totalDeposited, double totalWithdrawn,
                             int transactionCount) {
}
