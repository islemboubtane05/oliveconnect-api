const API_BASE = window.location.port === '8092' || window.location.port === '' || window.location.port === '80' || window.location.port === '3080' || window.location.port === '3000'
  ? '/api'
  : 'http://localhost:8092/api';

async function apiFetch(path, options = {}) {
  const token = localStorage.getItem('oc_token');
  const headers = { ...(options.headers || {}) };
  if (!(options.body instanceof FormData) && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  });

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = text;
  }

  if (!response.ok) {
    if (response.status === 401 && !path.startsWith('/auth/')) {
      localStorage.removeItem('oc_token');
      localStorage.removeItem('oc_user');
      window.location.href = 'login.html';
      return;
    }
    const msg = (data && data.message)
      ? data.message + (data.fieldErrors ? ' (' + Object.entries(data.fieldErrors).map(([k, v]) => `${k}: ${v}`).join(', ') + ')' : '')
      : (typeof data === 'string' && data ? data : `Erreur HTTP ${response.status}`);
    throw new Error(msg);
  }
  return data;
}

function showAlert(id, message, type = 'ok') {
  const el = document.getElementById(id);
  if (!el) return;
  el.textContent = message;
  el.className = `alert show alert-${type}`;
}

function clearAlert(id) {
  const el = document.getElementById(id);
  if (!el) return;
  el.className = 'alert';
}

function statusBadge(val) {
  if (!val) return '<span class="badge">—</span>';
  const ok = ['ACTIF', 'VALIDEE', 'TERMINEE', 'DISPONIBLE', 'OPTIMALE', 'PRET_A_RECOLTER', 'EXTRA', 'EXTRA_VIRGIN'];
  const warn = ['EN_ATTENTE', 'SOUMISE', 'PLANIFIEE', 'EN_COURS', 'AFFECTEE', 'URGENTE', 'VIRGIN'];
  const danger = ['SUSPENDU', 'REJETEE', 'ANNULEE', 'MAINTENANCE', 'DEPASSEE', 'LAMPANTE'];
  let cls = '';
  if (ok.includes(val)) cls = 'badge-ok';
  else if (warn.includes(val)) cls = 'badge-warn';
  else if (danger.includes(val)) cls = 'badge-danger';
  else cls = 'badge-info';
  return `<span class="badge ${cls}">${val}</span>`;
}
