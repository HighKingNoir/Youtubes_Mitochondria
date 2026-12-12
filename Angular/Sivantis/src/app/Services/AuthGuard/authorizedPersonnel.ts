import { CanActivateFn, Router} from '@angular/router';
import { UserService } from '../User/user-service';
import { inject } from '@angular/core';
import { environment } from '../../../Environment/environment';


export const adminOnly: CanActivateFn = () => {
    const userService = inject(UserService);
    const router = inject(Router);
    const role = userService.getRole();

    if (role === 'ADMIN') {
      return true;
    }
    return router.createUrlTree(['/']);
};
  
  
