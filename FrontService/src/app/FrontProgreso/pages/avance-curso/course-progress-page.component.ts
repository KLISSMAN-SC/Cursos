import { DatePipe } from "@angular/common";
import { Component, DestroyRef, OnDestroy, OnInit, effect, inject, signal } from "@angular/core";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { ActivatedRoute, RouterLink } from "@angular/router";
import { Subscription } from "rxjs";
import { Session } from "../../../core/auth/session.service";
import { CursoProgreso } from "../../models/progreso";
import { ProgressApi } from "../../services/progress-api.service";
import { progressError } from "../../services/progress-error";

@Component({
  selector: "app-course-progress-page",
  imports: [DatePipe, RouterLink],
  templateUrl: "./course-progress-page.component.html",
  styleUrl: "./course-progress-page.component.scss",
})
export class CourseProgressPage implements OnInit, OnDestroy {
  readonly session = inject(Session);
  private readonly api = inject(ProgressApi);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  readonly courseId = signal("");
  readonly course = signal<CursoProgreso | null>(null);
  readonly loading = signal(false);
  readonly error = signal("");
  readonly actionMessage = signal("");
  readonly actionError = signal("");
  readonly workingLessonId = signal<string | null>(null);
  private request?: Subscription;
  private actionRequest?: Subscription;

  constructor() {
    effect(() => {
      const account = this.session.account();
      const id = this.courseId();
      this.request?.unsubscribe();
      if (id && account?.roles.includes("ESTUDIANTE")) {
        this.loadCourse(id);
      } else {
        this.course.set(null);
        this.loading.set(false);
        this.error.set("");
      }
    });
  }

  ngOnInit(): void {
    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        this.courseId.set(params.get("cursoId")?.trim() ?? "");
        this.actionMessage.set("");
        this.actionError.set("");
      });
  }

  loadCourse(id = this.courseId()): void {
    if (!id || !this.session.hasRole("ESTUDIANTE")) return;
    this.request?.unsubscribe();
    this.loading.set(true);
    this.error.set("");
    this.request = this.api.course(id).subscribe({
      next: (course) => {
        if (id !== this.courseId()) return;
        this.course.set(course);
        this.loading.set(false);
      },
      error: (error) => {
        if (id !== this.courseId()) return;
        this.error.set(progressError(error, "No pudimos cargar el avance de este curso."));
        this.loading.set(false);
      },
    });
  }

  markViewed(lessonId: string): void {
    this.updateLesson(lessonId, "vista");
  }

  completeLesson(lessonId: string): void {
    this.updateLesson(lessonId, "completar");
  }

  private updateLesson(lessonId: string, action: "vista" | "completar"): void {
    const courseId = this.courseId();
    if (!courseId || this.workingLessonId()) return;
    this.actionRequest?.unsubscribe();
    this.workingLessonId.set(lessonId);
    this.actionMessage.set("");
    this.actionError.set("");
    const request = action === "vista"
      ? this.api.markViewed(courseId, lessonId)
      : this.api.completeLesson(courseId, lessonId);
    this.actionRequest = request.subscribe({
      next: (result) => {
        this.workingLessonId.set(null);
        if (courseId !== this.courseId()) return;
        this.actionMessage.set(
          action === "vista"
            ? "Lección marcada como vista."
            : result.registrada === false
              ? "Esta lección ya estaba completada; tu avance no se duplicó."
              : "¡Lección completada! Tu avance quedó actualizado.",
        );
        this.loadCourse(courseId);
      },
      error: (error) => {
        this.workingLessonId.set(null);
        if (courseId !== this.courseId()) return;
        this.actionError.set(progressError(error, "No pudimos guardar el avance de esta lección."));
      },
    });
  }

  get completedModules(): number {
    return this.course()?.modulos.filter((module) => module.porcentaje === 100).length ?? 0;
  }

  ngOnDestroy(): void {
    this.request?.unsubscribe();
    this.actionRequest?.unsubscribe();
  }
}
