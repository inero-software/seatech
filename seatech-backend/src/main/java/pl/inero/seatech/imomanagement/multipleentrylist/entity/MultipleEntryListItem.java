package pl.inero.seatech.imomanagement.multipleentrylist.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import pl.inero.seatech.imomanagement.ImoListItem;

@Entity
@Table(name = "multiple_entry_list")
@EqualsAndHashCode(of = "imo")
@NoArgsConstructor
public class MultipleEntryListItem extends ImoListItem {
    public MultipleEntryListItem(ImoListItem imoListItem) {
        super(imoListItem.getImo(), imoListItem.getRemarks());
    }
}
