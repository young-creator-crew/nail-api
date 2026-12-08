package school.sptech.nail_api.dto.finance;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

/** Indicadores administrativos consumidos pelo painel do frontend. */
@Schema(description = "Indicadores administrativos consumidos pelo painel do frontend.")
public final class DashboardResponse {
    private final String adminName;
    private final long cancelled;
    private final long previousCancelled;
    private final long completed;
    private final BigDecimal averageTicket;
    private final List<DailyEntry> daily;

    public DashboardResponse(
            String adminName,
            long cancelled,
            long previousCancelled,
            long completed,
            BigDecimal averageTicket,
            List<DailyEntry> daily) {
        this.adminName = adminName;
        this.cancelled = cancelled;
        this.previousCancelled = previousCancelled;
        this.completed = completed;
        this.averageTicket = averageTicket;
        this.daily = daily;
    }

    public String getAdminName() {
        return adminName;
    }

    public long getCancelled() {
        return cancelled;
    }

    public long getPreviousCancelled() {
        return previousCancelled;
    }

    public long getCompleted() {
        return completed;
    }

    public BigDecimal getAverageTicket() {
        return averageTicket;
    }

    public List<DailyEntry> getDaily() {
        return daily;
    }

    /** Quantidades diárias agrupadas pela data de criação ou conclusão. */
    @Schema(description = "Quantidades diárias de criação e conclusão de reservas.")
    public static final class DailyEntry {
        private final LocalDate date;
        private final long created;
        private final long completed;

        public DailyEntry(LocalDate date, long created, long completed) {
            this.date = date;
            this.created = created;
            this.completed = completed;
        }

        public LocalDate getDate() {
            return date;
        }

        public long getCreated() {
            return created;
        }

        public long getCompleted() {
            return completed;
        }
    }
}
