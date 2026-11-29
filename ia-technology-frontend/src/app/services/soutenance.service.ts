import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { MasterSoutenuItem, TheseItem } from '../models/rapport.model';

const BASE = environment.apiUrl;

@Injectable({ providedIn: 'root' })
export class SoutenanceService {
  constructor(private http: HttpClient) {}

  getTheses(): Observable<TheseItem[]> {
    return this.http.get<TheseItem[]>(`${BASE}/public/theses`);
  }
  createThese(dto: TheseItem): Observable<TheseItem> {
    return this.http.post<TheseItem>(`${BASE}/admin/report/theses`, dto);
  }
  updateThese(id: number, dto: TheseItem): Observable<TheseItem> {
    return this.http.put<TheseItem>(`${BASE}/admin/report/theses/${id}`, dto);
  }
  deleteThese(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/theses/${id}`);
  }

  getMasters(): Observable<MasterSoutenuItem[]> {
    return this.http.get<MasterSoutenuItem[]>(`${BASE}/public/masters-soutenus`);
  }
  createMaster(dto: MasterSoutenuItem): Observable<MasterSoutenuItem> {
    return this.http.post<MasterSoutenuItem>(`${BASE}/admin/report/masters-soutenus`, dto);
  }
  updateMaster(id: number, dto: MasterSoutenuItem): Observable<MasterSoutenuItem> {
    return this.http.put<MasterSoutenuItem>(`${BASE}/admin/report/masters-soutenus/${id}`, dto);
  }
  deleteMaster(id: number): Observable<void> {
    return this.http.delete<void>(`${BASE}/admin/masters-soutenus/${id}`);
  }
}
