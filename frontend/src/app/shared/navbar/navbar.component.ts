import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { CartService } from '../../core/services/cart.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.scss']
})
export class NavbarComponent {
  auth = inject(AuthService);
  cartService = inject(CartService);
  private router = inject(Router);

  itemCount$ = this.cartService.itemCount$;

  isOwner(): boolean {
    return this.auth.getUser()?.role === 'RESTAURANT_OWNER';
  }

  logout(): void { this.auth.logout(); }
}
