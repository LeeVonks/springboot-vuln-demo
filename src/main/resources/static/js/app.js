(() => {
  "use strict";

  const SESSION_KEY = "koneksi_reader_session";

  const state = {
    users: [],
    docs: [],
    dispatches: []
  };

  function val(obj, key) {
    if (!obj || typeof obj !== "object") return "";
    if (obj[key] !== undefined && obj[key] !== null) return obj[key];
    const upper = key.toUpperCase();
    if (obj[upper] !== undefined && obj[upper] !== null) return obj[upper];
    const lower = key.toLowerCase();
    if (obj[lower] !== undefined && obj[lower] !== null) return obj[lower];
    return "";
  }

  function escapeHtml(value) {
    return String(value ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function showSection(sectionName) {
    const valid = ["beranda", "penulis", "arsip", "lab"];
    const target = valid.includes(sectionName) ? sectionName : "beranda";

    document.querySelectorAll(".page-section").forEach((el) => {
      el.classList.toggle("hidden", el.id !== `section-${target}`);
    });

    document.querySelectorAll(".nav-link[data-nav]").forEach((link) => {
      link.classList.toggle("active", link.getAttribute("data-nav") === target);
    });
  }

  function syncSectionFromHash() {
    const hash = window.location.hash.replace(/^#/, "");
    showSection(hash || "beranda");
  }

  async function loadHealth() {
    const statusEl = document.getElementById("statusSummary");
    try {
      const res = await fetch("/api/health");
      if (!res.ok) throw new Error("offline");
      const data = await res.json();
      statusEl.textContent = data.status === "ok"
        ? "Status Jaringan: Normal"
        : "Status Jaringan: Terbatas";
    } catch {
      statusEl.textContent = "Status Jaringan: Offline";
    }
  }

  function renderUsersTable(rows) {
    const tbody = document.getElementById("directoryTableBody");
    if (!Array.isArray(rows) || rows.length === 0) {
      tbody.innerHTML = `<tr><td colspan="4" class="mono-meta">Tidak ada penulis yang cocok dengan pencarian.</td></tr>`;
      return;
    }

    tbody.innerHTML = rows
      .map((u) => {
        const username = val(u, "username");
        const fullName = val(u, "full_name") || username;
        const email = val(u, "email");
        const dept = val(u, "department") || "Redaksi";
        const role = String(val(u, "role") || "KONTRIBUTOR").toUpperCase();

        return `
          <tr>
            <td>
              <div class="author-name">${escapeHtml(fullName)}</div>
              <div class="mono-meta">@${escapeHtml(username)}</div>
            </td>
            <td>${escapeHtml(dept)}</td>
            <td class="mono-meta">${escapeHtml(email)}</td>
            <td><span class="role-tag">${escapeHtml(role)}</span></td>
          </tr>
        `;
      })
      .join("");
  }

  async function loadAllUsers() {
    const errBox = document.getElementById("directoryError");
    errBox.classList.add("hidden");
    try {
      const res = await fetch("/api/users");
      const rows = await res.json();
      state.users = Array.isArray(rows) ? rows : [];
      renderUsersTable(state.users);
    } catch (err) {
      errBox.textContent = `Gagal memuat direktori: ${err.message}`;
      errBox.classList.remove("hidden");
    }
  }

  async function searchUsers(username) {
    const errBox = document.getElementById("directoryError");
    errBox.classList.add("hidden");
    if (!username.trim()) {
      await loadAllUsers();
      return;
    }
    try {
      const res = await fetch(`/api/users/search?username=${encodeURIComponent(username)}`);
      const data = await res.json();
      if (!res.ok) {
        errBox.textContent = data.error || "Pencarian gagal dijalankan";
        errBox.classList.remove("hidden");
        renderUsersTable([]);
        return;
      }
      renderUsersTable(data);
    } catch (err) {
      errBox.textContent = err.message;
      errBox.classList.remove("hidden");
    }
  }

  function renderFrontArchiveIndex(files) {
    const listEl = document.getElementById("frontArchiveIndex");
    if (!Array.isArray(files) || files.length === 0) {
      listEl.innerHTML = `<li class="brief-index-item mono-meta">Belum ada dokumen arsip.</li>`;
      return;
    }

    listEl.innerHTML = files
      .map((name, idx) => {
        const num = String(idx + 1).padStart(2, "0");
        return `
          <li class="brief-index-item">
            <button type="button" class="brief-index-btn" data-open-doc-nav="${escapeHtml(name)}">
              <span class="mono-meta" style="margin-right:8px;">${num}.</span>${escapeHtml(name)}
            </button>
            <span class="mono-meta">TXT</span>
          </li>
        `;
      })
      .join("");
  }

  async function loadDocsList() {
    const listEl = document.getElementById("docsFileList");
    try {
      const res = await fetch("/api/files/list");
      const files = await res.json();
      state.docs = Array.isArray(files) ? files : [];
      renderFrontArchiveIndex(state.docs);

      if (state.docs.length === 0) {
        listEl.innerHTML = `<div class="mono-meta">Tidak ada berkas di docs/</div>`;
        return;
      }

      listEl.innerHTML = state.docs
        .map((name, idx) => {
          const num = String(idx + 1).padStart(2, "0");
          return `<button type="button" class="archive-item-btn" data-doc="${escapeHtml(name)}"><span>${num}</span><span>${escapeHtml(name)}</span></button>`;
        })
        .join("");

      listEl.querySelectorAll(".archive-item-btn").forEach((btn) => {
        btn.addEventListener("click", () => {
          openDocument(btn.getAttribute("data-doc"));
        });
      });

      const initialDoc = state.docs.includes("laporan-latensi-nusantara-2026.txt")
        ? "laporan-latensi-nusantara-2026.txt"
        : state.docs[0];
      await openDocument(initialDoc);
    } catch {
      listEl.innerHTML = `<div class="mono-meta">Gagal membaca daftar berkas.</div>`;
    }
  }

  async function openDocument(name) {
    const titleEl = document.getElementById("activeDocTitle");
    const viewerEl = document.getElementById("docViewer");
    const inputEl = document.getElementById("customDocInput");
    titleEl.textContent = `ARSIP · ${name}`;
    inputEl.value = name;

    document.querySelectorAll(".archive-item-btn").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-doc") === name);
    });

    viewerEl.textContent = "Memuat dokumen...";
    try {
      const res = await fetch(`/api/files/read?name=${encodeURIComponent(name)}`);
      viewerEl.textContent = await res.text();
    } catch (err) {
      viewerEl.textContent = `Gagal membaca berkas: ${err.message}`;
    }
  }

  function renderDispatches(items) {
    const feed = document.getElementById("dispatchesFeed");
    if (!Array.isArray(items) || items.length === 0) {
      feed.innerHTML = `<div class="mono-meta">Belum ada surat pembaca atau catatan redaksi.</div>`;
      return;
    }

    feed.innerHTML = "";
    items.forEach((item) => {
      const article = document.createElement("article");
      article.className = "dispatch-item";

      const title = document.createElement("h3");
      title.className = "dispatch-title";
      title.textContent = val(item, "title");

      const meta = document.createElement("div");
      meta.className = "dispatch-meta";
      meta.textContent = `${val(item, "author")} · ${val(item, "created_at")}`;

      const body = document.createElement("div");
      body.className = "dispatch-body";
      // Intentional Stored XSS sink: renders announcement body as raw HTML
      body.innerHTML = val(item, "body");

      article.appendChild(title);
      article.appendChild(meta);
      article.appendChild(body);
      feed.appendChild(article);
    });
  }

  async function loadDispatches() {
    try {
      const res = await fetch("/api/announcements");
      const items = await res.json();
      state.dispatches = Array.isArray(items) ? items : [];
      renderDispatches(state.dispatches);
    } catch {
      document.getElementById("dispatchesFeed").innerHTML =
        `<div class="mono-meta">Gagal memuat catatan redaksi.</div>`;
    }
  }

  async function runPing(host) {
    const outputEl = document.getElementById("pingOutput");
    const submitBtn = document.getElementById("pingSubmitBtn");
    outputEl.textContent = `$ ping -c 1 ${host}\nMenjalankan pemeriksaan jaringan...`;
    submitBtn.disabled = true;
    try {
      const res = await fetch(`/api/tools/ping?host=${encodeURIComponent(host)}`);
      const text = await res.text();
      outputEl.textContent = text || "(Perintah selesai tanpa output)";
    } catch (err) {
      outputEl.textContent = `Permintaan gagal: ${err.message}`;
    } finally {
      submitBtn.disabled = false;
    }
  }

  function renderSessionUI() {
    const raw = sessionStorage.getItem(SESSION_KEY);
    const signInBtn = document.getElementById("openSignInBtn");
    const sessionBar = document.getElementById("readerSessionBar");
    if (!raw) {
      signInBtn.classList.remove("hidden");
      sessionBar.classList.add("hidden");
      return;
    }
    try {
      const user = JSON.parse(raw);
      const displayName = val(user, "full_name") || val(user, "username") || "Pembaca";
      document.getElementById("readerSessionName").textContent =
        `${displayName} (${val(user, "role") || "PEMBACA"})`;
      signInBtn.classList.add("hidden");
      sessionBar.classList.remove("hidden");
    } catch {
      sessionStorage.removeItem(SESSION_KEY);
      signInBtn.classList.remove("hidden");
      sessionBar.classList.add("hidden");
    }
  }

  function openModal(id) {
    document.getElementById(id)?.classList.remove("hidden");
  }

  function closeModal(id) {
    document.getElementById(id)?.classList.add("hidden");
  }

  function toggleAuditDrawer() {
    const drawer = document.getElementById("auditDrawer");
    if (!drawer) return;
    drawer.classList.toggle("hidden");
  }

  window.openAuditDrawer = () => openModal("auditDrawer");

  function isEditableTarget(el) {
    if (!el) return false;
    const tag = el.tagName;
    return tag === "INPUT" || tag === "TEXTAREA" || tag === "SELECT" || el.isContentEditable;
  }

  function bindEvents() {
    window.addEventListener("hashchange", syncSectionFromHash);

    document.addEventListener("click", (e) => {
      const navTrigger = e.target.closest("[data-nav]");
      if (navTrigger) {
        const target = navTrigger.getAttribute("data-nav");
        if (target) {
          e.preventDefault();
          window.location.hash = target;
          showSection(target);
        }
      }

      const docNavTrigger = e.target.closest("[data-open-doc-nav]");
      if (docNavTrigger) {
        const docName = docNavTrigger.getAttribute("data-open-doc-nav");
        if (docName) {
          e.preventDefault();
          window.location.hash = "arsip";
          showSection("arsip");
          openDocument(docName);
        }
      }

      const leadDocTrigger = e.target.closest("[data-open-doc]");
      if (leadDocTrigger) {
        const docName = leadDocTrigger.getAttribute("data-open-doc");
        if (docName) openDocument(docName);
      }
    });

    document.getElementById("directorySearchForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      await searchUsers(document.getElementById("directorySearchInput").value);
    });

    document.getElementById("showAllUsersBtn").addEventListener("click", async () => {
      document.getElementById("directorySearchInput").value = "";
      await loadAllUsers();
    });

    document.getElementById("customDocForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const name = document.getElementById("customDocInput").value.trim();
      if (name) await openDocument(name);
    });

    document.getElementById("pingForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const host = document.getElementById("pingHostInput").value.trim();
      if (host) await runPing(host);
    });

    document.querySelectorAll(".ping-chip").forEach((chip) => {
      chip.addEventListener("click", () => {
        const host = chip.getAttribute("data-host");
        document.getElementById("pingHostInput").value = host;
        runPing(host);
      });
    });

    document.getElementById("copyPingOutputBtn").addEventListener("click", async () => {
      const text = document.getElementById("pingOutput").textContent;
      try {
        await navigator.clipboard.writeText(text);
      } catch {
        // Ignore clipboard denial on non-secure origins
      }
    });

    const dispForm = document.getElementById("dispatchForm");
    document.getElementById("togglePostDispatchBtn").addEventListener("click", () => {
      dispForm.classList.toggle("hidden");
    });
    document.getElementById("cancelDispBtn").addEventListener("click", () => {
      dispForm.classList.add("hidden");
    });

    dispForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const errBox = document.getElementById("dispError");
      errBox.classList.add("hidden");
      const title = document.getElementById("dispTitle").value.trim();
      const author = document.getElementById("dispAuthor").value.trim();
      const body = document.getElementById("dispBody").value;

      try {
        const res = await fetch("/api/announcements", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ title, author, body })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || "Gagal menyimpan catatan");
        dispForm.reset();
        dispForm.classList.add("hidden");
        await loadDispatches();
      } catch (err) {
        errBox.textContent = err.message;
        errBox.classList.remove("hidden");
      }
    });

    document.getElementById("openSignInBtn").addEventListener("click", () => {
      document.getElementById("loginAlert").classList.add("hidden");
      openModal("signInModal");
    });

    document.getElementById("signOutBtn").addEventListener("click", () => {
      sessionStorage.removeItem(SESSION_KEY);
      renderSessionUI();
    });

    document.getElementById("signInForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const alertEl = document.getElementById("loginAlert");
      alertEl.classList.add("hidden");
      const username = document.getElementById("loginUsername").value;
      const password = document.getElementById("loginPassword").value;

      try {
        const res = await fetch("/api/auth/login", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ username, password })
        });
        const data = await res.json();
        if (!res.ok || !data.authenticated) {
          throw new Error(data.error || "Nama pengguna atau kata sandi tidak sesuai");
        }
        sessionStorage.setItem(SESSION_KEY, JSON.stringify(data.user));
        renderSessionUI();
        closeModal("signInModal");
        e.target.reset();
      } catch (err) {
        alertEl.textContent = err.message;
        alertEl.classList.remove("hidden");
      }
    });

    document.querySelectorAll(".close-modal-btn").forEach((btn) => {
      btn.addEventListener("click", () => closeModal(btn.getAttribute("data-close")));
    });

    document.querySelectorAll(".modal-backdrop").forEach((backdrop) => {
      backdrop.addEventListener("click", (e) => {
        if (e.target === backdrop) backdrop.classList.add("hidden");
      });
    });

    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        closeModal("signInModal");
        closeModal("auditDrawer");
        return;
      }

      if (e.ctrlKey && e.shiftKey && e.key.toLowerCase() === "l") {
        e.preventDefault();
        toggleAuditDrawer();
        return;
      }

      if (e.key === "?" && !isEditableTarget(document.activeElement)) {
        e.preventDefault();
        toggleAuditDrawer();
      }
    });

    document.querySelectorAll(".try-lab-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        const lab = btn.getAttribute("data-lab");
        closeModal("auditDrawer");
        if (lab === "sqli-search") {
          window.location.hash = "penulis";
          showSection("penulis");
          document.getElementById("directorySearchInput").value = "' OR '1'='1";
        } else if (lab === "sqli-login") {
          document.getElementById("loginUsername").value = "admin' OR '1'='1' --";
          document.getElementById("loginPassword").value = "anything";
          openModal("signInModal");
        } else if (lab === "cmdi") {
          window.location.hash = "lab";
          showSection("lab");
          document.getElementById("pingHostInput").value = "127.0.0.1; id";
        } else if (lab === "path") {
          window.location.hash = "arsip";
          showSection("arsip");
          document.getElementById("customDocInput").value = "../pom.xml";
        } else if (lab === "stored-xss") {
          window.location.hash = "beranda";
          showSection("beranda");
          dispForm.classList.remove("hidden");
          document.getElementById("dispTitle").value = "Catatan Pembaca";
          document.getElementById("dispBody").value = "<img src=x onerror=alert('Stored-XSS')>";
        }
      });
    });
  }

  document.addEventListener("DOMContentLoaded", async () => {
    bindEvents();
    syncSectionFromHash();
    renderSessionUI();
    await Promise.all([
      loadHealth(),
      loadAllUsers(),
      loadDocsList(),
      loadDispatches()
    ]);
  });
})();
