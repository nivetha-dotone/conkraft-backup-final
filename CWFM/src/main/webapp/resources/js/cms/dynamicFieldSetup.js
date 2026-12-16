
var dynamicFieldSetupContextPath = window.CWFM_CONTEXT_PATH || "/CWFM";

/* =========================================
   MODULE SETUP
========================================= */

function saveModule() {

    var moduleCode = document.getElementById("moduleCode").value.trim();
    var moduleName = document.getElementById("moduleName").value.trim();

    var messageElement = document.getElementById("moduleMessage");

    messageElement.innerHTML = "";

    if (moduleCode === "" || moduleName === "") {
        showSetupMessage("moduleMessage",
            "Please enter Module Code and Module Name.", false);
        return;
    }

    var data = {
        moduleCode: moduleCode,
        moduleName: moduleName
    };

    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function () {

        if (xhr.readyState === 4) {

            if (xhr.status === 200) {

                try {
                    var response = JSON.parse(xhr.responseText);

                    if (response.success === true) {

                        showSetupMessage(
                            "moduleMessage",
                            response.message || "Module created successfully.",
                            true
                        );

                        document.getElementById("moduleCode").value = "";
                        document.getElementById("moduleName").value = "";
                        
                           loadCommonList('/dynamicFieldConfiguration/moduleSetup','Module Field Setup');

                    } else {

                        showSetupMessage(
                            "moduleMessage",
                            response.message || "Unable to create module.",
                            false
                        );
                    }

                } catch (e) {

                    showSetupMessage(
                        "moduleMessage",
                        "Invalid response received from server.",
                        false
                    );
                }

            } else {

                showSetupMessage(
                    "moduleMessage",
                    getAjaxErrorMessage(xhr),
                    false
                );
            }
        }
    };

    xhr.open(
        "POST",
        dynamicFieldSetupContextPath + "/dynamicFieldConfiguration/saveModule",
        true
    );

    xhr.setRequestHeader("Content-Type", "application/json");

    setDynamicFieldSetupCsrfToken(xhr);

    xhr.send(JSON.stringify(data));
}


/* =========================================
   TAB SETUP
========================================= */

function saveTab() {

    var moduleId = document.getElementById("tabModuleId").value;
    var tabCode = document.getElementById("tabCode").value.trim();
    var tabName = document.getElementById("tabName").value.trim();
    var tabOrder = document.getElementById("tabOrder").value.trim();

    document.getElementById("tabMessage").innerHTML = "";

    if (moduleId === "" || tabCode === "" || tabName === "") {

        showSetupMessage(
            "tabMessage",
            "Please select Module and enter Tab Code and Tab Name.",
            false
        );
        return;
    }

    var data = {
        moduleId: moduleId,
        tabCode: tabCode,
        tabName: tabName,
        tabOrder: tabOrder === "" ? null : Number(tabOrder)
    };

    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function () {

        if (xhr.readyState === 4) {

            if (xhr.status === 200) {

                try {
                    var response = JSON.parse(xhr.responseText);

                    if (response.success === true) {

                        showSetupMessage(
                            "tabMessage",
                            response.message || "Tab created successfully.",
                            true
                        );

                        document.getElementById("tabCode").value = "";
                        document.getElementById("tabName").value = "";
                        document.getElementById("tabOrder").value = "";
                        
                        loadCommonList('/dynamicFieldConfiguration/moduleSetup','Module Field Setup');

                    } else {

                        showSetupMessage(
                            "tabMessage",
                            response.message || "Unable to create tab.",
                            false
                        );
                    }

                } catch (e) {

                    showSetupMessage(
                        "tabMessage",
                        "Invalid response received from server.",
                        false
                    );
                }

            } else {

                showSetupMessage(
                    "tabMessage",
                    getAjaxErrorMessage(xhr),
                    false
                );
            }
        }
    };

    xhr.open(
        "POST",
        dynamicFieldSetupContextPath + "/dynamicFieldConfiguration/saveTab",
        true
    );

    xhr.setRequestHeader("Content-Type", "application/json");

    setDynamicFieldSetupCsrfToken(xhr);

    xhr.send(JSON.stringify(data));
}


/* =========================================
   FIELD SETUP
========================================= */

function saveField() {
   var moduleId = document.getElementById("fieldModuleId").value;
    var fieldCode = document.getElementById("fieldCode").value.trim();
    var fieldName = document.getElementById("fieldName").value.trim();
    var htmlElementId = document.getElementById("htmlElementId").value.trim();
    var inputType = document.getElementById("inputType").value;
    var regexPattern = document.getElementById("regexPattern").value.trim();
    var regexErrorMessage = document.getElementById("regexErrorMessage").value.trim();
    var maxLength = document.getElementById("maxLength").value.trim();

    document.getElementById("fieldMessage").innerHTML = "";

    if ( moduleId === "" || fieldCode === "" || fieldName === "" ||
        htmlElementId === "" || inputType === "") {

        showSetupMessage(
            "fieldMessage",
            "Please enter all required Field details.",
            false
        );
        return;
    }

    if (regexPattern !== "") {

        try {
            new RegExp(regexPattern);
        } catch (e) {

            showSetupMessage(
                "fieldMessage",
                "Please enter a valid Regex Pattern.",
                false
            );
            return;
        }
    }

    if (maxLength !== "" &&
        (!Number.isInteger(Number(maxLength)) || Number(maxLength) <= 0)) {

        showSetupMessage(
            "fieldMessage",
            "Maximum Length must be a positive whole number.",
            false
        );
        return;
    }

    var data = {
        moduleId: Number(moduleId),
        fieldCode: fieldCode,
        fieldName: fieldName,
        htmlElementId: htmlElementId,
        inputType: inputType,
        regexPattern: regexPattern,
        regexErrorMessage: regexErrorMessage,
        maxLength: maxLength === "" ? null : Number(maxLength)
    };

    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function () {

        if (xhr.readyState === 4) {

            if (xhr.status === 200) {

                try {
                    var response = JSON.parse(xhr.responseText);

                    if (response.success === true) {

                        showSetupMessage(
                            "fieldMessage",
                            response.message || "Field created successfully.",
                            true
                        );
                        document.getElementById("fieldModuleId").value = "";
                        document.getElementById("fieldCode").value = "";
                        document.getElementById("fieldName").value = "";
                        document.getElementById("htmlElementId").value = "";
                        document.getElementById("inputType").value = "";
                        document.getElementById("regexPattern").value = "";
                        document.getElementById("regexErrorMessage").value = "";
                        document.getElementById("maxLength").value = "";
                        
                        loadCommonList('/dynamicFieldConfiguration/moduleSetup','Module Field Setup');

                    } else {

                        showSetupMessage(
                            "fieldMessage",
                            response.message || "Unable to create field.",
                            false
                        );
                    }

                } catch (e) {

                    showSetupMessage(
                        "fieldMessage",
                        "Invalid response received from server.",
                        false
                    );
                }

            } else {

                showSetupMessage(
                    "fieldMessage",
                    getAjaxErrorMessage(xhr),
                    false
                );
            }
        }
    };

    xhr.open(
        "POST",
        dynamicFieldSetupContextPath + "/dynamicFieldConfiguration/saveField",
        true
    );

    xhr.setRequestHeader("Content-Type", "application/json");

    setDynamicFieldSetupCsrfToken(xhr);

    xhr.send(JSON.stringify(data));
}


/* =========================================
   LOAD TABS FOR SELECTED MODULE
   Uses tabs already rendered by JSP.
   No AJAX call required.
========================================= */

function loadTabsForMapping() {

    const moduleId = document.getElementById("mappingModuleId").value;

    const tabSelect = document.getElementById("mappingTabId");
    const fieldSelect = document.getElementById("mappingFieldId");

    const message = document.getElementById("mappingMessage");

    // Clear previous selections and messages
    tabSelect.value = "";
    fieldSelect.innerHTML =
        '<option value="">Select Module First</option>';

    message.textContent = "";
    message.className = "setup-message";

    // No module selected
    if (!moduleId) {

        filterMappingTabs("");

        return;
    }

    // Filter tabs based on selected module
    filterMappingTabs(moduleId);

    // Show loading message
    fieldSelect.innerHTML =
        '<option value="">Loading fields...</option>';

    const xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function () {

        if (xhr.readyState !== 4) {
            return;
        }

        if (xhr.status === 200) {

            try {

                const fields = JSON.parse(xhr.responseText);

                fieldSelect.innerHTML =
                    '<option value="">Select Field</option>';

                if (!Array.isArray(fields) || fields.length === 0) {

                    fieldSelect.innerHTML =
                        '<option value="">No fields mapped to this module</option>';

                    return;
                }

                fields.forEach(function (field) {

                    const option = document.createElement("option");

                    option.value = field.fieldId;
                    option.textContent = field.fieldName;

                    fieldSelect.appendChild(option);
                });

            } catch (error) {

                console.error("Field response parsing error:", error);

                fieldSelect.innerHTML =
                    '<option value="">Unable to load fields</option>';
            }

        } else {

            console.error("Unable to load fields:", xhr.status, xhr.responseText);

            fieldSelect.innerHTML =
                '<option value="">Unable to load fields</option>';
        }
    };

    xhr.open(
        "GET",
        "/CWFM/dynamicFieldConfiguration/getFieldsByModule/"
            + encodeURIComponent(moduleId),
        true
    );

    xhr.send();
}


/* =========================================
   MAP FIELD TO MODULE TAB
========================================= */

function mapField() {

    var moduleId = document.getElementById("mappingModuleId").value;
    var tabId = document.getElementById("mappingTabId").value;
    var fieldId = document.getElementById("mappingFieldId").value;
    var mappingOrder = document.getElementById("mappingOrder").value.trim();

    document.getElementById("mappingMessage").innerHTML = "";

    if (moduleId === "" || tabId === "" || fieldId === "") {

        showSetupMessage(
            "mappingMessage",
            "Please select Module, Tab and Field.",
            false
        );
        return;
    }

    var tabDropdown = document.getElementById("mappingTabId");
    var selectedTab = tabDropdown.options[tabDropdown.selectedIndex];

    if (selectedTab.getAttribute("data-module-id") !== moduleId) {

        showSetupMessage(
            "mappingMessage",
            "Selected Tab does not belong to the selected Module.",
            false
        );
        return;
    }

    if (mappingOrder !== "" &&
        (!Number.isInteger(Number(mappingOrder)) || Number(mappingOrder) <= 0)) {

        showSetupMessage(
            "mappingMessage",
            "Mapping Order must be a positive whole number.",
            false
        );
        return;
    }

    var data = {
        moduleId: moduleId,
        tabId: tabId,
        fieldId: fieldId,
        mappingOrder: mappingOrder === "" ? null : Number(mappingOrder)
    };

    var xhr = new XMLHttpRequest();

    xhr.onreadystatechange = function () {

        if (xhr.readyState === 4) {

            if (xhr.status === 200) {

                try {
                    var response = JSON.parse(xhr.responseText);

                    if (response.success === true) {

                        showSetupMessage(
                            "mappingMessage",
                            response.message || "Field mapped successfully.",
                            true
                        );

                        document.getElementById("mappingFieldId").value = "";
                        document.getElementById("mappingOrder").value = "";
                        
                        loadCommonList('/dynamicFieldConfiguration/moduleSetup','Module Field Setup');

                    } else {

                        showSetupMessage(
                            "mappingMessage",
                            response.message || "Unable to map field.",
                            false
                        );
                    }

                } catch (e) {

                    showSetupMessage(
                        "mappingMessage",
                        "Invalid response received from server.",
                        false
                    );
                }

            } else {

                showSetupMessage(
                    "mappingMessage",
                    getAjaxErrorMessage(xhr),
                    false
                );
            }
        }
    };

    xhr.open(
        "POST",
        dynamicFieldSetupContextPath + "/dynamicFieldConfiguration/mapField",
        true
    );

    xhr.setRequestHeader("Content-Type", "application/json");

    setDynamicFieldSetupCsrfToken(xhr);

    xhr.send(JSON.stringify(data));
}


/* =========================================
   COMMON MESSAGE DISPLAY
   Each function passes its own message ID.
========================================= */


function clearSetupMessage(elementId) {

    var messageElement = document.getElementById(elementId);

    if (!messageElement) {
        return;
    }

    messageElement.textContent = "";
    messageElement.classList.remove("success", "error");
    messageElement.style.display = "none";
}


function showSetupMessage(elementId, message, success) {

    var messageElement = document.getElementById(elementId);

    if (!messageElement) {
        return;
    }

    messageElement.textContent = message;
    messageElement.classList.remove("success", "error");
    messageElement.classList.add(success ? "success" : "error");
    messageElement.style.display = "block";
}



/* =========================================
   CSRF TOKEN
   Works when Spring Security CSRF is enabled.
========================================= */

function setDynamicFieldSetupCsrfToken(xhr) {

    var csrfToken = document.querySelector('meta[name="_csrf"]');
    var csrfHeader = document.querySelector('meta[name="_csrf_header"]');

    if (csrfToken && csrfHeader) {
        xhr.setRequestHeader(
            csrfHeader.getAttribute("content"),
            csrfToken.getAttribute("content")
        );
    }
}


/* =========================================
   AJAX ERROR MESSAGE
========================================= */

function getAjaxErrorMessage(xhr) {

    if (xhr.status === 401 || xhr.status === 403) {
        return "Session expired or access denied. Please login again.";
    }

    try {
        var response = JSON.parse(xhr.responseText);

        if (response.message) {
            return response.message;
        }

        if (response.error) {
            return response.error;
        }

    } catch (e) {
        // Response is not JSON.
    }

    return "Unable to process your request. Please try again.";
}
function filterMappingTabs(moduleId) {

    const tabSelect = document.getElementById("mappingTabId");

    const options = tabSelect.querySelectorAll("option");

    options.forEach(function (option, index) {

        if (index === 0) {
            option.hidden = false;
            option.disabled = false;
            return;
        }

        const optionModuleId = option.getAttribute("data-module-id");

        const matches = moduleId !== ""
            && optionModuleId === moduleId;

        option.hidden = !matches;
        option.disabled = !matches;
    });

    tabSelect.value = "";
}