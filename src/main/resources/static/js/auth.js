import { api, ApiError } from './api.js';
import { bindForm } from './ui.js';

const DEMO_PROFILES = {
    customer: { email: 'emma@aldervale.example', password: 'Demo123!' },
    admin: { email: 'admin@aldervale.example', password: 'Admin123!' },
};

const loginForm = document.getElementById('login-form');
const registerForm = document.getElementById('register-form');

function showPanel() {
    const registering = location.hash === '#register';
    document.getElementById('login-panel').hidden = registering;
    document.getElementById('register-panel').hidden = !registering;
    document.title = `${registering ? 'Create profile' : 'Sign in'} · Aldervale Bank`;
}

function requireValues(data, messages) {
    const missing = Object.fromEntries(Object.entries(messages).filter(([name]) => !data[name].trim()));
    if (Object.keys(missing).length > 0) throw new ApiError(400, 'Missing values', missing);
}

async function signIn(email, password) {
    await api.login(email, password);
    localStorage.setItem('signed-in', 'true');
    location.replace('/app.html');
}

bindForm(loginForm, async data => {
    requireValues(data, { email: 'Enter your email address', password: 'Enter your password' });
    await signIn(data.email, data.password);
});

bindForm(registerForm, async data => {
    await api.post('/api/auth/register', data);
    await signIn(data.email, data.password);
});

document.querySelectorAll('[data-demo]').forEach(button => button.addEventListener('click', () => {
    const profile = DEMO_PROFILES[button.dataset.demo];
    loginForm.elements.email.value = profile.email;
    loginForm.elements.password.value = profile.password;
    loginForm.requestSubmit();
}));

addEventListener('hashchange', showPanel);
showPanel();

if (new URLSearchParams(location.search).has('expired')) {
    const notice = loginForm.querySelector('.form-error');
    notice.textContent = 'Your session has ended. Please sign in again.';
    notice.hidden = false;
} else if (localStorage.getItem('signed-in')) {
    // Skip the form when the previous session is still valid.
    api.get('/api/auth/me')
        .then(() => location.replace('/app.html'))
        .catch(() => localStorage.removeItem('signed-in'));
}
