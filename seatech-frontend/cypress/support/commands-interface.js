import { anyLocaleStringToNumber } from "./data";

Cypress.Commands.add('cycleQuayCycler', (targetQuayName) => {
    function clickUntilFound(maxTries = 10) {
        if (maxTries === 0) throw new Error(`Target quay ${targetQuayName} not found`);

        cy.get('body').then($body => {
            if ($body.find(`#cy-quay-name:contains("${targetQuayName}")`).length === 0) {
                cy.get('.quay-cycler .p-button[icon="pi pi-chevron-right"]').first().click();
                clickUntilFound(maxTries - 1);
            }
        });
    }
    clickUntilFound();

    cy.contains('#cy-quay-name', targetQuayName).should('exist');
});

Cypress.Commands.add('fillNoaForm', (noaData) => {
    // Vessel Data
    cy.get('#imo').type(noaData.imo);
    cy.get('#maxDraftArrival').type(noaData.maxDraftArrival);
    cy.get('#callSign').type(noaData.callSign);
    cy.get('#maxDraftDeparture').type(noaData.maxDraftDeparture);
    cy.get('#vesselName').type(noaData.vesselName);
    cy.get('#grossTonnage').type(noaData.grossTonnage);
    cy.get('#nationalityCode').type(noaData.nationalityCode);
    cy.get('#netTonnage').type(noaData.netTonnage);
    cy.get('#shipType').click().get(`[aria-label="${noaData.shipTypeKey}"]`).click();
    cy.get('#deadweight').type(noaData.deadweight);
    cy.get('#nextPort').type(noaData.nextPort);
    cy.get('#nextPortCode').type(noaData.nextPortCode);
    cy.get('#nextPortCountryCode').type(noaData.nextPortCountryCode);
    cy.get('#length').type(noaData.length);
    cy.get('#eta').type(noaData.eta);
    cy.get('#ownerName').type(noaData.ownerName);
    cy.get('#etd').type(noaData.etd);
    cy.get('#cy-action-nextStep').click();

    // Commodities and Details
    cy.get('#purposeOfCall').type(noaData.purposeOfCall);
    cy.get('#lastPort').type(noaData.lastPort);
    cy.get('#lastPortCode').type(noaData.lastPortCode);
    cy.get('#lastPortCountryCode').type(noaData.lastPortCountryCode);

    for (const commodity of noaData.commodities) {
        cy.get('#cy-commodity-add').click();
        cy.get('.cargo-type-dropdown').last().click().get(`li[aria-label="${commodity.description}"]`).click();
        cy.get('.cargo-amount-input').last().clear().type(commodity.amount);
        cy.get('.recipient-input').last().type(commodity.recipient);
    }

    cy.get('#cy-action-nextStep').click();

    // Services
    cy.get('#cargoOperations').click().get(`[aria-label="${noaData.cargoOperationsKey}"]`).click();

    if (noaData.cargoOperationsNotes) {
        cy.get('#cargoOperationsNotes').type(noaData.cargoOperationsNotes);
    }
    if (noaData.remarks) {
        cy.get('#remarks').type(noaData.remarks);
    }

    for (const service of noaData.services) {
        cy.contains(service.name).click();
        cy.get(`.p-listbox-item[aria-label="${service.name}"] .quantity-input`)
            .each((el, index) => {
                cy.wrap(el).clear().type(service.quantities[index]);
            });
    }

    cy.get('#cy-action-nextStep').click();

    // Calendar
    cy.cycleQuayCycler(noaData.quayName);

    cy.get(`td:contains("${noaData.bollardFrom}")`).parent('tr').within(() => {
        cy.get('td').eq(Cypress.$('td:contains("' + noaData.bollardFrom + '")').index() + 3).click(); // click three cells to the right
    });
});

Cypress.Commands.add('assertNoaDetails', (noaData) => {
    // Details
    cy.get('.p-tabview-panel').eq(0).within(() => {
        cy.get('#cy-details-imo').contains(noaData.imo).should('exist');
        cy.get('#cy-details-vessel-name').contains(noaData.vesselName).should('exist');
        cy.get('#cy-details-nationality-code').contains(noaData.nationalityCode).should('exist');
        cy.get('#cy-details-owner-name').contains(noaData.ownerName).should('exist');
        cy.get('#cy-details-gross-tonnage').contains(noaData.grossTonnage).should('exist');
        cy.get('#cy-details-net-tonnage').contains(noaData.netTonnage).should('exist');
        cy.get('#cy-details-deadweight').contains(noaData.deadweight).should('exist');
        cy.get('#cy-details-call-sign').contains(noaData.callSign).should('exist');
        cy.get('#cy-details-ship-type').contains(noaData.shipTypeValue).should('exist');
    
        cy.get('#cy-details-max-draft-arr').contains(noaData.maxDraftArrival).should('exist');
        cy.get('#cy-details-max-draft-dep').contains(noaData.maxDraftDeparture).should('exist');
        cy.get('#cy-details-last-port').contains(noaData.lastPort).should('exist');
        cy.get('#cy-details-next-port').contains(noaData.nextPort).should('exist');
        cy.get('#cy-details-call-purpose').contains(noaData.purposeOfCall).should('exist');
        cy.get('#cy-details-cargo-operations').contains(noaData.cargoOperationsValue).should('exist');
        cy.get('#cy-details-eta').contains(noaData.eta).should('exist');
        cy.get('#cy-details-etd').contains(noaData.etd).should('exist');
    });

    // Services
    if (noaData.services && noaData.services.length > 0) {
        cy.get('.p-tabview-nav-link').eq(1).click();

        for (const service of noaData.services) {
            cy.get('.p-tabview-panel').eq(1).contains(service.name).should('exist');
            for (const quantity of service.quantities) {
                cy.get('.p-tabview-panel').eq(1).contains(quantity).should('exist');
            }
        }
    }

    // Commodites
    if (noaData.commodities && noaData.commodities.length > 0) {
        cy.get('.p-tabview-nav-link').eq(2).click();

        for (const commodity of noaData.commodities) {
            cy.get('.p-tabview-panel').eq(2).contains(commodity.name).should('exist');
            cy.get('.p-tabview-panel').eq(2).contains(commodity.amount).should('exist');
        }
    }
});

Cypress.Commands.add('assertNoaForm', (noaData) => {
    function assertTextInputValue(selector, value) {
        cy.get(selector).should('have.value', value);
    }
    function expectNumberString(actualValue, expectedValue, expectUnit = undefined) {
        let val = actualValue.trim();
        if (expectUnit && val.endsWith(expectUnit)) {
            val = val.slice(0, -expectUnit.length).trim();
        }
        else if (expectUnit) {
            throw new Error(`Expected unit ${expectUnit} not found in value ${val}`);
        }
        expect(anyLocaleStringToNumber(val)).to.eq(Number(expectedValue));
    }
    function assertNumberInputValue(id, value, expectUnit = undefined) {
        cy.get(id + ' input').should((actual) => expectNumberString(actual.val(), value, expectUnit));
    }

    // Vessel Data
    assertTextInputValue('#imo', noaData.imo);
    assertNumberInputValue('#maxDraftArrival', noaData.maxDraftArrival);
    assertTextInputValue('#callSign', noaData.callSign);
    assertNumberInputValue('#maxDraftDeparture', noaData.maxDraftDeparture);
    assertTextInputValue('#vesselName', noaData.vesselName);
    assertNumberInputValue('#grossTonnage', noaData.grossTonnage, 't');
    assertTextInputValue('#nationalityCode', noaData.nationalityCode);
    assertNumberInputValue('#netTonnage', noaData.netTonnage, 't');
    cy.get('#shipType').contains(noaData.shipTypeValue).should('exist');
    assertNumberInputValue('#deadweight', noaData.deadweight, 't');
    assertTextInputValue('#nextPort', noaData.nextPort);
    assertNumberInputValue('#length', noaData.length, 'm');
    assertTextInputValue('#eta input', noaData.eta);
    assertTextInputValue('#ownerName', noaData.ownerName);
    assertTextInputValue('#etd input', noaData.etd);

    cy.get('#cy-action-nextStep').click();

    // Commodities and Details
    assertTextInputValue('#purposeOfCall input', noaData.purposeOfCall);
    assertTextInputValue('#lastPort', noaData.lastPort);

    for (let i = 0; i < noaData.commodities.length; i++) {
        let desc = noaData.commodities[i].description;
        cy.get('.cargo-type-dropdown').contains(desc).should('exist')
            .closest('tr')
            .within(() => {
                cy.get('.cargo-amount-input').should((actual) => expectNumberString(actual.val(), noaData.commodities[i].amount, 't'));
                cy.get('.recipient-input').should('have.value', noaData.commodities[i].recipient);
            });
    }

    cy.get('#cy-action-nextStep').click();

    // Services
    cy.get('#cargoOperations').contains(noaData.cargoOperationsValue).should('exist');
    
    if (noaData.cargoOperationsNotes) {
        assertTextInputValue('#cargoOperationsNotes', noaData.cargoOperationsNotes || '');
    }
    if (noaData.remarks) {
        assertTextInputValue('#remarks', noaData.remarks || '');
    }

    for (const service of noaData.services) {
        cy.get(`.p-listbox-item[aria-label="${service.name}"]`).should('exist');

        cy.get(`.p-listbox-item[aria-label="${service.name}"] .quantity-input`)
            .each((el, index) => {
                cy.wrap(el).find('input').should((actual) => expectNumberString(actual.val(), service.quantities[index]));
            });
    }

    cy.get('#cy-action-nextStep').click();

    // Calendar
    cy.cycleQuayCycler(noaData.quayName);
    cy.get('.p-datatable-table').contains(noaData.vesselName).should('exist');
});

Cypress.Commands.add('fillAndSendAISform', (aisDate, imo, eventType) => {
    if (aisDate) {
        // The field is pre-filled with the current date. If undefined is passed, leave as is.
        cy.get('#cy-ais-event-time-input').clear().type(aisDate);
    }
    cy.get('#cy-ais-imo-input').clear().type(imo);
    cy.get('#cy-ais-event-type-dropdown').click().get(`li[aria-label="${eventType}"]`).click();
    cy.get('#cy-simulate').click();
    cy.get('.p-confirm-dialog-accept').click();
    cy.get('.p-toast-message-success').should('exist');
    cy.get('.p-toast-message-content button').click();
});

Cypress.Commands.add('loginAsAdminAndDeleteAllNoas', () => {
    cy.login('admin1', 'password1');
    cy.get('#cy-nav-admin').click();
    cy.get('.p-tabview-nav-link').eq(1).click(); // NoAs and AIS tab
    cy.get('#cy-delete-all').click();
    cy.get('.p-confirm-dialog-accept').click();
    
    // This is the first thing many tests do before any other interactions - this is a good place to check if
    // there even is a connection to the backend. Assert that the button finished spinning (the backend responded).
    // and that there was no error.
    cy.get('.p-button-loading').should('not.exist');
    cy.get('.p-toast-message-error', {timeout: 0}).should('not.exist');
    cy.get('.p-toast-message-success').should('exist');
    cy.get('.p-toast-message-content button').click();
});
