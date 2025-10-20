package pl.inero.seatech.imomanagement.ignorelist.boundary.services;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pl.inero.seatech.imomanagement.ImoListService;
import pl.inero.seatech.imomanagement.ignorelist.control.repositories.IgnorelistRepository;
import pl.inero.seatech.imomanagement.ignorelist.entity.IgnorelistItem;
import pl.inero.seatech.imomanagement.ignorelist.entity.IgnorelistItem_;

@Service
public class IgnorelistService extends ImoListService<IgnorelistItem, String> {
    public IgnorelistService(IgnorelistRepository repo) {
        super(
                repo,
                () -> Sort.by(IgnorelistItem_.IMO),
                IgnorelistItem::new
        );
    }
}
