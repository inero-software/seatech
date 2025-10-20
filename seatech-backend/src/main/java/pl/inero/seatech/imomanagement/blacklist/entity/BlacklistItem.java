package pl.inero.seatech.imomanagement.blacklist.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import pl.inero.seatech.imomanagement.ImoListItem;

@Entity
@Table(name = "blacklist")
@EqualsAndHashCode(of = "imo")
@NoArgsConstructor
public class BlacklistItem extends ImoListItem {
    public BlacklistItem(ImoListItem imoListItem) {
        super(imoListItem.getImo(), imoListItem.getRemarks());
    }
}
