import { Component, OnDestroy, effect, inject, signal } from "@angular/core";
import { RouterLink } from "@angular/router";
import { Subscription } from "rxjs";
import { Session } from "../../../core/auth/session.service";
import { CursoProgreso } from "../../models/progreso";
import { ProgressApi } from "../../services/progress-api.service";
import { progressError } from "../../services/progress-error";

@Component({
  selector: "app-my-learning-page",
  imports: [RouterLink],
  templateUrl: "./my-learning-page.component.html",
  styleUrl: "./my-learning-page.component.scss",
})
export class MyLearningPage implements OnDestroy {
  readonly session = inject(Session);
  private readonly api = inject(ProgressApi);
  readonly courses = signal<CursoProgreso[]>([]);
  readonly loading = signal(false);
  readonly error = signal("");
  private request?: Subscription;

  constructor() {
    effect(() => {
      const account = this.session.account();
      this.request?.unsubscribe();
      if (account?.roles.includes("ESTUDIANTE")) {
        this.load();
      } else {
        this.courses.set([]);
        this.loading.set(false);
        this.error.set("");
      }
    });
  }

  load(): void {
    if (!this.session.hasRole("ESTUDIANTE")) return;
    this.request?.unsubscribe();
    this.loading.set(true);
    this.error.set("");
    this.request = this.api.listMine().subscribe({
      next: (courses) => {
        this.courses.set(courses);
        this.loading.set(false);
      },
      error: (error) => {
        this.error.set(progressError(error, "No pudimos cargar tus cursos."));
        this.loading.set(false);
      },
    });
  }

  lastLesson(course: CursoProgreso): string {
    const lesson = course.modulos
      .flatMap((module) => module.lecciones)
      .find((item) => item.id === course.ultimaLeccionVistaId);
    return lesson?.titulo ?? "Continúa con tu siguiente lección";
  }

  get completedCourses(): number {
    return this.courses().filter((course) => course.porcentaje === 100).length;
  }

  get completedLessons(): number {
    return this.courses().reduce((total, course) => total + course.completadas, 0);
  }

  ngOnDestroy(): void {
    this.request?.unsubscribe();
  }
}
