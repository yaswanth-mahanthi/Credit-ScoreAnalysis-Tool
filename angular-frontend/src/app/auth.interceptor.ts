import { HttpInterceptorFn } from '@angular/common/http';

const TOKEN_KEY = 'creditwise.accessToken';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (!token || request.url.endsWith('/users/login') || request.url.endsWith('/users/register')) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};
