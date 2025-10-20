package pl.inero.seatech.imomanagement.multipleentrylist.boundary.services;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pl.inero.seatech.imomanagement.ImoListService;

import pl.inero.seatech.imomanagement.multipleentrylist.control.repositories.MultipleEntryListRepository;
import pl.inero.seatech.imomanagement.multipleentrylist.entity.MultipleEntryListItem;
import pl.inero.seatech.imomanagement.multipleentrylist.entity.MultipleEntryListItem_;

@Service
public class MultipleEntryListService extends ImoListService<MultipleEntryListItem, String> {
    public MultipleEntryListService(MultipleEntryListRepository repo) {
        super(
                repo,
                () -> Sort.by(MultipleEntryListItem_.IMO),
                MultipleEntryListItem::new
        );
    }
}
