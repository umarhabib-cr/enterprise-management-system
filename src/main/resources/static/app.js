const API = "/api/v1";
const state = { token: sessionStorage.getItem("ems_token"), role: null, employeeProfile: null, page: 0, size: 8, search: "", status: "", records: { departments: [], projects: [], employees: [] }, modalType: null, editingId: null, reportData: {headcount:[],attendance:null,leave:null} };
const $ = (id) => document.getElementById(id);
const loginScreen = $("login-screen");
const appShell = $("app-shell");
const labels = { PLANNED:"Planned", ACTIVE:"Active", ON_HOLD:"On hold", COMPLETED:"Completed", CANCELLED:"Cancelled", TODO:"To do", IN_PROGRESS:"In progress", BLOCKED:"Blocked", IN_REVIEW:"In review", DONE:"Done", LOW:"Low", MEDIUM:"Medium", HIGH:"High", CRITICAL:"Critical", ON_LEAVE:"On leave", INACTIVE:"Inactive" };

function setAuthenticated(user) {
  loginScreen.hidden = true; appShell.hidden = false;
  state.role = user.role || "USER";
  const employeeMode = state.role === "EMPLOYEE";
  document.querySelectorAll(".admin-only").forEach(element => { element.hidden = employeeMode; });
  $("employee-portal-link").hidden = !employeeMode;
  $("user-email").textContent = user.email || "User";
  $("user-role").textContent = state.role.replaceAll("_", " ");
}
function showLogin() {
  state.token = null; state.role = null; sessionStorage.removeItem("ems_token");
  appShell.hidden = true; loginScreen.hidden = false;
}
async function api(path, options = {}) {
  const response = await fetch(API + path, { ...options, headers: { "Content-Type":"application/json", ...(state.token ? { Authorization:"Bearer " + state.token } : {}), ...(options.headers || {}) } });
  if (response.status === 401) { showLogin(); throw new Error("Your session has expired. Please sign in again."); }
  if (response.status === 403) throw new Error("Your account does not have permission to perform this action.");
  if (!response.ok) {
    let message = "Request failed (" + response.status + ").";
    try { const body = await response.json(); if (body.message) message = body.message; else if (body.detail) message = body.detail; } catch {}
    throw new Error(message);
  }
  if (response.status === 204) return null;
  return response.json();
}
$("login-form").addEventListener("submit", async (event) => {
  event.preventDefault(); $("login-error").textContent = "";
  const button = event.currentTarget.querySelector("button"); button.disabled = true; button.textContent = "Signing in…";
  try {
    const result = await api("/auth/login", { method:"POST", body:JSON.stringify({ email:$("email").value.trim(), password:$("password").value }) });
    state.token = result.accessToken; sessionStorage.setItem("ems_token", state.token);
    setAuthenticated(result); if (state.role === "EMPLOYEE") { showView("employee-portal"); await loadEmployeePortal(); } else { await loadDashboard(); }
  } catch (error) { $("login-error").textContent = error.message; }
  finally { button.disabled = false; button.innerHTML = 'Sign in <span aria-hidden="true">→</span>'; }
});
$("logout-button").addEventListener("click", showLogin);
$("refresh-button").addEventListener("click", loadDashboard);
$("employee-portal-refresh").addEventListener("click", loadEmployeePortal);
$("employee-clock-in").addEventListener("click", clockInForCurrentEmployee);
$("employee-leave-form").addEventListener("submit", submitEmployeeLeave);
$("previous-page").addEventListener("click", () => { if (state.page > 0) { state.page--; loadEmployees(); } });
$("next-page").addEventListener("click", () => { state.page++; loadEmployees(); });
let searchTimer;
$("employee-search").addEventListener("input", (event) => { clearTimeout(searchTimer); searchTimer = setTimeout(() => { state.search = event.target.value.trim(); state.page = 0; loadEmployees(); }, 250); });
$("status-filter").addEventListener("change", (event) => { state.status = event.target.value; state.page = 0; loadEmployees(); });
$("attendance-date").addEventListener("change", loadAttendance);
$("attendance-clear").addEventListener("click", () => { $("attendance-date").value = ""; loadAttendance(); });
$("leave-status-filter").addEventListener("change", loadLeaveRequests);
$("run-reports").addEventListener("click", loadReports);
$("report-from").addEventListener("change", loadReports);
$("report-to").addEventListener("change", loadReports);
$("export-headcount").addEventListener("click", () => exportHeadcount());
$("export-attendance").addEventListener("click", () => exportAttendance());
$("export-leave").addEventListener("click", () => exportLeave());
document.querySelectorAll("[data-view]").forEach(link => link.addEventListener("click", () => showView(link.dataset.view)));
document.addEventListener("click", async (event) => {
  const create = event.target.closest("[data-create]");
  const edit = event.target.closest("[data-edit]");
  const remove = event.target.closest("[data-delete]");
  if (create) openRecordForm(create.dataset.create);
  if (edit) {
    const type = edit.dataset.edit, id = edit.dataset.id;
    const source = type === "employee" ? state.currentEmployees : type === "department" ? state.records.departments : type === "project" ? state.records.projects : state.currentTasks;
    const record = source.find(item => item.id === id);
    if (record) openRecordForm(type, record);
  }
  if (remove) await deleteRecord(remove.dataset.delete, remove.dataset.id);
  const clockOut = event.target.closest("[data-clock-out]");
  if (clockOut) await clockOutAttendance(clockOut.dataset.clockOut);
  const review = event.target.closest("[data-review-leave]");
  if (review) await reviewLeaveRequest(review.dataset.reviewLeave, review.dataset.decision);
  const linkAccount = event.target.closest("[data-link-account]");
  if (linkAccount) await linkEmployeeAccount(linkAccount.dataset.linkAccount);
  const selfClockOut = event.target.closest("[data-self-clock-out]");
  if (selfClockOut) await clockOutForCurrentEmployee(selfClockOut.dataset.selfClockOut);
});
$("modal-close").addEventListener("click", closeModal);
document.addEventListener("keydown", event => { if (event.key === "Escape" && !$("record-modal").hidden) closeModal(); });
$("modal-cancel").addEventListener("click", closeModal);
$("record-modal").addEventListener("click", event => { if (event.target === $("record-modal")) closeModal(); });
$("record-form").addEventListener("submit", saveRecord);

function showView(view) {
  document.querySelectorAll(".page-section").forEach(section => { section.hidden = section.id !== view; });
  document.querySelectorAll("[data-view]").forEach(link => link.classList.toggle("active", link.dataset.view === view));
  if (view === "employees") loadEmployees();
  if (view === "departments") loadDepartments();
  if (view === "projects") loadProjects();
  if (view === "tasks") loadTasks();
  if (view === "attendance") loadAttendance();
  if (view === "leave") loadLeaveRequests();
  if (view === "reports") loadReports();
  if (view === "employee-portal") loadEmployeePortal();
}
function setText(id, value) { $(id).textContent = value ?? "0"; }
function renderWorkforce(data) {
  const entries = [["Active",data.activeEmployees],["On leave",data.employeesOnLeave],["Inactive",data.inactiveEmployees]];
  const max = Math.max(1,...entries.map(item => Number(item[1] || 0)));
  $("workforce-chart").innerHTML = entries.map(([name,value]) => `<div class="bar-row"><span>${name}</span><div class="bar-track"><div class="bar-fill" style="width:${Math.round(Number(value || 0)/max*100)}%"></div></div><span class="bar-value">${value ?? 0}</span></div>`).join("");
}
function renderTasksSummary(tasks = {}) {
  const entries = Object.entries(tasks);
  $("task-summary").innerHTML = entries.length ? entries.map(([key,value]) => `<div class="task-item"><strong>${value}</strong><span>${labels[key] || key}</span></div>`).join("") : '<p class="muted">No task records yet.</p>';
}
async function loadDashboard() {
  if (!state.token) return;
  $("load-error").hidden = true; $("refresh-button").disabled = true;
  try {
    const summary = await api("/reports/dashboard");
    setText("total-employees",summary.totalEmployees); setText("active-employees",summary.activeEmployees);
    setText("active-projects",summary.activeProjects); setText("pending-leave",summary.pendingLeaveRequests);
    renderWorkforce(summary); renderTasksSummary(summary.tasksByStatus);
    await Promise.all([loadEmployees(),loadDepartments(),loadProjects(),loadTasks()]);
  } catch (error) { $("load-error").textContent = error.message; $("load-error").hidden = false; }
  finally { $("refresh-button").disabled = false; }
}
async function loadEmployees() {
  if (!state.token) return;
  const params = new URLSearchParams({page:String(state.page),size:String(state.size)});
  if (state.search) params.set("search",state.search); if (state.status) params.set("status",state.status);
  try {
    const result = await api("/employees?" + params.toString()); const rows = result.content || []; state.currentEmployees = rows;
    $("employee-rows").innerHTML = rows.length ? rows.map(employee => {
      const fullName = [employee.firstName,employee.lastName].filter(Boolean).join(" ");
      const status = labels[employee.status] || employee.status || "Unknown";
      const css = employee.status === "ON_LEAVE" ? "on-leave" : employee.status === "INACTIVE" ? "inactive" : "";
      return `<tr><td>${escapeHtml(fullName)}<br><span class="sub-cell">${escapeHtml(employee.email)}</span></td><td>${escapeHtml(employee.jobTitle || "—")}</td><td>${escapeHtml(employee.departmentName || "Unassigned")}</td><td><span class="status-pill ${css}">${escapeHtml(status)}</span></td><td>${escapeHtml(employee.hireDate || "—")}</td><td><div class="row-actions"><button class="table-action" data-edit="employee" data-id="${employee.id}">Edit</button>${employee.accountLinked ? `<span class="sub-cell">Login linked</span>` : `<button class="table-action" data-link-account="${employee.id}">Link login</button>`}${employee.status === "INACTIVE" ? "" : `<button class="table-action danger" data-delete="employee" data-id="${employee.id}">Deactivate</button>`}</div></td></tr>`;
    }).join("") : '<tr><td colspan="6" class="empty-cell">No employee records match your search.</td></tr>';
    $("employee-count").textContent = result.totalElements + " employee record(s)";
    $("page-label").textContent = "Page " + (result.page + 1) + " of " + Math.max(1,result.totalPages);
    $("previous-page").disabled = result.page <= 0; $("next-page").disabled = result.page + 1 >= result.totalPages;
  } catch (error) { $("employee-rows").innerHTML = `<tr><td colspan="6" class="empty-cell">${escapeHtml(error.message)}</td></tr>`; }
}

async function linkEmployeeAccount(id) {
  const email = window.prompt("Enter the login account email. It must exactly match this employee record's email address:");
  if (!email || !email.trim()) return;
  try {
    await api("/employees/" + encodeURIComponent(id) + "/link-account", {
      method:"POST", body:JSON.stringify({email:email.trim()})
    });
    await loadEmployees();
    alert("Login account linked successfully.");
  } catch (error) { alert(error.message); }
}

async function loadDepartments() {
  try {
    state.records.departments = await api("/departments");
    $("department-rows").innerHTML = state.records.departments.length ? state.records.departments.map(d => `<tr><td>${escapeHtml(d.name)}</td><td>${escapeHtml(d.description || "—")}</td><td>${formatDate(d.createdAt)}</td><td><div class="row-actions"><button class="table-action" data-edit="department" data-id="${d.id}">Edit</button><button class="table-action danger" data-delete="department" data-id="${d.id}">Delete</button></div></td></tr>`).join("") : '<tr><td colspan="4" class="empty-cell">No departments created yet.</td></tr>';
  } catch (error) { $("department-rows").innerHTML = `<tr><td colspan="4" class="empty-cell">${escapeHtml(error.message)}</td></tr>`; }
}
async function loadProjects() {
  try {
    state.records.projects = await api("/projects");
    $("project-rows").innerHTML = state.records.projects.length ? state.records.projects.map(p => `<tr><td>${escapeHtml(p.name)}<br><span class="sub-cell">${escapeHtml(p.description || "")}</span></td><td><span class="status-pill">${escapeHtml(labels[p.status] || p.status)}</span></td><td>${escapeHtml(p.startDate || "—")}</td><td>${escapeHtml(p.dueDate || "—")}</td><td><div class="row-actions"><button class="table-action" data-edit="project" data-id="${p.id}">Edit</button><button class="table-action danger" data-delete="project" data-id="${p.id}">Delete</button></div></td></tr>`).join("") : '<tr><td colspan="5" class="empty-cell">No projects created yet.</td></tr>';
  } catch (error) { $("project-rows").innerHTML = `<tr><td colspan="5" class="empty-cell">${escapeHtml(error.message)}</td></tr>`; }
}
async function loadTasks() {
  try {
    state.currentTasks = await api("/tasks");
    $("task-rows").innerHTML = state.currentTasks.length ? state.currentTasks.map(t => `<tr><td>${escapeHtml(t.title)}</td><td>${escapeHtml(t.projectName)}</td><td>${escapeHtml(t.assigneeName || "Unassigned")}</td><td>${escapeHtml(labels[t.priority] || t.priority)}</td><td><span class="status-pill">${escapeHtml(labels[t.status] || t.status)}</span></td><td>${escapeHtml(t.dueDate || "—")}</td><td><div class="row-actions"><button class="table-action" data-edit="task" data-id="${t.id}">Edit</button><button class="table-action danger" data-delete="task" data-id="${t.id}">Delete</button></div></td></tr>`).join("") : '<tr><td colspan="7" class="empty-cell">No tasks created yet.</td></tr>';
  } catch (error) { $("task-rows").innerHTML = `<tr><td colspan="7" class="empty-cell">${escapeHtml(error.message)}</td></tr>`; }
}

async function loadEmployeePortal() {
  if (!state.token || state.role !== "EMPLOYEE") return;
  $("employee-portal-error").hidden = true;
  $("employee-portal-refresh").disabled = true;
  try {
    const [profile, attendanceRows, leaveRows] = await Promise.all([
      api("/me/profile"), api("/me/attendance"), api("/me/leave-requests")
    ]);
    state.employeeProfile = profile;
    $("employee-profile").innerHTML = [
      ["Name", [profile.firstName, profile.lastName].filter(Boolean).join(" ")],
      ["Work email", profile.email], ["Job title", profile.jobTitle],
      ["Department", profile.departmentName || "Unassigned"],
      ["Hire date", profile.hireDate || "—"], ["Status", labels[profile.status] || profile.status]
    ].map(([label,value]) => `<div class="profile-field"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value || "—")}</strong></div>`).join("");
    $("employee-attendance-rows").innerHTML = attendanceRows.length ? attendanceRows.map(row => {
      const action = row.clockOut ? "—" : `<button class="table-action" data-self-clock-out="${row.id}">Clock out</button>`;
      return `<tr><td>${escapeHtml(row.workDate)}</td><td>${escapeHtml(formatTimestamp(row.clockIn))}</td><td>${escapeHtml(formatTimestamp(row.clockOut))}</td><td>${escapeHtml(row.note || "—")}</td><td>${action}</td></tr>`;
    }).join("") : '<tr><td colspan="5" class="empty-cell">No attendance records yet.</td></tr>';
    $("employee-leave-rows").innerHTML = leaveRows.length ? leaveRows.map(row => `<tr><td>${escapeHtml(row.startDate)} – ${escapeHtml(row.endDate)}</td><td class="reason-cell">${escapeHtml(row.reason)}</td><td><span class="status-pill">${escapeHtml(labels[row.status] || row.status)}</span></td><td>${escapeHtml(row.reviewer || "Awaiting review")}</td><td>${escapeHtml(formatTimestamp(row.createdAt))}</td></tr>`).join("") : '<tr><td colspan="5" class="empty-cell">You have not submitted any leave requests.</td></tr>';
  } catch (error) {
    $("employee-portal-error").textContent = error.message;
    $("employee-portal-error").hidden = false;
  } finally { $("employee-portal-refresh").disabled = false; }
}
function formatTimestamp(value) { return value ? new Date(value).toLocaleString() : "—"; }
async function clockInForCurrentEmployee() {
  $("employee-clock-in").disabled = true;
  try { await api("/me/attendance/clock-in", {method:"POST"}); await loadEmployeePortal(); }
  catch (error) { $("employee-portal-error").textContent = error.message; $("employee-portal-error").hidden = false; }
  finally { $("employee-clock-in").disabled = false; }
}
async function clockOutForCurrentEmployee(id) {
  try { await api("/me/attendance/" + encodeURIComponent(id) + "/clock-out", {method:"POST"}); await loadEmployeePortal(); }
  catch (error) { $("employee-portal-error").textContent = error.message; $("employee-portal-error").hidden = false; }
}
async function submitEmployeeLeave(event) {
  event.preventDefault();
  $("employee-leave-error").textContent = "";
  const submit = event.currentTarget.querySelector("button[type=submit]");
  submit.disabled = true;
  try {
    await api("/me/leave-requests", {method:"POST", body:JSON.stringify({
      startDate:$("employee-leave-start").value, endDate:$("employee-leave-end").value,
      reason:$("employee-leave-reason").value.trim()
    })});
    event.currentTarget.reset();
    await loadEmployeePortal();
  } catch (error) { $("employee-leave-error").textContent = error.message; }
  finally { submit.disabled = false; }
}

function formatDate(value) { return value ? new Date(value).toLocaleDateString() : "—"; }
function escapeHtml(value) { return String(value ?? "").replace(/[&<>"']/g,char => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[char])); }

const enumOptions = values => values.map(value => ({value,label:labels[value] || value}));
async function openRecordForm(type, record = null) {
  state.modalType = type; state.editingId = record?.id || null;
  if (["employee","task","attendance","leave"].includes(type)) {
    try {
      if (!state.records.departments.length) state.records.departments = await api("/departments");
      if (!state.records.projects.length) state.records.projects = await api("/projects");
      if (["task","attendance","leave"].includes(type)) { const page = await api("/employees?page=0&size=100"); state.currentEmployees = page.content || []; }
    } catch (error) { alert(error.message); return; }
  }
  const specs = {
    employee: [
      field("firstName","First name","text",true),field("lastName","Last name","text",true),field("email","Work email","email",true),
      field("jobTitle","Job title","text",true),field("hireDate","Hire date","date",true),
      field("departmentId","Department","select",false, state.records.departments.map(d=>({value:d.id,label:d.name}))),
      field("status","Status","select",false,enumOptions(["ACTIVE","ON_LEAVE","INACTIVE"]))
    ],
    department:[field("name","Department name","text",true),field("description","Description","textarea",false)],
    project:[field("name","Project name","text",true),field("description","Description","textarea",false),
      field("startDate","Start date","date",false),field("dueDate","Due date","date",false),
      field("status","Status","select",false,enumOptions(["PLANNED","ACTIVE","ON_HOLD","COMPLETED","CANCELLED"]))],
    attendance:[field("employeeId","Employee","select",true,state.currentEmployees.filter(e=>e.status!=="INACTIVE").map(e=>({value:e.id,label:e.firstName+" "+e.lastName}))),field("workDate","Work date","date",false),field("note","Note","textarea",false)],
    leave:[field("employeeId","Employee","select",true,state.currentEmployees.filter(e=>e.status!=="INACTIVE").map(e=>({value:e.id,label:e.firstName+" "+e.lastName}))),field("startDate","Start date","date",true),field("endDate","End date","date",true),field("reason","Reason","textarea",true)],
    task:[field("projectId","Project","select",true,state.records.projects.map(p=>({value:p.id,label:p.name}))),
      field("assigneeId","Assignee","select",false,state.currentEmployees.filter(e=>e.status!=="INACTIVE").map(e=>({value:e.id,label:e.firstName+" "+e.lastName}))),
      field("title","Task title","text",true),field("description","Description","textarea",false),
      field("status","Status","select",false,enumOptions(["TODO","IN_PROGRESS","BLOCKED","IN_REVIEW","DONE"])),
      field("priority","Priority","select",false,enumOptions(["LOW","MEDIUM","HIGH","CRITICAL"])),field("dueDate","Due date","date",false)]
  };
  const title = (record ? "Edit " : "Create ") + type;
  $("modal-title").textContent = title.charAt(0).toUpperCase()+title.slice(1);
  $("modal-error").textContent = "";
  $("modal-fields").innerHTML = specs[type].map(item => renderField(item,record?.[item.name])).join("");
  $("record-modal").hidden = false;
  document.body.classList.add("modal-open");
  $("modal-fields").querySelector("input,select,textarea")?.focus();
}
function field(name,label,type,required=false,options=[]) { return {name,label,type,required,options}; }
function renderField(item,value) {
  const val = value ?? "";
  if (item.type === "select") return `<label class="form-field"><span>${item.label}${item.required?" *":""}</span><select name="${item.name}" ${item.required?"required":""}><option value="">Select…</option>${item.options.map(o=>`<option value="${escapeHtml(o.value)}" ${String(o.value)===String(val)?"selected":""}>${escapeHtml(o.label)}</option>`).join("")}</select></label>`;
  if (item.type === "textarea") return `<label class="form-field full-field"><span>${item.label}</span><textarea name="${item.name}" rows="3" maxlength="2000">${escapeHtml(val)}</textarea></label>`;
  return `<label class="form-field"><span>${item.label}${item.required?" *":""}</span><input name="${item.name}" type="${item.type}" value="${escapeHtml(val)}" ${item.required?"required":""} ${item.type==="email"?"maxlength=\"255\"":""}></label>`;
}
function closeModal() { $("record-modal").hidden = true; $("record-form").reset(); state.modalType = null; state.editingId = null; document.body.classList.remove("modal-open"); }
async function saveRecord(event) {
  event.preventDefault(); $("modal-error").textContent = "";
  const form = new FormData(event.currentTarget); const body = {};
  for (const [key,value] of form.entries()) body[key] = value === "" ? null : value;
  if (state.modalType === "employee" && body.departmentId) body.departmentId = body.departmentId;
  const type = state.modalType, id = state.editingId;
  const config = { employee:{path:"/employees",plural:"employees"},department:{path:"/departments",plural:"departments"},project:{path:"/projects",plural:"projects"},task:{path:"/tasks",plural:"tasks"},attendance:{path:"/attendance/clock-in",plural:"attendance"},leave:{path:"/leave-requests",plural:"leave"} }[type];
  const button = event.currentTarget.querySelector('[type="submit"]'); button.disabled = true; button.textContent = "Saving…";
  try {
    await api(config.path + (id ? "/" + id : ""), {method:id?"PUT":"POST",body:JSON.stringify(body)});
    closeModal();
    await Promise.all([loadDashboard(),loadDepartments(),loadProjects(),loadTasks(),loadAttendance(),loadLeaveRequests()]);
    showView(type === "employee" ? "employees" : config.plural);
  } catch (error) { $("modal-error").textContent = error.message; }
  finally { button.disabled = false; button.textContent = "Save record"; }
}
async function deleteRecord(type,id) {
  const messages = {employee:"Deactivate this employee? Their record will be retained.",department:"Delete this department? This may be blocked if employees are assigned to it.",project:"Delete this project? This may be blocked if it has tasks.",task:"Delete this task?"};
  if (!confirm(messages[type] || "Delete this record?")) return;
  const path = {employee:"/employees/",department:"/departments/",project:"/projects/",task:"/tasks/"}[type];
  try {
    await api(path + id,{method:"DELETE"});
    await Promise.all([loadDashboard(),loadDepartments(),loadProjects(),loadTasks()]);
    showView(type === "employee" ? "employees" : type === "department" ? "departments" : type === "project" ? "projects" : "tasks");
  } catch (error) { alert(error.message); }
}
async function loadAttendance() {
  if (!state.token) return;
  const date = $("attendance-date").value;
  try {
    const rows = await api("/attendance" + (date ? "?workDate=" + encodeURIComponent(date) : ""));
    $("attendance-rows").innerHTML = rows.length ? rows.map(r => '<tr><td>' + escapeHtml(r.employeeName) + '</td><td>' + escapeHtml(r.workDate) + '</td><td>' + formatDateTime(r.clockIn) + '</td><td>' + formatDateTime(r.clockOut) + '</td><td>' + escapeHtml(r.note || "—") + '</td><td>' + (r.clockOut ? 'Completed' : '<button class="table-action" data-clock-out="' + r.id + '">Clock out</button>') + '</td></tr>').join("") : '<tr><td colspan="6" class="empty-cell">No attendance records found.</td></tr>';
  } catch (error) { $("attendance-rows").innerHTML = '<tr><td colspan="6" class="empty-cell">' + escapeHtml(error.message) + '</td></tr>'; }
}
async function clockOutAttendance(id) {
  if (!confirm("Record clock-out for this attendance entry now?")) return;
  try { await api("/attendance/" + id + "/clock-out", {method:"POST"}); await loadAttendance(); } catch (error) { alert(error.message); }
}
async function loadLeaveRequests() {
  if (!state.token) return;
  const status = $("leave-status-filter").value;
  try {
    const rows = await api("/leave-requests" + (status ? "?status=" + encodeURIComponent(status) : ""));
    $("leave-rows").innerHTML = rows.length ? rows.map(r => '<tr><td>' + escapeHtml(r.employeeName) + '</td><td>' + escapeHtml(r.startDate) + '<br><span class="sub-cell">to ' + escapeHtml(r.endDate) + '</span></td><td class="reason-cell">' + escapeHtml(r.reason) + '</td><td><span class="status-pill">' + escapeHtml(labels[r.status] || r.status) + '</span></td><td>' + escapeHtml(r.reviewer || "—") + '</td><td>' + (r.status === "PENDING" ? '<button class="table-action" data-review-leave="' + r.id + '" data-decision="APPROVED">Approve</button> <button class="table-action danger" data-review-leave="' + r.id + '" data-decision="REJECTED">Reject</button>' : 'Reviewed') + '</td></tr>').join("") : '<tr><td colspan="6" class="empty-cell">No leave requests found.</td></tr>';
  } catch (error) { $("leave-rows").innerHTML = '<tr><td colspan="6" class="empty-cell">' + escapeHtml(error.message) + '</td></tr>'; }
}
async function reviewLeaveRequest(id, decision) {
  const action = decision === "APPROVED" ? "approve" : "reject";
  if (!confirm("Are you sure you want to " + action + " this leave request?")) return;
  try { await api("/leave-requests/" + id + "/review", {method:"POST",body:JSON.stringify({decision})}); await Promise.all([loadLeaveRequests(),loadDashboard()]); } catch (error) { alert(error.message); }
}
function formatDateTime(value) { return value ? new Date(value).toLocaleString() : "—"; }
function isoDate(date) { return date.getFullYear() + "-" + String(date.getMonth()+1).padStart(2,"0") + "-" + String(date.getDate()).padStart(2,"0"); }
async function loadReports() {
  if (!state.token) return;
  $("reports-error").hidden = true;
  if (!$("report-to").value) $("report-to").value = isoDate(new Date());
  if (!$("report-from").value) { const start = new Date(); start.setDate(start.getDate()-29); $("report-from").value = isoDate(start); }
  const from = $("report-from").value, to = $("report-to").value;
  if (!from || !to || from > to) { $("reports-error").textContent = "Choose a valid date range: the start date must be on or before the end date."; $("reports-error").hidden = false; return; }
  const query = "?from=" + encodeURIComponent(from) + "&to=" + encodeURIComponent(to);
  $("run-reports").disabled = true;
  try {
    const [headcount,attendanceReport,leaveReport] = await Promise.all([api("/reports/headcount-by-department"),api("/reports/attendance"+query),api("/reports/leave"+query)]);
    state.reportData = {headcount,attendance:attendanceReport,leave:leaveReport};
    const max = Math.max(1,...headcount.map(x=>Number(x.employeeCount||0)));
    $("report-headcount").innerHTML = headcount.length ? headcount.map(x=>"<div class=\"bar-row\"><span>"+escapeHtml(x.department)+"</span><div class=\"bar-track\"><div class=\"bar-fill\" style=\"width:"+Math.round(Number(x.employeeCount||0)/max*100)+"%\"></div></div><span class=\"bar-value\">"+x.employeeCount+"</span></div>").join("") : "<p class=\"muted\">No department headcount data.</p>";
    $("attendance-report-totals").innerHTML = "<div>Total records<strong>"+attendanceReport.totalRecords+"</strong></div><div>Completed<strong>"+attendanceReport.completedRecords+"</strong></div><div>Still open<strong>"+attendanceReport.openRecords+"</strong></div>";
    $("attendance-report-rows").innerHTML = attendanceReport.daily.length ? attendanceReport.daily.map(x=>"<tr><td>"+escapeHtml(x.date)+"</td><td>"+x.totalRecords+"</td><td>"+x.completedRecords+"</td><td>"+x.openRecords+"</td></tr>").join("") : "<tr><td colspan=\"4\" class=\"empty-cell\">No attendance records in this period.</td></tr>";
    $("leave-report-totals").innerHTML = "<div>Total requests<strong>"+leaveReport.totalRequests+"</strong></div><div>Period<strong>"+escapeHtml(from)+" – "+escapeHtml(to)+"</strong></div>";
    const maxLeave = Math.max(1,...leaveReport.byStatus.map(x=>Number(x.count||0)));
    $("leave-report-status").innerHTML = leaveReport.byStatus.map(x=>"<div class=\"bar-row\"><span>"+escapeHtml(labels[x.status]||x.status)+"</span><div class=\"bar-track\"><div class=\"bar-fill\" style=\"width:"+Math.round(Number(x.count||0)/maxLeave*100)+"%\"></div></div><span class=\"bar-value\">"+x.count+"</span></div>").join("");
  } catch (error) { $("reports-error").textContent = error.message; $("reports-error").hidden = false; }
  finally { $("run-reports").disabled = false; }
}
function downloadCsv(filename,headers,rows) {
  const quote = value => "\"" + String(value ?? "").replace(/"/g,"\"\"") + "\"";
  const csv = [headers.map(quote).join(","),...rows.map(row=>row.map(quote).join(","))].join("\r\n");
  const blob = new Blob(["\uFEFF"+csv],{type:"text/csv;charset=utf-8;"});
  const url = URL.createObjectURL(blob); const link = document.createElement("a"); link.href=url; link.download=filename; document.body.appendChild(link); link.click(); link.remove(); URL.revokeObjectURL(url);
}
function exportHeadcount() { const rows=state.reportData.headcount; if (!rows.length) { alert("Load report data before exporting."); return; } downloadCsv("department-headcount.csv",["Department","Employee count"],rows.map(x=>[x.department,x.employeeCount])); }
function exportAttendance() { const report=state.reportData.attendance; if (!report) { alert("Load report data before exporting."); return; } downloadCsv("attendance-report-"+report.from+"-to-"+report.to+".csv",["Date","Total records","Completed","Open"],report.daily.map(x=>[x.date,x.totalRecords,x.completedRecords,x.openRecords])); }
function exportLeave() { const report=state.reportData.leave; if (!report) { alert("Load report data before exporting."); return; } downloadCsv("leave-summary-"+report.from+"-to-"+report.to+".csv",["Status","Request count"],report.byStatus.map(x=>[x.status,x.count])); }
async function start() {
  if (!state.token) return;
  try {
    const payload = JSON.parse(atob(state.token.split(".")[1].replace(/-/g,"+").replace(/_/g,"/")));
    setAuthenticated({email:payload.sub,role:payload.role || "USER"});
    if (state.role === "EMPLOYEE") { showView("employee-portal"); await loadEmployeePortal(); }
    else { await loadDashboard(); }
  } catch { showLogin(); }
}
start();
