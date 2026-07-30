// ========== 全局 AJAX 工具 ==========
// 从 cookie 读取 CSRF token，用于 POST/PUT/DELETE 请求
function getCookie(name) {
    const match = document.cookie.match(new RegExp('(^| )' + name + '=([^;]+)'));
    return match ? decodeURIComponent(match[2]) : '';
}

// ========== 游客 UUID 管理 ==========
// 每位游客在浏览器 LocalStorage 中存储唯一 UUID，用于区分错题集
const GUEST_UUID_KEY = 'feibi_guest_uuid';

function getOrCreateGuestUuid() {
    let uuid = localStorage.getItem(GUEST_UUID_KEY);
    if (!uuid) {
        uuid = generateUuid();
        localStorage.setItem(GUEST_UUID_KEY, uuid);
    }
    return uuid;
}

// 生成 UUID v4（轻量化纯 JS 实现）
function generateUuid() {
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
        const r = Math.random() * 16 | 0;
        return (c === 'x' ? r : (r & 0x3 | 0x8)).toString(16);
    });
}

// 统一 fetch 封装，自动携带 CSRF token 和游客 UUID
async function api(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = options.headers || {};
    const isWrite = ['POST', 'PUT', 'DELETE'].includes(method);
    if (isWrite) {
        const token = getCookie('XSRF-TOKEN');
        if (token) {
            headers['X-XSRF-TOKEN'] = token;
        }
    }
    // 自动携带游客 UUID（除管理员外所有请求）
    const guestUuid = getOrCreateGuestUuid();
    if (guestUuid) {
        headers['X-Guest-UUID'] = guestUuid;
    }
    headers['X-Requested-With'] = 'XMLHttpRequest';
    options.headers = headers;
    options.method = method;
    if (options.body && !(options.body instanceof FormData)) {
        headers['Content-Type'] = 'application/x-www-form-urlencoded';
    }
    const resp = await fetch(url, options);
    return resp.json();
}

// 简单提示
function toast(msg, type) {
    const t = document.createElement('div');
    t.textContent = msg;
    t.style.cssText = 'position:fixed;top:20px;left:50%;transform:translateX(-50%);padding:10px 24px;border-radius:4px;z-index:2000;font-size:14px;' +
        (type === 'error' ? 'background:#e74c3c;color:#fff;' : 'background:#27ae60;color:#fff;');
    document.body.appendChild(t);
    setTimeout(() => t.remove(), 2500);
}

// ========== 刷题逻辑 ==========
let currentQuestionId = null;
let quizMode = 'category';
let quizCategoryId = null;
let answerRevealed = false;   // 是否已显示答案
let pendingWrong = false;     // 是否待加入错题集（点击"不知道"后标记）

function initQuiz(mode, categoryId, firstQuestionId) {
    quizMode = mode;
    quizCategoryId = categoryId;
    currentQuestionId = firstQuestionId;
}

// 加载下一题
async function loadNext(excludeId) {
    let url = '/quiz/api/next?excludeId=' + (excludeId || '');
    if (quizMode === 'wrong') {
        url += '&mode=wrong';
    } else {
        url += '&categoryId=' + quizCategoryId;
    }
    const res = await api(url);
    const q = res.data;
    const box = document.getElementById('questionBox');
    const empty = document.getElementById('emptyTip');
    if (!q) {
        box.style.display = 'none';
        empty.style.display = 'block';
        return;
    }
    currentQuestionId = q.id;
    box.style.display = 'block';
    empty.style.display = 'none';
    document.getElementById('questionTitle').textContent = q.title;
    const img = document.getElementById('questionImage');
    if (img) {
        if (q.imageUrl) {
            img.src = q.imageUrl;
            img.style.display = 'block';
        } else {
            img.style.display = 'none';
        }
    }
    const answerBox = document.getElementById('answerText');
    const answerToggle = document.getElementById('answerToggle');
    if (q.answer) {
        answerBox.textContent = q.answer;
        answerToggle.style.display = 'inline';
        answerBox.style.display = 'none';
        answerToggle.textContent = '查看参考答案';
    } else {
        answerToggle.style.display = 'none';
    }
    resetQuizState();
}

// 点击【知道】
function onKnow() {
    if (!answerRevealed) {
        // 第一次点击：显示答案
        showAnswer();
        answerRevealed = true;
        pendingWrong = false;
        document.querySelector('.btn-know').textContent = '下一题';
        document.querySelector('.btn-unknown').textContent = '下一题（标记不会）';
        return;
    }
    // 答案已显示，点击"下一题"：直接加载下一题
    loadNext(currentQuestionId);
}

// 点击【不知道】：先显示答案，点击"下一题（标记不会）"时加入错题集
async function onUnknown() {
    if (!answerRevealed) {
        // 第一次点击：显示答案
        showAnswer();
        answerRevealed = true;
        pendingWrong = true;
        document.querySelector('.btn-know').textContent = '下一题';
        document.querySelector('.btn-unknown').textContent = '下一题（标记不会）';
        return;
    }
    // 答案已显示，点击"下一题（标记不会）"：加入错题集后加载下一题
    if (currentQuestionId) {
        try {
            await api('/wrong-book/add?questionId=' + currentQuestionId, { method: 'POST' });
        } catch (e) {
            toast('加入错题集失败', 'error');
        }
    }
    loadNext(currentQuestionId);
}

function showAnswer() {
    const answerBox = document.getElementById('answerText');
    const answerToggle = document.getElementById('answerToggle');
    if (answerBox && answerBox.textContent) {
        answerBox.style.display = 'block';
        if (answerToggle) {
            answerToggle.textContent = '隐藏参考答案';
        }
    }
}

function resetQuizState() {
    answerRevealed = false;
    pendingWrong = false;
    const knowBtn = document.querySelector('.btn-know');
    const unknownBtn = document.querySelector('.btn-unknown');
    if (knowBtn) knowBtn.textContent = '知道';
    if (unknownBtn) unknownBtn.textContent = '不知道';
}

function toggleAnswer() {
    const box = document.getElementById('answerText');
    const toggle = document.getElementById('answerToggle');
    if (box.style.display === 'none') {
        box.style.display = 'block';
        toggle.textContent = '隐藏参考答案';
    } else {
        box.style.display = 'none';
        toggle.textContent = '查看参考答案';
    }
}

// ========== 错题集移除 ==========
async function removeWrong(questionId, el) {
    if (!confirm('确定从错题集中移除吗？')) return;
    const res = await api('/wrong-book/remove?questionId=' + questionId, { method: 'POST' });
    if (res.code === 200) {
        el.closest('.wrong-item').remove();
        toast('已移除');
        updateWrongCount();
    } else {
        toast(res.message || '移除失败', 'error');
    }
}

async function clearWrong() {
    if (!confirm('确定清空全部错题吗？此操作不可恢复')) return;
    const res = await api('/wrong-book/clear', { method: 'POST' });
    if (res.code === 200) {
        document.getElementById('wrongList').innerHTML = '<div class="empty-tip">错题集为空</div>';
        toast('已清空');
        updateWrongCount();
    }
}

function updateWrongCount() {
    const el = document.getElementById('wrongCountBadge');
    if (el) {
        let n = parseInt(el.textContent || '0', 10);
        el.textContent = Math.max(0, n - 1);
    }
}

// ========== 题目管理 ==========
async function loadQuestions(page) {
    page = page || 1;
    const categoryId = document.getElementById('filterCategory')?.value || '';
    const keyword = document.getElementById('filterKeyword')?.value || '';
    let url = '/api/admin/questions?page=' + page + '&size=10';
    if (categoryId) url += '&categoryId=' + categoryId;
    if (keyword) url += '&keyword=' + encodeURIComponent(keyword);
    const res = await api(url);
    if (res.code !== 200) {
        toast(res.message || '加载失败', 'error');
        return;
    }
    renderQuestionTable(res.data.records, res.data.current, res.data.pages, res.data.total);
}

function renderQuestionTable(records, current, pages, total) {
    const tbody = document.getElementById('questionTbody');
    if (!records || records.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" class="empty-tip">暂无题目</td></tr>';
        renderPagination(0, 0, 0);
        return;
    }
    tbody.innerHTML = records.map(q => {
        const title = escapeHtml(q.title);
        const answer = q.answer ? escapeHtml(q.answer.substring(0, 40)) + (q.answer.length > 40 ? '...' : '') : '-';
        return '<tr>' +
            '<td>' + q.id + '</td>' +
            '<td>' + q.categoryId + '</td>' +
            '<td>' + title + '</td>' +
            '<td>' + answer + '</td>' +
            '<td>' +
                '<button class="btn btn-sm btn-warning" onclick="editQuestion(' + q.id + ')">编辑</button> ' +
                '<button class="btn btn-sm btn-danger" onclick="deleteQuestion(' + q.id + ')">删除</button>' +
            '</td>' +
            '</tr>';
    }).join('');
    renderPagination(current, pages, total);
}

function renderPagination(current, pages, total) {
    const box = document.getElementById('pagination');
    if (!box) return;
    if (pages <= 1) {
        box.innerHTML = '<span class="page-info">共 ' + total + ' 条</span>';
        return;
    }
    let html = '<button ' + (current <= 1 ? 'disabled' : '') + ' onclick="loadQuestions(' + (current - 1) + ')">上一页</button>';
    html += '<span class="page-info">第 ' + current + '/' + pages + ' 页</span>';
    html += '<button ' + (current >= pages ? 'disabled' : '') + ' onclick="loadQuestions(' + (current + 1) + ')">下一页</button>';
    box.innerHTML = html;
}

async function editQuestion(id) {
    const res = await api('/api/admin/questions/' + id);
    if (res.code !== 200) {
        toast(res.message || '加载失败', 'error');
        return;
    }
    const q = res.data;
    openQuestionModal(q);
}

async function deleteQuestion(id) {
    if (!confirm('确定删除该题目吗？')) return;
    const res = await api('/api/admin/questions/' + id, { method: 'DELETE' });
    if (res.code === 200) {
        toast('已删除');
        loadQuestions(1);
    } else {
        toast(res.message || '删除失败', 'error');
    }
}

function openQuestionModal(q) {
    document.getElementById('qModal').classList.add('show');
    document.getElementById('qId').value = q ? q.id : '';
    document.getElementById('qCategoryId').value = q ? q.categoryId : '';
    document.getElementById('qTitle').value = q ? q.title : '';
    document.getElementById('qAnswer').value = q ? q.answer : '';
    document.getElementById('qImageUrl').value = q ? q.imageUrl : '';
}

function closeQuestionModal() {
    document.getElementById('qModal').classList.remove('show');
}

async function submitQuestion() {
    const id = document.getElementById('qId').value;
    const body = 'categoryId=' + encodeURIComponent(document.getElementById('qCategoryId').value) +
        '&title=' + encodeURIComponent(document.getElementById('qTitle').value) +
        '&answer=' + encodeURIComponent(document.getElementById('qAnswer').value) +
        '&imageUrl=' + encodeURIComponent(document.getElementById('qImageUrl').value);
    const method = id ? 'PUT' : 'POST';
    let url = '/api/admin/questions';
    if (id) body + '&id=' + id;
    const finalBody = id ? body + '&id=' + id : body;
    const res = await api(url, { method: method, body: finalBody });
    if (res.code === 200) {
        toast(id ? '更新成功' : '新增成功');
        closeQuestionModal();
        loadQuestions(1);
    } else {
        toast(res.message || '保存失败', 'error');
    }
}

// ========== 分类管理 ==========
async function loadCategoryTree() {
    const res = await api('/api/admin/categories');
    if (res.code !== 200) return;
    renderCategoryTree(res.data);
    // 填充题目管理的分类下拉
    const select = document.getElementById('qCategoryId');
    const filterSel = document.getElementById('filterCategory');
    if (select) {
        select.innerHTML = '<option value="">请选择分类</option>' + flatten(res.data).map(c =>
            '<option value="' + c.id + '">' + escapeHtml(c.indent + c.name) + '</option>').join('');
    }
    if (filterSel) {
        filterSel.innerHTML = '<option value="">全部分类</option>' + flatten(res.data).map(c =>
            '<option value="' + c.id + '">' + escapeHtml(c.indent + c.name) + '</option>').join('');
    }
}

function flatten(tree, depth) {
    depth = depth || 0;
    let list = [];
    tree.forEach(n => {
        list.push({ id: n.id, name: n.name, indent: depth > 0 ? '├ '.repeat(depth) : '' });
        if (n.children && n.children.length) {
            list = list.concat(flatten(n.children, depth + 1));
        }
    });
    return list;
}

function renderCategoryTree(tree) {
    const box = document.getElementById('categoryTree');
    if (!box) return;
    box.innerHTML = renderCategoryNodes(tree, 0);
}

function renderCategoryNodes(nodes, depth) {
    if (!nodes || !nodes.length) return '';
    return nodes.map(n => {
        return '<div class="wrong-item">' +
            '<span class="title">' + (depth > 0 ? '└ ' : '') + escapeHtml(n.name) +
            ' <small style="color:#95a5a6">(' + (n.questionCount || 0) + '题)</small></span>' +
            '<div>' +
                '<button class="btn btn-sm btn-warning" data-cat-id="' + n.id + '" data-cat-name="' + escapeAttr(n.name) + '" data-cat-parent="' + (n.parentId || 0) + '" data-cat-sort="' + (n.sort || 0) + '">编辑</button> ' +
                '<button class="btn btn-sm btn-danger" data-cat-id="' + n.id + '">删除</button>' +
            '</div>' +
        '</div>' + renderCategoryNodes(n.children, depth + 1);
    }).join('');
}

// 分类操作事件绑定（代替内联 onclick，防止 XSS）
document.addEventListener('DOMContentLoaded', function() {
    document.addEventListener('click', function(e) {
        const target = e.target;
        // 编辑按钮
        if (target.classList.contains('btn-warning') && target.dataset.catId) {
            editCategory(
                parseInt(target.dataset.catId),
                target.dataset.catName,
                parseInt(target.dataset.catParent || '0'),
                parseInt(target.dataset.catSort || '0')
            );
        }
        // 删除按钮
        if (target.classList.contains('btn-danger') && target.dataset.catId) {
            deleteCategory(parseInt(target.dataset.catId));
        }
    });
});

function openCategoryModal() {
    document.getElementById('cModal').classList.add('show');
    document.getElementById('cId').value = '';
    document.getElementById('cName').value = '';
    document.getElementById('cParentId').value = '0';
    document.getElementById('cSort').value = '0';
}

function editCategory(id, name, parentId, sort) {
    document.getElementById('cModal').classList.add('show');
    document.getElementById('cId').value = id;
    document.getElementById('cName').value = name;
    document.getElementById('cParentId').value = parentId;
    document.getElementById('cSort').value = sort;
}

function closeCategoryModal() {
    document.getElementById('cModal').classList.remove('show');
}

async function submitCategory() {
    const id = document.getElementById('cId').value;
    const body = 'name=' + encodeURIComponent(document.getElementById('cName').value) +
        '&parentId=' + encodeURIComponent(document.getElementById('cParentId').value) +
        '&sort=' + encodeURIComponent(document.getElementById('cSort').value) +
        (id ? '&id=' + id : '');
    const method = id ? 'PUT' : 'POST';
    const res = await api('/api/admin/categories', { method: method, body: body });
    if (res.code === 200) {
        toast(id ? '更新成功' : '新增成功');
        closeCategoryModal();
        loadCategoryTree();
    } else {
        toast(res.message || '保存失败', 'error');
    }
}

async function deleteCategory(id) {
    if (!confirm('确定删除该分类吗？有子分类或题目时无法删除')) return;
    const res = await api('/api/admin/categories/' + id, { method: 'DELETE' });
    if (res.code === 200) {
        toast('已删除');
        loadCategoryTree();
    } else {
        toast(res.message || '删除失败', 'error');
    }
}

// ========== 文件上传 / AI 生成 ==========
async function uploadFile(endpoint, fileInputId, resultHandler) {
    const fileInput = document.getElementById(fileInputId);
    if (!fileInput.files || !fileInput.files[0]) {
        toast('请先选择文件', 'error');
        return;
    }
    const formData = new FormData();
    formData.append('file', fileInput.files[0]);
    const token = getCookie('XSRF-TOKEN');
    const guestUuid = getOrCreateGuestUuid();
    const headers = { 'X-XSRF-TOKEN': token, 'X-Requested-With': 'XMLHttpRequest' };
    if (guestUuid) headers['X-Guest-UUID'] = guestUuid;
    const resp = await fetch(endpoint, {
        method: 'POST',
        headers: headers,
        body: formData
    });
    return resp.json();
}

async function doImageUpload() {
    const res = await uploadFile('/api/admin/upload/image', 'imageFile', null);
    const box = document.getElementById('imageResult');
    if (res.code === 200) {
        box.innerHTML = '<img src="' + escapeHtml(res.data.url) + '">' +
            '<div class="url-box">图片地址：<a href="' + escapeHtml(res.data.url) + '" target="_blank">' + escapeHtml(res.data.url) + '</a></div>';
        toast('上传成功');
    } else {
        toast(res.message || '上传失败', 'error');
    }
}

async function doAiGenerate() {
    const fileInput = document.getElementById('aiFile');
    if (!fileInput.files || !fileInput.files[0]) {
        toast('请选择 txt 或 md 文件', 'error');
        return;
    }
    const btn = document.getElementById('generateBtn');
    btn.disabled = true;
    btn.textContent = '生成中，请稍候...';
    const box = document.getElementById('aiResult');
    box.innerHTML = '<div class="alert alert-info">正在调用 AI 分析文件并生成题目，预计 10-30 秒...</div>';
    try {
        const res = await uploadFile('/api/admin/ai-generate/generate', 'aiFile', null);
        if (res.code === 200) {
            const d = res.data;
            box.innerHTML = '<div class="alert alert-success">' + escapeHtml(d.message) + '</div>' +
                '<div class="card-title">生成题目预览</div>' +
                (d.questions || []).map((q, i) =>
                    '<div class="wrong-item"><span class="title">' + (i + 1) + '. [' + escapeHtml(q.category || '') + '] ' +
                    escapeHtml(q.title) + '</span></div>').join('');
        } else {
            box.innerHTML = '<div class="alert alert-danger">' + escapeHtml(res.message || '生成失败') + '</div>';
        }
    } catch (e) {
        box.innerHTML = '<div class="alert alert-danger">网络异常，请重试</div>';
    } finally {
        btn.disabled = false;
        btn.textContent = '开始生成题目';
    }
}

// ========== HTML 转义，防止 XSS ==========
function escapeHtml(str) {
    if (str == null) return '';
    return String(str).replace(/[&<>"']/g, c => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
}
function escapeAttr(str) {
    return escapeHtml(str).replace(/'/g, '&#39;');
}
