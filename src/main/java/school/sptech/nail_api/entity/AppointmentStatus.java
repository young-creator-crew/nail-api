package school.sptech.nail_api.entity;

/** Identifica o ciclo de vida do agendamento e o rótulo esperado pelo frontend. */
public enum AppointmentStatus {
    SCHEDULED("Agendado"), CONFIRMED("Confirmado"), COMPLETED("Concluído"),
    CANCELLED("Cancelado"), NO_SHOW("Não compareceu");

    private final String label;

    AppointmentStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
