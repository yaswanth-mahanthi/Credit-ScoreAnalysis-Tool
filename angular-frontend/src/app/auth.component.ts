import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <main class="auth-page">
      <section class="auth-card">
        <a class="brand" routerLink="/">creditwise<span>.</span></a>
        <p class="eyebrow">YOUR FINANCIAL SNAPSHOT</p>
        <h1>{{ registering ? 'Create your account' : 'Welcome back' }}</h1>
        <p class="muted">A clear view of your credit, with practical steps to move forward.</p>

        <form [formGroup]="form" (ngSubmit)="submit()">
          <label for="username">Username or email</label>
          <input id="username" formControlName="username" autocomplete="username" placeholder="Your username or email">
          @if (registering) {
            <label for="email">Email address</label>
            <input id="email" type="email" formControlName="email" autocomplete="email" placeholder="you@example.com">
          }
          <label for="password">Password</label>
          <input id="password" type="password" formControlName="password"
            [autocomplete]="registering ? 'new-password' : 'current-password'" placeholder="At least 8 characters">
          @if (error) { <p class="alert" role="alert">{{ error }}</p> }
          <button class="button button-primary full-width" type="submit" [disabled]="busy || form.invalid">
            {{ busy ? 'Please wait…' : (registering ? 'Create account' : 'Sign in') }}
          </button>
        </form>

        <p class="switch-copy">
          {{ registering ? 'Already have an account?' : 'New to Creditwise?' }}
          <button class="text-button" type="button" (click)="toggleMode()">
            {{ registering ? 'Sign in' : 'Create an account' }}
          </button>
        </p>
        <p class="fine-print">For educational purposes. This tool is not a credit bureau or financial advice.</p>
      </section>
    </main>
  `
})
export class AuthComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  registering = false;
  busy = false;
  error = '';
  form = this.fb.group({
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(40)]],
    email: ['', [Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]]
  });

  toggleMode(): void {
    this.registering = !this.registering;
    this.error = '';
    const email = this.form.controls.email;
    email.setValidators(this.registering ? [Validators.required, Validators.email] : [Validators.email]);
    email.updateValueAndValidity();
  }

  submit(): void {
    if (this.form.invalid || this.busy) return;
    const { username, email, password } = this.form.getRawValue();
    this.busy = true;
    this.error = '';

    if (this.registering && email) {
      this.auth.register(username!, email, password!).subscribe({
        next: () => this.signIn(username!, password!),
        error: error => this.showError(error)
      });
      return;
    }
    this.signIn(username!, password!);
  }

  private signIn(username: string, password: string): void {
    this.auth.login(username, password).subscribe({
      next: () => {
        this.busy = false;
        void this.router.navigate(['/dashboard']);
      },
      error: error => this.showError(error)
    });
  }

  private showError(error: unknown): void {
    this.busy = false;
    const response = error as HttpErrorResponse;
    this.error = response.status === 409
      ? 'That username or email is already registered.'
      : response.status === 401
        ? 'The username or password was not recognised.'
        : response.error?.message ?? 'We could not complete that request. Please try again.';
  }
}
