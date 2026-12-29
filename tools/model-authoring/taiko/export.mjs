// These set2 originals share geometry with the static workshop collision table.
// Export only named, axis-aligned parts. Blockstates remain owned by Fabric datagen.
import {readFileSync, writeFileSync} from 'node:fs';
import {dirname, resolve} from 'node:path';
import {fileURLToPath} from 'node:url';
import assert from 'node:assert/strict';

const here = dirname(fileURLToPath(import.meta.url));
const resources = resolve(here, '../../../common/src/main/resources');
const assets = resolve(resources, 'assets/reverie_dreams');
const shapeFile = resolve(resources, 'data/reverie_dreams/japanese_set2_shapes.json');
const read = file => JSON.parse(readFileSync(file, 'utf8'));
const shapes = read(shapeFile);
const check = process.argv.includes('--check');
const bridge = {deck: 'deck', left: 'left', right: 'right'};
const sources = {
    taiko_bridge_approach: bridge,
    taiko_bridge_rise: bridge,
    taiko_bridge_crown: bridge,
    // The reverse arm is only needed for the inventory silhouette.
    vermilion_railing: {post: 'post', side: 'side', back: null}
};
const files = new Map();
for (const [id, groups] of Object.entries(sources)) {
    const source = read(resolve(here, id + '.bbmodel'));
    const [atlas] = source.textures;
    const png = resolve(assets, 'textures/block/set2', id + '.png');
    assert.equal(source.textures.length, 1);
    assert.equal(resolve(here, atlas.relative_path), png);
    const header = readFileSync(png);
    const {width, height} = source.resolution;
    assert.equal(header.readUInt32BE(16), width);
    assert.equal(header.readUInt32BE(20), height);
    assert.equal(source.parent, 'minecraft:block/block');
    const elements = source.elements.map(cube => {
        const label = id + '/' + cube.name;
        assert(Object.hasOwn(groups, cube.name.split('_')[0]), label);
        assert(cube.type === 'cube' && cube.export !== false && !cube.inflate && cube.shade !== false, label);
        assert(!cube.rotation?.some(Boolean) && !cube.light_emission, label);
        const {from, to} = cube;
        assert([...from, ...to].every(Number.isInteger) && from.every((n, i) => n >= 0 && n < to[i] && to[i] <= (i === 1 ? 32 : 16)), label);
        const faces = {};
        for (const side of ['north', 'south', 'east', 'west', 'up', 'down']) {
            const face = cube.faces[side];
            assert(face.texture === 0 && !face.rotation && !face.cullface && !(face.tint >= 0), label);
            const [u, v, endU, endV] = face.uv;
            const a = side === 'east' || side === 'west' ? 2 : 0;
            const b = side === 'up' || side === 'down' ? 2 : 1;
            assert(face.uv.every(Number.isInteger) && u >= 0 && v >= 0 && endU <= width && endV <= height, label);
            assert(endU - u === to[a] - from[a] && endV - v === to[b] - from[b], label);
            faces[side] = {uv: face.uv.map((n, i) => n * 16 / (i % 2 ? height : width)), texture: '#atlas'};
        }
        return {from, to, faces};
    });
    function output(name, parts) {
        const file = resolve(assets, 'models/block/set2', name + '.json');
        assert(parts.length && !files.has(file), name);
        const textures = {atlas: 'reverie_dreams:block/set2/' + id, particle: '#atlas'};
        files.set(file, {parent: source.parent, textures, elements: parts});
        shapes[name] = parts.map(part => [...part.from, ...part.to]);
    }
    output(id, elements);
    for (const [prefix, suffix] of Object.entries(groups)) {
        const parts = elements.filter((_, i) => source.elements[i].name.startsWith(prefix + '_'));
        assert(parts.length, id + '/' + prefix);
        if (suffix) output(id + '_' + suffix, parts);
    }
}
files.set(shapeFile, shapes);
for (const [file, value] of files) {
    if (check) assert.deepEqual(read(file), value, file);
    else writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}
console.log(check ? 'Checked' : 'Exported', files.size - 1, 'set2 models and their shapes');
