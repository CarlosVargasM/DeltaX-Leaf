import { number, label } from './csv.mjs';

export function analyze(input) {
    const sites = new Map();
    const recorded = new Set();
    input.forEach((row, i) => {
        const site = label(row, 'sitio', i);
        const species = label(row, 'especie', i).toLocaleLowerCase('es');
        const count = number(row, 'individuos', i, { integer: true, min: 1 });
        number(row, 'latitud', i, { min: -90, max: 90 });
        number(row, 'longitud', i, { min: -180, max: 180 });
        recorded.add(species);
        const counts = sites.get(site) ?? new Map();
        counts.set(species, (counts.get(species) ?? 0) + count);
        sites.set(site, counts);
    });
    const rows = [...sites].map(([site, counts]) => {
        const total = [...counts.values()].reduce((a, b) => a + b, 0);
        const shannon = [...counts.values()].reduce((index, count) => {
            const proportion = count / total;
            return index - proportion * Math.log(proportion);
        }, 0);
        return [site, counts.size, total, shannon, [...counts.keys()].sort().join(', ')];
    });
    return {
        columns: ['Sitio', 'Riqueza observada', 'Individuos', 'Índice de Shannon', 'Especies'],
        rows, summary: input.length + ' observaciones · ' + recorded.size + ' especies distintas',
    };
}
