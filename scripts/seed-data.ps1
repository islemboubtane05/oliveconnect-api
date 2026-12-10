<#
.SYNOPSIS
    Seeds OliveConnect with sample users, orchards, declarations, logistics resources,
    collection tours, press receptions, and KPIs for manual testing.
#>
param(
    [string]$EnvFile = (Join-Path (Split-Path -Parent $PSScriptRoot) ".env"),
    [string]$BaseUrl = ""
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $EnvFile)) {
    throw "Missing .env file at '$EnvFile'. Copy .env.example to .env first (see SETUP.md)."
}

$envMap = @{}
Get-Content $EnvFile | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
        $envMap[$matches[1].Trim()] = $matches[2].Trim()
    }
}

if ([string]::IsNullOrWhiteSpace($BaseUrl)) {
    $port = if ($envMap["SERVER_PORT"]) { $envMap["SERVER_PORT"] } else { "8092" }
    $BaseUrl = "http://localhost:$port"
}

$adminEmail = $envMap["ADMIN_EMAIL"]
$adminPassword = $envMap["ADMIN_PASSWORD"]
if ([string]::IsNullOrWhiteSpace($adminEmail) -or [string]::IsNullOrWhiteSpace($adminPassword)) {
    throw "ADMIN_EMAIL and ADMIN_PASSWORD must be set in '$EnvFile'."
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Token = $null,
        [object]$Body = $null
    )
    $headers = @{ "Content-Type" = "application/json" }
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{ Method = $Method; Uri = "$BaseUrl$Path"; Headers = $headers; UseBasicParsing = $true }
    if ($null -ne $Body) {
        $params["Body"] = ($Body | ConvertTo-Json -Depth 10 -Compress)
    }
    $resp = Invoke-WebRequest @params
    if ($resp.Content) { return ($resp.Content | ConvertFrom-Json) }
    return $null
}

Write-Host "Connecting to OliveConnect at $BaseUrl..."
$adminLogin = Invoke-Api -Method POST -Path "/api/auth/login" -Body @{
    email = $adminEmail
    password = $adminPassword
}
$adminToken = $adminLogin.token
Write-Host "Authenticated as ADMINISTRATEUR ($adminEmail)."

$demoPassword = "Test1234!"

$accounts = @(
    @{ key = "agri1"; nomComplet = "Youssef Ben Ali"; email = "farmer1@olive.tn"; role = "AGRICULTEUR"; region = "Sfax"; activate = $true },
    @{ key = "agri2"; nomComplet = "Amira Trabelsi"; email = "farmer2@olive.tn"; role = "AGRICULTEUR"; region = "Sousse"; activate = $true },
    @{ key = "agri3"; nomComplet = "Mehdi Ayari"; email = "farmer3@olive.tn"; role = "AGRICULTEUR"; region = "Kairouan"; activate = $true },
    @{ key = "pending"; nomComplet = "Karim Mansouri"; email = "pending@olive.tn"; role = "AGRICULTEUR"; region = "Mahdia"; activate = $false },
    @{ key = "collecte"; nomComplet = "Sami Gharbi"; email = "collecte@olive.tn"; role = "RESPONSABLE"; typeResponsable = "RESPONSABLE_COLLECTE"; zoneAffectee = "Sfax"; activate = $true },
    @{ key = "logistique"; nomComplet = "Nadia Khelifi"; email = "logistique@olive.tn"; role = "RESPONSABLE"; typeResponsable = "RESPONSABLE_LOGISTIQUE"; zoneAffectee = "Sfax"; activate = $true },
    @{ key = "chef"; nomComplet = "Houssem Jaziri"; email = "chef@olive.tn"; role = "RESPONSABLE"; typeResponsable = "CHEF_EQUIPE"; zoneAffectee = "Sfax"; activate = $true },
    @{ key = "pressoir"; nomComplet = "Meriem Bouazizi"; email = "pressoir@olive.tn"; role = "RESPONSABLE"; typeResponsable = "RESPONSABLE_PRESSOIR"; zoneAffectee = "Sfax"; activate = $true }
)

$tokens = @{}
$userIds = @{}
foreach ($a in $accounts) {
    $regBody = @{
        nomComplet = $a.nomComplet
        email = $a.email
        password = $demoPassword
        role = $a.role
    }
    if ($a.typeResponsable) { $regBody["typeResponsable"] = $a.typeResponsable }
    if ($a.region) { $regBody["region"] = $a.region }
    if ($a.zoneAffectee) { $regBody["zoneAffectee"] = $a.zoneAffectee }

    try {
        $reg = Invoke-Api -Method POST -Path "/api/auth/register" -Body $regBody
        $userIds[$a.key] = $reg.id
        if ($a.activate) {
            Invoke-Api -Method PATCH -Path "/api/admin/users/$($reg.id)/status" -Token $adminToken -Body @{ statutCompte = "ACTIF" } | Out-Null
            $login = Invoke-Api -Method POST -Path "/api/auth/login" -Body @{ email = $a.email; password = $demoPassword }
            $tokens[$a.key] = $login.token
        }
        Write-Host "  + Created user: $($a.email) ($($a.role)$(if ($a.typeResponsable) { '/' + $a.typeResponsable })) [active=$($a.activate)]"
    } catch {
        if ($a.activate) {
            $login = Invoke-Api -Method POST -Path "/api/auth/login" -Body @{ email = $a.email; password = $demoPassword }
            $tokens[$a.key] = $login.token
            $userIds[$a.key] = $login.user.id
            Write-Host "  = Existing user: $($a.email)"
        } else {
            Write-Host "  = Existing pending user: $($a.email)"
        }
    }
}

$suffix = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

# Orchards
$vergersSpec = @(
    @{ owner = "agri1"; nom = "Domaine El Hencha $suffix"; zone = "Sfax"; variete = "Chemlali"; lon = 10.449; lat = 35.118; statut = "PRET_A_RECOLTER"; rend = 4200; qual = "EXTRA_VIERGE" },
    @{ owner = "agri1"; nom = "Oliveraie Chaal $suffix"; zone = "Sfax"; variete = "Chemlali"; lon = 10.335; lat = 34.568; statut = "RECOLTE_EN_COURS"; rend = 3850; qual = "EXTRA_VIERGE" },
    @{ owner = "agri2"; nom = "Vergers Kondar $suffix"; zone = "Sousse"; variete = "Chetoui"; lon = 10.299; lat = 35.932; statut = "PRET_A_RECOLTER"; rend = 4600; qual = "EXTRA_VIERGE" },
    @{ owner = "agri2"; nom = "Colline Msaken $suffix"; zone = "Sousse"; variete = "Chemlali"; lon = 10.581; lat = 35.729; statut = "RECOLTE_EN_COURS"; rend = 3900; qual = "EXTRA_VIERGE" },
    @{ owner = "agri3"; nom = "Domaine Haffouz $suffix"; zone = "Kairouan"; variete = "Oueslati"; lon = 9.676; lat = 35.632; statut = "PRET_A_RECOLTER"; rend = 4800; qual = "EXTRA_VIERGE" },
    @{ owner = "agri3"; nom = "Ferme El Jem $suffix"; zone = "Mahdia"; variete = "Oueslati"; lon = 10.706; lat = 35.296; statut = "EN_PRODUCTION"; rend = 4100; qual = "VIERGE" }
)

$vergerIds = @()
foreach ($v in $vergersSpec) {
    $res = Invoke-Api -Method POST -Path "/api/vergers" -Token $tokens[$v.owner] -Body @{
        nom = $v.nom; zone = $v.zone; variete = $v.variete
        longitude = $v.lon; latitude = $v.lat
        statutRecolte = $v.statut; rendementKgHa = $v.rend; qualite = $v.qual
    }
    $vergerIds += $res.id
}
Write-Host "Created $($vergerIds.Count) orchards."

# Declarations
$d0 = (Invoke-Api -Method POST -Path "/api/declarations" -Token $tokens["agri1"] -Body @{
    vergerId = $vergerIds[0]; type = "PLANIFIEE"; quantiteEstimee = 2400; signalementMaturite = "EN_COURS"
}).id
$d1 = (Invoke-Api -Method POST -Path "/api/declarations" -Token $tokens["agri2"] -Body @{
    vergerId = $vergerIds[2]; type = "PLANIFIEE"; quantiteEstimee = 3100; signalementMaturite = "OPTIMALE"
}).id
$d2 = (Invoke-Api -Method POST -Path "/api/declarations" -Token $tokens["agri1"] -Body @{
    vergerId = $vergerIds[1]; type = "PLANIFIEE"; quantiteEstimee = 1850; signalementMaturite = "OPTIMALE"
}).id
Invoke-Api -Method PATCH -Path "/api/declarations/$d2/validate" -Token $tokens["collecte"] | Out-Null

$d3 = (Invoke-Api -Method POST -Path "/api/declarations" -Token $tokens["agri2"] -Body @{
    vergerId = $vergerIds[3]; type = "PLANIFIEE"; quantiteEstimee = 2750; signalementMaturite = "OPTIMALE"
}).id
Invoke-Api -Method PATCH -Path "/api/declarations/$d3/validate" -Token $tokens["collecte"] | Out-Null

$d4 = (Invoke-Api -Method POST -Path "/api/declarations" -Token $tokens["agri3"] -Body @{
    vergerId = $vergerIds[4]; type = "PLANIFIEE"; quantiteEstimee = 3400; signalementMaturite = "DEPASSEE"
}).id
Invoke-Api -Method PATCH -Path "/api/declarations/$d4/validate" -Token $tokens["collecte"] | Out-Null

$d5 = (Invoke-Api -Method POST -Path "/api/declarations" -Token $tokens["agri3"] -Body @{
    vergerId = $vergerIds[5]; type = "PLANIFIEE"; quantiteEstimee = 950; signalementMaturite = "EN_COURS"
}).id
Invoke-Api -Method PATCH -Path "/api/declarations/$d5/refuse" -Token $tokens["collecte"] | Out-Null
Write-Host "Created 6 declarations (SOUMISE, URGENTE, VALIDEE, REFUSEE)."

# Logistics Resources
$resSpecs = @(
    @{ type = "BENNE"; nom = "Benne Sfax-$suffix"; cap = 4000; statut = "DISPONIBLE"; ent = "Depot Sfax Nord" },
    @{ type = "BENNE"; nom = "Benne Sousse-$suffix"; cap = 3500; statut = "DISPONIBLE"; ent = "Depot Sousse" },
    @{ type = "TRACTEUR"; nom = "Tracteur JD-$suffix"; cap = 6000; statut = "DISPONIBLE"; ent = "Depot Sfax Nord" },
    @{ type = "TRACTEUR"; nom = "Tracteur MF-$suffix"; cap = 5500; statut = "DISPONIBLE"; ent = "Depot Sousse" },
    @{ type = "MATERIEL"; nom = "Vibreur-$suffix"; cap = 100; statut = "DISPONIBLE"; ent = "Depot Sfax Nord" },
    @{ type = "OUVRIER"; nom = "Equipe Alpha-$suffix"; cap = 12; statut = "DISPONIBLE"; ent = "Base Sfax" },
    @{ type = "BENNE"; nom = "Benne Atelier-$suffix"; cap = 3000; statut = "HORS_SERVICE"; ent = "Atelier Central" }
)

$resIds = @()
foreach ($r in $resSpecs) {
    $res = Invoke-Api -Method POST -Path "/api/resources" -Token $tokens["logistique"] -Body @{
        type = $r.type; nom = $r.nom; capacite = $r.cap; statut = $r.statut; nomEntrepot = $r.ent
    }
    $resIds += $res.id
}
Write-Host "Created $($resIds.Count) logistics resources."

# Tours & Press Receptions
$t1 = (Invoke-Api -Method POST -Path "/api/tours" -Token $tokens["collecte"] -Body @{
    declarationId = $d3
    dateDebut = [DateTime]::UtcNow.AddDays(-2).ToString("o")
    dateFin = [DateTime]::UtcNow.AddDays(-2).AddHours(5).ToString("o")
    chefEquipeId = $userIds["chef"]
    ressourceIds = @($resIds[0], $resIds[2], $resIds[4])
}).id
Invoke-Api -Method PATCH -Path "/api/tours/$t1/start" -Token $tokens["chef"] | Out-Null
Invoke-Api -Method PATCH -Path "/api/tours/$t1/complete" -Token $tokens["chef"] | Out-Null
Invoke-Api -Method POST -Path "/api/press/receptions" -Token $tokens["pressoir"] -Body @{
    tourneeId = $t1; poidsTotalKg = 2680; qualite = "EXTRA_VIERGE"
} | Out-Null

$t2 = (Invoke-Api -Method POST -Path "/api/tours" -Token $tokens["collecte"] -Body @{
    declarationId = $d4
    dateDebut = [DateTime]::UtcNow.AddHours(-1).ToString("o")
    dateFin = [DateTime]::UtcNow.AddHours(4).ToString("o")
    chefEquipeId = $userIds["chef"]
    ressourceIds = @($resIds[1], $resIds[3], $resIds[5])
}).id
Invoke-Api -Method PATCH -Path "/api/tours/$t2/start" -Token $tokens["chef"] | Out-Null

$t3 = (Invoke-Api -Method POST -Path "/api/tours" -Token $tokens["collecte"] -Body @{
    declarationId = $d2
    dateDebut = [DateTime]::UtcNow.AddDays(1).ToString("o")
    dateFin = [DateTime]::UtcNow.AddDays(1).AddHours(5).ToString("o")
    chefEquipeId = $userIds["chef"]
    ressourceIds = @($resIds[0], $resIds[2])
}).id
Write-Host "Created 3 tours: $t1 (TERMINEE + Press Reception), $t2 (EN_COURS), $t3 (PLANIFIEE)."

# KPIs
$periode = (Get-Date).ToString("yyyy-MM")
$kpi = Invoke-Api -Method POST -Path "/api/kpis/recompute?periode=$periode" -Token $adminToken
Write-Host "Recomputed KPIs for periode=${periode}: count=$($kpi.count)."
Write-Host ""
Write-Host "Seed complete! Demo password for all seeded accounts: $demoPassword"
