import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { RoomEnvironment } from 'three/examples/jsm/environments/RoomEnvironment.js';
import { ChevronDown, ChevronUp, Play, RotateCcw, Shield } from 'lucide-react';

export type HeldItemType =
  | 'sword'
  | 'pickaxe'
  | 'shovel'
  | 'torch'
  | 'bucket'
  | 'block'
  | 'apple'
  | 'bow'
  | 'empty';

export type MovementState = 'idle' | 'walk' | 'climb' | 'swim';

interface SimConfig {
  item: HeldItemType;
  movement: MovementState;
  animationSpeed: number;
  swingSpeedTicks: number;
  offsetX: number;
  offsetY: number;
  offsetZ: number;
  isUsing: boolean;
}

const ITEM_OPTIONS: { id: HeldItemType; label: string }[] = [
  { id: 'sword', label: 'Меч' },
  { id: 'pickaxe', label: 'Кирка' },
  { id: 'shovel', label: 'Лопата' },
  { id: 'torch', label: 'Факел' },
  { id: 'bucket', label: 'Ведро воды' },
  { id: 'block', label: 'Блок дуба' },
  { id: 'apple', label: 'Яблоко' },
  { id: 'bow', label: 'Лук' },
  { id: 'empty', label: 'Рука' },
];

const MOVEMENT_OPTIONS: { id: MovementState; label: string }[] = [
  { id: 'idle', label: 'Стоит' },
  { id: 'walk', label: 'Ходьба' },
  { id: 'climb', label: 'Лестница' },
  { id: 'swim', label: 'Плавание' },
];

function easeInOutBack(x: number): number {
  const c1 = 1.70158;
  const c2 = c1 * 1.525;
  if (x < 0.5) {
    return (Math.pow(2 * x, 2) * ((c2 + 1) * 2 * x - c2)) / 2;
  }
  return (Math.pow(2 * x - 2, 2) * ((c2 + 1) * (x * 2 - 2) + c2) + 2) / 2;
}

function clamp(val: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, val));
}

function makePixelTexture(
  drawFn: (ctx: CanvasRenderingContext2D, size: number) => void,
  renderer: THREE.WebGLRenderer,
  size = 16
): THREE.CanvasTexture {
  const canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d')!;
  drawFn(ctx, size);
  const tex = new THREE.CanvasTexture(canvas);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.magFilter = THREE.NearestFilter;
  tex.minFilter = THREE.NearestFilter;
  tex.anisotropy = renderer.capabilities.getMaxAnisotropy();
  tex.needsUpdate = true;
  return tex;
}

function createSteveArm(renderer: THREE.WebGLRenderer): THREE.Group {
  const armGroup = new THREE.Group();

  const skinTex = makePixelTexture((ctx, s) => {
    ctx.fillStyle = '#c89572';
    ctx.fillRect(0, 0, s, s);
    for (let y = 0; y < s; y++) {
      for (let x = 0; x < s; x++) {
        if ((x + y * 3) % 5 === 0) {
          ctx.fillStyle = '#b9825d';
          ctx.fillRect(x, y, 1, 1);
        } else if ((x * 2 + y) % 7 === 0) {
          ctx.fillStyle = '#d3a382';
          ctx.fillRect(x, y, 1, 1);
        }
      }
    }
    ctx.fillStyle = '#a86e4c';
    ctx.fillRect(0, s - 2, s, 2);
  }, renderer);

  const sleeveTex = makePixelTexture((ctx, s) => {
    ctx.fillStyle = '#1896a3';
    ctx.fillRect(0, 0, s, s);
    for (let y = 0; y < s; y++) {
      for (let x = 0; x < s; x++) {
        if ((x + y) % 4 === 0) {
          ctx.fillStyle = '#147f8a';
          ctx.fillRect(x, y, 1, 1);
        }
      }
    }
    ctx.fillStyle = '#20b1bf';
    ctx.fillRect(0, 0, s, 2);
  }, renderer);

  const skinMat = new THREE.MeshStandardMaterial({
    map: skinTex,
    roughness: 0.78,
    metalness: 0.04,
  });

  const sleeveMat = new THREE.MeshStandardMaterial({
    map: sleeveTex,
    roughness: 0.88,
    metalness: 0.02,
  });

  const cuffMat = new THREE.MeshStandardMaterial({
    color: 0x0f6770,
    roughness: 0.82,
    metalness: 0.05,
  });

  // Forearm (skin)
  const forearm = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.56, 0.24), skinMat);
  forearm.position.set(0, 0.08, 0);
  forearm.castShadow = true;
  forearm.receiveShadow = true;
  armGroup.add(forearm);

  // Thumb/knuckle accent
  const thumb = new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.14, 0.1), skinMat);
  thumb.position.set(-0.11, 0.3, 0.08);
  armGroup.add(thumb);

  // Sleeve cuff collar
  const cuff = new THREE.Mesh(new THREE.BoxGeometry(0.258, 0.06, 0.258), cuffMat);
  cuff.position.set(0, -0.18, 0);
  armGroup.add(cuff);

  // Upper sleeve
  const sleeve = new THREE.Mesh(new THREE.BoxGeometry(0.254, 0.34, 0.254), sleeveMat);
  sleeve.position.set(0, -0.37, 0);
  sleeve.castShadow = true;
  armGroup.add(sleeve);

  return armGroup;
}

function buildItemMesh(type: HeldItemType, renderer: THREE.WebGLRenderer): THREE.Group {
  const root = new THREE.Group();
  if (type === 'empty') {
    return root;
  }

  const woodMat = new THREE.MeshStandardMaterial({ color: 0x6b4423, roughness: 0.82, metalness: 0.05 });
  const darkWoodMat = new THREE.MeshStandardMaterial({ color: 0x4b2f16, roughness: 0.88, metalness: 0.04 });
  const ironMat = new THREE.MeshStandardMaterial({ color: 0xcbd5e1, roughness: 0.26, metalness: 0.86 });
  const darkIronMat = new THREE.MeshStandardMaterial({ color: 0x64748b, roughness: 0.38, metalness: 0.78 });

  if (type === 'sword') {
    const diamondMat = new THREE.MeshStandardMaterial({ color: 0x38e2d7, roughness: 0.18, metalness: 0.45 });
    const diamondEdgeMat = new THREE.MeshStandardMaterial({ color: 0x8ef7ef, roughness: 0.14, metalness: 0.52 });

    const pommel = new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.08, 0.08), diamondMat);
    pommel.position.set(0, -0.22, 0);
    const grip = new THREE.Mesh(new THREE.BoxGeometry(0.055, 0.2, 0.055), woodMat);
    grip.position.set(0, -0.1, 0);
    const guard = new THREE.Mesh(new THREE.BoxGeometry(0.26, 0.055, 0.075), darkIronMat);
    guard.position.set(0, 0.02, 0);
    const bladeCore = new THREE.Mesh(new THREE.BoxGeometry(0.095, 0.62, 0.035), diamondMat);
    bladeCore.position.set(0, 0.35, 0);
    const bladeEdge = new THREE.Mesh(new THREE.BoxGeometry(0.115, 0.56, 0.018), diamondEdgeMat);
    bladeEdge.position.set(0, 0.36, 0);
    const tip = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.08, 0.028), diamondEdgeMat);
    tip.position.set(0, 0.68, 0);

    root.add(pommel, grip, guard, bladeCore, bladeEdge, tip);
  } else if (type === 'pickaxe') {
    const shaft = new THREE.Mesh(new THREE.BoxGeometry(0.055, 0.62, 0.055), woodMat);
    shaft.position.set(0, 0.14, 0);
    const collar = new THREE.Mesh(new THREE.BoxGeometry(0.085, 0.09, 0.085), darkIronMat);
    collar.position.set(0, 0.44, 0);
    const headLeft = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.075, 0.06), ironMat);
    headLeft.position.set(-0.12, 0.43, 0);
    headLeft.rotation.z = 0.18;
    const headRight = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.075, 0.06), ironMat);
    headRight.position.set(0.12, 0.43, 0);
    headRight.rotation.z = -0.18;
    const tipL = new THREE.Mesh(new THREE.BoxGeometry(0.1, 0.055, 0.05), ironMat);
    tipL.position.set(-0.24, 0.36, 0);
    tipL.rotation.z = 0.48;
    const tipR = new THREE.Mesh(new THREE.BoxGeometry(0.1, 0.055, 0.05), ironMat);
    tipR.position.set(0.24, 0.36, 0);
    tipR.rotation.z = -0.48;

    root.add(shaft, collar, headLeft, headRight, tipL, tipR);
  } else if (type === 'shovel') {
    const shaft = new THREE.Mesh(new THREE.BoxGeometry(0.055, 0.62, 0.055), woodMat);
    shaft.position.set(0, 0.14, 0);
    const socket = new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.08, 0.065), darkIronMat);
    socket.position.set(0, 0.44, 0);
    const spade = new THREE.Mesh(new THREE.BoxGeometry(0.2, 0.24, 0.035), ironMat);
    spade.position.set(0, 0.56, 0);
    const tip = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.06, 0.03), ironMat);
    tip.position.set(0, 0.69, 0);

    root.add(shaft, socket, spade, tip);
  } else if (type === 'torch') {
    const stick = new THREE.Mesh(new THREE.BoxGeometry(0.085, 0.5, 0.085), darkWoodMat);
    stick.position.set(0, 0.15, 0);
    const emberMat = new THREE.MeshStandardMaterial({
      color: 0xff9d2e,
      emissive: 0xff6a00,
      emissiveIntensity: 1.8,
      roughness: 0.4,
    });
    const ember = new THREE.Mesh(new THREE.BoxGeometry(0.095, 0.095, 0.095), emberMat);
    ember.position.set(0, 0.44, 0);
    const flameMat = new THREE.MeshStandardMaterial({
      color: 0xffe47a,
      emissive: 0xffb703,
      emissiveIntensity: 2.2,
      roughness: 0.2,
      transparent: true,
      opacity: 0.9,
    });
    const flame = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.09, 0.06), flameMat);
    flame.position.set(0, 0.52, 0);
    const light = new THREE.PointLight(0xff9933, 2.2, 5.0);
    light.position.set(0, 0.56, 0);
    root.add(stick, ember, flame, light);
  } else if (type === 'bucket') {
    // 3D Blockbench bucket matching bucket.json / water_bucket.json
    const bottom = new THREE.Mesh(new THREE.BoxGeometry(0.26, 0.06, 0.26), darkIronMat);
    bottom.position.set(0, 0.0, 0);
    const wallN = new THREE.Mesh(new THREE.BoxGeometry(0.32, 0.28, 0.035), ironMat);
    wallN.position.set(0, 0.16, -0.14);
    const wallS = new THREE.Mesh(new THREE.BoxGeometry(0.32, 0.28, 0.035), ironMat);
    wallS.position.set(0, 0.16, 0.14);
    const wallE = new THREE.Mesh(new THREE.BoxGeometry(0.035, 0.28, 0.28), ironMat);
    wallE.position.set(0.14, 0.16, 0);
    const wallW = new THREE.Mesh(new THREE.BoxGeometry(0.035, 0.28, 0.28), ironMat);
    wallW.position.set(-0.14, 0.16, 0);
    const waterMat = new THREE.MeshStandardMaterial({
      color: 0x2f7df6,
      roughness: 0.12,
      metalness: 0.1,
      transparent: true,
      opacity: 0.88,
    });
    const water = new THREE.Mesh(new THREE.BoxGeometry(0.24, 0.03, 0.24), waterMat);
    water.position.set(0, 0.25, 0);
    const handle = new THREE.Mesh(new THREE.TorusGeometry(0.15, 0.018, 6, 12, Math.PI), darkIronMat);
    handle.position.set(0, 0.28, 0);
    handle.rotation.x = 0.25;
    root.add(bottom, wallN, wallS, wallE, wallW, water, handle);
  } else if (type === 'block') {
    const plankTex = makePixelTexture((ctx, s) => {
      ctx.fillStyle = '#b78b53';
      ctx.fillRect(0, 0, s, s);
      ctx.fillStyle = '#976c3a';
      for (let y = 0; y < s; y += 4) {
        ctx.fillRect(0, y, s, 1);
      }
      ctx.fillStyle = '#c89b62';
      ctx.fillRect(2, 1, 6, 2);
      ctx.fillRect(9, 5, 5, 2);
      ctx.fillRect(1, 9, 7, 2);
      ctx.fillRect(8, 13, 6, 2);
      ctx.fillStyle = '#7f572b';
      ctx.fillRect(7, 0, 1, 4);
      ctx.fillRect(12, 4, 1, 4);
      ctx.fillRect(4, 8, 1, 4);
      ctx.fillRect(10, 12, 1, 4);
    }, renderer);
    const blockMat = new THREE.MeshStandardMaterial({ map: plankTex, roughness: 0.85, metalness: 0.02 });
    const cube = new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.38, 0.38), blockMat);
    cube.position.set(0, 0.16, 0);
    cube.castShadow = true;
    root.add(cube);
  } else if (type === 'apple') {
    const goldMat = new THREE.MeshStandardMaterial({ color: 0xfacc15, roughness: 0.2, metalness: 0.82 });
    const appleBody = new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.22, 0.22), goldMat);
    appleBody.position.set(0, 0.12, 0);
    const appleTop = new THREE.Mesh(new THREE.BoxGeometry(0.18, 0.04, 0.18), goldMat);
    appleTop.position.set(0, 0.24, 0);
    const stem = new THREE.Mesh(new THREE.BoxGeometry(0.035, 0.07, 0.035), darkWoodMat);
    stem.position.set(0, 0.28, 0);
    const leaf = new THREE.Mesh(
      new THREE.BoxGeometry(0.08, 0.03, 0.05),
      new THREE.MeshStandardMaterial({ color: 0x4ade80, roughness: 0.7 })
    );
    leaf.position.set(0.045, 0.29, 0);
    leaf.rotation.z = -0.3;
    root.add(appleBody, appleTop, stem, leaf);
  } else if (type === 'bow') {
    const limbTop = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.28, 0.05), woodMat);
    limbTop.position.set(0, 0.24, 0.06);
    limbTop.rotation.x = -0.35;
    const grip = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.22, 0.06), darkWoodMat);
    grip.position.set(0, 0.02, 0);
    const limbBot = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.28, 0.05), woodMat);
    limbBot.position.set(0, -0.2, 0.06);
    limbBot.rotation.x = 0.35;
    const stringMat = new THREE.MeshStandardMaterial({ color: 0xe2e8f0, roughness: 0.6 });
    const bowString = new THREE.Mesh(new THREE.BoxGeometry(0.012, 0.68, 0.012), stringMat);
    bowString.position.set(0, 0.02, 0.14);
    root.add(limbTop, grip, limbBot, bowString);
  }

  return root;
}

export const ViewmodelViewport: React.FC = () => {
  const mountRef = useRef<HTMLDivElement | null>(null);
  const [dockOpen, setDockOpen] = useState(true);
  const [webglError, setWebglError] = useState<string | null>(null);

  const [config, setConfig] = useState<SimConfig>({
    item: 'sword',
    movement: 'idle',
    animationSpeed: 8.0,
    swingSpeedTicks: 9,
    offsetX: 0,
    offsetY: 0,
    offsetZ: 0,
    isUsing: false,
  });

  const configRef = useRef<SimConfig>(config);
  configRef.current = config;

  const swingTimerRef = useRef<{ active: boolean; progress: number }>({ active: false, progress: 0 });
  const useTicksRef = useRef<number>(0);

  const triggerSwing = () => {
    swingTimerRef.current = { active: true, progress: 0 };
  };

  const resetOffsets = () => {
    setConfig((prev) => ({
      ...prev,
      animationSpeed: 8.0,
      swingSpeedTicks: 9,
      offsetX: 0,
      offsetY: 0,
      offsetZ: 0,
    }));
  };

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const isSoftwareGl = (() => {
      try {
        const gl = document.createElement('canvas').getContext('webgl2');
        if (!gl) return true;
        const ext = gl.getExtension('WEBGL_debug_renderer_info');
        const param = ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER;
        const gpu = String(gl.getParameter(param));
        gl.getExtension('WEBGL_lose_context')?.loseContext();
        return /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(gpu);
      } catch {
        return true;
      }
    })();

    let renderer: THREE.WebGLRenderer;
    try {
      renderer = new THREE.WebGLRenderer({
        antialias: !isSoftwareGl,
        powerPreference: 'high-performance',
      });
    } catch {
      setWebglError('WebGL недоступен в этом браузере. Используйте вкладки исходного кода и миграции API.');
      return;
    }

    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.05;
    renderer.setPixelRatio(isSoftwareGl ? 1 : Math.min(window.devicePixelRatio, 2));
    renderer.setSize(container.clientWidth, container.clientHeight);
    renderer.shadowMap.enabled = !isSoftwareGl;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    container.appendChild(renderer.domElement);

    const onContextLost = (e: Event) => {
      e.preventDefault();
      setWebglError('Контекст WebGL был сброшен системой.');
    };
    const onContextRestored = () => setWebglError(null);
    renderer.domElement.addEventListener('webglcontextlost', onContextLost);
    renderer.domElement.addEventListener('webglcontextrestored', onContextRestored);

    const scene = new THREE.Scene();
    scene.background = new THREE.Color(0x0f172a);
    scene.fog = new THREE.FogExp2(0x0f172a, 0.055);

    const pmrem = new THREE.PMREMGenerator(renderer);
    scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
    pmrem.dispose();

    const camera = new THREE.PerspectiveCamera(
      70,
      container.clientWidth / Math.max(1, container.clientHeight),
      0.05,
      80
    );
    camera.position.set(0, 1.62, 0);

    // Warm key + cool sky/ground fill
    const keyLight = new THREE.DirectionalLight(0xfff1d6, 2.2);
    keyLight.position.set(5, 8, 4);
    keyLight.castShadow = !isSoftwareGl;
    keyLight.shadow.bias = -0.0005;
    keyLight.shadow.normalBias = 0.02;
    scene.add(keyLight);

    const hemiLight = new THREE.HemisphereLight(0x93c5fd, 0x1e293b, 0.85);
    scene.add(hemiLight);

    // Stylized 1.8.9 world backdrop grid/blocks
    const worldGroup = new THREE.Group();
    const grassTex = makePixelTexture((ctx, s) => {
      ctx.fillStyle = '#365314';
      ctx.fillRect(0, 0, s, s);
      for (let y = 0; y < s; y++) {
        for (let x = 0; x < s; x++) {
          if ((x * 5 + y * 3) % 7 === 0) {
            ctx.fillStyle = '#3f6212';
            ctx.fillRect(x, y, 1, 1);
          } else if ((x + y * 2) % 9 === 0) {
            ctx.fillStyle = '#2d4411';
            ctx.fillRect(x, y, 1, 1);
          }
        }
      }
    }, renderer);
    grassTex.wrapS = THREE.RepeatWrapping;
    grassTex.wrapT = THREE.RepeatWrapping;
    grassTex.repeat.set(36, 36);

    const ground = new THREE.Mesh(
      new THREE.PlaneGeometry(72, 72),
      new THREE.MeshStandardMaterial({ map: grassTex, roughness: 0.94, metalness: 0.0 })
    );
    ground.rotation.x = -Math.PI / 2;
    ground.receiveShadow = true;
    worldGroup.add(ground);

    const stoneMat = new THREE.MeshStandardMaterial({ color: 0x334155, roughness: 0.9 });
    const stonePositions: [number, number, number][] = [
      [-2.5, 0.5, -4.5],
      [-1.5, 0.5, -4.5],
      [-2.5, 1.5, -4.5],
      [2.2, 0.5, -5.2],
      [3.2, 0.5, -5.2],
      [0.4, 0.5, -6.5],
    ];
    for (const [bx, by, bz] of stonePositions) {
      const b = new THREE.Mesh(new THREE.BoxGeometry(1, 1, 1), stoneMat);
      b.position.set(bx, by, bz);
      b.castShadow = true;
      b.receiveShadow = true;
      worldGroup.add(b);
    }
    scene.add(worldGroup);

    // First-person viewmodel rig attached to camera
    const viewmodelRoot = new THREE.Group();
    camera.add(viewmodelRoot);
    scene.add(camera);

    const armPivot = new THREE.Group();
    const armMesh = createSteveArm(renderer);
    armPivot.add(armMesh);
    viewmodelRoot.add(armPivot);

    const itemAnchor = new THREE.Group();
    armPivot.add(itemAnchor);

    let currentItemType: HeldItemType | null = null;
    let currentItemMesh: THREE.Group | null = null;

    const syncItemMesh = (type: HeldItemType) => {
      if (currentItemType === type) return;
      if (currentItemMesh) {
        itemAnchor.remove(currentItemMesh);
        currentItemMesh.traverse((obj) => {
          if (obj instanceof THREE.Mesh) {
            obj.geometry.dispose();
            if (Array.isArray(obj.material)) obj.material.forEach((m) => m.dispose());
            else obj.material.dispose();
          }
        });
      }
      currentItemType = type;
      currentItemMesh = buildItemMesh(type, renderer);
      itemAnchor.add(currentItemMesh);
    };
    syncItemMesh(configRef.current.item);

    if (!isSoftwareGl) {
      renderer.compile(scene, camera);
    }

    // Physics state matching MixinItemRenderer.java
    let swingAngleX = 0;
    let swingAngleY = 0;
    let swingVelX = 0;
    let swingVelY = 0;
    let swimCounter = 0;
    let climbLerp = 0;
    let walkPhase = 0;
    let lastTime = performance.now();
    let frameId = 0;
    let disposed = false;

    const deg = THREE.MathUtils.degToRad;

    function afterDraw(cb: () => void) {
      const gl = renderer.getContext() as WebGL2RenderingContext;
      if (!gl || typeof gl.fenceSync !== 'function') {
        frameId = window.setTimeout(cb, 80);
        return;
      }
      const sync = gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0);
      gl.flush();
      const poll = () => {
        if (disposed) return;
        const state = sync && gl.getSyncParameter(sync, gl.SYNC_STATUS);
        if (state === gl.UNSIGNALED) {
          frameId = window.setTimeout(poll, 5);
        } else {
          if (sync) gl.deleteSync(sync);
          frameId = window.setTimeout(cb, 80);
        }
      };
      frameId = window.setTimeout(poll, 5);
    }

    const tick = () => {
      if (disposed) return;
      const now = performance.now();
      const rawDt = Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000));
      lastTime = now;

      const cfg = configRef.current;
      syncItemMesh(cfg.item);

      const tt = rawDt * cfg.animationSpeed;
      const swingDurationSec = cfg.swingSpeedTicks / 20;

      // Advance swingProgress
      if (swingTimerRef.current.active) {
        swingTimerRef.current.progress += rawDt / swingDurationSec;
        if (swingTimerRef.current.progress >= 1.0) {
          swingTimerRef.current.active = false;
          swingTimerRef.current.progress = 0;
        }
      }
      const swingProgress = swingTimerRef.current.progress;
      const swingRot =
        swingProgress < 0.6
          ? Math.sin(clamp(swingProgress, 0, 0.12506) * 12.56)
          : Math.sin(clamp(swingProgress, 0.62532, 0.75038) * 12.56);
      const swing = easeInOutBack(Math.sin(swingProgress * Math.PI));

      // Use duration tracking (Sword block / Eat / Bow)
      if (cfg.isUsing && cfg.item !== 'empty') {
        useTicksRef.current = Math.min(40, useTicksRef.current + rawDt * 20);
      } else {
        useTicksRef.current = Math.max(0, useTicksRef.current - rawDt * 40);
      }

      // Reset base transforms
      viewmodelRoot.position.set(cfg.offsetX * 0.15, cfg.offsetY * 0.15, -cfg.offsetZ * 0.15);
      viewmodelRoot.rotation.set(0, 0, 0);

      // Contextual movement animations
      if (cfg.movement === 'walk') {
        walkPhase += rawDt * 8.5;
        const bobX = Math.cos(walkPhase) * 0.028;
        const bobY = Math.abs(Math.sin(walkPhase)) * 0.032;
        viewmodelRoot.position.x += bobX;
        viewmodelRoot.position.y -= bobY;
        camera.position.y = 1.62 + Math.abs(Math.sin(walkPhase)) * 0.045;
      } else {
        camera.position.y = THREE.MathUtils.damp(camera.position.y, 1.62, 10, rawDt);
      }

      if (cfg.movement === 'climb') {
        climbLerp = Math.min(1, climbLerp + 0.1 * tt);
        const h = Math.cos((now * 0.002) * 2.0);
        viewmodelRoot.rotation.x += deg(-16 * climbLerp + (cfg.item === 'torch' ? 4 : 18) * h);
        viewmodelRoot.position.y += 0.05;
        viewmodelRoot.position.z -= 0.08;
      } else {
        climbLerp *= Math.pow(0.88, tt);
      }

      if (cfg.movement === 'swim') {
        swimCounter += 0.12 * tt;
        const wave = Math.sin(swimCounter * 1.5);
        viewmodelRoot.position.x += 0.06 * wave;
        viewmodelRoot.position.y += -0.05 + 0.035 * Math.abs(wave);
        viewmodelRoot.position.z -= 0.08;
        viewmodelRoot.rotation.x += deg(-14 * wave);
        viewmodelRoot.rotation.z += deg(8 * wave);
      } else {
        swimCounter = 0;
      }

      // Idle subtle breathing
      const breathe = Math.sin(now * 0.0022) * 0.008;
      viewmodelRoot.position.y += breathe;

      // Base arm pose (matching MixinItemRenderer)
      armPivot.position.set(0.56, -0.46, -0.78);
      armPivot.rotation.set(deg(34), deg(22), deg(-34), 'YXZ');
      armPivot.scale.set(0.92, 0.92, 0.92);

      // Apply swing motion
      if (swingProgress > 0) {
        if (cfg.item === 'empty') {
          armPivot.position.x -= 0.14 * swing;
          armPivot.position.y += 0.14 * swing + 0.1 * swingRot;
          armPivot.position.z -= 0.34 * swing;
          armPivot.rotation.y += deg(32 * swing - 10 * swingRot);
          armPivot.rotation.x -= deg(28 * swing - 10 * swingRot);
        } else if (cfg.item === 'sword') {
          armPivot.position.x += 0.16 * swingRot - 0.1 * swing;
          armPivot.position.y += 0.15 * swingRot;
          armPivot.position.z -= 0.32 * swing;
          armPivot.rotation.z -= deg(55 * swingRot);
          armPivot.rotation.x -= deg(38 * swing);
        } else if (cfg.item === 'shovel') {
          armPivot.position.y += 0.12 * swingRot;
          armPivot.position.z -= 0.18 * swing;
          armPivot.rotation.x -= deg(35 * swingRot - 28 * swing);
        } else {
          armPivot.position.x += 0.08 * swingRot;
          armPivot.position.y += 0.08 * swingRot;
          armPivot.position.z -= 0.25 * swing;
          armPivot.rotation.x -= deg(36 * swing);
        }
      }

      // Apply active UseAction (1.8.9 Sword Block, Apple Eat, Bow Draw)
      const useDur = useTicksRef.current;
      if (useDur > 0.01) {
        if (cfg.item === 'sword') {
          const s = Math.min(1, useDur / 4);
          const s2 = Math.min(1, useDur / 6);
          armPivot.position.x -= 0.28 * s;
          armPivot.position.y += 0.08 * s;
          armPivot.position.z -= 0.14 * s;
          armPivot.rotation.y += deg(55 * s);
          armPivot.rotation.x += deg(12 * Math.sin(s2 * Math.PI) - 10 * s);
          armPivot.rotation.z += deg(24 * s);
        } else if (cfg.item === 'apple') {
          const pitchDelta = Math.min(1, useDur / 5);
          const chew = Math.sin((useDur / 2) * Math.PI) * 0.04;
          armPivot.position.x -= 0.42 * pitchDelta;
          armPivot.position.y += 0.2 * pitchDelta + chew;
          armPivot.position.z += 0.12 * pitchDelta;
          armPivot.rotation.y += deg(38 * pitchDelta);
        } else if (cfg.item === 'bow') {
          const f1 = Math.min(1, useDur / 16);
          armPivot.position.x -= 0.22 * f1;
          armPivot.position.z -= 0.15 * f1;
          armPivot.rotation.y += deg(18 * f1);
          armPivot.rotation.z += deg(22 * f1);
        }
      }

      // Torch spring-damper physics
      if (cfg.item === 'torch') {
        const moveImpulse = cfg.movement === 'walk' ? Math.sin(walkPhase) * 1.4 : 0;
        swingVelY += (moveImpulse + swingProgress * 4.0) * tt * 0.35;
        swingVelX += (cfg.movement === 'walk' ? Math.cos(walkPhase * 2) * 0.8 : 0) * tt * 0.25;
        swingVelY -= 0.12 * swingAngleY * tt;
        swingVelX -= 0.12 * swingAngleX * tt;
        const damp = Math.pow(0.88, tt);
        swingVelY *= damp;
        swingVelX *= damp;
        swingAngleY += swingVelY * tt;
        swingAngleX += swingVelX * tt;
      } else {
        swingAngleX *= 0.85;
        swingAngleY *= 0.85;
      }

      // Item anchor relative to the hand tip
      itemAnchor.position.set(-0.04, 0.34, 0.1);
      itemAnchor.rotation.set(deg(-42 + swingAngleX * 1.6), deg(-28 + swingAngleY * 1.6), deg(18), 'YXZ');

      if (cfg.item === 'block') {
        itemAnchor.position.set(-0.06, 0.36, 0.14);
        itemAnchor.rotation.set(deg(-15), deg(25), deg(12));
      } else if (cfg.item === 'bucket') {
        itemAnchor.position.set(-0.05, 0.33, 0.14);
        itemAnchor.rotation.set(deg(-22), deg(12), deg(8));
      } else if (cfg.item === 'apple') {
        itemAnchor.position.set(-0.05, 0.36, 0.12);
        itemAnchor.rotation.set(deg(-10), deg(15), deg(10));
      }

      renderer.render(scene, camera);
      if (isSoftwareGl) {
        afterDraw(tick);
      } else {
        frameId = requestAnimationFrame(tick);
      }
    };

    tick();

    const handleResize = () => {
      if (!container) return;
      const w = container.clientWidth;
      const h = Math.max(1, container.clientHeight);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    };
    window.addEventListener('resize', handleResize);

    return () => {
      disposed = true;
      cancelAnimationFrame(frameId);
      clearTimeout(frameId);
      window.removeEventListener('resize', handleResize);
      renderer.domElement.removeEventListener('webglcontextlost', onContextLost);
      renderer.domElement.removeEventListener('webglcontextrestored', onContextRestored);
      if (currentItemMesh) {
        currentItemMesh.traverse((obj) => {
          if (obj instanceof THREE.Mesh) {
            obj.geometry.dispose();
            if (Array.isArray(obj.material)) obj.material.forEach((m) => m.dispose());
            else obj.material.dispose();
          }
        });
      }
      renderer.dispose();
      if (renderer.domElement.parentNode === container) {
        container.removeChild(renderer.domElement);
      }
    };
  }, []);

  return (
    <div className="relative w-full h-[calc(100vh-64px)] min-h-[560px] overflow-hidden bg-[#0F172A]">
      {webglError ? (
        <div className="flex flex-col items-center justify-center w-full h-full px-6 text-center">
          <p className="text-base font-medium text-slate-200 max-w-md">{webglError}</p>
        </div>
      ) : (
        <div
          ref={mountRef}
          onMouseDown={(e) => {
            if (e.button === 0) {
              triggerSwing();
            } else if (e.button === 2) {
              setConfig((p) => ({ ...p, isUsing: true }));
            }
          }}
          onMouseUp={(e) => {
            if (e.button === 2) {
              setConfig((p) => ({ ...p, isUsing: false }));
            }
          }}
          onMouseLeave={() => {
            setConfig((p) => ({ ...p, isUsing: false }));
          }}
          onContextMenu={(e) => e.preventDefault()}
          className="w-full h-full cursor-crosshair select-none"
        />
      )}

      {/* Subtle crosshair in center */}
      {!webglError && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
          <div className="relative w-4 h-4 opacity-55">
            <div className="absolute left-1/2 top-0 h-full w-0.5 -translate-x-1/2 bg-white/80" />
            <div className="absolute top-1/2 left-0 w-full h-0.5 -translate-y-1/2 bg-white/80" />
          </div>
        </div>
      )}

      {/* Minimal Top-Left Viewport Caption */}
      <div className="pointer-events-none absolute top-4 left-6 z-10">
        <p className="text-xs font-medium text-slate-300">
          Предпросмотр от первого лица (1.8.9 Forge) · ЛКМ — удар, ПКМ — блок / использование
        </p>
      </div>

      {/* Collapsible Bottom Control Dock */}
      <div className="absolute bottom-5 left-1/2 -translate-x-1/2 z-20 w-[min(940px,94vw)] flex flex-col items-center">
        <button
          type="button"
          onClick={() => setDockOpen((v) => !v)}
          className="mb-1.5 inline-flex items-center gap-1.5 px-3 py-1.5 rounded-t-lg bg-[#0B1120] border border-b-0 border-slate-700/80 text-xs font-medium text-slate-300 hover:text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
        >
          {dockOpen ? <ChevronDown className="w-3.5 h-3.5" /> : <ChevronUp className="w-3.5 h-3.5" />}
          <span>{dockOpen ? 'Скрыть панель' : 'Показать панель'}</span>
        </button>

        {dockOpen && (
          <div className="w-full rounded-xl bg-[#0B1120]/95 border border-slate-700/80 p-4 shadow-2xl">
            <div className="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-slate-800">
              {/* Item selector */}
              <div className="flex flex-wrap items-center gap-1 bg-slate-900 p-1 rounded-lg border border-slate-800">
                {ITEM_OPTIONS.map((opt) => (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => setConfig((p) => ({ ...p, item: opt.id }))}
                    className={`px-2.5 py-1.5 rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                      config.item === opt.id
                        ? 'bg-emerald-500 text-slate-950'
                        : 'text-slate-300 hover:text-white hover:bg-slate-800'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>

              {/* Action triggers */}
              <div className="flex items-center gap-2 shrink-0">
                <button
                  type="button"
                  onClick={triggerSwing}
                  className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  <Play className="w-3.5 h-3.5" />
                  <span>Удар</span>
                </button>
                <button
                  type="button"
                  onMouseDown={() => setConfig((p) => ({ ...p, isUsing: true }))}
                  onMouseUp={() => setConfig((p) => ({ ...p, isUsing: false }))}
                  onMouseLeave={() => setConfig((p) => ({ ...p, isUsing: false }))}
                  onClick={() => setConfig((p) => ({ ...p, isUsing: !p.isUsing }))}
                  className={`inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg border text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    config.isUsing
                      ? 'bg-amber-500 text-slate-950 border-amber-400'
                      : 'bg-slate-900 text-slate-200 border-slate-700 hover:border-slate-500'
                  }`}
                >
                  <Shield className="w-3.5 h-3.5" />
                  <span>Блок / Использование</span>
                </button>
              </div>
            </div>

            <div className="pt-3 grid grid-cols-1 md:grid-cols-12 gap-4 items-center">
              {/* Movement mode */}
              <div className="md:col-span-5 flex items-center gap-1 bg-slate-900 p-1 rounded-lg border border-slate-800">
                {MOVEMENT_OPTIONS.map((m) => (
                  <button
                    key={m.id}
                    type="button"
                    onClick={() => setConfig((p) => ({ ...p, movement: m.id }))}
                    className={`flex-1 px-2 py-1.5 rounded-md text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                      config.movement === m.id
                        ? 'bg-slate-700 text-white'
                        : 'text-slate-400 hover:text-slate-200'
                    }`}
                  >
                    {m.label}
                  </button>
                ))}
              </div>

              {/* Numeric sliders matching HoldMyItemsConfig.java */}
              <div className="md:col-span-6 grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                <label className="flex flex-col gap-1 text-slate-300">
                  <span className="flex justify-between font-mono text-[11px] tabular-nums">
                    <span>Скорость</span>
                    <span>{config.animationSpeed.toFixed(1)}</span>
                  </span>
                  <input
                    type="range"
                    min={1}
                    max={15}
                    step={0.5}
                    value={config.animationSpeed}
                    onChange={(e) => setConfig((p) => ({ ...p, animationSpeed: Number(e.target.value) }))}
                    className="accent-emerald-500 cursor-pointer"
                  />
                </label>

                <label className="flex flex-col gap-1 text-slate-300">
                  <span className="flex justify-between font-mono text-[11px] tabular-nums">
                    <span>Тики удара</span>
                    <span>{config.swingSpeedTicks}</span>
                  </span>
                  <input
                    type="range"
                    min={6}
                    max={12}
                    step={1}
                    value={config.swingSpeedTicks}
                    onChange={(e) => setConfig((p) => ({ ...p, swingSpeedTicks: Number(e.target.value) }))}
                    className="accent-emerald-500 cursor-pointer"
                  />
                </label>

                <label className="flex flex-col gap-1 text-slate-300">
                  <span className="flex justify-between font-mono text-[11px] tabular-nums">
                    <span>Сдвиг X</span>
                    <span>{config.offsetX.toFixed(1)}</span>
                  </span>
                  <input
                    type="range"
                    min={-2}
                    max={2}
                    step={0.1}
                    value={config.offsetX}
                    onChange={(e) => setConfig((p) => ({ ...p, offsetX: Number(e.target.value) }))}
                    className="accent-emerald-500 cursor-pointer"
                  />
                </label>

                <label className="flex flex-col gap-1 text-slate-300">
                  <span className="flex justify-between font-mono text-[11px] tabular-nums">
                    <span>Сдвиг Y</span>
                    <span>{config.offsetY.toFixed(1)}</span>
                  </span>
                  <input
                    type="range"
                    min={-2}
                    max={2}
                    step={0.1}
                    value={config.offsetY}
                    onChange={(e) => setConfig((p) => ({ ...p, offsetY: Number(e.target.value) }))}
                    className="accent-emerald-500 cursor-pointer"
                  />
                </label>
              </div>

              <div className="md:col-span-1 flex justify-end">
                <button
                  type="button"
                  onClick={resetOffsets}
                  title="Сбросить настройки"
                  className="p-2 rounded-lg bg-slate-900 border border-slate-800 text-slate-300 hover:text-white hover:border-slate-600 transition-colors cursor-pointer"
                >
                  <RotateCcw className="w-4 h-4" />
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
