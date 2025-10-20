import { formatDaysFromNowAsDate } from '../support/data';

describe('template spec', () => {
  it('passes', () => {
    cy.viewport(1280, 720);
    const shipIMO = '9876543';

    // cleanup
    cy.loginAsAdminAndDeleteAllNoas();

    // simulate an auto draft as admin
    cy.fillAndSendAISform(undefined, shipIMO, 'ARRIVAL');
    cy.logout();

    // assign as port coordinator
    cy.login('port_coordinator1', 'password1');
    cy.get('#cy-nav-arrivals').click();
    cy.get('.arrivals-list .p-treetable-tbody tr').click();
    cy.get('#cy-noa-edit-button').click();
    cy.get('#cy-action-assignIssuer').click();
    cy.contains('John Agent').click();
    cy.get('.p-dialog-mask [severity="primary"]').click();
    cy.logout();

    // check as shipping agent
    cy.login('shipping_agent1', 'password1');
    cy.get('#cy-nav-arrivals').click();
    cy.get('.cy-state-submitted').should('exist');
    cy.get('.pi.pi-bell').click();
    cy.get('.important-notification').contains(shipIMO).should('exist');
  })
})