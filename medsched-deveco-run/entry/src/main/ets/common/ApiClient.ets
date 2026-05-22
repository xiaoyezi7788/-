import http from '@ohos.net.http';

const DEFAULT_BACKEND_CANDIDATES: string[] = [
  'http://172.20.10.6:8080',
  'http://10.0.2.2:8080',
  'http://127.0.0.1:8080',
  'http://localhost:8080'
];

export class ApiClient {
  private baseUrl: string;
  private token: string = '';

  constructor(baseUrl: string = 'http://172.20.10.6:8080') {
    this.baseUrl = baseUrl;
  }

  setBaseUrl(baseUrl: string): void {
    this.baseUrl = this.normalizeBaseUrl(baseUrl);
  }

  setToken(token: string): void {
    this.token = token;
  }

  async detectBaseUrl(preferredBaseUrl?: string): Promise<string> {
    return this.detectBaseUrlFromCandidates(this.collectCandidateBaseUrls(preferredBaseUrl));
  }

  async detectBaseUrlFromCandidates(baseUrls: string[]): Promise<string> {
    const candidates = baseUrls;
    for (let i = 0; i < candidates.length; i++) {
      const candidate = candidates[i];
      if (await this.probeBaseUrl(candidate)) {
        this.setBaseUrl(candidate);
        return this.baseUrl;
      }
    }
    throw new Error('未检测到可用后端，请确认 8080 服务已启动');
  }

  async getJson<T>(path: string): Promise<T> {
    return this.requestJson<T>(path, http.RequestMethod.GET);
  }

  async postJson<T>(path: string, body?: Object): Promise<T> {
    return this.requestJson<T>(path, http.RequestMethod.POST, body);
  }

  async putJson<T>(path: string, body?: Object): Promise<T> {
    return this.requestJson<T>(path, http.RequestMethod.PUT, body);
  }

  private async requestJson<T>(
    path: string,
    method: http.RequestMethod,
    body?: Object
  ): Promise<T> {
    const client = http.createHttp();
    try {
      const headers: Record<string, string> = {
        'Content-Type': 'application/json'
      };
      if (this.token) {
        headers['Authorization'] = `Bearer ${this.token}`;
      }

      const options: http.HttpRequestOptions = {
        method,
        connectTimeout: 5000,
        readTimeout: 10000,
        header: headers
      };
      if (body) {
        options.extraData = JSON.stringify(body);
      }

      const resp = await client.request(this.fullUrl(path), options);

      const text = this.toText(resp.result);
      if (resp.responseCode < 200 || resp.responseCode >= 300) {
        const msg = this.extractErrorMessage(text);
        throw new Error(`HTTP ${resp.responseCode}: ${msg}`);
      }

      if (!text) {
        return JSON.parse('{}') as T;
      }
      return JSON.parse(text) as T;
    } finally {
      client.destroy();
    }
  }

  private collectCandidateBaseUrls(preferredBaseUrl?: string): string[] {
    const candidates: string[] = [];
    this.pushCandidate(candidates, preferredBaseUrl ?? this.baseUrl);
    for (let i = 0; i < DEFAULT_BACKEND_CANDIDATES.length; i++) {
      this.pushCandidate(candidates, DEFAULT_BACKEND_CANDIDATES[i]);
    }
    return candidates;
  }

  private pushCandidate(candidates: string[], baseUrl: string): void {
    const normalized = this.normalizeBaseUrl(baseUrl);
    if (!normalized || candidates.indexOf(normalized) >= 0) {
      return;
    }
    candidates.push(normalized);
  }

  private async probeBaseUrl(baseUrl: string): Promise<boolean> {
    const client = http.createHttp();
    try {
      const resp = await client.request(`${this.normalizeBaseUrl(baseUrl)}/api/auth/login`, {
        method: http.RequestMethod.POST,
        connectTimeout: 1500,
        readTimeout: 2000,
        header: {
          'Content-Type': 'application/json'
        },
        extraData: JSON.stringify({
          username: 'detector',
          password: 'detector'
        })
      });
      return resp.responseCode > 0 && resp.responseCode !== 404;
    } catch {
      return false;
    } finally {
      client.destroy();
    }
  }

  private fullUrl(path: string): string {
    const normalized = path.startsWith('/') ? path : `/${path}`;
    return `${this.normalizeBaseUrl(this.baseUrl)}${normalized}`;
  }

  private normalizeBaseUrl(baseUrl: string): string {
    const trimmed = (baseUrl ?? '').trim();
    if (!trimmed) {
      return '';
    }
    return trimmed.endsWith('/') ? trimmed.slice(0, -1) : trimmed;
  }

  private toText(result: string | Object | ArrayBuffer): string {
    if (typeof result === 'string') {
      return result;
    }
    if (result instanceof ArrayBuffer) {
      const bytes = new Uint8Array(result);
      let content = '';
      for (let i = 0; i < bytes.length; i++) {
        content += String.fromCharCode(bytes[i]);
      }
      return content;
    }
    return JSON.stringify(result ?? {});
  }

  private extractErrorMessage(raw: string): string {
    if (!raw) {
      return '请求失败';
    }
    try {
      const obj = JSON.parse(raw) as ErrorMessageDto;
      return obj.message ?? obj.detail ?? raw;
    } catch {
      return raw;
    }
  }
}

interface ErrorMessageDto {
  message?: string;
  detail?: string;
}
