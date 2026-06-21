import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { map } from 'rxjs/operators';

const FAVORITES_KEY = 'fd_favorites';

@Injectable({ providedIn: 'root' })
export class FavoritesService {
  private ids$ = new BehaviorSubject<Set<number>>(this.load());

  favorites$ = this.ids$.asObservable();

  isFavorite$(restaurantId: number) {
    return this.favorites$.pipe(map(ids => ids.has(restaurantId)));
  }

  isFavorite(restaurantId: number): boolean {
    return this.ids$.value.has(restaurantId);
  }

  toggle(restaurantId: number): void {
    const ids = new Set(this.ids$.value);
    if (ids.has(restaurantId)) {
      ids.delete(restaurantId);
    } else {
      ids.add(restaurantId);
    }
    localStorage.setItem(FAVORITES_KEY, JSON.stringify([...ids]));
    this.ids$.next(ids);
  }

  getFavoriteIds(): number[] {
    return [...this.ids$.value];
  }

  private load(): Set<number> {
    try {
      const raw = localStorage.getItem(FAVORITES_KEY);
      return new Set(raw ? JSON.parse(raw) : []);
    } catch {
      return new Set();
    }
  }
}
