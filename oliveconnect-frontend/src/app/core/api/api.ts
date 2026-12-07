import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';

/* =========================================================
   TYPES PARTAGÉS
   Ces interfaces correspondent aux DTOs du backend.
   ========================================================= */

// Rôles principaux de la plateforme.
export type Role =
  | 'AGRICULTEUR'
  | 'RESPONSABLE'
  | 'ADMINISTRATEUR';

// Sous-types des profils responsables.
export type TypeResponsable =
  | 'RESPONSABLE_COLLECTE'
  | 'CHEF_EQUIPE'
  | 'RESPONSABLE_LOGISTIQUE'
  | 'RESPONSABLE_PRESSOIR';

// Statuts de compte utilisés par l'administration.
export type StatutCompte =
  | 'EN_ATTENTE'
  | 'ACTIF'
  | 'SUSPENDU';

// Types de déclaration autorisés par le backend.
export type TypeDeclaration =
  | 'PLANIFIEE'
  | 'URGENTE';

// Indices de maturité autorisés par le backend.
export type IndiceMaturite =
  | 'IMMATURE'
  | 'EN_COURS'
  | 'OPTIMALE'
  | 'DEPASSEE';

// Types de ressources autorisés par le backend.
export type TypeRessource =
  | 'BENNE'
  | 'TRACTEUR'
  | 'OUVRIER'
  | 'MATERIEL';

// Statuts des ressources autorisés par le backend.
export type StatutRessource =
  | 'DISPONIBLE'
  | 'AFFECTEE'
  | 'MAINTENANCE';

// Types de KPI autorisés par le backend.
export type TypeKPI =
  | 'RENDEMENT'
  | 'DELAI_COLLECTE'
  | 'TAUX_REMPLISSAGE';
// Types de notifications réellement définis dans le backend.
export type TypeNotification =
  | 'NOUVELLE_DECLARATION'
  | 'MATURITE_SIGNALEE'
  | 'DECLARATION_VALIDEE'
  | 'DECLARATION_REJETEE'
  | 'TOURNEE_PLANIFIEE'
  | 'TOURNEE_MODIFIEE'
  | 'TOURNEE_ANNULEE'
  | 'NOUVELLE_TOURNEE_CHEF_EQUIPE'
  | 'DEMANDE_VERIF_RESOURCES_LOGISTIQUE'
  | 'DISPO_CONFIRMEE_RESP_COLLECTE'
  | 'VERIF_DISPO_PRESSOIR'
  | 'PRESSOIR_PRET_CHEF_EQUIPE';

// Réponse renvoyée par NotificationController.
export interface NotificationResponse {
  id: string;
  destinataireId: string;
  type: TypeNotification;
  message: string;
  refType?: string;
  refId?: string;
  lue: boolean;
  dateCreation: string;
}
// Réponse de POST /api/auth/login.
export interface LoginResponse {
  token: string;
  role: Role;
  nomComplet: string;
  typeResponsable: TypeResponsable | null;
}

// Données envoyées pour l'inscription publique.
export interface RegisterRequest {
  nomComplet: string;
  email: string;
  motDePasse: string;
  region: string;
}

// Utilisateur retourné par l'administration.
export interface User {
  id: string;
  nomComplet: string;
  email: string;
  role: Role;
  statutCompte: StatutCompte;
  profil?: Record<string, unknown>;
}

// Réponse générique d'une API paginée Spring.
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

// Informations d'un verger retournées par le backend.
export interface Verger {
  id: string;
  nom: string;
  zone: string;
  variete: string;
  longitude: number;
  latitude: number;
  agriculteurId: string;
  statutRecolte: string;
  derniereMaturite?: unknown;
  rendementActuel?: number;
  historique?: unknown[];
}

// Données nécessaires à la création ou modification d'un verger.
export interface VergerRequest {
  nom: string;
  zone: string;
  variete: string;
  longitude: number;
  latitude: number;
}

// Données envoyées pour signaler la maturité d'un verger.
export interface MaturiteReportRequest {
  indice: IndiceMaturite;
  probleme?: string;
}

// Informations d'une déclaration retournée par le backend.
export interface Declaration {
  id: string;

  // Le backend renvoie des snapshots du verger et de l'agriculteur.
  verger: Record<string, unknown>;
  agriculteur: Record<string, unknown>;

  type: TypeDeclaration;
  quantiteEstimee: number;
  datePrevue?: string;
  tourneeId?: string;

  statutActuel: string;
  historiqueStatuts: unknown[];
}

// Données envoyées lors de la création d'une déclaration.
export interface DeclarationRequest {
  vergerId: string;
  type: TypeDeclaration;
  quantiteEstimee: number;
  datePrevue?: string;
}

// Motif obligatoire lors du rejet d'une déclaration.
export interface RejectDeclarationRequest {
  motif: string;
}

// Informations d'une ressource logistique.
export interface Ressource {
  id: string;
  type: TypeRessource;
  nom: string;
  statut: StatutRessource;
  capacite?: number;
  gestionnaireId?: string;
  nomEntrepot?: string;
}

// Données envoyées pour créer ou modifier une ressource.
export interface RessourceRequest {
  type: TypeRessource;
  nom: string;
  capacite?: number;
  nomEntrepot?: string;
}

// Mise à jour du statut d'une ressource.
export interface UpdateRessourceStatutRequest {
  statut: StatutRessource;
}

// Indicateur retourné par le backend.
export interface Kpi {
  id: string;
  periode: string;
  typeKPI: TypeKPI;
  verger?: Record<string, unknown>;
  zone?: string;
  valeur: number;
  unite: string;
}

// Le backend renvoie une liste de KpiResponse pour le résumé.
export type KpiSummary = Kpi[];

// Informations d'une tournée.
export interface Tournee {
  id: string;
  dateDebut: string;
  dateFin?: string;
  statut: string;
  chefEquipe?: Record<string, unknown>;
  chefEquipeId?: string;
  responsableCollecteId?: string;
  vergerConcerne?: Record<string, unknown>;
  ressources?: unknown[];
  quantiteRecolteeKg?: number;
}

// Données nécessaires à la création ou modification d'une tournée.
export interface TourneeRequest {
  dateDebut: string;
  vergerId: string;
  chefEquipeId: string;
  ressourceIds: string[];
  declarationIds?: string[];
}

// Données envoyées pour mettre à jour l'avancement d'une tournée.
export interface TourneeAvancementRequest {
  quantiteRecolteeKg: number;
}

/* =========================================================
   SERVICE API
   Toutes les URL utilisent environment.apiUrl.
   ========================================================= */

@Injectable({
  providedIn: 'root'
})
export class Api {

  private http = inject(HttpClient);

  // URL de base définie dans environment.ts.
  private base = environment.apiUrl;

  /* ---------------- AUTHENTIFICATION ---------------- */

  // Connexion : POST /api/auth/login.
  login(
    email: string,
    motDePasse: string
  ): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(
      `${this.base}/auth/login`,
      { email, motDePasse }
    );
  }

  // Inscription publique : POST /api/auth/register.
  // Le backend renvoie un message texte.
  register(request: RegisterRequest): Observable<string> {
    return this.http.post(
      `${this.base}/auth/register`,
      request,
      { responseType: 'text' }
    );
  }

  /* ---------------- UTILISATEURS ---------------- */

  // Liste des utilisateurs : réservée à l'administrateur.
  // GET /api/admin/utilisateurs.
  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(
      `${this.base}/admin/utilisateurs`
    );
  }

  // Modification du statut d'un compte.
  // PATCH /api/admin/utilisateurs/{id}/statut.
  setUserStatut(
    id: string,
    statutCompte: StatutCompte
  ): Observable<User> {
    return this.http.patch<User>(
      `${this.base}/admin/utilisateurs/${id}/statut`,
      { statutCompte }
    );
  }

  /* ---------------- VERGERS ---------------- */

  // Liste des vergers accessibles à l'utilisateur connecté.
  // GET /api/vergers.
  getVergers(): Observable<Verger[]> {
    return this.http.get<Verger[]>(
      `${this.base}/vergers`
    );
  }

  // Récupération d'un verger par son identifiant MongoDB.
  // GET /api/vergers/{id}.
  getVerger(id: string): Observable<Verger> {
    return this.http.get<Verger>(
      `${this.base}/vergers/${id}`
    );
  }

  // Création d'un verger.
  // POST /api/vergers.
  createVerger(body: VergerRequest): Observable<Verger> {
    return this.http.post<Verger>(
      `${this.base}/vergers`,
      body
    );
  }

  // Modification d'un verger.
  // PUT /api/vergers/{id}.
  updateVerger(
    id: string,
    body: VergerRequest
  ): Observable<Verger> {
    return this.http.put<Verger>(
      `${this.base}/vergers/${id}`,
      body
    );
  }

  // Suppression d'un verger.
  // DELETE /api/vergers/{id}.
  deleteVerger(id: string): Observable<void> {
    return this.http.delete<void>(
      `${this.base}/vergers/${id}`
    );
  }

  // Signalement de la maturité d'un verger.
  // POST /api/vergers/{id}/maturite.
  reportMaturite(
    id: string,
    body: MaturiteReportRequest
  ): Observable<Verger> {
    return this.http.post<Verger>(
      `${this.base}/vergers/${id}/maturite`,
      body
    );
  }

  /* ---------------- DECLARATIONS ---------------- */

  // Normalise une réponse paginée ou une liste simple.
  // Cela permet aux composants de travailler avec un tableau.
  private extractList<T>(
    response: T[] | PageResponse<T>
  ): T[] {
    return Array.isArray(response)
      ? response
      : response.content;
  }

  // Déclarations de l'agriculteur connecté.
  // GET /api/declarations/mine.
  getMesDeclarations(
    statut?: string,
    page = 0,
    size = 20
  ): Observable<Declaration[]> {

    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    if (statut) {
      params = params.set('statut', statut);
    }

    return this.http.get<
      Declaration[] | PageResponse<Declaration>
    >(
      `${this.base}/declarations/mine`,
      { params }
    ).pipe(
      map(response => this.extractList(response))
    );
  }

  // Déclarations destinées au responsable de collecte.
  // GET /api/declarations.
  getDeclarations(
    statut?: string,
    type?: string,
    page = 0,
    size = 20
  ): Observable<Declaration[]> {

    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    if (statut) {
      params = params.set('statut', statut);
    }

    if (type) {
      params = params.set('type', type);
    }

    return this.http.get<
      Declaration[] | PageResponse<Declaration>
    >(
      `${this.base}/declarations`,
      { params }
    ).pipe(
      map(response => this.extractList(response))
    );
  }

  // Création d'une déclaration par un agriculteur.
  // POST /api/declarations.
  createDeclaration(
    body: DeclarationRequest
  ): Observable<Declaration> {
    return this.http.post<Declaration>(
      `${this.base}/declarations`,
      body
    );
  }

  // Validation d'une déclaration par le responsable de collecte.
  // POST /api/declarations/{id}/valider.
  validerDeclaration(id: string): Observable<Declaration> {
    return this.http.post<Declaration>(
      `${this.base}/declarations/${id}/valider`,
      {}
    );
  }

  // Rejet d'une déclaration par le responsable de collecte.
  // POST /api/declarations/{id}/rejeter.
  rejeterDeclaration(
    id: string,
    motif: string
  ): Observable<Declaration> {
    const body: RejectDeclarationRequest = { motif };

    return this.http.post<Declaration>(
      `${this.base}/declarations/${id}/rejeter`,
      body
    );
  }

  // Récupération du détail d'une déclaration.
  // GET /api/declarations/{id}.
  getDeclaration(id: string): Observable<Declaration> {
    return this.http.get<Declaration>(
      `${this.base}/declarations/${id}`
    );
  }

  // Annulation d'une déclaration par l'agriculteur.
  // POST /api/declarations/{id}/annuler.
  annulerDeclaration(id: string): Observable<void> {
    return this.http.post<void>(
      `${this.base}/declarations/${id}/annuler`,
      {}
    );
  }

  /* ---------------- RESSOURCES ---------------- */

  // Liste des ressources accessibles selon le rôle.
  // GET /api/ressources.
  getRessources(
    type?: TypeRessource,
    statut?: StatutRessource
  ): Observable<Ressource[]> {

    let params = new HttpParams();

    if (type) {
      params = params.set('type', type);
    }

    if (statut) {
      params = params.set('statut', statut);
    }

    return this.http.get<Ressource[]>(
      `${this.base}/ressources`,
      { params }
    );
  }

  // Création d'une ressource logistique.
  // POST /api/ressources.
  addRessource(
    body: RessourceRequest
  ): Observable<Ressource> {
    return this.http.post<Ressource>(
      `${this.base}/ressources`,
      body
    );
  }

  // Modification d'une ressource.
  // PUT /api/ressources/{id}.
  updateRessource(
    id: string,
    body: RessourceRequest
  ): Observable<Ressource> {
    return this.http.put<Ressource>(
      `${this.base}/ressources/${id}`,
      body
    );
  }

  // Suppression d'une ressource.
  // DELETE /api/ressources/{id}.
  deleteRessource(id: string): Observable<void> {
    return this.http.delete<void>(
      `${this.base}/ressources/${id}`
    );
  }

  // Modification du statut d'une ressource.
  // PATCH /api/ressources/{id}/statut.
  setRessourceStatut(
    id: string,
    statut: StatutRessource
  ): Observable<Ressource> {
    const body: UpdateRessourceStatutRequest = { statut };

    return this.http.patch<Ressource>(
      `${this.base}/ressources/${id}/statut`,
      body
    );
  }

  /* ---------------- KPI ---------------- */

  // Consultation des indicateurs.
  // GET /api/kpis?periode=...&type=...&zone=...
  getKpis(
    periode: string,
    type?: TypeKPI,
    zone?: string
  ): Observable<Kpi[]> {

    let params = new HttpParams()
      .set('periode', periode);

    if (type) {
      params = params.set('type', type);
    }

    if (zone) {
      params = params.set('zone', zone);
    }

    return this.http.get<Kpi[]>(
      `${this.base}/kpis`,
      { params }
    );
  }

  // Consultation du résumé des indicateurs.
  // GET /api/kpis/summary?periode=...
  // Le backend renvoie une liste de KpiResponse.
  getKpiSummary(periode: string): Observable<KpiSummary> {
    const params = new HttpParams()
      .set('periode', periode);

    return this.http.get<KpiSummary>(
      `${this.base}/kpis/summary`,
      { params }
    );
  }

  // Demande de génération ou de rafraîchissement du cache KPI.
  // POST /api/kpis/cache?periode=...
  cacheKpis(periode: string): Observable<Kpi[]> {
    const params = new HttpParams()
      .set('periode', periode);

    return this.http.post<Kpi[]>(
      `${this.base}/kpis/cache`,
      null,
      { params }
    );
  }

  /* ---------------- TOURNÉES ---------------- */

  // Liste des tournées accessibles selon le rôle.
  // GET /api/tournees.
  getTournees(
    statut?: string,
    from?: string,
    to?: string,
    page = 0,
    size = 20
  ): Observable<Tournee[]> {

    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    if (statut) {
      params = params.set('statut', statut);
    }

    if (from) {
      params = params.set('from', from);
    }

    if (to) {
      params = params.set('to', to);
    }

    return this.http.get<
      Tournee[] | PageResponse<Tournee>
    >(
      `${this.base}/tournees`,
      { params }
    ).pipe(
      map(response => this.extractList(response))
    );
  }

  // Tournées affectées au chef d'équipe connecté.
  // GET /api/tournees/mine.
  getMesTournees(
    page = 0,
    size = 20
  ): Observable<Tournee[]> {

    const params = new HttpParams()
      .set('page', page)
      .set('size', size);

    return this.http.get<
      Tournee[] | PageResponse<Tournee>
    >(
      `${this.base}/tournees/mine`,
      { params }
    ).pipe(
      map(response => this.extractList(response))
    );
  }

  // Tournées concernant les vergers de l'agriculteur.
  // GET /api/tournees/for-farmer.
  getTourneesAgriculteur(
    page = 0,
    size = 20
  ): Observable<Tournee[]> {

    const params = new HttpParams()
      .set('page', page)
      .set('size', size);

    return this.http.get<
      Tournee[] | PageResponse<Tournee>
    >(
      `${this.base}/tournees/for-farmer`,
      { params }
    ).pipe(
      map(response => this.extractList(response))
    );
  }

  // Détail d'une tournée.
  // GET /api/tournees/{id}.
  getTournee(id: string): Observable<Tournee> {
    return this.http.get<Tournee>(
      `${this.base}/tournees/${id}`
    );
  }

  // Création d'une tournée par le responsable de collecte.
  // POST /api/tournees.
  createTournee(
    body: TourneeRequest
  ): Observable<Tournee> {
    return this.http.post<Tournee>(
      `${this.base}/tournees`,
      body
    );
  }

  // Modification d'une tournée par le responsable de collecte.
  // PUT /api/tournees/{id}.
  updateTournee(
    id: string,
    body: TourneeRequest
  ): Observable<Tournee> {
    return this.http.put<Tournee>(
      `${this.base}/tournees/${id}`,
      body
    );
  }

  // Démarrage d'une tournée par le chef d'équipe.
  // POST /api/tournees/{id}/demarrer.
  demarrerTournee(id: string): Observable<Tournee> {
    return this.http.post<Tournee>(
      `${this.base}/tournees/${id}/demarrer`,
      {}
    );
  }

  // Mise à jour de la quantité récoltée.
  // PATCH /api/tournees/{id}/avancement.
  updateAvancementTournee(
    id: string,
    quantiteRecolteeKg: number
  ): Observable<Tournee> {
    const body: TourneeAvancementRequest = {
      quantiteRecolteeKg
    };

    return this.http.patch<Tournee>(
      `${this.base}/tournees/${id}/avancement`,
      body
    );
  }

  // Terminer une tournée par le chef d'équipe.
  // POST /api/tournees/{id}/terminer.
  terminerTournee(id: string): Observable<Tournee> {
    return this.http.post<Tournee>(
      `${this.base}/tournees/${id}/terminer`,
      {}
    );
  }

  // Annuler une tournée par le responsable de collecte.
  // POST /api/tournees/{id}/annuler.
  annulerTournee(id: string): Observable<Tournee> {
    return this.http.post<Tournee>(
      `${this.base}/tournees/${id}/annuler`,
      {}
    );
  }

  /*------------------NOTIFICATIONS----------------*/


// Récupérer les notifications de l'utilisateur connecté.
// Le backend renvoie une Page Spring, normalisée en tableau par extractList().
  getNotifications(
    lue?: boolean,
    page: number = 0,
    size: number = 20
  ): Observable<NotificationResponse[]> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);

    if (lue !== undefined) {
      params = params.set('lue', lue);
    }

    return this.http
      .get<PageResponse<NotificationResponse>>(
        `${this.base}/notifications`,
        { params }
      )
      .pipe(
        map(response => this.extractList(response))
      );
  }

// Marquer une notification comme lue.
// Le backend renvoie la notification mise à jour.
  marquerNotificationLue(id: string): Observable<NotificationResponse> {
    return this.http.patch<NotificationResponse>(
      `${this.base}/notifications/${id}/lue`,
      {}
    );
  }

// Marquer toutes les notifications comme lues.
// Le backend renvoie HTTP 204 No Content.
  marquerToutesNotificationsLues(): Observable<void> {
    return this.http.post<void>(
      `${this.base}/notifications/lire-tout`,
      {}
    );
  }
}


