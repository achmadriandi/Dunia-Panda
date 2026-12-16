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
  sakura: { main: 0xec4899, accent: 0xfbcfe8 },
  midnight: { main: 0x1e293b, accent: 0x94a3b8 },
  cyan: { main: 0x06b6d4, accent: 0xa5f3fc }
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
const soundBtn = document.getElementById('sound-btn');
const tpObbyBtn = document.getElementById('tp-obby-btn');
const tpTycoonBtn = document.getElementById('tp-tycoon-btn');
const tpForestBtn = document.getElementById('tp-forest-btn');
const themeBtn = document.getElementById('theme-btn');
const stageLabelEl = document.getElementById('stage-label');
const stageFillEl = document.getElementById('stage-fill');
const comboBadgeEl = document.getElementById('combo-badge');
const dashBtn = document.getElementById('dash-btn');

let toastTimeout = null;
function showToast(title, subtitle = '', titleColor = '#fde047') {
  stageTitleEl.textContent = title;
  stageTitleEl.style.color = titleColor;
  stageSubEl.textContent = subtitle;
  stageBannerEl.classList.add('show');
  if (toastTimeout) clearTimeout(toastTimeout);
  toastTimeout = setTimeout(() => stageBannerEl.classList.remove('show'), 2400);
}

// ---------------------------------------------------------------------------
// 0. WEB AUDIO API PROCEDURAL SOUND EFFECTS ENGINE
// ---------------------------------------------------------------------------
const SoundFX = (() => {
  let ctx = null;
  let muted = false;
  let lastCashAt = 0;
  let lastStepAt = 0;

  function ensureCtx() {
    if (muted) return null;
    if (!ctx) {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (AC) ctx = new AC();
    }
    if (ctx && ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
    return ctx;
  }

  function unlock() {
    ensureCtx();
  }

  function playTone({ type = 'sine', startFreq = 440, endFreq = 440, dur = 0.14, gain = 0.14, delay = 0 }) {
    const ac = ensureCtx();
    if (!ac) return;
    const now = ac.currentTime + delay;
    const osc = ac.createOscillator();
    const g = ac.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(startFreq, now);
    if (endFreq !== startFreq) {
      osc.frequency.exponentialRampToValueAtTime(Math.max(40, endFreq), now + dur);
    }
    g.gain.setValueAtTime(0.0001, now);
    g.gain.linearRampToValueAtTime(gain, now + 0.012);
    g.gain.exponentialRampToValueAtTime(0.0001, now + dur);
    osc.connect(g);
    g.connect(ac.destination);
    osc.start(now);
    osc.stop(now + dur + 0.02);
  }

  return {
    unlock,
    isMuted: () => muted,
    toggleMute: () => {
      muted = !muted;
      if (!muted) {
        ensureCtx();
        playTone({ type: 'triangle', startFreq: 660, endFreq: 880, dur: 0.09, gain: 0.12 });
      }
      return muted;
    },
    jump: (isDouble = false) =>
      playTone({
        type: 'triangle',
        startFreq: isDouble ? 420 : 270,
        endFreq: isDouble ? 880 : 620,
        dur: 0.14,
        gain: 0.15
      }),
    dash: () => {
      playTone({ type: 'sawtooth', startFreq: 180, endFreq: 760, dur: 0.16, gain: 0.11 });
      playTone({ type: 'triangle', startFreq: 520, endFreq: 1120, dur: 0.15, gain: 0.12, delay: 0.03 });
    },
    bounce: () => {
      playTone({ type: 'sine', startFreq: 220, endFreq: 980, dur: 0.26, gain: 0.18 });
      playTone({ type: 'triangle', startFreq: 440, endFreq: 1200, dur: 0.18, gain: 0.08, delay: 0.04 });
    },
    coin: (combo = 1) => {
      const mul = Math.min(1.5, 1 + (combo - 1) * 0.09);
      playTone({ type: 'sine', startFreq: 988 * mul, endFreq: 988 * mul, dur: 0.08, gain: 0.15 });
      playTone({ type: 'sine', startFreq: 1319 * mul, endFreq: 1319 * mul, dur: 0.18, gain: 0.15, delay: 0.065 });
    },
    checkpoint: () => {
      playTone({ type: 'triangle', startFreq: 523, endFreq: 523, dur: 0.09, gain: 0.14, delay: 0 });
      playTone({ type: 'triangle', startFreq: 659, endFreq: 659, dur: 0.09, gain: 0.14, delay: 0.08 });
      playTone({ type: 'triangle', startFreq: 784, endFreq: 784, dur: 0.22, gain: 0.16, delay: 0.16 });
    },
    cash: () => {
      const t = performance.now();
      if (t - lastCashAt < 260) return;
      lastCashAt = t;
      playTone({ type: 'sine', startFreq: 1175, endFreq: 1568, dur: 0.09, gain: 0.07 });
    },
    buy: () => {
      playTone({ type: 'triangle', startFreq: 440, endFreq: 440, dur: 0.08, gain: 0.14, delay: 0 });
      playTone({ type: 'triangle', startFreq: 554, endFreq: 554, dur: 0.08, gain: 0.14, delay: 0.07 });
      playTone({ type: 'triangle', startFreq: 659, endFreq: 659, dur: 0.09, gain: 0.14, delay: 0.14 });
      playTone({ type: 'triangle', startFreq: 880, endFreq: 880, dur: 0.22, gain: 0.16, delay: 0.21 });
    },
    shatter: () => {
      playTone({ type: 'sawtooth', startFreq: 240, endFreq: 65, dur: 0.26, gain: 0.16 });
      playTone({ type: 'square', startFreq: 160, endFreq: 55, dur: 0.22, gain: 0.10, delay: 0.05 });
    },
    victory: () => {
      const notes = [523, 659, 784, 1047, 1319];
      notes.forEach((f, idx) => {
        playTone({
          type: 'triangle',
          startFreq: f,
          endFreq: f,
          dur: idx === notes.length - 1 ? 0.34 : 0.11,
          gain: 0.16,
          delay: idx * 0.09
        });
      });
    },
    step: () => {
      const t = performance.now();
      if (t - lastStepAt < 290) return;
      lastStepAt = t;
      playTone({ type: 'sine', startFreq: 140, endFreq: 95, dur: 0.045, gain: 0.035 });
    }
  };
})();

window.addEventListener('pointerdown', SoundFX.unlock, { once: true, passive: true });
window.addEventListener('keydown', SoundFX.unlock, { once: true, passive: true });
soundBtn.addEventListener('click', () => {
  const isMuted = SoundFX.toggleMute();
  soundBtn.textContent = isMuted ? '🔇 Bisu' : '🔊 Suara';
});

// Live Roblox-Style Transparent Leaderboard
const rivalAdventurers = [
  { name: 'Kapten Blox', score: 260 },
  { name: 'Koki Poko', score: 175 },
  { name: 'Momo Runner', score: 95 }
];
let currentStageNum = 1;
let starsCollected = 0;
let comboCount = 0;
let comboTimer = 0;
let comboBonusPoints = 0;

function updateStageProgressUI() {
  const clamped = Math.min(7, Math.max(1, currentStageNum));
  if (stageLabelEl) {
    stageLabelEl.textContent = currentStageNum > 7 ? 'Juara 7/7 🏆' : `Tahap ${clamped}/7`;
  }
  if (stageFillEl) {
    const pct = currentStageNum > 7 ? 100 : Math.round((clamped / 7) * 100);
    stageFillEl.style.width = `${pct}%`;
  }
}

function updateLeaderboardUI(starsCount, cashAmount) {
  const playerScore =
    starsCount * 40 + (currentStageNum - 1) * 55 + Math.floor(cashAmount / 4) + comboBonusPoints;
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
// 1. THREE.JS SCENE, CRISP REAL-TIME SHADOWS, SKY THEMES & SUN/MOON DISC
// ---------------------------------------------------------------------------
const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' });
renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
renderer.setSize(window.innerWidth, window.innerHeight);
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFShadowMap;

const scene = new THREE.Scene();
scene.background = new THREE.Color(0x5bb8ff);
scene.fog = new THREE.Fog(0x9bd7ff, 78, 220);

const camera = new THREE.PerspectiveCamera(60, window.innerWidth / window.innerHeight, 0.2, 360);

const hemiLight = new THREE.HemisphereLight(0xeef8ff, 0x334155, 0.82);
hemiLight.position.set(0, 80, 0);
scene.add(hemiLight);

const dirLight = new THREE.DirectionalLight(0xfffdf2, 1.55);
dirLight.position.set(28, 48, 24);
dirLight.castShadow = true;
dirLight.shadow.mapSize.width = 2048;
dirLight.shadow.mapSize.height = 2048;
dirLight.shadow.camera.near = 2;
dirLight.shadow.camera.far = 140;
const shadowExtent = 34;
dirLight.shadow.camera.left = -shadowExtent;
dirLight.shadow.camera.right = shadowExtent;
dirLight.shadow.camera.top = shadowExtent;
dirLight.shadow.camera.bottom = -shadowExtent;
dirLight.shadow.bias = -0.0004;
scene.add(dirLight);
scene.add(dirLight.target);

// Glowing Celestial Sun / Moon Disc in Sky
const skyOrbMat = new THREE.MeshBasicMaterial({ color: 0xfef08a });
const skyOrb = new THREE.Mesh(new THREE.SphereGeometry(7.5, 18, 16), skyOrbMat);
skyOrb.position.set(62, 68, -95);
scene.add(skyOrb);

const SKY_THEMES = [
  {
    id: 'day',
    label: '☀️ Siang',
    bg: 0x5bb8ff,
    fog: 0x9bd7ff,
    hemiSky: 0xeef8ff,
    hemiGround: 0x334155,
    hemiInt: 0.82,
    dirColor: 0xfffdf2,
    dirInt: 1.55,
    orbColor: 0xfef08a
  },
  {
    id: 'sunset',
    label: '🌇 Senja',
    bg: 0xfb7185,
    fog: 0xfdba74,
    hemiSky: 0xffedd5,
    hemiGround: 0x4c1d95,
    hemiInt: 0.78,
    dirColor: 0xffb703,
    dirInt: 1.45,
    orbColor: 0xf97316
  },
  {
    id: 'night',
    label: '🌙 Neon',
    bg: 0x0f172a,
    fog: 0x1e1b4b,
    hemiSky: 0x38bdf8,
    hemiGround: 0x0f172a,
    hemiInt: 0.62,
    dirColor: 0xa5f3fc,
    dirInt: 0.95,
    orbColor: 0xe0f2fe
  }
];
let skyThemeIdx = 0;

function applySkyTheme(idx) {
  const th = SKY_THEMES[idx % SKY_THEMES.length];
  scene.background.setHex(th.bg);
  scene.fog.color.setHex(th.fog);
  hemiLight.color.setHex(th.hemiSky);
  hemiLight.groundColor.setHex(th.hemiGround);
  hemiLight.intensity = th.hemiInt;
  dirLight.color.setHex(th.dirColor);
  dirLight.intensity = th.dirInt;
  skyOrbMat.color.setHex(th.orbColor);
  if (themeBtn) themeBtn.textContent = th.label;
}

if (themeBtn) {
  themeBtn.addEventListener('click', () => {
    SoundFX.unlock();
    skyThemeIdx = (skyThemeIdx + 1) % SKY_THEMES.length;
    applySkyTheme(skyThemeIdx);
    SoundFX.checkpoint();
    showToast('SUASANA DIUBAH!', SKY_THEMES[skyThemeIdx].label, '#38bdf8');
  });
}
updateStageProgressUI();

// Procedural Roblox Classic Stud + Grid Texture
function createStudTexture(baseHex, studHex, gridLineHex = 'rgba(0,0,0,0.16)') {
  const c = document.createElement('canvas');
  c.width = 128;
  c.height = 128;
  const ctx = c.getContext('2d');
  ctx.fillStyle = baseHex;
  ctx.fillRect(0, 0, 128, 128);

  ctx.strokeStyle = gridLineHex;
  ctx.lineWidth = 4;
  ctx.strokeRect(1, 1, 126, 126);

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

function createConveyorTexture() {
  const c = document.createElement('canvas');
  c.width = 128;
  c.height = 128;
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#1e293b';
  ctx.fillRect(0, 0, 128, 128);
  ctx.fillStyle = '#475569';
  ctx.fillRect(0, 0, 12, 128);
  ctx.fillRect(116, 0, 12, 128);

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

  ctx.fillStyle = 'rgba(15, 23, 42, 0.88)';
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

function createFloatingCashSprite(text) {
  const c = document.createElement('canvas');
  c.width = 220;
  c.height = 80;
  const ctx = c.getContext('2d');
  ctx.font = '900 44px system-ui, sans-serif';
  ctx.textAlign = 'center';
  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 8;
  ctx.strokeText(text, 110, 56);
  ctx.fillStyle = '#4ade80';
  ctx.fillText(text, 110, 56);
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  const sprite = new THREE.Sprite(new THREE.SpriteMaterial({ map: tex, transparent: true, opacity: 1 }));
  sprite.scale.set(2.4, 0.9, 1);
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

const movingPlatforms = [];
const movingObstacles = [];
const spinningObstacles = [];
const killBricks = [];
const collectibles = [];
const checkpoints = [];
const shatterPieces = [];
const fxParticles = [];
const floatingSprites = [];
const animatedTrees = [];
const animatedFlowers = [];
const flyingCritters = [];
const driftingClouds = [];
const npcFriends = [];
const boostRings = [];
let trophyZone = null;

function addBoostRing(x, y, z, rotY = 0, color = 0x22d3ee) {
  const ring = new THREE.Mesh(
    new THREE.TorusGeometry(1.75, 0.19, 10, 26),
    new THREE.MeshStandardMaterial({
      color,
      emissive: color,
      emissiveIntensity: 0.75,
      roughness: 0.2
    })
  );
  ring.position.set(x, y + 1.85, z);
  ring.rotation.y = rotY;
  scene.add(ring);
  boostRings.push({ mesh: ring, pos: new THREE.Vector3(x, y + 1.85, z), cooldownAt: 0 });
}

function addStaticBlock({ x, y, z, w, h, d, color, studColor = null, kind = 'solid', emissive = 0x000000, emissiveIntensity = 0, studScale = 0.8, bounceVel = 22.5 }) {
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
  body.userData = { kind, bounceVel };
  world.addBody(body);

  return { mesh, body, mat };
}

// Rich Animated Tree Builder (Oak, Pine, Sakura, Bamboo)
function addStyledTree(x, y, z, style = 'oak', scale = 1.0, hasCollider = true) {
  const group = new THREE.Group();
  const canopyGroup = new THREE.Group();

  if (style === 'bamboo') {
    const stalkMat = new THREE.MeshStandardMaterial({ color: 0x22c55e, roughness: 0.55 });
    const leafMat = new THREE.MeshStandardMaterial({ color: 0x4ade80, roughness: 0.6 });
    const offsets = [[-0.4, -0.3, 4.4], [0.35, 0.2, 5.2], [-0.05, 0.4, 3.8]];
    offsets.forEach(([ox, oz, h]) => {
      const stalk = new THREE.Mesh(new THREE.CylinderGeometry(0.16 * scale, 0.19 * scale, h * scale, 7), stalkMat);
      stalk.position.set(ox * scale, (h * scale) / 2, oz * scale);
      stalk.castShadow = true;
      group.add(stalk);
      const tuft = new THREE.Mesh(new THREE.BoxGeometry(1.1 * scale, 0.55 * scale, 1.1 * scale), leafMat);
      tuft.position.set(ox * scale, h * scale + 0.15 * scale, oz * scale);
      tuft.castShadow = true;
      canopyGroup.add(tuft);
    });
  } else if (style === 'pine') {
    const trunk = new THREE.Mesh(
      new THREE.BoxGeometry(0.78 * scale, 2.5 * scale, 0.78 * scale),
      new THREE.MeshStandardMaterial({ color: 0x78350f, roughness: 0.85 })
    );
    trunk.position.y = 1.25 * scale;
    trunk.castShadow = true;
    trunk.receiveShadow = true;
    group.add(trunk);

    const pineTex = createStudTexture('#15803d', '#22c55e');
    pineTex.repeat.set(2, 2);
    const pineMat = new THREE.MeshStandardMaterial({ map: pineTex, roughness: 0.65 });
    const tiers = [
      { s: 3.4, h: 1.5, y: 2.7 },
      { s: 2.5, h: 1.4, y: 4.0 },
      { s: 1.5, h: 1.3, y: 5.2 }
    ];
    tiers.forEach((t) => {
      const c = new THREE.Mesh(new THREE.BoxGeometry(t.s * scale, t.h * scale, t.s * scale), pineMat);
      c.position.y = t.y * scale;
      c.castShadow = true;
      c.receiveShadow = true;
      canopyGroup.add(c);
    });
  } else {
    const isSakura = style === 'sakura';
    const trunkColor = isSakura ? 0x6b2d1a : 0x78350f;
    const trunk = new THREE.Mesh(
      new THREE.BoxGeometry(0.92 * scale, 2.9 * scale, 0.92 * scale),
      new THREE.MeshStandardMaterial({ color: trunkColor, roughness: 0.82 })
    );
    trunk.position.y = 1.45 * scale;
    trunk.castShadow = true;
    trunk.receiveShadow = true;
    group.add(trunk);

    const leafTex = createStudTexture(isSakura ? '#f472b6' : '#22c55e', isSakura ? '#fbcfe8' : '#4ade80');
    leafTex.repeat.set(2, 2);
    const leafMat = new THREE.MeshStandardMaterial({
      map: leafTex,
      roughness: 0.6,
      emissive: isSakura ? new THREE.Color(0xf472b6) : new THREE.Color(0x000000),
      emissiveIntensity: isSakura ? 0.12 : 0
    });
    const c1 = new THREE.Mesh(new THREE.BoxGeometry(3.2 * scale, 2.2 * scale, 3.2 * scale), leafMat);
    c1.position.y = 3.7 * scale;
    c1.castShadow = true;
    c1.receiveShadow = true;
    const c2 = new THREE.Mesh(new THREE.BoxGeometry(2.1 * scale, 1.45 * scale, 2.1 * scale), leafMat);
    c2.position.y = 5.3 * scale;
    c2.castShadow = true;
    canopyGroup.add(c1, c2);
  }

  group.add(canopyGroup);
  group.position.set(x, y, z);
  scene.add(group);
  animatedTrees.push({ canopy: canopyGroup, phase: x * 0.4 + z * 0.3, speed: 1.3 + (Math.abs(x) % 5) * 0.14 });

  if (hasCollider) {
    const body = new CANNON.Body({ mass: 0, material: groundPhysMat, position: new CANNON.Vec3(x, y + 1.4 * scale, z) });
    body.addShape(new CANNON.Box(new CANNON.Vec3(0.45 * scale, 1.4 * scale, 0.45 * scale)));
    world.addBody(body);
  }
}

function addAnimatedFlower(x, y, z, color) {
  const g = new THREE.Group();
  const stem = new THREE.Mesh(
    new THREE.BoxGeometry(0.10, 0.36, 0.10),
    new THREE.MeshStandardMaterial({ color: 0x16a34a })
  );
  stem.position.y = 0.18;
  const bloom = new THREE.Mesh(
    new THREE.BoxGeometry(0.36, 0.22, 0.36),
    new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: 0.18 })
  );
  bloom.position.y = 0.42;
  g.add(stem, bloom);
  g.position.set(x, y, z);
  scene.add(g);
  animatedFlowers.push({ group: g, phase: x * 0.7 + z * 0.5 });
}

function addParkLamp(x, y, z) {
  const post = new THREE.Mesh(
    new THREE.BoxGeometry(0.24, 3.6, 0.24),
    new THREE.MeshStandardMaterial({ color: 0x1e293b, metalness: 0.4 })
  );
  post.position.set(x, y + 1.8, z);
  post.castShadow = true;
  const lantern = new THREE.Mesh(
    new THREE.BoxGeometry(0.65, 0.65, 0.65),
    new THREE.MeshStandardMaterial({ color: 0xfef08a, emissive: 0xfacc15, emissiveIntensity: 0.75 })
  );
  lantern.position.set(x, y + 3.8, z);
  scene.add(post, lantern);
}

function addParkBench(x, y, z, rotY = 0) {
  const g = new THREE.Group();
  const wood = new THREE.MeshStandardMaterial({ color: 0xb45309, roughness: 0.7 });
  const seat = new THREE.Mesh(new THREE.BoxGeometry(2.6, 0.25, 0.9), wood);
  seat.position.y = 0.55;
  seat.castShadow = true;
  const back = new THREE.Mesh(new THREE.BoxGeometry(2.6, 0.7, 0.2), wood);
  back.position.set(0, 0.95, -0.35);
  back.castShadow = true;
  const legL = new THREE.Mesh(new THREE.BoxGeometry(0.25, 0.55, 0.8), new THREE.MeshStandardMaterial({ color: 0x334155 }));
  legL.position.set(-1.0, 0.27, 0);
  const legR = legL.clone();
  legR.position.x = 1.0;
  g.add(seat, back, legL, legR);
  g.position.set(x, y, z);
  g.rotation.y = rotY;
  scene.add(g);
}

function addCritter(cx, cy, cz, radius, speed, color) {
  const g = new THREE.Group();
  const body = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.16, 0.30), new THREE.MeshStandardMaterial({ color: 0x1e293b }));
  const wingL = new THREE.Mesh(
    new THREE.BoxGeometry(0.42, 0.05, 0.34),
    new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: 0.25 })
  );
  wingL.position.x = -0.26;
  const wingR = wingL.clone();
  wingR.position.x = 0.26;
  g.add(body, wingL, wingR);
  scene.add(g);
  flyingCritters.push({ group: g, wingL, wingR, cx, cy, cz, radius, speed, phase: Math.random() * Math.PI * 2 });
}

function spawnParticleBurst(pos, colors, count = 10, speed = 7.5) {
  for (let i = 0; i < count; i++) {
    const col = colors[i % colors.length];
    const m = new THREE.Mesh(
      new THREE.BoxGeometry(0.24, 0.24, 0.24),
      new THREE.MeshStandardMaterial({ color: col, emissive: col, emissiveIntensity: 0.35 })
    );
    m.position.set(pos.x, pos.y + 0.3, pos.z);
    scene.add(m);
    const angle = Math.random() * Math.PI * 2;
    const spd = (0.4 + Math.random() * 0.8) * speed;
    fxParticles.push({
      mesh: m,
      vx: Math.cos(angle) * spd,
      vy: 3.5 + Math.random() * speed * 0.85,
      vz: Math.sin(angle) * spd,
      life: 0.65 + Math.random() * 0.35,
      maxLife: 0.9
    });
  }
}

function addStarCollectible(x, y, z) {
  const group = new THREE.Group();
  const gem = new THREE.Mesh(
    new THREE.OctahedronGeometry(0.64, 0),
    new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xf59e0b, emissiveIntensity: 0.45, roughness: 0.2, metalness: 0.65 })
  );
  gem.castShadow = true;
  group.add(gem);
  const ring = new THREE.Mesh(
    new THREE.TorusGeometry(0.86, 0.07, 8, 20),
    new THREE.MeshBasicMaterial({ color: 0xfef08a })
  );
  ring.rotation.x = Math.PI / 2;
  group.add(ring);
  group.position.set(x, y, z);
  scene.add(group);
  collectibles.push({ mesh: group, baseY: y, collected: false });
}

function addCheckpointPad(cpNum, x, y, z, color) {
  addStaticBlock({ x, y, z, w: 4.6, h: 0.55, d: 4.6, color, emissive: color, emissiveIntensity: 0.16 });
  const pole = new THREE.Mesh(
    new THREE.CylinderGeometry(0.09, 0.09, 2.9, 8),
    new THREE.MeshStandardMaterial({ color: 0x0f172a })
  );
  pole.position.set(x + 1.8, y + 1.7, z - 1.8);
  pole.castShadow = true;
  scene.add(pole);

  const flagMat = new THREE.MeshStandardMaterial({
    color: cpNum === 1 ? 0x22c55e : 0xef4444,
    emissive: cpNum === 1 ? 0x16a34a : 0x991b1b,
    emissiveIntensity: 0.35
  });
  const flag = new THREE.Mesh(new THREE.BoxGeometry(1.25, 0.74, 0.14), flagMat);
  flag.position.set(x + 2.4, y + 2.65, z - 1.8);
  flag.castShadow = true;
  scene.add(flag);

  checkpoints.push({
    num: cpNum,
    pos: new THREE.Vector3(x, y + 2.0, z),
    flagMat,
    flag,
    activated: cpNum === 1
  });
}

// Friendly Animated NPC Panda Builder
function addNpcPanda(x, y, z, outfitHex, badgeHex, name) {
  const root = new THREE.Group();
  const darkFur = new THREE.MeshStandardMaterial({ color: 0x1e293b, roughness: 0.65 });
  const jacket = new THREE.MeshStandardMaterial({ color: outfitHex, roughness: 0.5 });
  const whiteMat = new THREE.MeshStandardMaterial({ color: 0xfffefa, roughness: 0.6 });

  const torso = new THREE.Mesh(new THREE.BoxGeometry(0.95, 1.05, 0.5), jacket);
  torso.position.y = 1.25;
  torso.castShadow = true;
  const badge = new THREE.Mesh(new THREE.BoxGeometry(0.3, 0.3, 0.08), new THREE.MeshStandardMaterial({ color: badgeHex }));
  badge.position.set(0, 1.32, 0.26);

  const legL = new THREE.Mesh(new THREE.BoxGeometry(0.4, 0.85, 0.42), darkFur);
  legL.position.set(-0.24, 0.42, 0);
  legL.castShadow = true;
  const legR = legL.clone();
  legR.position.x = 0.24;

  const armL = new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.92, 0.4), darkFur);
  armL.position.set(-0.7, 1.28, 0);
  armL.castShadow = true;

  const waveArmPivot = new THREE.Group();
  waveArmPivot.position.set(0.7, 1.65, 0);
  const armR = new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.92, 0.4), darkFur);
  armR.position.y = -0.36;
  armR.castShadow = true;
  waveArmPivot.add(armR);

  const head = new THREE.Mesh(new THREE.CylinderGeometry(0.4, 0.4, 0.72, 14), whiteMat);
  head.position.y = 2.15;
  head.castShadow = true;
  const face = new THREE.Mesh(new THREE.PlaneGeometry(0.58, 0.58), new THREE.MeshBasicMaterial({ map: createBlockyFaceTexture() }));
  face.position.set(0, 2.15, 0.41);
  const earL = new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.22, 0.2), darkFur);
  earL.position.set(-0.32, 2.55, 0);
  const earR = earL.clone();
  earR.position.x = 0.32;

  root.add(torso, badge, legL, legR, armL, waveArmPivot, head, face, earL, earR);
  root.position.set(x, y, z);
  scene.add(root);

  const tag = createPriceSignSprite(name, 'Halo Teman!', '#38bdf8');
  tag.scale.set(3.2, 1.2, 1);
  tag.position.set(x, y + 3.4, z);
  scene.add(tag);

  npcFriends.push({ root, waveArmPivot, baseY: y, phase: x });
}

// ---------------------------------------------------------------------------
// 3. VAST 260x260 ROBLOX BASEPLATE + PARK + RIVER + 7-STAGE SKY OBBY + TYCOON + FOREST
// ---------------------------------------------------------------------------
addStaticBlock({
  x: 0,
  y: -1.0,
  z: 0,
  w: 260,
  h: 2.0,
  d: 260,
  color: 0x94a3b8,
  studColor: '#cbd5e1',
  studScale: 0.45
});

// Lush Central Spawn Park Plaza
addStaticBlock({ x: 0, y: 0.14, z: 8, w: 28, h: 0.28, d: 28, color: 0x4ade80, studColor: '#22c55e' });
// Stone Park Walkways
addStaticBlock({ x: 0, y: 0.20, z: 8, w: 3.6, h: 0.22, d: 27, color: 0xe2e8f0, studColor: '#cbd5e1' });
addStaticBlock({ x: 0, y: 0.20, z: 8, w: 27, h: 0.22, d: 3.6, color: 0xe2e8f0, studColor: '#cbd5e1' });
addCheckpointPad(1, 0, 0.45, 10, 0x22c55e);

// Park Trees, Lamps, Benches, Flowers & Friendly NPCs
const spawnTrees = [
  [-11, 0.28, 17, 'oak', 1.15],
  [11, 0.28, 17, 'sakura', 1.1],
  [-11, 0.28, -2, 'pine', 1.2],
  [11, 0.28, -2, 'bamboo', 1.15],
  [-16, 0.0, 22, 'pine', 1.3],
  [16, 0.0, 22, 'oak', 1.25],
  [-18, 0.0, -8, 'sakura', 1.2],
  [18, 0.0, -8, 'pine', 1.15],
  [0, 0.0, 28, 'sakura', 1.3],
  [-8, 0.0, 27, 'bamboo', 1.2],
  [8, 0.0, 27, 'oak', 1.15]
];
spawnTrees.forEach(([x, y, z, style, sc]) => addStyledTree(x, y, z, style, sc, true));

addParkLamp(-3.2, 0.28, 14.5);
addParkLamp(3.2, 0.28, 14.5);
addParkLamp(-3.2, 0.28, 2.0);
addParkLamp(3.2, 0.28, 2.0);
addParkBench(-6.5, 0.28, 13.0, 0);
addParkBench(6.5, 0.28, 13.0, 0);
addParkBench(-6.5, 0.28, 3.5, Math.PI);

const flowerColors = [0xf43f5e, 0xfacc15, 0xa855f7, 0x38bdf8, 0xfb923c];
for (let i = 0; i < 24; i++) {
  const angle = (i / 24) * Math.PI * 2;
  const r = 6.5 + (i % 3) * 3.1;
  addAnimatedFlower(Math.cos(angle) * r, 0.28, 8 + Math.sin(angle) * r, flowerColors[i % flowerColors.length]);
}

addNpcPanda(-5.2, 0.28, 10.5, 0xf59e0b, 0xfef08a, 'Kapten Blox');
addNpcPanda(5.2, 0.28, 10.5, 0xf43f5e, 0xfda4af, 'Koki Poko');

// Butterflies & Birds circling Spawn Park & Forest
addCritter(-6, 3.2, 11, 5.5, 1.1, 0xf472b6);
addCritter(6, 3.8, 10, 6.0, -0.9, 0x38bdf8);
addCritter(0, 4.5, 5, 8.0, 0.75, 0xfacc15);
addCritter(-34, 4.2, 8, 9.0, 1.0, 0xa855f7);
addCritter(-32, 5.5, -4, 7.5, -1.2, 0x4ade80);
addCritter(32, 6.0, 6, 8.5, 0.85, 0xfde047);

// Signposts pointing to the 3 Big Zones!
const obbySign = createPriceSignSprite('ZONA OBBY 7 TAHAP', 'Lurus (-Z) ▲', '#ec4899');
obbySign.position.set(-4.5, 3.2, -1.5);
scene.add(obbySign);

const tycoonSign = createPriceSignSprite('PABRIK TYCOON', 'Ke Kanan (+X) ▶', '#10b981');
tycoonSign.position.set(12.0, 3.2, 8.0);
scene.add(tycoonSign);

const forestSign = createPriceSignSprite('HUTAN & MENARA', 'Ke Kiri (-X) ◀', '#0ea5e9');
forestSign.position.set(-12.0, 3.2, 8.0);
scene.add(forestSign);

// Bonus coins + Neon Boost Rings in Spawn Park & Zone Paths
addStarCollectible(-7.5, 1.6, 15.0);
addStarCollectible(7.5, 1.6, 15.0);
addBoostRing(0, 0.28, 2.2, 0, 0x22d3ee);
addBoostRing(14.5, 0.0, 8.0, Math.PI / 2, 0x4ade80);
addBoostRing(-14.5, 0.0, 8.0, Math.PI / 2, 0xf472b6);

// ---------------- 3A. EPIC 7-STAGE FLOATING SKY OBBY (-Z: z = -5 .. -152) ----------------
// Stage 1: Ascending Neon Rainbow Stairs
for (let s = 0; s < 5; s++) {
  addStaticBlock({
    x: 0,
    y: 1.0 + s * 1.35,
    z: -5 - s * 3.8,
    w: 4.6,
    h: 0.7,
    d: 3.1,
    color: [0x22d3ee, 0xa855f7, 0xec4899, 0xfacc15, 0x4ade80][s],
    emissive: [0x06b6d4, 0x9333ea, 0xdb2777, 0xeab308, 0x16a34a][s],
    emissiveIntensity: 0.25
  });
}
addStarCollectible(0, 8.4, -20.2);

// Checkpoint 2
addCheckpointPad(2, 0, 7.5, -26.5, 0x06b6d4);

// Stage 2: Neon Bridge with Kill Bricks + Sweeping Obstacle
addStaticBlock({
  x: 0, y: 7.5, z: -38.5, w: 6.4, h: 0.8, d: 15.5,
  color: 0x3b82f6, emissive: 0x2563eb, emissiveIntensity: 0.22
});
const kb1 = addStaticBlock({
  x: 0, y: 8.15, z: -34.0, w: 6.2, h: 0.55, d: 1.3,
  color: 0xff1f1f, studColor: '#ff7070', kind: 'kill', emissive: 0xff0000, emissiveIntensity: 0.75
});
killBricks.push(kb1.mat);

const kb2 = addStaticBlock({
  x: 0, y: 8.15, z: -43.0, w: 6.2, h: 0.55, d: 1.3,
  color: 0xff1f1f, studColor: '#ff7070', kind: 'kill', emissive: 0xff0000, emissiveIntensity: 0.75
});
killBricks.push(kb2.mat);

const sweeper1 = addStaticBlock({
  x: 0, y: 9.0, z: -38.5, w: 2.4, h: 2.0, d: 1.8,
  color: 0xf97316, emissive: 0xea580c, emissiveIntensity: 0.35
});
movingObstacles.push({
  mesh: sweeper1.mesh,
  body: sweeper1.body,
  basePos: new THREE.Vector3(0, 9.0, -38.5),
  axis: 'x',
  amp: 2.4,
  speed: 2.3
});
addStarCollectible(0, 9.4, -38.5);

// Stage 3: Moving Floating Neon Platforms (Alternating X & Z!)
for (let m = 0; m < 3; m++) {
  const pz = -50.0 - m * 6.5;
  const plat = addStaticBlock({
    x: 0,
    y: 8.4 + m * 1.1,
    z: pz,
    w: 4.0,
    h: 0.75,
    d: 4.0,
    color: [0xa3e635, 0xf472b6, 0x38bdf8][m],
    emissive: [0x65a30d, 0xdb2777, 0x0284c7][m],
    emissiveIntensity: 0.28
  });
  movingPlatforms.push({
    mesh: plat.mesh,
    body: plat.body,
    basePos: new THREE.Vector3(0, 8.4 + m * 1.1, pz),
    axis: m === 1 ? 'z' : 'x',
    amp: m === 1 ? 1.8 : 3.5,
    speed: 1.55 + m * 0.3,
    dirSign: m % 2 === 0 ? 1 : -1
  });
}
addStarCollectible(0, 12.2, -63.0);

// Checkpoint 3
addCheckpointPad(3, 0, 10.8, -69.5, 0xa855f7);

// Stage 4: Giant Spinning Windmill Arena!
addStaticBlock({
  x: 0, y: 10.8, z: -81.0, w: 10.0, h: 0.9, d: 14.0,
  color: 0x8b5cf6, studColor: '#c4b5fd', emissive: 0x7c3aed, emissiveIntensity: 0.18
});
const spinnerHub = new THREE.Mesh(
  new THREE.CylinderGeometry(0.8, 0.8, 2.4, 12),
  new THREE.MeshStandardMaterial({ color: 0xfacc15, metalness: 0.5 })
);
spinnerHub.position.set(0, 12.2, -81.0);
scene.add(spinnerHub);

const blade = addStaticBlock({
  x: 0, y: 12.0, z: -81.0, w: 9.2, h: 0.85, d: 1.0,
  color: 0xef4444, kind: 'kill', emissive: 0xdc2626, emissiveIntensity: 0.65
});
killBricks.push(blade.mat);
spinningObstacles.push({ mesh: blade.mesh, body: blade.body, speed: 1.45 });
addStarCollectible(-3.5, 12.4, -81.0);
addStarCollectible(3.5, 12.4, -81.0);

// Checkpoint 4
addCheckpointPad(4, 0, 11.2, -92.5, 0xf59e0b);

// Stage 5: Sky Tree Island & Double Super-Bounce Trampolines!
addStaticBlock({
  x: 0, y: 11.2, z: -99.5, w: 4.8, h: 0.75, d: 4.8,
  color: 0x06b6d4, kind: 'bounce', emissive: 0x0891b2, emissiveIntensity: 0.5, bounceVel: 23.0
});
addStarCollectible(0, 16.2, -104.0);

// Mid-Sky Oasis Island with Sakura Tree!
addStaticBlock({
  x: 0, y: 16.5, z: -109.5, w: 9.5, h: 1.1, d: 9.5,
  color: 0x4ade80, studColor: '#22c55e'
});
addStyledTree(-3.4, 17.05, -109.5, 'sakura', 0.9, false);
addStyledTree(3.4, 17.05, -112.0, 'oak', 0.85, false);
addCheckpointPad(5, 0, 17.3, -109.5, 0xec4899);

// Second Super Trampoline
addStaticBlock({
  x: 0, y: 17.3, z: -117.5, w: 4.6, h: 0.75, d: 4.6,
  color: 0x06b6d4, kind: 'bounce', emissive: 0x0891b2, emissiveIntensity: 0.5, bounceVel: 23.5
});
addStarCollectible(0, 22.5, -122.0);

// Stage 6: Elevated Zigzag Neon Bridge + Dual Pushers + Checkpoint 6
addStaticBlock({ x: -2.2, y: 22.6, z: -127.0, w: 4.2, h: 0.8, d: 5.5, color: 0xec4899, emissive: 0xdb2777, emissiveIntensity: 0.25 });
addStaticBlock({ x: 2.2, y: 23.4, z: -132.5, w: 4.2, h: 0.8, d: 5.5, color: 0x22d3ee, emissive: 0x06b6d4, emissiveIntensity: 0.25 });
const sweeper2 = addStaticBlock({
  x: 2.2, y: 24.8, z: -132.5, w: 1.9, h: 1.8, d: 1.6,
  color: 0xf97316, emissive: 0xea580c, emissiveIntensity: 0.35
});
movingObstacles.push({
  mesh: sweeper2.mesh,
  body: sweeper2.body,
  basePos: new THREE.Vector3(2.2, 24.8, -132.5),
  axis: 'x',
  amp: 2.0,
  speed: 2.7
});
addStarCollectible(2.2, 25.0, -132.5);

addCheckpointPad(6, 0, 24.2, -139.0, 0x22c55e);

// Stage 7: Grand Golden Summit Castle + Trophy!
addStaticBlock({
  x: 0, y: 24.6, z: -149.0, w: 12.0, h: 1.4, d: 11.0,
  color: 0xfef08a, studColor: '#facc15', emissive: 0xf59e0b, emissiveIntensity: 0.16
});
addStyledTree(-4.6, 25.3, -152.5, 'sakura', 0.95, false);
addStyledTree(4.6, 25.3, -152.5, 'sakura', 0.95, false);
// Golden castle pillars
addStaticBlock({ x: -4.4, y: 27.2, z: -145.5, w: 1.1, h: 3.8, d: 1.1, color: 0xf59e0b });
addStaticBlock({ x: 4.4, y: 27.2, z: -145.5, w: 1.1, h: 3.8, d: 1.1, color: 0xf59e0b });
addCheckpointPad(7, 0, 25.5, -146.5, 0xf59e0b);

const trophyGroup = new THREE.Group();
const trophyBase = new THREE.Mesh(
  new THREE.BoxGeometry(1.9, 0.65, 1.9),
  new THREE.MeshStandardMaterial({ color: 0xb45309, metalness: 0.5, roughness: 0.3 })
);
const trophyCup = new THREE.Mesh(
  new THREE.CylinderGeometry(1.05, 0.48, 1.8, 12),
  new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xf59e0b, emissiveIntensity: 0.55, metalness: 0.8, roughness: 0.2 })
);
trophyCup.position.y = 1.15;
trophyGroup.add(trophyBase, trophyCup);
trophyGroup.position.set(0, 25.8, -151.2);
scene.add(trophyGroup);
trophyZone = { pos: new THREE.Vector3(0, 26.4, -151.2), reached: false };

// Floating Low-Poly Clouds across the huge sky!
for (let i = 0; i < 18; i++) {
  const cGroup = new THREE.Group();
  const cMat = new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.95 });
  const mainC = new THREE.Mesh(new THREE.BoxGeometry(7 + (i % 3) * 3.5, 1.5, 4.5), cMat);
  const puffC = new THREE.Mesh(new THREE.BoxGeometry(4.5, 1.2, 3.2), cMat);
  puffC.position.set(1.2, 0.9, 0.3);
  cGroup.add(mainC, puffC);
  const bx = -58 + (i % 6) * 24;
  const by = 24 + (i % 4) * 5;
  const bz = 18 - i * 11;
  cGroup.position.set(bx, by, bz);
  scene.add(cGroup);
  driftingClouds.push({ mesh: cGroup, baseX: bx, speed: 0.8 + (i % 3) * 0.35, phase: i * 1.3 });
}

// ---------------- 3B. NEW FOREST & WATCHTOWER EXPLORATION ZONE (-X SIDE) ----------------
const FOREST_X = -34;
addStaticBlock({ x: FOREST_X, y: 0.14, z: 6, w: 28, h: 0.28, d: 34, color: 0x22c55e, studColor: '#4ade80' });
// Sparkling Blue Pond & Wooden Footbridge
addStaticBlock({ x: FOREST_X + 6, y: 0.19, z: 10, w: 9.5, h: 0.18, d: 11.0, color: 0x0ea5e9, studColor: '#38bdf8', emissive: 0x0284c7, emissiveIntensity: 0.2 });
addStaticBlock({ x: FOREST_X + 6, y: 0.45, z: 10, w: 10.5, h: 0.26, d: 2.8, color: 0xb45309, studColor: '#d97706' });
addStarCollectible(FOREST_X + 6, 1.8, 10);

// Forest Trees (Dense varied grove!)
const forestTreeCoords = [
  [-44, 0.28, 18, 'pine', 1.35],
  [-45, 0.28, 10, 'oak', 1.25],
  [-43, 0.28, 2, 'sakura', 1.2],
  [-44, 0.28, -6, 'pine', 1.4],
  [-36, 0.28, -7, 'bamboo', 1.3],
  [-26, 0.28, -7, 'sakura', 1.15],
  [-24, 0.28, 19, 'pine', 1.2],
  [-35, 0.28, 20, 'oak', 1.2],
  [-40, 0.28, 14, 'bamboo', 1.1],
  [-30, 0.28, 16, 'sakura', 1.05],
  [-52, 0.0, 6, 'pine', 1.45],
  [-50, 0.0, -14, 'oak', 1.3]
];
forestTreeCoords.forEach(([x, y, z, st, sc]) => addStyledTree(x, y, z, st, sc, true));
for (let f = 0; f < 14; f++) {
  addAnimatedFlower(FOREST_X - 9 + (f % 5) * 4.2, 0.28, -4 + Math.floor(f / 5) * 6, flowerColors[f % flowerColors.length]);
}

// 3-Tier Wooden Forest Watchtower + Giant Forest Trampoline!
addStaticBlock({ x: FOREST_X - 3, y: 1.5, z: -1, w: 6.5, h: 2.6, d: 6.5, color: 0x92400e, studColor: '#b45309' });
addStaticBlock({ x: FOREST_X + 2.0, y: 0.9, z: -1, w: 3.4, h: 1.4, d: 2.8, color: 0xb45309 });
addStaticBlock({ x: FOREST_X - 3, y: 4.0, z: -1, w: 5.0, h: 2.4, d: 5.0, color: 0xb45309, studColor: '#d97706' });
addStarCollectible(FOREST_X - 3, 6.4, -1);

// Forest Super Trampoline -> Sky Leaf Platform!
addStaticBlock({
  x: FOREST_X - 4, y: 0.45, z: 12, w: 4.2, h: 0.55, d: 4.2,
  color: 0x06b6d4, kind: 'bounce', emissive: 0x0891b2, emissiveIntensity: 0.48, bounceVel: 21.0
});
addStaticBlock({ x: FOREST_X - 4, y: 8.6, z: 12, w: 7.0, h: 0.9, d: 7.0, color: 0x4ade80, studColor: '#22c55e' });
addStyledTree(FOREST_X - 6.2, 9.05, 13.8, 'sakura', 0.85, false);
addStarCollectible(FOREST_X - 3.5, 10.4, 12.0);
addStarCollectible(FOREST_X - 5.2, 10.4, 10.2);

// ---------------- 3C. EXPANDED ANIMATED TYCOON FACTORY (+X SIDE) ----------------
const TYCOON_ORIGIN_X = 33;
const TYCOON_ORIGIN_Z = 6;

addStaticBlock({
  x: TYCOON_ORIGIN_X, y: 0.12, z: TYCOON_ORIGIN_Z,
  w: 24, h: 0.26, d: 22, color: 0xe2e8f0, studColor: '#cbd5e1'
});

const CONVEYOR_MIN_X = 24.5;
const CONVEYOR_MAX_X = 39.5;
const CONVEYOR_Z = 6;
const conveyorTex = createConveyorTexture();
const conveyorMesh = new THREE.Mesh(
  new THREE.BoxGeometry(16.0, 0.36, 2.8),
  new THREE.MeshStandardMaterial({ map: conveyorTex, roughness: 0.5 })
);
conveyorMesh.position.set(32.0, 0.44, CONVEYOR_Z);
conveyorMesh.receiveShadow = true;
conveyorMesh.castShadow = true;
scene.add(conveyorMesh);

const conveyorBody = new CANNON.Body({
  mass: 0,
  material: groundPhysMat,
  position: new CANNON.Vec3(32.0, 0.44, CONVEYOR_Z)
});
conveyorBody.addShape(new CANNON.Box(new CANNON.Vec3(8.0, 0.18, 1.4)));
conveyorBody.userData = { kind: 'conveyor' };
world.addBody(conveyorBody);

// Collector Machine + Rotating Radar Dish!
addStaticBlock({
  x: 41.2, y: 1.4, z: CONVEYOR_Z, w: 2.6, h: 2.6, d: 3.4,
  color: 0x16a34a, emissive: 0x22c55e, emissiveIntensity: 0.28
});
const collectorPortal = new THREE.Mesh(
  new THREE.BoxGeometry(0.4, 1.8, 2.5),
  new THREE.MeshStandardMaterial({ color: 0x4ade80, emissive: 0x22c55e, emissiveIntensity: 0.9 })
);
collectorPortal.position.set(39.9, 1.3, CONVEYOR_Z);
scene.add(collectorPortal);

const collectorRadar = new THREE.Mesh(
  new THREE.BoxGeometry(1.8, 0.25, 0.4),
  new THREE.MeshStandardMaterial({ color: 0xfacc15, emissive: 0xf59e0b, emissiveIntensity: 0.45 })
);
collectorRadar.position.set(41.2, 3.0, CONVEYOR_Z);
scene.add(collectorRadar);

const collectorSign = createPriceSignSprite('KOLEKTOR CASH', 'Jual Otomatis!', '#22c55e');
collectorSign.position.set(41.2, 4.3, CONVEYOR_Z);
scene.add(collectorSign);

// Tycoon Perimeter Trees
addStyledTree(47, 0.0, -3, 'pine', 1.2, true);
addStyledTree(47, 0.0, 15, 'oak', 1.2, true);
addStyledTree(22, 0.0, -6, 'bamboo', 1.15, true);

let cash = 25;
let tycoonMultiplier = 1;
const droppedBlocks = [];
const activeDroppers = [];

function updateCashUI() {
  cashText.textContent = `$${cash}`;
  updateLeaderboardUI(starsCollected, cash);
}
updateCashUI();

function createDropperMachine(x, z, color, value, interval = 1.6) {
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

  const piston = new THREE.Mesh(
    new THREE.CylinderGeometry(0.42, 0.34, 0.68, 10),
    new THREE.MeshStandardMaterial({ color: 0x0f172a })
  );
  piston.position.set(0, 2.45, 0);
  group.add(leg, arm, piston);
  group.position.set(x, 0.25, z);
  scene.add(group);

  activeDroppers.push({ x, z, color, value, timer: 0.5, interval, piston, pulse: 0 });
}

createDropperMachine(25.6, CONVEYOR_Z, 0x3b82f6, 10, 1.55);

function spawnDroppedBlock(x, z, color, value) {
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

let hasUpgraderGate = false;
const UPGRADER_X = 34.0;

const tycoonPads = [];
function addPressurePlate({ id, title, cost, x, z, onBuy }) {
  const plateMesh = new THREE.Mesh(
    new THREE.BoxGeometry(2.6, 0.24, 2.6),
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
  sign.position.set(x, 2.1, z);
  scene.add(sign);

  tycoonPads.push({ id, title, cost, x, z, plateMesh, sign, bought: false, lastWarn: 0, onBuy });
}

addPressurePlate({
  id: 'walls',
  title: 'Dinding Pabrik',
  cost: 30,
  x: 25.0,
  z: 12.2,
  onBuy: () => {
    addStaticBlock({ x: 33, y: 2.2, z: -4.5, w: 24, h: 4.0, d: 0.9, color: 0x64748b, studColor: '#94a3b8' });
    addStaticBlock({ x: 44.5, y: 2.2, z: 6.0, w: 0.9, h: 4.0, d: 22, color: 0x64748b, studColor: '#94a3b8' });
    addStaticBlock({ x: 33, y: 2.2, z: 16.5, w: 24, h: 4.0, d: 0.9, color: 0x64748b, studColor: '#94a3b8' });
    showToast('UPGRADE DIBELI!', 'Dinding Pabrik Roblox Terbangun!', '#4ade80');
  }
});

addPressurePlate({
  id: 'dropper2',
  title: 'Dropper Stroberi',
  cost: 60,
  x: 29.5,
  z: 12.2,
  onBuy: () => {
    createDropperMachine(29.2, CONVEYOR_Z, 0xf43f5e, 18, 1.45);
    showToast('MESIN BARU!', 'Dropper Stroberi (+$18/balok)', '#f472b6');
  }
});

addPressurePlate({
  id: 'upgrader',
  title: 'Laser Pengganda x2',
  cost: 110,
  x: 34.0,
  z: 12.2,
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
  x: 38.5,
  z: 12.2,
  onBuy: () => {
    createDropperMachine(32.2, CONVEYOR_Z, 0x06b6d4, 35, 1.32);
    showToast('DROPPER BERLIAN!', '+$35 per balok ke Kolektor!', '#38bdf8');
  }
});

addPressurePlate({
  id: 'garden_cafe',
  title: 'Taman Sakura Pabrik',
  cost: 240,
  x: 27.5,
  z: 0.0,
  onBuy: () => {
    addStyledTree(25.2, 0.25, -1.8, 'sakura', 0.95, true);
    addStyledTree(38.8, 0.25, -1.8, 'bamboo', 0.95, true);
    addParkBench(32.0, 0.25, -2.0, 0);
    addStarCollectible(32.0, 2.0, -2.0);
    showToast('TAMAN SAKURA!', 'Pabrik jadi sejuk & berhadiah Koin!', '#f472b6');
  }
});

addPressurePlate({
  id: 'statue',
  title: 'Menara Raja Blox',
  cost: 320,
  x: 37.5,
  z: 0.0,
  onBuy: () => {
    addStaticBlock({ x: 33, y: 1.1, z: 0.0, w: 3.4, h: 1.8, d: 3.4, color: 0xf59e0b, studColor: '#fde047' });
    addStarCollectible(33, 3.4, 0.0);
    SoundFX.victory();
    showToast('STAGE CLEARED!', 'Menara Raja Blox Selesai — Ambil Koin!', '#fde047');
  }
});

// Sync HUD total coin count cleanly after placing all collectibles
starsText.textContent = `🪙 0/${collectibles.length}`;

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
  } else if (accessoryId === 'panda_beanie') {
    const cap = new THREE.Mesh(new THREE.BoxGeometry(0.84, 0.34, 0.80), new THREE.MeshStandardMaterial({ color: 0x22c55e }));
    cap.position.y = 0.48;
    const leaf = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.22, 0.16), new THREE.MeshStandardMaterial({ color: 0x86efac }));
    leaf.position.y = 0.72;
    headGroup.add(cap, leaf);
  } else if (accessoryId === 'bell_collar') {
    const collar = new THREE.Mesh(new THREE.BoxGeometry(0.94, 0.14, 0.64), new THREE.MeshStandardMaterial({ color: 0xf43f5e }));
    collar.position.set(0, -0.44, 0);
    const bell = new THREE.Mesh(new THREE.SphereGeometry(0.14, 12, 10), new THREE.MeshStandardMaterial({ color: 0xfacc15, metalness: 0.5, roughness: 0.2 }));
    bell.position.set(0, -0.50, -0.34);
    headGroup.add(collar, bell);
  } else if (accessoryId === 'rainbow_bow') {
    const bowL = new THREE.Mesh(new THREE.BoxGeometry(0.26, 0.20, 0.16), new THREE.MeshStandardMaterial({ color: 0xf43f5e }));
    bowL.position.set(0.28, 0.52, -0.10);
    const bowR = new THREE.Mesh(new THREE.BoxGeometry(0.26, 0.20, 0.16), new THREE.MeshStandardMaterial({ color: 0x3b82f6 }));
    bowR.position.set(0.52, 0.52, -0.10);
    headGroup.add(bowL, bowR);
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
  position: new CANNON.Vec3(0, 2.4, 10)
});
playerBody.addShape(new CANNON.Sphere(0.46), new CANNON.Vec3(0, -0.82, 0));
playerBody.addShape(new CANNON.Box(new CANNON.Vec3(0.45, 0.75, 0.38)), new CANNON.Vec3(0, 0.25, 0));
world.addBody(playerBody);

let activeCheckpoint = checkpoints[0].pos.clone();
let lastGroundedTime = 0;
let jumpBufferTime = -999;
let jumpsRemaining = 2;
let doubleJumpSpin = 0;
let dashTimer = 0;
let dashCooldownUntil = 0;
let walkPhase = 0;
let currentYaw = 0;
let isShattered = false;
let respawnAtTime = 0;

function triggerJetDash() {
  const now = performance.now();
  if (isShattered || now < dashCooldownUntil) return;
  dashTimer = 0.28;
  dashCooldownUntil = now + 1700;
  SoundFX.dash();
  document.body.classList.add('is-dashing');
  if (dashBtn) dashBtn.classList.add('cooling');
  const fwdX = -Math.sin(currentYaw);
  const fwdZ = -Math.cos(currentYaw);
  playerBody.velocity.x = fwdX * 22.0;
  playerBody.velocity.z = fwdZ * 22.0;
  if (playerBody.velocity.y < 2.2) playerBody.velocity.y = 2.6;
  spawnParticleBurst(avatar.root.position, [0x22d3ee, 0xfacc15, 0xffffff], 12, 8.0);
}

function triggerShatterDeath() {
  if (isShattered) return;
  isShattered = true;
  respawnAtTime = performance.now() + 1150;
  avatar.root.visible = false;
  playerBody.velocity.set(0, 0, 0);
  SoundFX.shatter();
  showToast('OUCH!', 'Kena Rintangan — Respawn...', '#f87171');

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
let lastBounceSoundAt = 0;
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
    jumpsRemaining = 2;
  }
  const kind = body?.userData?.kind;
  if (kind === 'bounce') {
    const bVel = body?.userData?.bounceVel || 22.5;
    playerBody.velocity.y = bVel;
    const t = performance.now();
    if (t - lastBounceSoundAt > 250) {
      lastBounceSoundAt = t;
      SoundFX.bounce();
      spawnParticleBurst(avatar.root.position, [0x22d3ee, 0x38bdf8, 0xffffff], 8, 6.5);
    }
    showToast('BOING!', 'Lompatan Super Trampolin!', '#38bdf8');
  } else if (kind === 'kill') {
    triggerShatterDeath();
  }
});

respawnBtn.addEventListener('click', () => {
  SoundFX.unlock();
  respawnAtCheckpoint();
});
tpObbyBtn.addEventListener('click', () => {
  SoundFX.unlock();
  SoundFX.checkpoint();
  isShattered = false;
  avatar.root.visible = true;
  playerBody.position.set(0, 2.2, 2.0);
  playerBody.velocity.set(0, 0, 0);
  showToast('ZONA OBBY 7 TAHAP', 'Lompati rintangan hingga Kastil Puncak!', '#f472b6');
});
tpTycoonBtn.addEventListener('click', () => {
  SoundFX.unlock();
  SoundFX.checkpoint();
  isShattered = false;
  avatar.root.visible = true;
  playerBody.position.set(25.0, 2.2, 15.0);
  playerBody.velocity.set(0, 0, 0);
  showToast('ZONA TYCOON', 'Injak tombol hijau untuk bangun pabrik!', '#4ade80');
});
tpForestBtn.addEventListener('click', () => {
  SoundFX.unlock();
  SoundFX.checkpoint();
  isShattered = false;
  avatar.root.visible = true;
  playerBody.position.set(FOREST_X + 6, 2.2, 17.0);
  playerBody.velocity.set(0, 0, 0);
  showToast('HUTAN & MENARA', 'Jelajahi pohon sakura, danau & trampolin!', '#38bdf8');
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
  if ((e.key === 'Shift' || k === 'e') && !e.repeat) {
    SoundFX.unlock();
    triggerJetDash();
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
let camDist = 11.0;
let targetCamDist = 11.0;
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
  targetCamDist = Math.max(4.5, Math.min(28.0, targetCamDist + e.deltaY * 0.01));
}, { passive: false });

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
  SoundFX.unlock();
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
  SoundFX.unlock();
  jumpBufferTime = performance.now();
}, { passive: false });
jumpBtn.addEventListener('click', () => {
  SoundFX.unlock();
  jumpBufferTime = performance.now();
});

if (dashBtn) {
  dashBtn.addEventListener('touchstart', (e) => {
    e.preventDefault();
    SoundFX.unlock();
    triggerJetDash();
  }, { passive: false });
  dashBtn.addEventListener('click', () => {
    SoundFX.unlock();
    triggerJetDash();
  });
}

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
    targetCamDist = Math.max(4.5, Math.min(28.0, targetCamDist - (d - prevPinchDist) * 0.03));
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
const camLookTarget = new THREE.Vector3(0, 2, 10);
let lastTime = performance.now();

function animate(now) {
  requestAnimationFrame(animate);
  const dt = Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000));
  lastTime = now;
  const elapsedSec = now / 1000;

  // 1. Living World Nature Animations (Wind-sway trees, flowers, clouds, critters, NPCs)
  for (const t of animatedTrees) {
    t.canopy.rotation.z = Math.sin(elapsedSec * t.speed + t.phase) * 0.04;
    t.canopy.rotation.x = Math.cos(elapsedSec * (t.speed * 0.8) + t.phase) * 0.025;
  }
  for (const f of animatedFlowers) {
    f.group.rotation.z = Math.sin(elapsedSec * 2.4 + f.phase) * 0.12;
  }
  for (const cl of driftingClouds) {
    cl.mesh.position.x = cl.baseX + Math.sin(elapsedSec * 0.09 * cl.speed + cl.phase) * 14;
  }
  for (const cr of flyingCritters) {
    const ang = elapsedSec * cr.speed + cr.phase;
    cr.group.position.set(
      cr.cx + Math.cos(ang) * cr.radius,
      cr.cz + Math.sin(elapsedSec * 3.1 + cr.phase) * 0.55,
      cr.cy + Math.sin(ang) * cr.radius
    );
    cr.group.rotation.y = -ang + Math.PI / 2;
    const flap = Math.sin(elapsedSec * 16 + cr.phase) * 0.55;
    cr.wingL.rotation.z = flap;
    cr.wingR.rotation.z = -flap;
  }
  for (const npc of npcFriends) {
    npc.root.position.y = npc.baseY + Math.abs(Math.sin(elapsedSec * 2.2 + npc.phase)) * 0.08;
    npc.waveArmPivot.rotation.z = -2.3 + Math.sin(elapsedSec * 5.0 + npc.phase) * 0.35;
  }

  // Update Particles & Floating Cash Popups
  for (let i = fxParticles.length - 1; i >= 0; i--) {
    const p = fxParticles[i];
    p.life -= dt;
    if (p.life <= 0) {
      scene.remove(p.mesh);
      fxParticles.splice(i, 1);
    } else {
      p.vy -= 18 * dt;
      p.mesh.position.x += p.vx * dt;
      p.mesh.position.y += p.vy * dt;
      p.mesh.position.z += p.vz * dt;
      p.mesh.rotation.x += 6 * dt;
      p.mesh.rotation.y += 6 * dt;
      const sc = Math.max(0.05, p.life / p.maxLife);
      p.mesh.scale.setScalar(sc);
    }
  }
  for (let i = floatingSprites.length - 1; i >= 0; i--) {
    const fs = floatingSprites[i];
    fs.life -= dt;
    if (fs.life <= 0) {
      scene.remove(fs.sprite);
      floatingSprites.splice(i, 1);
    } else {
      fs.sprite.position.y += 1.6 * dt;
      fs.sprite.material.opacity = Math.max(0, fs.life / fs.maxLife);
    }
  }

  // 2. Shatter Timer Auto-Respawn
  if (isShattered && now >= respawnAtTime) {
    respawnAtCheckpoint('Respawn di Checkpoint!');
  }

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

  // 3. Pulse Kill Bricks & Animate Moving / Spinning Obstacles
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

  for (const sp of spinningObstacles) {
    const angle = elapsedSec * sp.speed;
    sp.mesh.rotation.y = angle;
    sp.body.quaternion.setFromEuler(0, angle, 0);
  }

  // 4. Tycoon Conveyor + Animated Dropper Pistons + Collector Radar + Pressure Plates
  conveyorTex.offset.y -= dt * 1.45;
  collectorRadar.rotation.y += dt * 2.2;

  for (const dr of activeDroppers) {
    dr.timer -= dt;
    if (dr.pulse > 0) dr.pulse = Math.max(0, dr.pulse - dt * 4);
    dr.piston.position.y = 2.45 - Math.sin(dr.pulse * Math.PI) * 0.25;
    if (dr.timer <= 0) {
      dr.timer = dr.interval;
      dr.pulse = 1.0;
      spawnDroppedBlock(dr.x, dr.z, dr.color, dr.value);
    }
  }

  for (let i = droppedBlocks.length - 1; i >= 0; i--) {
    const blk = droppedBlocks[i];
    const bx = blk.body.position.x;
    const by = blk.body.position.y;
    const bz = blk.body.position.z;

    if (bx >= CONVEYOR_MIN_X - 0.5 && bx <= CONVEYOR_MAX_X + 0.3 && Math.abs(bz - CONVEYOR_Z) < 1.5 && by < 1.4) {
      blk.body.velocity.x = 3.9;
      blk.body.velocity.z += (CONVEYOR_Z - bz) * 3.0 * dt;
    }

    if (hasUpgraderGate && !blk.upgraded && bx >= UPGRADER_X) {
      blk.upgraded = true;
      blk.value *= tycoonMultiplier;
      blk.mesh.material.color.setHex(0xfacc15);
      blk.mesh.material.emissive.setHex(0xf59e0b);
      blk.mesh.material.emissiveIntensity = 0.45;
    }

    if (bx >= 39.6 && Math.abs(bz - CONVEYOR_Z) < 1.9) {
      cash += blk.value;
      updateCashUI();
      SoundFX.cash();
      const sp = createFloatingCashSprite(`+$${blk.value}`);
      sp.position.set(40.2, 3.0, CONVEYOR_Z);
      scene.add(sp);
      floatingSprites.push({ sprite: sp, life: 0.9, maxLife: 0.9 });
      scene.remove(blk.mesh);
      world.removeBody(blk.body);
      droppedBlocks.splice(i, 1);
      continue;
    }

    blk.mesh.position.copy(blk.body.position);
    blk.mesh.quaternion.copy(blk.body.quaternion);
  }

  if (!isShattered) {
    for (const pad of tycoonPads) {
      if (pad.bought) continue;
      const dist = Math.hypot(playerBody.position.x - pad.x, playerBody.position.z - pad.z);
      if (dist < 1.6 && playerBody.position.y < 2.8) {
        if (cash >= pad.cost) {
          cash -= pad.cost;
          updateCashUI();
          pad.bought = true;
          SoundFX.buy();
          spawnParticleBurst(new THREE.Vector3(pad.x, 1.0, pad.z), [0x4ade80, 0xfacc15, 0xffffff], 14, 8.5);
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

  // 5. Player Movement & Physics Step
  if (!isShattered) {
    const rayFrom = new CANNON.Vec3(playerBody.position.x, playerBody.position.y - 0.75, playerBody.position.z);
    const rayTo = new CANNON.Vec3(playerBody.position.x, playerBody.position.y - 1.38, playerBody.position.z);
    const rayResult = new CANNON.RaycastResult();
    world.raycastClosest(rayFrom, rayTo, { skipBackfaces: true }, rayResult);
    if (rayResult.hasHit && rayResult.body && rayResult.body.id !== playerBody.id) {
      lastGroundedTime = now;
      jumpsRemaining = 2;
    }
    const isGrounded = (now - lastGroundedTime) < 130;

    if (comboTimer > 0) {
      comboTimer -= dt;
      if (comboTimer <= 0) {
        comboCount = 0;
        if (comboBadgeEl) comboBadgeEl.classList.remove('active');
      }
    }

    if (dashTimer > 0) {
      dashTimer -= dt;
      if (Math.random() < 0.65) {
        spawnParticleBurst(avatar.root.position, [0x22d3ee, 0xffffff], 2, 3.5);
      }
      if (dashTimer <= 0) {
        document.body.classList.remove('is-dashing');
      }
    }
    if (dashBtn && now >= dashCooldownUntil) {
      dashBtn.classList.remove('cooling');
    }

    for (const br of boostRings) {
      br.mesh.rotation.z += dt * 1.9;
      if (now > br.cooldownAt && avatar.root.position.distanceTo(br.pos) < 2.2) {
        br.cooldownAt = now + 1100;
        dashTimer = 0.42;
        document.body.classList.add('is-dashing');
        const fwdX = -Math.sin(currentYaw);
        const fwdZ = -Math.cos(currentYaw);
        playerBody.velocity.x = fwdX * 23.0;
        playerBody.velocity.z = fwdZ * 23.0;
        playerBody.velocity.y = Math.max(playerBody.velocity.y, 6.2);
        comboBonusPoints += 25;
        SoundFX.bounce();
        spawnParticleBurst(br.pos, [0x22d3ee, 0xfacc15, 0xffffff], 14, 9.0);
        updateLeaderboardUI(starsCollected, cash);
        showToast('TURBO RING!', '+25 Skor Kecepatan!', '#22d3ee');
      }
    }

    let inputRight = (keys.d ? 1 : 0) - (keys.a ? 1 : 0) + touchJoyX;
    let inputForward = (keys.w ? 1 : 0) - (keys.s ? 1 : 0) - touchJoyY;
    const inputLen = Math.hypot(inputRight, inputForward);
    if (inputLen > 1) {
      inputRight /= inputLen;
      inputForward /= inputLen;
    }

    const moveSpeed = dashTimer > 0 ? 19.5 : 10.4;
    const fwdX = -Math.sin(camYaw);
    const fwdZ = -Math.cos(camYaw);
    const rightX = Math.cos(camYaw);
    const rightZ = -Math.sin(camYaw);

    const wishVX = (fwdX * inputForward + rightX * inputRight) * moveSpeed;
    const wishVZ = (fwdZ * inputForward + rightZ * inputRight) * moveSpeed;

    if (dashTimer <= 0) {
      const accel = isGrounded ? 17 : 9.0;
      playerBody.velocity.x += (wishVX - playerBody.velocity.x) * Math.min(1, accel * dt);
      playerBody.velocity.z += (wishVZ - playerBody.velocity.z) * Math.min(1, accel * dt);
    }

    if ((now - jumpBufferTime) < 140) {
      if (isGrounded) {
        playerBody.velocity.y = 13.4;
        jumpBufferTime = -999;
        lastGroundedTime = 0;
        jumpsRemaining = 1;
        SoundFX.jump(false);
        spawnParticleBurst(new THREE.Vector3(playerBody.position.x, playerBody.position.y - 0.9, playerBody.position.z), [0xffffff, 0xe2e8f0], 5, 4.0);
      } else if (jumpsRemaining > 0) {
        playerBody.velocity.y = 12.6;
        jumpBufferTime = -999;
        jumpsRemaining = 0;
        doubleJumpSpin = Math.PI * 2;
        SoundFX.jump(true);
        spawnParticleBurst(new THREE.Vector3(playerBody.position.x, playerBody.position.y - 0.7, playerBody.position.z), [0x38bdf8, 0xfacc15, 0xffffff], 10, 6.2);
      }
    }

    world.step(1 / 60, dt, 3);

    if (playerBody.position.y < -12) {
      SoundFX.shatter();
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
    if (doubleJumpSpin > 0) {
      const spinStep = Math.min(doubleJumpSpin, dt * 15);
      doubleJumpSpin -= spinStep;
      avatar.root.rotation.y = currentYaw + doubleJumpSpin;
    } else {
      avatar.root.rotation.y = currentYaw;
    }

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
      if (horizSpeed > 3.2) SoundFX.step();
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
      col.mesh.rotation.y += dt * 2.5;
      col.mesh.position.y = col.baseY + Math.sin(elapsedSec * 3.2 + col.mesh.position.x) * 0.24;
      if (col.mesh.position.distanceTo(avatar.root.position) < 1.75) {
        col.collected = true;
        col.mesh.visible = false;
        starsCollected += 1;
        comboCount += 1;
        comboTimer = 5.0;
        const bonus = comboCount > 1 ? comboCount * 10 : 0;
        comboBonusPoints += bonus;
        if (comboBadgeEl) {
          comboBadgeEl.textContent = `x${comboCount} COMBO`;
          comboBadgeEl.classList.toggle('active', comboCount >= 2);
        }
        SoundFX.coin(comboCount);
        spawnParticleBurst(col.mesh.position, [0xfacc15, 0xfef08a, 0xffffff], 12, 7.5);
        starsText.textContent = `🪙 ${starsCollected}/${collectibles.length}`;
        updateLeaderboardUI(starsCollected, cash);
        showToast(
          comboCount >= 2 ? `COMBO x${comboCount}!` : '+1 KOIN!',
          `Koin: ${starsCollected}/${collectibles.length}${bonus > 0 ? ` (+${bonus} Bonus)` : ''}`,
          '#fde047'
        );
      }
    }

    for (const cp of checkpoints) {
      cp.flag.rotation.y = Math.sin(elapsedSec * 4.5 + cp.num) * 0.14;
      const d = Math.hypot(avatar.root.position.x - cp.pos.x, avatar.root.position.z - cp.pos.z);
      const dy = Math.abs(avatar.root.position.y - cp.pos.y);
      if (d < 2.5 && dy < 2.4 && (!cp.activated || activeCheckpoint !== cp.pos)) {
        cp.activated = true;
        cp.flagMat.color.setHex(0x22c55e);
        cp.flagMat.emissive.setHex(0x16a34a);
        if (activeCheckpoint.distanceTo(cp.pos) > 0.5) {
          activeCheckpoint = cp.pos.clone();
          currentStageNum = Math.max(currentStageNum, cp.num);
          updateStageProgressUI();
          SoundFX.checkpoint();
          spawnParticleBurst(cp.pos, [0x4ade80, 0xfacc15, 0xffffff], 14, 8.0);
          updateLeaderboardUI(starsCollected, cash);
          showToast('STAGE CLEARED!', `Checkpoint ${cp.num}/7 Tersimpan`, '#4ade80');
        }
      }
    }

    if (trophyZone) {
      trophyGroup.rotation.y += dt * 1.6;
      if (!trophyZone.reached && avatar.root.position.distanceTo(trophyZone.pos) < 2.5) {
        trophyZone.reached = true;
        currentStageNum = 8;
        updateStageProgressUI();
        SoundFX.victory();
        spawnParticleBurst(trophyZone.pos, [0xfacc15, 0xf43f5e, 0x38bdf8, 0x4ade80], 26, 11.5);
        updateLeaderboardUI(starsCollected, cash);
        showToast('STAGE CLEARED!', 'Semua 7 Tahap Obby Ditaklukkan!', '#fde047');
        if (window.AndroidBridge && typeof window.AndroidBridge.onGoalReached === 'function') {
          window.AndroidBridge.onGoalReached(starsCollected);
        }
      }
    }
  } else {
    world.step(1 / 60, dt, 3);
  }

  // 6. Dynamic Real-Time Shadow Frustum Tracking Player
  dirLight.position.set(avatar.root.position.x + 24, avatar.root.position.y + 42, avatar.root.position.z + 20);
  dirLight.target.position.set(avatar.root.position.x, avatar.root.position.y, avatar.root.position.z);
  dirLight.target.updateMatrixWorld();

  // 7. Smooth Third-Person Orbit Camera Behind Character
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
