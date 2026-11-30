import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { UserService } from '../../../services/user.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { User } from '../../../models/user.model';

@Component({
  selector: 'app-manage-users',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './manage-users.component.html',
  styleUrls: ['./manage-users.component.scss']
})
export class ManageUsersComponent implements OnInit {
  users: User[] = [];
  isLoading = true;
  deleteModalOpen = false;
  userToDelete: User | null = null;
  isDeleting = false;
  currentUsername = '';

  constructor(
    private userService: UserService,
    private authService: AuthService,
    private toast: ToastService
  ) {}

  ngOnInit(): void {
    this.currentUsername = this.authService.getUser()?.username || '';
    this.loadUsers();
  }

  loadUsers(): void {
    this.isLoading = true;
    this.userService.getAllUsers().subscribe({
      next: (data: User[]) => {
        this.users = data;
        this.isLoading = false;
      },
      error: (err: any) => {
        console.error('Erreur chargement utilisateurs', err);
        this.isLoading = false;
      }
    });
  }

  isSelf(user: User): boolean { return user.username === this.currentUsername; }

  changeRole(user: User, role: string): void {
    const previous = user.role;
    user.role = role;
    this.userService.updateUserRole(user.id!, role).subscribe({
      next: () => this.toast.showSuccess('Rôle mis à jour'),
      error: err => { user.role = previous; this.toast.showError(err.error?.message || 'Erreur lors de la mise à jour du rôle'); }
    });
  }

  toggleActif(user: User): void {
    const valeur = user.actif === false;
    this.userService.setActif(user.id!, valeur).subscribe({
      next: () => { user.actif = valeur; this.toast.showSuccess(valeur ? 'Compte activé' : 'Compte désactivé'); },
      error: err => this.toast.showError(err.error?.message || 'Changement impossible')
    });
  }

  openDeleteModal(user: User): void {
    if (user.username === this.currentUsername) {
      this.toast.showError('Vous ne pouvez pas supprimer votre propre compte');
      return;
    }
    this.userToDelete = user;
    this.deleteModalOpen = true;
  }

  closeDeleteModal(): void {
    this.deleteModalOpen = false;
    this.userToDelete = null;
  }

  confirmDeleteUser(): void {
    if (!this.userToDelete?.id) return;
    this.isDeleting = true;
    this.userService.deleteUser(this.userToDelete.id).subscribe({
      next: () => {
        this.users = this.users.filter(u => u.id !== this.userToDelete!.id);
        this.toast.showSuccess('Utilisateur supprimé avec succès');
        this.closeDeleteModal();
        this.isDeleting = false;
      },
      error: (err) => {
        this.toast.showError(err.error?.message || 'Erreur lors de la suppression');
        this.closeDeleteModal();
        this.isDeleting = false;
      }
    });
  }
}
