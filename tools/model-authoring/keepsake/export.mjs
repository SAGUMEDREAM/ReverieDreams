// Bedrock box-UV subset used by WearableGeometry. Keep artwork, pivots and UVs in Blockbench.
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const assets = resolve(here, '../../../common/src/main/resources/assets/reverie_dreams');
const manifest = resolve(here, 'sources.json');
const check = process.argv[2] === '--check';
assert(process.argv.length === (check ? 3 : 2), 'usage: node export.mjs [--check]');
const read = file => readFileSync(file, 'utf8').replaceAll('\r\n', '\n');
const hash = data => createHash('sha256').update(data).digest('hex');
const round = n => Math.round(n * 1e5) / 1e5;
const pivot = ([x, y, z]) => [-x, y, z];
const valid = v => Array.isArray(v) && v.length === 3 && v.every(Number.isFinite);

function cube(element, width, height) {
    const { name, from, to, origin, rotation = [0, 0, 0], uv_offset: uv } = element;
    assert(element.type === 'cube' && element.box_uv && element.export !== false
        && !element.inflate && !element.mirror_uv, 'Unsupported cube settings: ' + name);
    assert([from, to, origin, rotation].every(valid), 'Bad coordinates: ' + name);
    const size = to.map((n, axis) => round(n - from[axis]));
    assert(size.every(n => Number.isInteger(n) && n > 0), 'Expected positive integral size: ' + name);
    const [w, h, d] = size;
    assert(uv.length === 2 && uv.every(n => Number.isInteger(n) && n >= 0)
        && uv[0] + 2 * (w + d) <= width && uv[1] + h + d <= height, 'Bad box UV: ' + name);
    const [x, y, z] = rotation;
    return { origin: [-to[0], from[1], from[2]], size, uv, pivot: pivot(origin), rotation: [-x, -y, z] };
}

function convert(id, source) {
    const bb = JSON.parse(source);
    assert(bb.meta.model_format === 'bedrock' && bb.meta.box_uv && bb.textures.length === 1);
    const { width, height } = bb.resolution;
    const data = bb.textures[0].source;
    assert(data.startsWith('data:image/png;base64,'), 'Embed the PNG in the project');
    const png = Buffer.from(data.split(',')[1], 'base64');
    assert(png.toString('hex', 0, 8) === '89504e470d0a1a0a'
        && png.readUInt32BE(16) === width && png.readUInt32BE(20) === height, 'PNG resolution mismatch');
    const groups = new Map(bb.groups.map(g => [g.uuid, g]));
    const elements = new Map(bb.elements.map(e => [e.uuid, e]));
    const bones = [];
    const names = new Set();
    function visit(node, parent) {
        const group = groups.get(node.uuid);
        assert(group && groups.delete(node.uuid), 'Duplicate or missing group ' + node.uuid);
        const { name, origin, rotation } = group;
        assert(!names.has(name) && !/^cube\d+$/.test(name) && group.export !== false
            && valid(origin) && !rotation?.some(Boolean) && !group.mirror_uv && !group.inflate, 'Bad joint ' + name);
        names.add(name);
        const bone = { name, parent, pivot: pivot(origin), cubes: [] };
        bones.push(bone);
        for (const child of node.children) {
            if (typeof child !== 'string') {
                visit(child, name);
                continue;
            }
            const element = elements.get(child);
            assert(element && elements.delete(child), 'Duplicate or missing part ' + child);
            bone.cubes.push(cube(element, width, height));
        }
    }
    assert(bb.outliner.length === 1 && groups.size === bb.groups.length && elements.size === bb.elements.length);
    visit(bb.outliner[0]);
    assert(bones[0].name === 'mount' && !groups.size && !elements.size, 'Detached part or missing mount');
    const description = { identifier: 'geometry.' + id, texture_width: width, texture_height: height,
        visible_bounds_width: 6, visible_bounds_height: 6, visible_bounds_offset: [0, 0, 0] };
    const geo = { format_version: '1.12.0', 'minecraft:geometry': [{ description, bones }] };
    return { png, geometry: JSON.stringify(geo, null, 2).replace(/\[\s+(-?[\d.]+(?:,\s+-?[\d.]+)*)\s+\]/g,
        (_, numbers) => '[' + numbers.replace(/,\s+/g, ', ') + ']') + '\n' };
}

function output(path, data) {
    if (check) {
        const found = typeof data === 'string' ? read(path) : readFileSync(path);
        assert(hash(found) === hash(data), 'Stale export: ' + path);
    } else {
        mkdirSync(dirname(path), { recursive: true });
        writeFileSync(path, data);
    }
}

const files = JSON.parse(read(manifest)).models;
assert.deepEqual(files.map(f => f.source).sort(), readdirSync(here).filter(n => n.endsWith('.bbmodel')).sort());
const exports = files.map(({ source }) => {
    assert(/^[a-z0-9_]+\.bbmodel$/.test(source), 'Invalid source ' + source);
    const id = source.split('.')[0];
    const text = read(resolve(here, source));
    try {
        const { png, geometry } = convert(id, text);
        const model = 'keepsake_models/' + id + '.geo.json';
        const texture = 'textures/entity/keepsake/' + id + '.png';
        const entry = { source, model, texture, sha256: { source: hash(text), model: hash(geometry), texture: hash(png) } };
        return { entry, png, geometry };
    } catch (cause) {
        throw new Error('Cannot export ' + source, { cause });
    }
});
for (const { entry, geometry, png } of exports) {
    output(resolve(assets, entry.model), geometry);
    output(resolve(assets, entry.texture), png);
}
output(manifest, JSON.stringify({ models: exports.map(e => e.entry) }, null, 2) + '\n');
console.log((check ? 'Verified ' : 'Exported ') + exports.length + ' keepsake models');
