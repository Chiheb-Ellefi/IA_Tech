import { textToHtml } from '../../../shared/public.util';
import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EvenementService } from '../../../services/evenement.service';
import { Evenement } from '../../../models/evenement.model';
import { LABEL_TYPE_EVENEMENT } from '../../../models/referentiels';

@Component({
  selector: 'app-detail-evenement',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './detail-evenement.component.html',
  styleUrls: ['./detail-evenement.component.scss']
})
export class DetailEvenementComponent implements OnInit {
  readonly textToHtml = textToHtml;
  evenement: Evenement | null = null;
  isLoading = true;
  readonly types = LABEL_TYPE_EVENEMENT;

  constructor(private route: ActivatedRoute, private service: EvenementService) {}

  ngOnInit(): void {
    this.service.getById(+this.route.snapshot.paramMap.get('id')!).subscribe({
      next: e => { this.evenement = e; this.isLoading = false; },
      error: () => { this.isLoading = false; }
    });
  }
}
