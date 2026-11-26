import { HttpClient } from "@angular/common/http";
import { Injectable, inject } from "@angular/core";
import { CursoProgreso, RegistroLeccion } from "../models/progreso";

@Injectable({ providedIn: "root" })
export class ProgressApi {
  private readonly http = inject(HttpClient);
  private readonly base = "/api/progreso";

  listMine() {
    return this.http.get<CursoProgreso[]>(`${this.base}/mis-cursos`);
  }

  course(courseId: string) {
    return this.http.get<CursoProgreso>(
      `${this.base}/cursos/${encodeURIComponent(courseId)}`,
    );
  }

  markViewed(courseId: string, lessonId: string) {
    return this.http.post<RegistroLeccion>(
      `${this.base}/cursos/${encodeURIComponent(courseId)}/lecciones/${encodeURIComponent(lessonId)}/vista`,
      {},
    );
  }

  completeLesson(courseId: string, lessonId: string) {
    return this.http.post<RegistroLeccion>(
      `${this.base}/cursos/${encodeURIComponent(courseId)}/lecciones/${encodeURIComponent(lessonId)}/completar`,
      {},
    );
  }
}
