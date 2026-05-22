(function () {
  const STORAGE_KEY = "medsched.portal.session";
  const BACKEND_STORAGE_KEY = "medsched.portal.backend";
  const DEFAULT_BACKEND_BASE_URL = "http://172.20.10.6:8080";

  function readSession() {
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      if (!parsed || typeof parsed !== "object" || !parsed.token || !parsed.role) {
        return null;
      }
      return parsed;
    } catch (_) {
      return null;
    }
  }

  function writeSession(loginResponse) {
    const session = {
      token: loginResponse.token,
      role: loginResponse.role,
      displayName: loginResponse.displayName || ""
    };
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    return session;
  }

  function clearSession() {
    window.localStorage.removeItem(STORAGE_KEY);
  }

  function normalizeBaseUrl(baseUrl) {
    const raw = String(baseUrl || "").trim();
    if (!raw) {
      return "";
    }
    const withProtocol = /^https?:\/\//i.test(raw) ? raw : `http://${raw}`;
    return withProtocol.endsWith("/") ? withProtocol.slice(0, -1) : withProtocol;
  }

  function inferBackendBaseUrl() {
    if (window.location.protocol === "http:" || window.location.protocol === "https:") {
      return normalizeBaseUrl(`${window.location.protocol}//${window.location.host}`);
    }
    return DEFAULT_BACKEND_BASE_URL;
  }

  function readBackendBaseUrl() {
    const stored = window.localStorage.getItem(BACKEND_STORAGE_KEY);
    return normalizeBaseUrl(stored) || inferBackendBaseUrl();
  }

  function writeBackendBaseUrl(baseUrl) {
    const normalized = normalizeBaseUrl(baseUrl) || DEFAULT_BACKEND_BASE_URL;
    window.localStorage.setItem(BACKEND_STORAGE_KEY, normalized);
    return normalized;
  }

  function apiUrl(path) {
    const normalizedPath = String(path || "").startsWith("/") ? path : `/${path}`;
    return `${readBackendBaseUrl()}${normalizedPath}`;
  }

  function wsUrl(path) {
    const normalizedPath = String(path || "/ws/queue").startsWith("/") ? (path || "/ws/queue") : `/${path}`;
    const baseUrl = readBackendBaseUrl();
    if (baseUrl.startsWith("https://")) {
      return `wss://${baseUrl.slice(8)}${normalizedPath}`;
    }
    if (baseUrl.startsWith("http://")) {
      return `ws://${baseUrl.slice(7)}${normalizedPath}`;
    }
    return `ws://${baseUrl}${normalizedPath}`;
  }

  function resolveNext(defaultPath) {
    const next = new URLSearchParams(window.location.search).get("next");
    return next && next.startsWith("/") ? next : defaultPath;
  }

  function buildLoginUrl(loginPath) {
    const next = window.location.pathname + window.location.search + window.location.hash;
    return `${loginPath}?next=${encodeURIComponent(next)}`;
  }

  function redirectToLogin(loginPath) {
    window.location.replace(buildLoginUrl(loginPath));
  }

  function requireRole(role, loginPath) {
    const session = readSession();
    if (!session || session.role !== role) {
      clearSession();
      redirectToLogin(loginPath);
      return null;
    }
    return session;
  }

  function redirectIfAuthenticated(role, homePath) {
    const session = readSession();
    if (session && session.role === role) {
      window.location.replace(resolveNext(homePath));
      return true;
    }
    return false;
  }

  function authHeaders(extra, session) {
    const current = session || readSession();
    if (!current || !current.token) {
      throw new Error("Missing session");
    }
    return {
      Authorization: `Bearer ${current.token}`,
      ...(extra || {})
    };
  }

  function logout(loginPath, keepNext) {
    clearSession();
    if (!loginPath) return;
    if (keepNext) {
      redirectToLogin(loginPath);
      return;
    }
    window.location.replace(loginPath);
  }

  window.portalAuth = {
    readSession,
    writeSession,
    clearSession,
    resolveNext,
    requireRole,
    redirectIfAuthenticated,
    authHeaders,
    redirectToLogin,
    logout,
    readBackendBaseUrl,
    writeBackendBaseUrl,
    apiUrl,
    wsUrl,
    normalizeBaseUrl
  };
})();
