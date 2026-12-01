import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { debounceTime, Observable, of, switchMap, catchError, startWith } from 'rxjs';
import { AuthService } from './auth.service';
import { CreditInsights, CreditScore, ScoreHistory, ScorePreview, ServiceStatus } from './models';

const API_URL = '/api';

@Component({
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="dashboard-shell">
      <header class="topbar">
        <a class="brand" href="/dashboard">creditwise<span>.</span></a>
        <div class="topbar-right">
          <span class="avatar">{{ username.charAt(0).toUpperCase() }}</span>
          <span class="username">{{ username }}</span>
          <button class="text-button" type="button" (click)="auth.logout()">Sign out</button>
        </div>
      </header>

      <main class="dashboard">
        <section class="welcome-row">
          <div>
            <p class="eyebrow">PERSONAL DASHBOARD</p>
            <h1>Your credit, made clearer.</h1>
            <p class="muted">A simple snapshot to help you understand what to work on next.</p>
          </div>
          <button class="button button-secondary" type="button" (click)="refresh()" [disabled]="busy || !score">
            ↻ <span>{{ busy ? 'Updating…' : 'Refresh score' }}</span>
          </button>
        </section>

        @if (loading) {
          <div class="loading-card" role="status"><span class="spinner"></span> Loading your credit snapshot…</div>
        } @else {
          @if (error) { <p class="alert" role="alert">{{ error }}</p> }
          <section class="overview-grid">
            <article class="panel score-panel">
              <div class="panel-heading">
                <div><p class="eyebrow">LATEST SCORE</p><h2>Credit score</h2></div>
                @if (score) { <span class="score-status">{{ scoreLabel }}</span> }
              </div>
              @if (score) {
                <div class="score-number">{{ score.score }}<span> / 850</span></div>
                <div class="score-track"><span [style.width.%]="score.score / 850 * 100"></span></div>
                <p class="muted small">Last updated {{ score.date }}</p>
              } @else {
                <div class="empty-state">
                  <div class="empty-icon">↗</div>
                  <h3>No score yet</h3>
                  <p class="muted">Add a few details to create your first educational estimate.</p>
                </div>
              }
            </article>

            <article class="panel insight-panel">
              <div class="panel-heading">
                <div><p class="eyebrow">NEXT BEST STEPS</p><h2>Ways to improve</h2></div>
                <span class="sparkle">✳</span>
              </div>
              @if (score) {
                @if (insightLoading) {
                  <p class="muted">Preparing your guidance…</p>
                } @else if (insights) {
                  <div class="recommendation-list">
                    @for (item of insights.recommendations; track item.title) {
                      <article class="recommendation">
                        <div class="recommendation-heading">
                          <strong>{{ item.title }}</strong>
                          <span class="priority-badge" [class.priority-high]="item.priority === 'HIGH'">
                            {{ item.priority }} · {{ item.impact }}
                          </span>
                        </div>
                        <p>{{ item.reason }}</p>
                        <span class="recommendation-action">{{ item.actionableStep }}</span>
                      </article>
                    }
                  </div>
                  <span class="source-label">{{ insights.source === 'ai' ? 'AI-assisted guidance' : 'Rules-based guidance' }}</span>
                }
              } @else {
                <p class="muted">Your personalized guidance will appear after you create a score estimate.</p>
              }
            </article>
          </section>

          <section class="content-grid">
            <article class="panel">
              <div class="panel-heading">
                <div><p class="eyebrow">{{ score ? 'UPDATE YOUR PROFILE' : 'GET STARTED' }}</p>
                  <h2>{{ score ? 'Recalculate your estimate' : 'Create an estimate' }}</h2></div>
              </div>
              <p class="muted">Use your own figures. The estimate is illustrative, not an official bureau score.</p>
              <form class="profile-form" [formGroup]="profileForm" (ngSubmit)="calculate()">
                <label>On-time payments <input type="number" min="0" formControlName="onTimePayments"></label>
                <label>Late payments <input type="number" min="0" formControlName="latePayments"></label>
                <label>Credit utilization (%) <input type="number" min="0" max="100" formControlName="creditUtilization"></label>
                <label>Oldest account (months) <input type="number" min="0" formControlName="accountAgeMonths"></label>
                <div class="preview-card" aria-live="polite">
                  <div>
                    <span class="small muted">What-if estimate</span>
                    <strong>{{ previewLoading ? 'Updating…' : (preview?.estimatedScore ?? '—') }}</strong>
                  </div>
                  @if (preview?.pointsDelta !== null && preview?.pointsDelta !== undefined) {
                    <span class="preview-delta" [class.negative-delta]="preview!.pointsDelta! < 0">
                      {{ preview!.pointsDelta! > 0 ? '+' : '' }}{{ preview!.pointsDelta }} pts vs current
                    </span>
                  } @else {
                    <span class="small muted">{{ previewLoading ? 'Calculating preview' : 'Your first estimate' }}</span>
                  }
                </div>
                <button class="button button-primary" type="submit" [disabled]="busy || profileForm.invalid">
                  {{ busy ? 'Saving…' : 'Calculate estimate' }}
                </button>
              </form>
              @if (score) {
                <div class="divider"></div>
                <form class="edit-score-form" [formGroup]="scoreForm" (ngSubmit)="saveScore()">
                  <label for="manual-score">Manual score update</label>
                  <div class="inline-form">
                    <input id="manual-score" type="number" min="300" max="850" formControlName="score">
                    <button class="button button-secondary" type="submit" [disabled]="busy || scoreForm.invalid">Save update</button>
                  </div>
                  <span class="small muted">Enter an official score from 300 to 850 if you have one.</span>
                </form>
              }
            </article>

            <article class="panel history-panel">
              <div class="panel-heading">
                <div><p class="eyebrow">YOUR RECORD</p><h2>Score history</h2></div>
                @if (history.length) {
                  <div class="export-actions">
                    <button class="text-button" type="button" (click)="exportHistory('json')">JSON</button>
                    <button class="text-button" type="button" (click)="exportHistory('csv')">CSV</button>
                  </div>
                }
              </div>
              @if (history.length) {
                <div class="history-list">
                  @for (item of history; track $index; let index = $index) {
                    <div class="history-item"><span class="history-dot"></span>
                      <span class="history-date">{{ item.date }}</span>
                      <strong>{{ item.score }}</strong>
                      @if (deltaFor(index) !== null) {
                        <span class="history-delta" [class.negative-delta]="deltaFor(index)! < 0">
                          {{ deltaFor(index)! > 0 ? '+' : '' }}{{ deltaFor(index) }} pts
                        </span>
                      }
                    </div>
                  }
                </div>
              } @else {
                <p class="muted">Score changes will show here over time.</p>
              }
            </article>
          </section>

          <section class="ops-grid">
            <article class="panel">
              <div class="panel-heading"><div><p class="eyebrow">RECENT ACTIVITY</p><h2>Latest score updates</h2></div></div>
              @if (history.length) {
                <div class="activity-list">
                  @for (item of history.slice(-5).reverse(); track $index) {
                    <div class="activity-item">
                      <span class="activity-dot"></span>
                      <span>Score recorded</span><strong>{{ item.score }}</strong><time>{{ item.date }}</time>
                    </div>
                  }
                </div>
              } @else {
                <p class="muted">Your score calculations will appear here.</p>
              }
            </article>
            <article class="panel">
              <div class="panel-heading">
                <div><p class="eyebrow">SYSTEM STATUS</p><h2>Service readiness</h2></div>
                <button class="text-button" type="button" (click)="loadServiceStatus()">Check again</button>
              </div>
              <div class="service-list">
                @for (service of serviceStatuses; track service.name) {
                  <div class="service-item">
                    <span class="service-dot" [class.service-down]="service.state === 'down'"></span>
                    <span>{{ service.name }}</span>
                    <strong [class.service-down]="service.state === 'down'">{{ service.state }}</strong>
                  </div>
                }
              </div>
            </article>
          </section>
        }
        <footer class="footer-note">Your data is private to your account. Creditwise is a portfolio demonstration, not a lender or credit bureau.</footer>
      </main>
    </div>
  `
})
export class DashboardComponent implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);

  readonly username = this.readUsername();
  loading = true;
  busy = false;
  insightLoading = false;
  error = '';
  score: CreditScore | null = null;
  history: ScoreHistory[] = [];
  insights: CreditInsights | null = null;
  preview: ScorePreview | null = null;
  previewLoading = false;
  serviceStatuses = [
    { name: 'API gateway', state: 'checking' },
    { name: 'User service', state: 'checking' },
    { name: 'Credit service', state: 'checking' }
  ];

  readonly profileForm = this.fb.nonNullable.group({
    onTimePayments: [12, [Validators.required, Validators.min(0), Validators.max(1200)]],
    latePayments: [0, [Validators.required, Validators.min(0), Validators.max(1200)]],
    creditUtilization: [25, [Validators.required, Validators.min(0), Validators.max(100)]],
    accountAgeMonths: [24, [Validators.required, Validators.min(0), Validators.max(1200)]]
  });
  readonly scoreForm = this.fb.nonNullable.group({
    score: [700, [Validators.required, Validators.min(300), Validators.max(850)]]
  });

  ngOnInit(): void {
    this.loadDashboard();
    this.loadServiceStatus();
    this.profileForm.valueChanges.pipe(
      startWith(this.profileForm.getRawValue()),
      debounceTime(250),
      switchMap(profile => {
        if (this.profileForm.invalid) return of(null);
        this.previewLoading = true;
        return this.http.post<ScorePreview>(`${API_URL}/score/me/preview`, profile).pipe(
          catchError(error => {
            this.previewLoading = false;
            this.handleError(error);
            return of(null);
          })
        );
      })
    ).subscribe(preview => {
      this.preview = preview;
      this.previewLoading = false;
    });
  }

  get scoreLabel(): string {
    if (!this.score) return '';
    if (this.score.score >= 740) return 'Very good';
    if (this.score.score >= 670) return 'Good';
    if (this.score.score >= 580) return 'Fair';
    return 'Needs attention';
  }

  calculate(): void {
    if (this.profileForm.invalid || this.busy) return;
    this.runScoreRequest(this.http.post<CreditScore>(`${API_URL}/score/me/calculate`, this.profileForm.getRawValue()));
  }

  saveScore(): void {
    if (this.scoreForm.invalid || this.busy) return;
    this.runScoreRequest(this.http.put<CreditScore>(`${API_URL}/score/me`, { score: this.scoreForm.controls.score.value }));
  }

  refresh(): void {
    if (this.busy) return;
    this.runScoreRequest(this.http.post<CreditScore>(`${API_URL}/score/me/refresh`, {}));
  }

  private loadDashboard(): void {
    this.loading = true;
    this.error = '';
    this.http.get<CreditScore>(`${API_URL}/score/me`).subscribe({
      next: score => {
        this.score = score;
        this.scoreForm.controls.score.setValue(score.score);
        this.loadDetails();
        this.loading = false;
      },
      error: error => {
        this.loading = false;
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.score = null;
          return;
        }
        this.handleError(error);
      }
    });
  }

  private loadDetails(): void {
    this.http.get<ScoreHistory[]>(`${API_URL}/score/me/history`).subscribe({
      next: history => this.history = history.slice().reverse(),
      error: error => this.handleError(error)
    });
    this.insightLoading = true;
    this.http.get<CreditInsights>(`${API_URL}/score/me/insights`).subscribe({
      next: insights => {
        this.insights = insights;
        this.insightLoading = false;
      },
      error: error => {
        this.insightLoading = false;
        this.handleError(error);
      }
    });
  }

  deltaFor(index: number): number | null {
    if (index <= 0) return null;
    return this.history[index].score - this.history[index - 1].score;
  }

  exportHistory(format: 'json' | 'csv'): void {
    const content = format === 'json'
      ? JSON.stringify(this.history, null, 2)
      : ['date,score,delta', ...this.history.map((item, index) =>
          `${item.date},${item.score},${this.deltaFor(index) ?? ''}`)].join('\r\n');
    const blob = new Blob([content], { type: format === 'json' ? 'application/json' : 'text/csv' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `credit-score-history.${format}`;
    link.click();
    URL.revokeObjectURL(url);
  }

  loadServiceStatus(): void {
    const endpoints = [
      { name: 'API gateway', url: `${API_URL}/actuator/health` },
      { name: 'User service', url: `${API_URL}/health/users` },
      { name: 'Credit service', url: `${API_URL}/health/credit` }
    ];
    endpoints.forEach((endpoint, index) => {
      this.serviceStatuses[index].state = 'checking';
      this.http.get<ServiceStatus>(endpoint.url).subscribe({
        next: result => this.serviceStatuses[index].state = result.status === 'UP' ? 'up' : 'down',
        error: () => this.serviceStatuses[index].state = 'down'
      });
    });
  }

  private runScoreRequest(request: Observable<CreditScore>): void {
    this.busy = true;
    this.error = '';
    request.subscribe({
      next: response => {
        this.score = response;
        this.scoreForm.controls.score.setValue(this.score.score);
        this.busy = false;
        this.loadDetails();
        this.profileForm.updateValueAndValidity({ emitEvent: true });
      },
      error: error => {
        this.busy = false;
        this.handleError(error);
      }
    });
  }

  private readUsername(): string {
    const token = this.auth.token;
    if (!token) {
      void this.router.navigate(['/auth']);
      return 'there';
    }
    try {
      const segment = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const payload = JSON.parse(atob(segment.padEnd(Math.ceil(segment.length / 4) * 4, '='))) as { sub?: string };
      return payload.sub ?? 'there';
    } catch {
      this.auth.logout();
      return 'there';
    }
  }

  private handleError(error: unknown): void {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      this.auth.logout();
      return;
    }
    this.error = error instanceof HttpErrorResponse
      ? error.error?.message ?? 'Could not load your information. Please try again.'
      : 'Something went wrong. Please try again.';
  }
}
