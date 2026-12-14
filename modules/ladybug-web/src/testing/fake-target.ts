/** Pour les tests : un objet qui retient ses écouteurs et peut déclencher des événements. */
export function fakeTarget() {
  const listeners = new Map<string, ((event: unknown) => void)[]>();
  return {
    addEventListener(type: string, listener: (event: never) => void) {
      listeners.set(type, [...(listeners.get(type) ?? []), listener as (event: unknown) => void]);
    },
    emit(type: string, event: unknown = {}) {
      listeners.get(type)?.forEach((listener) => listener(event));
    },
  };
}
