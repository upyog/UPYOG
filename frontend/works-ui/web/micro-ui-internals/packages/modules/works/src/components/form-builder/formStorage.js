/**
 * LocalStorage persistence helpers for FormBuilder.
 * Uses Digit.LocalStorage (aliased to Digit.PersistantStorage -> window.localStorage)
 * with a safe fallback to window.localStorage in standalone environments.
 */

const PREFIX = "Digit.";

const getBackend = () => {
    if (typeof window === "undefined") return null;
    if (window.Digit?.LocalStorage?.get && window.Digit?.LocalStorage?.set && window.Digit?.LocalStorage?.del) {
        return window.Digit.LocalStorage;
    }
    if (window.Digit?.PersistantStorage?.get && window.Digit?.PersistantStorage?.set && window.Digit?.PersistantStorage?.del) {
        return window.Digit.PersistantStorage;
    }
    try {
        if ("localStorage" in window && window.localStorage !== null) {
            return {
                get: (key) => {
                    const raw = window.localStorage.getItem(`${PREFIX}${key}`);
                    if (!raw || raw === "undefined") return null;
                    const item = JSON.parse(raw);
                    if (item?.expiry && Date.now() > item.expiry) {
                        window.localStorage.removeItem(`${PREFIX}${key}`);
                        return null;
                    }
                    return item && "value" in item ? item.value : item;
                },
                set: (key, value, ttl = 86400) => {
                    window.localStorage.setItem(
                        `${PREFIX}${key}`,
                        JSON.stringify({ value, ttl, expiry: Date.now() + ttl * 1000 })
                    );
                },
                del: (key) => {
                    window.localStorage.removeItem(`${PREFIX}${key}`);
                },
            };
        }
    } catch {
        return null;
    }
    return null;
};

/**
 * Recursively strips non-serializable browser File/Blob instances before saving
 * to localStorage, while preserving uploaded metadata (fileStoreId, name, documentName, etc.).
 */
export function serializeForStorage(value) {
    if (value == null || typeof value !== "object") return value;
    if (typeof File !== "undefined" && value instanceof File) return undefined;
    if (typeof Blob !== "undefined" && value instanceof Blob) return undefined;
    if (Array.isArray(value)) {
        return value.map(serializeForStorage).filter((v) => v !== undefined);
    }
    const out = {};
    Object.entries(value).forEach(([k, v]) => {
        if (k === "file" && v && typeof v === "object" && ((typeof File !== "undefined" && v instanceof File) || (typeof Blob !== "undefined" && v instanceof Blob))) {
            return;
        }
        const cleaned = serializeForStorage(v);
        if (cleaned !== undefined) out[k] = cleaned;
    });
    return out;
}

export function loadPersistedForm(key) {
    if (!key) return null;
    const store = getBackend();
    if (!store) return null;
    try {
        const data = store.get(key);
        return data && typeof data === "object" && !Array.isArray(data) ? data : null;
    } catch {
        return null;
    }
}

export function savePersistedForm(key, values, ttlSeconds = 86400) {
    if (!key) return;
    const store = getBackend();
    if (!store) return;
    try {
        store.set(key, serializeForStorage(values), ttlSeconds);
    } catch {
        // Ignore quota / private-mode storage errors
    }
}

export function clearPersistedForm(key) {
    if (!key) return;
    const store = getBackend();
    if (!store) return;
    try {
        store.del(key);
    } catch {
        // Ignore storage errors
    }
}
