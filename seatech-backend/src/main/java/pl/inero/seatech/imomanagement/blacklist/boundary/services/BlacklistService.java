package pl.inero.seatech.imomanagement.blacklist.boundary.services;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pl.inero.seatech.imomanagement.ImoListService;
import pl.inero.seatech.imomanagement.blacklist.control.repositories.BlacklistRepository;
import pl.inero.seatech.imomanagement.blacklist.entity.BlacklistItem;
import pl.inero.seatech.imomanagement.blacklist.entity.BlacklistItem_;

@Service
public class BlacklistService extends ImoListService<BlacklistItem, String> {
    public BlacklistService(BlacklistRepository repo) {
        super(
                repo,
                () -> Sort.by(BlacklistItem_.IMO),
                BlacklistItem::new
        );
    }
}
