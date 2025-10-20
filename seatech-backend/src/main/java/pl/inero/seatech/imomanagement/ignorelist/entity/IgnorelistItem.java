package pl.inero.seatech.imomanagement.ignorelist.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import pl.inero.seatech.imomanagement.ImoListItem;

@Entity
@Table(name = "ignorelist")
@EqualsAndHashCode(of = "imo")
@NoArgsConstructor
public class IgnorelistItem extends ImoListItem {
    public IgnorelistItem(ImoListItem imoListItem) {
        super(imoListItem.getImo(), imoListItem.getRemarks());
    }
}
