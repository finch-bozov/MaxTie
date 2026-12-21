import { Component, OnInit, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { NgIf } from '@angular/common';
import { TeamService } from '../../core/services/team.service';
import { NavigationService } from '../../core/services/navigation.service';
import { PlayerService } from '../../core/services/player.service';
import { forkJoin } from 'rxjs';
import { ImageUploadComponent } from '../../core/components/image-upload/image-upload.component';

@Component({
  selector: 'app-team-form',
  standalone: true,
  imports: [ReactiveFormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule, MatSlideToggleModule, NgIf, ImageUploadComponent],
  templateUrl: './team-form.component.html',
  styleUrls: ['./team-form.component.scss']
})
export class TeamFormComponent implements OnInit {
  isEdit = false;
  teamId?: number;
  error = signal('');
  form!: FormGroup;

  constructor(private fb: FormBuilder, private route: ActivatedRoute, private router: Router, private teamService: TeamService, private playerService: PlayerService, private nav: NavigationService) {}

  ngOnInit() {
    this.form = this.fb.group({
      name: ['', Validators.required],
      logo: [''],
      openForApplications: [false]
    });

    const id = this.route.snapshot.paramMap.get('id');
    if (id && id !== 'new') {
      this.isEdit = true;
      this.teamId = Number(id);
      forkJoin({ team: this.teamService.get(this.teamId), me: this.playerService.me() }).subscribe(({ team, me }) => {
        // Only the owner or an admin may edit (legacy teams without an owner are open).
        const allowed = me.roles.includes('ADMIN') || team.createdById == null || team.createdById === me.id;
        if (!allowed) {
          this.router.navigate(['/app/teams', team.id]);
          return;
        }
        this.form.patchValue({ name: team.name, logo: team.logo ?? '', openForApplications: !!team.openForApplications });
      });
    }
  }

  /**
   * Leave the edit page by popping it off the history (back to the team) rather than
   * pushing a new entry, so the browser Back button doesn't land on Edit again.
   */
  goBack() {
    this.nav.back(this.isEdit ? ['/app/teams', this.teamId] : ['/app/teams']);
  }

  submit() {
    if (this.form.invalid) return;
    const payload = { name: this.form.value.name!, logo: this.form.value.logo || undefined, openForApplications: !!this.form.value.openForApplications };
    const req = this.isEdit ? this.teamService.update(this.teamId!, payload) : this.teamService.create(payload);
    req.subscribe({
      next: () => this.isEdit ? this.goBack() : this.router.navigate(['/app/teams']),
      error: err => this.error.set(err.error?.error ?? 'Failed to save team')
    });
  }
}
