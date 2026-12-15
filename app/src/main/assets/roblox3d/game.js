import * as THREE from './vendor/three.module.js';
import * as CANNON from './vendor/cannon-es.js';

const params = new URLSearchParams(window.location.search);
const playerName = params.get('name') || 'Poko';
const outfitId = params.get('color') || 'ocean';
const accessoryId = params.get('acc') || 'none';
if (params.get('embedded') === '1') {
  document.body.classList.add('embedded-android');
}

// Automatically show touch controls on mobile/tablet touchscreens
function enableTouchControlsIfMobile() {
  const isTouchDevice =
    'ontouchstart' in window ||
    (navigator.maxTouchPoints && navigator.maxTouchPoints > 0) ||
    window.matchMedia('(pointer: coarse)').matches;
  if (isTouchDevice) {
    document.body.classList.add('is-touch');
  }
}
enableTouchControlsIfMobile();
window.addEventListener('touchstart', () => document.body.classList.add('is-touch'), { once: true, passive: true });

const OUTFIT_COLORS = {
  ocean: { main: 0x2563eb, accent: 0x60a5fa },
  emerald: { main: 0x10b981, accent: 0x6ee7b7 },
  coral: { main: 0xf43f5e, accent: 0xfda4af },
  gold: { main: 0xf59e0b, accent: 0xfde68a },
  violet: { main: 0x7c3aed, accent: 0xc4b5fd },
  midnight: { main: 0x1e293b, accent: 0x94a3b8 }
};
const activeOutfit = OUTFIT_COLORS[outfitId] || OUTFIT_COLORS.ocean;

// UI Refs
const canvas = document.getElementById('game-canvas');
const cashText = document.getElementById('cash-text');
const starsText = document.getElementById('stars-text');
const lbListEl = document.getElementById('lb-list');
const stageBannerEl = document.getElementById('stage-banner');
const stageTitleEl = document.getElementById('stage-title');
const stageSubEl = document.getElementById('stage-sub');
const respawnBtn = document.getElementById('respawn-btn');
const tpObbyBtn = document.getElementById('tp-obby-btn');
const tpTycoonBtn = document.getElementById('tp-tycoon-btn');

let toastTimeout = null;
function showToast(title, subtitle = '', titleColor = '#fde047') {
  stageTitleEl.textContent = title;
  stageTitleEl.style.color = titleColor;
  stageSubEl.textContent = subtitle;
  stageBannerEl.classList.add('show');
  if (toastTimeout) clearTimeout(toastTimeout);
  toastTimeout = setTimeout(() => stageBannerEl.classList.remove('show'), 2300);
}

// Live Roblox-Style Transparent Leaderboard
const rivalAdventurers = [
  { name: 'Kapten Blox', score: 180 },
  { name: 'Koki Poko', score: 110 },
  { name: 'Momo Runner', score: 65 }
];
let currentStageNum = 1;
let starsCollected = 0;

function updateLeaderboardUI(starsCount, cashAmount) {
  const playerScore = starsCount * 40 + (currentStageNum - 1) * 50 + Math.floor(cashAmount / 5);
  const rows = [
    { name: `${playerName} (Kamu)`, score: playerScore, isMe: true },
    ...rivalAdventurers.map((r) => ({ ...r, isMe: false }))
  ].sort((a, b) => b.score - a.score);

  lbListEl.innerHTML = '';
  for (const row of rows) {
    const div = document.createElement('div');
    div.className = row.isMe ? 'lb-row me' : 'lb-row';
    const nameSpan = document.createElement('span');
    nameSpan.className = 'lb-name';
    nameSpan.textContent = row.name;
    const scoreSpan = document.createElement('span');
    scoreSpan.className = 'lb-score';
    scoreSpan.textContent = String(row.score);
    div.append(nameSpan, scoreSpan);
    lbListEl.appendChild(div);
  }
}

// ---------------------------------------------------------------------------
// 1. THREE.JS SCENE, CRISP REAL-TIME SHADOWS, BLUE SKY & DISTANT FOG
// ---------------------------------------------------------------------------
const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' });
renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
renderer.setSize(window.innerWidth, window.innerHeight);
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFShadowMap; // Crisp sharp real-time shadows

const scene = new THREE.Scene();
scene.background = new THREE.Color(0x5bb8ff); // Bright sunny Roblox blue sky
scene.fog = new THREE.Fog(0x9bd7ff, 52, 150); // Subtle distant atmospheric fog

const camera = new THREE.PerspectiveCamera(60, window.innerWidth / window.innerHeight, 0.2, 240);

const hemiLight = new THREE.HemisphereLight(0xeef8ff, 0x334155, 0.72);
hemiLight.position.set(0, 60, 0);
scene.add(hemiLight);

const dirLight = new THREE.DirectionalLight(0xfffdf2, 1.55);
dirLight.position.set(24, 42, 20);
dirLight.castShadow = true;
dirLight.shadow.mapSize.width = 2048;
dirLight.shadow.mapSize.height = 2048;
dirLight.shadow.camera.near = 2;
dirLight.shadow.camera.far = 120;
const shadowExtent = 30;
dirLight.shadow.camera.left = -shadowExtent;
dirLight.shadow.camera.right = shadowExtent;
dirLight.shadow.camera.top = shadowExtent;
dirLight.shadow.camera.bottom = -shadowExtent;
dirLight.shadow.bias = -0.0004;
scene.add(dirLight);
scene.add(dirLight.target);

// Procedural Roblox Classic Stud + Grid Texture
function createStudTexture(baseHex, studHex, gridLineHex = 'rgba(0,0,0,0.16)') {
  const c = document.createElement('canvas');
  c.width = 128;
  c.height = 128;
  const ctx = c.getContext('2d');
  ctx.fillStyle = baseHex;
  ctx.fillRect(0, 0, 128, 128);

  // Subtle plastic bevel & grid lines
  ctx.strokeStyle = gridLineHex;
  ctx.lineWidth = 4;
  ctx.strokeRect(1, 1, 126, 126);

  // Circular Roblox stud
  ctx.fillStyle = studHex;
  ctx.beginPath();
  ctx.arc(64, 64, 24, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = 'rgba(255,255,255,0.28)';
  ctx.lineWidth = 4;
  ctx.beginPath();
  ctx.arc(61, 61, 22, Math.PI * 0.9, Math.PI * 1.85);
  ctx.stroke();

  const tex = new THREE.CanvasTexture(c);
  tex.wrapS = THREE.RepeatWrapping;
  tex.wrapT = THREE.RepeatWrapping;
  tex.anisotropy = 4;
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

// Conveyor Belt animated chevron texture
function createConveyorTexture() {
  const c = document.createElement('canvas');
  c.width = 128;
  c.height = 128;
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#1e293b';
  ctx.fillRect(0, 0, 128, 128);

  // Side rails
  ctx.fillStyle = '#475569';
  ctx.fillRect(0, 0, 12, 128);
  ctx.fillRect(116, 0, 12, 128);

  // Yellow directional arrows pointing along -Z/+X scroll
  ctx.strokeStyle = '#facc15';
  ctx.lineWidth = 10;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  for (const yOff of [32, 96]) {
    ctx.beginPath();
    ctx.moveTo(32, yOff + 16);
    ctx.lineTo(64, yOff - 14);
    ctx.lineTo(96, yOff + 16);
    ctx.stroke();
  }

  const tex = new THREE.CanvasTexture(c);
  tex.wrapS = THREE.RepeatWrapping;
  tex.wrapT = THREE.RepeatWrapping;
  tex.repeat.set(1, 7);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

function createPriceSignSprite(title, costText, bgColor = '#16a34a') {
  const c = document.createElement('canvas');
  c.width = 360;
  c.height = 140;
  const ctx = c.getContext('2d');

  ctx.fillStyle = 'rgba(15, 23, 42, 0.86)';
  ctx.beginPath();
  ctx.roundRect(8, 8, 344, 124, 24);
  ctx.fill();

  ctx.strokeStyle = bgColor;
  ctx.lineWidth = 6;
  ctx.beginPath();
  ctx.roundRect(8, 8, 344, 124, 24);
  ctx.stroke();

  ctx.fillStyle = '#ffffff';
  ctx.font = 'bold 28px system-ui, sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText(title, 180, 56);

  ctx.fillStyle = '#4ade80';
  ctx.font = '900 36px system-ui, sans-serif';
  ctx.fillText(costText, 180, 106);

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  const sprite = new THREE.Sprite(new THREE.SpriteMaterial({ map: tex, transparent: true }));
  sprite.scale.set(4.0, 1.55, 1);
  return sprite;
}

function createBlockyFaceTexture() {
  const c = document.createElement('canvas');
  c.width = 128;
  c.height = 128;
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#fffefa';
  ctx.fillRect(0, 0, 128, 128);

  ctx.fillStyle = '#1e293b';
  ctx.beginPath();
  ctx.ellipse(40, 56, 15, 19, -0.18, 0, Math.PI * 2);
  ctx.fill();
  ctx.beginPath();
  ctx.ellipse(88, 56, 15, 19, 0.18, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#ffffff';
  ctx.beginPath();
  ctx.arc(43, 52, 5.5, 0, Math.PI * 2);
  ctx.arc(91, 52, 5.5, 0, Math.PI * 2);
  ctx.fill();

  ctx.fillStyle = '#0f172a';
  ctx.beginPath();
  ctx.ellipse(64, 75, 8, 5.5, 0, 0, Math.PI * 2);
  ctx.fill();

  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 5;
  ctx.lineCap = 'round';
  ctx.beginPath();
  ctx.arc(64, 83, 13, 0.15 * Math.PI, 0.85 * Math.PI);
  ctx.stroke();

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

// ---------------------------------------------------------------------------
// 2. CANNON-ES PHYSICS WORLD
// ---------------------------------------------------------------------------
const world = new CANNON.World({
  gravity: new CANNON.Vec3(0, -28, 0)
});
world.broadphase = new CANNON.SAPBroadphase(world);
world.defaultContactMaterial.friction = 0.25;
world.defaultContactMaterial.restitution = 0.05;

const playerPhysMat = new CANNON.Material('player');
const groundPhysMat = new CANNON.Material('ground');
const cratePhysMat = new CANNON.Material('crate');

world.addContactMaterial(new CANNON.ContactMaterial(playerPhysMat, groundPhysMat, { friction: 0.0, restitution: 0.0 }));
world.addContactMaterial(new CANNON.ContactMaterial(playerPhysMat, cratePhysMat, { friction: 0.02, restitution: 0.0 }));
world.addContactMaterial(new CANNON.ContactMaterial(cratePhysMat, groundPhysMat, { friction: 0.35, restitution: 0.05 }));

const syncedMeshes = [];
const movingPlatforms = [];
const movingObstacles = [];
const killBricks = [];
const collectibles = [];
const checkpoints = [];
const shatterPieces = [];
let trophyZone = null;

function addStaticBlock({ x, y, z, w, h, d, color, studColor = null, kind = 'solid', emissive = 0x000000, emissiveIntensity = 0, studScale = 0.8 }) {
  const hexStr = '#' + color.toString(16).padStart(6, '0');
  const studStr = studColor ? '#' + studColor.toString(16).padStart(6, '0') : 'rgba(255,255,255,0.20)';
  const tex = createStudTexture(hexStr, studStr);
  tex.repeat.set(Math.max(1, Math.round(w * studScale)), Math.max(1, Math.round(d * studScale)));

  const mat = new THREE.MeshStandardMaterial({
    map: tex,
    roughness: kind === 'kill' ? 0.25 : 0.55,
    metalness: kind === 'trophy' ? 0.45 : 0.06,
    emissive: new THREE.Color(emissive),
    emissiveIntensity
  });

  const mesh = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat);
  mesh.position.set(x, y, z);
  mesh.castShadow = true;
  mesh.receiveShadow = true;
  scene.add(mesh);

  const body = new CANNON.Body({
    mass: 0,
    material: groundPhysMat,
    position: new CANNON.Vec3(x, y, z)
  });
  body.addShape(new CANNON.Box(new CANNON.Vec3(w / 2, h / 2, d / 2)));
  body.userData = { kind };
  world.addBody(body);

  return { mesh, body, mat };
}

function addBlockyTree(x, y, z) {
  const group = new THREE.Group();
  const trunk = new THREE.Mesh(
    new THREE.BoxGeometry(0.9, 2.8, 0.9),
    new THREE.MeshStandardMaterial({ color: 0x78350f, roughness: 0.8 })
  );
  trunk.position.y = 1.4;
  trunk.castShadow = true;
  trunk.receiveShadow = true;
  group.add(trunk);

  const leafTex = createStudTexture('#22c55e', '#4ade80');
  leafTex.repeat.set(2, 2);
  const leafMat = new THREE.MeshStandardMaterial({ map: leafTex, roughness: 0.65 });
  const c1 = new THREE.Mesh(new THREE.BoxGeometry(3.0, 2.2, 3.0), leafMat);
  c1.position.y = 3.6;
  c1.castShadow = true;
  c1.receiveShadow = true;
  const c2 = new THREE.Mesh(new THREE.BoxGeometry(2.0, 1.5, 2.0), leafMat);
  c2.position.y = 5.2;
  c2.castShadow = true;
  group.add(c1, c2);

  group.position.set(x, y, z);
  scene.add(group);

  const body = new CANNON.Body({ mass: 0, material: groundPhysMat, position: new CANNON.Vec3(x, y + 1.4, z) });
  body.addShape(new CANNON.Box(new CANNON.Vec3(0.45, 1.4, 0.45)));
  world.addBody(body);
}

function addStarCollectible(x, y, z) {
  const group = new THREE.Group();
  const gem = new THREE.Mesh(
    new THREE.OctahedronGeometry(0.62, 0),
    new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xf59e0b, emissiveIntensity: 0.45, roughness: 0.2, metalness: 0.65 })
  );
  gem.castShadow = true;
  group.add(gem);
  const ring = new THREE.Mesh(
    new THREE.TorusGeometry(0.84, 0.07, 8, 20),
    new THREE.MeshBasicMaterial({ color: 0xfef08a })
  );
  ring.rotation.x = Math.PI / 2;
  group.add(ring);
  group.position.set(x, y, z);
  scene.add(group);
  collectibles.push({ mesh: group, baseY: y, collected: false });
}

function addCheckpointPad(cpNum, x, y, z, color) {
  addStaticBlock({ x, y, z, w: 4.4, h: 0.55, d: 4.4, color, emissive: color, emissiveIntensity: 0.16 });
  const pole = new THREE.Mesh(
    new THREE.CylinderGeometry(0.09, 0.09, 2.8, 8),
    new THREE.MeshStandardMaterial({ color: 0x0f172a })
  );
  pole.position.set(x + 1.7, y + 1.65, z - 1.7);
  pole.castShadow = true;
  scene.add(pole);

  const flagMat = new THREE.MeshStandardMaterial({
    color: cpNum === 1 ? 0x22c55e : 0xef4444,
    emissive: cpNum === 1 ? 0x16a34a : 0x991b1b,
    emissiveIntensity: 0.35
  });
  const flag = new THREE.Mesh(new THREE.BoxGeometry(1.2, 0.72, 0.14), flagMat);
  flag.position.set(x + 2.3, y + 2.55, z - 1.7);
  flag.castShadow = true;
  scene.add(flag);

  checkpoints.push({
    num: cpNum,
    pos: new THREE.Vector3(x, y + 2.0, z),
    flagMat,
    activated: cpNum === 1
  });
}

// ---------------------------------------------------------------------------
// 3. CLASSIC ROBLOX BASEPLATE (160x160 GRID/STUDS) + FLOATING OBBY + TYCOON
// ---------------------------------------------------------------------------
// Vast Classic Roblox Slate-Gray Studded Baseplate
addStaticBlock({
  x: 0,
  y: -1.0,
  z: 0,
  w: 160,
  h: 2.0,
  d: 160,
  color: 0x94a3b8,
  studColor: '#cbd5e1',
  studScale: 0.5
});

// Lush Green Spawn Park Plaza on Baseplate
addStaticBlock({ x: 0, y: 0.15, z: 6, w: 18, h: 0.3, d: 18, color: 0x4ade80, studColor: '#22c55e' });
addCheckpointPad(1, 0, 0.45, 8, 0x22c55e);

addBlockyTree(-7, 0.3, 12);
addBlockyTree(7, 0.3, 12);
addBlockyTree(-12, 0.3, -2);

// Signposts pointing toward Obby (-Z) and Tycoon (+X)
const obbySign = createPriceSignSprite('ZONA OBBY MELAYANG', 'Lurus (-Z) ▲', '#ec4899');
obbySign.position.set(-4.5, 3.0, 0.5);
scene.add(obbySign);

const tycoonSign = createPriceSignSprite('PABRIK TYCOON', 'Ke Kanan (+X) ▶', '#10b981');
tycoonSign.position.set(9.5, 3.0, 6.0);
scene.add(tycoonSign);

// ---------------- FLOATING SKY OBBY COURSE (-Z, High in the Air!) ----------------
// Entry Staircase rising off the Baseplate into the sky
for (let s = 0; s < 4; s++) {
  addStaticBlock({
    x: 0,
    y: 1.0 + s * 1.4,
    z: -4 - s * 3.8,
    w: 4.4,
    h: 0.7,
    d: 3.0,
    color: [0x22d3ee, 0xa855f7, 0xec4899, 0xfacc15][s],
    emissive: [0x06b6d4, 0x9333ea, 0xdb2777, 0xeab308][s],
    emissiveIntensity: 0.25
  });
}
addStarCollectible(0, 7.2, -15.4);

// Checkpoint 2 in Sky
addCheckpointPad(2, 0, 6.4, -22, 0x06b6d4);

// Sky Obby Stage 2: Neon Platform with Back-and-Forth Moving Pusher + Kill Bricks!
addStaticBlock({
  x: 0,
  y: 6.4,
  z: -33,
  w: 6.2,
  h: 0.8,
  d: 14.0,
  color: 0x3b82f6,
  emissive: 0x2563eb,
  emissiveIntensity: 0.22
});

// Two glowing Red Kill Bricks across the neon bridge (touch = shatter + respawn!)
const kb1 = addStaticBlock({
  x: 0, y: 7.05, z: -29.5, w: 6.0, h: 0.55, d: 1.3,
  color: 0xff1f1f, studColor: '#ff7070', kind: 'kill', emissive: 0xff0000, emissiveIntensity: 0.75
});
killBricks.push(kb1.mat);

const kb2 = addStaticBlock({
  x: 0, y: 7.05, z: -36.5, w: 6.0, h: 0.55, d: 1.3,
  color: 0xff1f1f, studColor: '#ff7070', kind: 'kill', emissive: 0xff0000, emissiveIntensity: 0.75
});
killBricks.push(kb2.mat);

// Back-and-Forth Moving Obstacle Block sweeping across the neon walkway
const sweeper = addStaticBlock({
  x: 0, y: 7.9, z: -33.0, w: 2.2, h: 2.0, d: 1.8,
  color: 0xf97316, emissive: 0xea580c, emissiveIntensity: 0.35
});
movingObstacles.push({
  mesh: sweeper.mesh,
  body: sweeper.body,
  basePos: new THREE.Vector3(0, 7.9, -33.0),
  axis: 'x',
  amp: 2.3,
  speed: 2.3
});
addStarCollectible(0, 8.2, -33.0);

// Sky Obby Stage 3: Moving Floating Neon Platforms
for (let m = 0; m < 2; m++) {
  const pz = -43.5 - m * 6.5;
  const plat = addStaticBlock({
    x: 0,
    y: 7.2 + m * 1.2,
    z: pz,
    w: 3.8,
    h: 0.75,
    d: 3.8,
    color: m === 0 ? 0xa3e635 : 0xf472b6,
    emissive: m === 0 ? 0x65a30d : 0xdb2777,
    emissiveIntensity: 0.28
  });
  movingPlatforms.push({
    mesh: plat.mesh,
    body: plat.body,
    basePos: new THREE.Vector3(0, 7.2 + m * 1.2, pz),
    axis: 'x',
    amp: 3.4,
    speed: 1.65 + m * 0.4,
    dirSign: m === 0 ? 1 : -1
  });
}
addStarCollectible(0, 10.2, -50.0);

// Checkpoint 3 High in Sky
addCheckpointPad(3, 0, 9.2, -56.5, 0xa855f7);

// Sky Obby Stage 4: Bouncy Cyan Trampoline -> Summit Victory Island
addStaticBlock({
  x: 0, y: 9.2, z: -63.0, w: 4.5, h: 0.7, d: 4.5,
  color: 0x06b6d4, kind: 'bounce', emissive: 0x0891b2, emissiveIntensity: 0.45
});
addStarCollectible(0, 14.5, -67.5);

// Floating Summit Island + Golden Trophy
addStaticBlock({
  x: 0, y: 14.6, z: -72.0, w: 8.5, h: 1.2, d: 8.5,
  color: 0xfef08a, studColor: '#facc15', emissive: 0xf59e0b, emissiveIntensity: 0.16
});
addCheckpointPad(4, 0, 15.5, -69.5, 0xf59e0b);

const trophyGroup = new THREE.Group();
const trophyBase = new THREE.Mesh(
  new THREE.BoxGeometry(1.6, 0.55, 1.6),
  new THREE.MeshStandardMaterial({ color: 0xb45309, metalness: 0.5, roughness: 0.3 })
);
const trophyCup = new THREE.Mesh(
  new THREE.CylinderGeometry(0.85, 0.42, 1.5, 12),
  new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xf59e0b, emissiveIntensity: 0.5, metalness: 0.8, roughness: 0.2 })
);
trophyCup.position.y = 1.0;
trophyGroup.add(trophyBase, trophyCup);
trophyGroup.position.set(0, 15.7, -73.8);
scene.add(trophyGroup);
trophyZone = { pos: new THREE.Vector3(0, 16.2, -73.8), reached: false };

// Floating Low-Poly Clouds around the Sky Obby
for (let i = 0; i < 10; i++) {
  const cloud = new THREE.Mesh(
    new THREE.BoxGeometry(6 + (i % 3) * 3, 1.4, 4),
    new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.95 })
  );
  cloud.position.set(-34 + (i % 5) * 18, 22 + (i % 3) * 4, -10 - i * 8);
  scene.add(cloud);
}

// ---------------------------------------------------------------------------
// 4. TYCOON FACTORY ZONE (+X SIDE OF BASEPLATE: x = 22..46, z = -4..16)
// ---------------------------------------------------------------------------
const TYCOON_ORIGIN_X = 32;
const TYCOON_ORIGIN_Z = 6;

// Tycoon Plot Floor Pad
addStaticBlock({
  x: TYCOON_ORIGIN_X, y: 0.12, z: TYCOON_ORIGIN_Z,
  w: 22, h: 0.26, d: 20, color: 0xe2e8f0, studColor: '#cbd5e1'
});

// Conveyor Belt running along -X -> +X from x=24 to x=39 at z=6
const CONVEYOR_MIN_X = 24;
const CONVEYOR_MAX_X = 38.5;
const CONVEYOR_Z = 6;
const conveyorTex = createConveyorTexture();
const conveyorMesh = new THREE.Mesh(
  new THREE.BoxGeometry(15.5, 0.36, 2.8),
  new THREE.MeshStandardMaterial({ map: conveyorTex, roughness: 0.5 })
);
conveyorMesh.position.set(31.25, 0.44, CONVEYOR_Z);
conveyorMesh.receiveShadow = true;
conveyorMesh.castShadow = true;
scene.add(conveyorMesh);

const conveyorBody = new CANNON.Body({
  mass: 0,
  material: groundPhysMat,
  position: new CANNON.Vec3(31.25, 0.44, CONVEYOR_Z)
});
conveyorBody.addShape(new CANNON.Box(new CANNON.Vec3(7.75, 0.18, 1.4)));
conveyorBody.userData = { kind: 'conveyor' };
world.addBody(conveyorBody);

// Collector Machine at end of Conveyor (x = 40.0, z = 6)
addStaticBlock({
  x: 40.2, y: 1.4, z: CONVEYOR_Z, w: 2.6, h: 2.6, d: 3.4,
  color: 0x16a34a, emissive: 0x22c55e, emissiveIntensity: 0.28
});
const collectorPortal = new THREE.Mesh(
  new THREE.BoxGeometry(0.4, 1.8, 2.5),
  new THREE.MeshStandardMaterial({ color: 0x4ade80, emissive: 0x22c55e, emissiveIntensity: 0.9 })
);
collectorPortal.position.set(38.9, 1.3, CONVEYOR_Z);
scene.add(collectorPortal);
const collectorSign = createPriceSignSprite('KOLEKTOR CASH', 'Jual Otomatis!', '#22c55e');
collectorSign.position.set(40.2, 4.0, CONVEYOR_Z);
scene.add(collectorSign);

// Tycoon State
let cash = 25;
let tycoonMultiplier = 1;
const droppedBlocks = []; // { mesh, body, value, upgraded }
const activeDroppers = []; // { x, z, color, value, timer, interval }

function updateCashUI() {
  cashText.textContent = `$${cash}`;
  updateLeaderboardUI(starsCollected, cash);
}
updateCashUI();

function createDropperMachine(x, z, color, value, interval = 1.65) {
  const group = new THREE.Group();
  const leg = new THREE.Mesh(
    new THREE.BoxGeometry(0.9, 3.2, 0.9),
    new THREE.MeshStandardMaterial({ color: 0x334155, roughness: 0.5 })
  );
  leg.position.set(0, 1.6, -1.6);
  leg.castShadow = true;

  const arm = new THREE.Mesh(
    new THREE.BoxGeometry(1.5, 0.85, 2.2),
    new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: 0.18, roughness: 0.45 })
  );
  arm.position.set(0, 3.1, -0.7);
  arm.castShadow = true;

  const spout = new THREE.Mesh(
    new THREE.CylinderGeometry(0.42, 0.34, 0.6, 10),
    new THREE.MeshStandardMaterial({ color: 0x0f172a })
  );
  spout.position.set(0, 2.5, 0);
  group.add(leg, arm, spout);
  group.position.set(x, 0.25, z);
  scene.add(group);

  activeDroppers.push({ x, z, color, value, timer: 0.5, interval });
}

// Starter Dropper #1 active right away!
createDropperMachine(25.2, CONVEYOR_Z, 0x3b82f6, 10, 1.55);

function spawnDroppedBlock(x, z, color, value) {
  // Cap max live cubes for smooth 60fps performance
  if (droppedBlocks.length > 26) {
    const oldest = droppedBlocks.shift();
    scene.remove(oldest.mesh);
    world.removeBody(oldest.body);
  }
  const mesh = new THREE.Mesh(
    new THREE.BoxGeometry(0.76, 0.76, 0.76),
    new THREE.MeshStandardMaterial({ color, roughness: 0.35 })
  );
  mesh.castShadow = true;
  mesh.receiveShadow = true;
  scene.add(mesh);

  const body = new CANNON.Body({
    mass: 1.5,
    material: cratePhysMat,
    position: new CANNON.Vec3(x, 2.3, z)
  });
  body.addShape(new CANNON.Box(new CANNON.Vec3(0.38, 0.38, 0.38)));
  world.addBody(body);
  droppedBlocks.push({ mesh, body, value, upgraded: false });
}

// Laser Upgrader Gate Flag
let hasUpgraderGate = false;
const UPGRADER_X = 33.5;

// Green Floor Pressure Plates (Tombol Injak Hijau + Label Harga!)
const tycoonPads = [];
function addPressurePlate({ id, title, cost, x, z, onBuy }) {
  const plateMesh = new THREE.Mesh(
    new THREE.BoxGeometry(2.5, 0.22, 2.5),
    new THREE.MeshStandardMaterial({
      color: 0x22c55e,
      emissive: 0x16a34a,
      emissiveIntensity: 0.5,
      roughness: 0.35
    })
  );
  plateMesh.position.set(x, 0.36, z);
  plateMesh.receiveShadow = true;
  scene.add(plateMesh);

  const sign = createPriceSignSprite(title, `$${cost}`, '#22c55e');
  sign.position.set(x, 2.05, z);
  scene.add(sign);

  tycoonPads.push({ id, title, cost, x, z, plateMesh, sign, bought: false, lastWarn: 0, onBuy });
}

addPressurePlate({
  id: 'walls',
  title: 'Dinding Pabrik',
  cost: 30,
  x: 25.0,
  z: 11.5,
  onBuy: () => {
    addStaticBlock({ x: 32, y: 2.2, z: -3.5, w: 22, h: 4.0, d: 0.9, color: 0x64748b, studColor: '#94a3b8' });
    addStaticBlock({ x: 42.5, y: 2.2, z: 6.0, w: 0.9, h: 4.0, d: 20, color: 0x64748b, studColor: '#94a3b8' });
    addStaticBlock({ x: 32, y: 2.2, z: 15.5, w: 22, h: 4.0, d: 0.9, color: 0x64748b, studColor: '#94a3b8' });
    showToast('UPGRADE DIBELI!', 'Dinding Pabrik Roblox Terbangun!', '#4ade80');
  }
});

addPressurePlate({
  id: 'dropper2',
  title: 'Dropper Stroberi',
  cost: 60,
  x: 29.0,
  z: 11.5,
  onBuy: () => {
    createDropperMachine(28.8, CONVEYOR_Z, 0xf43f5e, 18, 1.45);
    showToast('MESIN BARU!', 'Dropper Stroberi (+$18/balok)', '#f472b6');
  }
});

addPressurePlate({
  id: 'upgrader',
  title: 'Laser Pengganda x2',
  cost: 110,
  x: 33.0,
  z: 11.5,
  onBuy: () => {
    hasUpgraderGate = true;
    tycoonMultiplier = 2;
    addStaticBlock({ x: UPGRADER_X, y: 1.8, z: CONVEYOR_Z - 1.5, w: 0.6, h: 3.2, d: 0.6, color: 0x06b6d4 });
    addStaticBlock({ x: UPGRADER_X, y: 1.8, z: CONVEYOR_Z + 1.5, w: 0.6, h: 3.2, d: 0.6, color: 0x06b6d4 });
    addStaticBlock({ x: UPGRADER_X, y: 3.5, z: CONVEYOR_Z, w: 0.8, h: 0.6, d: 3.6, color: 0x06b6d4, emissive: 0x06b6d4, emissiveIntensity: 0.5 });
    const beam = new THREE.Mesh(
      new THREE.BoxGeometry(0.18, 2.5, 2.5),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee, transparent: true, opacity: 0.45 })
    );
    beam.position.set(UPGRADER_X, 1.8, CONVEYOR_Z);
    scene.add(beam);
    showToast('LASER x2 AKTIF!', 'Semua balok jadi bernilai 2x lipat!', '#22d3ee');
  }
});

addPressurePlate({
  id: 'dropper3',
  title: 'Dropper Berlian',
  cost: 180,
  x: 37.0,
  z: 11.5,
  onBuy: () => {
    createDropperMachine(31.8, CONVEYOR_Z, 0x06b6d4, 35, 1.35);
    showToast('DROPPER BERLIAN!', '+$35 per balok ke Kolektor!', '#38bdf8');
  }
});

addPressurePlate({
  id: 'statue',
  title: 'Menara Raja Blox',
  cost: 280,
  x: 37.0,
  z: 1.0,
  onBuy: () => {
    addStaticBlock({ x: 32, y: 1.0, z: 0.5, w: 3.2, h: 1.6, d: 3.2, color: 0xf59e0b, studColor: '#fde047' });
    addStarCollectible(32, 3.0, 0.5);
    showToast('STAGE CLEARED!', 'Menara Raja Blox Selesai — Ambil Koin!', '#fde047');
  }
});

// ---------------------------------------------------------------------------
// 5. ARTICULATED ROBLOX BLOCKY CHARACTER + SHATTER ON KILL BRICK
// ---------------------------------------------------------------------------
function createBlockyAvatar() {
  const root = new THREE.Group();
  const darkFur = new THREE.MeshStandardMaterial({ color: 0x1e293b, roughness: 0.65 });
  const jacketMat = new THREE.MeshStandardMaterial({ color: activeOutfit.main, roughness: 0.55 });
  const accentMat = new THREE.MeshStandardMaterial({ color: activeOutfit.accent, roughness: 0.4 });
  const whiteMat = new THREE.MeshStandardMaterial({ color: 0xfffefa, roughness: 0.6 });

  const torso = new THREE.Mesh(new THREE.BoxGeometry(1.0, 1.12, 0.54), jacketMat);
  torso.position.y = 0.22;
  torso.castShadow = true;
  torso.receiveShadow = true;
  root.add(torso);

  const emblem = new THREE.Mesh(new THREE.BoxGeometry(0.32, 0.32, 0.08), accentMat);
  emblem.position.set(0, 0.30, -0.28);
  root.add(emblem);

  const leftArmPivot = new THREE.Group();
  leftArmPivot.position.set(-0.73, 0.70, 0);
  const leftArmMesh = new THREE.Mesh(new THREE.BoxGeometry(0.42, 1.04, 0.44), darkFur);
  leftArmMesh.position.y = -0.44;
  leftArmMesh.castShadow = true;
  leftArmPivot.add(leftArmMesh);
  root.add(leftArmPivot);

  const rightArmPivot = new THREE.Group();
  rightArmPivot.position.set(0.73, 0.70, 0);
  const rightArmMesh = new THREE.Mesh(new THREE.BoxGeometry(0.42, 1.04, 0.44), darkFur);
  rightArmMesh.position.y = -0.44;
  rightArmMesh.castShadow = true;
  rightArmPivot.add(rightArmMesh);
  root.add(rightArmPivot);

  const leftLegPivot = new THREE.Group();
  leftLegPivot.position.set(-0.26, -0.34, 0);
  const leftLegMesh = new THREE.Mesh(new THREE.BoxGeometry(0.44, 0.96, 0.46), darkFur);
  leftLegMesh.position.y = -0.48;
  leftLegMesh.castShadow = true;
  leftLegPivot.add(leftLegMesh);
  root.add(leftLegPivot);

  const rightLegPivot = new THREE.Group();
  rightLegPivot.position.set(0.26, -0.34, 0);
  const rightLegMesh = new THREE.Mesh(new THREE.BoxGeometry(0.44, 0.96, 0.46), darkFur);
  rightLegMesh.position.y = -0.48;
  rightLegMesh.castShadow = true;
  rightLegPivot.add(rightLegMesh);
  root.add(rightLegPivot);

  const headGroup = new THREE.Group();
  headGroup.position.set(0, 1.18, 0);
  const headCyl = new THREE.Mesh(new THREE.CylinderGeometry(0.43, 0.43, 0.76, 16), whiteMat);
  headCyl.castShadow = true;
  headGroup.add(headCyl);

  const facePlane = new THREE.Mesh(
    new THREE.PlaneGeometry(0.62, 0.62),
    new THREE.MeshBasicMaterial({ map: createBlockyFaceTexture() })
  );
  facePlane.position.set(0, 0, -0.435);
  facePlane.rotation.y = Math.PI;
  headGroup.add(facePlane);

  const earL = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.24, 0.22), darkFur);
  earL.position.set(-0.34, 0.42, 0);
  const earR = earL.clone();
  earR.position.x = 0.34;
  headGroup.add(earL, earR);

  if (accessoryId === 'crown') {
    const crown = new THREE.Mesh(new THREE.CylinderGeometry(0.32, 0.28, 0.28, 6), new THREE.MeshStandardMaterial({ color: 0xfacc15, metalness: 0.6, roughness: 0.2 }));
    crown.position.y = 0.52;
    headGroup.add(crown);
  } else if (accessoryId === 'chef_hat') {
    const hat = new THREE.Mesh(new THREE.CylinderGeometry(0.38, 0.30, 0.48, 12), whiteMat);
    hat.position.y = 0.58;
    headGroup.add(hat);
  } else if (accessoryId === 'explorer_hat') {
    const brim = new THREE.Mesh(new THREE.CylinderGeometry(0.62, 0.62, 0.08, 12), new THREE.MeshStandardMaterial({ color: 0xd4a373 }));
    brim.position.y = 0.40;
    const top = new THREE.Mesh(new THREE.BoxGeometry(0.56, 0.32, 0.56), new THREE.MeshStandardMaterial({ color: 0xbc8a5f }));
    top.position.y = 0.58;
    headGroup.add(brim, top);
  } else if (accessoryId === 'wizard_hat') {
    const brim = new THREE.Mesh(new THREE.CylinderGeometry(0.60, 0.60, 0.08, 12), new THREE.MeshStandardMaterial({ color: 0x7c3aed }));
    brim.position.y = 0.40;
    const cone = new THREE.Mesh(new THREE.ConeGeometry(0.36, 0.72, 10), new THREE.MeshStandardMaterial({ color: 0x5b21b6 }));
    cone.position.y = 0.74;
    headGroup.add(brim, cone);
  } else if (accessoryId === 'ninja_band') {
    const band = new THREE.Mesh(new THREE.CylinderGeometry(0.45, 0.45, 0.14, 16), new THREE.MeshStandardMaterial({ color: 0xef4444 }));
    band.position.y = 0.22;
    headGroup.add(band);
  } else if (accessoryId === 'cyber_visor' || accessoryId === 'star_glasses') {
    const visorColor = accessoryId === 'cyber_visor' ? 0x06b6d4 : 0xfacc15;
    const visor = new THREE.Mesh(new THREE.BoxGeometry(0.68, 0.18, 0.14), new THREE.MeshStandardMaterial({ color: visorColor, emissive: visorColor, emissiveIntensity: 0.35 }));
    visor.position.set(0, 0.06, -0.44);
    headGroup.add(visor);
  } else if (accessoryId === 'gamer_headset') {
    const hsMat = new THREE.MeshStandardMaterial({ color: 0x06b6d4 });
    const cupL = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.30, 0.28), hsMat);
    cupL.position.set(-0.48, 0, 0);
    const cupR = cupL.clone();
    cupR.position.x = 0.48;
    const arc = new THREE.Mesh(new THREE.BoxGeometry(0.98, 0.10, 0.14), hsMat);
    arc.position.y = 0.44;
    headGroup.add(cupL, cupR, arc);
  } else if (accessoryId === 'angel_halo') {
    const halo = new THREE.Mesh(new THREE.TorusGeometry(0.36, 0.06, 8, 20), new THREE.MeshStandardMaterial({ color: 0xfde047, emissive: 0xfacc15, emissiveIntensity: 0.6 }));
    halo.rotation.x = Math.PI / 2;
    halo.position.y = 0.72;
    headGroup.add(halo);
  } else if (accessoryId === 'astronaut') {
    const dome = new THREE.Mesh(new THREE.SphereGeometry(0.58, 16, 12), new THREE.MeshStandardMaterial({ color: 0x7dd3fc, transparent: true, opacity: 0.35, roughness: 0.1 }));
    headGroup.add(dome);
  }

  root.add(headGroup);
  scene.add(root);

  return { root, headGroup, leftArmPivot, rightArmPivot, leftLegPivot, rightLegPivot };
}

const avatar = createBlockyAvatar();

const playerBody = new CANNON.Body({
  mass: 5,
  material: playerPhysMat,
  fixedRotation: true,
  linearDamping: 0.04,
  position: new CANNON.Vec3(0, 2.4, 8)
});
playerBody.addShape(new CANNON.Sphere(0.46), new CANNON.Vec3(0, -0.82, 0));
playerBody.addShape(new CANNON.Box(new CANNON.Vec3(0.45, 0.75, 0.38)), new CANNON.Vec3(0, 0.25, 0));
world.addBody(playerBody);

let activeCheckpoint = checkpoints[0].pos.clone();
let lastGroundedTime = 0;
let jumpBufferTime = -999;
let walkPhase = 0;
let currentYaw = 0;
let isShattered = false;
let respawnAtTime = 0;

function triggerShatterDeath() {
  if (isShattered) return;
  isShattered = true;
  respawnAtTime = performance.now() + 1150;
  avatar.root.visible = false;
  playerBody.velocity.set(0, 0, 0);
  showToast('OUCH!', 'Kena Kill Brick — Respawn...', '#f87171');

  const pieceColors = [0xfffefa, activeOutfit.main, 0x1e293b, activeOutfit.accent];
  for (let i = 0; i < 10; i++) {
    const col = pieceColors[i % pieceColors.length];
    const pMesh = new THREE.Mesh(
      new THREE.BoxGeometry(0.44, 0.44, 0.44),
      new THREE.MeshStandardMaterial({ color: col, roughness: 0.5 })
    );
    pMesh.castShadow = true;
    scene.add(pMesh);

    const pBody = new CANNON.Body({
      mass: 1.5,
      material: cratePhysMat,
      position: new CANNON.Vec3(
        playerBody.position.x + (Math.random() - 0.5) * 0.6,
        playerBody.position.y + (Math.random() - 0.2) * 0.8,
        playerBody.position.z + (Math.random() - 0.5) * 0.6
      )
    });
    pBody.addShape(new CANNON.Box(new CANNON.Vec3(0.22, 0.22, 0.22)));
    pBody.velocity.set((Math.random() - 0.5) * 14, 6 + Math.random() * 9, (Math.random() - 0.5) * 14);
    pBody.angularVelocity.set(Math.random() * 10, Math.random() * 10, Math.random() * 10);
    world.addBody(pBody);
    shatterPieces.push({ mesh: pMesh, body: pBody, expiresAt: performance.now() + 2400 });
  }
}

function respawnAtCheckpoint(title = 'RESET CHARACTER', sub = 'Kembali ke Checkpoint!', color = '#60a5fa') {
  isShattered = false;
  avatar.root.visible = true;
  playerBody.position.set(activeCheckpoint.x, activeCheckpoint.y + 0.9, activeCheckpoint.z);
  playerBody.velocity.set(0, 0, 0);
  if (title) showToast(title, sub, color);
}

const contactNormal = new CANNON.Vec3();
const upAxis = new CANNON.Vec3(0, 1, 0);
playerBody.addEventListener('collide', (event) => {
  if (isShattered) return;
  const { contact, body } = event;
  if (contact.bi.id === playerBody.id) {
    contact.ni.negate(contactNormal);
  } else {
    contactNormal.copy(contact.ni);
  }
  if (contactNormal.dot(upAxis) > 0.45) {
    lastGroundedTime = performance.now();
  }
  const kind = body?.userData?.kind;
  if (kind === 'bounce') {
    playerBody.velocity.y = 22.0;
    showToast('BOING!', 'Lompatan Super Trampolin!', '#38bdf8');
  } else if (kind === 'kill') {
    triggerShatterDeath();
  }
});

respawnBtn.addEventListener('click', () => respawnAtCheckpoint());
tpObbyBtn.addEventListener('click', () => {
  isShattered = false;
  avatar.root.visible = true;
  playerBody.position.set(0, 2.2, 2.5);
  playerBody.velocity.set(0, 0, 0);
  showToast('ZONA OBBY', 'Lompati rintangan melayang!', '#f472b6');
});
tpTycoonBtn.addEventListener('click', () => {
  isShattered = false;
  avatar.root.visible = true;
  playerBody.position.set(25.0, 2.2, 14.0);
  playerBody.velocity.set(0, 0, 0);
  showToast('ZONA TYCOON', 'Injak tombol hijau untuk upgrade!', '#4ade80');
});

// ---------------------------------------------------------------------------
// 6. INPUT CONTROLS: WASD + SPACE + RIGHT-CLICK ORBIT + SCROLL WHEEL ZOOM
// ---------------------------------------------------------------------------
const keys = { w: false, a: false, s: false, d: false };
let touchJoyX = 0;
let touchJoyY = 0;

window.addEventListener('keydown', (e) => {
  const k = e.key.toLowerCase();
  if (k === 'w' || e.key === 'ArrowUp') keys.w = true;
  if (k === 's' || e.key === 'ArrowDown') keys.s = true;
  if (k === 'a' || e.key === 'ArrowLeft') keys.a = true;
  if (k === 'd' || e.key === 'ArrowRight') keys.d = true;
  if (e.code === 'Space') {
    e.preventDefault();
    jumpBufferTime = performance.now();
  }
});

window.addEventListener('keyup', (e) => {
  const k = e.key.toLowerCase();
  if (k === 'w' || e.key === 'ArrowUp') keys.w = false;
  if (k === 's' || e.key === 'ArrowDown') keys.s = false;
  if (k === 'a' || e.key === 'ArrowLeft') keys.a = false;
  if (k === 'd' || e.key === 'ArrowRight') keys.d = false;
});

window.addEventListener('contextmenu', (e) => e.preventDefault());

let camYaw = 0;
let camPitch = 0.42;
let camDist = 10.0;
let targetCamDist = 10.0;
let isRightDragging = false;
let lastMouseX = 0;
let lastMouseY = 0;

canvas.addEventListener('mousedown', (e) => {
  canvas.focus();
  if (e.button === 2) {
    isRightDragging = true;
    lastMouseX = e.clientX;
    lastMouseY = e.clientY;
  }
});

window.addEventListener('mousemove', (e) => {
  if (!isRightDragging) return;
  const dx = e.clientX - lastMouseX;
  const dy = e.clientY - lastMouseY;
  lastMouseX = e.clientX;
  lastMouseY = e.clientY;
  camYaw -= dx * 0.0065;
  camPitch = Math.max(0.10, Math.min(1.18, camPitch + dy * 0.0055));
});

window.addEventListener('mouseup', (e) => {
  if (e.button === 2) isRightDragging = false;
});

canvas.addEventListener('wheel', (e) => {
  e.preventDefault();
  targetCamDist = Math.max(4.2, Math.min(24.0, targetCamDist + e.deltaY * 0.01));
}, { passive: false });

// Touch Controls Fallback
const joyBase = document.getElementById('joystick-base');
const joyKnob = document.getElementById('joystick-knob');
const jumpBtn = document.getElementById('jump-btn');
let joyTouchId = null;

function updateJoystickFromTouch(clientX, clientY) {
  const rect = joyBase.getBoundingClientRect();
  const cx = rect.left + rect.width / 2;
  const cy = rect.top + rect.height / 2;
  const maxR = rect.width * 0.36;
  const dx = clientX - cx;
  const dy = clientY - cy;
  const dist = Math.hypot(dx, dy);
  const clamped = dist > maxR && dist > 0 ? maxR / dist : 1;
  const kx = dx * clamped;
  const ky = dy * clamped;
  joyKnob.style.transform = `translate(calc(-50% + ${kx}px), calc(-50% + ${ky}px))`;
  touchJoyX = kx / maxR;
  touchJoyY = ky / maxR;
}

joyBase.addEventListener('touchstart', (e) => {
  e.preventDefault();
  if (joyTouchId === null && e.changedTouches.length > 0) {
    const t = e.changedTouches[0];
    joyTouchId = t.identifier;
    updateJoystickFromTouch(t.clientX, t.clientY);
  }
}, { passive: false });

joyBase.addEventListener('touchmove', (e) => {
  e.preventDefault();
  for (const t of e.changedTouches) {
    if (t.identifier === joyTouchId) updateJoystickFromTouch(t.clientX, t.clientY);
  }
}, { passive: false });

const resetJoystick = (e) => {
  for (const t of e.changedTouches) {
    if (t.identifier === joyTouchId) {
      joyTouchId = null;
      touchJoyX = 0;
      touchJoyY = 0;
      joyKnob.style.transform = 'translate(-50%, -50%)';
    }
  }
};
joyBase.addEventListener('touchend', resetJoystick);
joyBase.addEventListener('touchcancel', resetJoystick);

jumpBtn.addEventListener('touchstart', (e) => {
  e.preventDefault();
  jumpBufferTime = performance.now();
}, { passive: false });
jumpBtn.addEventListener('click', () => { jumpBufferTime = performance.now(); });

let orbitTouchId = null;
let prevTouchX = 0;
let prevTouchY = 0;
let prevPinchDist = null;

canvas.addEventListener('touchstart', (e) => {
  if (e.touches.length === 1 && orbitTouchId === null) {
    orbitTouchId = e.touches[0].identifier;
    prevTouchX = e.touches[0].clientX;
    prevTouchY = e.touches[0].clientY;
  } else if (e.touches.length === 2) {
    orbitTouchId = null;
    prevPinchDist = Math.hypot(
      e.touches[0].clientX - e.touches[1].clientX,
      e.touches[0].clientY - e.touches[1].clientY
    );
  }
}, { passive: true });

canvas.addEventListener('touchmove', (e) => {
  if (e.touches.length === 2 && prevPinchDist !== null) {
    const d = Math.hypot(
      e.touches[0].clientX - e.touches[1].clientX,
      e.touches[0].clientY - e.touches[1].clientY
    );
    targetCamDist = Math.max(4.2, Math.min(24.0, targetCamDist - (d - prevPinchDist) * 0.03));
    prevPinchDist = d;
    return;
  }
  for (const t of e.changedTouches) {
    if (t.identifier === orbitTouchId) {
      const dx = t.clientX - prevTouchX;
      const dy = t.clientY - prevTouchY;
      prevTouchX = t.clientX;
      prevTouchY = t.clientY;
      camYaw -= dx * 0.007;
      camPitch = Math.max(0.10, Math.min(1.18, camPitch + dy * 0.0055));
    }
  }
}, { passive: true });

canvas.addEventListener('touchend', (e) => {
  if (e.touches.length < 2) prevPinchDist = null;
  for (const t of e.changedTouches) {
    if (t.identifier === orbitTouchId) orbitTouchId = null;
  }
});

window.addEventListener('resize', () => {
  camera.aspect = window.innerWidth / window.innerHeight;
  camera.updateProjectionMatrix();
  renderer.setSize(window.innerWidth, window.innerHeight);
});

// ---------------------------------------------------------------------------
// 7. MAIN SIMULATION & RENDER LOOP
// ---------------------------------------------------------------------------
const camLookTarget = new THREE.Vector3(0, 2, 8);
let lastTime = performance.now();

function animate(now) {
  requestAnimationFrame(animate);
  const dt = Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000));
  lastTime = now;
  const elapsedSec = now / 1000;

  // 1. Shatter Timer Auto-Respawn
  if (isShattered && now >= respawnAtTime) {
    respawnAtCheckpoint('Respawn di Checkpoint!');
  }

  // Cleanup expired shatter debris
  for (let i = shatterPieces.length - 1; i >= 0; i--) {
    const p = shatterPieces[i];
    if (now >= p.expiresAt) {
      scene.remove(p.mesh);
      world.removeBody(p.body);
      shatterPieces.splice(i, 1);
    } else {
      p.mesh.position.copy(p.body.position);
      p.mesh.quaternion.copy(p.body.quaternion);
    }
  }

  // 2. Pulse Kill Bricks & Animate Moving Obstacles/Platforms
  const killPulse = 0.55 + Math.sin(elapsedSec * 5.0) * 0.30;
  for (const kMat of killBricks) kMat.emissiveIntensity = killPulse;

  for (const mp of movingPlatforms) {
    const dir = mp.dirSign || 1;
    const offset = Math.sin(elapsedSec * mp.speed) * mp.amp * dir;
    const nx = mp.basePos.x + (mp.axis === 'x' ? offset : 0);
    const nz = mp.basePos.z + (mp.axis === 'z' ? offset : 0);
    mp.body.position.set(nx, mp.basePos.y, nz);
    mp.mesh.position.set(nx, mp.basePos.y, nz);
  }

  for (const mo of movingObstacles) {
    const offset = Math.sin(elapsedSec * mo.speed) * mo.amp;
    const nx = mo.basePos.x + (mo.axis === 'x' ? offset : 0);
    mo.body.position.set(nx, mo.basePos.y, mo.basePos.z);
    mo.mesh.position.set(nx, mo.basePos.y, mo.basePos.z);
  }

  // 3. Tycoon Conveyor Belt Animation + Droppers + Collector + Pressure Plates
  conveyorTex.offset.y -= dt * 1.45;
  for (const dr of activeDroppers) {
    dr.timer -= dt;
    if (dr.timer <= 0) {
      dr.timer = dr.interval;
      spawnDroppedBlock(dr.x, dr.z, dr.color, dr.value);
    }
  }

  for (let i = droppedBlocks.length - 1; i >= 0; i--) {
    const blk = droppedBlocks[i];
    const bx = blk.body.position.x;
    const by = blk.body.position.y;
    const bz = blk.body.position.z;

    // Move along conveyor belt toward Collector (+X)
    if (bx >= CONVEYOR_MIN_X - 0.5 && bx <= CONVEYOR_MAX_X + 0.3 && Math.abs(bz - CONVEYOR_Z) < 1.5 && by < 1.4) {
      blk.body.velocity.x = 3.8;
      blk.body.velocity.z += (CONVEYOR_Z - bz) * 3.0 * dt;
    }

    // Laser Upgrader Gate Check
    if (hasUpgraderGate && !blk.upgraded && bx >= UPGRADER_X) {
      blk.upgraded = true;
      blk.value *= tycoonMultiplier;
      blk.mesh.material.color.setHex(0xfacc15);
      blk.mesh.material.emissive.setHex(0xf59e0b);
      blk.mesh.material.emissiveIntensity = 0.45;
    }

    // Reached Collector Machine!
    if (bx >= 38.6 && Math.abs(bz - CONVEYOR_Z) < 1.9) {
      cash += blk.value;
      updateCashUI();
      scene.remove(blk.mesh);
      world.removeBody(blk.body);
      droppedBlocks.splice(i, 1);
      continue;
    }

    blk.mesh.position.copy(blk.body.position);
    blk.mesh.quaternion.copy(blk.body.quaternion);
  }

  // Check Green Tycoon Pressure Plates
  if (!isShattered) {
    for (const pad of tycoonPads) {
      if (pad.bought) continue;
      const dist = Math.hypot(playerBody.position.x - pad.x, playerBody.position.z - pad.z);
      if (dist < 1.55 && playerBody.position.y < 2.8) {
        if (cash >= pad.cost) {
          cash -= pad.cost;
          updateCashUI();
          pad.bought = true;
          scene.remove(pad.plateMesh);
          scene.remove(pad.sign);
          pad.onBuy();
        } else if (now - pad.lastWarn > 1800) {
          pad.lastWarn = now;
          showToast('CASH KURANG!', `Butuh $${pad.cost} untuk ${pad.title}`, '#fbbf24');
        }
      }
    }
  }

  // 4. Player Movement & Physics Step
  if (!isShattered) {
    const rayFrom = new CANNON.Vec3(playerBody.position.x, playerBody.position.y - 0.75, playerBody.position.z);
    const rayTo = new CANNON.Vec3(playerBody.position.x, playerBody.position.y - 1.38, playerBody.position.z);
    const rayResult = new CANNON.RaycastResult();
    world.raycastClosest(rayFrom, rayTo, { skipBackfaces: true }, rayResult);
    if (rayResult.hasHit && rayResult.body && rayResult.body.id !== playerBody.id) {
      lastGroundedTime = now;
    }
    const isGrounded = (now - lastGroundedTime) < 130;

    let inputRight = (keys.d ? 1 : 0) - (keys.a ? 1 : 0) + touchJoyX;
    let inputForward = (keys.w ? 1 : 0) - (keys.s ? 1 : 0) - touchJoyY;
    const inputLen = Math.hypot(inputRight, inputForward);
    if (inputLen > 1) {
      inputRight /= inputLen;
      inputForward /= inputLen;
    }

    const moveSpeed = 9.4;
    const fwdX = -Math.sin(camYaw);
    const fwdZ = -Math.cos(camYaw);
    const rightX = Math.cos(camYaw);
    const rightZ = -Math.sin(camYaw);

    const wishVX = (fwdX * inputForward + rightX * inputRight) * moveSpeed;
    const wishVZ = (fwdZ * inputForward + rightZ * inputRight) * moveSpeed;

    const accel = isGrounded ? 16 : 8.5;
    playerBody.velocity.x += (wishVX - playerBody.velocity.x) * Math.min(1, accel * dt);
    playerBody.velocity.z += (wishVZ - playerBody.velocity.z) * Math.min(1, accel * dt);

    if ((now - jumpBufferTime) < 140 && isGrounded) {
      playerBody.velocity.y = 12.8;
      jumpBufferTime = -999;
      lastGroundedTime = 0;
    }

    world.step(1 / 60, dt, 3);

    if (playerBody.position.y < -12) {
      respawnAtCheckpoint('JATUH!', 'Kembali ke Checkpoint terakhir', '#f87171');
    }

    avatar.root.position.set(playerBody.position.x, playerBody.position.y, playerBody.position.z);

    const horizSpeed = Math.hypot(playerBody.velocity.x, playerBody.velocity.z);
    if (inputLen > 0.12 && horizSpeed > 0.4) {
      const targetFacing = Math.atan2(-wishVX, -wishVZ);
      let diff = targetFacing - currentYaw;
      while (diff > Math.PI) diff -= Math.PI * 2;
      while (diff < -Math.PI) diff += Math.PI * 2;
      currentYaw += diff * Math.min(1, 14 * dt);
    }
    avatar.root.rotation.y = currentYaw;

    if (!isGrounded) {
      avatar.leftArmPivot.rotation.x += (-0.75 - avatar.leftArmPivot.rotation.x) * Math.min(1, 12 * dt);
      avatar.rightArmPivot.rotation.x += (-0.75 - avatar.rightArmPivot.rotation.x) * Math.min(1, 12 * dt);
      avatar.leftLegPivot.rotation.x += (0.32 - avatar.leftLegPivot.rotation.x) * Math.min(1, 12 * dt);
      avatar.rightLegPivot.rotation.x += (-0.28 - avatar.rightLegPivot.rotation.x) * Math.min(1, 12 * dt);
    } else if (horizSpeed > 0.65) {
      walkPhase += dt * horizSpeed * 1.45;
      const armSwing = Math.sin(walkPhase) * 0.78;
      const legSwing = Math.sin(walkPhase) * 0.85;
      avatar.leftArmPivot.rotation.x = armSwing;
      avatar.rightArmPivot.rotation.x = -armSwing;
      avatar.leftLegPivot.rotation.x = -legSwing;
      avatar.rightLegPivot.rotation.x = legSwing;
    } else {
      const damp = Math.min(1, 12 * dt);
      avatar.leftArmPivot.rotation.x *= (1 - damp);
      avatar.rightArmPivot.rotation.x *= (1 - damp);
      avatar.leftLegPivot.rotation.x *= (1 - damp);
      avatar.rightLegPivot.rotation.x *= (1 - damp);
    }

    // Collectibles, Checkpoints & Victory Trophy
    for (const col of collectibles) {
      if (col.collected) continue;
      col.mesh.rotation.y += dt * 2.4;
      col.mesh.position.y = col.baseY + Math.sin(elapsedSec * 3.2 + col.mesh.position.x) * 0.22;
      if (col.mesh.position.distanceTo(avatar.root.position) < 1.65) {
        col.collected = true;
        col.mesh.visible = false;
        starsCollected += 1;
        starsText.textContent = `🪙 ${starsCollected}/${collectibles.length}`;
        updateLeaderboardUI(starsCollected, cash);
        showToast('+1 KOIN!', `Total Koin: ${starsCollected}/${collectibles.length}`, '#fde047');
      }
    }

    for (const cp of checkpoints) {
      const d = Math.hypot(avatar.root.position.x - cp.pos.x, avatar.root.position.z - cp.pos.z);
      const dy = Math.abs(avatar.root.position.y - cp.pos.y);
      if (d < 2.4 && dy < 2.2 && (!cp.activated || activeCheckpoint !== cp.pos)) {
        cp.activated = true;
        cp.flagMat.color.setHex(0x22c55e);
        cp.flagMat.emissive.setHex(0x16a34a);
        if (activeCheckpoint.distanceTo(cp.pos) > 0.5) {
          activeCheckpoint = cp.pos.clone();
          currentStageNum = Math.max(currentStageNum, cp.num);
          updateLeaderboardUI(starsCollected, cash);
          showToast('STAGE CLEARED!', `Checkpoint ${cp.num} Tersimpan`, '#4ade80');
        }
      }
    }

    if (trophyZone) {
      trophyGroup.rotation.y += dt * 1.6;
      if (!trophyZone.reached && avatar.root.position.distanceTo(trophyZone.pos) < 2.4) {
        trophyZone.reached = true;
        currentStageNum = 5;
        updateLeaderboardUI(starsCollected, cash);
        showToast('STAGE CLEARED!', 'Semua Rintangan Obby Ditaklukkan!', '#fde047');
        if (window.AndroidBridge && typeof window.AndroidBridge.onGoalReached === 'function') {
          window.AndroidBridge.onGoalReached(starsCollected);
        }
      }
    }
  } else {
    // Still step physics during shatter so character fragments bounce realistically!
    world.step(1 / 60, dt, 3);
  }

  // 5. Dynamic Real-Time Shadow Frustum Tracking Player for Sharp Shadows Everywhere
  dirLight.position.set(avatar.root.position.x + 22, avatar.root.position.y + 38, avatar.root.position.z + 18);
  dirLight.target.position.set(avatar.root.position.x, avatar.root.position.y, avatar.root.position.z);
  dirLight.target.updateMatrixWorld();

  // 6. Smooth Third-Person Orbit Camera Behind Character
  camDist += (targetCamDist - camDist) * Math.min(1, 12 * dt);
  const desiredFocus = new THREE.Vector3(
    avatar.root.position.x,
    avatar.root.position.y + 1.35,
    avatar.root.position.z
  );
  camLookTarget.lerp(desiredFocus, Math.min(1, 14 * dt));

  const horizDist = Math.cos(camPitch) * camDist;
  const vertOffset = Math.sin(camPitch) * camDist;
  const camX = camLookTarget.x + Math.sin(camYaw) * horizDist;
  const camZ = camLookTarget.z + Math.cos(camYaw) * horizDist;
  const camY = Math.max(0.6, camLookTarget.y + vertOffset);

  camera.position.set(camX, camY, camZ);
  camera.lookAt(camLookTarget);

  renderer.render(scene, camera);
}

requestAnimationFrame(animate);
