import { bootstrapApplication } from '@angular/platform-browser';
import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpClientModule, HttpHeaders } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

interface EventView {
  id: string; name: string; startsAt: string; venue: string; capacity: number; priceCents: number; status: string;
}
interface TicketView {
  id: string; eventId: string; code: string; status: string; priceCents: number; createdAt: string;
}
interface CheckInResult { message: string; checkedIn: boolean; }
interface DashboardView { eventId:string; confirmed:number; pending:number; checkIns:number; availableSeats:number; revenueCents:number; refunded:number; }
interface TicketRow {
  id: string; eventId: string; eventName: string; startsAt: string; venue: string;
  code: string; status: string; priceCents: number; purchasedAt: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, HttpClientModule],
  template: `
    <main class="shell">
      <header>
        <a class="brand" href="/">Catraca<span>.</span></a>
        <div class="header-right">
          <span *ngIf="email" class="signed">{{ email }}</span>
          <button *ngIf="email" class="button secondary small" (click)="logout()">Sair</button>
        </div>
      </header>

      <section class="hero">
        <div>
          <p class="eyebrow">DESCUBRA · ESCOLHA · VIVA</p>
          <h1>Seu próximo evento<br><em>começa aqui.</em></h1>
          <p class="intro">Encontre experiências, garanta seu ingresso e acompanhe suas compras em um só lugar.</p>
        </div>
        <div class="hero-mark" aria-hidden="true">C</div>
      </section>

      <section *ngIf="!email" class="login-panel">
        <div><p class="eyebrow">ÁREA DO PARTICIPANTE</p><h2>Entre para comprar</h2></div>
        <form (ngSubmit)="login()">
          <label>E-mail<input type="email" name="email" [(ngModel)]="loginEmail" required></label>
          <label>Senha<input type="password" name="password" [(ngModel)]="password" required></label>
          <button class="button" [disabled]="busy">{{ busy ? 'Aguarde...' : 'Entrar' }}</button>
        </form>
      </section>

      <section *ngIf="role === 'ORGANIZER'" class="dashboard-panel">
        <div class="section-heading"><div><p class="eyebrow">GESTÃO DO EVENTO</p><h2>Painel de indicadores</h2></div><button class="text-button" (click)="loadDashboard()">Atualizar ↻</button></div>
        <label>Evento<select name="dashboardEvent" [(ngModel)]="dashboardEventId" (ngModelChange)="loadDashboard()"><option value="">Selecione um evento</option><option *ngFor="let event of managedEvents" [value]="event.id">{{ event.name }}</option></select></label>
        <div class="metrics-grid" *ngIf="dashboard">
          <article class="metric"><span>Confirmados</span><strong>{{ dashboard.confirmed }}</strong></article>
          <article class="metric"><span>Pendentes</span><strong>{{ dashboard.pending }}</strong></article>
          <article class="metric"><span>Check-ins</span><strong>{{ dashboard.checkIns }}</strong></article>
          <article class="metric"><span>Vagas disponíveis</span><strong>{{ dashboard.availableSeats }}</strong></article>
          <article class="metric"><span>Receita</span><strong>{{ dashboard.revenueCents / 100 | currency:'BRL' }}</strong></article>
          <article class="metric"><span>Estornados</span><strong>{{ dashboard.refunded }}</strong></article>
        </div>
        <p class="venue" *ngIf="dashboardMessage">{{ dashboardMessage }}</p>
      </section>
      <section *ngIf="role === 'ORGANIZER'" class="checkin-panel">
        <div><p class="eyebrow">OPERAÇÃO DO EVENTO</p><h2>Validar ingresso</h2><p class="venue">Selecione um evento sob sua responsabilidade e informe o código.</p></div>
        <div class="checkin-form">
          <label>Evento<select name="managedEvent" [(ngModel)]="managedEventId"><option value="">Selecione um evento</option><option *ngFor="let event of managedEvents" [value]="event.id">{{ event.name }} · {{ event.status }}</option></select></label>
          <label>Código do ingresso<input name="checkinCode" [(ngModel)]="checkInCode" placeholder="CAT-..." autocomplete="off"></label>
          <button class="button" [disabled]="busy || !managedEventId || !checkInCode.trim()" (click)="checkIn()">Validar entrada</button>
          <p class="checkin-result" *ngIf="checkInMessage" [class.success]="checkInSuccess">{{ checkInMessage }}</p>
        </div>
      </section>
      <p class="notice" *ngIf="message">{{ message }}</p>

      <section class="events">
        <div class="section-heading"><div><p class="eyebrow">AGENDA</p><h2>Eventos disponíveis</h2></div><button class="text-button" (click)="loadEvents()">Atualizar ↻</button></div>
        <div class="event-grid" *ngIf="events.length; else empty">
          <article class="event-card" *ngFor="let event of events">
            <div class="event-art"><span>CATRACA / EVENTOS</span><strong>{{ event.name.slice(0,1) }}</strong></div>
            <div class="event-content">
              <p class="event-date">{{ event.startsAt | date:'dd MMM yyyy · HH:mm' }}</p>
              <h3>{{ event.name }}</h3>
              <p class="venue">{{ event.venue }}</p>
              <div class="event-bottom">
                <strong>{{ event.priceCents / 100 | currency:'BRL' }}</strong>
                <button class="button small" (click)="selectEvent(event)">Comprar ingresso</button>
              </div>
            </div>
          </article>
        </div>
        <ng-template #empty><div class="empty">Nenhum evento publicado no momento.</div></ng-template>
      </section>

      <section *ngIf="selectedEvent" class="purchase-panel">
        <div class="section-heading"><div><p class="eyebrow">FINALIZAR COMPRA</p><h2>{{ selectedEvent.name }}</h2><p class="venue">{{ selectedEvent.venue }} · {{ selectedEvent.priceCents / 100 | currency:'BRL' }}</p></div><button class="text-button" (click)="selectedEvent = undefined">Fechar</button></div>
        <div class="purchase-form" *ngIf="email; else loginFirst">
          <label>Cartão de teste (16 dígitos)<input name="card" inputmode="numeric" maxlength="16" [(ngModel)]="cardNumber" placeholder="4111111111110001"></label>
          <button class="button" [disabled]="busy" (click)="purchase()">Confirmar compra</button>
          <small>Ambiente de demonstração: use um cartão fictício de 16 dígitos.</small>
        </div>
        <ng-template #loginFirst><p>Entre com sua conta de participante para continuar.</p></ng-template>
      </section>

      <section *ngIf="email" class="tickets">
        <div class="section-heading"><div><p class="eyebrow">SUA CONTA</p><h2>Meus ingressos</h2></div><button class="text-button" (click)="loadTickets()">Atualizar ↻</button></div>
        <div class="ticket-list" *ngIf="myTickets.length; else noTickets">
          <article class="ticket" *ngFor="let ticket of myTickets">
            <div><p class="event-date">{{ ticket.startsAt | date:'dd MMM yyyy · HH:mm' }}</p><h3>{{ ticket.eventName }}</h3><p class="venue">{{ ticket.venue }}</p></div>
            <div class="ticket-code"><span>{{ ticket.status }}</span><strong>{{ ticket.code }}</strong><small>{{ ticket.priceCents / 100 | currency:'BRL' }}</small></div>
          </article>
        </div>
        <ng-template #noTickets><div class="empty">Seus ingressos aparecerão aqui após a compra.</div></ng-template>
      </section>
      <footer>CATRACA <span>·</span> Plataforma de eventos</footer>
    </main>
  `,
  styles: [`
    :host{display:block;min-height:100vh;color:#172554;background:#f8fafc;font-family:Inter,ui-sans-serif,system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif}
    *{box-sizing:border-box}.shell{max-width:1120px;margin:auto;padding:24px 28px 40px}
    header{height:58px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #e2e8f0}
    .brand{font-size:25px;font-weight:850;letter-spacing:-1.5px;color:#1e3a8a;text-decoration:none}.brand span,footer span{color:#f97316}
    .header-right{display:flex;align-items:center;gap:14px}.signed{font-size:13px;color:#64748b}
    .hero{position:relative;overflow:hidden;display:flex;justify-content:space-between;align-items:center;min-height:300px;padding:54px 56px;margin:34px 0 26px;border-radius:22px;background:#172554;color:white}
    .eyebrow{font-size:10px;letter-spacing:.18em;font-weight:800;color:#f97316;margin:0 0 12px}
    h1{font-size:clamp(38px,6vw,64px);letter-spacing:-2.8px;line-height:.98;margin:0 0 18px}h1 em{font-style:normal;color:#fdba74}
    .intro{max-width:470px;color:#cbd5e1;line-height:1.7;margin:0}.hero-mark{font-size:260px;line-height:1;font-weight:900;color:#ffffff0d;position:absolute;right:55px;top:5px;user-select:none}
    h2{font-size:26px;letter-spacing:-.8px;margin:0;color:#172554}h3{font-size:18px;letter-spacing:-.3px;margin:6px 0}
    .login-panel,.purchase-panel{background:white;border:1px solid #e2e8f0;border-radius:16px;padding:24px;margin:22px 0;display:grid;grid-template-columns:1fr 1.4fr;gap:28px}
    form,.purchase-form{display:flex;align-items:end;gap:12px;flex-wrap:wrap}label{display:grid;gap:7px;font-size:12px;font-weight:700;color:#475569;flex:1;min-width:180px}
    input{width:100%;height:42px;border:1px solid #cbd5e1;border-radius:8px;padding:0 12px;font:inherit;color:#172554;outline:none}input:focus{border-color:#1e3a8a;box-shadow:0 0 0 3px #1e3a8a18}
    .button{border:0;border-radius:8px;background:#1e3a8a;color:white;padding:12px 17px;font-weight:700;cursor:pointer;white-space:nowrap}.button:disabled{opacity:.55;cursor:wait}
    .secondary{background:#e2e8f0;color:#1e293b}.small{font-size:12px;padding:9px 12px}
    .events,.tickets{margin:48px 0}.section-heading{display:flex;align-items:end;justify-content:space-between;margin-bottom:18px}.text-button{border:0;background:transparent;color:#1e3a8a;font-weight:700;cursor:pointer;padding:8px}
    .event-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:18px}.event-card{background:white;border:1px solid #e2e8f0;border-radius:14px;overflow:hidden}
    .event-art{height:130px;background:linear-gradient(125deg,#1e3a8a,#334e85 60%,#ea580c);display:flex;justify-content:space-between;align-items:start;padding:15px;color:#ffffffb8;font-size:9px;letter-spacing:.15em}
    .event-art strong{font-size:74px;line-height:1;color:#ffffff35}.event-content{padding:18px}.event-date{font-size:11px;color:#ea580c;text-transform:uppercase;font-weight:800;letter-spacing:.06em;margin:0}
    .venue{font-size:13px;color:#64748b;margin:5px 0 0}.event-bottom{display:flex;justify-content:space-between;align-items:center;margin-top:20px;padding-top:14px;border-top:1px solid #f1f5f9}
    .empty{background:white;border:1px dashed #cbd5e1;border-radius:12px;padding:30px;color:#64748b;text-align:center}
    .ticket-list{display:grid;gap:10px}.ticket{display:flex;justify-content:space-between;align-items:center;background:white;border:1px solid #e2e8f0;border-radius:12px;padding:18px 22px}
    .ticket-code{text-align:right;display:grid;gap:4px}.ticket-code span{font-size:10px;text-transform:uppercase;color:#ea580c;font-weight:800}.ticket-code strong{font-size:15px;letter-spacing:.08em}.ticket-code small{color:#64748b}
    .dashboard-panel{background:white;border:1px solid #e2e8f0;border-radius:16px;padding:24px;margin:22px 0}.dashboard-panel select{height:42px;min-width:260px;border:1px solid #cbd5e1;border-radius:8px;padding:0 12px;background:white;color:#172554;font:inherit;margin:8px 0 18px}.metrics-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:12px}.metric{display:grid;gap:8px;padding:16px;border:1px solid #e2e8f0;border-radius:12px}.metric span{font-size:12px;color:#64748b;font-weight:700}.metric strong{font-size:25px;color:#1e3a8a;letter-spacing:-.8px}
    .checkin-panel{background:white;border:1px solid #e2e8f0;border-radius:16px;padding:24px;margin:22px 0;display:grid;grid-template-columns:1fr 1.4fr;gap:28px}
    .checkin-form{display:flex;align-items:end;gap:12px;flex-wrap:wrap}.checkin-form select{width:100%;height:42px;border:1px solid #cbd5e1;border-radius:8px;padding:0 12px;background:white;color:#172554;font:inherit}
    .checkin-result{width:100%;margin:4px 0 0;padding:12px;border-radius:8px;background:#fff7ed;color:#9a3412;font-weight:800}.checkin-result.success{background:#ecfdf5;color:#166534}
    .purchase-form small{width:100%;color:#64748b} .notice{padding:12px 16px;background:#fff7ed;color:#9a3412;border-radius:9px;font-size:13px}
    footer{border-top:1px solid #e2e8f0;padding-top:20px;margin-top:60px;font-size:11px;font-weight:800;letter-spacing:.1em;color:#64748b}
    @media(max-width:680px){.shell{padding:16px}.hero{padding:34px 25px;min-height:270px}.hero-mark{right:10px;font-size:190px}.login-panel,.purchase-panel,.checkin-panel{grid-template-columns:1fr}.ticket{align-items:start;gap:12px}.ticket-code{max-width:150px;overflow-wrap:anywhere}}
  `]
})
class AppComponent implements OnInit {
  private readonly api = 'http://localhost:8080/api';
  events: EventView[] = [];
  myTickets: TicketRow[] = [];
  selectedEvent?: EventView;
  loginEmail = 'participante@catraca.local';
  password = '';
  email = '';
  role = '';
  dashboard?: DashboardView;
  dashboardEventId = '';
  dashboardMessage = '';
  managedEvents: EventView[] = [];
  managedEventId = '';
  checkInCode = '';
  checkInMessage = '';
  checkInSuccess = false;
  cardNumber = '4111111111110001';
  message = '';
  busy = false;

  constructor(private http: HttpClient) {}
  ngOnInit(): void { this.loadEvents(); this.restoreSession(); }

  private async csrfToken(): Promise<string> {
    const result = await firstValueFrom(this.http.get<{token:string}>(this.api + '/auth/csrf', {withCredentials:true}));
    return result.token;
  }
  private async restoreSession(): Promise<void> {
    try {
      const me = await firstValueFrom(this.http.get<{email:string,role:string}>(this.api + '/auth/me', {withCredentials:true}));
      this.email = me.email; this.role = me.role;
      if (this.role === 'PARTICIPANT') this.loadTickets();
      if (this.role === 'ORGANIZER') this.loadManagedEvents();
    } catch { /* visitor is not signed in */ }
  }
  async login(): Promise<void> {
    this.busy = true; this.message = '';
    try {
      const token = await this.csrfToken();
      const result = await firstValueFrom(this.http.post<{email:string,role:string}>(this.api + '/auth/login',
        {email:this.loginEmail,password:this.password},
        {withCredentials:true,headers:new HttpHeaders({'X-XSRF-TOKEN':token})}));
      this.email = result.email; this.role = result.role; this.password = ''; this.message = 'Login realizado com sucesso.';
      if (this.role === 'PARTICIPANT') this.loadTickets();
      if (this.role === 'ORGANIZER') this.loadManagedEvents();
    } catch { this.message = 'Não foi possível entrar. Confira e-mail e senha.'; }
    finally { this.busy = false; }
  }
  async logout(): Promise<void> {
    try {
      const token = await this.csrfToken();
      await firstValueFrom(this.http.post(this.api + '/auth/logout', {}, {withCredentials:true,headers:new HttpHeaders({'X-XSRF-TOKEN':token})}));
    } finally { this.email = ''; this.role = ''; this.myTickets = []; this.managedEvents = []; this.managedEventId = ''; this.dashboard = undefined; this.dashboardEventId = ''; this.dashboardMessage = ''; this.message = 'Você saiu da sua conta.'; }
  }
  loadEvents(): void {
    this.http.get<EventView[]>(this.api + '/events').subscribe({next: rows => this.events = rows, error: () => this.message = 'Não foi possível carregar os eventos.'});
  }
  loadManagedEvents(): void {
    this.http.get<EventView[]>(this.api + '/organizer/events', {withCredentials:true}).subscribe({next: rows => { this.managedEvents = rows; if (!this.dashboardEventId && rows.length) this.dashboardEventId = rows[0].id; this.loadDashboard(); }, error: () => this.checkInMessage = 'Não foi possível carregar os eventos.'});
  }
  loadDashboard(): void {
    if (!this.dashboardEventId) { this.dashboard = undefined; return; }
    this.http.get<DashboardView>(this.api + '/organizer/events/' + this.dashboardEventId + '/dashboard', {withCredentials:true}).subscribe({next: data => { this.dashboard = data; this.dashboardMessage = ''; }, error: () => { this.dashboard = undefined; this.dashboardMessage = 'Não foi possível carregar os indicadores deste evento.'; }});
  }
  async checkIn(): Promise<void> {
    if (!this.managedEventId || !this.checkInCode.trim()) return;
    this.busy = true; this.checkInMessage = '';
    try {
      const token = await this.csrfToken();
      const result = await firstValueFrom(this.http.post<CheckInResult>(this.api + '/organizer/events/' + this.managedEventId + '/check-in', {code:this.checkInCode.trim()}, {withCredentials:true,headers:new HttpHeaders({'X-XSRF-TOKEN':token})}));
      this.checkInMessage = result.message; this.checkInSuccess = result.checkedIn;
      if (result.checkedIn) this.checkInCode = '';
    } catch (error: any) {
      this.checkInMessage = error?.status === 403 ? 'Acesso negado.' : error?.status === 404 ? 'Evento não encontrado.' : 'Não foi possível validar o ingresso.';
      this.checkInSuccess = false;
    } finally { this.busy = false; }
  }
  loadTickets(): void {
    this.http.get<TicketRow[]>(this.api + '/participant/tickets', {withCredentials:true}).subscribe({next: rows => this.myTickets = rows, error: () => this.myTickets = []});
  }
  selectEvent(event: EventView): void { this.selectedEvent = event; this.message = ''; }
  async purchase(): Promise<void> {
    if (!this.selectedEvent) return;
    this.busy = true; this.message = '';
    try {
      const token = await this.csrfToken();
      const ticket = await firstValueFrom(this.http.post<TicketView>(
        this.api + '/participant/events/' + this.selectedEvent.id + '/purchase',
        {cardNumber:this.cardNumber},
        {withCredentials:true,headers:new HttpHeaders({'X-XSRF-TOKEN':token})}));
      this.message = 'Compra recebida! Ingresso ' + ticket.code + ' criado como pendente de pagamento.';
      this.selectedEvent = undefined; this.loadTickets(); this.loadEvents();
    } catch (error: any) {
      this.message = error?.status === 409 ? 'Ingressos esgotados para este evento.' :
        error?.status === 400 ? 'Informe um cartão de teste com exatamente 16 dígitos.' :
        'Não foi possível concluir a compra. Entre novamente e tente outra vez.';
    } finally { this.busy = false; }
  }
}
bootstrapApplication(AppComponent).catch(error => console.error(error));
