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
  alpha = 1;
  rotation = 0;
  destroyed = false;

  addChild(...added: Container[]) {
    this.children.push(...added);
  }

  removeChildren() {
    return this.children.splice(0);
  }

  destroy() {
    this.destroyed = true;
  }
}

export class Graphics extends Container {
  /** Les ordres de dessin, dans l'ordre : leur nom puis leurs valeurs. */
  calls: [string, ...unknown[]][] = [];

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

  constructor(readonly texture: unknown) {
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

export const Assets = {
  /** Une image « chargée » est remplacée par son adresse, ce qui permet de la reconnaître. */
  load: async (url: string): Promise<unknown> => url,
};
