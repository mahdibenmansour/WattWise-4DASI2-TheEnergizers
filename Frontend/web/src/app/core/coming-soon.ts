import { Component, input } from '@angular/core';

@Component({
  selector: 'app-coming-soon',
  template: `
    <div class="page">
      <h1>{{ name() }}</h1>
      <p class="card">This screen is not available yet.</p>
    </div>
  `,
})
export class ComingSoon {
  readonly name = input('');
}
