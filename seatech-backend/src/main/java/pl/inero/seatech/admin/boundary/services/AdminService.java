package pl.inero.seatech.admin.boundary.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pl.inero.seatech.admin.boundary.controllers.dto.GenerateNoasDTO;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.generator.boundary.service.NoaGeneratorService;
import pl.inero.seatech.generator.boundary.service.ProvisionGeneratorService;
import pl.inero.seatech.noa.control.repositories.*;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.notifications.control.repositories.NotificationRepository;
import pl.inero.seatech.uploads.boundary.services.DocumentService;
import pl.inero.seatech.uploads.control.repositories.DocumentMetadataRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final NoaGeneratorService noaGeneratorService;
    private final ProvisionGeneratorService provisionGeneratorService;
    private final NoaRepository noaRepository;
    private final ProvisionRepository provisionRepository;
    private final NotificationRepository notificationRepository;
    private final AppProperties appProperties;
    private final QuantityRepository quantityRepository;
    private final ShipTypeRepository shipTypeRepository;
    private final CargoOperationsRepository cargoOperationsRepository;
    private final DocumentMetadataRepository documentMetadataRepository;
    private final DocumentService documentService;

    public void generate(GenerateNoasDTO generateNoasDTO) {
        if (appProperties.productionDeployment) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        List<ShipType> allShipTypes = shipTypeRepository.findAll();
        List<CargoOperations> allCargoOperations = cargoOperationsRepository.findAll();

        for (long i = 0; i < generateNoasDTO.getCount(); i++) {
            Noa noa = noaGeneratorService.generateNoa(generateNoasDTO.getDateFrom(), generateNoasDTO.getDateTo(), allShipTypes, allCargoOperations);
            if(noa == null) break;
            noaRepository.save(noa);

            for (Entry entry : noa.getEntries()) {
                List<Provision> provisions = provisionGeneratorService.generateProvisions(entry);
                entry.setProvisions(provisions);
                provisionRepository.saveAll(provisions);
            }
        }
    }

    @Transactional
    public void deleteAllNoas() {
        if (appProperties.productionDeployment) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        documentService.deleteAllStoredDocuments();
        documentMetadataRepository.deleteAll();
        notificationRepository.deleteAll();
        quantityRepository.deleteAll();
        quantityRepository.flush(); // must delete before provisions
        provisionRepository.deleteAll();
        noaRepository.deleteAll();
    }
}
