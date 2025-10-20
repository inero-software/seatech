package pl.inero.seatech.noa.boundary.controllers.dto;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Sort;
import pl.inero.seatech.noa.entity.NoaState;

import java.time.ZonedDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NoaCriteriaDTO {
	ZonedDateTime dateFrom;
	ZonedDateTime dateTo;

	String searchString;
	NoaSortBy sortBy;
	Sort.Direction sortDirection;
	List<NoaState> states;
	boolean searchInCompany;

	@Min(0)
	int page;

	@Min(1)
	int pageSize;
}
