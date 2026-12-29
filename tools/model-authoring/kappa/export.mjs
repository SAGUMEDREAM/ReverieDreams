// Entity art export only. The Blockbench projects own geometry and explicit face UVs.
import {readFileSync, writeFileSync, existsSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
import {resolve, dirname} from 'node:path';
import assert from 'node:assert/strict';

const source = dirname(fileURLToPath(import.meta.url));
const assets = resolve(source, '../../../common/src/main/resources/assets/reverie_dreams');
const files = JSON.parse(readFileSync(resolve(source, 'sources.json')));
const check = process.argv.includes('--check');
const mirror = ([x,y,z]) => [-x,y,z];
const degrees = ([x,y,z]) => [-x,-y,z];
const round = value => Number(value.toFixed(6));
const geometry = resolve(assets, 'geckolib/models/entity');
const texture = resolve(assets, 'textures/entity');
const names = new Set();

function emit(file, bytes) {
    if (!check) return writeFileSync(file, bytes);
    assert.ok(existsSync(file), 'Missing export ' + file);
    const saved = readFileSync(file);
    // Git can check out text resources with Windows line endings.
    const output = file.endsWith('.json') ? Buffer.from(saved.toString().replaceAll('\r\n', '\n')) : saved;
    assert.ok(output.equals(bytes), 'Outdated export ' + file);
}

for (const name of files.models) {
    assert.match(name, /^kappa_(salvager|engineer|optical|merchant|cook|guard)_0[1-4]$/);
    assert.ok(!names.has(name));
    names.add(name);
    const model = JSON.parse(readFileSync(resolve(source, name + '.bbmodel')));
    assert.equal(model.name, name);
    assert.deepEqual(model.resolution, {width:128,height:128});
    assert.equal(model.textures.length, 1);
    const png = Buffer.from(model.textures[0].source.split(',')[1], 'base64');
    assert.deepEqual([png.readUInt32BE(16),png.readUInt32BE(20)], [128,128]);
    const lookup = new Map([...model.elements, ...model.groups].map(e => [e.uuid, e]));
    const bones = [];
    function visit(node, parent) {
        const group = lookup.get(node.uuid);
        lookup.delete(node.uuid);
        const bone = {name:group.name, parent, pivot:mirror(group.origin)};
        if (group.rotation.some(Boolean)) bone.rotation = degrees(group.rotation);
        bones.push(bone);
        for (const entry of node.children) {
            if (typeof entry !== 'string') { visit(entry, group.name); continue; }
            const el = lookup.get(entry);
            lookup.delete(entry);
            if (el.type === 'locator') {
                (bone.locators ??= {})[el.name] = mirror(el.position);
                continue;
            }
            assert.equal(el.type, 'cube');
            assert.equal(el.box_uv, false);
            const cube = {origin:[-el.to[0],el.from[1],el.from[2]],
                size:el.to.map((value,i) => round(value-el.from[i])),uv:{}};
            assert.ok(cube.size.every(v => v > 0));
            if (el.rotation.some(Boolean)) {
                cube.pivot = mirror(el.origin);
                cube.rotation = degrees(el.rotation);
            }
            if (el.inflate) cube.inflate = el.inflate;
            for (const [side, face] of Object.entries(el.faces)) {
                assert.equal(face.texture, 0);
                assert.ok(!face.rotation && face.uv.every(n => n >= 0 && n <= 128));
                let [u,v,x,y] = face.uv;
                if (side === 'up' || side === 'down') [u,v,x,y] = [x,y,u,v];
                assert.ok(u !== x && v !== y);
                cube.uv[side] = {uv:[u,v],uv_size:[x-u,y-v]};
            }
            (bone.cubes ??= []).push(cube);
        }
    }
    for (const group of model.outliner) visit(group);
    assert.equal(lookup.size,0);
    assert.equal(bones.length,19);
    const description = {identifier:'geometry.'+name,texture_width:128,texture_height:128,
        visible_bounds_width:3,visible_bounds_height:4,visible_bounds_offset:[0,1.5,0]};
    const result = {format_version:'1.12.0','minecraft:geometry':[{description,bones}]};
    emit(resolve(geometry,name+'.geo.json'),Buffer.from(JSON.stringify(result)+'\n'));
    emit(resolve(texture,name+'.png'),png);
}
assert.equal(names.size,24);
console.log(names.size, check ? 'verified Kappa exports' : 'exported Kappa models');
