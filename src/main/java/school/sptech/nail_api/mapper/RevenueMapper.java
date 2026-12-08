package school.sptech.nail_api.mapper;

import org.springframework.stereotype.Component;

import school.sptech.nail_api.dto.finance.RevenueResponse;
import school.sptech.nail_api.entity.Revenue;

/** Converte o registro financeiro imutável para a resposta de consulta. */
@Component
public class RevenueMapper {
    public RevenueResponse toResponse(Revenue revenue) {
        return new RevenueResponse(revenue.getId(), revenue.getAppointment().getId(), revenue.getServiceName(),
                revenue.getCompletedAt(), revenue.getFinalValue());
    }
}
