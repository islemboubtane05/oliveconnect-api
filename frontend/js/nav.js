function renderSidebar(activePage) {
  const sidebar = document.getElementById('sidebar');
  if (!sidebar) return;

  const user = getAuthUser();
  const role = user ? user.role : null;

  const items = [
    { href: 'index.html', label: 'Carte des Vergers', roles: null }
  ];

  if (role) {
    if (['AGRICULTEUR', 'RESPONSABLE_COLLECTE', 'CHEF_EQUIPE', 'ADMINISTRATEUR'].includes(role)) {
      items.push({ href: 'vergers.html', label: role === 'CHEF_EQUIPE' ? 'Maturité Vergers' : 'Vergers', roles: null });
    }
    if (['AGRICULTEUR', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR'].includes(role)) {
      items.push({ href: 'declarations.html', label: 'Déclarations', roles: null });
    }
    if (['AGRICULTEUR', 'RESPONSABLE_COLLECTE', 'CHEF_EQUIPE', 'RESPONSABLE_LOGISTIQUE', 'ADMINISTRATEUR'].includes(role)) {
      items.push({ href: 'tournees.html', label: 'Tournées', roles: null });
    }
    if (['RESPONSABLE_LOGISTIQUE', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR'].includes(role)) {
      items.push({ href: 'ressources.html', label: 'Ressources', roles: null });
    }
    if (['RESPONSABLE_PRESSOIR', 'RESPONSABLE_COLLECTE', 'ADMINISTRATEUR'].includes(role)) {
      items.push({ href: 'pressoir.html', label: 'Pressoir', roles: null });
    }
    if (['RESPONSABLE_COLLECTE', 'RESPONSABLE_PRESSOIR', 'ADMINISTRATEUR'].includes(role)) {
      items.push({ href: 'kpis.html', label: 'Tableau KPIs', roles: null });
    }
    if (role === 'ADMINISTRATEUR') {
      items.push({ href: 'admin.html', label: 'Administration', roles: null });
    }
    items.push({ href: 'notifications.html', label: 'Notifications', roles: null });
  } else {
    items.push({ href: 'login.html', label: 'Connexion / Inscription', roles: null });
  }

  const linksHtml = items.map(it => {
    const cls = activePage === it.href ? 'nav-link active' : 'nav-link';
    return `<a class="${cls}" href="${it.href}">${it.label}</a>`;
  }).join('');

  const footerHtml = user
    ? `<div style="margin-bottom:8px;">
         <strong>${user.nomComplet || 'Utilisateur'}</strong><br>
         <span style="opacity:0.8;font-size:0.78rem;">${user.role}</span>
       </div>
       <button class="btn btn-secondary btn-sm" style="width:100%;" onclick="logout()">Déconnexion</button>`
    : `<a class="btn btn-sm" style="width:100%;" href="login.html">Se connecter</a>`;

  sidebar.innerHTML = `
    <div class="brand">🫒 OliveConnect</div>
    ${linksHtml}
    <div class="sidebar-footer">${footerHtml}</div>
  `;
}
