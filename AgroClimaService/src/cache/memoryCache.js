export const createMemoryCache = ({ maxEntries = 500 } = {}) => {
  const store = new Map();

  return {
    get(key) {
      const entry = store.get(key);
      if (!entry) {
        return undefined;
      }
      return { value: entry.value, fresh: entry.expiresAt > Date.now() };
    },

    set(key, value, ttlMs) {
      if (store.has(key)) {
        store.delete(key);
      } else if (store.size >= maxEntries) {
        store.delete(store.keys().next().value);
      }
      store.set(key, { value, expiresAt: Date.now() + ttlMs });
    },
  };
};
