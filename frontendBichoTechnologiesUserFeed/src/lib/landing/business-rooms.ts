import type { BusinessId } from './businesses';

type Box = (color: string, width: number, height: number, depth: number, x: number, y: number, z: number) => void;
type Obstacle = { x: number; z: number; width: number; depth: number };

export const roomColors: Record<BusinessId, { wall: string; accent: string; floor: string[] }> = {
  tienda: { wall: '#cfbd99', accent: '#1b6384', floor: ['#cd9e6e', '#d5aa7d', '#dcb58c', '#c99969', '#d2a675'] },
  restaurante: { wall: '#be8568', accent: '#733d43', floor: ['#ae775c', '#b17d60', '#c39170'] },
  hotel: { wall: '#d9d4bb', accent: '#45695d', floor: ['#d9c7a7', '#dcd0b6', '#cdbf9f'] },
  gimnasio: { wall: '#acc4bf', accent: '#263a53', floor: ['#5c6e7b', '#617785', '#576c79'] },
  eventos: { wall: '#cbb8d2', accent: '#52426d', floor: ['#b69c8c', '#bfa393', '#c5ab9b'] },
};

export function furnishRoom(id: Exclude<BusinessId, 'tienda'>, box: Box, obstacles: Obstacle[]) {
  const dark = '#263546';
  const oak = '#aa714d';
  const ivory = '#ffe9c5';
  const accent = roomColors[id].accent;

  function block(x: number, z: number, width: number, depth: number, height: number, color: string) {
    obstacles.push({ x, z, width, depth });
    box(color, width, height, depth, x, height / 2, z);
  }

  function counter(x: number, z: number, width: number) {
    block(x, z, width, .68, .94, accent);
    box(ivory, width + .13, .12, .78, x, 1, z);
    box(dark, .45, .23, .12, x + .46, 1.2, z - .05);
    box('#72d7c9', .38, .16, .025, x + .46, 1.22, z + .02);
  }

  function dining(x: number, z: number, linen: string) {
    obstacles.push({ x, z, width: 1.52, depth: 1.68 });
    box(oak, .37, .68, .37, x, .34, z);
    box(linen, 1.14, .12, 1.02, x, .73, z);
    for (const side of [-1, 1]) {
      box(accent, .54, .34, .48, x, .17, z + side * .72);
      box(accent, .54, .42, .08, x, .47, z + side * .9);
      box(ivory, .22, .036, .2, x, .8, z + side * .29);
    }
    box('#e0a45f', .11, .21, .11, x, .88, z);
  }

  function stage(x: number, z: number, width: number) {
    block(x, z, width, 1.48, .22, dark);
    box(accent, width, 2.12, .1, x, 1.27, z - .7);
    for (const side of [-1, 1]) {
      box('#203147', .32, .78, .31, x + side * (width / 2 - .24), .59, z + .38);
      box('#4ce0e5', .09, .13, .02, x + side * (width / 2 - .24), .69, z + .54);
      box('#fce496', .14, .115, .15, x + side * .65, 2.31, z - .62);
    }
  }

  if (id === 'restaurante') {
    counter(-2.8, -3.3, 3.34);
    box(dark, 2.62, .035, .44, -3.04, 1.076, -3.33);
    for (const x of [-3.66, -3.12, -2.58]) box('#7d9095', .32, .055, .26, x, 1.11, -3.33);
    dining(-2.05, .55, '#eec59c');
    dining(.58, -1.3, '#eec59c');
    dining(3.3, -2.55, '#eec59c');
    stage(3.25, .86, 2.28);
    box('#c9a16b', .055, .82, .055, 3.3, .64, .88);
    box(dark, .21, .13, .12, 3.3, 1.06, .88);
    return;
  }

  if (id === 'hotel') {
    block(-3.14, -3.15, 2.83, 1.44, .46, oak);
    box('#f6eacb', 2.76, .22, 1.41, -3.14, .55, -3.15);
    box('#7cbaa7', 2.76, .07, .87, -3.14, .69, -2.88);
    box(accent, 2.85, 1.13, .15, -3.14, .63, -3.88);
    for (const x of [-3.82, -2.48]) box(ivory, .57, .14, .35, x, .72, -3.61);
    block(.6, -1.44, 3.19, 2.25, .09, '#f6e6cb');
    box('#278caa', 2.96, .035, 2.04, .6, .095, -1.44);
    for (const z of [-2.04, -1.38, -.78]) box('#62cdd5', 2.62, .008, .026, .6, .12, z);
    block(-2.6, .75, 1.92, .65, .43, '#d0ab76');
    box(accent, 1.92, .42, .14, -2.6, .64, .46);
    counter(3.3, 1.25, 2.25);
    return;
  }

  if (id === 'gimnasio') {
    box('#78a7ba', 3.62, 1.7, .09, -2.65, 1.6, -3.92);
    box('#6b998f', 3.64, .033, 1.76, -2.74, .03, -2.73);
    for (const x of [-3.74, -2.82, -1.91]) {
      box('#6ae5c9', .58, .027, 1.04, x, .056, -2.72);
      box('#e3c78e', .43, .14, .14, x, .13, -3.25);
    }
    for (const x of [.7, 1.65, 2.6]) {
      block(x, -1.63, .64, 1.3, .15, dark);
      box('#3c6380', .52, .026, .98, x, .166, -1.55);
      box(dark, .075, .7, .07, x, .47, -2.19);
      box('#62cdd5', .35, .13, .16, x, .87, -2.19);
    }
    const rackX = -2.45;
    obstacles.push({ x: rackX, z: .9, width: 1.62, depth: 1.38 });
    for (const side of [-1, 1]) {
      box(dark, .12, 1.45, .12, rackX + side * .71, .72, .5);
      box('#2377c4', .17, .4, .37, rackX + side * .62, .66, .57);
    }
    box('#b6cad0', 1.63, .055, .055, rackX, .71, .57);
    box(accent, .41, .43, .96, rackX, .215, 1.02);
    counter(3.3, 1.25, 2.25);
    return;
  }

  stage(-2.78, -3.0, 3.72);
  box('#6d657b', 1.05, .79, .45, -2.78, .615, -3.0);
  for (const x of [-3.04, -2.51]) box('#bda4d9', .23, .04, .23, x, 1.02, -3.0);
  for (const [x, z] of [[.45, -2], [2.62, -1.68], [-2.3, .65], [2.48, .17]]) dining(x, z, '#dfc0d5');
  box('#867ca6', 1.32, .024, 5.44, .25, .031, .28);
  counter(3.58, 3.47, 2.1);
}
