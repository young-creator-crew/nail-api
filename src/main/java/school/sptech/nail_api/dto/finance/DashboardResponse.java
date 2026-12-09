package school.sptech.nail_api.dto.finance;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Indicadores administrativos consumidos pelo painel do frontend. */
@Schema(description = "Indicadores administrativos consumidos pelo painel do frontend.")
public final class DashboardResponse {
    private final String adminName;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Kpis kpis;
    private final List<DailyEntry> appointmentsByDay;

    public DashboardResponse(
            String adminName,
            LocalDate startDate,
            LocalDate endDate,
            Kpis kpis,
            List<DailyEntry> appointmentsByDay) {
        this.adminName = adminName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.kpis = kpis;
        this.appointmentsByDay = appointmentsByDay;
    }

    public String getAdminName() { return adminName; }

    public LocalDate getStartDate() { return startDate; }

    public LocalDate getEndDate() { return endDate; }

    public Kpis getKpis() { return kpis; }

    public List<DailyEntry> getAppointmentsByDay() { return appointmentsByDay; }

    /** Indicadores agregados do período selecionado no dashboard. */
    @Schema(description = "Indicadores agregados do período selecionado.")
    public static final class Kpis {
        private final long totalAppointments;
        private final long completedAppointments;
        private final BigDecimal completedRevenue;
        private final long cancelledAppointments;
        private final long previousCancelledAppointments;
        private final BigDecimal cancellationRate;
        private final BigDecimal averageTicket;

        public Kpis(
                long totalAppointments,
                long completedAppointments,
                BigDecimal completedRevenue,
                long cancelledAppointments,
                long previousCancelledAppointments,
                BigDecimal cancellationRate,
                BigDecimal averageTicket) {
            this.totalAppointments = totalAppointments;
            this.completedAppointments = completedAppointments;
            this.completedRevenue = completedRevenue;
            this.cancelledAppointments = cancelledAppointments;
            this.previousCancelledAppointments = previousCancelledAppointments;
            this.cancellationRate = cancellationRate;
            this.averageTicket = averageTicket;
        }

        public long getTotalAppointments() { return totalAppointments; }

        public long getCompletedAppointments() { return completedAppointments; }

        public BigDecimal getCompletedRevenue() { return completedRevenue; }

        public long getCancelledAppointments() { return cancelledAppointments; }

        public long getPreviousCancelledAppointments() { return previousCancelledAppointments; }

        public BigDecimal getCancellationRate() { return cancellationRate; }

        public BigDecimal getAverageTicket() { return averageTicket; }
    }

    /** Quantidades diárias agrupadas pelas datas de criação, conclusão e cancelamento. */
    @Schema(description = "Quantidades diárias de criação, conclusão e cancelamento de reservas.")
    public static final class DailyEntry {
        private final LocalDate date;
        private final long created;
        private final long completed;
        private final long cancelled;

        public DailyEntry(LocalDate date, long created, long completed, long cancelled) {
            this.date = date;
            this.created = created;
            this.completed = completed;
            this.cancelled = cancelled;
        }

        public LocalDate getDate() { return date; }

        public long getCreated() { return created; }

        public long getCompleted() { return completed; }

        public long getCancelled() { return cancelled; }
    }
}
