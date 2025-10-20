import { LOCALE_OVERRIDE } from "./e2e";

function formatDate(date) {
    return date.getDate().toString().padStart(2, '0') + '/' +
        (date.getMonth() + 1).toString().padStart(2, '0') + '/' +
        date.getFullYear().toString() + ' ' +
        date.getHours().toString().padStart(2, '0') + ':' +
        date.getMinutes().toString().padStart(2, '0');
}

export function formatDaysFromNowAsDate(daysFromNow) {
    const now = new Date();
    const msInDay = 24 * 60 * 60 * 1000;
    return formatDate(new Date(now.getTime() + daysFromNow * msInDay));
}

export function setNoaDatesFromNow(noaData, etaDaysFromNow, etdDaysFromNow, aisArrDaysFromNow, aisDepDaysFromNow) {
    if (etaDaysFromNow) noaData.eta = formatDaysFromNowAsDate(etaDaysFromNow);
    if (etdDaysFromNow) noaData.etd = formatDaysFromNowAsDate(etdDaysFromNow);
    if (aisArrDaysFromNow) noaData.aisArrival = formatDaysFromNowAsDate(aisArrDaysFromNow);
    if (aisDepDaysFromNow) noaData.aisDeparture = formatDaysFromNowAsDate(aisDepDaysFromNow);
}

export function anyLocaleStringToNumber(stringNumber) {
    const example = Intl.NumberFormat(LOCALE_OVERRIDE || navigator.language).format(12345.6);

    const group = example.match(/(\D+)/)[0];
    const decimal = example.match(/(\D+)\d+$/)[1];

    let normalized = stringNumber
      .replace(new RegExp('\\' + group, 'g'), '') // remove grouping
      .replace(decimal, '.'); // replace decimal with dot

    return Number(normalized);
}
