import '@testing-library/jest-dom';

function createMemoryStorage() {
  let store = {};
  return {
    getItem: (key) => (key in store ? store[key] : null),
    setItem: (key, value) => {
      store[key] = String(value);
    },
    removeItem: (key) => {
      delete store[key];
    },
    clear: () => {
      store = {};
    },
  };
}

if (typeof window !== 'undefined') {
  Object.defineProperty(window, 'localStorage', { value: createMemoryStorage(), writable: true });
  Object.defineProperty(window, 'sessionStorage', { value: createMemoryStorage(), writable: true });
}
