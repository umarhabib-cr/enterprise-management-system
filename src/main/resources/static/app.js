const API = "/api/v1";
const state = { token: sessionStorage.getItem("ems_token"), page: 0, size: 8, search: "", status: "" };
const $ = (id) => document.getElementById(id);
const loginScreen = $("login-screen");
const appShell = $("app-shell");

function setAuthenticated(user) {
  loginScreen.hidden = true;
  appShell.hidden = false;
  $("user-email").textContent = user.email || "User";
  $("user-role").textContent = (user.role || "USER").replaceAll("_", " ");
}
function showLogin() {
  state.token = null;
  sessionStorage.removeItem("ems_token");
  appShell.hidden = true;
  loginScreen.hidden = false;
}
async function api(path, options = {}) {
  const response = await fetch(API + path, {
    ...options,
    headers: { "Content-Type": "application/json", ...(state.token ? { Authorization: "Bearer " + state.token } : {}), ...(options.headers || {}) }
  });
  if (response.status === 401) { showLogin(); throw new Error("Your session has expired. Please sign in again."); }
  if (response.status === 403) throw new Error("Your account does not have permission to view this information. Sign in with an ADMIN or HR_MANAGER account.");
  if (!response.ok) {
    let message = "Request failed (" + response.status + ").";
    try { const body = await response.json(); if (body.message) message = body.message; } catch {}
    throw new Error(message);
  }
  if (response.status === 204) return null;
  return response.json();
}
$("login-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  $("login-error").textContent = "";
  const button = event.currentTarget.querySelector("button");
  button.disabled = true; button.textContent = "Signing in…";
  try {
    const result = await api("/auth/login", { method: "POST", body: JSON.stringify({ email: $("email").value.trim(), password: $("password").value }) });
    state.token = result.accessToken;
    sessionStorage.setItem("ems_token", state.token);
    setAuthenticated(result);
    await loadDashboard();
  } catch (error) { $("login-error").textContent = error.message; }
  finally { button.disabled = false; button.innerHTML = 'Sign in <span aria-hidden="true">→</span>'; }
});
$("logout-button").addEventListener("click", showLogin);
$("refresh-button").addEventListener("click", loadDashboard);
$("previous-page").addEventListener("click", () => { if (state.page > 0) { state.page--; loadEmployees(); } });
$("next-page").addEventListener("click", () => { state.page++; loadEmployees(); });
let searchTimer;
$("employee-search").addEventListener("input", (event) => { clearTimeout(searchTimer); searchTimer = setTimeout(() => { state.search = event.target.value.trim(); state.page = 0; loadEmployees(); }, 250); });
$("status-filter").addEventListener("change", (event) => { state.status = event.target.value; state.page = 0; loadEmployees(); });

function setText(id, value) { $(id).textContent = value ?? "0"; }
function renderWorkforce(data) {
  const entries = [["Active", data.activeEmployees, "active"], ["On leave", data.employeesOnLeave, "leave"], ["Inactive", data.inactiveEmployees, "inactive"]];
  const max = Math.max(1, ...entries.map((entry) => Number(entry[1] || 0)));
  $("workforce-chart").innerHTML = entries.map(([label, value, key]) => `<div class="bar-row"><span>${label}</span><div class="bar-track"><div class="bar-fill" style="width:${Math.round((Number(value || 0) / max) * 100)}%"></div></div><span class="bar-value">${value ?? 0}</span></div>`).join("");
}
function renderTasks(tasks = {}) {
  const labels = { TODO: "To do", IN_PROGRESS: "In progress", IN_REVIEW: "In review", DONE: "Completed", BLOCKED: "Blocked" };
  const entries = Object.entries(tasks);
  $("task-summary").innerHTML = entries.length ? entries.map(([key, value]) => `<div class="task-item"><strong>${value}</strong><span>${labels[key] || key.replaceAll("_", " ")}</span></div>`).join("") : '<p class="muted">No task records yet.</p>';
}
async function loadDashboard() {
  if (!state.token) return;
  $("load-error").hidden = true;
  $("refresh-button").disabled = true;
  try {
    const [summary] = await Promise.all([api("/reports/dashboard")]);
    setText("total-employees", summary.totalEmployees);
    setText("active-employees", summary.activeEmployees);
    setText("active-projects", summary.activeProjects);
    setText("pending-leave", summary.pendingLeaveRequests);
    renderWorkforce(summary);
    renderTasks(summary.tasksByStatus);
    await loadEmployees();
  } catch (error) {
    $("load-error").textContent = error.message;
    $("load-error").hidden = false;
  } finally { $("refresh-button").disabled = false; }
}
async function loadEmployees() {
  if (!state.token) return;
  const params = new URLSearchParams({ page: String(state.page), size: String(state.size) });
  if (state.search) params.set("search", state.search);
  if (state.status) params.set("status", state.status);
  try {
    const result = await api("/employees?" + params.toString());
    const rows = result.content || [];
    $("employee-rows").innerHTML = rows.length ? rows.map((employee) => {
      const fullName = [employee.firstName, employee.lastName].filter(Boolean).join(" ");
      const status = (employee.status || "UNKNOWN").toLowerCase().replaceAll("_", " ");
      const statusClass = employee.status === "ON_LEAVE" ? "on-leave" : employee.status === "INACTIVE" ? "inactive" : "";
      return `<tr><td>${escapeHtml(fullName)}<br><span style="font-size:10px;color:#8292a8;font-weight:400">${escapeHtml(employee.email)}</span></td><td>${escapeHtml(employee.jobTitle || "—")}</td><td>${escapeHtml(employee.departmentName || "Unassigned")}</td><td><span class="status-pill ${statusClass}">${escapeHtml(status)}</span></td><td>${escapeHtml(employee.hireDate || "—")}</td></tr>`;
    }).join("") : '<tr><td colspan="5" class="empty-cell">No employee records match your search.</td></tr>';
    $("employee-count").textContent = result.totalElements + " employee record(s)";
    $("page-label").textContent = "Page " + (result.page + 1) + " of " + Math.max(1, result.totalPages);
    $("previous-page").disabled = result.page <= 0;
    $("next-page").disabled = result.page + 1 >= result.totalPages;
  } catch (error) {
    $("employee-rows").innerHTML = '<tr><td colspan="5" class="empty-cell">' + escapeHtml(error.message) + "</td></tr>";
  }
}
function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char]);
}
async function start() {
  if (!state.token) return;
  try {
    const payload = JSON.parse(atob(state.token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")));
    setAuthenticated({ email: payload.sub, role: Array.isArray(payload.roles) ? payload.roles[0]?.replace("ROLE_", "") : "USER" });
    await loadDashboard();
  } catch { showLogin(); }
}
start();