Cypress.Commands.add('login', (username, password) => {
    cy.visit('localhost:4200');
    cy.origin('http://keycloak.seatech:8080', {args: {username, password}}, ({username, password}) => {
        cy.url({timeout: 5000}).should('include', '/realms/seatech/protocol/openid-connect/auth');
        cy.get('#username').type(username);
        cy.get('#password').type(password);
        cy.get('input[type=submit]').click();
    });
});

Cypress.Commands.add('logout', () => {
    cy.get('#cy-log-out').click();
    cy.origin('http://keycloak.seatech:8080', () => {
        cy.url({timeout: 5000}).should('include', '/realms/seatech/protocol/openid-connect/auth');
    });
});