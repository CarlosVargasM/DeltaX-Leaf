import { encodeCsv } from './csv.mjs';

const form = document.querySelector('form');
const query = document.querySelector('#query');
const references = document.querySelector('#references');
const table = document.querySelector('table');
const status = document.querySelector('output');
const download = document.querySelector('#download');
const country = document.querySelector('#country');
const columns = ['Imagen de referencia', 'Similitud de silueta (%)'];
const grid = 32;
let generation = 0;
let matches = [];

async function silhouette(file) {
    if (!file || file.size > 8_000_000 || !['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
        throw new Error('Usa fotografías JPEG, PNG o WebP de hasta 8 MB.');
    }
    const image = await createImageBitmap(file);
    const canvas = document.createElement('canvas');
    const scale = 192 / Math.max(image.width, image.height);
    canvas.width = Math.max(1, Math.round(image.width * scale));
    canvas.height = Math.max(1, Math.round(image.height * scale));
    const context = canvas.getContext('2d', { willReadFrequently: true });
    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    image.close();
    const { data } = context.getImageData(0, 0, canvas.width, canvas.height);
    const points = [];
    let left = canvas.width, top = canvas.height, right = -1, bottom = -1;
    for (let i = 0; i < data.length; i += 4) {
        const [red, green, blue, alpha] = data.subarray(i, i + 4);
        if (alpha < 128 || green < red * 1.08 || green < blue * 1.1) continue;
        const x = i / 4 % canvas.width;
        const y = Math.floor(i / 4 / canvas.width);
        points.push([x, y]);
        left = Math.min(left, x);
        top = Math.min(top, y);
        right = Math.max(right, x);
        bottom = Math.max(bottom, y);
    }
    if (points.length < 100 || right <= left || bottom <= top) throw new Error('No se detectó una hoja verde en ' + file.name);
    const width = right - left + 1, height = bottom - top + 1;
    const mask = new Uint8Array(grid * grid);
    const occupied = new Set(points.map(([x, y]) => y * canvas.width + x));
    const fit = grid / Math.max(width, height);
    const offsetX = (grid - width * fit) / 2, offsetY = (grid - height * fit) / 2;
    for (let y = 0; y < grid; y++) {
        for (let x = 0; x < grid; x++) {
            const px = Math.floor((x + .5 - offsetX) / fit) + left;
            const py = Math.floor((y + .5 - offsetY) / fit) + top;
            if (px >= left && px <= right && py >= top && py <= bottom &&
                occupied.has(py * canvas.width + px)) mask[y * grid + x] = 1;
        }
    }
    return mask;
}

function overlap(first, second) {
    let best = 0;
    for (let turn = 0; turn < 4; turn++) {
        let shared = 0, union = 0;
        for (let i = 0; i < first.length; i++) {
            const x = i % grid, y = Math.floor(i / grid);
            const rotated = [i, x * grid + (grid - 1 - y), first.length - 1 - i, (grid - 1 - x) * grid + y][turn];
            shared += first[i] & second[rotated];
            union += first[i] | second[rotated];
        }
        if (union) best = Math.max(best, shared / union);
    }
    return 100 * best;
}

function reset() {
    generation++;
    matches = [];
    table.hidden = true;
    download.disabled = true;
}
form.addEventListener('input', () => {
    reset();
    status.textContent = 'Compara las imágenes para actualizar los resultados.';
});
form.addEventListener('submit', async event => {
    event.preventDefault();
    reset();
    const request = generation;
    try {
        const files = [...references.files];
        if (!files.length || files.length > 20) throw new Error('Selecciona entre 1 y 20 referencias.');
        const target = await silhouette(query.files[0]);
        const results = [];
        for (const file of files) {
            if (request !== generation) return;
            results.push([file.name, overlap(target, await silhouette(file))]);
        }
        if (request !== generation) return;
        matches = results.sort((a, b) => b[1] - a[1]);
        table.tBodies[0].replaceChildren();
        for (const [name, percent] of matches) {
            const row = table.tBodies[0].insertRow();
            row.insertCell().textContent = name;
            row.insertCell().textContent = percent.toFixed(1);
        }
        table.hidden = false;
        download.disabled = false;
        status.textContent = country.value + ' · Coincidencias geométricas para revisión, sin identificación taxonómica automática.';
    } catch (error) {
        if (request === generation) status.textContent = error.message;
    }
});
download.addEventListener('click', () => {
    const rows = [['País', ...columns], ...matches.map(match => [country.value, ...match])];
    const url = URL.createObjectURL(new Blob([encodeCsv(rows)], { type: 'text/csv;charset=utf-8' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = 'DeltaX-Leaf.csv';
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
});
const header = table.tHead.insertRow();
for (const name of columns) {
    const cell = document.createElement('th');
    cell.scope = 'col';
    cell.textContent = name;
    header.append(cell);
}
