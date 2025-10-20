import { formatDaysFromNowAsDate } from '../support/data';

describe('template spec', () => {
  it('passes', () => {
    cy.viewport(1280, 720);

    // cleanup
    cy.loginAsAdminAndDeleteAllNoas();

    // simulate an auto draft as admin
    cy.fillAndSendAISform(undefined, '9876543', 'ARRIVAL');
    cy.logout();

    // cancel as port coordinator
    cy.login('port_coordinator1', 'password1');
    cy.get('#cy-nav-arrivals').click();
    cy.get('.arrivals-list .p-treetable-tbody tr').click();
    cy.get('#cy-noa-edit-button').click();
    cy.get('#cy-action-cancel').click();
    cy.get('.p-confirm-dialog-accept').click();

    // check status
    cy.get('.cy-state-cancelled').should('exist');
  })
})