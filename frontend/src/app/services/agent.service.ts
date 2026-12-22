import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, timeout } from 'rxjs';
import { apiUrl } from '../config/api.config';

export interface AgentResponse {
  question: string;
  answer: string;
}

@Injectable({ providedIn: 'root' })
export class AgentService {
  private readonly agentUrl = apiUrl('agent/ask');

  constructor(private readonly http: HttpClient) {}

  ask(question: string): Observable<AgentResponse> {
    return this.http.post<AgentResponse>(this.agentUrl, { question })
      .pipe(timeout({ first: 120_000 }));
  }
}
