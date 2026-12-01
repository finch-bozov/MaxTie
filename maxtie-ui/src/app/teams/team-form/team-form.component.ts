import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NgIf } from '@angular/common';
import { TeamService } from '../../core/services/team.service';
import { ImageUploadComponent } from '../../core/components/image-upload/image-upload.component';

@Component({
  selector: 'app-team-form',
  standalone: true,
  imports: [ReactiveFormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule, NgIf, RouterLink, ImageUploadComponent],
  templateUrl: './team-form.component.html',
  styleUrls: ['./team-form.component.scss']
})
export class TeamFormComponent implements OnInit {
  isEdit = false;
  teamId?: number;
  error = '';
  form!: FormGroup;

  constructor(private fb: FormBuilder, private route: ActivatedRoute, private router: Router, private teamService: TeamService) {}

  ngOnInit() {
    this.form = this.fb.group({
      name: ['', Validators.required],
      logo: ['']
    });

    const id = this.route.snapshot.paramMap.get('id');
    if (id && id !== 'new') {
      this.isEdit = true;
      this.teamId = Number(id);
      this.teamService.get(this.teamId).subscribe(t => this.form.patchValue({ name: t.name, logo: t.logo ?? '' }));
    }
  }

  submit() {
    if (this.form.invalid) return;
    const payload = { name: this.form.value.name!, logo: this.form.value.logo || undefined };
    const req = this.isEdit ? this.teamService.update(this.teamId!, payload) : this.teamService.create(payload);
    req.subscribe({
      next: t => this.router.navigate(['/app/teams']),
      error: err => this.error = err.error?.error ?? 'Failed to save team'
    });
  }
}
