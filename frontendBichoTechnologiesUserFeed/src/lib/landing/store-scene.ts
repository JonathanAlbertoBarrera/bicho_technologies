import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import type { ZoneId } from './retail-demo';
import type { BusinessId, Station } from './businesses';
import { furnishRoom, roomColors } from './business-rooms';

export function mountStore(host: HTMLElement, business: BusinessId, zones: readonly Station[], onContextLost: () => void, onProximity: (id: ZoneId | null) => void) {
  const renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.5));
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.35;
  host.append(renderer.domElement);

  const scene = new THREE.Scene();
  const camera = new THREE.OrthographicCamera(-8, 8, 6, -6, 0.1, 80);
  const controls = new OrbitControls(camera, renderer.domElement);
  const initialCamera = new THREE.Vector3(11, 11.5, 15);
  const initialTarget = new THREE.Vector3(0, 0.65, 0);
  camera.position.copy(initialCamera);
  controls.target.copy(initialTarget);
  renderer.domElement.style.touchAction = 'pan-y';
  controls.enablePan = false;
  controls.enableZoom = false;
  controls.minPolarAngle = 0.44;
  controls.maxPolarAngle = 1.12;
  controls.update();

  scene.add(new THREE.HemisphereLight('#fff6e4', '#768e89', 2.05));
  const sun = new THREE.DirectionalLight('#fff3d4', 2.4);
  sun.position.set(-5, 10, 6);
  scene.add(sun);

  const geometry = new THREE.BoxGeometry();
  const batches = new Map<string, THREE.Matrix4[]>();
  const part = new THREE.Object3D();
  const palette = roomColors[business];
  const teal = palette.accent;
  const dark = '#132d49';
  const cream = '#f5e5bd';
  const oak = '#b87c49';
  const lime = '#6ae5c9';
  const obstacles = business === 'tienda' ? [{ x: 3.15, z: 2.65, width: 2.97, depth: 1.16 }] : [];

  function box(color: string, width: number, height: number, depth: number, x: number, y: number, z: number) {
    part.position.set(x, y, z);
    part.scale.set(width, height, depth);
    part.updateMatrix();
    const batch = batches.get(color) ?? [];
    batch.push(part.matrix.clone());
    batches.set(color, batch);
  }

  box(dark, 10.25, 0.48, 8.4, 0, -0.33, 0);
  box(teal, 10.35, 0.09, 8.5, 0, -0.15, 0);
  box(oak, 10.12, 0.16, 8.28, 0, -0.08, 0);
  const wood = palette.floor;
  for (let row = 0; row < 25; row++) {
    for (let plank = 0; plank < 5; plank++) {
      const offset = (row % 3) * 0.36;
      const start = Math.max(-5.02, -5.02 + plank * 2.51 - offset);
      const end = Math.min(5.02, -5.02 + (plank + 1) * 2.51 - offset);
      if (end - start < 0.02) continue;
      box(wood[(row * 7 + plank * 3) % wood.length], end - start - 0.012, 0.024, 0.318, (start + end) / 2, 0, -3.96 + row * 0.33);
    }
  }
  box(palette.wall, 10.16, 2.9, 0.16, 0, 1.45, -4.06);
  box(teal, 0.16, 2.9, 8.18, -5, 1.45, 0);
  box(dark, 10.25, 0.15, 0.25, 0, 2.91, -4.06);
  box(dark, 0.23, 0.15, 8.35, -5, 2.91, 0);
  for (let slat = 0; slat < 38; slat++) {
    box(slat % 2 ? teal : '#0b5a55', 0.065, 2.69, 0.08, -4.88, 1.41, -3.87 + slat * 0.208);
  }

  function shelf(x: number, z: number, width: number, height: number, stocked: boolean, colors: string[]) {
    obstacles.push({ x, z, width, depth: 0.89 });
    box(dark, width, 0.16, 0.89, x, 0.09, z);
    box(teal, width, height, 0.1, x, height / 2, z - 0.39);
    for (const side of [-1, 1]) {
      box(oak, 0.11, height, 0.87, x + side * (width / 2 - 0.055), height / 2, z);
    }
    for (let tier = 0; tier < 4; tier++) {
      const y = 0.15 + tier * (height - 0.26) / 4;
      box(cream, width - 0.12, 0.066, 0.8, x, y, z);
      box(lime, width - 0.12, 0.026, 0.026, x, y + 0.015, z + 0.41);
      if (!stocked) continue;
      const count = Math.floor(width / 0.19);
      for (let slot = 0; slot < count; slot++) {
        if ((slot + tier * 5) % 11 === 5) continue;
        const productX = x + (slot - (count - 1) / 2) * 0.176;
        const productHeight = 0.18 + (slot % 3) * 0.04;
        const color = colors[Math.floor(slot / 3) % colors.length];
        box(color, 0.133, productHeight, 0.138, productX, y + 0.033 + productHeight / 2, z + 0.21);
        box(cream, 0.135, 0.048, 0.142, productX, y + productHeight * 0.64, z + 0.21);
        if (height > 1.9) box(dark, 0.07, 0.045, 0.07, productX, y + productHeight + 0.05, z + 0.21);
      }
    }
    box(oak, width + 0.06, 0.09, 0.92, x, height, z);
  }

  if (business === 'tienda') {
    shelf(-3.35, -3.35, 2.65, 2.3, true, ['#83a83d', '#c58a26', '#dd705d']);
    shelf(-0.28, -3.35, 2.95, 2.3, true, ['#d59148', '#b95642', '#588489', '#dbbc75']);
    shelf(2.98, -3.35, 2.85, 2.3, true, ['#629183', '#cc784a', '#e6c77d']);
    shelf(-2.45, 0.25, 2.05, 1.57, true, ['#da9651', '#a76643', '#759f55', '#e6be7c']);
    shelf(0.6, 0.55, 2.12, 1.34, false, []);
    shelf(3.3, -0.7, 1.85, 1.41, true, ['#d99651', '#889e5b', '#bc6c55']);
    // Caja, terminal y banda.
    box(teal, 2.85, 0.94, 1.04, 3.15, 0.47, 2.65);
    box(lime, 0.79, 0.74, 0.05, 3.96, 0.49, 3.19);
    box('#fbebc9', 2.97, 0.12, 1.16, 3.15, 0.99, 2.65);
    box(dark, 1.19, 0.04, 0.62, 3.73, 1.07, 2.65);
    box(dark, 0.13, 0.22, 0.13, 2.32, 1.14, 2.65);
    box(dark, 0.45, 0.3, 0.08, 2.32, 1.36, 2.65);
    box('#75cabb', 0.38, 0.23, 0.016, 2.32, 1.36, 2.7);
  } else {
    furnishRoom(business, box, obstacles);
  }

  function planter(x: number, z: number) {
    obstacles.push({ x, z, width: 0.72, depth: 0.7 });
    box('#b6a180', 0.72, 0.55, 0.7, x, 0.275, z);
    box('#67553e', 0.61, 0.039, 0.58, x, 0.55, z);
    box(oak, 0.08, 0.68, 0.08, x, 0.82, z);
    for (let leaf = 0; leaf < 7; leaf++) {
      const angle = leaf * 2.4;
      box(leaf % 2 ? '#3c8354' : '#619556', 0.31, 0.33, 0.29, x + Math.cos(angle) * 0.2, 0.96 + leaf * 0.077, z + Math.sin(angle) * 0.21);
    }
  }
  planter(-4.22, 3.22);
  if (business === 'tienda') planter(4.5, -2);
  box('#6b8e7c', 1.75, 0.018, 1.3, -0.1, 0.026, 3.37);
  for (let stripe = 0; stripe < 6; stripe++) {
    box('#8fa996', 1.56, 0.011, 0.03, -0.1, 0.038, 2.88 + stripe * 0.19);
  }

  for (const [color, matrices] of batches) {
    const mesh = new THREE.InstancedMesh(geometry, new THREE.MeshStandardMaterial({ color, roughness: 0.78 }), matrices.length);
    matrices.forEach((matrix, index) => mesh.setMatrixAt(index, matrix));
    scene.add(mesh);
  }

  const textureCanvas = document.createElement('canvas');
  textureCanvas.width = textureCanvas.height = 64;
  const paint = textureCanvas.getContext('2d');
  if (paint) {
    const gradient = paint.createRadialGradient(32, 32, 3, 32, 32, 32);
    gradient.addColorStop(0, '#193b32a8');
    gradient.addColorStop(1, '#193b3200');
    paint.fillStyle = gradient;
    paint.fillRect(0, 0, 64, 64);
  }

  const texture = new THREE.CanvasTexture(textureCanvas);
  const shade = new THREE.Mesh(
    new THREE.PlaneGeometry(16, 14),
    new THREE.MeshBasicMaterial({ map: texture, transparent: true, depthWrite: false }),
  );
  shade.rotation.x = -Math.PI / 2;
  shade.position.set(0.65, -0.58, 0.7);
  scene.add(shade);

  const avatar = new THREE.Group();
  scene.add(avatar);
  function avatarPart(color: string, size: [number, number, number], x: number, y: number, z: number) {
    const mesh = new THREE.Mesh(geometry, new THREE.MeshStandardMaterial({ color }));
    mesh.position.set(x, y, z);
    mesh.scale.set(...size);
    avatar.add(mesh);
    return mesh;
  }
  avatarPart('#2377c4', [0.42, 0.42, 0.27], 0, 0.55, 0);
  avatarPart('#f2ae83', [0.27, 0.26, 0.24], 0, 0.88, 0);
  avatarPart('#342432', [0.28, 0.08, 0.25], 0, 1.01, 0);
  avatarPart('#6ae5c9', [0.24, 0.27, 0.12], 0, 0.57, -0.18);
  avatarPart('#2377c4', [0.11, 0.37, 0.14], -0.27, 0.54, 0);
  avatarPart('#2377c4', [0.11, 0.37, 0.14], 0.27, 0.54, 0);
  const leftLeg = avatarPart(dark, [0.15, 0.34, 0.16], -0.11, 0.18, 0);
  const rightLeg = avatarPart(dark, [0.15, 0.34, 0.16], 0.11, 0.18, 0);
  const ringGeometry = new THREE.RingGeometry(0.33, 0.56, 32);
  const markerBase = new THREE.CircleGeometry(0.61, 32);
  const ringColors = ['#6ae5c9', '#4ce0e5', '#fce496'];
  zones.forEach((zone, index) => {
    const base = new THREE.Mesh(markerBase, new THREE.MeshBasicMaterial({ color: '#132d49' }));
    base.rotation.x = -Math.PI / 2;
    base.position.set(zone.stand[0], 0.035, zone.stand[1]);
    const ring = new THREE.Mesh(ringGeometry, new THREE.MeshBasicMaterial({ color: ringColors[index] }));
    ring.rotation.x = -Math.PI / 2;
    ring.position.set(zone.stand[0], 0.042, zone.stand[1]);
    scene.add(base, ring);
  });
  const projection = new THREE.Vector3();
  const offset = new THREE.Vector3();
  const layout = host.parentElement!;
  let width = 0;
  let height = 0;
  let frame = 0;

  function render() {
    frame = 0;
    if (!width || !height) return;
    renderer.render(scene, camera);
    for (const zone of zones) {
      const pin = layout.querySelector<HTMLElement>(`[data-zone="${zone.id}"]`);
      if (!pin) continue;
      const [x, z] = zone.stand;
      projection.set(x, 0.95, z).project(camera);
      const edge = width < 760 ? 63 : 76;
      pin.style.left = `${THREE.MathUtils.clamp((projection.x + 1) * width / 2, edge, width - edge)}px`;
      pin.style.top = `${THREE.MathUtils.clamp((1 - projection.y) * height / 2, 38, height - 85)}px`;
    }
  }

  function invalidate() {
    if (!frame) frame = requestAnimationFrame(render);
  }

  function resize() {
    width = host.clientWidth;
    height = host.clientHeight;
    if (!width || !height) return;
    const aspect = width / height;
    const vertical = Math.max(5.45, 7.2 / aspect);
    camera.left = -vertical * aspect;
    camera.right = vertical * aspect;
    camera.top = vertical;
    camera.bottom = -vertical;
    camera.updateProjectionMatrix();
    renderer.setSize(width, height, false);
    invalidate();
  }

  function contextLost() {
    onContextLost();
  }

  const resizeObserver = new ResizeObserver(resize);
  resizeObserver.observe(host);
  controls.addEventListener('change', invalidate);
  renderer.domElement.addEventListener('webglcontextlost', contextLost, { once: true });
  resize();

  const direction = new THREE.Vector3();
  const step = new THREE.Vector3();
  let stride = 0;
  let previousZoom = 1;

  function walkable(x: number, z: number) {
    return x > -4.68 && x < 4.76 && z > -3.74 && z < 3.83 &&
      !obstacles.some((item) =>
        Math.abs(item.x - x) < item.width / 2 + 0.22 &&
        Math.abs(item.z - z) < item.depth / 2 + 0.22
      );
  }

  function place(x: number, z: number) {
    avatar.position.set(x, 0.02, z);
    offset.set(x * 0.54, 0.65, z * 0.54).sub(controls.target);
    camera.position.add(offset);
    controls.target.add(offset);
    controls.update();
    const zone = zones.find((item) => Math.hypot(item.stand[0] - x, item.stand[1] - z) < 0.49);
    onProximity(zone?.id ?? null);
    invalidate();
  }

  return {
    focus(id: ZoneId, arrived = true) {
      const zone = zones.find((item) => item.id === id)!;
      avatar.rotation.y = Math.PI;
      place(zone.stand[0] + (arrived ? 0 : 0.68), zone.stand[1] + (arrived ? 0 : 0.94));
    },
    move(horizontal: number, vertical: number, distance = 0.22) {
      direction.copy(camera.position).sub(controls.target);
      direction.y = 0;
      direction.normalize();
      step.set(direction.z * horizontal + direction.x * vertical, 0, -direction.x * horizontal + direction.z * vertical);
      step.normalize().multiplyScalar(distance);
      const { x, z } = avatar.position;
      const nextX = walkable(x + step.x, z) ? x + step.x : x;
      const nextZ = walkable(nextX, z + step.z) ? z + step.z : z;
      if (nextX === x && nextZ === z) return;
      avatar.rotation.y = Math.atan2(nextX - x, nextZ - z);
      stride += distance * 12;
      leftLeg.rotation.x = Math.sin(stride) * 0.5;
      rightLeg.rotation.x = -leftLeg.rotation.x;
      place(nextX, nextZ);
    },
    stopWalking() {
      leftLeg.rotation.x = rightLeg.rotation.x = 0;
      invalidate();
    },
    rotate(direction: number) {
      offset.copy(camera.position).sub(controls.target);
      offset.applyAxisAngle(camera.up, direction * Math.PI / 8);
      camera.position.copy(controls.target).add(offset);
      controls.update();
    },
    zoom(factor: number) {
      camera.zoom = previousZoom = THREE.MathUtils.clamp(camera.zoom / factor, 0.8, 1.8);
      camera.updateProjectionMatrix();
      invalidate();
    },
    reset() {
      camera.position.copy(initialCamera).add(controls.target).sub(initialTarget);
      camera.zoom = previousZoom = 1;
      camera.updateProjectionMatrix();
      controls.update();
      invalidate();
    },
    phone(open: boolean) {
      camera.zoom = open ? Math.max(previousZoom, 1.55) : previousZoom;
      camera.updateProjectionMatrix();
      invalidate();
    },
    dispose() {
      cancelAnimationFrame(frame);
      resizeObserver.disconnect();
      controls.dispose();
      renderer.domElement.removeEventListener('webglcontextlost', contextLost);
      scene.traverse((object) => {
        if (object instanceof THREE.Mesh) object.material.dispose();
        if (object instanceof THREE.InstancedMesh) object.dispose();
      });
      geometry.dispose();
      ringGeometry.dispose();
      markerBase.dispose();
      shade.geometry.dispose();
      texture.dispose();
      renderer.dispose();
      renderer.forceContextLoss();
      renderer.domElement.remove();
    },
  };
}
