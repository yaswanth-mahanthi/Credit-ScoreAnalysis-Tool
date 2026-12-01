import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';

export const authGuard: CanActivateFn = () => {
  const token = localStorage.getItem('creditwise.accessToken');
  return token ? true : inject(Router).createUrlTree(['/auth']);
};
