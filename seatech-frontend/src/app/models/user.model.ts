export type UserDTO = {
  bid: string;
  email: string;
  firstName: string;
  lastName: string;
  enabled: boolean;
  username: string;

  /** array of UserRole enum */
  roles: string[];
  companyName: string;
  companyBid: string;
};
