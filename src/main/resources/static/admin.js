const pageTitles = {
    dashboard: "Dashboard",
    users: "Користувачі",
    groups: "Групи",
    grades: "Статистика",
};

const pageState = {
    dashboard: 1,
    users: 1,
    groups: 1,
};

const pageSizes = {
    dashboard: 5,
    users: 7,
    groups: 8,
};

const searchState = {
    users: "",
    groups: "",
};

const paginationConfigs = {
    dashboard: {
        rowsSelector: "#page-dashboard .activity-row",
        paginationId: "dashboard-pagination",
    },
    users: {
        rowsSelector: "#page-users tbody tr",
        paginationId: "users-pagination",
    },
    groups: {
        rowsSelector: "#page-groups tbody tr",
        paginationId: "groups-pagination",
    },
};

const activityTypeLabels = {
    CONTEST: "Конкурс",
    VOLUNTEERING: "Волонтерство",
    PROJECT: "Проєкт",
    OLYMPIAD: "Олімпіада",
};

const activityBadgeClasses = {
    CONTEST: "badge-purple",
    VOLUNTEERING: "badge-green",
    PROJECT: "badge-blue",
    OLYMPIAD: "badge-orange",
};

let userRoleFilter = "all";
const selectedTeachers = new Map();
const selectedStudents = new Map();

function normalizePageId(id) {
    return id === "activities" ? "grades" : id;
}

function clamp(value, min, max) {
    return Math.max(min, Math.min(max, value));
}

function csrfHeaders(contentType = "application/json") {
    const headers = {};

    if (contentType) {
        headers["Content-Type"] = contentType;
    }

    if (window._csrfHeaderName && window._csrfToken) {
        headers[window._csrfHeaderName] = window._csrfToken;
    }

    return headers;
}

function csrfBody() {
    const paramName = window._csrfParamName || "_csrf";
    const token = window._csrfToken || "";
    return encodeURIComponent(paramName) + "=" + encodeURIComponent(token);
}

function escapeHtml(value) {
    return String(value ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

function setText(id, value) {
    const el = document.getElementById(id);
    if (el) el.textContent = value;
}

function setValue(id, value) {
    const el = document.getElementById(id);
    if (el) el.value = value;
}

function showPage(id, navEl) {
    id = normalizePageId(id);

    document.querySelectorAll(".page").forEach((page) => page.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach((item) => item.classList.remove("active"));

    const page = document.getElementById("page-" + id);
    if (page) page.classList.add("active");
    if (navEl) navEl.classList.add("active");

    const title = document.getElementById("topbar-title");
    if (title) title.textContent = pageTitles[id] || id;

    localStorage.setItem("activePage", id);
    renderPagination(id);
}

function openModal(id) {
    const modal = document.getElementById("modal-" + id);
    if (modal) modal.classList.add("open");
}

function closeModal(id, e) {
    const modal = document.getElementById("modal-" + id);
    if (!modal) return;

    if (!e || e.target === modal) {
        modal.classList.remove("open");
    }
}

function dismissDashboardEvent(btn) {
    const key = btn.dataset.eventKey;
    const row = btn.closest(".activity-row");

    fetch("/admin/dashboard/dismiss", {
        method: "POST",
        headers: csrfHeaders(),
        body: JSON.stringify({ key }),
    }).then(() => {
        if (row) row.remove();

        const list = document.getElementById("dashboard-events-list");
        const empty = document.getElementById("dashboard-empty-state");

        if (list && empty && list.querySelectorAll(".activity-row").length === 0) {
            empty.style.display = "block";
        }
    });
}

function studentAutocomplete(query) {
    const dropdown = document.getElementById("student-dropdown");
    const select = document.getElementById("student-select");

    if (!dropdown || !select) return;

    const q = query.trim().toLowerCase();
    const options = Array.from(select.options).filter((option) => option.value);

    const matches = q
        ? options.filter((option) => option.text.toLowerCase().includes(q))
        : options;

    if (matches.length === 0) {
        dropdown.style.display = "none";
        return;
    }

    dropdown.innerHTML = "";

    matches.forEach((option) => {
        const item = document.createElement("div");
        item.style.cssText = "padding:10px 14px;cursor:pointer;font-size:14px;border-bottom:1px solid #f3f4f6";
        item.textContent = option.text;

        item.addEventListener("mousedown", (e) => {
            e.preventDefault();
            selectStudent(option.value);
        });

        item.addEventListener("mouseover", () => {
            item.style.background = "#f3f4f6";
        });

        item.addEventListener("mouseout", () => {
            item.style.background = "";
        });

        dropdown.appendChild(item);
    });

    dropdown.style.display = "block";
}

function selectStudent(id) {
    const input = document.getElementById("student-search-input");
    const dropdown = document.getElementById("student-dropdown");

    if (input) {
        input.value = "";
        input.placeholder = "Пошук студента...";
        input.blur();
    }

    if (dropdown) {
        dropdown.style.display = "none";
    }

    loadStudentData(id);
}

function getGradeClass(value) {
    const grade = Number(value);

    if (!grade) {
        return "";
    }

    if (grade >= 5) {
        return " high";
    }

    if (grade >= 4) {
        return " mid";
    }

    return " low";
}

function loadStudentData(studentId) {
    const empty = document.getElementById("grades-empty");
    const content = document.getElementById("grades-content");
    const gradeBtn = document.getElementById("add-grade-btn");
    const activityBtn = document.getElementById("add-activity-btn");

    if (!studentId) {
        if (empty) empty.style.display = "block";
        if (content) content.style.display = "none";
        if (gradeBtn) gradeBtn.style.display = "none";
        if (activityBtn) activityBtn.style.display = "none";
        return;
    }

    fetch("/admin/students/" + studentId + "/grades")
        .then((response) => response.json())
        .then((data) => {
            if (empty) empty.style.display = "none";
            if (content) content.style.display = "block";
            if (gradeBtn) gradeBtn.style.display = "inline-flex";
            if (activityBtn) activityBtn.style.display = "inline-flex";

            window._currentGradeStudentId = studentId;

            setValue("grade-student-id-hidden", studentId);
            setValue("grade-current-student-hidden", studentId);

            setText("profile-initials", data.initials || "—");
            setText("profile-name", data.fullName || "—");
            setText("profile-meta", "Логін: " + (data.username || "—") + " · Група: " + (data.groupName || "—"));
            setText("profile-bonus", data.bonusPoints ?? 0);
            setText("profile-sem-avg", data.semAvg || "—");
            setText("profile-year-avg", data.yearAvg || "—");
            setText("profile-total-score", data.totalScore ?? "—");

            renderStudentGrades(data.grades, studentId);
            renderStudentActivities(data.activities);
        })
        .catch(() => {
            if (empty) empty.style.display = "block";
            if (content) content.style.display = "none";
        });
}

function renderStudentGrades(grades, studentId) {
    const body = document.getElementById("grades-table-body");
    const empty = document.getElementById("grades-empty-row");

    if (!body) return;

    body.innerHTML = "";

    if (!grades || grades.length === 0) {
        if (empty) empty.style.display = "block";
        return;
    }

    if (empty) empty.style.display = "none";

    grades.forEach((grade) => {
        const tr = document.createElement("tr");

        tr.innerHTML = `
            <td>${escapeHtml(grade.subject || "—")}</td>
            <td>
    <span class="grade-pill${getGradeClass(grade.firstSemesterGrade)}">
        ${escapeHtml(grade.firstSemesterGrade ?? "—")}
    </span>
</td>
<td>
    <span class="grade-pill${getGradeClass(grade.secondSemesterGrade)}">
        ${escapeHtml(grade.secondSemesterGrade ?? "—")}
    </span>
</td>
<td>
    <span class="grade-avg${getGradeClass(grade.semesterAverage)}">
        ${escapeHtml(grade.semesterAverage ?? "—")}
    </span>
</td>
<td>
    <span class="grade-pill${getGradeClass(grade.yearGrade)}">
        ${escapeHtml(grade.yearGrade ?? "—")}
    </span>
</td>
<td>
    <span class="grade-avg${getGradeClass(grade.finalScore)}">
        ${escapeHtml(grade.finalScore ?? "—")}
    </span>
</td>
            <td>
                <div style="display:flex;gap:6px">
                    <button class="btn btn-icon" type="button"
                        data-grade-id="${escapeHtml(grade.id)}"
                        data-grade-student-id="${escapeHtml(grade.studentId)}"
                        data-grade-subject="${escapeHtml(grade.subject || "")}"
                        data-grade-s1="${escapeHtml(grade.firstSemesterGrade ?? "")}"
                        data-grade-s2="${escapeHtml(grade.secondSemesterGrade ?? "")}"
                        data-grade-year="${escapeHtml(grade.yearGrade ?? "")}"
                        data-grade-final="${escapeHtml(grade.finalScore ?? "")}"
                        onclick="openGradeEditModal(this)">✎</button>
                    <form action="/admin/grades/${encodeURIComponent(grade.id)}/delete?studentId=${encodeURIComponent(studentId)}" method="post" style="margin:0"
                          onsubmit="return confirm('Видалити цю оцінку?')">
                        <input type="hidden" name="${escapeHtml(window._csrfParamName || "_csrf")}" value="${escapeHtml(window._csrfToken || "")}" />
                        <button class="btn-icon-danger" type="submit">✕</button>
                    </form>
                </div>
            </td>
        `;

        body.appendChild(tr);
    });
}

function renderStudentActivities(activities) {
    const body = document.getElementById("activities-table-body");
    const empty = document.getElementById("student-activities-empty");

    if (!body) return;

    body.innerHTML = "";

    if (!activities || activities.length === 0) {
        if (empty) empty.style.display = "block";
        return;
    }

    if (empty) empty.style.display = "none";

    activities.forEach((activity) => {
        const label = activityTypeLabels[activity.type] || activity.type || "—";

        const badgeClass = activityBadgeClasses[activity.type] || "badge-gray";
        const tr = document.createElement("tr");

        tr.innerHTML = `
            <td style="color:var(--text-muted);font-size:12px">${escapeHtml(activity.activityDate || "—")}</td>
            <td><strong>${escapeHtml(activity.title || "—")}</strong></td>
            <td><span class="badge ${badgeClass}">${escapeHtml(label)}</span></td>
            <td><span style="font-weight:700;color:#059669">+${escapeHtml(activity.points ?? 0)}</span></td>
            <td style="color:var(--text-muted)">${escapeHtml(activity.comment || "—")}</td>
            <td>
                <div style="display:flex;gap:6px">
                    <button class="btn btn-icon" type="button"
                        data-activity-id="${escapeHtml(activity.id)}"
                        data-activity-title="${escapeHtml(activity.title || "")}"
                        data-activity-student-id="${escapeHtml(activity.studentId || "")}"
                        data-activity-type="${escapeHtml(activity.type || "")}"
                        data-activity-date="${escapeHtml(activity.activityDate || "")}"
                        data-activity-points="${escapeHtml(activity.points ?? "")}"
                        data-activity-comment="${escapeHtml(activity.comment || "")}"
                        onclick="openActivityEditModal(this)">✎</button>
                    <button class="btn-icon-danger" type="button" onclick="deleteStudentActivity(${Number(activity.id)})">✕</button>
                </div>
            </td>
        `;

        body.appendChild(tr);
    });
}

function initDashboardLogo() {
    const logo = document.getElementById("dashboard-logo");
    if (!logo) return;

    logo.style.cursor = "pointer";
    logo.title = "На головну";

    logo.addEventListener("click", () => {
        showPage("dashboard", document.querySelectorAll(".nav-item")[0]);
    });
}

function initUserFilters() {
    document.querySelectorAll("[data-user-filter]").forEach((tab) => {
        tab.addEventListener("click", () => {
            userRoleFilter = tab.dataset.userFilter || "all";
            pageState.users = 1;
            syncUserFilterButtons();
            renderPagination("users");
        });
    });

    syncUserFilterButtons();

    const input = document.getElementById("users-search");
    if (!input) return;

    input.addEventListener("input", (e) => {
        searchState.users = e.target.value.trim().toLowerCase();
        pageState.users = 1;
        renderPagination("users");
    });
}

function syncUserFilterButtons() {
    document.querySelectorAll("[data-user-filter]").forEach((btn) => {
        btn.classList.toggle("active", (btn.dataset.userFilter || "all") === userRoleFilter);
    });
}

function initSearchInput(inputId, section) {
    const input = document.getElementById(inputId);
    if (!input) return;

    input.addEventListener("input", (e) => {
        searchState[section] = e.target.value.trim().toLowerCase();
        pageState[section] = 1;
        renderPagination(section);
    });
}

function rowMatches(section, row) {
    const text = row.textContent.toLowerCase();

    if (section === "users") {
        const roleText = (row.children[3]?.textContent || "").toLowerCase();
        const role = roleText.includes("вчитель")
            ? "teacher"
            : roleText.includes("адм")
                ? "admin"
                : "student";

        return (userRoleFilter === "all" || userRoleFilter === role) && text.includes(searchState.users);
    }

    if (section === "groups") {
        return text.includes(searchState.groups);
    }

    return true;
}

function getRows(section) {
    const config = paginationConfigs[section];
    if (!config) return [];
    return Array.from(document.querySelectorAll(config.rowsSelector));
}

function buildPageNumbers(totalPages, currentPage) {
    if (totalPages <= 7) {
        return Array.from({ length: totalPages }, (_, i) => i + 1);
    }

    if (currentPage <= 4) {
        return [1, 2, 3, 4, "...", totalPages];
    }

    if (currentPage >= totalPages - 3) {
        return [1, "...", totalPages - 3, totalPages - 2, totalPages - 1, totalPages];
    }

    return [1, "...", currentPage - 1, currentPage, currentPage + 1, "...", totalPages];
}

function makePageButton(label, active, onClick, disabled = false) {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "pag-btn" + (active ? " active" : "");
    btn.textContent = label;

    if (disabled || active) {
        btn.disabled = true;
    } else {
        btn.addEventListener("click", onClick);
    }

    return btn;
}

function makeDots() {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "pag-btn";
    btn.textContent = "…";
    btn.disabled = true;
    return btn;
}

function setPage(section, page) {
    pageState[section] = page;
    renderPagination(section);
}

function renderPagination(section) {
    const config = paginationConfigs[section];
    if (!config) return;

    const rows = getRows(section);
    const visibleRows = rows.filter((row) => rowMatches(section, row));
    const pageSize = pageSizes[section] || 8;
    const totalPages = Math.max(1, Math.ceil(visibleRows.length / pageSize));

    pageState[section] = clamp(pageState[section], 1, totalPages);

    const currentPage = pageState[section];
    const start = (currentPage - 1) * pageSize;
    const end = start + pageSize;

    rows.forEach((row) => row.classList.add("is-hidden"));
    visibleRows.slice(start, end).forEach((row) => row.classList.remove("is-hidden"));

    const container = document.getElementById(config.paginationId);
    if (!container) return;

    const info = container.querySelector(".pag-info");
    if (info) info.remove();

    const buttons = container.querySelector(".pag-btns");
    if (!buttons) return;

    buttons.innerHTML = "";

    if (totalPages <= 1) return;

    buttons.appendChild(
        makePageButton("‹", false, () => setPage(section, currentPage - 1), currentPage === 1)
    );

    buildPageNumbers(totalPages, currentPage).forEach((num) => {
        buttons.appendChild(
            num === "..."
                ? makeDots()
                : makePageButton(String(num), num === currentPage, () => setPage(section, num))
        );
    });

    buttons.appendChild(
        makePageButton("›", false, () => setPage(section, currentPage + 1), currentPage === totalPages)
    );
}

function closeTeachersPopup() {
    const popup = document.getElementById("teachers-popup");
    if (popup) popup.classList.remove("visible");
}

function showTeachers(btn, groupName, teachers) {
    const popup = document.getElementById("teachers-popup");
    const title = document.getElementById("teachers-popup-title");
    const list = document.getElementById("teachers-popup-list");

    if (!popup || !title || !list) return;

    title.textContent = "Додаткові викладачі — " + groupName;
    list.innerHTML = teachers.map((teacher, index) => `<li>${index + 1}. ${escapeHtml(teacher)}</li>`).join("");

    const rect = btn.getBoundingClientRect();

    popup.style.top = rect.bottom + 8 + "px";
    popup.style.left = Math.min(rect.left, window.innerWidth - 230) + "px";
    popup.classList.add("visible");
    popup.style.pointerEvents = "auto";
}

function toggleStudent(id, name, checked) {
    id = Number(id);

    if (!checked) {
        selectedStudents.delete(id);
        renderSelected();
        return;
    }

    fetch("/admin/students/" + id + "/group")
        .then((response) => response.json())
        .then((data) => {
            const currentGroup = data.groupName;
            const thisGroupName = document.getElementById("g-name").value.trim();

            if (currentGroup && currentGroup !== thisGroupName) {
                const confirmed = confirm(`Студент "${name}" вже у групі «${currentGroup}».\nПеренести в нову групу?`);

                if (!confirmed) {
                    document.querySelectorAll("#sr .sr-item input[type=checkbox]").forEach((cb) => {
                        if (Number(cb.dataset.studentId) === id) cb.checked = false;
                    });
                    return;
                }
            }

            selectedStudents.set(id, { id, name });
            renderSelected();
        });
}

function renderSelected() {
    const wrap = document.getElementById("selected-students");
    if (!wrap) return;

    wrap.innerHTML = "";

    selectedStudents.forEach((student) => {
        const chip = document.createElement("div");
        chip.className = "sel-chip";
        chip.innerHTML = `${escapeHtml(student.name)} <button class="sel-chip-rm" type="button" onclick="removeStudent(${student.id})">×</button>`;
        wrap.appendChild(chip);
    });
}

function removeStudent(id) {
    id = Number(id);
    selectedStudents.delete(id);

    document.querySelectorAll("#sr input[type=checkbox]").forEach((cb) => {
        if (Number(cb.dataset.studentId) === id) cb.checked = false;
    });

    renderSelected();
}

function toggleTeacher(id, name, checked) {
    id = Number(id);

    if (checked) {
        selectedTeachers.set(id, { id, name });
    } else {
        selectedTeachers.delete(id);
    }

    renderSelectedTeachers();
    syncTeacherIdsContainer();
}

function renderSelectedTeachers() {
    const container = document.getElementById("selected-teachers");
    if (!container) return;

    container.innerHTML = "";

    selectedTeachers.forEach((teacher) => {
        const chip = document.createElement("span");
        chip.className = "sr-chip";
        chip.style.cssText = "display:inline-flex;align-items:center;gap:4px;background:#f3f0ff;color:#6d28d9;border-radius:6px;padding:2px 8px;font-size:12px;font-weight:600;margin:2px;";
        chip.textContent = teacher.name;

        const removeBtn = document.createElement("button");
        removeBtn.type = "button";
        removeBtn.textContent = "×";
        removeBtn.style.cssText = "background:none;border:none;cursor:pointer;color:#6d28d9;font-size:14px;line-height:1;padding:0 0 0 2px;";

        removeBtn.addEventListener("click", () => {
            selectedTeachers.delete(teacher.id);

            document.querySelectorAll("#tr .sr-item input[type=checkbox]").forEach((cb) => {
                if (Number(cb.dataset.teacherId) === teacher.id) cb.checked = false;
            });

            renderSelectedTeachers();
            syncTeacherIdsContainer();
        });

        chip.appendChild(removeBtn);
        container.appendChild(chip);
    });
}

function syncTeacherIdsContainer() {
    const container = document.getElementById("g-teacherIds-container");
    if (!container) return;

    container.innerHTML = "";

    selectedTeachers.forEach((teacher) => {
        const input = document.createElement("input");
        input.type = "hidden";
        input.name = "teacherIds";
        input.value = teacher.id;
        container.appendChild(input);
    });
}

function searchStudents(q) {
    document.querySelectorAll("#sr .sr-item").forEach((item) => {
        item.style.display = item.textContent.toLowerCase().includes(q.toLowerCase()) ? "" : "none";
    });
}

function searchTeachers(q) {
    document.querySelectorAll("#tr .sr-item").forEach((item) => {
        item.style.display = item.textContent.toLowerCase().includes(q.toLowerCase()) ? "" : "none";
    });
}

function toggleSubjectOtherField(value) {
    const wrap = document.getElementById("new-subject-wrap");
    const input = document.getElementById("new-subject-input");
    const select = document.getElementById("grade-subject-select");

    if (!wrap) return;

    const isOther = value === "__OTHER__";

    wrap.classList.toggle("hidden-field", !isOther);

    if (input) {
        input.required = isOther;
        if (!isOther) input.value = "";
    }

    if (select) {
        select.required = !isOther;
    }
}

function initGradeAutoCalc() {
    const s1 = document.getElementById("g-s1");
    const s2 = document.getElementById("g-s2");
    const year = document.getElementById("g-year");
    const display = document.getElementById("g-final-display");
    const hidden = document.getElementById("g-final-hidden");

    if (!s1 || !s2 || !year || !display || !hidden) return;

    year.readOnly = true;
    year.style.background = "#f3f4f6";
    year.style.cursor = "default";

    const calculate = () => {
        const values = [s1.value, s2.value]
            .map(value => Number(value))
            .filter(value => value >= 1 && value <= 5);

        if (values.length === 0) {
            year.value = "";
            display.value = "—";
            hidden.value = "";
            return;
        }

        const average = values.reduce((sum, value) => sum + value, 0) / values.length;
        const roundedAverage = Math.round(average * 10) / 10;
        const roundedYear = Math.round(average);

        year.value = roundedYear;
        display.value = roundedAverage;
        hidden.value = roundedAverage;
    };

    s1.addEventListener("input", calculate);
    s2.addEventListener("input", calculate);
}

function resetUserModal() {
    const form = document.getElementById("user-form");
    if (!form) return;

    form.action = "/admin/users";

    setValue("user-id-hidden", "");
    setValue("u-lastName", "");
    setValue("u-firstName", "");
    setValue("u-middleName", "");
    setValue("u-username", "");
    setValue("u-password", "");
    setValue("u-email", "");
    setValue("u-role", "STUDENT");
    setValue("u-groupName", "");
    setText("user-modal-title", "👤 Додати користувача");
}

function openUserEditModal(btn) {
    const row = btn.closest("tr");
    const cells = row.querySelectorAll("td");
    const form = document.getElementById("user-form");

    if (!row || !form) return;

    const fullName = (cells[1].querySelector("[style*='font-weight']")?.textContent || cells[1].textContent).trim();
    const username = cells[2].textContent.trim();
    const roleText = cells[3].textContent.trim().replace(/\s+/g, " ");
    const groupName = cells[4].textContent.trim();

    const userId = btn.dataset.userId;
    const parts = fullName.split(" ");
    const roleMap = {
        Студент: "STUDENT",
        Вчитель: "TEACHER",
        Адміністратор: "ADMIN",
    };

    form.action = "/admin/users/" + userId;

    setValue("user-id-hidden", userId);
    setValue("u-lastName", parts[0] || "");
    setValue("u-firstName", parts[1] || "");
    setValue("u-middleName", parts[2] || "");
    setValue("u-username", username);
    setValue("u-password", btn.dataset.password || "");
    setValue("u-email", btn.dataset.email || "");
    setValue("u-role", roleMap[roleText] || "STUDENT");
    setValue("u-groupName", groupName === "—" ? "" : groupName);
    setText("user-modal-title", "✎ Редагувати користувача");

    openModal("add-user");
}

function resetGroupModal() {
    const form = document.getElementById("group-form");
    if (!form) return;

    form.action = "/admin/groups";

    setValue("group-id-hidden", "");
    setValue("g-name", "");
    setValue("g-course", "1-й курс");
    setText("group-modal-title", "👥 Додати групу");

    selectedTeachers.clear();
    selectedStudents.clear();

    document.querySelectorAll("#tr input[type=checkbox]").forEach((cb) => (cb.checked = false));
    document.querySelectorAll("#sr input[type=checkbox]").forEach((cb) => (cb.checked = false));

    renderSelectedTeachers();
    renderSelected();
    syncTeacherIdsContainer();
}

function openGroupEditModal(btn) {
    const form = document.getElementById("group-form");
    if (!form) return;

    form.action = "/admin/groups/" + btn.dataset.groupId;

    setValue("group-id-hidden", btn.dataset.groupId);
    setValue("g-name", btn.dataset.groupName || "");
    setValue("g-course", btn.dataset.groupCourse || "");
    setText("group-modal-title", "✎ Редагувати групу");

    selectedTeachers.clear();
    selectedStudents.clear();

    document.querySelectorAll("#tr input[type=checkbox]").forEach((cb) => (cb.checked = false));
    document.querySelectorAll("#sr input[type=checkbox]").forEach((cb) => (cb.checked = false));

    const teacherNames = (btn.dataset.groupTeacher || "")
        .split(",")
        .map((name) => name.trim())
        .filter(Boolean);

    document.querySelectorAll("#tr .sr-item").forEach((item) => {
        const cb = item.querySelector("input[type=checkbox]");
        const name = item.querySelector("span")?.textContent.trim();

        if (cb && name && teacherNames.includes(name)) {
            const id = Number(cb.dataset.teacherId);
            cb.checked = true;
            selectedTeachers.set(id, { id, name });
        }
    });

    renderSelectedTeachers();
    renderSelected();
    syncTeacherIdsContainer();

    fetch("/admin/groups/" + btn.dataset.groupId + "/students")
        .then((response) => response.json())
        .then((students) => {
            students.forEach((student) => {
                selectedStudents.set(Number(student.id), {
                    id: Number(student.id),
                    name: student.fullName,
                });

                document.querySelectorAll("#sr .sr-item").forEach((item) => {
                    const cb = item.querySelector("input[type=checkbox]");
                    const name = item.querySelector("span")?.textContent.trim();

                    if (cb && name === student.fullName) {
                        cb.checked = true;
                    }
                });
            });

            renderSelected();
        });

    openModal("add-group");
}

function resetActivityModal() {
    const form = document.getElementById("activity-form");
    if (!form) return;

    form.action = "/admin/activities";

    setValue("activity-id-hidden", "");
    setValue("act-title", "");
    setValue("act-studentId", "");
    setValue("activity-type-select", "");
    setValue("act-date", "");
    setValue("act-points", "");
    setValue("act-comment", "");
    setText("activity-modal-title", "⭐ Додати активність");
}

function openAddActivityFromGrades() {
    resetActivityModal();

    if (window._currentGradeStudentId) {
        setValue("act-studentId", window._currentGradeStudentId);
    }

    openModal("add-activity");
}

function deleteStudentActivity(activityId) {
    if (!confirm("Видалити цю активність?")) return;

    fetch("/admin/activities/" + activityId + "/delete", {
        method: "POST",
        headers: csrfHeaders("application/x-www-form-urlencoded"),
        body: csrfBody(),
    }).then(() => {
        if (window._currentGradeStudentId) {
            loadStudentData(window._currentGradeStudentId);
        }
    });
}

function openActivityEditModal(btn) {
    const form = document.getElementById("activity-form");
    if (!form) return;

    form.action = "/admin/activities/" + btn.dataset.activityId;

    setValue("activity-id-hidden", btn.dataset.activityId);
    setValue("act-title", btn.dataset.activityTitle || "");
    setValue("act-studentId", btn.dataset.activityStudentId || "");
    setValue("activity-type-select", btn.dataset.activityType || "");
    setValue("act-date", btn.dataset.activityDate || "");
    setValue("act-points", btn.dataset.activityPoints || "");
    setValue("act-comment", btn.dataset.activityComment || "");
    setText("activity-modal-title", "✎ Редагувати активність");

    openModal("add-activity");
}

function resetGradeModal() {
    const form = document.getElementById("grade-form");
    if (!form) return;

    const studentId = window._currentGradeStudentId || "";
    const subjectSelect = document.getElementById("grade-subject-select");
    const newSubjectWrap = document.getElementById("new-subject-wrap");
    const newSubjectInput = document.getElementById("new-subject-input");

    form.action = "/admin/grades";

    setValue("grade-id-hidden", "");
    setValue("grade-student-id-hidden", studentId);
    setValue("grade-current-student-hidden", studentId);
    setValue("g-s1", "");
    setValue("g-s2", "");
    setValue("g-year", "");
    setValue("g-final-display", "—");
    setValue("g-final-hidden", "");
    setText("grade-modal-title", "📝 Додати оцінку");

    if (subjectSelect) {
        subjectSelect.value = "";
        subjectSelect.required = true;
    }

    if (newSubjectWrap) {
        newSubjectWrap.classList.add("hidden-field");
    }

    if (newSubjectInput) {
        newSubjectInput.value = "";
        newSubjectInput.required = false;
    }
}

function openGradeEditModal(btn) {
    const form = document.getElementById("grade-form");
    if (!form) return;

    const studentId = btn.dataset.gradeStudentId || window._currentGradeStudentId || "";

    form.action = "/admin/grades/" + btn.dataset.gradeId;

    setValue("grade-id-hidden", btn.dataset.gradeId);
    setValue("grade-student-id-hidden", studentId);
    setValue("grade-current-student-hidden", studentId);
    setValue("grade-subject-select", btn.dataset.gradeSubject || "");
    setValue("g-s1", btn.dataset.gradeS1 || "");
    setValue("g-s2", btn.dataset.gradeS2 || "");

    const s1 = document.getElementById("g-s1");
    if (s1) s1.dispatchEvent(new Event("input"));

    setValue("g-final-display", btn.dataset.gradeFinal || "—");
    setValue("g-final-hidden", btn.dataset.gradeFinal || "");
    setText("grade-modal-title", "✎ Редагувати оцінку");

    openModal("add-grade");
}

function initGroupFormSubmit() {
    const groupForm = document.getElementById("group-form");
    if (!groupForm) return;

    groupForm.addEventListener("submit", function (e) {
        e.preventDefault();

        const groupId = document.getElementById("group-id-hidden").value;
        const studentIds = Array.from(selectedStudents.values()).map((student) => student.id);
        const submitForm = () => groupForm.submit();

        if (groupId) {
            fetch("/admin/groups/" + groupId + "/students", {
                method: "POST",
                headers: csrfHeaders(),
                body: JSON.stringify(studentIds),
            }).finally(submitForm);
            return;
        }

        if (studentIds.length > 0) {
            sessionStorage.setItem("pendingGroupStudents", JSON.stringify(studentIds));
        }

        submitForm();
    });
}

function restorePendingGroupStudents() {
    const urlParams = new URLSearchParams(window.location.search);
    const newGroupId = urlParams.get("newGroupId");

    if (!newGroupId) return;

    const pending = sessionStorage.getItem("pendingGroupStudents");
    if (!pending) return;

    sessionStorage.removeItem("pendingGroupStudents");

    fetch("/admin/groups/" + newGroupId + "/students", {
        method: "POST",
        headers: csrfHeaders(),
        body: pending,
    });
}

function restoreSelectedStudent() {
    const urlParams = new URLSearchParams(window.location.search);
    const studentId = urlParams.get("studentId") || String(window.INITIAL_STUDENT || "");

    if (!studentId || studentId === "null") return;

    const select = document.getElementById("student-select");
    const option = select ? Array.from(select.options).find((opt) => opt.value === studentId) : null;

    if (option) {
        const input = document.getElementById("student-search-input");
        if (input) input.value = option.text;
    }

    loadStudentData(studentId);
}

function getInitialPage() {
    const allowedPages = ["dashboard", "users", "groups", "grades"];
    const backendPage = normalizePageId(window.INITIAL_PAGE || "");
    const savedPage = normalizePageId(localStorage.getItem("activePage") || "dashboard");

    if (allowedPages.includes(backendPage)) {
        return backendPage;
    }

    if (allowedPages.includes(savedPage)) {
        return savedPage;
    }

    return "dashboard";
}

function switchGradesBlock(mode) {
    const gradesBlock = document.getElementById("grades-block");
    const activitiesBlock = document.getElementById("activities-block");
    const btnGrades = document.getElementById("btn-show-grades");
    const btnActivities = document.getElementById("btn-show-activities");

    if (!gradesBlock || !activitiesBlock || !btnGrades || !btnActivities) return;

    if (mode === "grades") {
        gradesBlock.style.display = "flex";
        activitiesBlock.style.display = "none";
        btnGrades.style.background = "var(--primary,#6366f1)";
        btnGrades.style.color = "#fff";
        btnActivities.style.background = "transparent";
        btnActivities.style.color = "var(--primary,#6366f1)";
        return;
    }

    gradesBlock.style.display = "none";
    activitiesBlock.style.display = "flex";
    btnActivities.style.background = "var(--primary,#6366f1)";
    btnActivities.style.color = "#fff";
    btnGrades.style.background = "transparent";
    btnGrades.style.color = "var(--primary,#6366f1)";
}

document.addEventListener("click", (e) => {
    if (!e.target.closest(".student-search-wrap")) {
        const studentResults = document.getElementById("sr");
        const teacherResults = document.getElementById("tr");

        if (studentResults) studentResults.classList.remove("show");
        if (teacherResults) teacherResults.classList.remove("show");
    }

    if (!e.target.closest(".student-select-wrap")) {
        const dropdown = document.getElementById("student-dropdown");
        if (dropdown) dropdown.style.display = "none";
    }
});

document.addEventListener("keydown", (e) => {
    if (e.key !== "Escape") return;

    document.querySelectorAll(".modal-backdrop.open").forEach((modal) => modal.classList.remove("open"));
    closeTeachersPopup();
});

document.addEventListener("DOMContentLoaded", () => {
    initDashboardLogo();
    initUserFilters();
    initSearchInput("groups-search", "groups");
    initGradeAutoCalc();
    initGroupFormSubmit();
    restorePendingGroupStudents();
    restoreSelectedStudent();

    const navIndexMap = {
        dashboard: 0,
        users: 1,
        groups: 2,
        grades: 3,
    };

    const pageToOpen = getInitialPage();
    const navEl = document.querySelectorAll(".nav-item")[navIndexMap[pageToOpen] || 0];

    showPage(pageToOpen, navEl);

    ["dashboard", "users", "groups"].forEach((section) => renderPagination(section));

    if (window.INITIAL_MODAL) {
        openModal(window.INITIAL_MODAL);
    }
});