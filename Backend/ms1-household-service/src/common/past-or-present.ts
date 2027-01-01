import { ValidateBy } from 'class-validator';

/** For a date written YYYY-MM-DD: refuses a day that has not come yet in Tunisia. */
export const IsPastOrPresent = () =>
  ValidateBy({
    name: 'isPastOrPresent',
    validator: {
      validate: (value) =>
        typeof value === 'string' && value <= new Date().toLocaleDateString('en-CA', { timeZone: 'Africa/Tunis' }),
      defaultMessage: () => 'must be a date in the past or in the present',
    },
  });
