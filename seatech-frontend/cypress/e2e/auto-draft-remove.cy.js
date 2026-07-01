// import { formatDaysFromNowAsDate } from '../support/data';
//
// describe('template spec', () => {
//   it('passes', () => {
//     cy.viewport(1280, 720);
//     const shipIMO = '9876543';
//
//     // cleanup
//     cy.loginAsAdminAndDeleteAllNoas();
//
//     // simulate an auto draft as admin
//     cy.fillAndSendAISform(undefined, shipIMO, 'ARRIVAL');
//     cy.logout();
//
//     // cancel as port coordinator
//     cy.login('port_coordinator1', 'password1');
//     cy.get('#cy-nav-arrivals').click();
//     cy.get('.arrivals-list .p-treetable-tbody tr').click();
//     cy.get('#cy-noa-edit-button').click();
//     cy.get('#cy-action-remove').click();
//     cy.get('.p-confirm-dialog-accept').click();
//
//     // check if removed
//     cy.get('.p-toast-message-success').should('exist');
//     cy.get('.arrivals-list .p-treetable-tbody tr').should('not.exist');
//   })
// })
