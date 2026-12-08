package school.sptech.nail_api.dto.finance;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/** Faturamento e quantidade de atendimentos concluídos no mês selecionado. */
@Schema(description = "Faturamento e quantidade de atendimentos concluídos no mês selecionado.")
public final class FinanceSummaryResponse {
    private final int month;
    private final int year;
    private final BigDecimal totalRevenue;
    private final long completedAppointments;

    public FinanceSummaryResponse(int month, int year, BigDecimal totalRevenue, long completedAppointments) {
        this.month = month;
        this.year = year;
        this.totalRevenue = totalRevenue;
        this.completedAppointments = completedAppointments;
    }

    public int getMonth() {
        return month;
    }

    public int getYear() {
        return year;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public long getCompletedAppointments() {
        return completedAppointments;
    }
}
