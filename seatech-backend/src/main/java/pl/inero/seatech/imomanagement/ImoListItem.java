package pl.inero.seatech.imomanagement;

import jakarta.persistence.*;
import lombok.*;
import pl.inero.seatech.noa.control.validators.Imo;

@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ImoListItem {
    @Column(columnDefinition = "bpchar")
    @Id
    @Imo
    String imo;

    String remarks;
}
