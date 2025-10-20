// keep in sync with translation keys
export enum NoaFormAction {
  BACK = 'back',
  NEXT = 'nextStep',
  SAVE_DRAFT = 'saveDraft',
  SUBMIT = 'submit',
  SAVE = 'save',
  CONFIRM = 'confirm',
  VERIFY = 'verify',
  REJECT = 'reject',
  COMPLETE = 'complete',
  CANCEL = 'cancel',
  MARK_AS_DEPARTED = 'markAsDeparted',
  ASSIGN_ISSUER = 'assignIssuer',
  CANCEL_VERIFICATION = 'cancelVerification',
  REMOVE = 'remove',
}

export type FormAction = {
  onclick: () => void;
  visible: () => boolean;
  disabled: () => boolean;
};
