// API 基础配置
// 使用 Nginx 反向代理时，API 请求使用相对路径
const API_BASE_URL = '/api';

// 请求封装
async function request(url, options = {}) {
    const data = await requestRaw(url, options);

    // 兼容后端 Result.ok(list, total) 的返回形式：total 在外层
    if (data && data.total !== null && data.total !== undefined) {
        if (Array.isArray(data.data)) {
            return { records: data.data, total: data.total };
        }
        if (data.data && typeof data.data === 'object') {
            return { ...data.data, total: data.total };
        }
        return { records: data.data ? [data.data] : [], total: data.total };
    }

    return data.data;
}

// 请求封装（返回完整 Result：{ success, errorMsg, data, total }）
async function requestRaw(url, options = {}) {
    const token = localStorage.getItem('token');

    const isFormData = (typeof FormData !== 'undefined') && (options.body instanceof FormData);
    const defaultOptions = {
        headers: {
            ...(!isFormData ? { 'Content-Type': 'application/json' } : {}),
            ...(token && { 'Authorization': token })
        }
    };

    const response = await fetch(`${API_BASE_URL}${url}`, {
        ...defaultOptions,
        ...options,
        headers: {
            ...defaultOptions.headers,
            ...options.headers
        }
    });

    const rawText = await response.text();
    const normalizedText = rawText.replace(
        /("([A-Za-z_]*[iI]d|[iI]d)"\s*:\s*)(\d{16,})/g,
        '$1"$3"'
    );
    let data;
    try {
        data = JSON.parse(normalizedText);
    } catch (e) {
        if (rawText.trim().startsWith('<')) {
            throw new Error('接口返回异常，请稍后重试');
        }
        throw new Error('接口响应解析失败');
    }

    if (!data.success) {
        if (data.errorMsg === '未登录') {
            localStorage.removeItem('token');
            window.location.href = '/login.html';
        }
        throw new Error(data.errorMsg || '请求失败');
    }

    return data;
}

// GET 请求
function get(url, params = {}) {
    const queryString = new URLSearchParams(params).toString();
    const fullUrl = queryString ? `${url}?${queryString}` : url;
    return request(fullUrl, { method: 'GET' });
}

// POST 请求
function post(url, data = {}) {
    return request(url, {
        method: 'POST',
        body: JSON.stringify(data)
    });
}

// POST 表单请求
function postForm(url, params = {}) {
    const formData = new URLSearchParams(params).toString();
    return request(url, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded'
        },
        body: formData
    });
}

// POST multipart/form-data（文件上传）
function postMultipart(url, formData, extraHeaders = {}) {
    // 注意：multipart 不要手动设置 Content-Type，让浏览器自动带 boundary
    const token = localStorage.getItem('token');
    return request(url, {
        method: 'POST',
        headers: {
            ...(token && { 'Authorization': token }),
            ...extraHeaders
        },
        body: formData
    });
}

function uuid() {
    if (window.crypto?.randomUUID) return window.crypto.randomUUID();
    return 'idem_' + Date.now() + '_' + Math.random().toString(16).slice(2);
}

// API 接口
const api = {
    // 用户
    user: {
        sendCode: (phone) => postForm('/user/code', { phone }),
        login: (loginForm) => post('/user/login', loginForm),
        logout: () => post('/user/logout'),
        getMe: () => get('/user/me'),
        getInfo: (id) => get(`/user/info/${id}`)
    },

    // 技能分类
    skillCategory: {
        list: () => get('/skill-category/list')
    },

    // 课程
    course: {
        getDetail: (id) => get(`/course/${id}`),
        getContent: (id) => get(`/course/${id}/content`),
        search: (params) => get('/course/search', params),
        getFlashList: (params) => get('/course/flash/list', params),
        getMyCourses: (params) => get('/course/my', params),
        getTalentCourses: (talentId) => get(`/course/list/${talentId}`),
        // ===== 课程学习页兼容（后端未实现章节/进度/笔记，这里使用本地存储 + /course/{id}/content 兜底） =====
        getChapters: async (courseId) => {
            const content = await api.course.getContent(courseId);
            return [
                {
                    title: '课程内容',
                    lessons: [
                        { id: 1, name: '课程内容', type: 'text', duration: 0, content }
                    ]
                }
            ];
        },
        getProgress: async (courseId) => {
            const key = `course_progress_${courseId}`;
            try {
                const v = JSON.parse(localStorage.getItem(key) || '{}');
                return { completedLessons: Array.isArray(v.completedLessons) ? v.completedLessons : [] };
            } catch {
                return { completedLessons: [] };
            }
        },
        completeLesson: async (courseId, lessonId) => {
            const key = `course_progress_${courseId}`;
            const p = await api.course.getProgress(courseId);
            const set = new Set(p.completedLessons || []);
            set.add(Number(lessonId));
            localStorage.setItem(key, JSON.stringify({ completedLessons: Array.from(set) }));
            return true;
        },
        getNotes: async (courseId, lessonId) => {
            const key = `course_notes_${courseId}_${lessonId}`;
            try {
                const v = JSON.parse(localStorage.getItem(key) || '[]');
                return Array.isArray(v) ? v : [];
            } catch {
                return [];
            }
        },
        saveNote: async (courseId, lessonId, content) => {
            const key = `course_notes_${courseId}_${lessonId}`;
            const list = await api.course.getNotes(courseId, lessonId);
            list.unshift({ id: Date.now(), content, createTime: new Date().toISOString() });
            localStorage.setItem(key, JSON.stringify(list.slice(0, 50)));
            return true;
        },
        // 学员评价
        getReviews: async (courseId, current = 1) => {
            const res = await requestRaw(`/course-review/of/course/${courseId}?current=${encodeURIComponent(current)}`, { method: 'GET' });
            return {
                records: Array.isArray(res.data) ? res.data : [],
                total: res.total || 0
            };
        },
        createReview: (payload) => post('/course-review', payload)
    },

    // 评价（兼容 review.html 的调用，后端目前仅支持按订单评价）
    review: {
        create: (payload) => post('/course-review', {
            orderId: payload?.orderId,
            rating: payload?.rating,
            content: payload?.content,
            isAnonymous: payload?.isAnonymous ?? 0
        })
    },

    // 订单
    order: {
        flashBuy: (courseId) => post(`/course-order/flash/${courseId}`),
        buy: (courseId) => post(`/course-order/buy/${courseId}`),
        pay: (orderId, payType = 1) => postForm(`/course-order/pay/${orderId}`, { payType }),
        cancel: (orderId) => post(`/course-order/cancel/${orderId}`),
        refund: (orderId) => post(`/course-order/refund/${orderId}`),
        getMyOrders: (params) => get('/course-order/my', params),
        getDetail: (orderId) => get(`/course-order/${orderId}`),
        getOverview: () => get('/course-order/my/overview')
    },

    // 导师
    talent: {
        getById: (id) => get(`/talent/${id}`),
        getByType: (params) => get('/talent/of/type', params),
        getByName: (params) => get('/talent/of/name', params),
        getRecommend: (params) => get('/talent/recommend', params)
    },

    // 钱包
    wallet: {
        getBalance: () => get('/wallet/balance'),
        recharge: (amount) => postForm('/wallet/recharge', { amount }),
        withdraw: (amount) => postForm('/wallet/withdraw', { amount })
    },

    // 交易流水
    transaction: {
        list: (params) => get('/transaction/list', params),
        summary: () => get('/transaction/summary')
    },

    // 学习心得
    showcase: {
        getHot: (params) => get('/showcase/hot', params),
        my: (params) => get('/showcase/my', params),
        getById: (id) => get(`/showcase/${id}`),
        like: (id) => request(`/showcase/like/${id}`, { method: 'PUT' }),
        create: (data) => post('/showcase', data),
        getFollow: (params) => get('/showcase/of/follow', params)
    },

    // 学习心得评论
    showcaseComments: {
        add: (payload) => post('/showcase-comments', payload),
        ofShowcase: async (showcaseId, current = 1) => {
            const res = await requestRaw(`/showcase-comments/of/showcase/${showcaseId}?current=${encodeURIComponent(current)}`, { method: 'GET' });
            return {
                records: Array.isArray(res.data) ? res.data : [],
                total: res.total || 0
            };
        }
    },

    // 关注
    follow: {
        setFollow: (id, isFollow) => request(`/follow/${id}/${isFollow}`, { method: 'PUT' }),
        isFollow: (id) => get(`/follow/or/not/${id}`),
        common: (id) => get(`/follow/common/${id}`),
        my: () => get('/follow/my')
    },

    // 可预约时段
    timeSlot: {
        available: (talentId, date) => get('/time-slot/available', { talentId, date })
    },

    // 预约
    lessonBooking: {
        create: (payload) => request('/lesson-booking', {
            method: 'POST',
            headers: { 'Idempotency-Key': uuid() },
            body: JSON.stringify(payload)
        }),
        my: () => get('/lesson-booking/my'),
        cancel: (id) => post(`/lesson-booking/${id}/cancel`),
        redeem: (id, redeemCode) => post(`/lesson-booking/${id}/redeem`, { redeemCode }),
        reschedule: (id, newSlotId) => post(`/lesson-booking/${id}/reschedule`, { newSlotId })
    },

    // 文件上传
    upload: {
        blogImage: (file) => {
            const form = new FormData();
            form.append('file', file);
            return postMultipart('/upload/blog', form);
        },
        deleteBlogImage: (name) => get('/upload/blog/delete', { name })
    }
};

// 导出
window.api = api;
window.request = request;
window.requestRaw = requestRaw;
window.get = get;
window.post = post;
window.postForm = postForm;
