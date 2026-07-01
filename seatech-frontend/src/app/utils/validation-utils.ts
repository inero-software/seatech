export function getErrorMessage(err: any) {
  const error = err?.error;
  const errors = error?.errors;

  if (!!errors && errors.length > 0) {
    return errors[0].defaultMessage;
  }

  return error?.message ? error.message : error?.errorMessage;
}

export function getErrorField(err: any) {
  const error = err?.error;
  const errors = error?.errors;

  if (!!errors && errors.length > 0) {
    return errors[0].field;
  }

  return error?.field;
}
