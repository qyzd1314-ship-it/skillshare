// 认证相关工具
const auth = {
    PROFILE_OVERRIDES_KEY: 'userProfileOverrides',

    getToken() {
        return localStorage.getItem('token');
    },

    setToken(token) {
        localStorage.setItem('token', token);
    },

    clearToken() {
        localStorage.removeItem('token');
    },

    isLoggedIn() {
        return !!this.getToken();
    },

    getUser() {
        const user = localStorage.getItem('user');
        if (!user) return null;
        try {
            return this.applyProfileOverrides(JSON.parse(user));
        } catch (e) {
            return null;
        }
    },

    setUser(user) {
        localStorage.setItem('user', JSON.stringify(this.applyProfileOverrides(user)));
    },

    clearUser() {
        localStorage.removeItem('user');
    },

    getProfileOverridesMap() {
        try {
            return JSON.parse(localStorage.getItem(this.PROFILE_OVERRIDES_KEY) || '{}');
        } catch (e) {
            return {};
        }
    },

    getProfileOverride(userId) {
        if (!userId) return {};
        const map = this.getProfileOverridesMap();
        return map[String(userId)] || {};
    },

    applyProfileOverrides(user) {
        if (!user || typeof user !== 'object') return user;
        return { ...user, ...this.getProfileOverride(user.id) };
    },

    saveProfile(profilePatch) {
        const currentUser = this.getUser();
        if (!currentUser?.id) {
            throw new Error('当前用户信息不存在');
        }

        const key = String(currentUser.id);
        const map = this.getProfileOverridesMap();
        map[key] = {
            ...(map[key] || {}),
            ...profilePatch
        };
        localStorage.setItem(this.PROFILE_OVERRIDES_KEY, JSON.stringify(map));
        this.setUser({ ...currentUser, ...profilePatch });
        return this.getUser();
    },

    logout() {
        api.user.logout().catch(() => { });
        this.clearToken();
        this.clearUser();
        window.location.href = '/login.html';
    },

    requireLogin() {
        if (!this.isLoggedIn()) {
            window.location.href = '/login.html';
            return false;
        }
        return true;
    }
};

function formatWalletBalance(balance) {
    return `¥${(Number(balance || 0) / 100).toFixed(2)}`;
}

function shouldShowHeaderBackButton(pathname) {
    const hiddenPaths = new Set([
        '/',
        '/index.html',
        '/discover.html',
        '/showcase.html',
        '/login.html'
    ]);
    return !hiddenPaths.has(pathname);
}

function hasPageLevelBackControl() {
    return Boolean(document.querySelector(
        '.back-row, .back-btn, .page-back, .detail-back, .header-back-local, .page-header .back-link, .card-header .back-link'
    ));
}

function resolveHeaderBackFallback(pathname) {
    if (pathname === '/wallet.html' || pathname === '/my-bookings.html' || pathname === '/my-follows.html' || pathname === '/my-showcases.html' || pathname === '/account-settings.html') {
        return '/user.html';
    }
    if (pathname === '/order-detail.html' || pathname === '/review.html') {
        return '/orders.html';
    }
    if (pathname === '/order-confirm.html' || pathname === '/course-detail.html' || pathname === '/talent-detail.html') {
        return '/discover.html';
    }
    if (pathname === '/showcase-detail.html') {
        return '/showcase.html';
    }
    if (pathname === '/course-learn.html' || pathname === '/orders.html') {
        return '/user.html';
    }
    return '/';
}

function goBackOrFallback() {
    const hasSameOriginReferrer = document.referrer && (() => {
        try {
            return new URL(document.referrer).origin === window.location.origin;
        } catch (e) {
            return false;
        }
    })();

    if (window.history.length > 1 && hasSameOriginReferrer) {
        window.history.back();
        return;
    }

    window.location.href = resolveHeaderBackFallback(window.location.pathname);
}

function ensureHeaderBackButton() {
    const headerContainer = document.querySelector('.header .container');
    const logo = headerContainer?.querySelector('.logo');
    if (!headerContainer || !logo) return;

    const pathname = window.location.pathname || '/';
    const existing = headerContainer.querySelector('.header-back');

    if (!shouldShowHeaderBackButton(pathname) || hasPageLevelBackControl()) {
        if (existing) existing.remove();
        return;
    }

    if (existing) return;

    const backButton = document.createElement('button');
    backButton.type = 'button';
    backButton.className = 'header-back';
    backButton.innerHTML = '<span class="arrow">←</span><span>返回</span>';
    backButton.addEventListener('click', goBackOrFallback);

    headerContainer.insertBefore(backButton, logo);
}

document.addEventListener('DOMContentLoaded', () => {
    ensureHeaderBackButton();
    updateHeaderUser();
});

async function updateHeaderUser() {
    const userInfoEl = document.querySelector('.user-info');
    if (!userInfoEl) return;

    if (auth.isLoggedIn()) {
        try {
            const user = auth.getUser() || await api.user.getMe();
            auth.setUser(user);

            userInfoEl.innerHTML = `
        <a href="/wallet.html" class="wallet-link">
          <span class="balance">💰 ${formatWalletBalance(user.balance)}</span>
        </a>
        <div class="dropdown">
          <img src="${user.icon || '/images/default-avatar.png'}" class="avatar" alt="头像">
          <div class="dropdown-menu">
            <a href="/user.html">个人中心</a>
            <a href="/orders.html">我的订单</a>
            <a href="/wallet.html">我的钱包</a>
            <hr>
            <a href="#" onclick="auth.logout(); return false;">退出登录</a>
          </div>
        </div>
      `;
        } catch (e) {
            console.error('获取用户信息失败', e);
        }
    } else {
        userInfoEl.innerHTML = `
      <button class="btn-login" onclick="location.href='/login.html'">登录</button>
    `;
    }
}

window.auth = auth;
window.updateHeaderUser = updateHeaderUser;
window.goBackOrFallback = goBackOrFallback;
