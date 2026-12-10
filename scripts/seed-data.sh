#!/usr/bin/env bash
set -euo pipefail

# Seeds OliveConnect with sample users, orchards, declarations, logistics resources,
# collection tours, press receptions, and KPIs for manual testing.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${ENV_FILE:-${ROOT_DIR}/.env}"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Error: Missing .env file at '$ENV_FILE'. Copy .env.example to .env first (see SETUP.md)." >&2
  exit 1
fi

set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

BASE_URL="${BASE_URL:-http://localhost:${SERVER_PORT:-8092}}"
DEMO_PASSWORD="${DEMO_PASSWORD:-Test1234!}"

if [[ -z "${ADMIN_EMAIL:-}" || -z "${ADMIN_PASSWORD:-}" ]]; then
  echo "Error: ADMIN_EMAIL and ADMIN_PASSWORD must be set in '$ENV_FILE'." >&2
  exit 1
fi

json_field() {
  local field="$1"
  python3 -c 'import json,sys; d=json.load(sys.stdin); print(d.get(sys.argv[1],""))' "$field"
}

api() {
  local method="$1" path="$2" token="${3:-}" body="${4:-}"
  local args=(-fsS -X "$method" "${BASE_URL}${path}" -H "Content-Type: application/json")
  if [[ -n "$token" ]]; then
    args+=(-H "Authorization: Bearer ${token}")
  fi
  if [[ -n "$body" ]]; then
    args+=(-d "$body")
  fi
  curl "${args[@]}"
}

echo "Connecting to OliveConnect at ${BASE_URL}..."
ADMIN_TOKEN="$(api POST "/api/auth/login" "" "{\"email\":\"${ADMIN_EMAIL}\",\"password\":\"${ADMIN_PASSWORD}\"}" | json_field token)"
echo "Authenticated as ADMINISTRATEUR (${ADMIN_EMAIL})."

create_or_login() {
  local nom="$1" email="$2" role="$3" extra="$4" activate="$5"
  local payload="{\"nomComplet\":\"${nom}\",\"email\":\"${email}\",\"password\":\"${DEMO_PASSWORD}\",\"role\":\"${role}\"${extra}}"
  local reg_resp uid login_resp
  if reg_resp="$(api POST "/api/auth/register" "" "$payload" 2>/dev/null)"; then
    uid="$(echo "$reg_resp" | json_field id)"
    if [[ "$activate" == "true" ]]; then
      api PATCH "/api/admin/users/${uid}/status" "$ADMIN_TOKEN" '{"statutCompte":"ACTIF"}' >/dev/null
      login_resp="$(api POST "/api/auth/login" "" "{\"email\":\"${email}\",\"password\":\"${DEMO_PASSWORD}\"}")"
      echo "${uid}|$(echo "$login_resp" | json_field token)"
    else
      echo "${uid}|"
    fi
  else
    if [[ "$activate" == "true" ]]; then
      login_resp="$(api POST "/api/auth/login" "" "{\"email\":\"${email}\",\"password\":\"${DEMO_PASSWORD}\"}")"
      uid="$(echo "$login_resp" | python3 -c 'import json,sys; print(json.load(sys.stdin)["user"]["id"])')"
      echo "${uid}|$(echo "$login_resp" | json_field token)"
    else
      echo "|"
    fi
  fi
}

IFS='|' read -r _ AGRI1_TOKEN <<< "$(create_or_login "Youssef Ben Ali" "farmer1@olive.tn" "AGRICULTEUR" ',"region":"Sfax"' true)"
IFS='|' read -r _ AGRI2_TOKEN <<< "$(create_or_login "Amira Trabelsi" "farmer2@olive.tn" "AGRICULTEUR" ',"region":"Sousse"' true)"
IFS='|' read -r _ AGRI3_TOKEN <<< "$(create_or_login "Mehdi Ayari" "farmer3@olive.tn" "AGRICULTEUR" ',"region":"Kairouan"' true)"
create_or_login "Karim Mansouri" "pending@olive.tn" "AGRICULTEUR" ',"region":"Mahdia"' false >/dev/null
IFS='|' read -r _ COLLECTE_TOKEN <<< "$(create_or_login "Sami Gharbi" "collecte@olive.tn" "RESPONSABLE" ',"typeResponsable":"RESPONSABLE_COLLECTE","zoneAffectee":"Sfax"' true)"
IFS='|' read -r _ LOGISTIQUE_TOKEN <<< "$(create_or_login "Nadia Khelifi" "logistique@olive.tn" "RESPONSABLE" ',"typeResponsable":"RESPONSABLE_LOGISTIQUE","zoneAffectee":"Sfax"' true)"
IFS='|' read -r CHEF_ID CHEF_TOKEN <<< "$(create_or_login "Houssem Jaziri" "chef@olive.tn" "RESPONSABLE" ',"typeResponsable":"CHEF_EQUIPE","zoneAffectee":"Sfax"' true)"
IFS='|' read -r _ PRESSOIR_TOKEN <<< "$(create_or_login "Meriem Bouazizi" "pressoir@olive.tn" "RESPONSABLE" ',"typeResponsable":"RESPONSABLE_PRESSOIR","zoneAffectee":"Sfax"' true)"
echo "Users ready."

SUFFIX="$(date +%s)"

V1="$(api POST "/api/vergers" "$AGRI1_TOKEN" "{\"nom\":\"Domaine El Hencha ${SUFFIX}\",\"zone\":\"Sfax\",\"variete\":\"Chemlali\",\"longitude\":10.449,\"latitude\":35.118,\"statutRecolte\":\"PRET_A_RECOLTER\",\"rendementKgHa\":4200,\"qualite\":\"EXTRA_VIERGE\"}" | json_field id)"
V2="$(api POST "/api/vergers" "$AGRI1_TOKEN" "{\"nom\":\"Oliveraie Chaal ${SUFFIX}\",\"zone\":\"Sfax\",\"variete\":\"Chemlali\",\"longitude\":10.335,\"latitude\":34.568,\"statutRecolte\":\"RECOLTE_EN_COURS\",\"rendementKgHa\":3850,\"qualite\":\"EXTRA_VIERGE\"}" | json_field id)"
V3="$(api POST "/api/vergers" "$AGRI2_TOKEN" "{\"nom\":\"Vergers Kondar ${SUFFIX}\",\"zone\":\"Sousse\",\"variete\":\"Chetoui\",\"longitude\":10.299,\"latitude\":35.932,\"statutRecolte\":\"PRET_A_RECOLTER\",\"rendementKgHa\":4600,\"qualite\":\"EXTRA_VIERGE\"}" | json_field id)"
V4="$(api POST "/api/vergers" "$AGRI2_TOKEN" "{\"nom\":\"Colline Msaken ${SUFFIX}\",\"zone\":\"Sousse\",\"variete\":\"Chemlali\",\"longitude\":10.581,\"latitude\":35.729,\"statutRecolte\":\"RECOLTE_EN_COURS\",\"rendementKgHa\":3900,\"qualite\":\"EXTRA_VIERGE\"}" | json_field id)"
V5="$(api POST "/api/vergers" "$AGRI3_TOKEN" "{\"nom\":\"Domaine Haffouz ${SUFFIX}\",\"zone\":\"Kairouan\",\"variete\":\"Oueslati\",\"longitude\":9.676,\"latitude\":35.632,\"statutRecolte\":\"PRET_A_RECOLTER\",\"rendementKgHa\":4800,\"qualite\":\"EXTRA_VIERGE\"}" | json_field id)"
V6="$(api POST "/api/vergers" "$AGRI3_TOKEN" "{\"nom\":\"Ferme El Jem ${SUFFIX}\",\"zone\":\"Mahdia\",\"variete\":\"Oueslati\",\"longitude\":10.706,\"latitude\":35.296,\"statutRecolte\":\"EN_PRODUCTION\",\"rendementKgHa\":4100,\"qualite\":\"VIERGE\"}" | json_field id)"
echo "Created 6 orchards."

api POST "/api/declarations" "$AGRI1_TOKEN" "{\"vergerId\":\"${V1}\",\"type\":\"PLANIFIEE\",\"quantiteEstimee\":2400,\"signalementMaturite\":\"EN_COURS\"}" >/dev/null
api POST "/api/declarations" "$AGRI2_TOKEN" "{\"vergerId\":\"${V3}\",\"type\":\"PLANIFIEE\",\"quantiteEstimee\":3100,\"signalementMaturite\":\"OPTIMALE\"}" >/dev/null
D2="$(api POST "/api/declarations" "$AGRI1_TOKEN" "{\"vergerId\":\"${V2}\",\"type\":\"PLANIFIEE\",\"quantiteEstimee\":1850,\"signalementMaturite\":\"OPTIMALE\"}" | json_field id)"
api PATCH "/api/declarations/${D2}/validate" "$COLLECTE_TOKEN" >/dev/null
D3="$(api POST "/api/declarations" "$AGRI2_TOKEN" "{\"vergerId\":\"${V4}\",\"type\":\"PLANIFIEE\",\"quantiteEstimee\":2750,\"signalementMaturite\":\"OPTIMALE\"}" | json_field id)"
api PATCH "/api/declarations/${D3}/validate" "$COLLECTE_TOKEN" >/dev/null
D4="$(api POST "/api/declarations" "$AGRI3_TOKEN" "{\"vergerId\":\"${V5}\",\"type\":\"PLANIFIEE\",\"quantiteEstimee\":3400,\"signalementMaturite\":\"DEPASSEE\"}" | json_field id)"
api PATCH "/api/declarations/${D4}/validate" "$COLLECTE_TOKEN" >/dev/null
D5="$(api POST "/api/declarations" "$AGRI3_TOKEN" "{\"vergerId\":\"${V6}\",\"type\":\"PLANIFIEE\",\"quantiteEstimee\":950,\"signalementMaturite\":\"EN_COURS\"}" | json_field id)"
api PATCH "/api/declarations/${D5}/refuse" "$COLLECTE_TOKEN" >/dev/null
echo "Created 6 declarations."

R0="$(api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"BENNE\",\"nom\":\"Benne Sfax-${SUFFIX}\",\"capacite\":4000,\"statut\":\"DISPONIBLE\",\"nomEntrepot\":\"Depot Sfax Nord\"}" | json_field id)"
R1="$(api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"BENNE\",\"nom\":\"Benne Sousse-${SUFFIX}\",\"capacite\":3500,\"statut\":\"DISPONIBLE\",\"nomEntrepot\":\"Depot Sousse\"}" | json_field id)"
R2="$(api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"TRACTEUR\",\"nom\":\"Tracteur JD-${SUFFIX}\",\"capacite\":6000,\"statut\":\"DISPONIBLE\",\"nomEntrepot\":\"Depot Sfax Nord\"}" | json_field id)"
R3="$(api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"TRACTEUR\",\"nom\":\"Tracteur MF-${SUFFIX}\",\"capacite\":5500,\"statut\":\"DISPONIBLE\",\"nomEntrepot\":\"Depot Sousse\"}" | json_field id)"
R4="$(api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"MATERIEL\",\"nom\":\"Vibreur-${SUFFIX}\",\"capacite\":100,\"statut\":\"DISPONIBLE\",\"nomEntrepot\":\"Depot Sfax Nord\"}" | json_field id)"
R5="$(api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"OUVRIER\",\"nom\":\"Equipe Alpha-${SUFFIX}\",\"capacite\":12,\"statut\":\"DISPONIBLE\",\"nomEntrepot\":\"Base Sfax\"}" | json_field id)"
api POST "/api/resources" "$LOGISTIQUE_TOKEN" "{\"type\":\"BENNE\",\"nom\":\"Benne Atelier-${SUFFIX}\",\"capacite\":3000,\"statut\":\"HORS_SERVICE\",\"nomEntrepot\":\"Atelier Central\"}" >/dev/null
echo "Created 7 logistics resources."

iso_offset() {
  python3 -c 'import datetime,sys; print((datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(hours=int(sys.argv[1]))).isoformat())' "$1"
}

T1="$(api POST "/api/tours" "$COLLECTE_TOKEN" "{\"declarationId\":\"${D3}\",\"dateDebut\":\"$(iso_offset -48)\",\"dateFin\":\"$(iso_offset -43)\",\"chefEquipeId\":\"${CHEF_ID}\",\"ressourceIds\":[\"${R0}\",\"${R2}\",\"${R4}\"]}" | json_field id)"
api PATCH "/api/tours/${T1}/start" "$CHEF_TOKEN" >/dev/null
api PATCH "/api/tours/${T1}/complete" "$CHEF_TOKEN" >/dev/null
api POST "/api/press/receptions" "$PRESSOIR_TOKEN" "{\"tourneeId\":\"${T1}\",\"poidsTotalKg\":2680,\"qualite\":\"EXTRA_VIERGE\"}" >/dev/null

T2="$(api POST "/api/tours" "$COLLECTE_TOKEN" "{\"declarationId\":\"${D4}\",\"dateDebut\":\"$(iso_offset -1)\",\"dateFin\":\"$(iso_offset 4)\",\"chefEquipeId\":\"${CHEF_ID}\",\"ressourceIds\":[\"${R1}\",\"${R3}\",\"${R5}\"]}" | json_field id)"
api PATCH "/api/tours/${T2}/start" "$CHEF_TOKEN" >/dev/null

T3="$(api POST "/api/tours" "$COLLECTE_TOKEN" "{\"declarationId\":\"${D2}\",\"dateDebut\":\"$(iso_offset 24)\",\"dateFin\":\"$(iso_offset 29)\",\"chefEquipeId\":\"${CHEF_ID}\",\"ressourceIds\":[\"${R0}\",\"${R2}\"]}" | json_field id)"
echo "Created 3 tours (${T1}, ${T2}, ${T3})."

PERIODE="$(date +%Y-%m)"
api POST "/api/kpis/recompute?periode=${PERIODE}" "$ADMIN_TOKEN" >/dev/null
echo "Recomputed KPIs for ${PERIODE}."
echo "Seed complete! Demo password for all seeded accounts: ${DEMO_PASSWORD}"
