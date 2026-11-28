(() => {
    const header = document.querySelector(".club-header");
    const dialog = document.getElementById("account-menu");
    const trigger = document.getElementById("account-trigger");
    const currentPath = location.pathname.replace(/\/$/, "") || "/";
    let primaryPath = currentPath;
    if (/^\/post(?:\/|$)/.test(currentPath)) primaryPath = "/";
    if (currentPath === "/gear/status" || currentPath === "/gear/history") primaryPath = "/gear";

    header.querySelectorAll(".club-tabs a, .account-section a").forEach(link => {
        const activePath = link.closest(".club-tabs") ? primaryPath : currentPath;
        if (link.pathname === activePath) link.setAttribute("aria-current", "page");
    });

    trigger.onclick = () => dialog.showModal();
    document.getElementById("account-close").onclick = () => dialog.close();

    let startedOutside = false;
    dialog.addEventListener("pointerdown", event => {
        startedOutside = event.target === dialog && isOutside(event);
    });
    dialog.addEventListener("click", event => {
        if (startedOutside && event.target === dialog && isOutside(event)) dialog.close();
        startedOutside = false;
    });
    function isOutside(event) {
        const bounds = dialog.getBoundingClientRect();
        return event.clientX < bounds.left || event.clientX > bounds.right
            || event.clientY < bounds.top || event.clientY > bounds.bottom;
    }

    const logout = document.getElementById("account-logout");
    logout.onclick = async () => {
        logout.disabled = true;
        const status = document.getElementById("account-status");
        status.textContent = "";
        try {
            const response = await fetch("/v2/api/logout", {method: "POST"});
            if (!response.ok) throw new Error(String(response.status));
            location.assign("/");
        } catch {
            status.textContent = "로그아웃하지 못했어요. 다시 시도해 주세요.";
            logout.disabled = false;
        }
    };

    fetch("/v2/api/auth")
        .then(response => {
            if (!response.ok) throw new Error(String(response.status));
            return response.json();
        })
        .then(({data}) => {
            const roles = data.role;
            const admin = roles.includes("ADMIN");
            if (roles.includes("PENDING_USER") && currentPath !== "/sign-up") {
                document.getElementById("loginBtn").href = "/sign-up";
                document.getElementById("loginBtn").textContent = "가입 계속하기";
            }
            if (!(admin || roles.includes("USER"))) return;
            document.getElementById("account-admin").hidden = !admin;
            document.getElementById("loginBtn").hidden = true;
            trigger.hidden = false;
        })
        .catch(error => console.error("계정 메뉴를 불러오지 못했어요.", error));
})();
