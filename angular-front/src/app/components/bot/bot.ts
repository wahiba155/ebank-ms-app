import {
  HttpDownloadProgressEvent,
  HttpClient,
  HttpErrorResponse,
  HttpEvent,
  HttpEventType,
} from '@angular/common/http';
import {
  Component,
  ElementRef,
  afterRenderEffect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MarkdownComponent } from 'ngx-markdown';
import { map } from 'rxjs';

import { API_CONFIG } from '../../config/api.config';
import { LoadingService } from '../../services/loading.service';
import { getHttpErrorMessage } from '../../services/http-error.util';

interface ChatMessage {
  id: number;
  role: 'user' | 'assistant';
  content: string;
}

type StreamEvent =
  | { type: 'SENT' }
  | { type: 'RESPONSE'; content: string }
  | { type: 'OTHER'; event: HttpEvent<string> };

@Component({
  selector: 'app-bot',
  imports: [FormsModule, MarkdownComponent],
  templateUrl: './bot.html',
  styleUrl: './bot.css',
})
export class Bot {
  private readonly http = inject(HttpClient);
  protected readonly loadingService = inject(LoadingService);

  private readonly chatUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.botServicePath}/chat`;
  private readonly chatStreamUrl = `${API_CONFIG.gatewayUrl}${API_CONFIG.botServicePath}/chat/stream`;

  private readonly messagesContainer = viewChild<ElementRef<HTMLDivElement>>('messagesContainer');

  protected readonly messages = signal<ChatMessage[]>([]);
  protected readonly waiting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly suggestions = [
    'Liste des comptes bancaires',
    'Liste des clients',
    'Liste des comptes bancaires du client 1',
    'Ajouter un compte bancaire avec une balance de 3400, de type CURRENT-ACCOUNT et pour le client 1',
  ];

  protected query = '';
  private nextMessageId = 1;

  constructor() {
    afterRenderEffect(() => {
      this.messages();
      const container = this.messagesContainer()?.nativeElement;
      if (container) {
        container.scrollTop = container.scrollHeight;
      }
    });
  }

  protected sendSuggestion(suggestion: string): void {
    if (this.waiting()) {
      return;
    }
    this.query = suggestion;
    this.askAgentStream();
  }

  /**
   * Appel classique (non streaming) vers GET /chat?query=...
   */
  protected askAgent(): void {
    const prompt = this.query.trim();
    if (!prompt || this.waiting()) {
      return;
    }

    this.query = '';
    this.errorMessage.set(null);
    this.appendMessage('user', prompt);
    const assistantId = this.appendMessage('assistant', '');
    this.waiting.set(true);

    this.http
      .get(this.chatUrl, {
        params: { query: prompt },
        responseType: 'text',
      })
      .subscribe({
        next: (response) => {
          this.updateAssistantMessage(assistantId, response);
        },
        error: (error: HttpErrorResponse) => {
          this.waiting.set(false);
          this.errorMessage.set(getHttpErrorMessage(error));
          this.removeAssistantMessage(assistantId);
        },
        complete: () => {
          this.waiting.set(false);
        },
      });
  }

  /**
   * Appel streaming vers GET /chat/stream?query=...
   * Les événements DownloadProgress contiennent le texte déjà reçu (partialText)
   * et l'événement Response contient la réponse finale.
   */
  protected askAgentStream(): void {
    const prompt = this.query.trim();
    if (!prompt || this.waiting()) {
      return;
    }

    this.query = '';
    this.errorMessage.set(null);
    this.appendMessage('user', prompt);
    const assistantId = this.appendMessage('assistant', '');
    this.waiting.set(true);

    this.http
      .get(this.chatStreamUrl, {
        params: { query: prompt },
        observe: 'events',
        reportProgress: true,
        responseType: 'text',
      })
      .pipe(
        map((event: HttpEvent<string>): StreamEvent => {
          switch (event.type) {
            case HttpEventType.Sent:
              return { type: 'SENT' };
            case HttpEventType.DownloadProgress: {
              const progressEvent = event as HttpDownloadProgressEvent;
              return { type: 'RESPONSE', content: progressEvent.partialText ?? '' };
            }
            case HttpEventType.Response:
              return { type: 'RESPONSE', content: event.body ?? '' };
            default:
              return { type: 'OTHER', event };
          }
        }),
      )
      .subscribe({
        next: (streamEvent) => {
          if (streamEvent.type === 'RESPONSE') {
            this.updateAssistantMessage(assistantId, streamEvent.content);
          }
        },
        error: (error: HttpErrorResponse) => {
          this.waiting.set(false);
          this.errorMessage.set(getHttpErrorMessage(error));
          this.removeAssistantMessage(assistantId);
        },
        complete: () => {
          this.waiting.set(false);
        },
      });
  }

  private appendMessage(role: ChatMessage['role'], content: string): number {
    const id = this.nextMessageId++;
    this.messages.update((messages) => [...messages, { id, role, content }]);
    return id;
  }

  private updateAssistantMessage(id: number, content: string): void {
    this.messages.update((messages) =>
      messages.map((message) => (message.id === id ? { ...message, content } : message)),
    );
  }

  private removeAssistantMessage(id: number): void {
    this.messages.update((messages) => messages.filter((message) => message.id !== id));
  }
}
