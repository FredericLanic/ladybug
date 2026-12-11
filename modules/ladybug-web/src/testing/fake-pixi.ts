/**
 * Pour les tests : le peu de PixiJS que stage.ts utilise, sans carte graphique. Chaque objet
 * note ce qu'on lui demande, pour le relire dans le test.
 */

const point = () => ({
  x: 0,
  y: 0,
  set(x: number, y = x) {
    this.x = x;
    this.y = y;
  },
});

export class Container {
  children: Container[] = [];
  position = point();
  scale = point();
  alpha = 1;
  rotation = 0;
  destroyed = false;
  zIndex = 0;
  visible = true;
  tint = 0xffffff;
  sortableChildren = false;
  parent: Container | null = null;

  addChild(...added: Container[]) {
    added.forEach((child) => (child.parent = this));
    this.children.push(...added);
  }

  removeChildren() {
    const removed = this.children.splice(0);
    removed.forEach((child) => (child.parent = null));
    return removed;
  }

  /** Comme PixiJS, un objet détruit quitte son parent. */
  destroy() {
    this.destroyed = true;
    const index = this.parent?.children.indexOf(this) ?? -1;
    if (index >= 0) {
      this.parent!.children.splice(index, 1);
    }
  }
}

export class Graphics extends Container {
  /** Les ordres de dessin, dans l'ordre : leur nom puis leurs valeurs. */
  calls: [string, ...unknown[]][] = [];

  clear() {
    this.calls = [];
    return this;
  }

  private note(name: string, values: unknown[]) {
    this.calls.push([name, ...values]);
    return this;
  }

  moveTo(...values: number[]) {
    return this.note('moveTo', values);
  }

  lineTo(...values: number[]) {
    return this.note('lineTo', values);
  }

  arc(...values: number[]) {
    return this.note('arc', values);
  }

  rect(...values: number[]) {
    return this.note('rect', values);
  }

  circle(...values: number[]) {
    return this.note('circle', values);
  }

  fill(style: unknown) {
    return this.note('fill', [style]);
  }

  stroke(style: unknown) {
    return this.note('stroke', [style]);
  }
}

export class Sprite extends Container {
  anchor = point();

  constructor(public texture: unknown) {
    super();
  }
}

export class Text extends Container {
  anchor = point();
  text: string;

  constructor(options: { text: string }) {
    super();
    this.text = options.text;
  }
}

/** Les applications créées depuis le début du test. */
export const applications: Application[] = [];

export class Application {
  stage = new Container();
  canvas = { tag: 'canvas' };
  size = { width: 0, height: 0 };
  resizes = 0;
  private loop: (() => void)[] = [];
  ticker = { add: (step: () => void) => this.loop.push(step) };

  /** Un tour de la boucle d'affichage. */
  tick() {
    this.loop.forEach((step) => step());
  }
  renderer = {
    resize: (width: number, height: number) => {
      this.size = { width, height };
      this.resizes++;
    },
  };

  constructor() {
    applications.push(this);
  }

  async init() {}
}

/** Une texture tirée d'un canvas : on compte ses mises à jour. */
export const Texture = {
  from: (resource: unknown) => {
    const source = {
      updates: 0,
      update() {
        this.updates++;
      },
    };
    return { resource, source };
  },
};

export const Assets = {
  /** Une image « chargée » est remplacée par son adresse, ce qui permet de la reconnaître. */
  load: async ({ src }: { src: string; parser: string }): Promise<unknown> => src,
};
