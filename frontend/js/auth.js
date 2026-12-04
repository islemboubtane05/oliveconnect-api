function getAuthUser() {
  try {
    const raw = localStorage.getItem('oc_user');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function saveAuth(authResponse) {
  localStorage.setItem('oc_token', authResponse.token);
  localStorage.setItem('oc_user', JSON.stringify({
    role: authResponse.role,
    nomComplet: authResponse.nomComplet
  }));
}

function logout() {
  localStorage.removeItem('oc_token');
  localStorage.removeItem('oc_user');
  window.location.href = 'login.html';
}

function requireAuth(allowedRoles = null) {
  const token = localStorage.getItem('oc_token');
  const user = getAuthUser();
  if (!token || !user) {
    window.location.href = 'login.html';
    return null;
  }
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    window.location.href = 'index.html';
    return null;
  }
  return user;
}
