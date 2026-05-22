import webSocket from '@ohos.net.webSocket';

export interface QueueEventMessage {
  doctorId?: number;
  visitDate?: string;
  eventType?: string;
  appointmentId?: number;
  message?: string;
}

interface WebSocketCloseInfo {
  code: number;
  reason: string;
}

export class QueueWsClient {
  private socket?: webSocket.WebSocket;
  private onMessageHandler?: (msg: QueueEventMessage) => void;
  private onStateHandler?: (online: boolean) => void;
  private manualClose: boolean = true;

  async connect(
    baseHttpUrl: string,
    onMessage: (msg: QueueEventMessage) => void,
    onState?: (online: boolean) => void
  ): Promise<void> {
    this.disconnect();
    this.manualClose = false;
    this.onMessageHandler = onMessage;
    this.onStateHandler = onState;
    this.socket = webSocket.createWebSocket();

    this.socket.on('open', (_err: Object, _data: Object) => {
      if (this.onStateHandler) {
        this.onStateHandler(true);
      }
    });

    this.socket.on('message', (_err: Object, data: string | ArrayBuffer) => {
      const text = this.toText(data);
      if (!text) {
        return;
      }
      try {
        const parsed = JSON.parse(text) as QueueEventMessage;
        if (this.onMessageHandler) {
          this.onMessageHandler(parsed);
        }
      } catch {
        if (this.onMessageHandler) {
          this.onMessageHandler({ message: text });
        }
      }
    });

    this.socket.on('close', (_err: Object, _data: WebSocketCloseInfo) => {
      if (this.onStateHandler) {
        this.onStateHandler(false);
      }
    });

    this.socket.on('error', (_err: Object) => {
      if (this.onStateHandler) {
        this.onStateHandler(false);
      }
    });

    try {
      await this.socket.connect(this.toWsUrl(baseHttpUrl));
    } catch (err) {
      if (this.onStateHandler) {
        this.onStateHandler(false);
      }
      throw this.toError(err);
    }
  }

  disconnect(): void {
    this.manualClose = true;
    if (this.socket) {
      try {
        void this.socket.close({ code: 1000, reason: 'manual close' });
      } catch {
      }
      this.socket = undefined;
    }
    if (this.onStateHandler) {
      this.onStateHandler(false);
    }
  }

  private toWsUrl(baseHttpUrl: string): string {
    const normalized = baseHttpUrl.endsWith('/') ? baseHttpUrl.slice(0, -1) : baseHttpUrl;
    if (normalized.startsWith('https://')) {
      return `wss://${normalized.slice(8)}/ws/queue`;
    }
    if (normalized.startsWith('http://')) {
      return `ws://${normalized.slice(7)}/ws/queue`;
    }
    return `ws://${normalized}/ws/queue`;
  }

  private toError(err: Object): Error {
    if (typeof err === 'string') {
      return new Error(err);
    }
    return new Error('WebSocket 连接失败');
  }

  private toText(data: string | ArrayBuffer): string {
    if (typeof data === 'string') {
      return data;
    }
    const bytes = new Uint8Array(data);
    let content = '';
    for (let i = 0; i < bytes.length; i++) {
      content += String.fromCharCode(bytes[i]);
    }
    return content;
  }
}
