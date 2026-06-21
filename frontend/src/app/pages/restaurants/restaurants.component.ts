import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RestaurantService, Restaurant } from '../../core/services/restaurant.service';
import { AuthService } from '../../core/services/auth.service';
import { FavoritesService } from '../../core/services/favorites.service';
import { NavbarComponent } from '../../shared/navbar/navbar.component';

@Component({
  selector: 'app-restaurants',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule, NavbarComponent],
  templateUrl: './restaurants.component.html',
  styleUrls: ['./restaurants.component.scss']
})
export class RestaurantsComponent implements OnInit {
  private restaurantService = inject(RestaurantService);
  auth = inject(AuthService);
  favorites = inject(FavoritesService);
  private router = inject(Router);

  restaurants: Restaurant[] = [];
  allRestaurants: Restaurant[] = [];
  loading = true;
  error = '';
  searchQuery = '';
  showFavoritesOnly = false;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.restaurantService.getAll().subscribe({
      next: data => {
        this.allRestaurants = data;
        this.applyFilter();
        this.loading = false;
      },
      error: () => { this.error = 'Failed to load restaurants.'; this.loading = false; }
    });
  }

  onSearch(): void {
    if (!this.searchQuery.trim()) { this.load(); return; }
    this.loading = true;
    this.restaurantService.search(this.searchQuery).subscribe({
      next: data => {
        this.allRestaurants = data;
        this.applyFilter();
        this.loading = false;
      },
      error: () => { this.error = 'Search failed.'; this.loading = false; }
    });
  }

  toggleFavoritesFilter(): void {
    this.showFavoritesOnly = !this.showFavoritesOnly;
    this.applyFilter();
  }

  private applyFilter(): void {
    if (this.showFavoritesOnly) {
      this.restaurants = this.allRestaurants.filter(r => r.id != null && this.favorites.isFavorite(r.id));
    } else {
      this.restaurants = this.allRestaurants;
    }
  }

  toggleFavorite(r: Restaurant, event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    if (r.id != null) {
      this.favorites.toggle(r.id);
      if (this.showFavoritesOnly) this.applyFilter();
    }
  }

  isFavorite(id: number | undefined): boolean {
    return id != null && this.favorites.isFavorite(id);
  }

  logout(): void { this.auth.logout(); }
}
