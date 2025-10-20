import basicNoa from '../fixtures/basic_noa.json';
import { setNoaDatesFromNow } from '../support/data';

describe('template spec', () => {
  it('passes', () => {
    cy.viewport(1280, 720);
    setNoaDatesFromNow(basicNoa, 2, 4.2);

    // cleanup
    cy.loginAsAdminAndDeleteAllNoas();
    cy.logout();

    // login as shipping agent
    cy.login('shipping_agent1', 'password1');

    // create a new noa
    cy.get('#cy-nav-new-noa').click();
    cy.fillNoaForm(basicNoa);
    cy.get('#cy-action-submit').click();

    // check inputted data in the table
    cy.contains(basicNoa.vesselName).parent().get('.cy-state-submitted').should('exist');
    cy.contains(basicNoa.vesselName).click();
    cy.assertNoaDetails(basicNoa);

    // log in as port coordinator
    cy.logout();
    cy.login('port_coordinator1', 'password1');

    // check calendar
    cy.get('#cy-nav-calendar').click();
    cy.cycleQuayCycler(basicNoa.quayName);
    cy.get('.p-datatable-table').contains(basicNoa.vesselName).parent().click();
    cy.get('.p-tabview').contains(basicNoa.imo);
    cy.get('.p-tabview').contains(basicNoa.vesselName);
    cy.get('.p-tabview').contains(basicNoa.eta);
    cy.get('.p-tabview').contains(basicNoa.etd);

    // check and confirm NoA
    cy.get('#cy-nav-arrivals').click();
    cy.contains(basicNoa.vesselName).click();

    cy.get('#cy-noa-edit-button').click();
    cy.assertNoaForm(basicNoa);
    cy.get('#cy-action-confirm').click();

    cy.get('.arrivals-list').contains(basicNoa.vesselName).parent().get('.cy-state-confirmed').should('exist');
  })
})