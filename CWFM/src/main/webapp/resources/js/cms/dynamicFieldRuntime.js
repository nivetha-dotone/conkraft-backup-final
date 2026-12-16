
var dynamicMandatoryContextPath =
    window.CWFM_CONTEXT_PATH || "/CWFM";

// Keep configuration status separately for each page root.
var dynamicMandatoryPageStates = new WeakMap();


/*
 * Find the module root and load its configuration.
 *
 * The JSP root must have:
 * data-module-code="BILL_VERIFICATION"
 */
function initializeDynamicMandatoryFields(containerId) {

    var container = document.getElementById(containerId);

    if (!container) {
        console.error("Page container not found:", containerId);
        return;
    }

    var root = container.querySelector("[data-module-code]");

    // Also support the case where container itself is the module root.
    if (!root && container.hasAttribute("data-module-code")) {
        root = container;
    }

    if (!root) {
        console.error("Dynamic module code is missing from the page.");
        return;
    }

    var moduleCode = root.getAttribute("data-module-code");

    if (!moduleCode || !moduleCode.trim()) {
        console.error("Invalid dynamic module code.");
        return;
    }

    moduleCode = moduleCode.trim();

    // Mark the configuration as loading.
    dynamicMandatoryPageStates.set(root, {
        status: "loading",
        message: "Loading field configuration..."
    });

    resetDynamicMandatoryFields(root);

    showDynamicConfigurationStatus(
        root,
        "Loading field configuration...",
        false
    );

    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function () {

        if (xhr.readyState !== 4) {
            return;
        }

        if (xhr.status === 200) {

            try {

                var fields = JSON.parse(xhr.responseText);

                if (!Array.isArray(fields)) {
                    throw new Error("Invalid field configuration response.");
                }

                // Apply all configuration.
                applyDynamicMandatoryConfiguration(root, fields);

                dynamicMandatoryPageStates.set(root, {
                    status: "loaded",
                    message: ""
                });

                showDynamicConfigurationStatus(root, "", true);

                console.log(
                    "Dynamic field configuration loaded:",
                    moduleCode,
                    fields
                );

            } catch (error) {

                console.error(
                    "Error processing dynamic field configuration:",
                    error
                );

                dynamicMandatoryPageStates.set(root, {
                    status: "error",
                    message: "Unable to process field configuration."
                });

                showDynamicConfigurationStatus(
                    root,
                    "Unable to load field configuration. Please refresh the page or contact support.",
                    false
                );
            }

        } else {

            console.error(
                "Configuration API failed:",
                xhr.status,
                xhr.responseText
            );

            dynamicMandatoryPageStates.set(root, {
                status: "error",
                message: "Unable to load field configuration."
            });

            showDynamicConfigurationStatus(
                root,
                "Unable to load field configuration. Please try again.",
                false
            );
        }
    };

    xhr.open(
        "GET",
        dynamicMandatoryContextPath +
        "/dynamicFieldConfiguration/getConfigurationByModuleCode/" +
        encodeURIComponent(moduleCode),
        true
    );

    xhr.send();
}


/*
 * Configuration status displayed inside the page.
 */
function showDynamicConfigurationStatus(root, message, success) {

    var status = root.querySelector(".dynamic-config-status");

    if (!status) {

        status = document.createElement("div");

        status.className = "dynamic-config-status";

        root.insertBefore(status, root.firstChild);
    }

    status.textContent = message;

    status.style.display = message ? "block" : "none";

    status.className = success
        ? "dynamic-config-status text-success"
        : "dynamic-config-status text-danger";
}


/*
 * Reset only dynamic validation elements and attributes.
 */
function resetDynamicMandatoryFields(root) {

    root.querySelectorAll(".dynamic-required-star").forEach(
        function (star) {
            star.remove();
        }
    );

    root.querySelectorAll(".dynamic-field-error").forEach(
        function (error) {
            error.remove();
        }
    );

    root.querySelectorAll(".dynamic-field-invalid").forEach(
        function (element) {
            element.classList.remove("dynamic-field-invalid");
        }
    );

    root.querySelectorAll("[data-dynamic-mandatory]").forEach(
        function (element) {
            element.removeAttribute("data-dynamic-mandatory");
            element.removeAttribute("data-dynamic-regex");
            element.removeAttribute("data-dynamic-field-name");
            element.removeAttribute("data-dynamic-validation-message");
        }
    );

    root.querySelectorAll("[data-dynamic-regex]").forEach(
        function (element) {
            element.removeAttribute("data-dynamic-regex");
        }
    );
}


/*
 * Apply mandatory and regex configuration.
 *
 * FIELD_CODE must match the existing HTML element ID.
 */
function applyDynamicMandatoryConfiguration(root, fields) {

    fields.forEach(function (field) {

        if (!field.fieldCode) {
            console.warn("Field code is missing:", field);
            return;
        }

       var fieldId = String(field.htmlElementId || "").trim();

if (!fieldId) {
    console.warn("HTML element ID is missing:", field);
    return;
}

var element = root.querySelector("#" + CSS.escape(fieldId));

        if (!element || !root.contains(element)) {

            console.warn(
                "Configured HTML element not found:",
                fieldId
            );

            return;
        }

        var mandatory =
            field.mandatory === true ||
            field.mandatory === 1 ||
            field.mandatory === "1" ||
            String(field.mandatory).toLowerCase() === "true";

        element.setAttribute(
            "data-dynamic-mandatory",
            mandatory ? "true" : "false"
        );

        element.setAttribute(
            "data-dynamic-field-name",
            field.fieldName || fieldId
        );

        if (field.regexPattern &&
            String(field.regexPattern).trim() !== "") {

            element.setAttribute(
                "data-dynamic-regex",
                String(field.regexPattern)
            );
        }

        if (field.validationMessage) {

            element.setAttribute(
                "data-dynamic-validation-message",
                String(field.validationMessage)
            );
        }

        var label = findDynamicFieldLabel(root, element);

        if (label) {
            updateDynamicMandatoryStar(label, mandatory);
        }

        // Install event handlers once for this root.
        installDynamicFieldEvents(root);
    });
}


/*
 * Find the existing field label.
 */
function findDynamicFieldLabel(root, element) {

    if (element.id) {

        var labels = root.querySelectorAll("label[for]");

        for (var i = 0; i < labels.length; i++) {

            if (labels[i].htmlFor === element.id) {
                return labels[i];
            }
        }
    }

    var parentLabel = element.closest("label");

    if (parentLabel && root.contains(parentLabel)) {
        return parentLabel;
    }

    // Support existing table-based JSP layout.
    var row = element.closest("tr");

    if (row) {

        var cell = element.closest("td");

        if (cell) {

            var cells = Array.prototype.slice.call(row.children);
            var cellIndex = cells.indexOf(cell);

            for (var i = cellIndex - 1; i >= 0; i--) {

                if (cells[i].tagName === "TH") {

                    var label = cells[i].querySelector("label");

                    if (label) {
                        return label;
                    }

                    // Some existing JSPs have plain text in TH.
                    return cells[i];
                }
            }
        }
    }

    var formGroup = element.closest(".form-group");

    if (formGroup && root.contains(formGroup)) {

        var groupLabel = formGroup.querySelector("label");

        if (groupLabel) {
            return groupLabel;
        }
    }

    return null;
}


/*
 * Add/remove the dynamic required star.
 */
function updateDynamicMandatoryStar(label, mandatory) {

    var existing = label.querySelector(".dynamic-required-star");

    if (mandatory && !existing) {

        var star = document.createElement("span");

        star.className = "dynamic-required-star";
        star.textContent = " *";
        star.style.color = "red";
        star.style.fontWeight = "bold";
        star.setAttribute("aria-hidden", "true");

        label.appendChild(star);
    }

    if (!mandatory && existing) {
        existing.remove();
    }
}


/*
 * Install event delegation once.
 * Clear a field's old error when the user edits it.
 */
function installDynamicFieldEvents(root) {

    if (root.dataset.dynamicEventsInstalled === "true") {
        return;
    }

    root.dataset.dynamicEventsInstalled = "true";

    root.addEventListener("input", function (event) {

        var element = event.target;

        if (element && element.hasAttribute("data-dynamic-mandatory")) {
            clearDynamicFieldError(element);
        }
    });

    root.addEventListener("change", function (event) {

        var element = event.target;

        if (element && element.hasAttribute("data-dynamic-mandatory")) {
            clearDynamicFieldError(element);
        }
    });
}


/*
 * Validate dynamic configuration before existing validations.
 *
 * Returns false when configuration is loading or failed.
 */
function validateDynamicMandatoryFields(containerId) {

    var container = document.getElementById(containerId);

    if (!container) {
        console.error("Dynamic validation container not found.");
        return false;
    }

    var root = container.querySelector("[data-module-code]");

    if (!root && container.hasAttribute("data-module-code")) {
        root = container;
    }

    if (!root) {
        console.error("Dynamic module root not found.");
        return false;
    }

    var state = dynamicMandatoryPageStates.get(root);

    if (!state || state.status !== "loaded") {

        showDynamicConfigurationStatus(
            root,
            state && state.status === "loading"
                ? "Field configuration is still loading. Please wait."
                : "Field configuration is unavailable. Please reload the page.",
            false
        );

        return false;
    }

    var controls = root.querySelectorAll(
        '[data-dynamic-mandatory="true"]'
    );

    var valid = true;
    var firstInvalid = null;

    var processedGroups = new Set();

    controls.forEach(function (element) {

        if (element.disabled ||
            element.type === "hidden") {
            return;
        }

        // Avoid validating the same radio/checkbox group repeatedly.
        var isGroup =
            element.type === "radio" ||
            element.type === "checkbox";

        var groupKey = isGroup
            ? element.type + "_" + (element.name || element.id)
            : null;

        if (groupKey && processedGroups.has(groupKey)) {
            return;
        }

        if (groupKey) {
            processedGroups.add(groupKey);
        }

        clearDynamicFieldError(element);

        var fieldName =
            element.getAttribute("data-dynamic-field-name") ||
            element.id ||
            "Field";

        var value = element.value == null
            ? ""
            : String(element.value).trim();

        var missing = false;

        if (isGroup) {

            var group = Array.from(
                root.querySelectorAll("input")
            ).filter(function (item) {

                return item.type === element.type &&
                    item.name === element.name &&
                    item.hasAttribute("data-dynamic-mandatory") &&
                    !item.disabled;
            });

            if (!element.name) {
                group = [element];
            }

            missing = !group.some(function (item) {
                return item.checked;
            });

        } else if (element.type === "file") {

            missing =
                !element.files ||
                element.files.length === 0;

        } else {

            missing = value === "";
        }

        // Required validation.
        if (missing) {

            valid = false;

            if (!firstInvalid) {
                firstInvalid = element;
            }

            showDynamicFieldError(
                element,
                fieldName + " is required."
            );

            return;
        }

        // Regex validation: only validate non-empty values.
        var regexPattern = element.getAttribute("data-dynamic-regex");

        if (regexPattern && value !== "" &&
            element.type !== "file" &&
            element.type !== "checkbox" &&
            element.type !== "radio") {

            try {

                var regex = new RegExp(regexPattern);

                if (!regex.test(value)) {

                    valid = false;

                    if (!firstInvalid) {
                        firstInvalid = element;
                    }

                    var message =
                        element.getAttribute(
                            "data-dynamic-validation-message"
                        ) ||
                        "Please enter a valid " + fieldName + ".";

                    showDynamicFieldError(element, message);
                }

            } catch (error) {

                console.error(
                    "Invalid regex configuration for:",
                    fieldName,
                    regexPattern,
                    error
                );

                valid = false;

                if (!firstInvalid) {
                    firstInvalid = element;
                }

                showDynamicFieldError(
                    element,
                    "Invalid validation configuration for " +
                    fieldName + ". Please contact support."
                );
            }
        }
    });

    if (firstInvalid) {

        // Open the tab containing the invalid field.
        var tab = firstInvalid.closest(".tab-content");

        if (tab && typeof showTabOther === "function") {
            showTabOther(tab.id);
        }

        firstInvalid.focus();
    }

    return valid;
}


/*
 * Show inline error message.
 */
function showDynamicFieldError(element, message) {

    if (!element) {
        return;
    }

    clearDynamicFieldError(element);

    const error = document.createElement("span");

    error.className = "dynamic-field-error";
    error.textContent = message;

    element.classList.add("dynamic-field-invalid");

    // Find helper text immediately following the input
    let helperText = element.nextElementSibling;

    while (helperText) {

        if (
            helperText.matches(
                ".form-text, .field-help, .help-text, small.text-muted"
            )
        ) {
            break;
        }

        helperText = helperText.nextElementSibling;
    }

    // Insert error below helper text
    if (helperText) {
        helperText.insertAdjacentElement("afterend", error);
    } else {
        element.insertAdjacentElement("afterend", error);
    }
}


/*
 * Clear inline error.
 */
function clearDynamicFieldError(element) {

    element.classList.remove("dynamic-field-invalid");

    var next = element.nextElementSibling;

    if (next &&
        next.classList.contains("dynamic-field-error")) {

        next.remove();
    }
}

function addMandatoryFieldStars(containerId) {

    var container = document.getElementById(containerId);

    if (!container) {
        return;
    }

    var root = container.querySelector("[data-module-code]");

    if (!root && container.hasAttribute("data-module-code")) {
        root = container;
    }

    if (!root) {
        console.error("Dynamic module root not found.");
        return;
    }

    var fields = root.querySelectorAll("[data-dynamic-mandatory]");

    fields.forEach(function(field) {

        var mandatory =
            field.getAttribute("data-dynamic-mandatory") === "true";

        var label = findDynamicFieldLabel(root, field);

        if (label) {
            updateDynamicMandatoryStar(label, mandatory);
        }
    });
}
