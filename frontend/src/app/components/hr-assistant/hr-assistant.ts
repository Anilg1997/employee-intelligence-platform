import { ChangeDetectorRef, Component } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  RagService,
  RagResponse
} from '../../services/rag.service';
import { AgentService } from '../../services/agent.service';
import { finalize } from 'rxjs';

@Component({
  selector: 'app-hr-assistant',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './hr-assistant.html',
  styleUrl: './hr-assistant.scss'
})
export class HrAssistant {

  question = '';
  response: RagResponse | null = null;
  agentAnswer = '';
  mode: 'rag' | 'agent' = 'rag';

  loading = false;
  errorMessage = '';

  constructor(
    private readonly ragService: RagService,
    private readonly agentService: AgentService,
    private readonly cdr: ChangeDetectorRef
  ) {}

  setMode(mode: 'rag' | 'agent'): void {
    if (!this.loading) {
      this.mode = mode;
      this.errorMessage = '';
    }
  }

  askQuestion(): void {
    if (this.loading) {
      return;
    }

    this.errorMessage = '';
    this.response = null;
    this.agentAnswer = '';

    const question = this.question.trim();

    if (!question) {
      this.errorMessage = 'Please enter an HR question.';
      return;
    }

    this.loading = true;

    if (this.mode === 'agent') {
      this.agentService.ask(question)
        .pipe(finalize(() => {
          this.loading = false;
          this.cdr.markForCheck();
        }))
        .subscribe({
          next: result => {
            this.agentAnswer = result.answer;
          },
          error: () => {
            this.errorMessage = 'Unable to get a response from the AI agent. Check Ollama and backend availability, then retry.';
          }
        });
      return;
    }

    this.ragService.askQuestion(question)
      .pipe(finalize(() => {
        this.loading = false;
        this.cdr.markForCheck();
      }))
      .subscribe({

      next: (result: RagResponse) => {
        this.response = result;
      },

      error: () => {
        this.errorMessage = 'Unable to get an answer from the HR Assistant. Check policy documents, database, and Ollama availability, then retry.';
      }
    });
  }
}