import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { HouseholdContext } from './core/household-context';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly household = inject(HouseholdContext);

  protected readonly menu = [
    { label: 'Dashboard', path: '/dashboard', service: '', icon: 'M3 3h7v9H3zM14 3h7v5h-7zM14 12h7v9h-7zM3 16h7v5H3z' },
    { label: 'Household', path: '/household', service: 'MS1', icon: 'M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z' },
    { label: 'Consumption & bills', path: '/consumption', service: 'MS2', icon: 'M13 2 4 14h7l-1 8 9-12h-7z' },
    { label: 'Solar', path: '/solar', service: 'MS3', icon: 'M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M5.6 18.4 7 17M17 7l1.4-1.4M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z' },
    { label: 'Challenges', path: '/challenges', service: 'MS4', icon: 'M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0zM7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3' },
    { label: 'Assistant', path: '/assistant', service: 'MS5', icon: 'M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z' },
    { label: 'Power cuts', path: '/power-cuts', service: 'MS6', icon: 'M12 9v4M12 17h.01M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z' },
    { label: 'Marketplace', path: '/marketplace', service: 'MS7', icon: 'M14.7 6.3a4 4 0 0 0-5.4 5.4L3 18l3 3 6.3-6.3a4 4 0 0 0 5.4-5.4l-2.5 2.5-2.4-.6-.6-2.4z' },
  ];

  protected chooseHousehold(input: HTMLInputElement) {
    this.household.choose(Number(input.value));
    input.value = String(this.household.id()); // an invalid number is put back to the current one
  }
}
