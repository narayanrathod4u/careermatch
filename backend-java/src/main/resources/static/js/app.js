const elements = {
    apiIndicator: document.getElementById("api-indicator"),
    apiStatusText: document.getElementById("api-status-text"),
    searchForm: document.getElementById("search-form"),
    roleSearchField: document.getElementById("role-search-field"),
    roleSearch: document.getElementById("role-search"),
    roleSearchSuggestions: document.getElementById("career-search-suggestions"),
    locationSearchField: document.getElementById("location-search-field"),
    locationSearch: document.getElementById("location-search"),
    locationSearchSuggestions: document.getElementById("location-search-suggestions"),
    categoryFilter: document.getElementById("category-filter"),
    remoteFilter: document.getElementById("remote-filter"),
    sortSelect: document.getElementById("sort-select"),
    resultsCount: document.getElementById("results-count"),
    jobList: document.getElementById("job-list"),
    emptyState: document.getElementById("empty-state"),
    emptyMessage: document.getElementById("empty-message"),
    emptyClear: document.getElementById("empty-clear"),
    errorState: document.getElementById("error-state"),
    errorMessage: document.getElementById("error-message"),
    loadMoreWrap: document.getElementById("load-more-wrap"),
    loadMore: document.getElementById("load-more"),
    workplaceFilters: document.getElementById("workplace-filters"),
    experienceFilters: document.getElementById("experience-filters"),
    savedToggle: document.getElementById("saved-toggle"),
    mobileSavedToggle: document.getElementById("mobile-saved-toggle"),
    savedCount: document.getElementById("saved-count"),
    jobDialog: document.getElementById("job-dialog"),
    dialogContent: document.getElementById("dialog-content"),
    dialogCompanyMark: document.getElementById("dialog-company-mark"),
    toast: document.getElementById("toast"),
    menuToggle: document.getElementById("menu-toggle"),
    mobileMenu: document.getElementById("mobile-menu"),
    listingSource: document.getElementById("listing-source"),
    listingSourceBadge: document.getElementById("listing-source-badge"),
    listingNotice: document.getElementById("listing-notice"),
    salarySortOption: document.querySelector('#sort-select option[value="salary"]'),
    recommendedSortOption: document.querySelector('#sort-select option[value="recommended"]'),
    careerCatalogSearch: document.getElementById("career-catalog-search"),
    careerCatalogCount: document.getElementById("career-catalog-count"),
    careerCatalogGroups: document.getElementById("career-catalog-groups"),
    careerCatalogError: document.getElementById("career-catalog-error"),
    industrySuggestions: document.getElementById("industry-suggestions")
};

const savedStorageKey = "careermatch-visitor-id";
const maxResumeBytes = 5 * 1024 * 1024;
const pageSize = 6;
const visitorId = getVisitorId();
let savedJobs = new Set();
let showSavedOnly = false;
let currentJobs = [];
let currentPage = 0;
let hasMoreJobs = false;
let liveListings = false;
let activeRequest;
let requestSequence = 0;
let searchTimer;
let toastTimer;
let careerCatalogEntries = [];
const knownJobLocations = new Set();
const roleAutocomplete = {
    idPrefix: "career-suggestion",
    field: elements.roleSearchField,
    input: elements.roleSearch,
    list: elements.roleSearchSuggestions,
    matches: [],
    activeIndex: -1
};
const locationAutocomplete = {
    idPrefix: "location-suggestion",
    field: elements.locationSearchField,
    input: elements.locationSearch,
    list: elements.locationSearchSuggestions,
    matches: [],
    activeIndex: -1
};

function createVisitorId() {
    const bytes = new Uint8Array(16);
    if (window.crypto && window.crypto.getRandomValues) {
        window.crypto.getRandomValues(bytes);
    } else {
        bytes.forEach((_, index) => {
            bytes[index] = Math.floor(Math.random() * 256);
        });
    }
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = [...bytes].map((byte) => byte.toString(16).padStart(2, "0")).join("");
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

function getVisitorId() {
    try {
        let id = localStorage.getItem(savedStorageKey);
        if (!id) {
            id = createVisitorId();
            localStorage.setItem(savedStorageKey, id);
        }
        return id;
    } catch {
        return createVisitorId();
    }
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (character) => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}

async function requestJson(url, options = {}) {
    const response = await fetch(url, options);
    if (response.status === 204) return null;

    const responseText = await response.text();
    let body = null;
    if (responseText) {
        try {
            body = JSON.parse(responseText);
        } catch {
            body = null;
        }
    }
    if (!response.ok) {
        throw new Error(body?.detail || body?.message || `Request failed (${response.status}).`);
    }
    return body;
}

function visitorHeaders() {
    return { "X-Visitor-Id": visitorId };
}

function updateSavedCount() {
    elements.savedCount.textContent = String(savedJobs.size);
    elements.savedToggle.setAttribute("aria-pressed", String(showSavedOnly));
    elements.savedToggle.classList.toggle("is-active", showSavedOnly);
    elements.mobileSavedToggle.textContent = showSavedOnly
        ? "Show all opportunities"
        : `View saved jobs (${savedJobs.size})`;
}

function showToast(message) {
    window.clearTimeout(toastTimer);
    elements.toast.textContent = message;
    elements.toast.classList.add("is-visible");
    toastTimer = window.setTimeout(() => elements.toast.classList.remove("is-visible"), 2800);
}

function renderJob(job) {
    const id = escapeHtml(job.id);
    const title = escapeHtml(job.title);
    const saved = savedJobs.has(job.id);
    const experience = job.experience === "Entry"
        ? "Early career"
        : job.experience === "Not specified" ? "Experience not listed" : `${escapeHtml(job.experience)}-level`;
    const workplace = job.workplace === "Not specified" ? "Work style not listed" : escapeHtml(job.workplace);
    return `
        <article class="job-card" data-job-id="${id}">
            <div class="job-card-top">
                <div class="job-company">
                    <span class="company-mark company-mark--${escapeHtml(job.markStyle)}" aria-hidden="true">${escapeHtml(job.mark)}</span>
                    <div>
                        <p class="job-company-name">${escapeHtml(job.company)}</p>
                        <p class="job-location">${escapeHtml(job.location)}</p>
                    </div>
                </div>
                <button class="save-job" type="button" data-save-job="${id}" aria-label="${saved ? "Remove saved job" : "Save job"}: ${title}" aria-pressed="${saved}">
                    <svg viewBox="0 0 20 20" aria-hidden="true"><path d="M5 3.75h10v13L10 13.5l-5 3.25v-13Z" fill="${saved ? "currentColor" : "none"}" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>
                </button>
            </div>
            <h3 class="job-title"><button type="button" data-view-job="${id}">${title}</button></h3>
            <p class="job-summary">${escapeHtml(job.summary)}</p>
            <div class="job-tags">
                <span class="job-tag">${escapeHtml(job.type)}</span>
                <span class="job-tag">${workplace}</span>
                <span class="job-tag">${experience}</span>
                <span class="job-tag job-tag--salary">${escapeHtml(job.salary)}</span>
            </div>
            <div class="job-card-bottom">
                <span class="job-posted">${escapeHtml(job.posted)} <span aria-hidden="true">·</span> ${escapeHtml(job.category)}</span>
                <button class="job-detail-link" type="button" data-view-job="${id}">View role <span aria-hidden="true">→</span></button>
            </div>
        </article>`;
}

function updateListingSource(response) {
    liveListings = response.source === "adzuna";
    elements.listingSource.textContent = liveListings
        ? "Live listings · Adzuna supported markets"
        : "Sample listings · live feed not configured";
    elements.listingSourceBadge.lastChild.textContent = liveListings
        ? " Live Adzuna listings"
        : " Sample listings";
    elements.listingNotice.textContent = response.notice;
    elements.workplaceFilters.hidden = liveListings;
    elements.experienceFilters.hidden = liveListings;
    elements.salarySortOption.hidden = liveListings;
    elements.salarySortOption.disabled = liveListings;
    elements.recommendedSortOption.hidden = liveListings;
    if (liveListings && elements.sortSelect.value !== "newest") {
        elements.sortSelect.value = "newest";
    }
}

function displayJobs(jobs, total, append = false) {
    jobs.forEach((job) => {
        const location = String(job.location || "")
            .replace(/\s+·\s+(?:Remote friendly|Remote|Hybrid|On-site)$/i, "")
            .trim();
        if (location) knownJobLocations.add(location);
    });
    currentJobs = append ? [...currentJobs, ...jobs] : jobs;
    const cards = jobs.map(renderJob).join("");
    if (append) {
        elements.jobList.insertAdjacentHTML("beforeend", cards);
    } else {
        elements.jobList.innerHTML = cards;
    }
    elements.resultsCount.innerHTML = `<strong>${total}</strong> ${total === 1 ? "opportunity" : "opportunities"} ${showSavedOnly ? "saved by you" : "to explore"}`;
    elements.emptyState.hidden = total > 0;
    if (total === 0) {
        if (showSavedOnly) {
            elements.emptyMessage.textContent = "No saved roles match your current search. Clear the filters or return to all opportunities.";
            elements.emptyClear.textContent = "Show all opportunities";
        } else if (liveListings) {
            elements.emptyMessage.textContent = "No active listings match these filters. Try a broader title or location.";
            elements.emptyClear.textContent = "Reset search";
        } else {
            elements.emptyMessage.textContent = "Live job listings are not connected. The sample set is limited and may not include your chosen role or location. Configure ADZUNA_APP_ID and ADZUNA_APP_KEY for real vacancies, or reset to browse the available samples.";
            elements.emptyClear.textContent = "Browse sample roles";
        }
    }
    elements.errorState.hidden = true;
    elements.loadMoreWrap.hidden = showSavedOnly || !hasMoreJobs;
}

function currentFiltersMatch(job) {
    const query = elements.roleSearch.value.trim().toLowerCase();
    const location = elements.locationSearch.value.trim().toLowerCase();
    const workplaceChecks = [...document.querySelectorAll('input[name="workplace"]:checked')].map((input) => input.value);
    const experienceChecks = [...document.querySelectorAll('input[name="experience"]:checked')].map((input) => input.value);
    const searchableText = [job.title, job.company, job.category, job.location, job.summary, ...job.skills].join(" ").toLowerCase();
    return (!query || searchableText.includes(query))
        && (!location || job.location.toLowerCase().includes(location))
        && (!elements.categoryFilter.value || job.category.toLowerCase().includes(elements.categoryFilter.value.trim().toLowerCase()))
        && (!elements.remoteFilter.checked || job.workplace === "Remote")
        && (workplaceChecks.length === 0 || workplaceChecks.includes(job.workplace))
        && (experienceChecks.length === 0 || experienceChecks.includes(job.experience));
}

function buildSearchParams(page) {
    const params = new URLSearchParams({
        page: String(page),
        size: String(pageSize),
        sort: elements.sortSelect.value
    });
    const query = elements.roleSearch.value.trim();
    const location = elements.locationSearch.value.trim();
    if (query) params.set("query", query);
    if (location) params.set("location", location);
    if (elements.categoryFilter.value.trim()) params.set("category", elements.categoryFilter.value.trim());
    if (!liveListings) {
        if (elements.remoteFilter.checked) params.set("remoteOnly", "true");
        document.querySelectorAll('input[name="workplace"]:checked').forEach((input) => params.append("workplace", input.value));
        document.querySelectorAll('input[name="experience"]:checked').forEach((input) => params.append("experience", input.value));
    }
    return params;
}

async function loadSavedJobs() {
    const response = await requestJson("/api/saved-jobs", { headers: visitorHeaders() });
    savedJobs = new Set(response.items.map((job) => job.id));
    updateSavedCount();
}

async function loadJobs(append = false) {
    if (append && (!hasMoreJobs || showSavedOnly || activeRequest)) return;
    if (activeRequest) activeRequest.abort();

    const controller = new AbortController();
    activeRequest = controller;
    const sequence = ++requestSequence;
    const page = append ? currentPage + 1 : 0;
    elements.errorState.hidden = true;
    if (append) elements.loadMore.disabled = true;

    try {
        if (showSavedOnly) {
            const response = await requestJson("/api/saved-jobs", {
                headers: visitorHeaders(),
                signal: controller.signal
            });
            if (sequence !== requestSequence) return;
            savedJobs = new Set(response.items.map((job) => job.id));
            const filtered = response.items.filter(currentFiltersMatch);
            if (elements.sortSelect.value === "salary") {
                filtered.sort((first, second) => second.salaryValue - first.salaryValue);
            } else {
                filtered.sort((first, second) => first.postedDays - second.postedDays);
            }
            currentPage = 0;
            hasMoreJobs = false;
            updateSavedCount();
            displayJobs(filtered, filtered.length);
            return;
        }

        const response = await requestJson(`/api/jobs?${buildSearchParams(page)}`, { signal: controller.signal });
        if (sequence !== requestSequence) return;
        updateListingSource(response);
        currentPage = response.page;
        hasMoreJobs = response.hasMore;
        displayJobs(response.items, response.total, append);
    } catch (error) {
        if (error.name === "AbortError" || sequence !== requestSequence) return;
        elements.jobList.replaceChildren();
        elements.resultsCount.textContent = "";
        elements.emptyState.hidden = true;
        elements.loadMoreWrap.hidden = true;
        elements.errorMessage.textContent = error.message || "Check that the application and database are running, then try again.";
        elements.errorState.hidden = false;
    } finally {
        if (sequence === requestSequence) {
            activeRequest = null;
            elements.loadMore.disabled = false;
        }
    }
}

function resetFilters() {
    elements.roleSearch.value = "";
    elements.locationSearch.value = "";
    elements.categoryFilter.value = "";
    elements.remoteFilter.checked = false;
    elements.sortSelect.value = "recommended";
    document.querySelectorAll('input[name="workplace"], input[name="experience"]').forEach((input) => {
        input.checked = false;
    });
    document.querySelectorAll(".search-chip").forEach((chip) => chip.classList.remove("is-active"));
    showSavedOnly = false;
    updateSavedCount();
    loadJobs();
}

function scheduleSearch() {
    window.clearTimeout(searchTimer);
    searchTimer = window.setTimeout(() => loadJobs(), 400);
}

function closeAutocomplete(control) {
    control.list.replaceChildren();
    control.list.hidden = true;
    control.input.setAttribute("aria-expanded", "false");
    control.input.removeAttribute("aria-activedescendant");
    control.matches = [];
    control.activeIndex = -1;
}

function renderAutocomplete(control) {
    const query = control.input.value.trim().toLowerCase();
    if (!query) {
        closeAutocomplete(control);
        return;
    }

    control.matches = control.getMatches(query).slice(0, 8);
    control.activeIndex = -1;
    if (!control.matches.length) {
        closeAutocomplete(control);
        return;
    }

    control.list.innerHTML = control.matches.map((entry, index) => `
        <button class="search-suggestion" type="button" role="option" tabindex="-1"
            id="${control.idPrefix}-${index}" data-suggestion-index="${index}" aria-selected="false">
            <span class="search-suggestion-label">${escapeHtml(entry.label)}</span>
            <span class="search-suggestion-group">${escapeHtml(entry.groupName || entry.type || "")}</span>
        </button>
    `).join("");
    control.list.hidden = false;
    control.input.setAttribute("aria-expanded", "true");
}

function setActiveAutocompleteSuggestion(control, index) {
    control.activeIndex = index;
    control.list.querySelectorAll("[role='option']").forEach((option, optionIndex) => {
        option.setAttribute("aria-selected", String(optionIndex === index));
    });
    if (index >= 0) {
        const activeOption = control.list.querySelector(`#${control.idPrefix}-${index}`);
        control.input.setAttribute("aria-activedescendant", activeOption.id);
        activeOption.scrollIntoView({ block: "nearest" });
    } else {
        control.input.removeAttribute("aria-activedescendant");
    }
}

function wireAutocomplete(control) {
    control.input.addEventListener("input", () => {
        renderAutocomplete(control);
        scheduleSearch();
    });
    control.input.addEventListener("focus", () => renderAutocomplete(control));
    control.input.addEventListener("keydown", (event) => {
        if (event.key === "Escape" && !control.list.hidden) {
            event.preventDefault();
            closeAutocomplete(control);
            return;
        }
        if (control.list.hidden) return;

        if (event.key === "ArrowDown" || event.key === "ArrowUp") {
            event.preventDefault();
            const count = control.matches.length;
            const nextIndex = event.key === "ArrowDown"
                ? (control.activeIndex + 1) % count
                : (control.activeIndex <= 0 ? count - 1 : control.activeIndex - 1);
            setActiveAutocompleteSuggestion(control, nextIndex);
        } else if (event.key === "Enter" && control.activeIndex >= 0) {
            event.preventDefault();
            control.select(control.matches[control.activeIndex]);
        }
    });
    control.list.addEventListener("mousedown", (event) => {
        if (event.target.closest("[data-suggestion-index]")) event.preventDefault();
    });
    control.list.addEventListener("click", (event) => {
        const option = event.target.closest("[data-suggestion-index]");
        if (!option) return;
        const entry = control.matches[Number(option.dataset.suggestionIndex)];
        if (entry) control.select(entry);
    });
    control.field.addEventListener("focusout", () => {
        window.setTimeout(() => {
            if (!control.field.contains(document.activeElement)) closeAutocomplete(control);
        }, 0);
    });
}

function selectCareerEntry(entry) {
    if (entry.type === "industry") {
        elements.categoryFilter.value = entry.label;
        elements.roleSearch.value = "";
    } else {
        elements.roleSearch.value = entry.type === "level"
            ? entry.label.replace(/\s+Level$/i, "")
            : entry.label;
        elements.categoryFilter.value = "";
    }
    document.querySelectorAll(".search-chip").forEach((chip) => chip.classList.remove("is-active"));
    showSavedOnly = false;
    updateSavedCount();
    closeAutocomplete(roleAutocomplete);
    loadJobs();
    document.getElementById("open-roles").scrollIntoView({ behavior: "smooth", block: "start" });
}

function selectLocation(entry) {
    elements.locationSearch.value = entry.label;
    closeAutocomplete(locationAutocomplete);
    loadJobs();
    document.getElementById("open-roles").scrollIntoView({ behavior: "smooth", block: "start" });
}

roleAutocomplete.getMatches = (query) => {
    const typeOrder = ["role", "industry", "skill", "level", "employment", "workstyle"];
    return careerCatalogEntries
        .filter((entry) => entry.label.toLowerCase().includes(query))
        .sort((first, second) => {
            const firstStartsWithQuery = first.label.toLowerCase().startsWith(query);
            const secondStartsWithQuery = second.label.toLowerCase().startsWith(query);
            if (firstStartsWithQuery !== secondStartsWithQuery) return firstStartsWithQuery ? -1 : 1;
            const typeDifference = typeOrder.indexOf(first.type) - typeOrder.indexOf(second.type);
            if (typeDifference !== 0) return typeDifference;
            return first.label.localeCompare(second.label);
        });
};
roleAutocomplete.select = selectCareerEntry;
locationAutocomplete.getMatches = (query) => [...knownJobLocations]
    .filter((location) => location.toLowerCase().includes(query))
    .sort((first, second) => first.localeCompare(second))
    .map((location) => ({ label: location, groupName: "Matching job location" }));
locationAutocomplete.select = selectLocation;

function openJobDetails(job) {
    const id = escapeHtml(job.id);
    elements.dialogContent.dataset.jobId = job.id;
    const applicationContent = job.sourceUrl
        ? `<a class="button button--primary" href="${escapeHtml(job.sourceUrl)}" target="_blank" rel="noopener noreferrer">Apply on ${escapeHtml(job.sourceName || "the original site")} <span aria-hidden="true">↗</span></a>`
        : `<button class="button button--primary" type="button" data-show-application>Apply for this role <span aria-hidden="true">→</span></button>`;
    const applicationNotice = job.sourceUrl
        ? `This listing is provided by ${escapeHtml(job.sourceName || "an external job source")}. Review details and apply on the original site.`
        : "Applications are stored in this local demo and are not sent to an employer.";
    const skillsContent = job.skills.length
        ? `<h3 class="dialog-section-title">A few things you’ll work with</h3>
           <div class="dialog-skills">${job.skills.map((skill) => `<span class="job-tag">${escapeHtml(skill)}</span>`).join("")}</div>`
        : "";
    const applicationForm = job.sourceUrl ? "" : `
        <form class="application-form" id="application-form" hidden>
            <h3>Tell us a little about you</h3>
            <p class="application-form-intro">This sample application is stored in your local CareerMatch database. It won’t be sent to a real employer.</p>
            <div class="form-field">
                <label for="applicant-name">Full name <span aria-hidden="true">*</span></label>
                <input id="applicant-name" name="applicantName" autocomplete="name" maxlength="120" required>
            </div>
            <div class="form-field">
                <label for="applicant-email">Email address <span aria-hidden="true">*</span></label>
                <input id="applicant-email" name="email" type="email" autocomplete="email" maxlength="254" required>
            </div>
            <div class="form-field">
                <label for="applicant-phone">Phone number <span aria-hidden="true">*</span></label>
                <input id="applicant-phone" name="phone" type="tel" inputmode="tel" autocomplete="tel" maxlength="30"
                    pattern="\\+?(?:[0-9][\\s().-]*){7,15}" title="Enter a phone number with 7 to 15 digits." required>
            </div>
            <div class="form-field">
                <label for="applicant-resume">CV (PDF only, up to 5 MB) <span class="field-optional">(optional)</span></label>
                <input id="applicant-resume" name="resume" type="file" accept=".pdf,application/pdf">
            </div>
            <div class="form-field">
                <label for="applicant-portfolio">Portfolio or LinkedIn URL <span class="field-optional">(optional)</span></label>
                <input id="applicant-portfolio" name="portfolioUrl" type="url" maxlength="500" placeholder="https://">
            </div>
            <div class="form-field">
                <label for="applicant-cover-letter">A note for the team <span class="field-optional">(optional)</span></label>
                <textarea id="applicant-cover-letter" name="coverLetter" maxlength="4000" placeholder="What makes this role interesting to you?"></textarea>
            </div>
            <label class="consent-row">
                <input name="storageConsent" type="checkbox" required>
                <span>I understand this demo saves my details in a local database and does not send them to an employer.</span>
            </label>
            <button class="button button--primary" type="submit">Save demo application</button>
            <p class="application-feedback" id="application-feedback" aria-live="polite"></p>
        </form>`;
    elements.dialogCompanyMark.className = `company-mark dialog-company-mark company-mark--${escapeHtml(job.markStyle)}`;
    elements.dialogCompanyMark.textContent = job.mark;
    elements.dialogContent.innerHTML = `
        <p class="dialog-company">${escapeHtml(job.company)} · ${escapeHtml(job.location)}</p>
        <h2 class="dialog-title" id="dialog-title">${escapeHtml(job.title)}</h2>
        <div class="dialog-meta">
            <span class="job-tag">${escapeHtml(job.type)}</span>
            <span class="job-tag">${job.workplace === "Not specified" ? "Work style not listed" : escapeHtml(job.workplace)}</span>
            <span class="job-tag">${job.experience === "Entry" ? "Early career" : job.experience === "Not specified" ? "Experience not listed" : `${escapeHtml(job.experience)}-level`}</span>
            <span class="job-tag job-tag--salary">${escapeHtml(job.salary)}</span>
        </div>
        <h3 class="dialog-section-title">About the role</h3>
        <p class="dialog-description">${escapeHtml(job.description)}</p>
        ${skillsContent}
        <div class="dialog-actions">
            ${applicationContent}
            <button class="button button--outline" type="button" data-save-job="${id}" aria-pressed="${savedJobs.has(job.id)}">${savedJobs.has(job.id) ? "Saved" : "Save for later"}</button>
        </div>
        <p class="dialog-feedback">${applicationNotice}</p>
        ${applicationForm}`;
    elements.jobDialog.showModal();
}

async function toggleSavedJob(jobId, button) {
    const wasSaved = savedJobs.has(jobId);
    button.disabled = true;
    try {
        await requestJson(`/api/saved-jobs/${encodeURIComponent(jobId)}`, {
            method: wasSaved ? "DELETE" : "PUT",
            headers: visitorHeaders()
        });
        if (wasSaved) {
            savedJobs.delete(jobId);
            showToast("Removed from your saved jobs.");
        } else {
            savedJobs.add(jobId);
            showToast("Saved to your CareerMatch account on this browser.");
        }
        updateSavedCount();
        await loadJobs();
        const dialogSaveButton = elements.dialogContent.querySelector("[data-save-job]");
        if (dialogSaveButton && dialogSaveButton.dataset.saveJob === jobId) {
            dialogSaveButton.setAttribute("aria-pressed", String(savedJobs.has(jobId)));
            dialogSaveButton.textContent = savedJobs.has(jobId) ? "Saved" : "Save for later";
        }
    } catch (error) {
        showToast(error.message || "Could not update saved jobs. Please try again.");
    } finally {
        button.disabled = false;
    }
}

async function submitApplication(form) {
    const jobId = elements.dialogContent.dataset.jobId;
    const feedback = document.getElementById("application-feedback");
    const submitButton = form.querySelector('button[type="submit"]');
    const formData = new FormData(form);
    const resume = formData.get("resume");
    const application = {
        applicantName: formData.get("applicantName"),
        email: formData.get("email"),
        phone: formData.get("phone"),
        portfolioUrl: formData.get("portfolioUrl"),
        coverLetter: formData.get("coverLetter")
    };

    feedback.dataset.state = "";
    feedback.textContent = "";
    submitButton.disabled = true;
    try {
        await validateResume(resume);
        const requestBody = new FormData();
        requestBody.append("application", new Blob([JSON.stringify(application)], { type: "application/json" }));
        if (resume instanceof File && resume.name) {
            requestBody.append("resume", resume);
        }
        const response = await requestJson(`/api/jobs/${encodeURIComponent(jobId)}/applications`, {
            method: "POST",
            body: requestBody
        });
        feedback.textContent = response.message;
        feedback.dataset.state = "success";
        form.reset();
    } catch (error) {
        feedback.dataset.state = "error";
        feedback.textContent = error.message || "We couldn’t save your application. Please try again.";
    } finally {
        submitButton.disabled = false;
    }
}

async function validateResume(file) {
    if (!file || !file.name) return;
    if (!file.name.toLowerCase().endsWith(".pdf")) {
        throw new Error("Please choose a PDF file for your CV.");
    }
    if (file.size > maxResumeBytes) {
        throw new Error("Your CV must be 5 MB or smaller.");
    }
    const header = new TextDecoder().decode(await file.slice(0, 5).arrayBuffer());
    if (header !== "%PDF-") {
        throw new Error("The selected file does not appear to be a valid PDF.");
    }
}

function renderCareerCatalog() {
    const filter = elements.careerCatalogSearch.value.trim().toLowerCase();
    const visibleEntries = careerCatalogEntries.filter((entry) => (
        !filter
        || entry.label.toLowerCase().includes(filter)
        || entry.groupName.toLowerCase().includes(filter)
        || entry.type.toLowerCase().includes(filter)
    ));
    const groups = new Map();
    visibleEntries.forEach((entry) => {
        const group = groups.get(entry.groupName) || [];
        group.push(entry);
        groups.set(entry.groupName, group);
    });

    elements.careerCatalogCount.textContent = filter
        ? `${visibleEntries.length} of ${careerCatalogEntries.length} entries`
        : `${careerCatalogEntries.length} searchable entries`;
    elements.careerCatalogGroups.innerHTML = groups.size
        ? [...groups.entries()].map(([groupName, entries]) => `
            <details class="career-catalog-group"${filter ? " open" : ""}>
                <summary>${escapeHtml(groupName)} <span>${entries.length}</span></summary>
                <div class="career-catalog-items">
                    ${entries.map((entry) => `
                        <button class="career-catalog-item" type="button"
                            data-catalog-type="${escapeHtml(entry.type)}"
                            data-catalog-label="${escapeHtml(entry.label)}">${escapeHtml(entry.label)}</button>
                    `).join("")}
                </div>
            </details>
        `).join("")
        : '<p class="career-catalog-empty">No catalog entries match that search.</p>';
}

async function loadCareerCatalog() {
    const entries = await requestJson("/api/career-catalog");
    if (!Array.isArray(entries)) {
        throw new Error("The career catalog response was invalid.");
    }
    careerCatalogEntries = entries;
    elements.industrySuggestions.innerHTML = entries
        .filter((entry) => entry.type === "industry")
        .map((entry) => `<option value="${escapeHtml(entry.label)}"></option>`)
        .join("");
    elements.careerCatalogError.hidden = true;
    renderCareerCatalog();
}

elements.careerCatalogSearch.addEventListener("input", renderCareerCatalog);
elements.careerCatalogGroups.addEventListener("click", (event) => {
    const entryButton = event.target.closest("[data-catalog-label]");
    if (!entryButton) return;

    const type = entryButton.dataset.catalogType;
    const label = entryButton.dataset.catalogLabel;
    selectCareerEntry({ type, label });
});

elements.searchForm.addEventListener("submit", (event) => {
    event.preventDefault();
    window.clearTimeout(searchTimer);
    closeAutocomplete(roleAutocomplete);
    closeAutocomplete(locationAutocomplete);
    loadJobs();
    document.getElementById("open-roles").scrollIntoView({ behavior: "smooth", block: "start" });
});
wireAutocomplete(roleAutocomplete);
wireAutocomplete(locationAutocomplete);
elements.categoryFilter.addEventListener("input", scheduleSearch);
elements.remoteFilter.addEventListener("change", () => loadJobs());
elements.sortSelect.addEventListener("change", () => loadJobs());
document.querySelectorAll('input[name="workplace"], input[name="experience"]').forEach((input) => {
    input.addEventListener("change", () => loadJobs());
});

document.querySelectorAll(".search-chip").forEach((chip) => {
    chip.addEventListener("click", () => {
        elements.roleSearch.value = chip.dataset.query;
        document.querySelectorAll(".search-chip").forEach((item) => item.classList.toggle("is-active", item === chip));
        loadJobs();
        document.getElementById("open-roles").scrollIntoView({ behavior: "smooth", block: "start" });
    });
});

document.getElementById("clear-filters").addEventListener("click", resetFilters);
document.getElementById("empty-clear").addEventListener("click", resetFilters);
document.getElementById("retry-jobs").addEventListener("click", () => loadJobs());
elements.loadMore.addEventListener("click", () => loadJobs(true));

elements.jobList.addEventListener("click", (event) => {
    const saveButton = event.target.closest("[data-save-job]");
    if (saveButton) {
        toggleSavedJob(saveButton.dataset.saveJob, saveButton);
        return;
    }
    const viewButton = event.target.closest("[data-view-job]");
    if (viewButton) {
        const job = currentJobs.find((item) => item.id === viewButton.dataset.viewJob);
        if (job) openJobDetails(job);
    }
});

elements.dialogContent.addEventListener("click", (event) => {
    const saveButton = event.target.closest("[data-save-job]");
    if (saveButton) {
        toggleSavedJob(saveButton.dataset.saveJob, saveButton);
        return;
    }
    if (event.target.closest("[data-show-application]")) {
        const form = elements.dialogContent.querySelector("#application-form");
        form.hidden = false;
        elements.dialogContent.dataset.jobId = elements.dialogContent.querySelector("[data-save-job]").dataset.saveJob;
        form.querySelector("input[name='applicantName']").focus();
    }
});

elements.dialogContent.addEventListener("submit", (event) => {
    if (event.target.matches("#application-form")) {
        event.preventDefault();
        submitApplication(event.target);
    }
});

document.getElementById("copyright-year").textContent = String(new Date().getFullYear());

elements.savedToggle.addEventListener("click", () => {
    showSavedOnly = !showSavedOnly;
    updateSavedCount();
    loadJobs();
    document.getElementById("open-roles").scrollIntoView({ behavior: "smooth", block: "start" });
});

elements.mobileSavedToggle.addEventListener("click", () => {
    showSavedOnly = !showSavedOnly;
    updateSavedCount();
    loadJobs();
    elements.mobileMenu.hidden = true;
    elements.menuToggle.setAttribute("aria-expanded", "false");
    elements.menuToggle.setAttribute("aria-label", "Open navigation");
    document.getElementById("open-roles").scrollIntoView({ behavior: "smooth", block: "start" });
});

document.getElementById("dialog-close").addEventListener("click", () => elements.jobDialog.close());
elements.jobDialog.addEventListener("click", (event) => {
    if (event.target === elements.jobDialog) elements.jobDialog.close();
});
elements.menuToggle.addEventListener("click", () => {
    const expanded = elements.menuToggle.getAttribute("aria-expanded") === "true";
    elements.menuToggle.setAttribute("aria-expanded", String(!expanded));
    elements.menuToggle.setAttribute("aria-label", expanded ? "Open navigation" : "Close navigation");
    elements.mobileMenu.hidden = expanded;
});
elements.mobileMenu.addEventListener("click", (event) => {
    if (event.target.closest("a")) {
        elements.mobileMenu.hidden = true;
        elements.menuToggle.setAttribute("aria-expanded", "false");
        elements.menuToggle.setAttribute("aria-label", "Open navigation");
    }
});

requestJson("/api/health")
    .then((health) => {
        const isHealthy = health.status === "UP" && health.database === "UP";
        elements.apiIndicator.dataset.state = isHealthy ? "up" : "down";
        elements.apiStatusText.textContent = isHealthy ? "Database connected" : "Database unavailable";
    })
    .catch(() => {
        elements.apiIndicator.dataset.state = "down";
        elements.apiStatusText.textContent = "Database unavailable";
    });

loadSavedJobs()
    .catch((error) => showToast(error.message || "Saved jobs are unavailable."))
    .finally(() => loadJobs());

loadCareerCatalog().catch((error) => {
    elements.careerCatalogGroups.replaceChildren();
    elements.careerCatalogCount.textContent = "Catalog unavailable";
    elements.careerCatalogError.textContent = error.message || "Could not load the career catalog.";
    elements.careerCatalogError.hidden = false;
});
