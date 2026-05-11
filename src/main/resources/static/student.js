document.addEventListener("DOMContentLoaded", () => {
    const navItems = document.querySelectorAll(".nav-item");

    function getProfileForm() {
        return document.getElementById("profile-form") || document.querySelector(".form-card");
    }

    function showSection(page) {
        const profileForm = getProfileForm();
        const banner = document.getElementById("bannerBlock");
        const profileHeader = document.querySelector(".profile-header");
        const statsSection = document.getElementById("section-statistics");
        const pageTitle = document.getElementById("main-page-title");

        const isStatistics = page === "statistics";

        if (profileForm) profileForm.style.display = isStatistics ? "none" : "";
        if (banner) banner.style.display = isStatistics ? "none" : "";
        if (profileHeader) profileHeader.style.display = isStatistics ? "none" : "";
        if (statsSection) statsSection.style.display = isStatistics ? "block" : "none";
        if (pageTitle) pageTitle.textContent = isStatistics ? "Статистика" : "Профіль студента";
    }

    function activateNav(page) {
        navItems.forEach((item) => {
            item.classList.toggle("active", item.dataset.page === page);
        });

        showSection(page);
    }

    function setTabButtonState(button, active) {
        if (!button) return;

        const primary = "#6366f1";

        button.classList.toggle("active", active);
        button.style.background = active ? primary : "transparent";
        button.style.color = active ? "#fff" : primary;
    }

    window.switchStatTab = function (tab) {
        const gradesBlock = document.getElementById("stat-grades-block");
        const activitiesBlock = document.getElementById("stat-activities-block");
        const btnGrades = document.getElementById("btn-show-grades");
        const btnActivities = document.getElementById("btn-show-activities");

        const isGrades = tab === "grades";

        if (gradesBlock) gradesBlock.style.display = isGrades ? "block" : "none";
        if (activitiesBlock) activitiesBlock.style.display = isGrades ? "none" : "block";

        setTabButtonState(btnGrades, isGrades);
        setTabButtonState(btnActivities, !isGrades);
    };

    navItems.forEach((item) => {
        item.addEventListener("click", () => {
            activateNav(item.dataset.page || "profile");
        });
    });

    const logo = document.getElementById("dashboard-logo");
    if (logo) {
        logo.addEventListener("click", () => {
            activateNav("profile");
        });
    }

    const changeAvatarBtn = document.getElementById("changeAvatarBtn");
    const avatarFileInput = document.getElementById("avatarFileInput");
    const avatarForm = document.getElementById("avatarForm");

    if (changeAvatarBtn && avatarFileInput && avatarForm) {
        changeAvatarBtn.addEventListener("click", () => {
            avatarFileInput.click();
        });

        avatarFileInput.addEventListener("change", () => {
            if (avatarFileInput.files.length > 0) {
                avatarForm.submit();
            }
        });
    }

    const deleteAvatarBtn = document.getElementById("deleteAvatarBtn");
    const avatarDeleteForm = document.getElementById("avatarDeleteForm");

    if (deleteAvatarBtn && avatarDeleteForm) {
        deleteAvatarBtn.addEventListener("click", () => {
            if (confirm("Видалити аватар?")) {
                avatarDeleteForm.submit();
            }
        });
    }

    const changeBannerBtn = document.getElementById("changeBannerBtn");
    const bannerFileInput = document.getElementById("bannerFileInput");
    const bannerForm = document.getElementById("bannerForm");

    if (changeBannerBtn && bannerFileInput && bannerForm) {
        changeBannerBtn.addEventListener("click", () => {
            bannerFileInput.click();
        });

        bannerFileInput.addEventListener("change", () => {
            if (bannerFileInput.files.length > 0) {
                bannerForm.submit();
            }
        });
    }

    const deleteBannerBtn = document.getElementById("deleteBannerBtn");
    const bannerDeleteForm = document.getElementById("bannerDeleteForm");

    if (deleteBannerBtn && bannerDeleteForm) {
        deleteBannerBtn.addEventListener("click", () => {
            if (confirm("Видалити шапку профілю?")) {
                bannerDeleteForm.submit();
            }
        });
    }

    document.querySelectorAll(".pwd-toggle").forEach((button) => {
        button.addEventListener("click", () => {
            const input = document.getElementById(button.dataset.target);
            const icon = button.querySelector("svg");

            if (!input || !icon) return;

            const showPassword = input.type === "password";

            input.type = showPassword ? "text" : "password";
            button.classList.toggle("active", showPassword);

            icon.innerHTML = showPassword
                ? `
                    <path d="M17.94 17.94A10.94 10.94 0 0112 20c-7 0-11-8-11-8a18.45 18.45 0 015.06-5.94"/>
                    <path d="M9.9 4.24A9.12 9.12 0 0112 4c7 0 11 8 11 8a18.5 18.5 0 01-2.16 3.19"/>
                    <line x1="1" y1="1" x2="23" y2="23"/>
                `
                : `
                    <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                    <circle cx="12" cy="12" r="3"/>
                `;
        });
    });

    activateNav("profile");
    window.switchStatTab("grades");
});