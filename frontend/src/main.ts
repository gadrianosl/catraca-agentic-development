import { bootstrapApplication } from '@angular/platform-browser';
import { Component } from '@angular/core';

@Component({
  selector: 'app-root',
  standalone: true,
  template: `
    <main class="shell">
      <header><strong>Catraca</strong><span>Plataforma de eventos</span></header>
      <section>
        <p class="eyebrow">AMBIENTE DE DESENVOLVIMENTO</p>
        <h1>A estrutura do Catraca está no ar.</h1>
        <p>O ambiente inicial está preparado. As funcionalidades serão entregues por features e pull requests independentes.</p>
        <a href="http://localhost:8080/actuator/health" target="_blank" rel="noreferrer">Verificar saúde da API</a>
      </section>
    </main>
  `,
  styles: [`
    :host { display:block; min-height:100vh; color:#172554; }
    .shell { max-width:1080px; margin:auto; padding:32px 24px; }
    header { display:flex; justify-content:space-between; align-items:center; border-bottom:1px solid #dbeafe; padding-bottom:20px; }
    header strong { font-size:24px; color:#1e3a8a; }
    header span { color:#64748b; font-size:14px; }
    section { max-width:640px; margin:100px auto; }
    .eyebrow { color:#ea580c; font-size:12px; font-weight:700; letter-spacing:.12em; }
    h1 { font-size:clamp(36px,6vw,56px); line-height:1.05; margin:16px 0; }
    section p:not(.eyebrow) { color:#475569; line-height:1.7; }
    a { display:inline-block; margin-top:20px; padding:12px 18px; border-radius:8px; background:#1e3a8a; color:white; text-decoration:none; }
  `]
})
class AppComponent {}
bootstrapApplication(AppComponent).catch(error => console.error(error));
