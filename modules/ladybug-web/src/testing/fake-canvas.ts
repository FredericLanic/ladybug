/** Pour les tests : le peu d'un canvas 2D que le voile utilise. */
export function fakeContext() {
  return {
    globalCompositeOperation: 'source-over',
    fillStyle: '' as unknown,
    fills: [] as number[][],
    fillRect(...values: number[]) {
      this.fills.push(values);
    },
    beginPath() {},
    arc(..._values: number[]) {},
    fill() {},
    createRadialGradient: () => ({ addColorStop() {} }),
  };
}

export function fakeCanvas() {
  const context = fakeContext();
  return { width: 0, height: 0, context, getContext: () => context };
}
