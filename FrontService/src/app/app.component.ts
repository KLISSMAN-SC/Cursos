import { Component, OnInit, inject } from "@angular/core";
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from "@angular/router";
import { Session } from "./core/auth/session.service";

@Component({
  selector: "app-root",
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: "./app.component.html",
  styleUrl: "./app.component.scss",
})
export class App implements OnInit {
  readonly session = inject(Session);
  private readonly router = inject(Router);
  get communityLink(): string {
    const match = /^\/aprendizaje\/cursos\/([1-9]\d*)(?:[?#]|$)/.exec(this.router.url);
    return match ? "/comunidad/cursos/" + match[1] : "/comunidad/cursos";
  }
  ngOnInit(): void {
    this.session.restore();
  }
}
